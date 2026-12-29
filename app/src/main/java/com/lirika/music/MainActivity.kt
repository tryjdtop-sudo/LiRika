package com.lirika.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private data class Palette(val name: String, val bg: Color, val surface: Color, val card: Color, val accent: Color, val text: Color, val muted: Color)
private val palettes = listOf(
    Palette("Midnight", Color(0xFF090B14), Color(0xFF111522), Color(0xFF1A2030), Color(0xFFB69CFF), Color(0xFFF4F2FF), Color(0xFF9299AD)),
    Palette("Aurora", Color(0xFF081514), Color(0xFF10221F), Color(0xFF19332E), Color(0xFF7CE0C1), Color(0xFFE9FFF7), Color(0xFF91B7AA)),
    Palette("Ocean", Color(0xFF071522), Color(0xFF102638), Color(0xFF18364A), Color(0xFF64C9F5), Color(0xFFEAF8FF), Color(0xFF8EADBE)),
    Palette("Light", Color(0xFFF3F4F8), Color(0xFFFFFFFF), Color(0xFFE8EAF1), Color(0xFF6856D9), Color(0xFF171827), Color(0xFF77798A))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("liricka_prefs", MODE_PRIVATE)
        setContent {
            var themeName by remember { mutableStateOf(prefs.getString("theme", "Midnight") ?: "Midnight") }
            var winter by remember { mutableStateOf(prefs.getBoolean("winter", false)) }
            val palette = palettes.firstOrNull { it.name == themeName } ?: palettes.first()
            LaunchedEffect(themeName, winter) {
                prefs.edit().putString("theme", themeName).putBoolean("winter", winter).apply()
            }
            LiRikaApp(
                palette = palette,
                winter = winter,
                onTheme = { themeName = it },
                onWinter = { winter = it }
            )
        }
    }
}

