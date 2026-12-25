package com.scoreorbit.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.scoreorbit.android.model.Game
import com.scoreorbit.android.model.Player
import com.scoreorbit.android.ui.theme.ScoreOrbitColors
import com.scoreorbit.android.viewmodel.ScoreViewModel
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private const val PAGE_WELCOME = 0
private const val PAGE_SETUP = 5
private const val PAGE_COUNT = 6

/**
 * First-run wizard. The welcome page offers two ways in: a quick start that
 * jumps straight to table setup, or a swipeable walkthrough. Each tour page
 * plays a looping animation of one action (spin to score, move a team
 * player, rank the scores, use the top-bar tools) with short numbered steps
 * under it. Setup is the only page that edits state — the player and team
 * counts, live on the game; everything else is words and motion.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    game: Game,
    viewModel: ScoreViewModel,
    initialPage: Int = PAGE_WELCOME,
) {
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val theme = MaterialTheme.colorScheme
    val page = pagerState.currentPage
    // Quick start skips the tour, so back from setup returns to the welcome
    // page rather than walking through pages that were never shown.
    var quick by remember { mutableStateOf(false) }

    fun goTo(target: Int) {
        scope.launch { pagerState.animateScrollToPage(target) }
    }

    // Back steps through the pages; on page one it falls through to the
    // system default (leaving the app), so nothing traps anybody.
    BackHandler(enabled = page > PAGE_WELCOME) {
        goTo(if (quick && page == PAGE_SETUP) PAGE_WELCOME else page - 1)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { p ->
            when (p) {
                0 -> WelcomePage()
                1 -> SpinPage(game)
                2 -> TeamsPage()
                3 -> WinningPage()
                4 -> ToolsPage()
                else -> TableSetupPage(game, viewModel)
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // Page dots.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(PAGE_COUNT) { i ->
                    val active = page == i
                    val size by animateDpAsState(if (active) 11.dp else 8.dp)
                    Spacer(modifier = Modifier.width(if (i > 0) 7.dp else 0.dp))
                    Box(
                        modifier = Modifier
                            .size(size)
                            .clip(CircleShape)
                            .background(
                                if (active) theme.primary
                                else theme.onSurfaceVariant.copy(alpha = 0.35f)
                            )
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (page) {
                    PAGE_WELCOME -> {
                        OutlinedButton(
                            onClick = {
                                quick = true
                                goTo(PAGE_SETUP)
                            },
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        ) { Text("Quick start") }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = { goTo(1) },
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        ) { Text("Show me how") }
                    }
                    PAGE_SETUP -> {
                        TextButton(
                            onClick = { goTo(if (quick) PAGE_WELCOME else page - 1) },
                        ) { Text("Back") }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = { viewModel.completeOnboarding() },
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                        ) { Text("Start playing") }
                    }
                    else -> {
                        // Skipping the rest of the tour still lands on setup.
                        TextButton(onClick = { goTo(PAGE_SETUP) }) { Text("Skip tour") }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = { goTo(page + 1) },
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                        ) { Text("Next") }
                    }
                }
            }
        }
    }
}

/** Shared page chrome: optional eyebrow, heading and subtitle above the content. */
@Composable
private fun WizardPage(
    title: String,
    subtitle: String? = null,
    eyebrow: String? = null,
    content: @Composable () -> Unit,
) {
    val theme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(modifier = Modifier.weight(0.6f))
        if (eyebrow != null) {
            Text(
                eyebrow,
                style = MaterialTheme.typography.labelMedium,
                color = theme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 420.dp),
        ) { content() }
        Spacer(modifier = Modifier.weight(0.8f))
    }
}

/**
 * Numbered action step for the walkthrough pages. Parts are plain [String]s
 * and [ImageVector]s; an icon is drawn inline where the action's name would
 * be (for example the Timer icon instead of the word "Timer").
 */
@Composable
private fun WizardStep(number: Int, vararg parts: Any) {
    val theme = MaterialTheme.colorScheme
    val icons = parts.filterIsInstance<ImageVector>()
    val annotated = buildAnnotatedString {
        var iconIndex = 0
        parts.forEach { part ->
            when (part) {
                is String -> append(part)
                is ImageVector -> appendInlineContent("step-icon-${iconIndex++}")
            }
        }
    }
    val inline = icons.mapIndexed { i, icon ->
        "step-icon-$i" to InlineTextContent(
            Placeholder(
                width = 1.15.em,
                height = 1.15.em,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
            )
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = theme.primary,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 2.dp),
            )
        }
    }.toMap()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(theme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.labelMedium,
                color = theme.onPrimaryContainer,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            annotated,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.onSurfaceVariant,
            inlineContent = inline,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

private fun wizardDots(): List<Color> =
    ScoreOrbitColors.PlayerColors.take(4).map { Color(it) }

/** Ring-of-dots art, echoing the real board. */
@Composable
private fun OrbitArt(modifier: Modifier = Modifier) {
    val theme = MaterialTheme.colorScheme
    val dots = wizardDots()
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val ringR = size.minDimension * 0.30f
        val strokeWidth = size.minDimension * 0.17f
        // The track.
        drawCircle(
            color = theme.onSurfaceVariant.copy(alpha = 0.22f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = strokeWidth),
        )
        // Player dots riding the track at the board's corner angles.
        val dotR = size.minDimension * 0.115f
        val angles = listOf(225f, 315f, 135f, 45f)
        val d = ringR + strokeWidth / 2f
        dots.forEachIndexed { i, color ->
            val a = Math.toRadians(angles[i].toDouble())
            drawCircle(
                color = color,
                radius = dotR,
                center = Offset(
                    cx + d * cos(a).toFloat(),
                    cy + d * sin(a).toFloat(),
                ),
            )
        }
        // One gold bead mid-orbit, like the README header.
        val beadA = Math.toRadians(90.0)
        drawCircle(
            color = ScoreOrbitColors.WinnerGold,
            radius = size.minDimension * 0.055f,
            center = Offset(
                cx + d * cos(beadA).toFloat(),
                cy + d * sin(beadA).toFloat(),
            ),
        )
    }
}

