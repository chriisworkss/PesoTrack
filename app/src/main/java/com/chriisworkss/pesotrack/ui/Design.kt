package com.chriisworkss.pesotrack.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chriisworkss.pesotrack.R
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val light = lightColorScheme(
    primary = Color(0xFF007753), onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F2E5), onPrimaryContainer = Color(0xFF074D38),
    secondary = Color(0xFF445F72), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2EDF5), onSecondaryContainer = Color(0xFF123C56),
    background = Color(0xFFF3F6F9), onBackground = Color(0xFF172333),
    surface = Color.White, onSurface = Color(0xFF172333),
    surfaceVariant = Color(0xFFEAF0F5), onSurfaceVariant = Color(0xFF4D5E6F),
    surfaceContainer = Color(0xFFF0F4F8), surfaceContainerHigh = Color(0xFFE4EBF2),
    surfaceContainerLow = Color.White, outline = Color(0xFF718294),
    outlineVariant = Color(0xFFD7E1EA), error = Color(0xFFAC2837),
    errorContainer = Color(0xFFFCE7EA), onErrorContainer = Color(0xFF811628)
)
private val dark = darkColorScheme(
    primary = Color(0xFF10B981), onPrimary = Color(0xFF061F16),
    primaryContainer = Color(0xFF173A32), onPrimaryContainer = Color(0xFF8BEBCB),
    secondary = Color(0xFFA9C6DD), onSecondary = Color(0xFF1A3143),
    secondaryContainer = Color(0xFF24394A), onSecondaryContainer = Color(0xFFD1E9FC),
    background = Color(0xFF0C1015), onBackground = Color(0xFFEDF3FA),
    surface = Color(0xFF161D25), onSurface = Color(0xFFEDF3FA),
    surfaceVariant = Color(0xFF222C36), onSurfaceVariant = Color(0xFFAFBDCA),
    surfaceContainer = Color(0xFF161D25), surfaceContainerHigh = Color(0xFF222C36),
    surfaceContainerLow = Color(0xFF161D25), outline = Color(0xFF8395A8),
    outlineVariant = Color(0xFF33414F), error = Color(0xFFF87171),
    errorContainer = Color(0xFF45272E), onErrorContainer = Color(0xFFFFB8BD)
)
internal val LocalSettings = staticCompositionLocalOf { Settings() }
private val LocalNight = staticCompositionLocalOf { false }
private val LocalMasked = staticCompositionLocalOf { false }

@Composable fun PesoTheme(settings: Settings, content: @Composable () -> Unit) {
    val night = when (settings.theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val type = Typography()
    CompositionLocalProvider(LocalSettings provides settings, LocalNight provides night, LocalContentColor provides
        (if (night) dark.onSurface else light.onSurface)) {
        MaterialTheme(colorScheme = if (night) dark else light, shapes = Shapes(
            small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp), extraLarge = RoundedCornerShape(22.dp)
        ), typography = type.copy(
            headlineLarge = type.headlineLarge.copy(fontSize = 38.sp, lineHeight = 45.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.4).sp),
            headlineSmall = type.headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
            titleLarge = type.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.35).sp),
            titleMedium = type.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            bodyMedium = type.bodyMedium.copy(letterSpacing = 0.sp),
            labelMedium = type.labelMedium.copy(letterSpacing = 0.sp)
        ), content = content)
    }
}

@Composable fun BalanceMask(hide: Boolean, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalMasked provides hide, content = content)

@Composable fun pesos(amount: Long) = if (LocalMasked.current) "Hidden" else money(amount, LocalSettings.current.code)
@Composable fun animatedBalance(amount: Long) {
    val style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum")
    if (LocalMasked.current) Text("Balance hidden", style = style)
    else AnimatedContent(amount, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(100)) }, label = "balance") {
        Text(pesos(it), style = style)
    }
}
@Composable fun incomeTone() = if (LocalNight.current) Color(0xFF34D399) else Color(0xFF087653)
@Composable fun expenseTone() = if (LocalNight.current) Color(0xFFF87171) else Color(0xFFAC2837)
@Composable fun warningTone() = if (LocalNight.current) Color(0xFFFBBF24) else Color(0xFF875000)
@Composable fun Kind.tone() = when (this) {
    Kind.Income -> incomeTone()
    Kind.Expense -> expenseTone()
    Kind.Transfer -> MaterialTheme.colorScheme.secondary
}
private val wholeMonth = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val monthDay = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
fun monthLabel(month: YearMonth): String = month.format(wholeMonth)
fun dateLabel(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(monthDay)
@Composable fun Accent.swatch() = if (LocalNight.current) when (this) {
    Accent.Emerald -> Color(0xFF6EDEC0)
    Accent.Indigo -> Color(0xFFB5BEFF)
    Accent.Amber -> Color(0xFFF6CA73)
    Accent.Rose -> Color(0xFFF2ADC2)
    Accent.Slate -> Color(0xFFBAD1E5)
} else when (this) {
    Accent.Emerald -> Color(0xFF147257)
    Accent.Indigo -> Color(0xFF4B56A4)
    Accent.Amber -> Color(0xFF81500D)
    Accent.Rose -> Color(0xFF913E60)
    Accent.Slate -> Color(0xFF435F77)
}

@Composable fun Page(content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = 760.dp).fillMaxSize(), contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable fun Header(title: String, brand: Boolean = false, back: (() -> Unit)? = null,
    action: @Composable RowScope.() -> Unit = {}) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp).heightIn(min = 58.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (back != null) IconButton(back) { PIcon(PesoIcon.Back, "Back") }
            if (brand) Image(painterResource(R.drawable.pt_wordmark), null, Modifier.size(30.dp))
            Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            action()
        }
    }
}

