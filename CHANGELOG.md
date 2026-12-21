# Changelog

## 1.25.0 — Recent filter and direction-aware tabs

### Added
- **Recent** vault filter: shows entries ordered by last copied, falling back to
  last updated, so frequently used credentials rise to the top.
- Pure `VaultSort` helper with unit tests for Recent and pinned ordering.

### Changed
- Tapping a bottom-navigation tab now slides in the correct direction based on
  tab order, matching swipe navigation instead of always pushing right.

### Version
- `versionCode 26`, `versionName 1.25.0`.

## 1.24.0 — Key-buffer cleanup and envelope validation

### Security
- Export/import PBKDF2-derived key bytes are zeroed after use.
- Password character arrays are zeroed immediately after master-key derivation.
- Imported export envelopes must have a 16-byte salt, 12-byte IV and non-empty
  ciphertext before PBKDF2 runs; malformed sizes are rejected.
- Canary generation reuses one `SecureRandom` instead of creating one per
  character.

### Verified
- HTTPS-only viewer, policy re-evaluation, PBKDF2 iteration caps, audit cache
  clearing, cookie opt-in and clipboard-on-lock wipe remain in place.

### Version
- `versionCode 25`, `versionName 1.24.0`.

## 1.23.0 — Favourites filter and lock clipboard wipe

### Added
- **Favourites** filter chip in the vault, with a filter-aware empty state.
- The provider card shows **“matched from title”** when auto-detection filled it,
  and clears that hint when the provider is chosen manually.

### Security
- Locking the vault now clears the clipboard only if it still contains the last
  copied OmniDex secret, so unrelated clipboard content is untouched.

### Version
- `versionCode 24`, `versionName 1.23.0`.

## 1.22.0 — HTTPS-only viewer and live policy checks

### Security
- The in-app viewer now follows **HTTPS only**. A shared, unit-tested
  `WebLinkPolicy` rejects http, file, content and javascript links, and the
  unused external `ACTION_VIEW` path was removed.
- Context-sensitive access policies (time window, charging, rooted device,
  screenshots allowed) are no longer served from the 30-second cache; they are
  re-evaluated on every access.
- Verifying an unsaved entry now evaluates that entry's own policies too, so a
  policy set in the editor cannot be bypassed by the pre-save network check.

### Verified
- 1.21 PBKDF2 key-spec clearing and failed-unlock key zeroing are present.
- 1.20 audit-cache clearing, synchronized audit I/O and off-main-thread Canary
  loading are present.
- The cookie option remains under Settings → Security, off by default.

### Version
- `versionCode 23`, `versionName 1.22.0`.

## 1.21.0 — Key-derivation cleanup and Canary skeleton

### Security
- PBKDF2 `PBEKeySpec` is cleared after derivation, so the password copy does
  not linger after unlock.
- Failed password attempts zero the derived key before returning.
- Verified the 1.20 audit cache clear, synchronized audit I/O and Canary
  off-main-thread loading remain in place.

### UI
- Canary Events now shows a shimmer skeleton while the sealed log loads,
  matching History, instead of a bare text line.
- The used-by app icon in vault rows now has an accessibility label naming the
  app, so screen readers announce which app uses the credential.

### Version
- `versionCode 22`, `versionName 1.21.0`.

## 1.20.0 — Audit-memory and Canary-load hardening

### Security
- The decrypted audit-event cache is now cleared on lock, so entry titles from
  History do not linger in memory after the vault locks.
- Audit log writes/reads/clears are synchronized, preventing cache/file races.
- Stored PBKDF2 iteration counts are capped at 600k, matching the export
  envelope limit.

### Fixed
- Canary Events no longer decrypts the audit log on the main thread; it loads on
  `Dispatchers.IO` and shows a reading state first.

### Version
- `versionCode 21`, `versionName 1.20.0`.

## 1.19.0 — History loads without freezing

### Fixed
- History no longer decrypts the entire audit log on the main thread while
  swiping/tapping into the tab. Log reading and parsing now run on
  `Dispatchers.IO`, with a shimmer placeholder until ready.