@Composable
private fun LiRikaApp(palette: Palette, winter: Boolean, onTheme: (String) -> Unit, onWinter: (Boolean) -> Unit) {
    var tab by remember { mutableStateOf("Главная") }
    var playerOpen by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val bg = if (winter) Color(0xFF0A1725) else palette.bg
    val accent = if (winter) Color(0xFF9ADCF7) else palette.accent
    val p = palette.copy(bg = bg, accent = accent)
    MaterialTheme(colorScheme = darkColorScheme(
        background = p.bg, surface = p.surface, primary = p.accent,
        onBackground = p.text, onSurface = p.text, onPrimary = Color(0xFF10131D)
    )) {
        Box(Modifier.fillMaxSize().background(p.bg)) {
            Column(Modifier.fillMaxSize()) {
                if (playerOpen) {
                    FullPlayer(p, playing, onPlay = { playing = !playing }, onClose = { playerOpen = false })
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (tab) {
                            "Главная" -> HomeScreen(p, onOpenPlayer = { playerOpen = true }, onOpenSettings = { tab = "Настройки" })
                            "Поиск" -> SearchScreen(p, query, { query = it }, onOpenPlayer = { playerOpen = true })
                            "Медиатека" -> LibraryScreen(p, onOpenPlayer = { playerOpen = true })
                            else -> SettingsScreen(p, winter, onTheme, onWinter)
                        }
                    }
                    MiniPlayer(p, playing, onOpen = { playerOpen = true }, onPlay = { playing = !playing })
                    NavigationBar(containerColor = p.surface, tonalElevation = 0.dp, windowInsets = WindowInsets.navigationBars) {
                        val entries = listOf(Triple("Главная", Icons.Filled.Home, "Главная"), Triple("Поиск", Icons.Filled.Search, "Поиск"), Triple("Медиатека", Icons.Filled.LibraryMusic, "Медиатека"), Triple("Настройки", Icons.Filled.Tune, "Настройки"))
                        entries.forEach { (label, icon, key) ->
                            NavigationBarItem(
                                selected = tab == key,
                                onClick = { tab = key },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = p.accent, selectedTextColor = p.accent, unselectedIconColor = p.muted, unselectedTextColor = p.muted, indicatorColor = p.card)
                            )
                        }
                    }
                }
            }
            if (winter) Snowfall(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun HomeScreen(p: Palette, onOpenPlayer: () -> Unit, onOpenSettings: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("LIRIKA", color = p.accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Почувствуй музыку.", color = p.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("Твой звук. Твоё настроение.", color = p.muted, fontSize = 13.sp)
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp).clip(CircleShape).background(p.card)) {
                    Icon(Icons.Filled.Settings, contentDescription = "Открыть настройки", tint = p.accent)
                }
            }
        }
        item {
            Text("ТВОЙ ВЕЧЕР", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(218.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF34285E), Color(0xFF1A4660), Color(0xFF10232F)))).clickable { onOpenPlayer() }) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color(0x5577DCCB), size.minDimension * .34f, Offset(size.width * .78f, size.height * .18f))
                    drawCircle(Color(0x447D65D9), size.minDimension * .27f, Offset(size.width * .18f, size.height * .85f))
                }
                Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) {
                    Text("ПОДБОРКА ДНЯ", color = Color(0xFFBDEDE5), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("В потоке", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("Мелодии, которые попадают в точку", color = Color(0xFFD5E3E9), fontSize = 12.sp)
                }
                Box(Modifier.align(Alignment.TopEnd).padding(18.dp).size(48.dp).clip(CircleShape).background(Color(0x55FFFFFF)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
            }
        }
        item { SectionTitle("Недавно звучало", "ВСЁ", p) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AlbumCard(p, "Afterglow", "Электронное • 2026", listOf(Color(0xFFEA9A72), Color(0xFF6D3C74)), Modifier.weight(1f), onOpenPlayer)
                AlbumCard(p, "Blue hour", "Спокойное • 2025", listOf(Color(0xFF72C7DB), Color(0xFF253E75)), Modifier.weight(1f), onOpenPlayer)
            }
        }
        item { SectionTitle("Для твоего настроения", "ПОДБОРКИ", p) }
        items(listOf("Ночной город" to "42 трека • мягкий ритм", "На повторе" to "Твои любимые композиции", "Тихий космос" to "Музыка для перезагрузки")) { (title, subtitle) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface).clickable { onOpenPlayer() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(p.accent.copy(alpha=.8f), p.card))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.GraphicEq, null, tint = p.bg)
                }
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text(title, color = p.text, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, color = p.muted, fontSize = 11.sp)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = p.muted)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String, p: Palette) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(action, color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun AlbumCard(p: Palette, title: String, subtitle: String, colors: List<Color>, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable { onClick() }) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(colors)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.White.copy(alpha=.18f), size.minDimension*.31f, Offset(size.width*.52f,size.height*.48f))
                drawCircle(colors.first().copy(alpha=.55f), size.minDimension*.19f, Offset(size.width*.68f,size.height*.65f))
            }
            Icon(Icons.Filled.GraphicEq, null, tint = Color.White.copy(alpha=.85f), modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(9.dp))
        Text(title, color = p.text, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(subtitle, color = p.muted, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun SearchScreen(p: Palette, query: String, onQuery: (String) -> Unit, onOpenPlayer: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp).padding(top = 28.dp)) {
        Text("Найди свой звук", color = p.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Поиск по трекам, артистам и альбомам", color = p.muted, fontSize = 12.sp)
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(value = query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Что будем слушать?", color = p.muted) }, leadingIcon = { Icon(Icons.Filled.Search, null, tint = p.accent) }, shape = RoundedCornerShape(18.dp), singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.accent, unfocusedBorderColor = p.card, focusedTextColor = p.text, unfocusedTextColor = p.text))
        Spacer(Modifier.height(26.dp))
        Text("ЖАНРЫ И НАСТРОЕНИЯ", color = p.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(14.dp))
        val genres = listOf("Электроника", "Инди", "Хип-хоп", "Ambient", "Поп", "Рок", "Для фокуса", "Ночь")
        genres.chunked(2).forEachIndexed { index, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                pair.forEachIndexed { j, genre ->
                    val colors = listOf(Color(0xFF49386F), Color(0xFF245568), Color(0xFF69433D), Color(0xFF28594E))
                    Box(Modifier.weight(1f).height(84.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(colors[(index+j)%4], p.surface))).clickable { onQuery(genre) }.padding(15.dp), contentAlignment = Alignment.BottomStart) {
                        Text(genre, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
        if (query.isNotBlank()) Text("Поиск: $query", color = p.accent, modifier = Modifier.padding(top = 12.dp).clickable { onOpenPlayer() })
    }
}

@Composable
private fun LibraryScreen(p: Palette, onOpenPlayer: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp)) {
        Text("Медиатека", color = p.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Всё, что хочется сохранить.", color = p.muted, fontSize = 13.sp)
        Spacer(Modifier.height(22.dp))
        listOf(Triple(Icons.Filled.Favorite, "Любимые треки", "Твоя личная коллекция"), Triple(Icons.Filled.Album, "Альбомы", "Собрано по настроению"), Triple(Icons.Filled.QueueMusic, "Плейлисты", "Твои музыкальные истории"), Triple(Icons.Filled.DownloadDone, "Загрузки", "Музыка офлайн")).forEach { (icon, title, sub) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(18.dp)).background(p.surface).clickable { onOpenPlayer() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = p.accent, modifier = Modifier.size(25.dp))
                Column(Modifier.weight(1f).padding(start = 15.dp)) { Text(title, color = p.text, fontWeight = FontWeight.SemiBold); Text(sub, color = p.muted, fontSize = 11.sp) }
                Icon(Icons.Filled.ChevronRight, null, tint = p.muted)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("НЕДАВНО ДОБАВЛЕНО", color = p.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Color(0xFF8B70C8), Color(0xFF25485D)))), contentAlignment = Alignment.Center) { Icon(Icons.Filled.MusicNote, null, tint = Color.White) }
            Column(Modifier.weight(1f).padding(start = 13.dp)) { Text("Midnight drive", color = p.text, fontWeight = FontWeight.SemiBold); Text("LiRika selection", color = p.muted, fontSize = 11.sp) }
            IconButton(onClick = onOpenPlayer) { Icon(Icons.Filled.PlayCircle, null, tint = p.accent, modifier = Modifier.size(30.dp)) }
        }
    }
}

