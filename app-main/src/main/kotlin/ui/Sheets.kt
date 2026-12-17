package com.familia.tarefas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familia.core.sync.Notify
import com.familia.core.ui.*
import com.familia.tarefas.NOTIF_CATEGORIES

@Composable
private fun InfoRow(label: String, content: @Composable () -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.W700); content()
    }
}
@Composable private fun Who(m: UiMember?) {
    val p = LocalPal.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Avatar(m?.name, m?.colorHex, 26.dp); Text(m?.name ?: "Livre", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.W800) }
}
@Composable private fun Gap(h: Int = 14) { Spacer(Modifier.height(h.dp)) }

/** Confirmação simples (ex.: "Você já fez?"). */
@Composable
fun ConfirmSheet(title: String, text: String, confirmLabel: String, cancelLabel: String = "Ainda não", icon: String? = null, onConfirm: () -> Unit, onClose: () -> Unit) {
    val p = LocalPal.current
    BottomSheet(onClose) {
        SheetHeader(title, onClose)
        Text(text, color = p.muted, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 10.dp, bottom = 20.dp))
        PButton(confirmLabel, { onConfirm(); onClose() }, Modifier.fillMaxWidth(), icon = icon)
        Gap(8); PButton(cancelLabel, onClose, Modifier.fillMaxWidth(), variant = BtnVariant.Outline)
    }
}

@Composable
fun ReasonSheet(title: String, subtitle: String, confirmLabel: String, onConfirm: (String) -> Unit, onClose: () -> Unit) {
    var reason by remember { mutableStateOf("") }
    BottomSheet(onClose) {
        SheetHeader(title, onClose, subtitle = subtitle); Gap(16)
        InputField("Motivo (opcional)", reason, "Ex.: ainda tem resto de massa", { reason = it })
        PButton(confirmLabel, { onConfirm(reason); onClose() }, Modifier.fillMaxWidth())
    }
}

@Composable
fun PerformerSheet(title: String, subtitle: String, options: List<UiMember>, preselected: String?, confirmLabel: String, onConfirm: (String?) -> Unit, onClose: () -> Unit) {
    val p = LocalPal.current
    var sel by remember { mutableStateOf(preselected) }
    BottomSheet(onClose) {
        SheetHeader(title, onClose, subtitle = subtitle); Gap(14)
        options.forEach { m ->
            val on = sel == m.id
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.brandSoft else p.background).border(1.dp, if (on) p.brand else p.border, RoundedCornerShape(16.dp)).clickable { sel = m.id }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(m.name, m.colorHex, 32.dp); Text(m.name + if (m.id == preselected) " (dono do dia)" else "", color = p.text, fontWeight = FontWeight.W800, fontSize = 14.sp, modifier = Modifier.padding(start = 11.dp).weight(1f))
                if (on) Text("✓", color = p.brand, fontWeight = FontWeight.W900)
            }
        }
        Gap(8); PButton(confirmLabel, { onConfirm(sel); onClose() }, Modifier.fillMaxWidth(), enabled = sel != null || options.isEmpty())
    }
}

