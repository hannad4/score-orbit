package com.scoreorbit.android.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.scoreorbit.android.BuildConfig
import com.scoreorbit.android.util.AppUpdater
import com.scoreorbit.android.util.UpdateRelease
import java.io.File
import kotlinx.coroutines.launch

/** State of the update check that runs once when the app opens. */
private sealed interface LaunchUpdateState {
    data object Idle : LaunchUpdateState
    data class Available(val release: UpdateRelease) : LaunchUpdateState
    data class Downloading(val release: UpdateRelease, val percent: Int) : LaunchUpdateState
    data class NeedsPermission(val release: UpdateRelease, val apk: File) : LaunchUpdateState
    data class Failed(val reason: String) : LaunchUpdateState
}

/**
 * Checks GitHub for a newer release once per app launch. If one exists and
 * the user did not ignore it before, a dialog shows the release change log
 * and lets the user download it or ignore it.
 */
@Composable
fun LaunchUpdateChecker() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<LaunchUpdateState>(LaunchUpdateState.Idle) }

    LaunchedEffect(Unit) {
        val release = runCatching { AppUpdater.fetchLatest() }.getOrNull() ?: return@LaunchedEffect
        if (!AppUpdater.isNewer(release.versionName, BuildConfig.VERSION_NAME)) return@LaunchedEffect
        if (AppUpdater.isIgnored(ctx, release.versionName)) return@LaunchedEffect
        state = LaunchUpdateState.Available(release)
    }

    fun downloadAndInstall(release: UpdateRelease) {
        if (state is LaunchUpdateState.Downloading) return
        state = LaunchUpdateState.Downloading(release, 0)
        scope.launch {
            val file = runCatching {
                AppUpdater.download(ctx, release) { progress ->
                    scope.launch {
                        state = LaunchUpdateState.Downloading(release, (progress * 100).toInt())
                    }
                }
            }.getOrNull()
            if (file == null) {
                state = LaunchUpdateState.Failed("Download failed. Check your connection.")
                return@launch
            }
            if (!AppUpdater.canInstall(ctx)) {
                state = LaunchUpdateState.NeedsPermission(release, file)
            } else if (!AppUpdater.install(ctx, file)) {
                state = LaunchUpdateState.Failed("Could not open the installer.")
            } else {
                state = LaunchUpdateState.Idle
            }
        }
    }

    fun tryInstall(file: File) {
        if (!AppUpdater.canInstall(ctx)) {
            AppUpdater.openInstallPermissionSettings(ctx)
            return
        }
        if (AppUpdater.install(ctx, file)) {
            state = LaunchUpdateState.Idle
        } else {
            state = LaunchUpdateState.Failed("Could not open the installer.")
        }
    }

    // After the user grants install permission in system settings and comes
    // back, hand the downloaded APK straight to the installer.
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestState by rememberUpdatedState(state)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val s = latestState
            if (event == Lifecycle.Event.ON_RESUME &&
                s is LaunchUpdateState.NeedsPermission &&
                AppUpdater.canInstall(ctx)
            ) {
                tryInstall(s.apk)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (val s = state) {
        LaunchUpdateState.Idle -> Unit
        is LaunchUpdateState.Available -> AlertDialog(
            onDismissRequest = {
                AppUpdater.ignore(ctx, s.release.versionName)
                state = LaunchUpdateState.Idle
            },
            icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
            title = { Text("Update available") },
            text = {
                Column {
                    Text("Version ${s.release.versionName} is on GitHub. Do you want to download it now?")
                    if (s.release.releaseNotes.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        ReleaseNotesText(s.release.releaseNotes)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { downloadAndInstall(s.release) }) { Text("Download") }
            },
            dismissButton = {
                TextButton(onClick = {
                    AppUpdater.ignore(ctx, s.release.versionName)
                    state = LaunchUpdateState.Idle
                }) { Text("Ignore") }
            },
        )
        is LaunchUpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
            title = { Text("Downloading update") },
            text = { Text("Downloading version ${s.release.versionName}… ${s.percent}%") },
            confirmButton = {},
        )
        is LaunchUpdateState.NeedsPermission -> AlertDialog(
            onDismissRequest = { state = LaunchUpdateState.Idle },
            icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
            title = { Text("Allow app installs") },
            text = {
                Text("Android needs your permission to install the update. Open settings and allow Score Orbit to install unknown apps.")
            },
            confirmButton = {
                TextButton(onClick = {
                    AppUpdater.openInstallPermissionSettings(ctx)
                }) { Text("Open settings") }
            },
            dismissButton = {
                TextButton(onClick = { state = LaunchUpdateState.Idle }) { Text("Later") }
            },
        )
        is LaunchUpdateState.Failed -> AlertDialog(
            onDismissRequest = { state = LaunchUpdateState.Idle },
            icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
            title = { Text("Update failed") },
            text = { Text(s.reason) },
            confirmButton = {
                TextButton(onClick = { state = LaunchUpdateState.Idle }) { Text("OK") }
            },
        )
    }
}

/** Scrollable GitHub release notes shown in update dialogs. */
@Composable
internal fun ReleaseNotesText(notes: String, modifier: Modifier = Modifier) {
    if (notes.isBlank()) return
    Column(modifier) {
        Text("What's new", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            notes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState()),
        )
    }
}
