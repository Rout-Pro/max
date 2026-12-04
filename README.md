# Max — AI Assistant (Android, native)

Native Kotlin / Jetpack Compose app. Black minimal design, original layout.
Package `com.gyan.max`, version 1.0.0 (versionCode 1), minSdk 26, targetSdk 34.

## What it does

- **Home chat** — real chat through the free Pollinations text API
  (`GET https://text.pollinations.ai/...`, no API key). No fake replies:
  if the API fails, the app shows an honest Hinglish error message.
- **Models** — Max Neo (fast), Max Pro (deep planning/coding),
  Max Lite (super-fast short answers). Each has its own system prompt.
  Pick from the top bar; the default model is saved in Settings.
- **Chat / Work switch** — Work mode asks Max for structured,
  ready-to-use output (drafts, plans, summaries).
- **Chat history** — auto-titled chats saved locally as JSON on the
  phone only. Open old chats from the drawer, search them, delete them.
- **Live voice** — animated orb, mic input via Android
  SpeechRecognizer, spoken replies via Android TextToSpeech using the
  phone's own voices. Mic needs the RECORD_AUDIO permission.
- **Settings** — Account (edit your name), Appearance (Black / Dark /
  Light theme + font size), Voice (voice replies on/off, voice choice
  from installed TTS voices, speech rate), Notifications (reply-ready
  alerts + daily tips — both do real things in the app), Data &
  Privacy (send-history toggle, export chats, delete all chats),
  History (per-chat delete), About (version, help, terms).

## Icons

Every button, row and menu item uses a real Material vector icon
(`androidx.compose.material.icons`). No unicode/text glyphs are used
as icons anywhere.

## Build the APK (GitHub Actions — recommended)

1. Create a private repo on GitHub (for example `Rout-Pro/max`).
2. Upload this whole folder to the repo (root of the repo).
3. GitHub repo page -> **Actions** -> **Build Max APK** -> **Run workflow**.
4. When it finishes, download the artifact **Max-v1.0.0-apk** —
   it contains `app-debug.apk`. Install it on your phone
   (allow "Install unknown apps" for the browser/files app once).

This project ships **without** the Gradle wrapper scripts
(`gradlew`, `gradle-wrapper.jar`). The workflow installs Gradle 8.7
on the runner itself (`gradle/actions/setup-gradle`), so the wrapper
is not needed. If you want the wrapper anyway, run this once on a
machine with Gradle installed and commit the generated files:

```
gradle wrapper --gradle-version 8.7
```

then change the workflow's build step to `./gradlew assembleDebug`.

## Build locally (optional)

Needs JDK 17 + Android SDK (platform 34, build-tools 34.0.0):

```
gradle assembleDebug
```

The APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

## Honest notes

- The "Max Neo / Pro / Lite" names are chat identities (different
  system prompts), not trained models. Answers come from the free
  Pollinations text API, which is rate-limited and can fail — the app
  says so instead of inventing a reply.
- Live voice uses the phone's speech recognition and TTS voices;
  quality depends on what is installed on the phone.
- Attach (the + button) inserts the picked file's *name* into the
  message box. Max cannot read file contents.
