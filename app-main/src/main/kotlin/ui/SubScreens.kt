package com.familia.tarefas.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familia.core.ui.*

@Composable
private fun DecisionInfo(queue: List<UiQueueItem>, target: String, onDiscard: (String) -> Unit) {
    val queued = queue.any { it.state == "pending" && it.target == target }
    val bad = queue.lastOrNull { it.state != "pending" && it.target == target }
    if (queued) Row(Modifier.padding(top = 10.dp)) { Tag("Decisão pendente de envio — ainda NÃO confirmada no servidor", TagTone.Blue) }
    if (bad != null) {
        Feedback("O registro mudou no servidor: ${bad.error ?: "não foi possível aplicar sua decisão"}")
        TButton("Descartar minha decisão e atualizar", { onDiscard(bad.opId) })
    }
}

@Composable
fun SubConfirmScreen(
    me: MeUi, members: Map<String, UiMember>, tasks: Map<String, UiTask>, awaiting: List<UiOccurrence>, awaitingEvents: List<UiEventTask>, recent: List<UiConfirmation>, queue: List<UiQueueItem>, sync: SyncUiState,
    onConfirmOcc: (UiOccurrence) -> Unit, onRejectOcc: (UiOccurrence) -> Unit, onConfirmEvent: (UiEventTask) -> Unit, onRejectEvent: (UiEventTask) -> Unit, onDiscard: (String) -> Unit, onRefresh: () -> Unit,
) {
    val p = LocalPal.current
    val total = awaiting.size + awaitingEvents.size
    ScreenColumn {
        ScreenTitle("Confirmar", eyebrow = "olá, ${me.name.substringBefore(' ')}", subtitle = "Confira o que as pessoas marcaram como feito.")
        SyncBanner(sync, onRefresh)
        CCard(Modifier.padding(bottom = 22.dp), background = p.lavenderSoft, border = false, padding = 20.dp) {
            Text("SUA FILA", color = p.lavenderFg, fontSize = 11.sp, fontWeight = FontWeight.W800, letterSpacing = 1.2.sp)
            Text(if (total == 0) "Nada para confirmar. ✨" else "$total para conferir", color = p.text, fontSize = 24.sp, fontWeight = FontWeight.W900, modifier = Modifier.padding(top = 5.dp))
            Text("Confirmar valida a tarefa; rejeitar devolve para a pessoa refazer.", color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }
        SectionHeader("Para confirmar", "$total")
        if (total == 0) EmptyState("✅", "Tudo conferido", "Quando alguém concluir uma tarefa sua, ela aparece aqui.")
        awaiting.forEach { o ->
            val t = tasks[o.taskId]; val target = "confirm:${o.key}"; val queued = queue.any { it.state == "pending" && it.target == target }
            CCard(Modifier.padding(bottom = 12.dp)) {
                Text((t?.emoji ?: "📌") + " " + (t?.name ?: "") + if (o.slotName.isNotBlank()) " · ${o.slotName}" else "", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.W800)
                Text("Dia ${Fmt.day(o.dateIso)}" + (periodLabel(o).let { if (it.isNotEmpty()) " · período $it" else "" }), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(members[o.doneById]?.name, members[o.doneById]?.colorHex, 26.dp)
                    Text("${members[o.doneById]?.name ?: "Alguém"} marcou como feito · ${Fmt.dateTime(o.doneAtIso)}", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W700)
                }
                if (o.assigneeId != null && o.doneById != o.assigneeId) Text("Era o dia de ${members[o.assigneeId]?.name ?: "—"} (o saldo será ajustado ao confirmar).", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                DecisionInfo(queue, target, onDiscard)
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PButton("Confirmar", { onConfirmOcc(o) }, Modifier.weight(1f), icon = "✓", enabled = !queued)
                    PButton("Rejeitar…", { onRejectOcc(o) }, Modifier.weight(1f), variant = BtnVariant.Outline, enabled = !queued)
                }
            }
        }
        awaitingEvents.forEach { e ->
            val t = tasks[e.taskId]; val target = "confirm:${e.cycleId}"; val queued = queue.any { it.state == "pending" && it.target == target }
            CCard(Modifier.padding(bottom = 12.dp)) {
                Text((t?.emoji ?: "🧰") + " " + (t?.name ?: "") + (e.partName.takeIf { it.isNotBlank() }?.let { " — $it" } ?: ""), color = p.text, fontSize = 16.sp, fontWeight = FontWeight.W800)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val who = members[e.performedById ?: e.turnMemberId]
                    Avatar(who?.name, who?.colorHex, 26.dp); Text("${who?.name ?: "Alguém"} enviou a limpeza · ${Fmt.dateTime(e.submittedAtIso)}", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W700)
                }
                if (e.checklist.any { it.done }) Text("Checklist enviado", color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.W800, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                if (e.checklist.any { it.done }) e.checklist.forEach { Text((if (it.done) "☑  " else "☐  ") + it.text, color = p.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                DecisionInfo(queue, target, onDiscard)
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PButton("Confirmar", { onConfirmEvent(e) }, Modifier.weight(1f), icon = "✓", enabled = !queued)
                    PButton("Rejeitar…", { onRejectEvent(e) }, Modifier.weight(1f), variant = BtnVariant.Outline, enabled = !queued)
                }
            }
        }
        if (recent.isNotEmpty()) {
            SectionHeader("Já conferidas")
            recent.take(5).forEach { c ->
                CCard(Modifier.padding(bottom = 8.dp), padding = 13.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(tasks[c.taskId]?.name ?: "", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.W700); Text((c.dateIso?.let { "Dia ${Fmt.day(it)} · " } ?: "") + Fmt.dateTime(c.createdAtIso), color = p.muted, fontSize = 11.sp) }
                        Tag(when (c.decision) { "accept" -> "Confirmada"; "reject" -> "Rejeitada"; else -> "Marcada" }, if (c.decision == "reject") TagTone.Danger else TagTone.Success)
                    }
                }
            }
        }
    }
}

