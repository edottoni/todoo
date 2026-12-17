package com.familia.core.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat

/** Paleta "Casa editorial suave" (claro e escuro). */
data class Pal(
    val background: Color, val surface: Color, val surfaceRaised: Color, val text: Color, val muted: Color, val faint: Color, val border: Color,
    val brand: Color, val brandSoft: Color, val mint: Color, val mintSoft: Color, val blueSoft: Color, val lavenderSoft: Color,
    val amber: Color, val amberSoft: Color, val danger: Color, val dangerSoft: Color, val blueFg: Color, val lavenderFg: Color, val dark: Boolean,
)

val LightPal = Pal(Color(0xFFF8F6F2), Color(0xFFFFFFFF), Color(0xFFFFFDFC), Color(0xFF292725), Color(0xFF7D7974), Color(0xFFA6A29C), Color(0xFFEAE5DE),
    Color(0xFFD96552), Color(0xFFFCE9E4), Color(0xFF3B9A7B), Color(0xFFE5F4EE), Color(0xFFE9F0FB), Color(0xFFF1E9F7),
    Color(0xFFB78123), Color(0xFFFBF1D9), Color(0xFFB95252), Color(0xFFFCE6E6), Color(0xFF5877B3), Color(0xFF916BAA), false)
val DarkPal = Pal(Color(0xFF171817), Color(0xFF222322), Color(0xFF292A29), Color(0xFFF7F3EE), Color(0xFFADA8A1), Color(0xFF89847E), Color(0xFF383936),
    Color(0xFFEA806C), Color(0xFF472A25), Color(0xFF69C4A3), Color(0xFF1E382F), Color(0xFF27354A), Color(0xFF382F40),
    Color(0xFFE1B454), Color(0xFF3B311B), Color(0xFFED8E8E), Color(0xFF452727), Color(0xFF8FB0E8), Color(0xFFC7A2DD), true)

val LocalPal = staticCompositionLocalOf { LightPal }

@Suppress("DEPRECATION")
@Composable
fun CasaTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPal else LightPal
    val scheme = if (dark) darkColorScheme(primary = p.brand, background = p.background, surface = p.surface, onSurface = p.text, onBackground = p.text, error = p.danger)
    else lightColorScheme(primary = p.brand, background = p.background, surface = p.surface, onSurface = p.text, onBackground = p.text, error = p.danger)
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        val w = (view.context as? Activity)?.window
        if (w != null) {
            w.statusBarColor = p.background.toArgb2(); w.navigationBarColor = p.surface.toArgb2()
            val c = WindowCompat.getInsetsController(w, view); c.isAppearanceLightStatusBars = !dark; c.isAppearanceLightNavigationBars = !dark
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalPal provides p) { MaterialTheme(colorScheme = scheme, content = content) }
}
private fun Color.toArgb2(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

@Composable
fun AppMark(size: Dp = 46.dp) {
    val p = LocalPal.current
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.33f)).background(p.brandSoft), contentAlignment = Alignment.Center) {
        Text("⌂", fontSize = (size.value * 0.52f).sp, color = p.brand)
        Box(Modifier.align(Alignment.BottomEnd).size(size * 0.4f).clip(CircleShape).background(p.brand).border(2.dp, p.surface, CircleShape), contentAlignment = Alignment.Center) {
            Text("✓", color = Color.White, fontSize = (size.value * 0.21f).sp, fontWeight = FontWeight.W800)
        }
    }
}

@Composable
fun ScreenTitle(title: String, eyebrow: String? = null, subtitle: String? = null, right: (@Composable () -> Unit)? = null) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            if (eyebrow != null) Text(eyebrow.uppercase(), color = p.brand, fontSize = 11.sp, fontWeight = FontWeight.W800, letterSpacing = 1.2.sp, modifier = Modifier.padding(bottom = 5.dp))
            Text(title, color = p.text, fontSize = 28.sp, fontWeight = FontWeight.W800, letterSpacing = (-0.6).sp)
            if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 5.dp))
        }
        right?.invoke()
    }
}

