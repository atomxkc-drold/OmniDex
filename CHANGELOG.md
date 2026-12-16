# Changelog

## 1.3.0 — Verification, wallpapers and honest settings

### Added
- **Pre-save verification**: choose Verify & save or Save without verifying.
  Local checks cover provider format, JWT expiry, placeholder/hygiene, links,
  JSON and metadata. Supported providers get a user-initiated, read-only HTTPS
  check (OpenAI, Anthropic, GitHub, Stripe, Slack, Discord, Cloudflare, Vercel,
  Gemini, Groq, DeepSeek, OpenRouter, Mistral, Cohere, Hugging Face, Supabase).
- **Vault trust badges**: green check for fully verified, amber shield for a
  manual override or partial check, red warning for a failed check. Entry detail
  has Re-check and Override with a reason.
- **Provider-aware entry types**: each tailored service (and variant) only shows
  the kinds it actually issues; a “Show all types” expander covers edge cases.
- **Wallpapers**: new light/dark default wallpapers plus a custom image picker,
  a readability dim slider, and removal of the old gradient-background setting.
- **Real fonts**: Inter, Manrope, Lora and JetBrains Mono are bundled, with a
  preview picker instead of cycling.
- **Colour saturation slider** under Palette style; Vibrant is punchier too.
- “Allow online provider checks” switch in Security.

### Changed / fixed
- “Used by application” lists every installed app; it previously stopped at the
  first 30 alphabetically (A–G).
- Removed the Layout/source-view/touch-target switches and the dead language
  preference. The in-app viewer, top action button, phone-width column and
  tinted copy target are now the fixed behaviour.
- A title-only edit keeps an existing verification; changing the secret,
  provider, variant, type, account, category, expiry or extras clears it.
- Sessions are wiped on lock; imports merge with id remapping.

### Version
- `versionCode 4`, `versionName 1.3.0`.

## 1.2.0 — Motion, live sessions and portable backups

### Added
- **Motion system** (`ui/motion`): spring press compression on every pill, row,
  button and nav item; sliding capsule in the bottom navigation; staggered
  list/section entrances; animated counters, gauges, score ring and check marks;
  a scrambling secret reveal; a drifting ambient background; and breathing /
  rotating glyphs on the unlock screen.
- **Animation speed** setting (50–150%) in Settings → Interaction. It scales
  every transition, press bounce and reveal.
- **Live session dashboard**: the Session filter now lists active sessions with
  a countdown ring, entry names, target app, Inject/Inject & open and End. The
  target app opens after the clipboard hand-off, and session limits come from
  Settings.
- **Undo delete**: deleting an entry shows an undo banner for six seconds and
  restores it with the same id.
- **Portable backups**: exports now carry decrypted-in-memory secrets inside the
  passphrase envelope and re-encrypt on import, so a backup restores on a fresh
  install. Imports merge with id remapping instead of wiping the vault; old
  same-device backups still import.
- **Health score**: a 0–100 score ring plus severity filter chips and animated
  counts on the health report; the Scan button spins while it works.
- **Mesh labels**: node labels, tap-to-open, zoom reset, a legend and an animated
  draw-in. Previously the graph was unlabelled dots.
- **Compact vault rows** setting and a real canary-count toggle.
- **Deep-scan every provider** toggle, and a Settings switch for deny-by-default
  production entries.
- Password-strength meter on first-run setup.

### Fixed
- Editing an existing entry no longer re-encrypts the stored ciphertext as if it
  were a new secret (a title-only edit could previously corrupt the value).
  Secret fields stay blank with “leave blank to keep the current secret”.
- Swipe actions now match their labels: Reveal opens the detail pre-revealed,
  Edit opens the editor, Open opens the console link.
- Import merges instead of silently replacing, matching the settings copy.
- Health, history, mesh, canary events and composer screens now share the app
  background, headers and motion instead of stock Material scaffolds.

### Version
- `versionCode 3`, `versionName 1.2.0`.

## 1.1.0 — Finish the features that were already promised

### Added / completed
- **Credential health**: the linter now runs on unlock and on save, stores rule
  ids and remediation text, shows a populated health report, supports "Scan
  now" and per-finding dismissal, and adds checks for placeholders, short
  values, expiry, rotation age, JWT shape and low-alphabet secrets.
- **Time Machine**: entry history is reachable from entry detail, snapshots are
  only written when the secret or extras change, and versions can be restored
  with a confirmation dialog.
- **Access policies**: per-entry editor for business-hours windows, biometric
  confirmation, charging-only, rooted-device refusal and screenshot refusal.
  Reveal/copy now prompt for biometrics when required, and denial reasons are
  shown instead of failing silently.
- **Canary tripwires**: canaries can be created from Settings, appear in the
  vault with a badge, and the event screen now reads the real audit log.
- **Synthetic Composer**: composite entries can store a template and bindings,
  the detail screen is reachable, and generation renders real decrypted values
  with `{{binding.field}}` / `{{entry:ID:field}}` then copies them without
  persisting the artifact.
- **Derived tokens**: create a scoped child token with expiry and copy limit,
  see the lineage on the parent, enforce limits on copy, and revoke children.
- **Audit log**: lines are now sealed with the Android Keystore key instead of a
  hard-coded derivation key. Legacy lines remain readable.
- **Rebrand**: token prefix, verifier label (with legacy fallback), tombstone
  marker and internal comments now say OmniDex.
- **Docs/CI**: added a real README, rewrote AGENTS.md, removed the stale Flynx
  workflow and unused Node package, pinned build-tools 34.0.0.

### Removed
- The Air-Gapped Transfer stub, its settings toggle, and the fake `SyncCrypto`
  / `QrTransferCrypto` code. The encrypted file export remains the supported
  offline transfer path.

### Version
- `versionCode 2`, `versionName 1.1.0`.
