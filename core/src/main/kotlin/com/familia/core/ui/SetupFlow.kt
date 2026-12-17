package com.familia.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familia.core.net.ApiError
import com.familia.core.sync.Graph
import com.familia.core.sync.SyncOutcome
import kotlinx.coroutines.launch
import java.io.IOException

private enum class Step { Welcome, Site, Login, Loading }

/**
 * Libera o app completo somente depois de: site adicionado e verificado -> login -> dados baixados e salvos no aparelho.
 * Nas aberturas seguintes (site + sessão + dados), vai direto para o conteúdo, inclusive sem internet.
 */
@Composable
fun AppGate(title: String, subtitle: String, content: @Composable () -> Unit) {
    val st by Graph.session.state.collectAsState()
    if (st.siteUrl != null && st.loggedIn && st.ready) content() else SetupFlow()
}

@Composable
private fun SetupFlow() {
    val p = LocalPal.current
    val st by Graph.session.state.collectAsState()
    val scope = rememberCoroutineScope()
    var step by remember(st.siteUrl, st.loggedIn) { mutableStateOf(if (st.siteUrl == null) Step.Welcome else if (!st.loggedIn) Step.Login else Step.Loading) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var url by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf("Verificando o site…") }

    suspend fun load() {
        busy = true; error = null
        progress = "Baixando tarefas, escalas e saldos…"
        when (Graph.repo.sync()) {
            SyncOutcome.OK -> progress = "Tudo salvo neste aparelho"
            SyncOutcome.OFFLINE -> error = "Sem conexão com o site. Verifique a internet e tente novamente."
            SyncOutcome.AUTH -> { error = "Sessão inválida. Entre novamente."; step = Step.Login }
            SyncOutcome.ERROR -> error = Graph.db.dao().kv("lastError").takeUnless { it.isNullOrBlank() } ?: "O site respondeu com erro."
        }
        busy = false
    }
    LaunchedEffect(step) { if (step == Step.Loading) load() }

    Column(Modifier.fillMaxSize().background(p.background).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp)) {
        Row(Modifier.padding(bottom = 30.dp), verticalAlignment = Alignment.CenterVertically) {
            AppMark(40.dp); Spacer(Modifier.width(11.dp))
            Column { Text("Casa em dia", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.W900); Text("rotina leve, casa em harmonia", color = p.muted, fontSize = 11.sp) }
        }
        when (step) {
            Step.Welcome -> {
                Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(34.dp)).background(p.brandSoft), contentAlignment = Alignment.Center) {
                    Box(Modifier.align(Alignment.TopEnd).offset(x = 21.dp, y = (-23).dp).size(88.dp).clip(CircleShape).background(p.amberSoft))
                    Text("🏡", fontSize = 84.sp)
                }
                Spacer(Modifier.height(30.dp))
                Text("Sua casa, em harmonia.", color = p.text, fontSize = 31.sp, lineHeight = 37.sp, fontWeight = FontWeight.W900, letterSpacing = (-1.1).sp)
                Text("Veja quem faz o quê, conclua tarefas, combine trocas e acompanhe o saldo de favores — mesmo sem internet.", color = p.muted, fontSize = 15.sp, lineHeight = 23.sp, modifier = Modifier.padding(top = 12.dp, bottom = 28.dp))
                PButton("Adicionar site", { step = Step.Site }, Modifier.fillMaxWidth(), icon = "＋")
                Text("Seus dados ficam no site da sua família e salvos neste aparelho.", color = p.faint, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 20.dp))
            }
            Step.Site -> {
                Text("Conectar ao site", color = p.text, fontSize = 27.sp, fontWeight = FontWeight.W900, letterSpacing = (-0.8).sp)
                Text("Cole o endereço que aparece no painel do site (Ajustes → Conectar o aplicativo).", color = p.muted, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp, bottom = 22.dp))
                InputField("Endereço do site", url, "meusite.com.br/casa", { url = it }, keyboard = KeyboardType.Uri)
                if (error != null) Feedback(error!!) else HintBox("Se o endereço começa com https://, a conexão é protegida.")
                Spacer(Modifier.height(18.dp))
                PButton(if (busy) "Verificando…" else "Verificar site", {
                    scope.launch {
                        busy = true; error = null
                        val base = Graph.api.normalizeUrl(url)
                        if (base == null) error = "Endereço inválido."
                        else try {
                            val pg = Graph.api.ping(base)
                            when {
                                pg.app != "familia-tarefas" -> error = "Este endereço não é um site do Casa em dia."
                                pg.setupRequired -> error = pg.message.ifBlank { "O site ainda não foi instalado. Abra o endereço no navegador e conclua a instalação." }
                                !pg.db -> error = "O site está no ar, mas sem acesso ao banco de dados."
                                else -> { Graph.session.setSite(base); step = Step.Login }
                            }
                        } catch (e: IOException) { error = "Não foi possível conectar. Verifique o endereço e a internet." }
                        catch (e: ApiError) { error = if (e.code == "bad_body") e.message else "O site respondeu com erro (${e.status}): ${e.message}" }
                        catch (e: Exception) { error = "Resposta inesperada do site." }
                        busy = false
                    }
                }, Modifier.fillMaxWidth(), enabled = url.isNotBlank(), loading = busy)
                TButton("Voltar", { step = Step.Welcome; error = null }, Modifier.align(Alignment.CenterHorizontally))
            }
            Step.Login -> {
                Row(Modifier.fillMaxWidth().padding(bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(33.dp).clip(RoundedCornerShape(12.dp)).background(p.mintSoft), contentAlignment = Alignment.Center) { Text("✓", color = p.mint, fontWeight = FontWeight.W800) }
                    Column(Modifier.padding(start = 10.dp)) { Text("Site conectado", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W800); Text(st.siteUrl ?: "", color = p.muted, fontSize = 12.sp) }
                }
                Text("Entrar", color = p.text, fontSize = 27.sp, fontWeight = FontWeight.W900, letterSpacing = (-0.8).sp)
                Text("Use o nome do seu perfil e a senha que o administrador criou.", color = p.muted, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp, bottom = 22.dp))
                InputField("Usuário (nome do perfil)", email, "Seu nome", { email = it })
                InputField("Senha", password, "••••••••", { password = it }, secure = true, keyboard = KeyboardType.Password)
                if (error != null) Feedback(error!!)
                Spacer(Modifier.height(10.dp))
                PButton(if (busy) "Entrando…" else "Entrar", {
                    scope.launch {
                        busy = true; error = null
                        try {
                            val r = Graph.api.login(email, password)
                            if (Graph.session.lastMeId != null && Graph.session.lastMeId != r.me.id) Graph.db.dao().wipe() // outra conta
                            Graph.session.saveLogin(r); password = ""
                            step = Step.Loading
                        } catch (e: ApiError) { error = e.message }
                        catch (e: IOException) { error = "Sem conexão com o site." }
                        catch (e: Exception) { error = "Não foi possível entrar. Tente de novo." }
                        busy = false
                    }
                }, Modifier.fillMaxWidth(), enabled = email.isNotBlank() && password.isNotEmpty(), loading = busy)
                TButton("Trocar de site", { scope.launch { Graph.repo.forgetSite(); step = Step.Welcome; error = null } }, Modifier.align(Alignment.CenterHorizontally))
            }
            Step.Loading -> {
                Spacer(Modifier.height(40.dp))
                Box(Modifier.align(Alignment.CenterHorizontally).size(89.dp).clip(CircleShape).background(p.brandSoft), contentAlignment = Alignment.Center) { Text("✨", fontSize = 38.sp) }
                Text("Preparando a casa…", color = p.text, fontSize = 25.sp, fontWeight = FontWeight.W900, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 26.dp))
                Text(progress, color = p.muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 22.dp))
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(10.dp)), color = p.brand, trackColor = p.border)
                if (error != null) {
                    Feedback(error!!)
                    Spacer(Modifier.height(16.dp))
                    PButton("Tentar novamente", { scope.launch { load() } }, Modifier.fillMaxWidth())
                    TButton("Trocar de site", { scope.launch { Graph.repo.forgetSite(); step = Step.Welcome; error = null } }, Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}