@Composable
fun CCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, background: Color? = null, padding: Dp = 17.dp, border: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current; val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.fillMaxWidth().shadow(1.dp, shape, clip = false).clip(shape).background(background ?: p.surface)
            .then(if (border) Modifier.border(1.dp, p.border, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(padding),
        content = content,
    )
}

enum class BtnVariant { Filled, Soft, Outline }

@Composable
fun PButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: String? = null, variant: BtnVariant = BtnVariant.Filled, loading: Boolean = false, enabled: Boolean = true) {
    val p = LocalPal.current
    val bg = when (variant) { BtnVariant.Filled -> p.brand; BtnVariant.Soft -> p.brandSoft; BtnVariant.Outline -> Color.Transparent }
    val fg = if (variant == BtnVariant.Filled) Color.White else p.brand
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.heightIn(min = 52.dp).clip(shape).background(if (enabled) bg else p.border).then(if (variant == BtnVariant.Outline) Modifier.border(1.dp, p.border, shape) else Modifier)
            .clickable(enabled = enabled && !loading, onClick = onClick).padding(horizontal = 19.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = fg, strokeWidth = 2.dp)
        else if (icon != null) Text(icon, color = if (enabled) fg else p.faint, fontSize = 18.sp, fontWeight = FontWeight.W700)
        Text(label, color = if (enabled) fg else p.faint, fontSize = 15.sp, fontWeight = FontWeight.W800, textAlign = TextAlign.Center)
    }
}

@Composable
fun TButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: String? = null, color: Color? = null) {
    val p = LocalPal.current
    Row(modifier.heightIn(min = 42.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) Text(icon, color = color ?: p.brand, fontSize = 17.sp, modifier = Modifier.padding(end = 5.dp))
        Text(label, color = color ?: p.brand, fontWeight = FontWeight.W800, fontSize = 14.sp)
    }
}

@Composable
fun Avatar(name: String?, colorHex: String?, size: Dp = 36.dp, showDot: Boolean = false) {
    val p = LocalPal.current; val c = if (name == null) p.muted else parseColor(colorHex)
    Box(Modifier.size(size)) {
        Box(Modifier.size(size).clip(CircleShape).background(c.copy(alpha = 0.14f)).border(1.5.dp, c.copy(alpha = 0.33f), CircleShape), contentAlignment = Alignment.Center) {
            Text((name?.take(1) ?: "?").uppercase(), color = c, fontWeight = FontWeight.W800, fontSize = (size.value * 0.36f).sp)
        }
        if (showDot) Box(Modifier.align(Alignment.BottomEnd).size(10.dp).clip(CircleShape).background(p.mint).border(2.dp, p.surface, CircleShape))
    }
}

@Composable
fun MemberStack(items: List<Pair<String, String?>>, max: Int = 3) {
    val shown = items.take(max)
    if (shown.isEmpty()) return
    Box(Modifier.width((19 * (shown.size - 1) + 28).dp).height(28.dp)) {
        shown.forEachIndexed { i, (n, c) -> Box(Modifier.offset(x = (i * 19).dp)) { Avatar(n, c, 28.dp) } }
    }
}

enum class TagTone { Neutral, Brand, Success, Warning, Blue, Lavender, Danger }

@Composable
fun Tag(label: String, tone: TagTone = TagTone.Neutral, icon: String? = null) {
    val p = LocalPal.current
    val (bg, fg) = when (tone) {
        TagTone.Neutral -> p.background to p.muted; TagTone.Brand -> p.brandSoft to p.brand; TagTone.Success -> p.mintSoft to p.mint
        TagTone.Warning -> p.amberSoft to p.amber; TagTone.Blue -> p.blueSoft to p.blueFg; TagTone.Lavender -> p.lavenderSoft to p.lavenderFg; TagTone.Danger -> p.dangerSoft to p.danger
    }
    Row(Modifier.heightIn(min = 25.dp).clip(RoundedCornerShape(9.dp)).background(bg).padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) Text(icon, fontSize = 12.sp, color = fg, modifier = Modifier.padding(end = 4.dp))
        Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.W800)
    }
}

