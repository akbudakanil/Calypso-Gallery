# Data-Integrity Fixes — 15 December 2026

> [!IMPORTANT]
> **DRAFT — publish together with the next release.**
> Prepared on 2026-12-15. The fixes below are on `main` and are not yet in a published
> download. Replace the fixed-version placeholders with the actual release version
> and date before publishing, and link this file from the release notes.

## Summary

A series of data-integrity problems around file operations was found and fixed on
2026-12-15. The most important user-visible risk was a **partially restored file**:
when the process died during a recycle-bin restore, the destination file could be
left truncated under its final name. A later manual restore then produced a healthy
`name (1).ext` copy next to the corrupt original, silently increasing the item
count by one.

These are local reliability bugs. They require a local file operation plus an
interruption or a race. There is no remote trigger. There is no evidence that
encryption was weakened or that unauthorized access was possible. The vault
format (`FGVLTENC` v1) is unchanged.

## Affected versions

- **Affected:** Calypso Gallery `1.3.1` (2026-12-14) and earlier unreleased main builds.
- **Fixed:** the next release after `1.3.1` (fill in the release version before publishing). Fixes are listed by commit below.

## What was fixed

### 1. Recycle-bin restore could leave a corrupt file under the final name

Plain restores streamed bytes directly to the destination path. If the process
died mid-copy, a truncated file remained under the final name. Restoring again
created a healthy alternative copy and left the truncated original in place.

Fix: restores now journal the batch (ADR 0003), stage bytes to a hidden
`.stage_*` file in the destination folder, verify size and fingerprint, and
commit with an atomic rename. A process death can only leave a hidden staging
orphan, which startup cleanup removes. Remaining files are offered for resume
in the interrupted-operation prompt instead of needing a fully manual redo.

Commits: `c351a8275` (journal, atomic staging, resume support), `d48ae430f` (delete journaling groundwork).

### 2. Skipped-file wipe could run without the operation lock

After encrypt/decrypt operations, the skipped-source wipe acquired the
foreground operation lock. If acquisition failed because another operation was
running, a fallback path ran the same wipe **without** the lock. Two operations
could therefore delete files at the same time.

Fix: the unlocked fallback was removed. The wipe now requires the lock and
shows the busy warning instead of running unlocked.

Commit: `928e1c79f`.

### 3. A second operation could be started while a first was in phase gaps

The single-owner foreground registry always prevented simultaneous writes.
But user flows release the lock between scan, conflict confirmation, and
transfer phases. A second operation started from another entry point (for
example an album shortcut) could slip into such a gap, fail later with a
generic error, or be interrupted without explanation.

Fix: every user-facing operation entry point now checks for a running
operation first and shows a detailed busy dialog instead of a generic failure.
Starting a new copy, move, delete, restore, encrypt, or decrypt operation while
one is running is rejected before anything is written.

Commits: `2e7a388a8`, `928e1c79f`, `3fe8545b6`.

### 4. Folder cleanup hardening and atomic conflict overwrite

Folder cleanup after encrypt, decrypt, move, and delete was hardened so that
only folders containing nothing but our own metadata files (`.nomedia`,
`.meta`, `.origin`, restore info) are removed. Surviving non-media files and
subfolders keep the folder alive. Conflict overwrites go through atomic
staging so no `.stage_*` residue remains in destination folders.

Commits: `f80819d80`, `70ce940ec`.

### 5. Related reliability fixes shipped with the same work

- Interrupted copy/move/delete/restore batches now prompt for resume on the
  next launch. Plain items resume without a vault password. Encrypted `.bin`
  items still unlock first (`0393bbd1e`, `d48ae430f`, `c351a8275`).
- Resume never re-asks file conflicts. Resolutions recorded before the first
  byte are authoritative (`90a45c207`).
- Theme, split-screen, and fold changes no longer destroy the host Activity
  mid-transfer. Recreation is deferred until the operation finishes (`aeef9d6e8`).
- The blocking progress dialog re-attaches after Activity recreation while
  the process stays alive (`0393bbd1e`).

### Regression tests added

- Decrypt into an existing target folder preserves pre-existing non-media files
  (`.txt`, `.keyx`), non-conflicting media, and subfolder content, in both the
  direct decrypt path and the resume path (`65a0ede78`).
- Restore resume completes remaining files, skips already-restored files, and
  leaves no staging orphans (`c351a8275`).
- Mixed encrypt/decrypt/delete journals surface in one resume prompt (`6e8245642`).

## Under investigation

One report is still open and is **not** claimed fixed by this document:

- During an album decrypt merged into an existing internal-storage folder, a
  small number of pre-existing non-media files were reported missing after the
  operation, while pre-existing media files remained. The core decrypt path
  and the resume path both preserve such files in regression tests. The
  remaining suspects are device-specific storage behavior and post-operation
  steps outside the core decrypt path. Reproduction with logcat capture is
  pending. Users who observe this should preserve the folder state and report
  the exact steps.

## What users should check after updating

1. **Interrupted plain restores.** If a restore was interrupted by process
   death in an affected version, look for a same-name pair where the plain
   name is corrupt or truncated and a `name (1).ext` copy is healthy. Verify
   the `(1)` copy opens correctly, then delete the corrupt original.
2. **Decrypt merge targets.** If files are missing from a folder that was used
   as a decrypt target, updating alone cannot bring them back. Check backups
   or other copies. The under-investigation note above applies.
3. **General backup advice.** Keep an independent backup of vault headers,
   keyfiles, and important plaintext folders. No gallery app can recover files
   that were never copied anywhere else.

## Publication checklist

- [ ] Fill in the fixed release version and date in this file.
- [ ] Remove the DRAFT banner.
- [ ] Add a short summary to `FORK_CHANGELOG.md` under the new release heading.
- [ ] Link this file from the GitHub release notes.
- [ ] Confirm the under-investigation item is either resolved or still accurately described.
