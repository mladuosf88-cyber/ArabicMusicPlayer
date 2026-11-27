package com.example.arabicmusicplayer

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ArabicMusicPlayerApp() }
    }
}

private enum class PlayerTheme(val title: String, val subtitle: String) {
    Glass("البلورة", "Glassmorphism"),
    Minimal("واجهة بسيطة", "UI / UX"),
    Material("ماتيريال 3", "Material You"),
    Windows("ويندوز 11", "Acrylic")
}

private data class Accent(val name: String, val color: Color)
private val accents = listOf(
    Accent("أزرق", Color(0xFF579BFF)),
    Accent("أخضر", Color(0xFF48D597)),
    Accent("أحمر", Color(0xFFFF6878)),
    Accent("بنفسجي", Color(0xFFB58AFF))
)

private val LocalMusicViewModel = staticCompositionLocalOf<MusicViewModel> { error("MusicViewModel was not provided") }
private val LocalAudioPermissionGranted = staticCompositionLocalOf { false }
private val LocalRequestAudioPermission = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
private fun ArabicMusicPlayerApp() {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val musicViewModel: MusicViewModel = viewModel(factory = rememberMusicViewModelFactory(application))
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var audioPermissionGranted by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        audioPermissionGranted = granted
        if (granted) musicViewModel.scanAudioFiles()
    }
    val requestPermission = { permissionLauncher.launch(permission) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        audioPermissionGranted = granted
        if (granted) musicViewModel.scanAudioFiles() else requestPermission()
    }

    var theme by rememberSaveable { mutableStateOf(PlayerTheme.Material) }
    var accentIndex by rememberSaveable { mutableIntStateOf(0) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val accent = accents[accentIndex].color
    val background = when (theme) {
        PlayerTheme.Glass -> Brush.linearGradient(listOf(Color(0xFF101A38), Color(0xFF142B3B), Color(0xFF101629)))
        PlayerTheme.Minimal -> Brush.verticalGradient(listOf(Color(0xFF10131A), Color(0xFF0A0C11)))
        PlayerTheme.Material -> Brush.verticalGradient(listOf(Color(0xFF171B2A), Color(0xFF0D1018)))
        PlayerTheme.Windows -> Brush.linearGradient(listOf(Color(0xFF17263A), Color(0xFF101820), Color(0xFF111722)))
    }
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF08111C),
        secondary = accent.copy(alpha = 0.78f),
        background = Color(0xFF10131A),
        surface = Color(0xFF1A202B),
        onSurface = Color(0xFFF3F5FA),
        onBackground = Color(0xFFF3F5FA)
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalMusicViewModel provides musicViewModel,
        LocalAudioPermissionGranted provides audioPermissionGranted,
        LocalRequestAudioPermission provides requestPermission
    ) {
        MaterialTheme(colorScheme = scheme) {
            Box(Modifier.fillMaxSize().background(background)) {
                if (theme == PlayerTheme.Glass) GlassDecorations(accent)
                when (theme) {
                    PlayerTheme.Material -> MaterialLayout(theme, accent, settingsOpen, { settingsOpen = it }, { theme = it }, { accentIndex = it })
                    PlayerTheme.Windows -> WindowsLayout(theme, accent, settingsOpen, { settingsOpen = it }, { theme = it }, { accentIndex = it })
                    else -> SimpleLayout(theme, accent, settingsOpen, { settingsOpen = it }, { theme = it }, { accentIndex = it })
                }
            }
        }
    }
}

@Composable
private fun rememberMusicViewModelFactory(application: Application): androidx.lifecycle.ViewModelProvider.Factory =
    androidx.compose.runtime.remember(application) { MusicViewModel.Factory(application) }

@Composable
private fun GlassDecorations(accent: Color) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val marks = listOf(
            Triple(0.08f, 0.09f, 50), Triple(0.80f, 0.17f, 38),
            Triple(0.13f, 0.57f, 34), Triple(0.86f, 0.70f, 54),
            Triple(0.42f, 0.88f, 32), Triple(0.67f, 0.40f, 26)
        )
        marks.forEachIndexed { index, mark ->
            Text(
                text = if (index % 2 == 0) "♫" else "♪",
                color = accent.copy(alpha = 0.13f),
                fontSize = mark.third.sp,
                modifier = Modifier.padding(start = maxWidth * mark.first, top = maxHeight * mark.second)
            )
        }
        Box(Modifier.align(Alignment.TopEnd).padding(top = 95.dp, end = 35.dp).size(100.dp).blur(50.dp).background(accent.copy(alpha = 0.14f), CircleShape))
        Box(Modifier.align(Alignment.BottomStart).padding(bottom = 110.dp, start = 18.dp).size(130.dp).blur(60.dp).background(Color(0xFF59D9D0).copy(alpha = 0.1f), CircleShape))
    }
}

