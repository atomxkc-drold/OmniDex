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
- Entry data lives in `VaultRepository`; do not add a second persistence path.

## Hard constraints

- **Never log secrets.** No vault contents, passwords, tokens or decrypted
  values in Logcat, crash reports or analytics.
- **No network leaks.** Do not add analytics, telemetry, crash reporting or
  third-party SDKs. The only network use is the optional in-app source viewer.
- **No plaintext at rest.** Secrets, extras and snapshots are encrypted with
  the master key. Generated composite artifacts are copied, never stored.
- **No global decrypted secrets.** Clear decrypted values when they are no
  longer displayed; keep the master key only in `Session`.
- **No fake crypto.** Do not ship placeholders that claim to be encryption.
  If a feature is not implemented, hide it or remove it.
- **No cloud sync.** Exports must stay passphrase-encrypted and local.

## Current feature status

Working and wired: vault CRUD, biometric unlock, encrypted export/import,
sessions, context projection, mesh, canaries + events, linting + health report,
time-machine history/restore, per-entry access policies, synthetic composer,
derived tokens.

Intentionally absent: QR/NFC air-gapped transfer (the old placeholder was
removed); cloud sync.