@Composable
fun OccSheet(o: UiOccurrence, task: UiTask?, members: Map<String, UiMember>, me: MeUi, canAct: Boolean, todayIso: String, onDone: () -> Unit, onSwap: () -> Unit, onClose: () -> Unit) {
    val p = LocalPal.current
    val a = o.assigneeId?.let { members[it] }
    val mine = o.assigneeId == me.id
    val (label, tone) = statusOf(o, mine)
    val period = periodLabel(o)
    val actionable = canAct && o.status == OccStatus.PENDING && !o.queuedToSend && o.dateIso <= todayIso
    val canSwap = mine && o.status == OccStatus.PENDING && !o.queuedToSend && !o.inReview && endIso(o) >= todayIso
    BottomSheet(onClose) {
        SheetHeader((task?.emoji?.let { "$it " } ?: "") + (task?.name ?: "Tarefa") + if (o.slotName.isNotBlank()) " · ${o.slotName}" else "", onClose, kicker = Fmt.day(o.dateIso) + if (period.isNotEmpty()) " · período $period" else "")
        Gap(8)
        InfoRow("Responsável") { Who(a) }
        if (o.plannedAssigneeId != null && o.plannedAssigneeId != o.assigneeId) InfoRow("Padrão da escala") { Who(members[o.plannedAssigneeId]) }
        InfoRow("Situação") { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { if (o.queuedToSend) Tag("pendente de envio", TagTone.Blue); if (o.inReview) Tag("Em análise", TagTone.Lavender); Tag(label, tone) } }
        if (o.status == OccStatus.DONE || o.status == OccStatus.AWAITING) InfoRow(if (o.status == OccStatus.DONE) "Feito por" else "Registrado por") { Who(o.doneById?.let { members[it] }) }
        if (o.doneAtIso != null) InfoRow("Quando") { Text(Fmt.dateTime(o.doneAtIso), color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W700) }
        if (period.isNotEmpty()) HintBox("Este período vale como uma tarefa só: dá para fazer em qualquer dia de $period.", "🗓️")
        if (o.status == OccStatus.AWAITING) { Gap(10); HintBox("Aguardando a confirmação de quem acompanha esta tarefa. Ainda não vale como concluída.", "⏳") }
        if (!o.rejectReason.isNullOrBlank()) Feedback("Rejeitada: ${o.rejectReason}")
        if (!o.note.isNullOrBlank()) { Gap(10); HintBox(o.note, "📝") }
        if (actionable) {
            Gap(16)
            if (a != null && !mine) { HintBox("Fazer no dia de ${a.name} ajusta o saldo: você ganha +1 e ${a.name} perde 1.", "⚖️"); Gap(10) }
            PButton("Já fiz ✓", { onDone() }, Modifier.fillMaxWidth(), icon = "✓")
        }
        if (canSwap) { Gap(10); PButton("Propor troca", onSwap, Modifier.fillMaxWidth(), icon = "⇄", variant = BtnVariant.Soft) }
        Gap(6); TButton("Fechar", onClose, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
fun EventSheet(
    e: UiEventTask, task: UiTask?, members: Map<String, UiMember>, me: MeUi, myBalance: Int, canMark: Boolean,
    onDone: () -> Unit, onToggle: (UiChecklistItem, Boolean) -> Unit, onSwap: () -> Unit, onClose: () -> Unit,
) {
    val p = LocalPal.current
    val (label, tone) = eventLabel(e.status)
    val turn = e.turnMemberId?.let { members[it] }
    val open = e.cycleId != null && e.status != EventStatus.NONE && e.status != EventStatus.CONFIRMED
    val canEdit = open && e.status != EventStatus.AWAITING && (e.turnMemberId == me.id || me.role == "admin")
    val total = e.checklist.size; val done = e.checklist.count { it.done }
    val onBehalf = turn != null && turn.id != me.id
    BottomSheet(onClose) {
        SheetHeader((task?.emoji?.let { "$it " } ?: "") + (task?.name ?: "Tarefa por uso"), onClose, kicker = e.partName.ifBlank { "Por uso" })
        Gap(8)
        InfoRow("Situação") { Tag(label, tone) }
        InfoRow("Vez de") { Who(turn) }
        InfoRow("Última limpeza confirmada") { Text(Fmt.dateTime(e.lastCleanedIso), color = p.text, fontSize = 13.sp) }
        InfoRow("Meu saldo nesta tarefa") { Text((if (myBalance > 0) "+" else "") + myBalance, color = if (myBalance > 0) p.mint else if (myBalance < 0) p.danger else p.muted, fontWeight = FontWeight.W900) }
        if (!e.rejectReason.isNullOrBlank()) Feedback("Rejeitada: ${e.rejectReason}")
        Gap(8)
        when {
            e.status == EventStatus.AWAITING -> HintBox("Marcada como feita. Aguardando o subadmin aprovar — a vez só passa para o próximo depois da aprovação.", "⏳")
            open -> HintBox("Esta tarefa foi pedida para ${turn?.name ?: "quem está na vez"}. Quando terminar, toque em “Feito”.", "🔔")
            else -> HintBox("Não há pedido aberto. Se você já fez, marque abaixo: o subadmin será avisado para aprovar.", "ℹ️")
        }
        if (canMark && e.status != EventStatus.AWAITING) {
            Gap(14)
            if (onBehalf) { HintBox("Fazer no lugar de ${turn?.name} ajusta o saldo: você ganha +1 e ${turn?.name} perde 1.", "⚖️"); Gap(10) }
            PButton(if (e.submitQueued) "Envio pendente…" else if (onBehalf) "Feito ✓ (no lugar de ${turn?.name})" else "Feito ✓", onDone, Modifier.fillMaxWidth(), icon = "✓", enabled = !e.submitQueued)
        }
        if (open && total > 0) {
            Gap(18)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Checklist (opcional)", color = p.text, fontWeight = FontWeight.W800, fontSize = 15.sp); Text("$done/$total", color = p.muted, fontWeight = FontWeight.W700, fontSize = 13.sp) }
            ProgressBar2(done.toFloat() / total, Modifier.padding(top = 8.dp, bottom = 10.dp))
            e.checklist.forEach { c ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).background(p.background).clickable(enabled = canEdit) { onToggle(c, !c.done) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(if (c.done) p.mint else Color.Transparent).border(2.dp, if (c.done) p.mint else p.border, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { if (c.done) Text("✓", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.W900) }
                    Text(c.text, color = if (c.done) p.muted else p.text, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
                }
            }
        }
        if (open && e.status != EventStatus.AWAITING && e.turnMemberId == me.id) { Gap(10); PButton("Propor troca de responsável", onSwap, Modifier.fillMaxWidth(), icon = "⇄", variant = BtnVariant.Soft) }
        Gap(6); TButton("Fechar", onClose, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
fun PickDaySheet(days: List<UiOccurrence>, events: List<UiEventTask>, tasks: Map<String, UiTask>, onPickOcc: (UiOccurrence) -> Unit, onPickEvent: (UiEventTask) -> Unit, onClose: () -> Unit) {
    val p = LocalPal.current
    BottomSheet(onClose) {
        SheetHeader("Qual dia você quer trocar?", onClose, subtitle = "Escolha um dia seu que ainda não foi feito."); Gap(14)
        if (days.isEmpty() && events.isEmpty()) EmptyState("🗓️", "Nenhum dia para trocar", "Você precisa ter um dia pendente (hoje ou à frente).")
        days.forEach { o ->
            val t = tasks[o.taskId]
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(p.background).clickable { onPickOcc(o) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t?.emoji?.ifBlank { "📌" } ?: "📌", fontSize = 24.sp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) { Text((t?.name ?: "") + if (o.slotName.isNotBlank()) " · ${o.slotName}" else "", color = p.text, fontWeight = FontWeight.W800, fontSize = 14.sp); Text(Fmt.day(o.dateIso) + periodLabel(o).let { if (it.isNotEmpty()) " · período $it" else "" }, color = p.muted, fontSize = 12.sp) }
                Text("›", color = p.muted, fontSize = 22.sp)
            }
        }
        events.forEach { e ->
            val t = tasks[e.taskId]
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(p.background).clickable { onPickEvent(e) }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t?.emoji?.ifBlank { "🧰" } ?: "🧰", fontSize = 24.sp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(t?.name ?: "Tarefa por uso", color = p.text, fontWeight = FontWeight.W800, fontSize = 14.sp); Text("Passar a vez de limpar", color = p.muted, fontSize = 12.sp) }
                Text("›", color = p.muted, fontSize = 22.sp)
            }
        }
    }
}

/** Novo pedido de troca: passar o dia ou trocar de dia com alguém. */
@Composable
fun SwapSheet(
    title: String, isCycle: Boolean, targets: List<UiMember>, othersDays: List<UiOccurrence>, members: Map<String, UiMember>,
    onSend: (kind: String, targetId: String, otherDay: UiOccurrence?) -> Unit, onClose: () -> Unit,
) {
    val p = LocalPal.current
    var kind by remember { mutableStateOf("substitution") }
    var target by remember { mutableStateOf(targets.firstOrNull()?.id) }
    var other by remember { mutableStateOf<UiOccurrence?>(null) }
    val candidates = othersDays.filter { it.assigneeId == target }
    val ready = target != null && (kind != "swap" || other != null)
    BottomSheet(onClose) {
        SheetHeader("Pedir uma troca", onClose, subtitle = title); Gap(16)
        Text("Tipo", color = p.text, fontWeight = FontWeight.W800, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton("Passar meu dia", { kind = "substitution"; other = null }, Modifier.weight(1f), variant = if (kind == "substitution") BtnVariant.Filled else BtnVariant.Outline)
            if (!isCycle) PButton("Trocar de dia", { kind = "swap"; other = null }, Modifier.weight(1f), variant = if (kind == "swap") BtnVariant.Filled else BtnVariant.Outline)
        }
        Gap(16)
        Text("Com quem", color = p.text, fontWeight = FontWeight.W800, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        if (targets.isEmpty()) Text("Não há outra pessoa nesta tarefa.", color = p.muted, fontSize = 13.sp)
        targets.forEach { m ->
            val on = target == m.id
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.brandSoft else p.background).border(1.dp, if (on) p.brand else p.border, RoundedCornerShape(16.dp)).clickable { target = m.id; other = null }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(m.name, m.colorHex, 30.dp); Text(m.name, color = p.text, fontWeight = FontWeight.W800, modifier = Modifier.padding(start = 11.dp).weight(1f)); if (on) Text("✓", color = p.brand, fontWeight = FontWeight.W900)
            }
        }
        if (kind == "swap") {
            Gap(8); Text("Dia da outra pessoa em troca", color = p.text, fontWeight = FontWeight.W800, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
            if (candidates.isEmpty()) Text("Nenhum dia disponível dessa pessoa.", color = p.muted, fontSize = 13.sp)
            candidates.take(10).forEach { c ->
                val on = other?.key == c.key
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.brandSoft else p.background).border(1.dp, if (on) p.brand else p.border, RoundedCornerShape(16.dp)).clickable { other = c }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(Fmt.day(c.dateIso) + (if (c.slotName.isNotBlank()) " · ${c.slotName}" else ""), color = p.text, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f)); if (on) Text("✓", color = p.brand, fontWeight = FontWeight.W900)
                }
            }
        }
        Gap(10)
        HintBox("O saldo não muda numa troca. Ela vale quando as pessoas envolvidas concordarem (ou o administrador aprovar). As datas seguintes não mudam.", "ℹ️")
        Gap(16)
        PButton("Enviar pedido", { target?.let { onSend(kind, it, other) }; onClose() }, Modifier.fillMaxWidth(), icon = "⇄", enabled = ready)
    }
}

@Composable
fun ProfileSheet(
    me: MeUi, member: UiMember?, sync: SyncUiState, isDark: Boolean, onToggleTheme: () -> Unit, onRefresh: () -> Unit, onOpenSettings: () -> Unit, onOpenHistory: () -> Unit,
    appVersion: String, onChangeSite: () -> Unit, onLogout: () -> Unit, onClose: () -> Unit,
) {
    val p = LocalPal.current
    val roleLabel = when (me.role) { "admin" -> "Administrador"; "subadmin" -> "Subadmin · confirma tarefas"; else -> "Usuário" }
    BottomSheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(me.name, member?.colorHex, 54.dp, showDot = true)
            Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(me.name, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.W900); Text(roleLabel, color = p.muted, fontSize = 13.sp) }
            Text("×", color = p.muted, fontSize = 28.sp, modifier = Modifier.clickable(onClick = onClose).padding(horizontal = 10.dp))
        }
        Gap(18)
        CCard(padding = 15.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Tema escuro", color = p.text, fontWeight = FontWeight.W800, fontSize = 15.sp); Text("Mais confortável à noite", color = p.muted, fontSize = 12.sp) }
                ToggleX(isDark, onToggleTheme)
            }
        }
        Gap(10)
        CCard(padding = 15.dp) {
            Text("Sincronização", color = p.text, fontWeight = FontWeight.W800, fontSize = 15.sp)
            Text("Última vez: ${Fmt.dateTime(sync.lastSyncIso)}" + if (sync.pendingCount > 0) " · ${sync.pendingCount} aguardando envio" else "", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp, bottom = 10.dp))
            PButton(if (sync.syncing) "Atualizando…" else "Atualizar agora", onRefresh, Modifier.fillMaxWidth(), icon = "↻", variant = BtnVariant.Soft, enabled = !sync.syncing)
        }
        Gap(10)
        CCard(onClick = onOpenSettings, padding = 15.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Text("🔔", fontSize = 20.sp); Text("Notificações e fila de alterações", color = p.text, fontWeight = FontWeight.W800, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 12.dp)); Text("›", color = p.muted, fontSize = 22.sp) } }
        Gap(10)
        CCard(onClick = onOpenHistory, padding = 15.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Text("🕘", fontSize = 20.sp); Text("Histórico", color = p.text, fontWeight = FontWeight.W800, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 12.dp)); Text("›", color = p.muted, fontSize = 22.sp) } }
        Gap(16)
        Text("Site: ${me.siteUrl} · versão $appVersion", color = p.faint, fontSize = 11.sp, modifier = Modifier.padding(bottom = 12.dp))
        PButton("Trocar de site", onChangeSite, Modifier.fillMaxWidth(), variant = BtnVariant.Outline)
        Gap(8)
        PButton("Sair da conta", onLogout, Modifier.fillMaxWidth(), icon = "⎋", variant = BtnVariant.Soft)
    }
}