- Decrypted audit events are cached until the next log write, so revisiting
  History is instant instead of decrypting every line again.

### Added
- A pure `AuditLogParser` with unit tests for malformed lines and the Security /
  Verification / Changes filters.

### Version
- `versionCode 20`, `versionName 1.19.0`.

## 1.18.0 — Import and root-check hardening

### Security
- Bounded, streaming copies for custom wallpapers (25 MB) and custom logos
  (8 MB); oversized files are rejected without leaving partial data.
- Backup file imports are capped at 32 MB before decoding, preventing a
  user-selected file from exhausting memory.
- Export envelope iteration counts are clamped to a sane range on import.
- `RootDetector` no longer risks a crash when `/data/local.prop` exists but is
  unreadable.
- Audit-log clearing is serialized with appends.

### Verified
- The **Save website data & cookies** option remains under Settings → Security,
  off by default, and clears WebView cookies/site storage when disabled.

### Version
- `versionCode 19`, `versionName 1.18.0`.

## 1.17.0 — Provider auto-detect and no-key form cleanup

### Added
- Typing a provider name at the start of the title on a new entry now selects
  that provider automatically and shows its logo in the provider section.
  Prefixes are accepted once unique (for example “OpenC” → OpenCode); ambiguous
  prefixes wait for more characters.
- Confirmed the **Save website data & cookies** toggle is present at
  Settings → Security (off by default; clears WebView cookies/site data when off).

### Changed
- When **No key or token** is enabled, the “Where it was generated” and
  “Documentation” fields are hidden with the secret field.

### Version
- `versionCode 18`, `versionName 1.17.0`.

## 1.16.0 — Icon-coloured vault pills

### Changed
- Vault rows now take a low-opacity tint from the provider/app icon colour,
  DubTonic-style, instead of staying uniformly neutral. The glass, border and
  black/white text are unchanged; unknown providers use the current accent.
- Works with both clear light glass and smoked dark glass.

### Version
- `versionCode 17`, `versionName 1.16.0`.

## 1.15.0 — Used-by app icon beside trust badge

### Added
- New Appearance setting **Show used-by app icon in vault**, on by default. When
  an entry has an Android app selected under “Used by Android app”, that app’s
  real launcher icon appears in the vault row beside the verification badge.
  The setting can be turned off to keep rows minimal.

### Version
- `versionCode 16`, `versionName 1.15.0`.

## 1.14.0 — Black/white text and smoked glass

### Changed
- Default text is now **black in light mode and white in dark mode** for titles,
  body, settings, chips and buttons. Secondary text is the same colour at 66%
  alpha. Accent hues remain on icons, navigation marks and brand logos.
- Dark-mode surfaces now use a **smoked, accent-tinted glass**: the bottom bar,
  floating button and cards mix a low-opacity accent into a dark tint instead of
  staying plain black. Light mode keeps the clear frosted glass.
- Primary buttons, nav labels, section titles and selected pills now use the
  neutral black/white text colour rather than accent-coloured text.

### Version
- `versionCode 15`, `versionName 1.14.0`.

## 1.13.0 — OpenCode provider

### Added
- **OpenCode** in the provider catalog, with the official mark, AI category,
  OpenCode console/docs links, a curated “how to get a key” guide, and API-key
  entry type. It appears in provider search/pages and the new-entry picker.

### Version
- `versionCode 14`, `versionName 1.13.0`.

## 1.12.0 — Verification filters and honest empty states

### Added
- Vault filter chips for **Verified** and **Needs review**. The vault subtitle
  now shows the verified count when there is one.
- Empty states now explain the active filter and offer **Clear search** or
  **Show all entries** instead of a single generic “no matches” message.

### Changed
- Re-checking verification on a biometric-protected entry now prompts for
  authentication first; a successful prompt allows the live provider check
  instead of silently downgrading to a partial result. Policy-denied entries
  cannot be re-checked.
- Audit log appends are serialized, so concurrent writes cannot corrupt the
  sealed log.

### Version
- `versionCode 13`, `versionName 1.12.0`.

