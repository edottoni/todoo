package com.familia.tarefas

import android.Manifest
import android.app.DatePickerDialog
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familia.core.sync.SyncScheduler
import com.familia.core.ui.*
import com.familia.tarefas.ui.*
import java.time.LocalDate

/** Preferência de tema: -1 segue o sistema, 0 claro, 1 escuro. */
object ThemeStore {
    var mode by mutableStateOf(-1)
    fun load(ctx: Context) { mode = ctx.getSharedPreferences("ui", Context.MODE_PRIVATE).getInt("dark", -1) }
    fun set(ctx: Context, v: Int) { mode = v; ctx.getSharedPreferences("ui", Context.MODE_PRIVATE).edit().putInt("dark", v).apply() }
}

private sealed interface Sheet {
    data class Occ(val key: String) : Sheet
    data class ConfirmDone(val key: String) : Sheet
    data class Event(val taskId: String) : Sheet
    data class ConfirmEventDone(val taskId: String) : Sheet
    object PickDay : Sheet
    data class Swap(val key: String?, val taskId: String?) : Sheet
    object Profile : Sheet
    object Settings : Sheet
    object History : Sheet
    data class Reject(val kind: String, val id: String) : Sheet
    data class Performer(val key: String) : Sheet
    object ConfirmLogout : Sheet
    object ConfirmSite : Sheet
}

private fun opLabel(t: String) = when (t) {
    "occurrence.complete" -> "Marcar tarefa como feita"; "event.use" -> "Registrar uso"; "event.done" -> "Marcar como feita (por uso)"; "cleaning.toggle" -> "Etapa do checklist"; "cleaning.submit" -> "Enviar limpeza"
    "proposal.create" -> "Pedido de troca"; "proposal.vote" -> "Voto em troca"; "occurrence.confirm" -> "Confirmação"; "occurrence.markDone" -> "Marcar como feito"
    "cleaning.confirm" -> "Confirmação de limpeza"; "cleaning.markWashed" -> "Marcar limpeza"; "occurrence.nudge", "cleaning.nudge" -> "Lembrete"; else -> t
}

@Composable
private fun AppHeader(me: MeUi, member: UiMember?, subtitle: String, onProfile: () -> Unit) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().background(p.background).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        AppMark(38.dp)
        Column(Modifier.weight(1f).padding(start = 11.dp)) { Text("Casa em dia", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.W900); Text(subtitle, color = p.muted, fontSize = 11.sp) }
        Box(Modifier.clip(CircleShape).clickable(onClick = onProfile)) { Avatar(me.name, member?.colorHex, 42.dp, showDot = true) }
    }
}