@Composable
private fun SettingsScreen(p: Palette, winter: Boolean, onTheme: (String) -> Unit, onWinter: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp).padding(top = 24.dp).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text("ТВОЯ МУЗЫКА. ТВОИ ПРАВИЛА.", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(8.dp))
        Text("Настройки", color = p.text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text("Настрой LiRika под своё настроение.", color = p.muted, fontSize = 13.sp)
        Spacer(Modifier.height(28.dp))
        Text("ВНЕШНИЙ ВИД", color = p.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text("Выбери атмосферу", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text("Изменения применяются сразу ко всему приложению.", color = p.muted, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
        palettes.forEach { palette ->
            val selected = p.name == palette.name
            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(18.dp)).background(if (selected) p.card else p.surface).clickable { onTheme(palette.name) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(72.dp).height(46.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(palette.bg, palette.surface, palette.accent)))) {
                    Row(Modifier.align(Alignment.BottomStart).padding(7.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(palette.bg, palette.card, palette.accent).forEach { Box(Modifier.size(9.dp).clip(CircleShape).background(it)) }
                    }
                }
                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                    Text(palette.name, color = p.text, fontWeight = FontWeight.SemiBold)
                    Text(when (palette.name) { "Midnight" -> "Глубокая ночь"; "Aurora" -> "Северное сияние"; "Ocean" -> "Морская глубина"; else -> "Чистый свет" }, color = p.muted, fontSize = 11.sp)
                }
                if (selected) Icon(Icons.Filled.CheckCircle, null, tint = p.accent)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("СЕЗОННОЕ ОФОРМЛЕНИЕ", color = p.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFF142F46), Color(0xFF10202E)))).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF183B55)), contentAlignment = Alignment.Center) { Icon(Icons.Filled.AcUnit, null, tint = Color(0xFF9ADCF7)) }
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Text("Зимняя атмосфера", color = Color(0xFFEAF8FF), fontWeight = FontWeight.SemiBold)
                Text("Снегопад поверх экранов LiRika", color = Color(0xFF9BBBCB), fontSize = 11.sp)
            }
            Switch(checked = winter, onCheckedChange = onWinter, colors = SwitchDefaults.colors(checkedThumbColor = p.bg, checkedTrackColor = p.accent))
        }
        Spacer(Modifier.height(20.dp))
        Spacer(Modifier.height(18.dp))
        Text("LiRika • версия 2.0", color = p.muted, fontSize = 11.sp)
        Text("Музыка начинается с настроения.", color = p.muted, fontSize = 11.sp)
    }
}

