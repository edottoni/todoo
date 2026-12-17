package com.familia.tarefas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familia.core.ui.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val PT_BR = Locale("pt", "BR")
internal fun endIso(o: UiOccurrence) = o.endDateIso.ifBlank { o.dateIso }
internal fun shortDow(iso: String): String = runCatching { LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("EEE", PT_BR)).replace(".", "") }.getOrDefault("")
internal fun periodLabel(o: UiOccurrence): String = if (endIso(o) != o.dateIso) "${shortDow(o.dateIso)}–${shortDow(endIso(o))}" else ""

internal fun statusOf(o: UiOccurrence, mine: Boolean): Pair<String, TagTone> = when (o.status) {
    OccStatus.DONE -> "Concluída" to TagTone.Success
    OccStatus.AWAITING -> "Aguardando" to TagTone.Warning
    OccStatus.SKIPPED -> "Dispensada" to TagTone.Neutral
    OccStatus.PENDING -> (if (o.assigneeId == null) "Livre" else "Pendente") to (if (mine) TagTone.Brand else TagTone.Neutral)
}

@Composable
internal fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 10.dp, bottom = 28.dp), content = content)
}

/** Cartão de uma tarefa num dia/período, com o botão "Já fiz" quando a pessoa pode concluir. */
@Composable
internal fun OccCard(o: UiOccurrence, task: UiTask?, members: Map<String, UiMember>, meId: String, showDate: Boolean, canAct: Boolean, todayIso: String, onClick: () -> Unit, onDone: () -> Unit) {
    val a = o.assigneeId?.let { members[it] }
    val mine = o.assigneeId == meId
    val (label, tone) = statusOf(o, mine)
    val period = periodLabel(o)
    val meta = buildList {
        if (showDate) add(Fmt.day(o.dateIso))
        if (period.isNotEmpty()) add("período $period · vale qualquer dia")
        if (o.plannedAssigneeId != null && o.plannedAssigneeId != o.assigneeId) add("padrão: ${members[o.plannedAssigneeId]?.name ?: "—"}")
        if (!o.rejectReason.isNullOrBlank()) add("Rejeitada: ${o.rejectReason}")
        if (!o.note.isNullOrBlank()) add("📝 ${o.note}")
    }.joinToString(" · ")
    val extra = buildList {
        if (o.queuedToSend) add("pendente de envio" to TagTone.Blue)
        if (o.inReview) add("Em análise" to TagTone.Lavender)
    }
    val actionable = canAct && o.status == OccStatus.PENDING && !o.queuedToSend && o.dateIso <= todayIso
    val actionLabel = if (!actionable) null else when {
        mine -> "Já fiz ✓"
        o.assigneeId == null -> "Já fiz ✓ (assumir)"
        else -> "Já fiz ✓ (no lugar de ${a?.name ?: "outra pessoa"})"
    }
    TaskCard(
        name = (task?.name ?: "Tarefa") + (if (o.slotName.isNotBlank()) " · ${o.slotName}" else ""), emoji = task?.emoji ?: "📌", colorHex = task?.colorHex ?: "#D96552", meta = meta,
        memberName = a?.name, memberColor = a?.colorHex, mine = mine, statusLabel = label, statusTone = tone, done = o.status == OccStatus.DONE, extraTags = extra, onClick = onClick,
        actionLabel = actionLabel, onAction = if (actionable) onDone else null,
    )
}

internal fun eventLabel(s: EventStatus): Pair<String, TagTone> = when (s) {
    EventStatus.NONE, EventStatus.CONFIRMED -> "Em dia" to TagTone.Success
    EventStatus.NEEDED -> "Pendente" to TagTone.Warning
    EventStatus.RUNNING -> "Em andamento" to TagTone.Blue
    EventStatus.AWAITING -> "Aguardando confirmação" to TagTone.Lavender
    EventStatus.REJECTED -> "Rejeitada — revisar" to TagTone.Danger
}

@Composable
internal fun EventPreview(e: UiEventTask, task: UiTask?, members: Map<String, UiMember>, meId: String, onClick: () -> Unit) {
    val p = LocalPal.current
    val (label, tone) = eventLabel(e.status)
    val turn = e.turnMemberId?.let { members[it] }
    val total = e.checklist.size; val done = e.checklist.count { it.done }
    CCard(Modifier.padding(bottom = 10.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(parseColor(task?.colorHex).copy(alpha = 0.10f)), contentAlignment = Alignment.Center) { Text(task?.emoji?.ifBlank { "🧰" } ?: "🧰", fontSize = 25.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(task?.name ?: "Tarefa por uso", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.W800)
                Text(e.partName.ifBlank { "Por uso" } + " · última limpeza: ${Fmt.dateTime(e.lastCleanedIso)}", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        if (total > 0 && e.status != EventStatus.NONE && e.status != EventStatus.CONFIRMED) {
            Row(Modifier.fillMaxWidth().padding(top = 13.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text("Checklist", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.W700); Text("$done/$total", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.W700) }
            ProgressBar2(done.toFloat() / total, Modifier.padding(top = 5.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (turn != null) { Avatar(turn.name, turn.colorHex, 23.dp); Text(if (turn.id == meId) "É a sua vez" else "Vez de ${turn.name}", color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.W700) }
            }
            Tag(label, tone)
        }
    }
}

@Composable
internal fun SyncBanner(sync: SyncUiState, onRefresh: () -> Unit) {
    val p = LocalPal.current
    if (sync.pendingCount == 0 && sync.problemCount == 0 && sync.lastError.isNullOrBlank()) return
    CCard(Modifier.padding(bottom = 14.dp), background = if (sync.problemCount > 0 || !sync.lastError.isNullOrBlank()) p.amberSoft else p.blueSoft, border = false, padding = 13.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (sync.pendingCount > 0) Text("${sync.pendingCount} alteração(ões) aguardando envio", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W800)
                if (sync.problemCount > 0) Text("${sync.problemCount} com conflito ou recusa — veja no perfil", color = p.danger, fontSize = 12.sp)
                if (!sync.lastError.isNullOrBlank()) Text("Última tentativa: ${sync.lastError}", color = p.muted, fontSize = 12.sp)
            }
            TButton(if (sync.syncing) "…" else "Atualizar", onRefresh)
        }
    }
}
