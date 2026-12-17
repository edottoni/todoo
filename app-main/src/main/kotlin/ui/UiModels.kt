package com.familia.tarefas.ui

/** Modelos da interface: telas recebem estes dados e expõem ações por lambdas (sem acesso direto ao banco). */
data class UiMember(val id: String, val name: String, val colorHex: String, val role: String, val active: Boolean)
data class UiTask(val id: String, val name: String, val emoji: String, val colorHex: String, val mode: String, val participantIds: List<String>, val confirmerIds: List<String>, val description: String)
enum class OccStatus { PENDING, AWAITING, DONE, SKIPPED }
data class UiOccurrence(
    val key: String, val taskId: String, val dateIso: String, val slotName: String, val assigneeId: String?, val plannedAssigneeId: String?, val status: OccStatus,
    val doneById: String?, val doneAtIso: String?, val rejectReason: String?, val note: String?, val inReview: Boolean, val queuedToSend: Boolean, val needsConfirm: Boolean,
    val rawKey: String, val version: Int, val endDateIso: String = "",
)
data class UiChecklistItem(val id: String, val text: String, val done: Boolean)
enum class EventStatus { NONE, NEEDED, RUNNING, AWAITING, REJECTED, CONFIRMED }
data class UiEventTask(
    val taskId: String, val cycleId: String?, val partName: String, val status: EventStatus, val turnMemberId: String?, val usesSinceLastClean: Int, val lastUsedIso: String?,
    val lastCleanedIso: String?, val rejectReason: String?, val checklist: List<UiChecklistItem>, val needsConfirm: Boolean, val pendingUses: Int, val submitQueued: Boolean,
    val version: Int, val performedById: String?, val submittedAtIso: String?,
)
data class UiProposal(
    val id: String, val taskId: String, val kind: String, val proposerId: String, val lines: List<String>, val status: String, val approvedIds: List<String>,
    val missingIds: List<String>, val rejectedIds: List<String>, val createdAtIso: String, val voteQueued: Boolean, val note: String?,
)
data class UiBalance(val taskId: String?, val memberId: String, val value: Int)
data class UiLedgerEntry(val id: String, val taskId: String, val memberId: String, val delta: Int, val originDateIso: String?, val reason: String?, val active: Boolean)
data class UiConfirmation(val id: String, val taskId: String, val decision: String, val dateIso: String?, val doneById: String?, val reason: String?, val createdAtIso: String)
data class SyncUiState(val lastSyncIso: String?, val pendingCount: Int, val problemCount: Int, val syncing: Boolean, val lastError: String?, val serverUpdatedIso: String?, val serverVersion: String?)
data class MeUi(val id: String, val name: String, val role: String, val siteUrl: String)
data class UiQueueItem(val opId: String, val label: String, val state: String, val error: String?, val target: String = "")
