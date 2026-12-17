package com.familia.tarefas.ui

import com.familia.core.data.*
import com.familia.core.ui.Fmt
import org.json.JSONArray
import org.json.JSONObject

private val WD = listOf("dom", "seg", "ter", "qua", "qui", "sex", "sáb")

private fun wdText(c: JSONObject): String {
    val a: JSONArray = c.optJSONArray("weekdays") ?: return "Todos os dias"
    val l = (0 until a.length()).map { a.getInt(it) }.sorted()
    return when {
        l.size == 7 -> "Todos os dias"
        l == listOf(1, 2, 3, 4, 5) -> "Segunda a sexta"
        l == listOf(0, 6) -> "Fins de semana"
        else -> l.joinToString(", ") { WD[it] }
    }
}

/** Resumo curto do jeito que a tarefa funciona (vem da configuração do site). */
fun describeTask(t: TaskE): String = runCatching {
    val c = JSONObject(t.config)
    if (t.mode == "event") return@runCatching "Por uso · cada uso abre uma limpeza e a vez alterna"
    val segs = c.optJSONArray("segments")
    val type = if (segs != null && segs.length() > 0) segs.getJSONObject(segs.length() - 1).optString("type", "rotation") else "manual"
    val pat = when (type) { "rotation" -> "revezamento"; "fixed" -> "pessoa fixa"; "weekday" -> "por dia da semana"; else -> "manual" }
    val slots = c.optJSONArray("slots")
    val names = if (slots != null) (0 until slots.length()).map { slots.getString(it) }.filter { it.isNotBlank() } else emptyList()
    val groups = c.optJSONArray("groups")
    val per = if (groups != null && groups.length() > 0) " · períodos: " + (0 until groups.length()).joinToString(" | ") { i -> val g = groups.getJSONArray(i); (0 until g.length()).joinToString("+") { WD[g.getInt(it)] } } else ""
    wdText(c) + per + (if (names.isNotEmpty()) " · " + names.joinToString(" / ") else "") + " · " + pat
}.getOrDefault("")

fun MemberE.toUi() = UiMember(id, displayName, color, role, active)
fun TaskE.toUi() = UiTask(id, name, emoji, color, mode, participants.split(",").filter { it.isNotBlank() }, confirmers.split(",").filter { it.isNotBlank() }, describeTask(this))

fun OccE.toUi(ops: List<OpE>): UiOccurrence {
    val k = "$taskId|$key"
    val queued = ops.any { it.state == "pending" && it.targetKey in listOf(k, "confirm:$k", "markdone:$k") }
    return UiOccurrence(
        key = k, taskId = taskId, dateIso = date, slotName = slotName, assigneeId = effectiveMemberId, plannedAssigneeId = plannedMemberId,
        status = when (status) { "done" -> OccStatus.DONE; "awaiting" -> OccStatus.AWAITING; "skipped" -> OccStatus.SKIPPED; else -> OccStatus.PENDING },
        doneById = completedBy, doneAtIso = completedAt, rejectReason = rejectReason, note = note, inReview = inReview || ops.any { it.state == "pending" && it.targetKey == "propose:$k" },
        queuedToSend = queued, needsConfirm = needsConfirm, rawKey = key, version = version, endDateIso = endDate.ifBlank { date },
    )
}

fun ApplianceE.toUi(items: List<ChecklistE>, ops: List<OpE>, done: (ChecklistE) -> Boolean): UiEventTask {
    val st = when (status) { "needed" -> EventStatus.NEEDED; "running" -> EventStatus.RUNNING; "awaiting" -> EventStatus.AWAITING; "rejected" -> EventStatus.REJECTED; "confirmed" -> EventStatus.CONFIRMED; else -> EventStatus.NONE }
    return UiEventTask(
        taskId = taskId, cycleId = cycleId, partName = partName, status = st, turnMemberId = responsibleId ?: nextResponsibleId, usesSinceLastClean = usageCount,
        lastUsedIso = lastUsedAt, lastCleanedIso = lastCleanedAt, rejectReason = rejectReason,
        checklist = items.filter { it.cycleId == cycleId }.sortedBy { it.position }.map { UiChecklistItem(it.itemId, it.description, done(it)) },
        needsConfirm = needsConfirm, pendingUses = ops.count { it.state == "pending" && it.type == "event.use" && it.targetKey == "use:$taskId" },
        submitQueued = ops.any { it.state == "pending" && it.targetKey == "evdone:$taskId" } || ops.any { it.state == "pending" && it.targetKey == "confirm:$cycleId" },
        version = version, performedById = performedBy, submittedAtIso = submittedAt,
    )
}

fun ProposalE.toUi(name: (String) -> String, ops: List<OpE>): UiProposal {
    val cons = runCatching { JSONObject(consensus) }.getOrNull()
    fun ids(k: String): List<String> = cons?.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    val lines = runCatching {
        val items = JSONObject(payload).getJSONArray("items")
        (0 until items.length()).map { i -> val o = items.getJSONObject(i); "${Fmt.day(o.getString("key").take(10))}: ${name(o.getString("fromMemberId"))} → ${name(o.getString("toMemberId"))}" }
    }.getOrDefault(emptyList())
    return UiProposal(id, taskId, kind, proposerId, lines, status, ids("approved"), ids("missing"), ids("rejected"), createdAt, ops.any { it.state == "pending" && it.targetKey == "vote:$id" }, note)
}

fun LedgerE.toUi() = UiLedgerEntry(id, taskId, memberId, delta, if (kind == "cover") originKey.take(10) else null,
    if (kind == "cover") (if (delta > 0) "Fez no dia de outra pessoa" else "Fizeram no seu dia") else (reason ?: "Ajuste do administrador"), status == "active")

fun ConfirmationE.toUi() = UiConfirmation(id, taskId, decision, if (kind == "occurrence") ref.take(10) else null, cleanedBy, reason, createdAt)
fun BalanceE.toUi() = UiBalance(taskId, memberId, balance)
