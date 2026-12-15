# Security Advisory Draft — Data-Loss Risks in File Operations

> [!IMPORTANT]
> **DRAFT — publish together with the next release.**
> Prepared on 2026-12-15. Fill in the fixed release version and date before
> publishing, remove this banner, and link this file from the release notes.
> A separate advisory for the 30-minute background privacy-curtain issue
> fixed in `1.3.1` will be published independently.

## Summary

Calypso Gallery `1.3.1` and earlier contain local data-integrity bugs in file
operations. In specific interruption and race conditions, files could be
left truncated, duplicated, or deleted without the user understanding why.
No remote attacker is involved. Encryption itself was not weakened.

The fixes are included in the next release after `1.3.1`
(fixed version: pending — fill in before publishing).

## Impact

An affected user could lose data in these situations:

- A recycle-bin restore interrupted by process death could leave a truncated
  file under its final name. Restoring again created a healthy
  `name (1).ext` copy next to the corrupt original.
- Cleanup of skipped files after encrypt/decrypt could run without the
  foreground operation lock while another operation was active.
- Folder cleanup around empty folders was not hardened enough. Non-media
  files and subfolders in affected folders could be put at risk.

## What users should do

1. Update to the first release containing these fixes as soon as it is available.
2. After interrupted restores in affected versions, check for a corrupt file
   next to a healthy `(1)` copy. Verify the `(1)` copy opens correctly, then
   delete the corrupt original.
3. Keep independent backups of important media, vault headers, and keyfiles.
   Updating prevents future loss. It cannot recover files that were already
   deleted or truncated.

## Fixed in

- Atomic staging plus journal resume for recycle-bin restores (`c351a8275`).
- Skipped-file wipe now requires the operation lock (`928e1c79f`).
- Second operations are blocked with a detailed warning while another
  operation is running (`2e7a388a8`, `928e1c79f`, `3fe8545b6`).
- Folder cleanup and atomic conflict overwrite hardening (`f80819d80`, `70ce940ec`).
- Interrupted operations resume from the journal without re-asking conflicts
  (`0393bbd1e`, `d48ae430f`, `90a45c207`).

## Still under investigation

One report is not yet diagnosed: a small number of pre-existing non-media
files were reported missing from an existing folder after an album decrypt
merge on device. The core decrypt path and the resume path preserve such
files in regression tests. This advisory does not claim a fix for that
specific report until the root cause is isolated.

## Timeline

- 2026-12-15: Fixes landed on `main`. Regression tests added.
- Next release: Fixes become available to users. This advisory is published.