@Composable
fun ProgressBar2(value: Float, modifier: Modifier = Modifier, color: Color? = null, track: Color? = null, height: Dp = 7.dp) {
    val p = LocalPal.current; val v = value.coerceIn(0f, 1f)
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(10.dp)).background(track ?: p.border)) {
        Box(Modifier.fillMaxWidth(v).height(height).clip(RoundedCornerShape(10.dp)).background(color ?: p.brand))
    }
}

@Composable
fun EmptyState(emoji: String, title: String, text: String) {
    val p = LocalPal.current; val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().heightIn(min = 150.dp).clip(shape).background(p.surface).border(1.dp, p.border, shape).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(emoji, fontSize = 38.sp, modifier = Modifier.padding(bottom = 9.dp))
        Text(title, color = p.text, fontWeight = FontWeight.W800, fontSize = 16.sp, modifier = Modifier.padding(bottom = 5.dp))
        Text(text, color = p.muted, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.W800, letterSpacing = (-0.25).sp)
        if (action != null) Text(action, color = p.brand, fontSize = 13.sp, fontWeight = FontWeight.W800, modifier = Modifier.then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier))
    }
}

@Composable
fun ToggleX(on: Boolean, onToggle: () -> Unit) {
    val p = LocalPal.current
    Switch(checked = on, onCheckedChange = { onToggle() }, colors = SwitchDefaults.colors(checkedTrackColor = p.brand, checkedThumbColor = Color.White, uncheckedTrackColor = p.border, uncheckedThumbColor = p.surface, uncheckedBorderColor = p.border))
}

@Composable
fun InputField(label: String, value: String, placeholder: String, onChange: (String) -> Unit, secure: Boolean = false, keyboard: KeyboardType = KeyboardType.Text, singleLine: Boolean = true) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().padding(bottom = 15.dp)) {
        Text(label, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.W800, modifier = Modifier.padding(bottom = 7.dp))
        OutlinedTextField(
            value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth(), singleLine = singleLine, shape = RoundedCornerShape(15.dp),
            placeholder = { Text(placeholder, color = p.faint, fontSize = 15.sp) },
            visualTransformation = if (secure) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.brand, unfocusedBorderColor = p.border, focusedContainerColor = p.surface, unfocusedContainerColor = p.surface, focusedTextColor = p.text, unfocusedTextColor = p.text, cursorColor = p.brand),
        )
    }
}

@Composable fun Rule() { val p = LocalPal.current; Box(Modifier.fillMaxWidth().padding(vertical = 15.dp).height(1.dp).background(p.border)) }

@Composable
fun Feedback(text: String, success: Boolean = false, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Row(modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).background(if (success) p.mintSoft else p.dangerSoft).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(if (success) "✓" else "!", fontSize = 16.sp, color = if (success) p.mint else p.danger, fontWeight = FontWeight.W800)
        Text(text, color = if (success) p.mint else p.danger, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
fun HintBox(text: String, emoji: String = "🔒") {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(p.blueSoft).padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Text(emoji, fontSize = 16.sp); Text(text, color = p.muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
fun Segmented(items: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val p = LocalPal.current; val shape = RoundedCornerShape(14.dp)
    Row(Modifier.fillMaxWidth().padding(bottom = 23.dp).height(45.dp).clip(shape).background(p.surface).border(1.dp, p.border, shape).padding(4.dp)) {
        items.forEach { (id, label) ->
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(if (selected == id) p.brand else Color.Transparent).clickable { onSelect(id) }, contentAlignment = Alignment.Center) {
                Text(label, color = if (selected == id) Color.White else p.muted, fontSize = 12.sp, fontWeight = FontWeight.W800)
            }
        }
    }
}

/** Folha inferior (sem API experimental): fundo escurecido + painel arredondado rolável. */
@Composable
fun BottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPal.current; val none = remember { MutableInteractionSource() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color(0x7519160F)).clickable(interactionSource = none, indication = null, onClick = onDismiss), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 640.dp).clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(p.surface)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                    .verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp).size(width = 38.dp, height = 4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFC8C1B9)))
                content()
            }
        }
    }
}

