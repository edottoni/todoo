package com.familia.tarefas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familia.core.ui.*

@Composable
private fun TaskInfoCard(t: UiTask, members: Map<String, UiMember>) {
    val p = LocalPal.current
    CCard(Modifier.padding(bottom = 10.dp), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(parseColor(t.colorHex).copy(alpha = 0.10f)), contentAlignment = Alignment.Center) { Text(t.emoji.ifBlank { "📌" }, fontSize = 23.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(t.name, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.W800)
                if (t.description.isNotBlank()) Text(t.description, color = p.muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            MemberStack(t.participantIds.mapNotNull { members[it] }.map { it.name to it.colorHex }, 4)
            if (t.confirmerIds.isNotEmpty()) Tag("Confirma: " + t.confirmerIds.mapNotNull { members[it]?.name }.joinToString(), TagTone.Lavender, "✔")
        }
    }
}

@Composable
fun TasksScreen(
    me: MeUi, members: Map<String, UiMember>, tasks: List<UiTask>, occ: List<UiOccurrence>, events: List<UiEventTask>, todayIso: String,
    canAct: (UiOccurrence) -> Boolean, onOpenOcc: (UiOccurrence) -> Unit, onDone: (UiOccurrence) -> Unit, onOpenEvent: (UiEventTask) -> Unit,
) {
    var filter by remember { mutableStateOf("today") }
    val byId = tasks.associateBy { it.id }
    @Composable fun card(o: UiOccurrence, showDate: Boolean = false) { OccCard(o, byId[o.taskId], members, me.id, showDate, canAct(o), todayIso, { onOpenOcc(o) }, { onDone(o) }) }
    ScreenColumn {
        ScreenTitle("Tarefas", eyebrow = "organização", subtitle = "Sua rotina, do jeito que a casa combinou.")
        Segmented(listOf("today" to "Hoje", "events" to "Por uso", "all" to "Agenda"), filter) { filter = it }
        when (filter) {
            "today" -> {
                val act = occ.filter { it.dateIso <= todayIso && todayIso <= endIso(it) && it.status != OccStatus.SKIPPED }
                SectionHeader("Escala de hoje", "${act.size}")
                if (act.isEmpty()) EmptyState("🌿", "Nada programado para hoje", "Quando houver tarefas no dia, elas aparecem aqui.") else act.forEach { card(it) }
            }
            "events" -> {
                SectionHeader("Tarefas por uso", "${events.size}")
                if (events.isEmpty()) EmptyState("🧰", "Nenhuma tarefa por uso", "Elas são criadas pelo administrador, no site.") else events.forEach { e -> EventPreview(e, byId[e.taskId], members, me.id) { onOpenEvent(e) } }
            }
            else -> {
                SectionHeader("Tarefas da casa", "${tasks.size}")
                if (tasks.isEmpty()) EmptyState("🏡", "Ainda não há tarefas", "O administrador cria as tarefas pelo site.") else tasks.forEach { TaskInfoCard(it, members) }
                val future = occ.filter { endIso(it) >= todayIso && it.status != OccStatus.SKIPPED }.groupBy { it.dateIso }.toSortedMap().entries.take(14)
                if (future.isNotEmpty()) SectionHeader("Próximos dias")
                future.forEach { (d, list) ->
                    Text(Fmt.day(d), color = LocalPal.current.muted, fontSize = 12.sp, fontWeight = FontWeight.W800, modifier = Modifier.padding(bottom = 7.dp, top = 4.dp))
                    list.forEach { card(it) }
                }
                events.forEach { e -> EventPreview(e, byId[e.taskId], members, me.id) { onOpenEvent(e) } }
            }
        }
    }
}
