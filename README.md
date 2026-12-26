<div align="center">

<picture>
  <img alt="Score Orbit — ring scorekeeper for game night — spin to score" title="Score Orbit" src="docs/shots/header.png" width="100%">
</picture>

[![Latest release](https://img.shields.io/github/v/release/hannad4/score-orbit)](https://github.com/hannad4/score-orbit/releases/latest)
[![Android 7.0+](https://img.shields.io/badge/platform-Android_7.0+-green)](https://github.com/hannad4/score-orbit/releases/latest)
[![Issues](https://img.shields.io/github/issues/hannad4/score-orbit)](https://github.com/hannad4/score-orbit/issues)

**[⬇ Download the latest APK](https://github.com/hannad4/score-orbit/releases/latest)** — inspired by Score Anything on iOS

</div>

<p align="center"><img src="docs/shots/hr.png" width="70%" alt=""></p>

## What it is

Score Orbit is a scorekeeper for game night on Android, inspired by the Score Anything app on iOS.

Paper scorekeeping means hunting for a pen, doing arithmetic between turns, and arguing over chicken-scratch handwriting. Score Orbit replaces all three with one shared dial in the middle of the table. Drag around the ring the way you'd dial an old rotary phone: a full turn banks your points, and letting go springs the dial back. Anyone at the table can reach over and score.

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Spin to score

![The score dial](docs/shots/hero-score.png)

The board stays on the table and the dial does the arithmetic. Seats sit around the ring facing each player for 1–12 players, and a long-press drag swaps any two seats with a glide transition.

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Split the table

![Team areas on the board](docs/shots/hero-teams.png)

Pick a team count and players are dealt out randomly and evenly. Two teams split the board top and bottom; more teams get quadrants. Everyone still scores individually while each area shows its live team total.

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Know who's winning

![The leaderboard](docs/shots/hero-race.png)

Trophies on the top three scores follow the Highest/Lowest setting, the leaderboard ranks everyone with medal highlights, and a Score Goal target ends the game in confetti — or leave it blank and play endless.

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Screens

<table align="center">
  <tr>
    <td align="center" width="50%">
      <img src="docs/shots/duo-score.png" width="100%" alt="Score dial and score history">
      <sub><b>The dial and the ledger</b> — score on the ring, undo or redo any entry</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/shots/duo-teams.png" width="100%" alt="Team board and team leaderboard">
      <sub><b>Teams all the way through</b> — live team totals, then team standings</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/shots/duo-setup.png" width="100%" alt="Table setup and roster setup">
      <sub><b>Set your table</b> — pick players and teams, then arrange the roster</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/shots/duo-more.png" width="100%" alt="A full table and settings">
      <sub><b>A full table, tuned your way</b> — up to 12 players, plus theme, colors, and haptics</sub>
    </td>
  </tr>
</table>

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Everything else

- ⏱ **Turn timer** — a pill in the top bar expands into a full timer strip: 5-second steps from any reading, down to 5 seconds, start-pause, reset, and a progress rail that drains with the countdown. At time's up it rings until you stop it
- 🕘 **Score history** — every entry in a ledger with undo/redo, newest first
- 📳 **Gesture-safe board** — the bottom strip ignores touches, so swiping home never scores by accident
- 💾 **Never loses your game** — setup, scores, and undo history save on every change and restore on launch
- 🎨 **Adaptive everything** — system light/dark theme (or override), Material You dynamic colors on Android 12+, haptics with adjustable strength
- 🧩 **Built with Material 3 Expressive** throughout — collapsing app bars, tonal buttons, segmented controls, spring physics on the dial itself

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Download

Grab the APK from the [releases page](https://github.com/hannad4/score-orbit/releases/latest) and sideload it — no store account needed. Each release carries two builds:

- **release** (~1 MB, signed) — daily use
- **debug** (~15 MB) — for poking around

## Build from source

```bash
./gradlew assembleDebug
```

Debug APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

Release needs the local keystore in `~/.local/share/score-orbit/` (not in the repo):

```bash
./gradlew assembleRelease
```

Screenshots are generated headless with Paparazzi:

```bash
./gradlew recordPaparazziDebug
```

The README banners and screens are stamped from those snapshots:

```bash
python3 tools/make_docs_art.py
```

## Feedback

Found a bug or want a feature? [Open an issue](https://github.com/hannad4/score-orbit/issues) — that's where the roadmap lives.

## Acknowledgements

- Inspired by the Score Anything app on iOS
- Built with Material 3 Expressive components throughout
- Thanks to everyone who has filed issues and sent pull requests