@Composable
fun SettingsSheet(role: String, sync: SyncUiState, queue: List<UiQueueItem>, onDismissOp: (String) -> Unit, onClose: () -> Unit) {
    val p = LocalPal.current; val ctx = LocalContext.current
    val cats = if (role == "subadmin") NOTIF_CATEGORIES.filter { it.first in listOf("awaiting", "sync_fail") } else NOTIF_CATEGORIES.filter { it.first != "awaiting" }
    val on = remember { mutableStateMapOf<String, Boolean>().apply { NOTIF_CATEGORIES.forEach { put(it.first, Notify.prefEnabled(ctx, it.first)) } } }
    var minutes by remember { mutableStateOf(Notify.reminderMinutes(ctx, "daily", 19 * 60)) }
    BottomSheet(onClose) {
        SheetHeader("Notificações", onClose, subtitle = "Os avisos chegam quando o app sincroniza em segundo plano (cerca de 15 em 15 min) ou ao abrir.")
        Gap(14)
        CCard(padding = 6.dp) {
            cats.forEach { (k, label) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f))
                    ToggleX(on[k] ?: true) { val v = !(on[k] ?: true); on[k] = v; Notify.setEnabled(ctx, k, v) }
                }
            }
        }
        if (role != "subadmin") {
            Gap(10)
            CCard(padding = 15.dp) {
                Text("Horário do lembrete do dia", color = p.text, fontWeight = FontWeight.W800, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    TButton("− 30 min", { minutes = (minutes - 30 + 1440) % 1440; Notify.setReminderMinutes(ctx, "daily", minutes) })
                    Text("%02d:%02d".format(minutes / 60, minutes % 60), color = p.brand, fontSize = 22.sp, fontWeight = FontWeight.W900)
                    TButton("+ 30 min", { minutes = (minutes + 30) % 1440; Notify.setReminderMinutes(ctx, "daily", minutes) })
                }
            }
        }
        Gap(16)
        Text("Fila de alterações", color = p.text, fontWeight = FontWeight.W800, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        if (queue.isEmpty()) Text("Nada na fila. Tudo enviado. ✅", color = p.muted, fontSize = 13.sp)
        queue.forEach { q ->
            CCard(Modifier.padding(bottom = 8.dp), padding = 13.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(q.label, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W800); if (!q.error.isNullOrBlank()) Text(q.error, color = p.danger, fontSize = 12.sp) }
                    Tag(when (q.state) { "pending" -> "pendente de envio"; "conflict" -> "conflito"; else -> "recusada" }, if (q.state == "pending") TagTone.Blue else TagTone.Danger)
                }
                if (q.state != "pending") TButton("Descartar", { onDismissOp(q.opId) }, color = p.danger)
            }
        }
    }
}

