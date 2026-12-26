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

With paper you need a pen, someone has to do the math between turns, and you still have to read someone's handwriting. Score Orbit puts one shared dial in the middle of the table instead. Drag around the ring like you would on an old rotary phone. A full turn adds points, and when you let go the dial snaps back into place. Anyone at the table can reach over and score.

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Spin to score

![The score dial](docs/shots/hero-score.png)

The app does the math, so nobody needs to keep a running total in their head. Scores sit around the ring facing each player's seat, for 1 to 12 players. Long-press a score and drag it to another seat to swap the two players.

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Split the table

![Team areas on the board](docs/shots/hero-teams.png)

Pick how many teams you want and players are dealt out randomly, as evenly as possible. Two teams split the board top and bottom. More teams get quadrants. Everyone still scores on their own, and each team area shows a running total.

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Know who's winning

![The leaderboard](docs/shots/hero-race.png)

The top three scores get trophies, and the leaderboard ranks everyone with medals. You can set the game to Highest or Lowest wins. Set a Score Goal and the game ends with confetti when someone reaches it, or leave it blank to play with no end.

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Screens

<table align="center">
  <tr>
    <td align="center" width="50%">
      <img src="docs/shots/duo-score.png" width="100%" alt="Score dial and score history">
      <sub>Score on the ring, then check or undo any entry in the history</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/shots/duo-teams.png" width="100%" alt="Team board and team leaderboard">
      <sub>Team totals on the board, and the same teams on the leaderboard</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/shots/duo-setup.png" width="100%" alt="Table setup and roster setup">
      <sub>Set players and teams, then arrange the roster</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/shots/duo-more.png" width="100%" alt="A full table and settings">
      <sub>A full table, and settings for theme, colors, and haptics</sub>
    </td>
  </tr>
</table>

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Everything else

- ⏱ **Turn timer** — the timer starts as a small pill in the top bar. Tap it and it opens into a full timer strip. Change the time in 5-second steps (down to 15 seconds), start or pause it, or reset it. A progress bar drains as time runs out, and the timer rings until you stop it
- 🕘 **Score history** — every score goes into a list, newest first, with undo and redo
- 📳 **Gesture-safe board** — the bottom strip ignores touches, so a swipe to go home will not add points by mistake
- 💾 **Saves your game** — setup, scores, and undo history save on every change, and come back when you reopen the app
- 🎨 **Themes and colors** — follows the system light/dark theme, or pick one yourself. Uses Material You colors on Android 12+, and haptics with adjustable strength
- 🧩 **Material 3 Expressive** — built with collapsing app bars, tonal buttons, segmented controls, and springs on the dial

<p align="center"><img src="docs/shots/hr.png" width="50%" alt=""></p>

## Download

Grab the APK from the [releases page](https://github.com/hannad4/score-orbit/releases/latest) and sideload it. No store account needed. Each release has two builds:

- **release** (~1 MB, signed) — for normal use
- **debug** (~15 MB) — for poking around

## Build from source

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Release builds need the local keystore in `~/.local/share/score-orbit/` (not in the repo):

```bash
./gradlew assembleRelease
```

Screenshots are generated headless with Paparazzi:

```bash
./gradlew recordPaparazziDebug
```

The README banners and screens are built from those snapshots:

```bash
python3 tools/make_docs_art.py
```

## Feedback

Found a bug or want a feature? [Open an issue](https://github.com/hannad4/score-orbit/issues). That's where the roadmap lives.

## Acknowledgements

- Inspired by the Score Anything app on iOS
- Built with Material 3 Expressive components throughout
- Thanks to everyone who has filed issues and sent pull requests
