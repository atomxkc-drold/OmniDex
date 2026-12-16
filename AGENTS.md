# AGENTS.md — OmniDex

OmniDex is a local-first Android credential vault. Kotlin + Jetpack Compose,
single `:omnidex` module, no backend.

## Build & test

```sh
export ANDROID_HOME="$HOME/android-sdk"
sh ./gradlew :omnidex:testDebugUnitTest
sh ./gradlew :omnidex:assembleDebug
```

The wrapper script may need `sh ./gradlew` on systems without `/usr/bin/env`.

## Conventions

- Kotlin + Jetpack Compose, Material 3, custom OmniDex theme.
- MVVM with unidirectional data flow; UI state is immutable.
- Security logic stays in `crypto/` and `security/`, decoupled from UI.
- Reuse `OmniDexTheme` tokens (`rowShape`, colours, typography) instead of
  hard-coded styling.
- Use the motion primitives in `ui/motion` (`tactileClickable`,
  `StaggeredAppear`, `AnimatedProgressRing`, `rememberScrambledReveal`) instead
  of ad-hoc animations, and honour `reduceEffects`.
- Entry data lives in `VaultRepository`; do not add a second persistence path.

## Hard constraints

- **Never log secrets.** No vault contents, passwords, tokens or decrypted
  values in Logcat, crash reports or analytics.
- **No network leaks.** Do not add analytics, telemetry, crash reporting or
  third-party SDKs. Network access is limited to two explicit user actions:
  the optional in-app source viewer, and the pre-save provider check, which
  calls only the credential's own provider over HTTPS after the user taps
  Verify. Never send a secret anywhere else, never log it, and only run a check
  after the user taps Verify.
- **No plaintext at rest.** Secrets, extras and snapshots are encrypted with
  the master key. Generated composite artifacts are copied, never stored.
- **Policies gate every export path.** Verification network calls, sessions,
  composer rendering and backup export must honour access policies, including
  biometric requirements; never silently bypass them.
- **Viewer stays web-only.** The in-app WebView must allow http(s) only, keep
  JavaScript off, and clear cookies/site data unless the user opted in.
- **No global decrypted secrets.** Clear decrypted values when they are no
  longer displayed; keep the master key only in `Session`.
- **No fake crypto.** Do not ship placeholders that claim to be encryption.
  If a feature is not implemented, hide it or remove it.
- **No cloud sync.** Exports must stay passphrase-encrypted and local.

## Current feature status

Working and wired: vault CRUD + undo, biometric unlock, portable encrypted
export/import (merge on import), sessions with a live dashboard, context
projection, mesh, canaries + events, linting + health score, time-machine
history/restore, per-entry access policies, synthetic composer, compact rows, app-wide motion with a speed setting, custom wallpapers, bundled
fonts, saturation and glass transparency, pre-save verification (local format
rules plus optional live provider checks) with green/amber/red status, no-provider
and no-key entry modes, a floating add menu, and Insights/Activity/Provider pages.

Intentionally absent: QR/NFC air-gapped transfer (the old placeholder was
removed); cloud sync.
