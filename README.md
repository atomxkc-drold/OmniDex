<p align="center">
  <img src="docs/banner.png" alt="OmniDex — a local-first credential vault for developers" width="100%">
</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin 1.9" src="https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack-Compose-4285F4?logo=jetpackcompose&logoColor=white">
  <a href="https://github.com/atomxkc-drold/OmniDex/actions/workflows/build.yml"><img alt="Android CI" src="https://github.com/atomxkc-drold/OmniDex/actions/workflows/build.yml/badge.svg"></a>
  <img alt="License: MIT" src="https://img.shields.io/badge/License-MIT-C6CE33">
  <img alt="Version" src="https://img.shields.io/badge/version-1.24.0-1B47A6">
</p>

**OmniDex** is a local-first Android vault for the credentials developers actually handle:
API keys, bearer tokens, JSON service accounts, SSH/ADB targets, secure notes, AI prompts and
composite artifacts.

There is no account, no telemetry, no sync server and no network-backed vault. Everything lives
on the device, encrypted with a key derived from the master password.

---

## Why another vault?

Developer credentials are spread across consoles, `.env` files, chat threads and browser
profiles. OmniDex keeps them in one encrypted place and adds the context a general password
manager does not have: which app a key belongs to, which provider issued it, how to rotate it,
and whether it still looks healthy.

It is deliberately unglamorous about sync: no cloud means no account to breach, no vendor to
trust and no silent upload. Export an encrypted backup when you want one.

## Security model

- **Vault data** is stored as a single JSON blob inside app-private storage. The blob is sealed
  with an Android Keystore AES-256-GCM key, and every secret value is encrypted again with the
  password-derived master key.
- **Master key**: PBKDF2-HMAC-SHA256 over a random salt — 210,000 iterations for new vaults,
  100,000 retained for vaults created before 1.11. Password verification uses an HMAC verifier,
  not a stored key.
- **Unlock**: password, or a Keystore-wrapped copy of the master key gated by biometrics /
  device credential.
- **Clipboard**: secrets are copied through `ClipboardGuard` and cleared after 45 seconds when
  that setting is enabled.
- **Screenshots**: `FLAG_SECURE` is on unless the user explicitly allows screenshots.
- **Exports** use a separate passphrase with AES-256-GCM and PBKDF2-HMAC-SHA256 (210,000
  iterations; older envelopes declare their own). The envelope carries decrypted secrets only in
  memory so a backup restores on a fresh install. Entries blocked by an access policy are
  skipped and the export screen reports how many.
- **Provider checks** are user-initiated. OmniDex contacts only the credential's own provider
  over HTTPS, times out after 8 seconds, does not follow redirects and stores only pass/fail
  metadata.
- User-picked wallpapers/logos and backup imports are size-capped; export iteration counts are
  clamped on import.
- **In-app browser** allows HTTPS/HTTP web pages only, disables JavaScript, file and content
  access, blocks cleartext app traffic, and clears cookies/site data on close unless “Save
  website data & cookies” is enabled.
- **No sensitive logging**: audit events store entry titles and event names, never secret values.

Threat model: someone with the unlocked device or a backup of app storage. Rooted-device and
emulator checks are advisory; a compromised OS can always observe the UI.

## Features

### Vault
- 17 entry types, 50+ provider profiles (including OpenCode), custom brand icons.
- A **service endpoint** field on API/token/JSON/SSH entries for self-hosted instances,
  regional API bases and broker URLs, stored with the credential.
- Type-aware editor: notes get a note area, prompts get a prompt, commands stay readable,
  while accounts, used-by links, generation URLs and expiry appear only where they belong.
- Encryption at rest, burn-after-read entries, expiry dates, favourites, tags, categories,
  search, swipe actions, undo delete and compact rows.
- Encrypted export/import with an independent passphrase. Backups carry secrets inside the
  envelope, so they restore on a new install; imports merge.
- “No provider” and “No key/token” entry modes for notes, bookmarks and provider-reference
  records.
- “Used by website” and “Used by desktop application” fields alongside the installed-Android-app
  picker, with an option to show the chosen app icon beside the trust badge. Vault rows take a
  low-opacity tint from their provider/app icon colour; typing a provider name in a new title
  selects its logo automatically.
- Pre-save verification: local format/metadata checks and optional live provider tests, with a
  green checkmark for fully verified entries, an amber shield for manual overrides and a red
  warning for failed checks.

