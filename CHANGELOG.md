# Changelog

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