@Composable
fun HistorySheet(me: MeUi, members: Map<String, UiMember>, tasks: Map<String, UiTask>, occ: List<UiOccurrence>, proposals: List<UiProposal>, confirmations: List<UiConfirmation>, onClose: () -> Unit) {
    val p = LocalPal.current
    val done = occ.filter { it.status == OccStatus.DONE }.sortedByDescending { it.doneAtIso ?: it.dateIso }.take(25)
    BottomSheet(onClose) {
        SheetHeader("Histórico", onClose); Gap(14)
        Text("Conclusões recentes", color = p.text, fontWeight = FontWeight.W800, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
        if (done.isEmpty()) Text("Nada concluído ainda.", color = p.muted, fontSize = 13.sp)
        done.forEach { o ->
            val t = tasks[o.taskId]
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t?.emoji?.ifBlank { "📌" } ?: "📌", fontSize = 20.sp)
                Column(Modifier.weight(1f).padding(start = 11.dp)) { Text((t?.name ?: "") + if (o.slotName.isNotBlank()) " · ${o.slotName}" else "", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W700); Text("${Fmt.day(o.dateIso)} · ${members[o.doneById]?.name ?: "—"} · ${Fmt.dateTime(o.doneAtIso)}", color = p.muted, fontSize = 11.sp) }
            }
        }
        val closed = proposals.filter { it.status != "waiting" }.take(10)
        if (closed.isNotEmpty()) { Gap(14); Text("Trocas", color = p.text, fontWeight = FontWeight.W800, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp)) }
        closed.forEach { pr -> Text("${Fmt.dateTime(pr.createdAtIso)} · ${tasks[pr.taskId]?.name ?: ""} · ${if (pr.status == "applied") "aplicada" else "recusada"}", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 3.dp)) }
        if (confirmations.isNotEmpty()) { Gap(14); Text("Confirmações", color = p.text, fontWeight = FontWeight.W800, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp)) }
        confirmations.take(15).forEach { c -> Text("${Fmt.dateTime(c.createdAtIso)} · ${tasks[c.taskId]?.name ?: ""} · ${when (c.decision) { "accept" -> "confirmada"; "reject" -> "rejeitada"; else -> "marcada como feita" }}", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 3.dp)) }
    }
}
