# OmniDex

A local-first Android vault for the credentials developers actually handle:
API keys, bearer tokens, JSON service accounts, SSH/ADB targets, secure notes,
AI prompts and composite artifacts.

There is no account, no telemetry, no sync server and no network-backed vault.
Everything lives on the device, encrypted with a key derived from the master
password.

## Security model

- **Vault data** is stored as a single JSON blob inside app-private storage.
  The blob is sealed with an Android Keystore AES-256-GCM key, and every secret
  value is encrypted again with the password-derived master key.
- **Master key**: PBKDF2-HMAC-SHA256 over a random salt — 210,000 iterations
  for new vaults, 100,000 retained for vaults created before 1.11. Password
  verification uses an HMAC verifier, not a stored key.
- **Unlock**: password, or a Keystore-wrapped copy of the master key gated by
  biometrics / device credential.
- **Clipboard**: secrets are copied through `ClipboardGuard` and cleared after
  45 seconds when that setting is enabled.
- **Screenshots**: `FLAG_SECURE` is on unless the user explicitly allows
  screenshots.
- **Exports** use a separate passphrase with AES-256-GCM and
  PBKDF2-HMAC-SHA256 (210,000 iterations; older envelopes declare their own).
  The envelope carries decrypted secrets only in memory so a backup restores on
  a fresh install. Entries blocked by an access policy are skipped and the
  export screen reports how many.
- **Provider checks** are user-initiated. OmniDex contacts only the credential's
  own provider over HTTPS, times out after 8 seconds, does not follow redirects
  and stores only pass/fail metadata.
- User-picked wallpapers/logos and backup imports are size-capped; export
  iteration counts are clamped on import.
- **In-app browser** allows HTTPS/HTTP web pages only, disables JavaScript, file
  and content access, blocks cleartext app traffic, and clears cookies/site data
  on close unless “Save website data & cookies” is enabled.
- **No sensitive logging**: audit events store entry titles and event names,
  never secret values.

Threat model: someone with the unlocked device or a backup of app storage.
Rooted-device and emulator checks are advisory; a compromised OS can always
observe the UI.

## Features

### Vault
- 17 entry types, 50+ provider profiles (including OpenCode), custom brand icons.
- Encryption at rest, burn-after-read entries, expiry dates, favourites,
  tags, categories, search, swipe actions, undo delete, compact rows.
- Encrypted export/import with an independent passphrase. Backups carry secrets
  inside the envelope, so they restore on a new install; imports merge.
- App-wide motion: spring presses, sliding navigation capsule, staggered
  entrances, animated counters and a scrambling secret reveal.
- Bundled Inter, Manrope, Lora and JetBrains Mono, an unmuted 50–250%
  saturation slider with accent-tinted text,
  light/dark default wallpapers plus a custom picker, and surface/navigation
  transparency controls.
- “No provider” and “No key/token” entry modes for notes, bookmarks and
  provider-reference records.
- “Used by website” and “Used by desktop application” fields alongside the
  installed-Android-app picker, with an option to show the chosen app icon beside
  the trust badge in the vault list. Vault rows take a low-opacity tint from
  their provider/app icon colour. Typing a provider name in a new title selects
  its logo automatically.
- Glass pages: Insights dashboard, Activity and Canary audit trails (both loaded
  off the main thread with shimmer placeholders) and a searchable provider
  directory. Adding lives in a circular floating glass button.
- Provider guide pages explain what each service is, what credential it issues,
  how to get it, and link to the official console and docs. A “How to” button on
  the editor opens the same guide without losing form state.
- `{OmniDEX}` brand wordmark on the vault and unlock screens, real launcher
  icons where an app is installed, upper-right Settings, and a draggable 66 dp
  add button whose action menu follows it around the screen.
- Pre-save verification: local format/metadata checks and optional live provider
  tests, with a green checkmark for fully verified entries, an amber shield for
  manual overrides, and a red warning for failed checks. The vault filters by
  Verified / Needs review and explains empty filters.

### Security
- Biometric / device-credential unlock with Keystore-wrapped master key.
- Policy-gated access per entry: time window, biometric confirmation,
  charging-only, deny-if-rooted, deny-if-screenshots-allowed.
- Canary tripwires with an on-device event log.
- Credential health linting: entropy, weak patterns, placeholders, expiry,
  rotation age, short secrets, JWT detection.
- Credential Time-Machine: encrypted snapshots and one-tap restore.
- Credential Mesh: dependency graph built from entry metadata.

### Intelligence (all on-device)
- Context-aware projection: suggests credentials based on the foreground app
  and clipboard MIME types.
- Ephemeral sessions: time-limited copies with an audit trail, a live dashboard
  with countdown, entry list, target app hand-off and manual end.
- Synthetic Composer: renders `{{binding.field}}` / `{{entry:ID:field}}`
  templates into config artifacts and copies them without persisting them.
- Credential health score with severity filters, and a labelled, tappable
  credential mesh.

### Not included on purpose
- No cloud sync, telemetry, analytics or third-party SDKs.
- No QR/NFC transfer yet. Earlier placeholder code was removed rather than
  shipping fake cryptography. Use the encrypted export/import flow.

## Build

Requirements: JDK 17, Android SDK platform 34 and build-tools 34.0.0.

```sh
export ANDROID_HOME="$HOME/android-sdk"
sh ./gradlew :omnidex:testDebugUnitTest
sh ./gradlew :omnidex:assembleDebug
```

The debug APK is written to
`omnidex/build/outputs/apk/debug/omnidex-debug.apk`.

On this machine the wrapper script must be launched with `sh` because
`/usr/bin/env` is unavailable. The SDK's `aapt2` is x86-64, so Termux builds also
need an aarch64 override in `~/.gradle/gradle.properties`:

```properties
android.aapt2FromMavenOverride=/data/user/0/ai.antigem/files/usr/bin/aapt2
```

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

- Internal preference and Keystore aliases still use the historic
  `ipafetch_*` names so existing vaults keep opening. Changing them needs a
  tested migration.
- No automatic backup. Export the encrypted vault yourself.
- Scoped/derived tokens were removed: they were HMAC identifiers with only a
  copy counter, not provider-recognised capabilities. Use provider-issued
  restricted keys (GitHub fine-grained, Stripe restricted, Cloudflare scoped)
  instead; the provider pages explain how.