@Composable
fun SubDaysScreen(
    members: Map<String, UiMember>, tasks: Map<String, UiTask>, pending: List<UiOccurrence>, events: List<UiEventTask>, queue: List<UiQueueItem>, todayIso: String, sync: SyncUiState,
    onNudgeOcc: (UiOccurrence) -> Unit, onMarkDone: (UiOccurrence) -> Unit, onNudgeEvent: (UiEventTask) -> Unit, onMarkEventDay: (UiEventTask) -> Unit, onRefresh: () -> Unit,
) {
    val p = LocalPal.current
    ScreenColumn {
        ScreenTitle("Dias", eyebrow = "acompanhamento", subtitle = "Avise quem precisa fazer ou marque o dia como feito sem o usuário registrar.")
        SyncBanner(sync, onRefresh)
        SectionHeader("Tarefas por uso")
        if (events.isEmpty()) EmptyState("🧰", "Nenhuma tarefa por uso", "As tarefas que você confirma aparecem aqui.")
        events.forEach { e ->
            val t = tasks[e.taskId]; val nTarget = "nudge:${e.taskId}"; val wTarget = "washed:${e.taskId}"
            val nQueued = queue.any { it.state == "pending" && it.target == nTarget }; val nErr = queue.lastOrNull { it.state != "pending" && it.target == nTarget }
            val wQueued = queue.any { it.state == "pending" && it.target == wTarget }
            val (label, tone) = eventLabel(e.status)
            CCard(Modifier.padding(bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text((t?.emoji ?: "🧰") + " " + (t?.name ?: ""), color = p.text, fontSize = 16.sp, fontWeight = FontWeight.W800); Text("Vez de ${members[e.turnMemberId]?.name ?: "—"}", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp)) }
                    Tag(label, tone)
                }
                if (nQueued) Row(Modifier.padding(top = 8.dp)) { Tag("lembrete pendente de envio", TagTone.Blue) }
                if (nErr != null) Feedback(nErr.error ?: "Não foi possível enviar o lembrete.")
                val canNudge = e.status != EventStatus.AWAITING
                val open = e.status == EventStatus.NEEDED || e.status == EventStatus.RUNNING || e.status == EventStatus.REJECTED
                Row(Modifier.fillMaxWidth().padding(top = 13.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PButton(if (open) "Notificar de novo" else "Notificar", { onNudgeEvent(e) }, Modifier.weight(1f), icon = "🔔", variant = BtnVariant.Soft, enabled = canNudge && !nQueued)
                    PButton(if (wQueued) "Pendente…" else "Marcar dia feito", { onMarkEventDay(e) }, Modifier.weight(1f), variant = BtnVariant.Outline, enabled = !wQueued)
                }
            }
        }
        SectionHeader("Dias pendentes", "${pending.size}")
        if (pending.isEmpty()) EmptyState("🎉", "Nenhum dia pendente", "Quando houver um dia sem registro, ele aparece aqui.")
        pending.forEach { o ->
            val t = tasks[o.taskId]; val a = o.assigneeId?.let { members[it] }
            val nTarget = "nudge:${o.key}"; val mTarget = "markdone:${o.key}"
            val nQueued = queue.any { it.state == "pending" && it.target == nTarget }; val nErr = queue.lastOrNull { it.state != "pending" && it.target == nTarget }
            val mQueued = queue.any { it.state == "pending" && it.target == mTarget }
            TaskCard(
                name = (t?.name ?: "Tarefa") + (if (o.slotName.isNotBlank()) " · ${o.slotName}" else ""), emoji = t?.emoji ?: "📌", colorHex = t?.colorHex ?: "#D96552",
                meta = Fmt.day(o.dateIso) + (periodLabel(o).let { if (it.isNotEmpty()) " · período $it" else "" }), memberName = a?.name, memberColor = a?.colorHex, mine = false,
                statusLabel = if (endIso(o) < todayIso) "Atrasada" else "Pendente", statusTone = if (endIso(o) < todayIso) TagTone.Danger else TagTone.Warning,
                extraTags = buildList { if (nQueued) add("lembrete pendente" to TagTone.Blue); if (mQueued) add("pendente de envio" to TagTone.Blue) },
            )
            if (nErr != null) Feedback(nErr.error ?: "Não foi possível enviar o lembrete.")
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PButton("Notificar", { onNudgeOcc(o) }, Modifier.weight(1f), icon = "🔔", variant = BtnVariant.Soft, enabled = !nQueued)
                PButton("Marcar como feito", { onMarkDone(o) }, Modifier.weight(1f), icon = "✓", enabled = !mQueued)
            }
        }
    }
}