@Composable
fun SheetHeader(title: String, onClose: () -> Unit, kicker: String? = null, subtitle: String? = null) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            if (kicker != null) Text(kicker.uppercase(), color = p.brand, fontSize = 10.sp, fontWeight = FontWeight.W900, letterSpacing = 1.1.sp, modifier = Modifier.padding(bottom = 6.dp))
            Text(title, color = p.text, fontSize = 21.sp, fontWeight = FontWeight.W900, letterSpacing = (-0.4).sp)
            if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Text("×", color = p.muted, fontSize = 28.sp, modifier = Modifier.clip(CircleShape).clickable(onClick = onClose).padding(horizontal = 10.dp))
    }
}

data class NavTab(val id: String, val label: String, val icon: String, val badge: Int = 0)

@Composable
fun BottomNavBar(tabs: List<NavTab>, active: String, onChange: (String) -> Unit) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().background(p.surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
        Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { t ->
                val sel = t.id == active
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { onChange(t.id) }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(width = 42.dp, height = 28.dp).clip(RoundedCornerShape(12.dp)).background(if (sel) p.brandSoft else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text(t.icon, color = if (sel) p.brand else p.muted, fontSize = 20.sp)
                        if (t.badge > 0) Box(Modifier.align(Alignment.TopEnd).size(16.dp).clip(CircleShape).background(p.brand), contentAlignment = Alignment.Center) { Text("${t.badge}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.W800) }
                    }
                    Text(t.label, color = if (sel) p.brand else p.muted, fontSize = 11.sp, fontWeight = if (sel) FontWeight.W800 else FontWeight.W600)
                }
            }
        }
    }
}

/** Cartão de tarefa/ocorrência (emoji grande, responsável, estado e, opcionalmente, o botão "Já fiz"). */
@Composable
fun TaskCard(
    name: String, emoji: String, colorHex: String, meta: String, memberName: String?, memberColor: String?, mine: Boolean, statusLabel: String, statusTone: TagTone,
    done: Boolean = false, extraTags: List<Pair<String, TagTone>> = emptyList(), onClick: (() -> Unit)? = null, compact: Boolean = false,
    actionLabel: String? = null, onAction: (() -> Unit)? = null,
) {
    val p = LocalPal.current
    CCard(Modifier.padding(bottom = 10.dp), onClick = onClick, padding = if (compact) 14.dp else 15.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(parseColor(colorHex).copy(alpha = 0.10f)), contentAlignment = Alignment.Center) { Text(emoji.ifBlank { "📌" }, fontSize = if (compact) 22.sp else 25.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(name, color = if (done) p.muted else p.text, fontSize = 16.sp, fontWeight = FontWeight.W800, textDecoration = if (done) TextDecoration.LineThrough else null)
                if (meta.isNotBlank()) Text(meta, color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (memberName != null) { Avatar(memberName, memberColor, 23.dp); Text(if (mine) "É comigo" else memberName, color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.W700) }
                else Tag("Livre — qualquer um", TagTone.Lavender)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                extraTags.forEach { (l, t) -> Tag(l, t) }
                Tag(statusLabel, statusTone)
            }
        }
        if (actionLabel != null && onAction != null) PButton(actionLabel, onAction, Modifier.fillMaxWidth().padding(top = 13.dp), variant = BtnVariant.Soft)
    }
}