### Security tooling
- Biometric / device-credential unlock with a Keystore-wrapped master key.
- Policy-gated access per entry: time window, biometric confirmation, charging-only,
  deny-if-rooted, deny-if-screenshots-allowed.
- Canary tripwires with an on-device event log.
- Credential health linting: entropy, weak patterns, placeholders, expiry, rotation age, short
  secrets and JWT detection.
- Credential Time-Machine: encrypted snapshots and one-tap restore.
- Credential Mesh: dependency graph built from entry metadata.

### Intelligence, on-device
- Context-aware projection: suggests credentials based on the foreground app and clipboard MIME
  types.
- Ephemeral sessions: time-limited copies with an audit trail, a live dashboard with countdown,
  entry list, target app hand-off and manual end.
- Synthetic Composer: renders `{{binding.field}}` / `{{entry:ID:field}}` templates into config
  artifacts and copies them without persisting them.
- Credential health score with severity filters, and a labelled, tappable credential mesh.

### Design
- Glass pages: Insights, Activity and Canary audit trails (loaded off the main thread with
  shimmer placeholders) and a searchable provider directory.
- App-wide motion: spring presses, a sliding navigation capsule, staggered entrances, animated
  counters and a scrambling secret reveal.
- Bundled Inter, Manrope, Lora and JetBrains Mono; a 50–250% saturation slider with
  accent-tinted text; light/dark wallpapers plus a custom picker and surface/navigation
  transparency controls.
- OmniDex wordmark on the vault and unlock screens, a footer card in Settings with the build
  version and the vault crypto note, real launcher icons where an app is installed, and a
  draggable 66 dp add button whose action menu follows it.

### Screenshots

The vault enables `FLAG_SECURE` by default, so these were taken with OmniDex's own "Allow
screenshots" switch. The dark theme uses the bundled black wallpaper.

<p align="center">
  <img src="docs/screenshots/vault-light.jpg" width="30%" alt="Vault, light theme">
  <img src="docs/screenshots/insights-light.jpg" width="30%" alt="Insights, light theme">
  <img src="docs/screenshots/groups-dark.jpg" width="30%" alt="Provider groups, dark theme">
</p>
<p align="center">
  <img src="docs/screenshots/vault-dark.jpg" width="30%" alt="Vault, dark theme">
  <img src="docs/screenshots/insights-dark.jpg" width="30%" alt="Insights, dark theme">
  <img src="docs/screenshots/history-dark.jpg" width="30%" alt="Audit history, dark theme">
</p>

### Not included on purpose
- No cloud sync, telemetry, analytics or third-party SDKs.
- No QR/NFC transfer yet. Earlier placeholder code was removed rather than shipping fake
  cryptography. Use the encrypted export/import flow.

## Build

Requirements: JDK 17, Android SDK platform 34 and build-tools 34.0.0.

```sh
export ANDROID_HOME="$HOME/android-sdk"
sh ./gradlew :omnidex:testDebugUnitTest
sh ./gradlew :omnidex:assembleDebug
```

The debug APK is written to `omnidex/build/outputs/apk/debug/omnidex-debug.apk`.

<details>
<summary>Building inside Termux / on-device</summary>

The wrapper may need `sh` because `/usr/bin/env` is unavailable. An x86-64 `aapt2` also needs an
aarch64 override in `~/.gradle/gradle.properties`:

```properties
android.aapt2FromMavenOverride=/path/to/aapt2
```
</details>

## Project layout

```
omnidex/src/main/java/com/omnidex/app/
  crypto/      AES-GCM, PBKDF2, Keystore wrapping, export, token derivation
  data/        settings, sealed preferences, vault repository
  domain/      models, provider catalog, app catalog
  security/    access policies, linting, canaries, composer, mesh, audit
  ui/          Compose screens, components, theme, view model
```

## Known limitations

- Internal preference and Keystore aliases still use the historic `ipafetch_*` names so existing
  vaults keep opening. Changing them needs a tested migration.
- No automatic backup. Export the encrypted vault yourself.
- Scoped/derived tokens were removed: they were HMAC identifiers with only a copy counter, not
  provider-recognised capabilities. Use provider-issued restricted keys (GitHub fine-grained,
  Stripe restricted, Cloudflare scoped) instead; the provider pages explain how.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for the release history and security notes.

## License

MIT © 2026 atomxkc-drold. See [LICENSE](LICENSE).