@Composable
private fun WelcomePage() {
    WizardPage(
        title = "Welcome to Score Orbit",
        subtitle = "A short walkthrough shows you how the app works.",
    ) {
        OrbitArt(modifier = Modifier.size(220.dp))
    }
}

/** Tour page chrome: a step label, a tinted icon badge, the demo, then steps. */
@Composable
private fun TourPage(
    icon: ImageVector,
    step: String,
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    val theme = MaterialTheme.colorScheme
    WizardPage(title = title, subtitle = subtitle, eyebrow = step) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(theme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = theme.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SpinPage(game: Game) {
    TourPage(
        icon = Icons.Default.TouchApp,
        step = "WATCH  ·  STEP 1 OF 4",
        title = "How Scoring Works",
        subtitle = "Drag your dot around the ring. One full turn adds ${game.rotationPoints} points.",
    ) {
        SpinDemo(points = game.rotationPoints, modifier = Modifier.fillMaxWidth().height(230.dp))
        Spacer(modifier = Modifier.height(8.dp))
        WizardStep(1, "Press and hold a player's dot.")
        WizardStep(2, "Drag it around the ring to change the point value.")
        WizardStep(3, "Let go to lock the points in.")
    }
}

@Composable
private fun TeamsPage() {
    TourPage(
        icon = Icons.Default.Groups,
        step = "WATCH  ·  STEP 2 OF 4",
        title = "Teams Mode",
        subtitle = "Play solo, or split the table into teams with their own totals.",
    ) {
        TeamsDemo(modifier = Modifier.fillMaxWidth().height(220.dp))
        Spacer(modifier = Modifier.height(10.dp))
        WizardStep(
            1,
            "Choose the number of teams you want in ",
            Icons.Default.Settings,
            ". Players will be split evenly at random.",
        )
        WizardStep(2, "Each player's score will add up to their team's total.")
        WizardStep(3, "Drag player names between teams to change their assignment.")
    }
}

@Composable
private fun WinningPage() {
    TourPage(
        icon = Icons.Default.EmojiEvents,
        step = "WATCH  ·  STEP 3 OF 4",
        title = "Leaderboard",
        subtitle = "Scores rank themselves. The top three get trophies.",
    ) {
        WinningDemo(modifier = Modifier.fillMaxWidth().height(190.dp))
        Spacer(modifier = Modifier.height(10.dp))
        WizardStep(1, "Trophy badges will be shown for 1st, 2nd, and 3rd place.")
        WizardStep(2, "Tap ", Icons.Default.Leaderboard, " to see all standings.")
        WizardStep(
            3,
            "Additional leaderboard options are available in ",
            Icons.Default.Settings,
            ", like Highest/Lowest score wins and Score to win goals.",
        )
    }
}

@Composable
private fun ToolsPage() {
    TourPage(
        icon = Icons.Default.Timer,
        step = "WATCH  ·  STEP 4 OF 4",
        title = "Additional Tools",
        subtitle = "History, timer and settings sit in the top bar of the board.",
    ) {
        ToolsDemo(modifier = Modifier.fillMaxWidth().height(236.dp))
        Spacer(modifier = Modifier.height(8.dp))
        WizardStep(
            1,
            "Tap ",
            Icons.Default.History,
            " to see all tallies that have been done, and ",
            Icons.AutoMirrored.Filled.Undo,
            "/",
            Icons.AutoMirrored.Filled.Redo,
            " for each score change.",
        )
        WizardStep(2, "Tap ", Icons.Default.Timer, " to set a round countdown alarm.")
        WizardStep(3, "Tap ", Icons.Default.Settings, " to see even more detailed options.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TableSetupPage(game: Game, viewModel: ScoreViewModel) {
    var colorFor by remember { mutableStateOf<Player?>(null) }
    colorFor?.let { player ->
        ColorPaletteDialog(
            selected = player.color,
            onPick = {
                viewModel.recolorPlayer(player.id, it)
                colorFor = null
            },
            onDismiss = { colorFor = null },
        )
    }
    WizardPage(
        title = "Set Your Table",
        subtitle = "Set up tonight's game. You can change any of this later in Settings.",
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
        ) {
            Column {
                PlayerTeamSteppers(game, viewModel)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    "Drag a player's score on the main page to change their team assignment. Tap the X beside a player to remove them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (game.teams.isEmpty()) 280.dp else 240.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        "Roster",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    game.players.forEachIndexed { index, player ->
                        key(player.id) {
                            PlayerRosterRow(index, player, game, viewModel,
                                onPickColor = { colorFor = player })
                        }
                    }
                }
            }
        }
    }
}