@Composable
private fun MaterialLayout(
    theme: PlayerTheme, accent: Color, settingsOpen: Boolean, setSettings: (Boolean) -> Unit,
    setTheme: (PlayerTheme) -> Unit, setAccent: (Int) -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF151A24).copy(alpha = 0.96f)) {
                NavigationBarItem(selected = !settingsOpen, onClick = { setSettings(false) }, icon = { Icon(Icons.Outlined.Home, null) }, label = { Text("المشغل") })
                NavigationBarItem(selected = false, onClick = { setSettings(false) }, icon = { Icon(Icons.Outlined.LibraryMusic, null) }, label = { Text("الأغاني") })
                NavigationBarItem(selected = settingsOpen, onClick = { setSettings(true) }, icon = { Icon(Icons.Outlined.Settings, null) }, label = { Text("الإعدادات") })
            }
        }
    ) { padding ->
        PlayerContent(theme, accent, settingsOpen, setSettings, setTheme, setAccent, Modifier.fillMaxSize().padding(padding))
    }
}

@Composable
private fun WindowsLayout(
    theme: PlayerTheme, accent: Color, settingsOpen: Boolean, setSettings: (Boolean) -> Unit,
    setTheme: (PlayerTheme) -> Unit, setAccent: (Int) -> Unit
) {
    Row(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.width(76.dp).fillMaxSize().padding(vertical = 18.dp).clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF263247).copy(alpha = 0.58f)).border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(12.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            SideIcon(Icons.Outlined.MusicNote, "الآن", !settingsOpen, accent) { setSettings(false) }
            SideIcon(Icons.Outlined.LibraryMusic, "مكتبتي", false, accent) { setSettings(false) }
            SideIcon(Icons.Outlined.Settings, "الإعدادات", settingsOpen, accent) { setSettings(true) }
        }
        PlayerContent(theme, accent, settingsOpen, setSettings, setTheme, setAccent, Modifier.weight(1f).fillMaxSize())
    }
}

@Composable
private fun SideIcon(icon: ImageVector, label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = label, tint = if (selected) accent else Color.White.copy(alpha = 0.65f), modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, fontSize = 10.sp, color = if (selected) Color.White else Color.White.copy(alpha = 0.62f), textAlign = TextAlign.Center)
    }
}

@Composable
private fun SimpleLayout(
    theme: PlayerTheme, accent: Color, settingsOpen: Boolean, setSettings: (Boolean) -> Unit,
    setTheme: (PlayerTheme) -> Unit, setAccent: (Int) -> Unit
) {
    PlayerContent(theme, accent, settingsOpen, setSettings, setTheme, setAccent, Modifier.fillMaxSize())
}

