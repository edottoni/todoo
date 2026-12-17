package com.familia.tarefas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

private fun kindTitle(k: String) = if (k == "swap") "Troca de dias" else "Passar o dia"

@Composable
private fun ProposalCard(pr: UiProposal, members: Map<String, UiMember>, tasks: Map<String, UiTask>, meId: String, onVote: (Boolean) -> Unit) {
    val p = LocalPal.current
    val t = tasks[pr.taskId]; val who = members[pr.proposerId]
    val (label, tone) = when (pr.status) { "applied" -> "Aplicada" to TagTone.Success; "rejected" -> "Recusada" to TagTone.Danger; else -> "Aguardando" to TagTone.Warning }
    val canVote = pr.status == "waiting" && meId in pr.missingIds && !pr.voteQueued
    CCard(Modifier.padding(bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t?.emoji?.ifBlank { "⇄" } ?: "⇄", fontSize = 26.sp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("${kindTitle(pr.kind)} · ${t?.name ?: ""}", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.W800)
                Text("Pedido de ${who?.name ?: "alguém"} · ${Fmt.dateTime(pr.createdAtIso)}", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Tag(label, tone)
        }
        Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.background).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            pr.lines.forEach { Text("• $it", color = p.text, fontSize = 13.sp) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            MemberStack(pr.approvedIds.mapNotNull { members[it] }.map { it.name to it.colorHex })
            Text(when { pr.status == "applied" -> "Combinado por todos"; pr.status == "rejected" -> "Não foi aprovado"; else -> "Faltam ${pr.missingIds.size} aceite(s)" }, color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.W700)
        }
        if (!pr.note.isNullOrBlank()) Text(pr.note, color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        if (pr.voteQueued) Row(Modifier.padding(top = 10.dp)) { Tag("voto pendente de envio", TagTone.Blue) }
        if (canVote) Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PButton("Aceitar", { onVote(true) }, Modifier.weight(1f), icon = "✓")
            PButton("Agora não", { onVote(false) }, Modifier.weight(1f), variant = BtnVariant.Outline)
        }
    }
}

@Composable
fun SwapsScreen(me: MeUi, members: Map<String, UiMember>, tasks: Map<String, UiTask>, proposals: List<UiProposal>, onNewSwap: () -> Unit, onVote: (UiProposal, Boolean) -> Unit) {
    val p = LocalPal.current
    val toAnswer = proposals.filter { it.status == "waiting" && me.id in it.missingIds }
    val open = proposals.filter { it.status == "waiting" && it !in toAnswer }
    val past = proposals.filter { it.status != "waiting" }
    ScreenColumn {
        ScreenTitle("Trocas", eyebrow = "combinados", subtitle = "Peça para passar ou trocar um dia. Vale quando as pessoas envolvidas concordam.", right = {
            Box(Modifier.size(46.dp).clip(CircleShape).background(p.brand).clickable(onClick = onNewSwap), contentAlignment = Alignment.Center) { Text("＋", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.W700) }
        })
        if (proposals.isEmpty()) EmptyState("🤝", "Nenhum pedido por enquanto", "Toque no + para pedir uma troca de dia.")
        if (toAnswer.isNotEmpty()) { SectionHeader("Para você responder", "${toAnswer.size}"); toAnswer.forEach { pr -> ProposalCard(pr, members, tasks, me.id) { ok -> onVote(pr, ok) } } }
        if (open.isNotEmpty()) { SectionHeader("Em andamento"); open.forEach { pr -> ProposalCard(pr, members, tasks, me.id) { ok -> onVote(pr, ok) } } }
        if (past.isNotEmpty()) { SectionHeader("Recentes"); past.take(10).forEach { pr -> ProposalCard(pr, members, tasks, me.id) { ok -> onVote(pr, ok) } } }
    }
}

@Composable
fun BalanceScreen(me: MeUi, members: Map<String, UiMember>, tasks: Map<String, UiTask>, balances: List<UiBalance>, ledger: List<UiLedgerEntry>) {
    val p = LocalPal.current
    val totals = balances.filter { it.taskId != null }.groupBy { it.memberId }.mapValues { (_, l) -> l.sumOf { it.value } }
    val mine = totals[me.id] ?: 0
    fun signed(n: Int) = (if (n > 0) "+" else "") + n
    ScreenColumn {
        ScreenTitle("Saldo", eyebrow = "favores da casa", subtitle = "Quem faz no dia de outra pessoa ganha +1; quem é coberto perde 1.")
        CCard(Modifier.padding(bottom = 22.dp), background = p.text, border = false, padding = 22.dp) {
            Text("SEU SALDO GERAL", color = p.background.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.W800, letterSpacing = 1.2.sp)
            Text(signed(mine), color = if (mine < 0) Color(0xFFF2A09A) else if (mine > 0) Color(0xFF8FE0BF) else p.background, fontSize = 46.sp, fontWeight = FontWeight.W900, modifier = Modifier.padding(top = 6.dp))
            Text(if (mine > 0) "A casa te deve $mine favor(es). 💛" else if (mine < 0) "Você deve ${-mine} favor(es) à casa." else "Tudo equilibrado por aqui.", color = p.background.copy(alpha = 0.85f), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }
        val people = members.values.filter { it.role != "subadmin" && it.id in totals }
        if (people.isNotEmpty()) {
            SectionHeader("Como está a casa")
            CCard(Modifier.padding(bottom = 16.dp), padding = 6.dp) {
                people.forEach { m ->
                    val v = totals[m.id] ?: 0
                    Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(m.name, m.colorHex, 34.dp); Text(if (m.id == me.id) "${m.name} (você)" else m.name, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f).padding(start = 11.dp))
                        Text(signed(v), color = if (v > 0) p.mint else if (v < 0) p.danger else p.muted, fontSize = 17.sp, fontWeight = FontWeight.W900)
                    }
                }
            }
        }
        val perTask = balances.filter { it.taskId != null && it.memberId == me.id && it.value != 0 }
        if (perTask.isNotEmpty()) {
            SectionHeader("Por tarefa")
            perTask.forEach { b ->
                val t = tasks[b.taskId]
                CCard(Modifier.padding(bottom = 8.dp), padding = 13.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t?.emoji?.ifBlank { "📌" } ?: "📌", fontSize = 22.sp); Text(t?.name ?: "", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.W700, modifier = Modifier.weight(1f).padding(start = 11.dp))
                        Text(signed(b.value), color = if (b.value > 0) p.mint else p.danger, fontSize = 17.sp, fontWeight = FontWeight.W900)
                    }
                }
            }
        }
        SectionHeader("Últimos movimentos")
        if (ledger.isEmpty()) EmptyState("🧾", "Sem movimentos ainda", "Quando alguém fizer a tarefa de outra pessoa, o saldo aparece aqui.")
        ledger.take(25).forEach { l ->
            val m = members[l.memberId]; val t = tasks[l.taskId]
            CCard(Modifier.padding(bottom = 8.dp), padding = 13.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(m?.name, m?.colorHex, 34.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                        Text("${m?.name ?: ""} · ${l.reason ?: ""}", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W700)
                        Text((t?.name ?: "") + (l.originDateIso?.let { " · dia ${Fmt.day(it)}" } ?: ""), color = p.muted, fontSize = 11.sp)
                    }
                    if (!l.active) Tag("anulado", TagTone.Neutral) else Text(signed(l.delta), color = if (l.delta > 0) p.mint else p.danger, fontSize = 16.sp, fontWeight = FontWeight.W900)
                }
            }
        }
    }
}
