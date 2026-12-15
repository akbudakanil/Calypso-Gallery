package org.fossify.gallery.helpers.operations

/**
 * Lightweight prompt selection from the journal. Runs before heavy startup reconciliation so the
 * interrupted-operation prompt is never held back by filesystem/metadata scanning or cleanup.
 */
internal object OperationRecoverySelection {

    internal fun selectPromptBatch(
        isVaultUnlocked: Boolean,
        promptedOperationIds: Set<String>
    ): OperationRecovery.PromptSelection {
        val resumable = OperationJournal.resumableItems()
        if (resumable.isEmpty()) return none()
        val batchCache = HashMap<String, BatchOperationInfo?>()
        val promptableItems = resumable.filter { item ->
            when (item.kind) {
                OperationJournal.KIND_ENCRYPT, OperationJournal.KIND_DECRYPT -> {
                    val batch = batchCache.getOrPut(item.operationId) {
                        OperationJournal.decodeBatch(item.batchPayload)
                    }
                    !(isVaultUnlocked && OperationJournal.isEncryptPhase2Wipe(item, batch))
                }
                // Plain COPY/MOVE/DELETE prompt on any app launch (no vault password needed to
                // resume); encrypted `.bin` items prompt too — answering Yes requests the unlock.
                // Already-verified move/restore sources are settled silently by reconciliation.
                OperationJournal.KIND_COPY, OperationJournal.KIND_MOVE,
                OperationJournal.KIND_DELETE,
                OperationJournal.KIND_RESTORE -> item.state != OperationJournal.STATE_VERIFIED
                else -> false
            }
        }
        if (promptableItems.isEmpty()) return none()
        val byOp = promptableItems.groupBy { it.operationId }
        val eligibleEntries = byOp.filter { (opId, _) -> opId !in promptedOperationIds }
        if (eligibleEntries.isEmpty()) return none()
        val selectedItems = eligibleEntries.values.flatten()
        val distinctKinds = selectedItems.map { it.kind }.distinct()
        val requiresVaultUnlock = selectedItems.any { item ->
            item.kind == OperationJournal.KIND_ENCRYPT ||
                item.kind == OperationJournal.KIND_DECRYPT ||
                item.sourcePath.endsWith(".bin") ||
                item.destPath.endsWith(".bin")
        }
        return OperationRecovery.PromptSelection(
            operationIds = eligibleEntries.keys.toSet(),
            items = selectedItems,
            mode = OperationRecovery.PromptMode.STANDARD,
            distinctKinds = distinctKinds,
            requiresVaultUnlock = requiresVaultUnlock
        )
    }

    internal fun selectLockedPendingSkipBatch(
        promptedOperationIds: Set<String>
    ): OperationRecovery.PromptSelection {
        val awaiting = OperationJournal.allItems().filter { item ->
            item.state == OperationJournal.STATE_AWAITING_SKIP_CONFIRM &&
                item.kind == OperationJournal.KIND_ENCRYPT &&
                item.operationId !in promptedOperationIds
        }
        if (awaiting.isEmpty()) return none()
        val byOp = awaiting.groupBy { it.operationId }
        return OperationRecovery.PromptSelection(
            operationIds = byOp.keys.toSet(),
            items = awaiting,
            mode = OperationRecovery.PromptMode.STANDARD,
            distinctKinds = listOf(OperationJournal.KIND_ENCRYPT),
            requiresVaultUnlock = true
        )
    }

    internal fun selectPromptSelection(
        isVaultUnlocked: Boolean,
        promptedOperationIds: Set<String>
    ): OperationRecovery.PromptSelection {
        val primarySelection = selectPromptBatch(isVaultUnlocked, promptedOperationIds)
        return if (primarySelection.mode == OperationRecovery.PromptMode.NONE && !isVaultUnlocked) {
            selectLockedPendingSkipBatch(promptedOperationIds)
        } else {
            primarySelection
        }
    }

    /**
     * Pending/active rows can be offered immediately from the journal. Copy/move/restore rows that
     * are already `VERIFIED` and only need their source settled are excluded from selection and
     * handled silently by startup reconciliation, so only wait for that pass when there is no
     * other actionable work.
     */
    internal fun shouldPromptBeforeMaintenance(selection: OperationRecovery.PromptSelection): Boolean {
        if (selection.mode == OperationRecovery.PromptMode.NONE || selection.items.isEmpty()) return false
        return selection.items.any { item ->
            when (item.state) {
                OperationJournal.STATE_PENDING,
                OperationJournal.STATE_IN_FLIGHT,
                OperationJournal.STATE_COPIED_UNVERIFIED,
                OperationJournal.STATE_WAITING_FOR_SPACE,
                OperationJournal.STATE_AWAITING_SKIP_CONFIRM,
                OperationJournal.STATE_DELETE_SKIPPED_APPROVED -> true
                OperationJournal.STATE_VERIFIED -> item.kind == OperationJournal.KIND_ENCRYPT ||
                    item.kind == OperationJournal.KIND_DECRYPT
                else -> false
            }
        }
    }

    private fun none(): OperationRecovery.PromptSelection =
        OperationRecovery.PromptSelection(
            operationIds = emptySet(),
            items = emptyList(),
            mode = OperationRecovery.PromptMode.NONE,
            distinctKinds = emptyList()
        )
}