## 1.11.0 — Security audit hardening

### Security
- **Access-policy enforcement** now covers the paths that previously bypassed it:
  pre-save verification (no provider request when biometric/policy blocks),
  session injection, composer secret resolution, and vault export. Export skips
  policy-protected entries and reports the count.
- **Biometric-protected non-secret entries** no longer auto-load their value in
  entry detail or prefill it in the editor; reveal requires the prompt.
- **In-app browser hardened**: http(s) only, JavaScript off, file/content access
  off, geolocation off, third-party cookies off, cleartext traffic disabled,
  no redirects, and cookies/site storage cleared unless the new setting is on.
- **Reset vault** now clears settings, audit log, custom wallpapers/logos,
  WebView data and image caches instead of leaving remnants.
- **Custom logo path traversal fixed**: imported `custom:` brand ids can no
  longer resolve files outside `custom_logos`.
- **PBKDF2 hardening**: new vaults use 210,000 iterations; new export envelopes
  carry their own iteration count (210k) and still open old 150k envelopes.
- **Audit log rotation** caps the sealed log at 512 KB; unused, unbound session
  keys were removed from session tokens.
- Custom wallpaper imports are capped at 25 MB and written via a temp file.

### Added
- **Save website data & cookies** setting in Security. Off by default; when on,
  the console viewer keeps cookies/local storage so provider logins survive.
  Turning it off clears cookies and site data and disables acceptance.

### Residual risk
- Biometric unlock remains a UI gate: the master-key wrap uses a device-bound,
  non-auth Keystore key. A fully cryptographic biometric binding needs an
  auth-bound key + CryptoObject migration and is not included here.
- Vaults created before 1.11 keep their original 100,000 PBKDF2 iterations.

### Version
- `versionCode 12`, `versionName 1.11.0`.

## 1.10.0 — Glass controls

### Changed
- Primary buttons, add pills, selected type pills, selected tags, segmented
  thumbs and session selections now use the same neutral frosted surface as the
  navigation bar and floating button. Their text/icons carry the accent hue
  instead of filling whole surfaces with colour.
- This completes the “colour only text and navigation marks” pass. Wallpaper,
  cards and controls stay neutral glass.

### Version
- `versionCode 11`, `versionName 1.10.0`.

## 1.9.0 — One glass language, hue accents and honest key creation

### Added
- **Used by website** and **Used by desktop application** fields in the editor,
  shown in entry detail and included in search.
- “Create new key” opens the provider's create-key/console page. It appears only
  for Token and API entries; the fake random-token generator is gone from both
  the editor and detail page.

### Changed
- The whole app now uses the same neutral frosted-glass surfaces as the bottom
  navigation and floating add button. Colour is applied only to text, labels,
  icons and navigation marks.
- Accent palette replaced with the supplied hues: saturated red, orange, yellow,
  green and blue (plus mono/dynamic).
- Saturation slider removed. Surfaces no longer pick up the accent tint, and the
  “Match app page to icon colors” setting is gone.
- Default surface/navigation transparency raised slightly for a glassier look.

### Version
- `versionCode 10`, `versionName 1.9.0`.

## 1.8.0 — Keyboard-safe auth, real icons and unmuted colour

### Added
- `{OmniDEX}` wordmark above the key/orbit on the setup and unlock screens.
- Real launcher icons on the homepage: the wordmark uses the app's own icon, and
  entries for installed consumer apps (Spotify, Slack, Discord, GitHub, Notion,
  Figma, Telegram, PayPal, etc.) use the actual app icon instead of a glyph.
- Focused text fields scroll above the keyboard automatically; auth and editor
  screens add IME padding.

### Fixed
- Saturation was being softened by the tone curve and clamped to a muted result.
  The damping is gone; accents reach full saturation, surfaces pick up visible
  colour, and text is accent-tinted. The slider now runs 50–250% and changes the
  whole UI, not just a hidden accent value.

### Version
- `versionCode 9`, `versionName 1.8.0`.

## 1.7.0 — Remove the fake scoped-token feature