@Composable
private fun PlayerContent(
    theme: PlayerTheme, accent: Color, settingsOpen: Boolean, setSettings: (Boolean) -> Unit,
    setTheme: (PlayerTheme) -> Unit, setAccent: (Int) -> Unit, modifier: Modifier = Modifier
) {
    val musicViewModel = LocalMusicViewModel.current
    val permissionGranted = LocalAudioPermissionGranted.current
    val requestPermission = LocalRequestAudioPermission.current
    val songs by musicViewModel.tracks.collectAsState()
    val currentTrack by musicViewModel.currentTrack.collectAsState()
    val playing by musicViewModel.isPlaying.collectAsState()
    val positionMs by musicViewModel.positionMs.collectAsState()
    val durationMs by musicViewModel.durationMs.collectAsState()
    val scanning by musicViewModel.isScanning.collectAsState()
    val isGlass = theme == PlayerTheme.Glass
    val isWindows = theme == PlayerTheme.Windows
    val panelShape = if (isWindows) RoundedCornerShape(9.dp) else RoundedCornerShape(24.dp)
    val panel = when (theme) {
        PlayerTheme.Glass -> Color.White.copy(alpha = 0.075f)
        PlayerTheme.Windows -> Color(0xFF30405A).copy(alpha = 0.46f)
        PlayerTheme.Minimal -> Color(0xFF171B23)
        PlayerTheme.Material -> Color(0xFF1B202B)
    }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = if (isWindows) 28.dp else 22.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().widthIn(max = 560.dp), verticalAlignment = Alignment.CenterVertically) {
            if (settingsOpen) {
                IconButton(onClick = { setSettings(false) }) { Icon(Icons.Outlined.ArrowBack, contentDescription = "عودة", tint = Color.White) }
            } else {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(25.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(if (settingsOpen) "تخصيص المظهر" else "مساحة الموسيقى", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(if (settingsOpen) "اختر أسلوبك ولونك المفضل" else "ملفات صوتية من جهازك فقط", color = Color.White.copy(alpha = 0.63f), fontSize = 12.sp)
            }
            if (!isWindows && !settingsOpen && theme != PlayerTheme.Material) {
                IconButton(onClick = { setSettings(true) }) { Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات", tint = Color.White.copy(alpha = 0.8f)) }
            }
        }
        Spacer(Modifier.height(22.dp))
        if (settingsOpen) {
            SettingsContent(theme, accent, setTheme, accents.indexOfFirst { it.color == accent }, setAccent)
        } else {
            AlbumArtwork(theme, accent, panelShape, currentTrack?.title)
            Spacer(Modifier.height(25.dp))
            Text(currentTrack?.title ?: "اختر أغنية من جهازك", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(5.dp))
            Text(currentTrack?.let { listOfNotNull(it.artist, it.album).filter(String::isNotBlank).joinToString("  •  ") } ?: "لن نستخدم الإنترنت أو روابطاً خارجية", color = Color.White.copy(alpha = 0.62f), fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            Column(Modifier.fillMaxWidth().widthIn(max = 500.dp).clip(panelShape).background(panel).then(if (isGlass) Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), panelShape) else Modifier).padding(horizontal = 16.dp, vertical = 10.dp)) {
                Slider(
                    value = progress,
                    onValueChange = { fraction -> if (durationMs > 0L) musicViewModel.seekTo((fraction * durationMs).toLong()) },
                    valueRange = 0f..1f,
                    enabled = durationMs > 0L,
                    colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.18f))
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDuration(positionMs), color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                    Text(formatDuration(durationMs), color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                IconButton(onClick = { musicViewModel.playPrevious() }, modifier = Modifier.size(54.dp)) { Icon(Icons.Outlined.SkipPrevious, contentDescription = "السابق", tint = Color.White, modifier = Modifier.size(30.dp)) }
                Surface(shape = if (isWindows) RoundedCornerShape(9.dp) else CircleShape, color = accent, modifier = Modifier.size(68.dp).clickable { musicViewModel.togglePlayback() }) {
                    Box(contentAlignment = Alignment.Center) { Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = if (playing) "إيقاف مؤقت" else "تشغيل", tint = Color(0xFF09111C), modifier = Modifier.size(36.dp)) }
                }
                IconButton(onClick = { musicViewModel.playNext() }, modifier = Modifier.size(54.dp)) { Icon(Icons.Outlined.SkipNext, contentDescription = "التالي", tint = Color.White, modifier = Modifier.size(30.dp)) }
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth().widthIn(max = 560.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("الأغاني المحلية", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("ملفات MP3 المكتشفة على الهاتف", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                }
                IconButton(onClick = { if (permissionGranted) musicViewModel.scanAudioFiles() else requestPermission() }) {
                    Icon(Icons.Outlined.LibraryMusic, contentDescription = "إعادة فحص الملفات", tint = accent)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (!permissionGranted) {
                InfoPanel(panel, panelShape, "يلزم إذن قراءة الصوت لعرض ملفات MP3 المحلية.", "السماح بالوصول") { requestPermission() }
            } else if (scanning) {
                InfoPanel(panel, panelShape, "جارٍ فحص ملفات الصوت في الخلفية…", null, null)
            } else if (songs.isEmpty()) {
                InfoPanel(panel, panelShape, "لم يُعثر على ملفات MP3. أضف ملفات إلى الهاتف ثم أعد الفحص.", null, null)
            } else {
                Column(Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(panelShape).background(panel).then(if (isGlass) Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), panelShape) else Modifier).padding(horizontal = 12.dp)) {
                    songs.forEachIndexed { index, song ->
                        LocalTrackRow(song, currentTrack?.id == song.id, accent) { musicViewModel.playTrack(song) }
                        if (index != songs.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 58.dp).height(1.dp).background(Color.White.copy(alpha = 0.07f)))
                    }
                }
            }
        }
        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun InfoPanel(panel: Color, shape: RoundedCornerShape, message: String, actionLabel: String?, onAction: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().widthIn(max = 560.dp).clip(shape).background(panel).padding(16.dp)) {
        Text(message, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(10.dp))
            Text(actionLabel, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onAction).padding(vertical = 4.dp))
        }
    }
}