@Composable
fun AppRoot(startRoute: String?) {
    val vm: MainVm = viewModel()
    val ctx = LocalContext.current
    val p = LocalPal.current
    val st by vm.me.collectAsState()
    val members by vm.members.collectAsState(); val tasks by vm.tasks.collectAsState(); val occ by vm.occ.collectAsState(); val apps by vm.appliances.collectAsState()
    val checklist by vm.checklist.collectAsState(); val ledger by vm.ledger.collectAsState(); val balances by vm.balances.collectAsState(); val proposals by vm.proposals.collectAsState()
    val confirmations by vm.confirmations.collectAsState(); val ops by vm.ops.collectAsState(); val lastSync by vm.lastSync.collectAsState(); val upd by vm.serverUpdated.collectAsState()
    val ver by vm.serverVersion.collectAsState(); val lastError by vm.lastError.collectAsState(); val syncing by vm.syncing.collectAsState()
    val isSub = st.meRole == "subadmin"
    val todayIso = LocalDate.now().toString()

    val uiMembers = remember(members) { members.map { it.toUi() }.associateBy { it.id } }
    val uiTasks = remember(tasks) { tasks.map { it.toUi() } }
    val taskMap = remember(uiTasks) { uiTasks.associateBy { it.id } }
    val uiOcc = remember(occ, ops) { occ.map { it.toUi(ops) } }
    val uiEvents = remember(apps, checklist, ops) { apps.map { a -> a.toUi(checklist, ops) { c -> vm.effectiveDone(c, ops) } } }
    val uiProps = remember(proposals, ops, uiMembers) { proposals.map { it.toUi({ id -> uiMembers[id]?.name ?: "—" }, ops) } }
    val uiLedger = remember(ledger) { ledger.map { it.toUi() } }
    val uiBalances = remember(balances) { balances.map { it.toUi() } }
    val uiConf = remember(confirmations) { confirmations.map { it.toUi() } }
    val queue = remember(ops) { ops.map { UiQueueItem(it.opId, opLabel(it.type), it.state, it.lastError, it.targetKey) } }
    val sync = SyncUiState(lastSync, ops.count { it.state == "pending" }, ops.count { it.state != "pending" }, syncing, lastError, upd, ver)
    val me = MeUi(st.meId ?: "", st.meName ?: "", st.meRole ?: "member", st.siteUrl ?: "")
    val appVersion = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?" }

    fun canAct(o: UiOccurrence) = me.role == "admin" || me.id in (taskMap[o.taskId]?.participantIds ?: emptyList())
    fun entity(o: UiOccurrence) = vm.occEntity(o.taskId, o.rawKey)

    var tab by remember { mutableStateOf(if (isSub) "confirm" else "today") }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    LaunchedEffect(startRoute, isSub) {
        if (!isSub) when (startRoute) { "home" -> tab = "today"; "tasks", "calendar" -> tab = "tasks"; "swaps" -> tab = "swaps"; "more" -> tab = "balance" }
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33) perm.launch(Manifest.permission.POST_NOTIFICATIONS); SyncScheduler.syncNow(ctx) }

    val waitingForMe = uiProps.count { it.status == "waiting" && me.id in it.missingIds }
    val awaitingOcc = uiOcc.filter { it.status == OccStatus.AWAITING }
    val awaitingEvents = uiEvents.filter { it.status == EventStatus.AWAITING }
    val tabs = if (isSub) listOf(NavTab("confirm", "Confirmar", "✔", awaitingOcc.size + awaitingEvents.size), NavTab("days", "Dias", "▦"), NavTab("history", "Histórico", "☰"))
    else listOf(NavTab("today", "Hoje", "☀"), NavTab("tasks", "Tarefas", "✓"), NavTab("swaps", "Trocas", "⇄", waitingForMe), NavTab("balance", "Saldo", "⚖"))

    Column(Modifier.fillMaxSize().background(p.background)) {
        AppHeader(me, uiMembers[me.id], if (isSub) "confirmação de tarefas" else "rotina leve, casa em harmonia") { sheet = Sheet.Profile }
        Box(Modifier.weight(1f)) {
            if (isSub) when (tab) {
                "days" -> SubDaysScreen(
                    uiMembers, taskMap, uiOcc.filter { it.status == OccStatus.PENDING && it.dateIso <= todayIso }.sortedBy { it.dateIso }, uiEvents, queue, todayIso, sync,
                    onNudgeOcc = { vm.nudgeOcc(it.taskId, it.rawKey) }, onMarkDone = { sheet = Sheet.Performer(it.key) }, onNudgeEvent = { vm.nudgeEvent(it.taskId) },
                    onMarkEventDay = { e -> val now = LocalDate.now(); DatePickerDialog(ctx, { _, y, m, d -> vm.markWashed(e.taskId, LocalDate.of(y, m + 1, d).toString()) }, now.year, now.monthValue - 1, now.dayOfMonth).show() },
                    onRefresh = { vm.sync() },
                )
                "history" -> SubHistoryScreen(uiMembers, taskMap, uiConf, queue)
                else -> SubConfirmScreen(
                    me, uiMembers, taskMap, awaitingOcc, awaitingEvents, uiConf, queue, sync,
                    onConfirmOcc = { o -> entity(o)?.let { vm.confirmOcc(it, true, null) } }, onRejectOcc = { sheet = Sheet.Reject("occ", it.key) },
                    onConfirmEvent = { e -> apps.firstOrNull { it.taskId == e.taskId }?.let { vm.confirmCycle(it, true, null) } }, onRejectEvent = { sheet = Sheet.Reject("cycle", it.taskId) },
                    onDiscard = { vm.discardAndRefresh(it) }, onRefresh = { vm.sync() },
                )
            } else when (tab) {
                "tasks" -> TasksScreen(me, uiMembers, uiTasks, uiOcc, uiEvents, todayIso, ::canAct, { sheet = Sheet.Occ(it.key) }, { sheet = Sheet.ConfirmDone(it.key) }, { sheet = Sheet.Event(it.taskId) })
                "swaps" -> SwapsScreen(me, uiMembers, taskMap, uiProps, { sheet = Sheet.PickDay }) { pr, ok -> vm.vote(pr.id, if (ok) "approve" else "reject") }
                "balance" -> BalanceScreen(me, uiMembers, taskMap, uiBalances, uiLedger)
                else -> TodayScreen(me, uiMembers, taskMap, uiOcc, uiEvents, uiProps, sync, todayIso, ::canAct, { sheet = Sheet.Occ(it.key) }, { sheet = Sheet.ConfirmDone(it.key) }, { sheet = Sheet.Event(it.taskId) }, { tab = "swaps" }, { tab = "tasks" }, { vm.sync() })
            }
        }
        BottomNavBar(tabs, tab) { tab = it }
    }

    val close = { sheet = null }
    when (val cur = sheet) {
        is Sheet.Occ -> uiOcc.firstOrNull { it.key == cur.key }?.let { o -> OccSheet(o, taskMap[o.taskId], uiMembers, me, canAct(o), todayIso, { sheet = Sheet.ConfirmDone(o.key) }, { sheet = Sheet.Swap(o.key, null) }, close) }
        is Sheet.ConfirmDone -> uiOcc.firstOrNull { it.key == cur.key }?.let { o ->
            val mine = o.assigneeId == me.id; val owner = uiMembers[o.assigneeId]
            ConfirmSheet(
                "Você já fez?",
                (if (mine) "Vamos registrar “${taskMap[o.taskId]?.name ?: "a tarefa"}” como feita." else if (owner != null) "Você vai registrar que fez “${taskMap[o.taskId]?.name ?: "a tarefa"}” no dia de ${owner.name}. Seu saldo ganha +1 e o de ${owner.name} perde 1." else "Você vai assumir e registrar “${taskMap[o.taskId]?.name ?: "a tarefa"}”.") +
                    if (o.needsConfirm && me.role != "admin") " Depois, quem confirma vai conferir." else "",
                "Sim, já fiz", icon = "✓", onConfirm = { entity(o)?.let { vm.complete(it) } }, onClose = close,
            )
        }
        is Sheet.Event -> uiEvents.firstOrNull { it.taskId == cur.taskId }?.let { e ->
            EventSheet(e, taskMap[e.taskId], uiMembers, me, uiBalances.firstOrNull { it.taskId == e.taskId && it.memberId == me.id }?.value ?: 0,
                canMark = me.role == "admin" || me.id in (taskMap[e.taskId]?.participantIds ?: emptyList()),
                onDone = { sheet = Sheet.ConfirmEventDone(e.taskId) }, onToggle = { c, v -> e.cycleId?.let { vm.toggle(it, c.id, v) } }, onSwap = { sheet = Sheet.Swap(null, e.taskId) }, onClose = close)
        }
        is Sheet.ConfirmEventDone -> uiEvents.firstOrNull { it.taskId == cur.taskId }?.let { e ->
            val turn = uiMembers[e.turnMemberId]; val name = taskMap[e.taskId]?.name ?: "a tarefa"
            ConfirmSheet(
                "Você já fez?",
                "Vamos registrar “$name” como feita." + (if (turn != null && turn.id != me.id) " Você está fazendo no lugar de ${turn.name}: seu saldo ganha +1 e o dele perde 1." else "") +
                    (if (e.needsConfirm) " O subadmin será avisado para aprovar; a vez só passa para o próximo depois disso." else ""),
                "Sim, já fiz", icon = "✓", onConfirm = { vm.eventDone(e.taskId) }, onClose = close,
            )
        }
        is Sheet.PickDay -> PickDaySheet(
            uiOcc.filter { it.assigneeId == me.id && it.status == OccStatus.PENDING && endIso(it) >= todayIso && !it.inReview && !it.queuedToSend },
            uiEvents.filter { it.turnMemberId == me.id && it.cycleId != null && (it.status == EventStatus.NEEDED || it.status == EventStatus.RUNNING || it.status == EventStatus.REJECTED) },
            taskMap, { sheet = Sheet.Swap(it.key, null) }, { sheet = Sheet.Swap(null, it.taskId) }, close,
        )
        is Sheet.Swap -> {
            val base = cur.key?.let { k -> uiOcc.firstOrNull { it.key == k } }
            val ev = cur.taskId?.let { t -> uiEvents.firstOrNull { it.taskId == t } }
            if (base != null) {
                val t = taskMap[base.taskId]
                val targets = (t?.participantIds ?: emptyList()).filter { it != me.id }.mapNotNull { uiMembers[it] }.filter { it.active }
                val others = uiOcc.filter { it.taskId == base.taskId && it.status == OccStatus.PENDING && endIso(it) >= todayIso && it.assigneeId != null && it.assigneeId != me.id && !it.inReview && !it.queuedToSend }
                SwapSheet("${t?.name ?: ""} · ${Fmt.day(base.dateIso)}", false, targets, others, uiMembers, { kind, target, other ->
                    val items = mutableListOf(Triple(base.rawKey, me.id, target))
                    if (kind == "swap" && other != null) items.add(Triple(other.rawKey, target, me.id))
                    vm.propose(base.taskId, kind, items, "${base.taskId}|${base.rawKey}")
                }, close)
            } else if (ev != null && ev.cycleId != null) {
                val t = taskMap[ev.taskId]; val from = ev.turnMemberId ?: me.id
                val targets = (t?.participantIds ?: emptyList()).filter { it != from }.mapNotNull { uiMembers[it] }.filter { it.active }
                SwapSheet("${t?.name ?: ""} · passar a vez de limpar", true, targets, emptyList(), uiMembers, { _, target, _ ->
                    vm.propose(ev.taskId, "substitution", listOf(Triple("cycle:${ev.cycleId}", from, target)), "${ev.taskId}|cycle:${ev.cycleId}")
                }, close)
            }
        }
        is Sheet.Profile -> ProfileSheet(me, uiMembers[me.id], sync, p.dark, { ThemeStore.set(ctx, if (p.dark) 0 else 1) }, { vm.sync() }, { sheet = Sheet.Settings }, { sheet = Sheet.History }, appVersion, { sheet = Sheet.ConfirmSite }, { sheet = Sheet.ConfirmLogout }, close)
        is Sheet.Settings -> SettingsSheet(me.role, sync, queue, { vm.dismiss(it) }, close)
        is Sheet.History -> HistorySheet(me, uiMembers, taskMap, uiOcc, uiProps, uiConf, close)
        is Sheet.ConfirmLogout -> ConfirmSheet("Sair da conta?", "Os dados salvos neste aparelho serão apagados." + (if (sync.pendingCount > 0) " Há ${sync.pendingCount} alteração(ões) ainda não enviadas que serão PERDIDAS." else ""), "Sair", "Cancelar", onConfirm = { vm.logout() }, onClose = close)
        is Sheet.ConfirmSite -> ConfirmSheet("Trocar de site?", "Você sairá da conta e poderá conectar a outro endereço." + (if (sync.pendingCount > 0) " Alterações ainda não enviadas serão PERDIDAS." else ""), "Trocar de site", "Cancelar", onConfirm = { vm.changeSite() }, onClose = close)
        is Sheet.Reject -> ReasonSheet("Rejeitar", "Diga o que precisa ser refeito (opcional).", "Rejeitar", { reason ->
            if (cur.kind == "occ") occ.firstOrNull { "${it.taskId}|${it.key}" == cur.id }?.let { vm.confirmOcc(it, false, reason) }
            else apps.firstOrNull { it.taskId == cur.id }?.let { vm.confirmCycle(it, false, reason) }
        }, close)
        is Sheet.Performer -> uiOcc.firstOrNull { it.key == cur.key }?.let { o ->
            val t = taskMap[o.taskId]
            val ids = listOfNotNull(o.assigneeId) + (t?.participantIds ?: emptyList()).filter { it != o.assigneeId }
            PerformerSheet("Quem fez?", "Vale como feito e confirmado, sem o usuário registrar.", ids.mapNotNull { uiMembers[it] }, o.assigneeId, "Marcar como feito", { id -> entity(o)?.let { vm.markDoneOcc(it, id) } }, close)
        }
        null -> {}
    }
}