### Removed
- The derived/scoped token UI, badge, lineage list, revocation buttons and
  HMAC generator. It only enforced a copy counter on the child entry; reveal,
  session injection, export and composer bypassed it, the “scope” was never
  read, and no provider accepted the value. Existing child entries remain as
  ordinary secret entries.
- Mesh no longer draws “derives from” edges; it uses shared apps, categories and
  rotation timing instead.

### Verified
- Audited the remaining Settings entries: every visible switch/slider changes
  behaviour. No inert setting was left to delete.

### Version
- `versionCode 8`, `versionName 1.7.0`.

## 1.6.0 — Navigation fix, brand wordmark and movable add button

### Added
- **{OmniDEX} wordmark** on the vault screen with the app icon and DEX in gold.
  The launcher name is now `{OmniDEX}`.
- **How to** button on the entry editor (upper right) opens a provider guide
  sheet with steps and official links without leaving the form.
- New-entry background is tinted with the selected service's icon colour.

### Fixed
- The bottom navigation no longer overflows: items now use exact measured
  widths, so History/Activity and the last tab are fully tappable.
- Settings moved to the upper-right gear on Vault, Groups, Insights and History.
  Settings has a back arrow and its own nav indicator is removed. Bottom nav is
  now Vault, Groups, Insights, History.
- Floating add button is larger (66 dp) and can be dragged anywhere on screen;
  its action menu follows the button and opens above or below it as space allows.

### Version
- `versionCode 7`, `versionName 1.6.0`.

## 1.5.0 — Provider guide pages

### Added
- **Provider detail page** with a plain-language description of the service,
  what credential it issues, step-by-step instructions for getting it, security
  notes and official console/docs links. An “Add a {provider} entry” button
  starts the editor pre-pointed at that provider.
- The provider directory now opens the guide instead of adding immediately;
  “No provider” still starts a free-form entry.
- Curated guides for OpenAI, Anthropic, Gemini, GitHub, AWS, Stripe, Slack,
  Discord, Spotify, Supabase, Firebase, Vercel, Cloudflare, Twilio, Hugging
  Face, OpenRouter, Figma, Notion, MongoDB, PayPal, Telegram, Groq, DeepSeek,
  Mistral, Cohere, xAI, n8n and OpenStreetMap; other providers get a
  category-aware guide generated from their catalog metadata.

### Version
- `versionCode 6`, `versionName 1.5.0`.

## 1.4.0 — Floating add, glass pages and no-provider entries

### Added
- **“No provider” and “No key or token”** in the editor. Tapping No provider hides
  the provider/variant/extra fields; No key/token hides the secret field and
  marks the entry as intentionally secret-free (copy/reveal hidden).
- **Provider extra fields are now rendered** (AWS secret key, Slack app ID,
  Twilio Account SID, etc.), so provider profiles are actually usable.
- **Circular floating add button** in the bottom-right, styled like the nav
  glass. It expands upward into New API key, Token, Secret, Note, Link, AI
  context and Search providers.
- **Provider directory page** with search, category chips, “No provider” and a
  direct add action; reachable from the FAB and Categories.
- **Insights page** (verification score, expiring, canaries, categories, top
  providers, recent entries) and **Activity page** (filterable audit trail).
- Navigation now has five tabs: Vault, Categories, Insights, Activity, Settings.
- **Exit confirmation** setting; back button/gesture asks before closing OmniDex.
- **Surface transparency** and **navigation transparency** sliders.
- Dark default wallpaper rebuilt from the supplied olive-black image.

### Changed
- Removed Palette style entirely. The saturation slider now runs 50–250% and
  also tints text toward the accent at high values, so light and dark themes can
  be pushed very saturated.
- Accent changes now repaint more of the app: tinted rows, stronger accent wash,
  tinted glass, nav and softer fills.
- Surface shading is fixed at 64%; its slider is gone.
- Top-right + button removed; add lives in the floating glass button.
- Saturation reset/transparency reset included in Reset appearance.

### Version
- `versionCode 5`, `versionName 1.4.0`.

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