@Composable
private fun LocalTrackRow(track: LocalAudioTrack, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (selected) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            Icon(if (selected) Icons.Outlined.Pause else Icons.Outlined.MusicNote, contentDescription = null, tint = if (selected) accent else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, color = if (selected) accent else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
            Text(track.artist.ifBlank { track.fileName }, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp, maxLines = 1)
        }
        Text(formatDuration(track.durationMs), color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
    }
}

@Composable
private fun AlbumArtwork(theme: PlayerTheme, accent: Color, shape: RoundedCornerShape, title: String?) {
    val artworkBrush = when (theme) {
        PlayerTheme.Glass -> Brush.linearGradient(listOf(Color(0xFF486A9D), Color(0xFF272C54), Color(0xFF1B6A76)))
        PlayerTheme.Minimal -> Brush.linearGradient(listOf(Color(0xFF323D4B), Color(0xFF161C25), accent.copy(alpha = 0.48f)))
        PlayerTheme.Material -> Brush.linearGradient(listOf(accent.copy(alpha = 0.92f), Color(0xFF6C5D91), Color(0xFF273550)))
        PlayerTheme.Windows -> Brush.linearGradient(listOf(Color(0xFF26456A), accent.copy(alpha = 0.72f), Color(0xFF27384A)))
    }
    Box(Modifier.fillMaxWidth().widthIn(max = 360.dp).aspectRatio(1f).clip(shape).background(artworkBrush), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), radius = 400f)))
        Box(Modifier.size(210.dp).blur(18.dp).background(accent.copy(alpha = 0.26f), CircleShape))
        Box(Modifier.size(174.dp).clip(CircleShape).background(Color(0xFF101522).copy(alpha = 0.35f)).border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.MusicNote, contentDescription = "غلاف الألبوم", tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(92.dp))
        }
        Text(title ?: "موسيقى من جهازك", color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp), maxLines = 1)
    }
}

@Composable
private fun SettingsContent(theme: PlayerTheme, accent: Color, setTheme: (PlayerTheme) -> Unit, accentIndex: Int, setAccent: (Int) -> Unit) {
    val cardShape = if (theme == PlayerTheme.Windows) RoundedCornerShape(9.dp) else RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().widthIn(max = 560.dp)) {
        Text("الثيمات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(Modifier.height(12.dp))
        PlayerTheme.values().forEach { option ->
            val selected = option == theme
            Row(
                Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(cardShape)
                    .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.055f))
                    .border(1.dp, if (selected) accent.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.07f), cardShape)
                    .clickable { setTheme(option) }.padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(if (theme == PlayerTheme.Windows) RoundedCornerShape(8.dp) else CircleShape).background(themePreview(option, accent)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
                    Text(option.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(option.subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp)
                }
                if (selected) Text("✓", color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("اللون الأساسي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().clip(cardShape).background(Color.White.copy(alpha = 0.055f)).padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            accents.forEachIndexed { index, colorChoice ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { setAccent(index) }.padding(horizontal = 4.dp)) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(colorChoice.color).then(if (index == accentIndex) Modifier.border(3.dp, Color.White, CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                        if (index == accentIndex) Text("✓", color = Color(0xFF111827), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(colorChoice.name, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("يُحفظ اختيارك على هذا الجهاز طوال الجلسة.", color = Color.White.copy(alpha = 0.52f), fontSize = 12.sp)
    }
}

private fun themePreview(theme: PlayerTheme, accent: Color): Brush = when (theme) {
    PlayerTheme.Glass -> Brush.linearGradient(listOf(Color(0xFF264766), accent.copy(alpha = 0.7f)))
    PlayerTheme.Minimal -> Brush.linearGradient(listOf(Color(0xFF242A35), Color(0xFF11151C)))
    PlayerTheme.Material -> Brush.linearGradient(listOf(accent, Color(0xFF34415A)))
    PlayerTheme.Windows -> Brush.linearGradient(listOf(Color(0xFF284B71), Color(0xFF182435)))
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
    val value = "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
    return value.map { char -> if (char in '0'..'9') ('٠'.code + char.code - '0'.code).toChar() else char }.joinToString("")
}
