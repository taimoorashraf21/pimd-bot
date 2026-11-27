# PIMD Bot

A native Kotlin Android app that auto-plays **Party in My Dorm** (`ata.squid.pimd`)
parties on the phone, by tapping the screen through Android's AccessibilityService
— exactly like a human finger would.

> **Warning: automating a game can break its rules and risk an account ban.
> Use in short sessions, at your own risk.**

## What it does (scope — locked)

- **Party hits** with the community hit patterns (default **Rave / Eat / Swipe — 2-1**;
  also Snark 2-2-2-2-1, Sigh 5-4, Lecture 3-3 — selectable in settings).
  The bot taps **Attack** once, taps the calibrated action cell once (that is hit #1),
  then taps **Repeat Action** for every later hit — one tap = one hit, no picker
  navigation. Between rounds it waits for energy to regenerate (default 5 minutes).
- **Daily 2 LITE boxes** — after 2 completed parties it opens the phone/stories
  screen and opens the 2 daily LITE boxes (in-game cash only, $1,000 each).
- **Prize Spinner free tokens** — once an hour it taps **FREE TOKENS**.
  It **never** taps "SPIN FOR 100": tokens are collected only, never spun.
- **Monthly Timer Boxes** — it opens the Time Tracker, TIMER BOXES tab. If nothing
  is unlocking it starts one owned box; when its timer finishes it opens it and
  starts the next one. It **never** taps SPEED UP.

## What it NEVER does

- No Jobs. No hiring dorm mates. No "upgrade glitch" (no energy restore by hiring).
- No spending of Extra Credits (EC), gems, or real money anywhere.
- No network calls to game servers. No game assets, no credentials in the app.
- There is deliberately **no calibration target** for Jobs, SPIN FOR 100,
  SPEED UP, or hiring — so the bot physically cannot tap those buttons.

## How it works

- `PimdBotService` (AccessibilityService) performs taps via `dispatchGesture`.
- `BotEngine` is a state machine in a foreground service (`BotForegroundService`):
  party loop → side tasks (lite boxes / spinner / timer boxes) → next party,
  until the max-parties-per-session limit or the user presses STOP.
- **Calibration mode** (no screenshots needed): in the app, tap **Record** next
  to a target, open PIMD, and tap that exact spot once. The position is saved
  as a fraction of the screen. A few spots already have defaults measured from
  a Galaxy A12 (720×1560) — check them in the game and re-record any that are off.
- Human-like random delays between taps (1.5–4 s). A floating overlay button
  and the notification both offer a visible STOP. Everything the bot does is
  written to the in-app log.

## Setup (do once)

1. Install the APK on the phone.
2. Open **PIMD Bot** and work through the checklist:
   - **Accessibility Service** → Enable → find **PIMD Bot** → turn it on.
   - **Draw over other apps** → Allow (needed for the floating button + calibration).
   - **Battery optimisation** → Disable for PIMD Bot (so Android does not kill it).
   - Check that PIMD is installed.
3. **Calibrate** (section 2). At minimum: Party button, Attack button,
   Repeat Action button, and the action cell you use (e.g. top-left = STREAM).
   Also calibrate the SPIN icon + FREE TOKENS, the timer coconut icon + TIMER
   BOXES tab + an owned box slot + the unlocking box, and the phone icon +
   LITE box card + Claim button if you want those side tasks.
4. **Settings** (section 3): pick the hit pattern for your party type and the
   action cell, then Save settings.
   - Cat Cafe: action cell 1 (STREAM) is usually the best target.
   - Timer Box unlock time: set it to the box you start (3, 5 or 8 hours).
5. Open **PIMD**, go to your party, then press **START BOT** in PIMD Bot.
   A small floating button appears — drag it to a corner, away from the
   game's buttons. Tap **STOP** on it (or in the notification) any time.

## Known limits (honest)

- The bot **cannot see the screen** (no OCR). "Party finished" is decided by
  the **Max Rounds Per Party** setting (default 30 rounds ≈ 2.5 hours at 5-min
  regen), not by reading the party bars. If the party is still running when the
  bot starts a "new" party, it simply keeps hitting the same party — harmless.
- The LITE-box and Timer Box flows tap fixed spots; if PIMD changes its UI,
  re-record those targets.
- Timer Box durations come from settings — set the value to match the box the
  bot starts (3H / 5H / 8H).
- Keep the phone plugged in and the screen on (the app holds a wake lock while
  running, but Android may still pause it — check the log after the first run).

## Build

This repo was not built locally (the sandbox blocks the network Gradle needs).
Build with GitHub Actions — `.github/workflows/build-apk.yml` builds a debug APK
(`./gradlew assembleDebug`) and uploads it as an artifact. Or build on any
machine with Android Studio / JDK 17: `./gradlew assembleDebug`.

- minSdk 26, targetSdk 34, Kotlin, no third-party libraries.
- Package: `com.tam.pimdbot`
