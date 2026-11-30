package com.chriisworkss.pesotrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chriisworkss.pesotrack.data.Accent
import com.chriisworkss.pesotrack.data.Settings
import com.chriisworkss.pesotrack.data.ThemeMode
import com.chriisworkss.pesotrack.domain.*
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val light = lightColorScheme(primary = Color(0xFF086549), onPrimary = Color.White,
    primaryContainer = Color(0xFFBCEBD0), onPrimaryContainer = Color(0xFF0C3728),
    secondary = Color(0xFF4B6356), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9E9DE), onSecondaryContainer = Color(0xFF233B2F),
    background = Color(0xFFF7F8F2), onBackground = Color(0xFF192720),
    surface = Color(0xFFF7F8F2), onSurface = Color(0xFF192720),
    surfaceVariant = Color(0xFFE3EBE3), onSurfaceVariant = Color(0xFF45574D),
    surfaceContainer = Color(0xFFEBF1E9), surfaceContainerHigh = Color(0xFFE4EBE3),
    surfaceContainerLow = Color(0xFFF1F4EE), outline = Color(0xFF6C7C71),
    outlineVariant = Color(0xFFD2DED3), error = Color(0xFFA22F3C))
private val dark = darkColorScheme(primary = Color(0xFF8FE1B5), onPrimary = Color(0xFF12382A),
    primaryContainer = Color(0xFF235740), onPrimaryContainer = Color(0xFFBEF5D3),
    secondary = Color(0xFFABCBBA), onSecondary = Color(0xFF18372A),
    secondaryContainer = Color(0xFF2B4236), onSecondaryContainer = Color(0xFFD1E9D9),
    background = Color(0xFF101A15), onBackground = Color(0xFFE0ECE3),
    surface = Color(0xFF101A15), onSurface = Color(0xFFE0ECE3),
    surfaceVariant = Color(0xFF293A30), onSurfaceVariant = Color(0xFFB6C8BA),
    surfaceContainer = Color(0xFF1A2820), surfaceContainerHigh = Color(0xFF23332A),
    surfaceContainerLow = Color(0xFF15221A), outline = Color(0xFF91A698),
    outlineVariant = Color(0xFF3B4A40), error = Color(0xFFFFB2BA))
internal val LocalSettings = staticCompositionLocalOf { Settings() }

@Composable fun PesoTheme(settings: Settings, content: @Composable () -> Unit) {
    val night = when (settings.theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    CompositionLocalProvider(LocalSettings provides settings) {
        MaterialTheme(colorScheme = if (night) dark else light, shapes = Shapes(
            small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(32.dp)
        ), content = content)
    }
}

@Composable fun pesos(amount: Long) = money(amount, LocalSettings.current.code)
fun monthLabel(month: YearMonth): String = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
fun Accent.swatch() = when (this) {
    Accent.Emerald -> Color(0xFF196844)
    Accent.Indigo -> Color(0xFF454F94)
    Accent.Amber -> Color(0xFF845917)
    Accent.Rose -> Color(0xFF903C59)
    Accent.Slate -> Color(0xFF425867)
}

@Composable fun Page(content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = 760.dp).fillMaxSize(), contentPadding = PaddingValues(
            start = 18.dp, end = 18.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Header(title: String, back: (() -> Unit)? = null, action: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(title = { Text(title, fontWeight = FontWeight.Bold) }, navigationIcon = {
        if (back != null) IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
    }, actions = action, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
}

@Composable fun Section(title: String, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        action?.invoke()
    }
}

@Composable fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
    }
}

@Composable fun Empty(title: String, text: String) = Panel {
    Text(title, fontWeight = FontWeight.SemiBold)
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable fun Tile(title: String, detail: String, end: String = "", glyph: String = "",
    accent: Accent = Accent.Emerald, click: (() -> Unit)? = null) {
    val inner: @Composable () -> Unit = {
        ListItem(headlineContent = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium) },
            supportingContent = { Text(detail, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            leadingContent = if (glyph.isEmpty()) null else ({
                Box(Modifier.size(38.dp).background(accent.swatch(), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Text(glyph, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }), trailingContent = if (end.isEmpty()) null else ({ Text(end, fontWeight = FontWeight.SemiBold) }),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent))
    }
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    if (click != null) Card(click, Modifier.fillMaxWidth(), colors = colors, content = { inner() })
    else Card(Modifier.fillMaxWidth(), colors = colors, content = { inner() })
}

@Composable fun MonthPicker(month: YearMonth, onMonth: (YearMonth) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        OutlinedIconButton(onClick = { onMonth(month.minusMonths(1)) }, enabled = month.year > 1900 || month.monthValue > 1,
            modifier = Modifier.semantics { contentDescription = "Previous month" }) {
            Text("‹", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 2.dp))
        }
        TextButton(onClick = { onMonth(YearMonth.now()) }) {
            Text(monthLabel(month), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        OutlinedIconButton(onClick = { onMonth(month.plusMonths(1)) }, enabled = month.year < 2200 || month.monthValue < 12,
            modifier = Modifier.semantics { contentDescription = "Next month" }) {
            Text("›", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun <T> Picker(label: String, current: String, options: List<Pair<T, String>>, select: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded, { expanded = it }) {
        OutlinedTextField(current, {}, readOnly = true, label = { Text(label) }, singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable))
        ExposedDropdownMenu(expanded, { expanded = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { expanded = false; select(value) })
            }
        }
    }
}

@Composable fun Field(label: String, value: String, change: (String) -> Unit, maximum: Int = 100,
    keyboard: KeyboardType = KeyboardType.Text, multiline: Boolean = false) {
    OutlinedTextField(value, { if (it.length <= maximum) change(it) }, Modifier.fillMaxWidth(), label = { Text(label) },
        singleLine = !multiline, maxLines = if (multiline) 4 else 1, keyboardOptions = KeyboardOptions(keyboardType = keyboard))
}

@Composable fun SwitchRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, onCheckedChange = null)
    }
}

@Composable fun BudgetProgress(status: BudgetStatus) {
    val percent = status.percent?.let { "$it%" } ?: "No spending limit"
    val qualifier = when {
        status.overspent -> "$percent · Over limit"
        status.approaching -> "$percent · Near limit"
        else -> percent
    }
    Text("${pesos(status.spent)} spent of ${pesos(status.limit)}", style = MaterialTheme.typography.bodyMedium)
    LinearProgressIndicator(progress = { status.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(),
        color = if (status.overspent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
    Text(qualifier, style = MaterialTheme.typography.labelMedium,
        color = if (status.overspent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
}