@Composable
fun SubHistoryScreen(members: Map<String, UiMember>, tasks: Map<String, UiTask>, confirmations: List<UiConfirmation>, queue: List<UiQueueItem>) {
    val p = LocalPal.current
    ScreenColumn {
        ScreenTitle("Histórico", eyebrow = "suas decisões", subtitle = "Tudo o que você confirmou, rejeitou ou marcou como feito.")
        val local = queue.filter { it.target.startsWith("confirm:") || it.target.startsWith("markdone:") || it.target.startsWith("washed:") }
        if (local.isNotEmpty()) {
            SectionHeader("Ainda neste aparelho")
            local.forEach { CCard(Modifier.padding(bottom = 8.dp), padding = 13.dp) { Row { Text(it.label, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f)); Tag(if (it.state == "pending") "pendente de envio" else "não aplicada", if (it.state == "pending") TagTone.Blue else TagTone.Danger) } } }
        }
        SectionHeader("Decisões", "${confirmations.size}")
        if (confirmations.isEmpty()) EmptyState("🕘", "Nada por aqui ainda", "Suas confirmações aparecem nesta lista.")
        confirmations.forEach { c ->
            CCard(Modifier.padding(bottom = 8.dp), padding = 13.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tasks[c.taskId]?.name ?: "", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.W800)
                        Text((c.dateIso?.let { "Dia ${Fmt.day(it)} · " } ?: "") + (c.doneById?.let { "feito por ${members[it]?.name ?: "—"} · " } ?: "") + Fmt.dateTime(c.createdAtIso), color = p.muted, fontSize = 11.sp)
                        if (c.decision == "reject" && !c.reason.isNullOrBlank()) Text("Motivo: ${c.reason}", color = p.danger, fontSize = 11.sp)
                    }
                    Tag(when (c.decision) { "accept" -> "Confirmada"; "reject" -> "Rejeitada"; else -> "Marcada como feita" }, if (c.decision == "reject") TagTone.Danger else TagTone.Success)
                }
            }
        }
    }
}
