package com.familia.tarefas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familia.core.ui.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    me: MeUi, members: Map<String, UiMember>, tasks: Map<String, UiTask>, occ: List<UiOccurrence>, events: List<UiEventTask>, proposals: List<UiProposal>, sync: SyncUiState, todayIso: String,
    canAct: (UiOccurrence) -> Boolean, onOpenOcc: (UiOccurrence) -> Unit, onDone: (UiOccurrence) -> Unit, onOpenEvent: (UiEventTask) -> Unit, onOpenSwaps: () -> Unit, onOpenTasks: () -> Unit, onRefresh: () -> Unit,
) {
    val p = LocalPal.current
    val hour = LocalTime.now().hour
    val greet = if (hour < 12) "Bom dia" else if (hour < 18) "Boa tarde" else "Boa noite"
    val active = occ.filter { it.dateIso <= todayIso && todayIso <= endIso(it) }
    val mine = active.filter { it.assigneeId == me.id && it.status != OccStatus.SKIPPED }
    val free = active.filter { it.assigneeId == null && it.status == OccStatus.PENDING }
    val others = active.filter { it.assigneeId != null && it.assigneeId != me.id && it.status != OccStatus.SKIPPED }
    val late = occ.filter { endIso(it) < todayIso && (it.status == OccStatus.PENDING || it.status == OccStatus.AWAITING) && (me.role == "admin" || it.assigneeId == me.id) }
    val doneCount = mine.count { it.status == OccStatus.DONE || it.status == OccStatus.AWAITING }
    val total = mine.size
    val progress = if (total == 0) 0f else doneCount.toFloat() / total
    val allDone = total > 0 && doneCount == total
    val waitingForMe = proposals.filter { it.status == "waiting" && me.id in it.missingIds }
    val needsCare = events.filter { it.status != EventStatus.NONE && it.status != EventStatus.CONFIRMED && (it.turnMemberId == me.id || me.role == "admin") }
    val dateText = LocalDate.parse(todayIso).format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT_BR))
    @Composable fun card(o: UiOccurrence, showDate: Boolean = false) { OccCard(o, tasks[o.taskId], members, me.id, showDate, canAct(o), todayIso, { onOpenOcc(o) }, { onDone(o) }) }

    ScreenColumn {
        Text("$greet, ${me.name.substringBefore(' ')} 👋", color = p.text, fontSize = 27.sp, fontWeight = FontWeight.W800, letterSpacing = (-0.6).sp)
        Text(dateText.replaceFirstChar { it.uppercase() }, color = p.muted, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp, bottom = 18.dp))
        SyncBanner(sync, onRefresh)
        CCard(Modifier.padding(bottom = 22.dp), background = p.brand, border = false, padding = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SEU DIA", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.W800, letterSpacing = 1.2.sp)
                    Text(if (total == 0) "Dia livre por aqui." else if (allDone) "Tudo em dia! 🎉" else "Uma coisinha de cada vez.", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.W800, modifier = Modifier.padding(top = 5.dp))
                    Text(if (total == 0) "Nenhuma tarefa sua hoje. Aproveite!" else if (allDone) "Você concluiu tudo o que era seu hoje." else "Faltam ${total - doneCount} para fechar o dia.", color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) { Text("$doneCount/$total", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.W900) }
            }
            if (total > 0) ProgressBar2(progress, Modifier.padding(top = 16.dp), color = Color.White, track = Color.White.copy(alpha = 0.28f))
        }
        if (waitingForMe.isNotEmpty()) {
            val w = waitingForMe.first()
            CCard(Modifier.padding(bottom = 18.dp), onClick = onOpenSwaps, background = p.lavenderSoft, border = false, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("⇄", fontSize = 24.sp, color = p.lavenderFg)
                    Column(Modifier.weight(1f)) {
                        Text("${members[w.proposerId]?.name ?: "Alguém"} pediu uma troca", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.W800)
                        Text(if (waitingForMe.size > 1) "e mais ${waitingForMe.size - 1} pedido(s) aguardando você" else "Toque para responder", color = p.muted, fontSize = 12.sp)
                    }
                    Text("Ver", color = p.lavenderFg, fontWeight = FontWeight.W800, fontSize = 13.sp)
                }
            }
        }
        SectionHeader("Para hoje", if (total > 0) "$doneCount de $total" else null)
        if (mine.isEmpty()) EmptyState("☕", "Nada seu hoje", "Quando houver algo com você, aparece aqui.") else mine.forEach { card(it) }
        if (free.isNotEmpty()) { SectionHeader("Livres — qualquer um pode fazer"); free.forEach { card(it) } }
        if (late.isNotEmpty()) { SectionHeader("Atrasadas", "${late.size}"); late.forEach { card(it, true) } }
        if (needsCare.isNotEmpty()) { SectionHeader("Tarefas por uso"); needsCare.forEach { e -> EventPreview(e, tasks[e.taskId], members, me.id) { onOpenEvent(e) } } }
        if (others.isNotEmpty()) { SectionHeader("Da casa hoje", "Ver todas", onOpenTasks); others.forEach { card(it) } }
    }
}