@Composable
private fun MiniPlayer(p: Palette, playing: Boolean, onOpen: () -> Unit, onPlay: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp).shadow(10.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(p.card).clickable { onOpen() }.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFFB17C9F), Color(0xFF385C83)))), contentAlignment = Alignment.Center) { Icon(Icons.Filled.GraphicEq, null, tint = Color.White) }
        Column(Modifier.weight(1f).padding(start = 11.dp)) {
            Text("Midnight drive", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text("LiRika • подборка", color = p.muted, fontSize = 10.sp)
        }
        IconButton(onClick = onPlay) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = p.accent) }
        IconButton(onClick = onOpen) { Icon(Icons.Filled.OpenInFull, null, tint = p.muted) }
    }
}

@Composable
private fun FullPlayer(p: Palette, playing: Boolean, onPlay: () -> Unit, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, null, tint = p.text) }
            Text("СЕЙЧАС ИГРАЕТ", color = p.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = {}) { Icon(Icons.Filled.MoreHoriz, null, tint = p.text) }
        }
        Spacer(Modifier.weight(.7f))
        Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(10.dp).shadow(28.dp, RoundedCornerShape(30.dp)).clip(RoundedCornerShape(30.dp)).background(Brush.linearGradient(listOf(Color(0xFFB67A9D), Color(0xFF4A578D), Color(0xFF152F48)))), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.White.copy(alpha=.12f), size.minDimension*.34f, Offset(size.width*.52f,size.height*.43f))
                drawCircle(Color(0x5589D6D0), size.minDimension*.22f, Offset(size.width*.72f,size.height*.68f))
                drawCircle(Color(0x557B65A9), size.minDimension*.18f, Offset(size.width*.25f,size.height*.72f))
            }
            Icon(Icons.Filled.GraphicEq, null, tint = Color.White.copy(alpha=.9f), modifier = Modifier.size(84.dp))
        }
        Spacer(Modifier.weight(.65f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Midnight drive", color = p.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("LiRika selection", color = p.muted, fontSize = 13.sp)
            }
            IconButton(onClick = {}) { Icon(Icons.Filled.FavoriteBorder, null, tint = p.accent) }
        }
        Spacer(Modifier.height(20.dp))
        var progress by remember { mutableFloatStateOf(.38f) }
        Slider(value = progress, onValueChange = { progress = it }, colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.card))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("1:24", color = p.muted, fontSize = 10.sp); Text("3:48", color = p.muted, fontSize = 10.sp) }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) { Icon(Icons.Filled.Shuffle, null, tint = p.muted) }
            IconButton(onClick = {}) { Icon(Icons.Filled.SkipPrevious, null, tint = p.text, modifier = Modifier.size(34.dp)) }
            Box(Modifier.size(68.dp).clip(CircleShape).background(p.accent).clickable { onPlay() }, contentAlignment = Alignment.Center) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = p.bg, modifier = Modifier.size(38.dp)) }
            IconButton(onClick = {}) { Icon(Icons.Filled.SkipNext, null, tint = p.text, modifier = Modifier.size(34.dp)) }
            IconButton(onClick = {}) { Icon(Icons.Filled.Repeat, null, tint = p.muted) }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Icon(Icons.Filled.Devices, null, tint = p.muted)
            Icon(Icons.Filled.QueueMusic, null, tint = p.muted)
        }
    }
}

@Composable
private fun Snowfall(modifier: Modifier = Modifier) {
    val flakes = remember { List(46) { i -> Triple((i * 73 % 997) / 997f, (i * 137 % 991) / 991f, 1.2f + (i % 4) * .65f) } }
    val transition = rememberInfiniteTransition(label = "snow")
    val phase by transition.animateFloat(initialValue = 0f, targetValue = 1f, animationSpec = infiniteRepeatable(tween(9500, easing = LinearEasing), RepeatMode.Restart), label = "snowfall")
    Canvas(modifier) {
        flakes.forEachIndexed { index, flake ->
            val x = flake.first * size.width + sin((phase * 2 * PI + index).toFloat()) * 12f
            val y = ((flake.second + phase * (0.55f + (index % 5) * .09f)) % 1f) * size.height
            drawCircle(Color(0xFFDAF3FF).copy(alpha = .26f + (index % 3) * .12f), flake.third, Offset(x, y))
        }
    }
}