@Composable fun Section(title: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        action?.invoke()
    }
}

@Composable fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val palette = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = palette.surface,
        border = BorderStroke(1.dp, palette.outlineVariant.copy(alpha = .58f))) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable fun Symbol(icon: PesoIcon, color: Color = MaterialTheme.colorScheme.primary, box: Int = 38) {
    Box(Modifier.size(box.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = .13f)),
        contentAlignment = Alignment.Center) { PIcon(icon, modifier = Modifier.size(20.dp), tint = color) }
}

@Composable fun Empty(title: String, text: String, icon: PesoIcon = PesoIcon.Ledger,
    actionLabel: String? = null, action: (() -> Unit)? = null) = Panel {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val ink = MaterialTheme.colorScheme.primary
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                drawRoundRect(ink.copy(alpha = .09f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()))
                drawLine(ink.copy(alpha = .28f), androidx.compose.ui.geometry.Offset(8.dp.toPx(), size.height - 8.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()))
            }
            PIcon(icon, modifier = Modifier.size(28.dp), tint = ink)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (action != null && actionLabel != null) TextButton(action) { Text(actionLabel) }
}

@Composable fun Tile(title: String, detail: String, end: String = "", icon: PesoIcon? = null,
    accent: Accent = Accent.Slate, amountColor: Color = Color.Unspecified, chevron: Boolean = false,
    click: (() -> Unit)? = null) {
    val enabled = click?.let { Modifier.clickable(onClick = it, role = Role.Button) } ?: Modifier
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).then(enabled).heightIn(min = 54.dp)
        .padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (icon != null) Symbol(icon, accent.swatch())
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (end.isNotEmpty()) Text(end, Modifier.widthIn(max = 140.dp), color = amountColor,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.SemiBold)
        if (chevron) PIcon(PesoIcon.Next, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable fun MonthPicker(month: YearMonth, onMonth: (YearMonth) -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonth(month.minusMonths(1)) }, enabled = month > YearMonth.of(1900, 1)) {
                PIcon(PesoIcon.Back, "Previous month", Modifier.size(17.dp))
            }
            TextButton(onClick = { onMonth(YearMonth.now()) }, contentPadding = PaddingValues(horizontal = 2.dp)) {
                Text(monthLabel(month), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = { onMonth(month.plusMonths(1)) }, enabled = month < YearMonth.of(2200, 12)) {
                PIcon(PesoIcon.Next, "Next month", Modifier.size(17.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun <T> Picker(label: String, current: String, options: List<Pair<T, String>>,
    optionIcon: ((T) -> PesoIcon?)? = null, select: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded, { expanded = it }) {
        OutlinedTextField(current, {}, readOnly = true, label = { Text(label) }, singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable))
        ExposedDropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 320.dp)) {
            options.forEach { (value, text) ->
                val icon = optionIcon?.invoke(value)
                DropdownMenuItem(text = { Text(text) }, leadingIcon = icon?.let { { PIcon(it) } },
                    onClick = { expanded = false; select(value) })
            }
        }
    }
}

@Composable fun Field(label: String, value: String, change: (String) -> Unit, maximum: Int = 100,
    keyboard: KeyboardType = KeyboardType.Text, multiline: Boolean = false, icon: PesoIcon? = null) {
    OutlinedTextField(value, { if (it.length <= maximum) change(it) }, Modifier.fillMaxWidth(), label = { Text(label) },
        leadingIcon = icon?.let { { PIcon(it) } }, singleLine = !multiline, maxLines = if (multiline) 4 else 1,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard))
}

private val amountPattern = Regex("-?[0-9]*(\\.[0-9]{0,2})?")

@Composable fun AmountField(label: String, value: String, signed: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, {
        val normalized = it.replace(',', '.').let { input ->
            when {
                input.startsWith("-.") -> "-0" + input.drop(1)
                input.startsWith(".") -> "0" + input
                else -> input
            }
        }
        if (normalized.length <= 16 && (signed || !normalized.startsWith('-')) &&
            normalized.matches(amountPattern)) change(normalized)
    }, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
        leadingIcon = { PIcon(PesoIcon.Cash) }, trailingIcon = if (signed) ({
            TextButton({ change(if (value.startsWith('-')) value.drop(1) else "-$value") },
                contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text(if (value.startsWith('-')) "Make positive" else "Make negative", style = MaterialTheme.typography.labelSmall)
            }
        }) else null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}


@Composable fun SwitchRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, onCheckedChange = null)
    }
}
@Composable fun Meter(value: Float, tone: Color = MaterialTheme.colorScheme.primary) {
    val target = value.coerceIn(0f, 1f)
    val motion by animateFloatAsState(target, tween(320), label = "progress")
    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) }) {
        Box(Modifier.fillMaxWidth(motion).fillMaxHeight().background(tone, RoundedCornerShape(4.dp)))
    }
}
@Composable fun BudgetProgress(status: BudgetStatus, masked: Boolean = false) {
    val tone = when {
        status.overspent -> expenseTone()
        status.approaching -> warningTone()
        else -> incomeTone()
    }
    val label = when {
        status.overspent -> "Over limit"
        status.approaching -> "Near limit"
        status.limit == 0L -> "Zero limit"
        else -> "On track"
    }
    if (masked) {
        Text("Budget amounts hidden", style = MaterialTheme.typography.bodySmall)
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("${pesos(status.spent)} of ${pesos(status.limit)}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text(status.percent?.let { "$it%" }.orEmpty(), color = tone, style = MaterialTheme.typography.labelLarge)
    }
    Meter(status.progress, tone)
    Text(label, color = tone, style = MaterialTheme.typography.labelMedium)
}
