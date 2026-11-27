package com.example.arabicmusicplayer

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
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

private enum class AppDestination(val label: String) {
    Songs("الأغاني"), Favorites("المفضلة"), Settings("الإعدادات")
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
    var destination by rememberSaveable { mutableStateOf(AppDestination.Songs) }
    var darkMode by rememberSaveable { mutableStateOf(true) }
    var playerExpanded by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = playerExpanded || destination != AppDestination.Songs) {
        if (playerExpanded) playerExpanded = false else destination = AppDestination.Songs
    }

    val accent = accents[accentIndex].color
    val foreground = if (darkMode) Color(0xFFF3F5FA) else Color(0xFF182235)
    val mutedForeground = if (darkMode) Color(0xFFB7C0D0) else Color(0xFF5B6678)
    val background = appBackground(theme, darkMode)
    val scheme = if (darkMode) {
        darkColorScheme(primary = accent, onPrimary = Color(0xFF08111C), secondary = accent.copy(alpha = 0.78f), background = Color(0xFF10131A), surface = Color(0xFF1A202B), onSurface = foreground, onSurfaceVariant = mutedForeground, onBackground = foreground)
    } else {
        lightColorScheme(primary = accent, onPrimary = Color.White, secondary = accent.copy(alpha = 0.9f), background = Color(0xFFF4F6FA), surface = Color.White, onSurface = foreground, onSurfaceVariant = mutedForeground, onBackground = foreground)
    }

    val activity = context as? ComponentActivity
    androidx.compose.runtime.SideEffect {
        activity?.window?.let { window ->
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.isAppearanceLightStatusBars = !darkMode
            insetsController.isAppearanceLightNavigationBars = !darkMode
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalMusicViewModel provides musicViewModel,
        LocalAudioPermissionGranted provides audioPermissionGranted,
        LocalRequestAudioPermission provides requestPermission
    ) {
        MaterialTheme(colorScheme = scheme) {
            Box(Modifier.fillMaxSize().background(background)) {
                if (theme == PlayerTheme.Glass) GlassDecorations(accent)
                if (theme == PlayerTheme.Windows) WindowsAcrylicDecorations(accent)
                when (theme) {
                    PlayerTheme.Material -> MaterialLayout(theme, accent, destination, { destination = it }, { theme = it }, { accentIndex = it }, darkMode, { darkMode = it }, { playerExpanded = true })
                    PlayerTheme.Windows -> WindowsLayout(theme, accent, destination, { destination = it }, { theme = it }, { accentIndex = it }, darkMode, { darkMode = it }, { playerExpanded = true })
                    else -> SimpleLayout(theme, accent, destination, { destination = it }, { theme = it }, { accentIndex = it }, darkMode, { darkMode = it }, { playerExpanded = true })
                }
                ExpandedPlayerOverlay(theme, accent, playerExpanded) { playerExpanded = false }
            }
        }
    }
}

private fun appBackground(theme: PlayerTheme, darkMode: Boolean): Brush = if (darkMode) when (theme) {
    PlayerTheme.Glass -> Brush.linearGradient(listOf(Color(0xFF101A38), Color(0xFF142B3B), Color(0xFF101629)))
    PlayerTheme.Minimal -> Brush.verticalGradient(listOf(Color(0xFF10131A), Color(0xFF0A0C11)))
    PlayerTheme.Material -> Brush.verticalGradient(listOf(Color(0xFF171B2A), Color(0xFF0D1018)))
    PlayerTheme.Windows -> Brush.linearGradient(listOf(Color(0xFF17263A), Color(0xFF101820), Color(0xFF111722)))
} else when (theme) {
    PlayerTheme.Glass -> Brush.linearGradient(listOf(Color(0xFFE5F4FF), Color(0xFFE8F5F2), Color(0xFFF2F0FF)))
    PlayerTheme.Minimal -> Brush.verticalGradient(listOf(Color(0xFFF8F9FC), Color(0xFFECEFF4)))
    PlayerTheme.Material -> Brush.verticalGradient(listOf(Color(0xFFF6F3FC), Color(0xFFEEF2F8)))
    PlayerTheme.Windows -> Brush.linearGradient(listOf(Color(0xFFE7EFF8), Color(0xFFF4F7FB), Color(0xFFE8EDF4)))
}

@Composable
private fun rememberMusicViewModelFactory(application: Application): androidx.lifecycle.ViewModelProvider.Factory =
    androidx.compose.runtime.remember(application) { MusicViewModel.Factory(application) }

@Composable
private fun GlassDecorations(accent: Color) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val marks = listOf(Triple(0.08f, 0.09f, 50), Triple(0.80f, 0.17f, 38), Triple(0.13f, 0.57f, 34), Triple(0.86f, 0.70f, 54), Triple(0.42f, 0.88f, 32), Triple(0.67f, 0.40f, 26))
        marks.forEachIndexed { index, mark ->
            Text(if (index % 2 == 0) "♫" else "♪", color = accent.copy(alpha = 0.13f), fontSize = mark.third.sp, modifier = Modifier.padding(start = maxWidth * mark.first, top = maxHeight * mark.second))
        }
        Box(Modifier.align(Alignment.TopEnd).padding(top = 95.dp, end = 35.dp).size(100.dp).blur(50.dp).background(accent.copy(alpha = 0.14f), CircleShape))
        Box(Modifier.align(Alignment.BottomStart).padding(bottom = 110.dp, start = 18.dp).size(130.dp).blur(60.dp).background(Color(0xFF59D9D0).copy(alpha = 0.1f), CircleShape))
    }
}

@Composable
private fun WindowsAcrylicDecorations(accent: Color) {
    // Acrylic-inspired ambient glow; native Windows wallpaper blur is not available to an Android app.
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.align(Alignment.TopEnd).padding(top = 120.dp, end = 44.dp).size(180.dp).blur(80.dp).background(accent.copy(alpha = 0.15f), CircleShape))
        Box(Modifier.align(Alignment.BottomStart).padding(bottom = 150.dp, start = 28.dp).size(150.dp).blur(70.dp).background(Color(0xFF66C4D2).copy(alpha = 0.1f), CircleShape))
    }
}

@Composable
private fun MaterialLayout(
    theme: PlayerTheme, accent: Color, destination: AppDestination, setDestination: (AppDestination) -> Unit,
    setTheme: (PlayerTheme) -> Unit, setAccent: (Int) -> Unit, darkMode: Boolean, setDarkMode: (Boolean) -> Unit,
    openPlayer: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Column {
                MiniPlayerBar(theme, destination, accent, openPlayer)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (darkMode) 0.96f else 0.98f)) {
                    AppDestination.values().forEach { page ->
                        val selected = destination == page
                        val icon = when (page) {
                            AppDestination.Songs -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                            AppDestination.Favorites -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                            AppDestination.Settings -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
                        }
                        NavigationBarItem(selected = selected, onClick = { setDestination(page) }, icon = { Icon(icon, contentDescription = null) }, label = { Text(page.label) })
                    }
                }
            }
        }
    ) { padding ->
        PlayerContent(theme, accent, destination, setDestination, setTheme, setAccent, darkMode, setDarkMode, Modifier.fillMaxSize().padding(padding))
    }
}

@Composable
private fun WindowsLayout(
    theme: PlayerTheme, accent: Color, destination: AppDestination, setDestination: (AppDestination) -> Unit,
    setTheme: (PlayerTheme) -> Unit, setAccent: (Int) -> Unit, darkMode: Boolean, setDarkMode: (Boolean) -> Unit,
    openPlayer: () -> Unit
) {
    Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(
            modifier = Modifier.width(76.dp).fillMaxSize().padding(vertical = 18.dp).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = if (darkMode) 0.58f else 0.72f))
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(12.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            SideIcon(if (destination == AppDestination.Songs) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic, "الأغاني", destination == AppDestination.Songs, accent) { setDestination(AppDestination.Songs) }
            SideIcon(if (destination == AppDestination.Favorites) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, "المفضلة", destination == AppDestination.Favorites, accent) { setDestination(AppDestination.Favorites) }
            SideIcon(if (destination == AppDestination.Settings) Icons.Filled.Settings else Icons.Outlined.Settings, "الإعدادات", destination == AppDestination.Settings, accent) { setDestination(AppDestination.Settings) }
        }
        Column(Modifier.weight(1f).fillMaxSize()) {
            PlayerContent(theme, accent, destination, setDestination, setTheme, setAccent, darkMode, setDarkMode, Modifier.weight(1f).fillMaxWidth())
            MiniPlayerBar(theme, destination, accent, openPlayer)
        }
    }
}

@Composable
private fun SideIcon(icon: ImageVector, label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Column(
        Modifier.width(68.dp).heightIn(min = 62.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 9.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f), modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 1f else 0.68f), textAlign = TextAlign.Center)
    }
}

@Composable
private fun SimpleLayout(
    theme: PlayerTheme, accent: Color, destination: AppDestination, setDestination: (AppDestination) -> Unit,
    setTheme: (PlayerTheme) -> Unit, setAccent: (Int) -> Unit, darkMode: Boolean, setDarkMode: (Boolean) -> Unit,
    openPlayer: () -> Unit
) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        PlayerContent(theme, accent, destination, setDestination, setTheme, setAccent, darkMode, setDarkMode, Modifier.weight(1f).fillMaxWidth())
        MiniPlayerBar(theme, destination, accent, openPlayer)
        SimpleNavigation(theme, destination, setDestination, accent, MaterialTheme.colorScheme.surface.copy(alpha = 0.78f), Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

@Composable
private fun PlayerContent(
    theme: PlayerTheme, accent: Color, destination: AppDestination, setDestination: (AppDestination) -> Unit,
    setTheme: (PlayerTheme) -> Unit, setAccent: (Int) -> Unit, darkMode: Boolean, setDarkMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val musicViewModel = LocalMusicViewModel.current
    val songs by musicViewModel.tracks.collectAsState()
    val favorites by musicViewModel.favorites.collectAsState()
    val favoriteIds by musicViewModel.favoriteIds.collectAsState()
    val currentTrack by musicViewModel.currentTrack.collectAsState()
    val scanning by musicViewModel.isScanning.collectAsState()
    val permissionGranted = LocalAudioPermissionGranted.current
    val foreground = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val isWindows = theme == PlayerTheme.Windows
    val panelShape: Shape = if (isWindows) RoundedCornerShape(9.dp) else RoundedCornerShape(24.dp)
    val panel = when (theme) {
        PlayerTheme.Glass -> if (darkMode) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.55f)
        PlayerTheme.Windows -> if (darkMode) Color(0xFF30405A).copy(alpha = 0.52f) else Color.White.copy(alpha = 0.63f)
        PlayerTheme.Minimal -> if (darkMode) Color(0xFF171B23) else Color(0xFFF9FAFC)
        PlayerTheme.Material -> if (darkMode) Color(0xFF1B202B) else Color.White.copy(alpha = 0.9f)
    }
    val destinationTitle = when (destination) {
        AppDestination.Songs -> "الأغاني"
        AppDestination.Favorites -> "المفضلة"
        AppDestination.Settings -> "الإعدادات"
    }
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = if (isWindows) 28.dp else 20.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().widthIn(max = 600.dp), verticalAlignment = Alignment.CenterVertically) {
            if (destination != AppDestination.Songs && theme != PlayerTheme.Material && theme != PlayerTheme.Windows) {
                ShapeIconButton(Icons.Outlined.ArrowBack, "عودة إلى الأغاني", foreground, theme, Modifier.size(48.dp)) { setDestination(AppDestination.Songs) }
            } else {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(25.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(destinationTitle, color = foreground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(if (destination == AppDestination.Settings) "تخصيص المظهر" else "مكتبتك الموسيقية على الجهاز", color = muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        when (destination) {
            AppDestination.Settings -> SettingsContent(theme, accent, setTheme, accents.indexOfFirst { it.color == accent }, setAccent, darkMode, setDarkMode)
            AppDestination.Favorites -> FavoritesScreen(favorites, favoriteIds, currentTrack?.id, accent, panel, panelShape, isWindows, musicViewModel)
            AppDestination.Songs -> SongsScreen(
                theme, accent, panel, panelShape, songs, favoriteIds, currentTrack?.id,
                scanning, permissionGranted, musicViewModel
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SimpleNavigation(theme: PlayerTheme, destination: AppDestination, setDestination: (AppDestination) -> Unit, accent: Color, panel: Color, modifier: Modifier = Modifier) {
    val shape: Shape = if (theme == PlayerTheme.Windows) RoundedCornerShape(9.dp) else RoundedCornerShape(18.dp)
    Row(modifier.fillMaxWidth().widthIn(max = 600.dp).clip(shape).background(panel).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AppDestination.values().forEach { page ->
            val selected = destination == page
            Column(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                    .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable(role = Role.Tab, onClick = { setDestination(page) }).padding(horizontal = 4.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val icon = when (page) {
                    AppDestination.Songs -> Icons.Outlined.LibraryMusic
                    AppDestination.Favorites -> Icons.Outlined.FavoriteBorder
                    AppDestination.Settings -> Icons.Outlined.Settings
                }
                Icon(icon, contentDescription = null, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Text(page.label, color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SongsScreen(
    theme: PlayerTheme, accent: Color, panel: Color, panelShape: Shape,
    songs: List<LocalAudioTrack>, favoriteIds: Set<Long>, currentTrackId: Long?,
    scanning: Boolean, permissionGranted: Boolean, vm: MusicViewModel
) {
    val requestPermission = LocalRequestAudioPermission.current
    val foreground = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().widthIn(max = 560.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("كل الأغاني", color = foreground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("ملفات MP3 الموجودة على الهاتف", color = muted, fontSize = 12.sp)
            }
            ShapeIconButton(Icons.Outlined.LibraryMusic, "إعادة فحص الأغاني", accent, theme, Modifier.size(48.dp)) {
                if (permissionGranted) vm.scanAudioFiles() else requestPermission()
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            !permissionGranted -> InfoPanel(panel, panelShape, "يلزم إذن قراءة الصوت لعرض ملفات MP3 المحلية.", "السماح بالوصول", requestPermission)
            scanning -> InfoPanel(panel, panelShape, "جارٍ فحص ملفات الصوت في الخلفية…", null, null)
            songs.isEmpty() -> InfoPanel(panel, panelShape, "لم يُعثر على ملفات MP3. أضف ملفات إلى الهاتف ثم أعد الفحص.", null, null)
            else -> Column(Modifier.fillMaxWidth().clip(panelShape).background(panel).padding(horizontal = 10.dp)) {
                songs.forEachIndexed { index, song ->
                    LocalTrackRow(song, currentTrackId == song.id, favoriteIds.contains(song.id), accent, theme, { vm.playTrack(song) }, { vm.toggleFavorite(song) })
                    if (index != songs.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 58.dp).height(1.dp).background(muted.copy(alpha = 0.12f)))
                }
            }
        }
    }
}

@Composable
private fun FavoritesScreen(
    favorites: List<LocalAudioTrack>, favoriteIds: Set<Long>, currentTrackId: Long?, accent: Color,
    panel: Color, panelShape: Shape, isWindows: Boolean, vm: MusicViewModel
) {
    val theme = if (isWindows) PlayerTheme.Windows else PlayerTheme.Material
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().widthIn(max = 560.dp)) {
        Text("أغانيك المحفوظة", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        if (favorites.isEmpty()) {
            InfoPanel(panel, panelShape, "لا توجد أغنيات مفضلة بعد. أضف أغنية من قسم الأغاني باستخدام زر القلب.", null, null)
        } else {
            Column(Modifier.fillMaxWidth().clip(panelShape).background(panel).padding(horizontal = 10.dp)) {
                favorites.forEachIndexed { index, track ->
                    LocalTrackRow(track, currentTrackId == track.id, favoriteIds.contains(track.id), accent, theme, { vm.playTrack(track) }, { vm.toggleFavorite(track) })
                    if (index != favorites.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 58.dp).height(1.dp).background(muted.copy(alpha = 0.12f)))
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(theme: PlayerTheme, destination: AppDestination, accent: Color, onExpand: () -> Unit) {
    val vm = LocalMusicViewModel.current
    val track by vm.currentTrack.collectAsState()
    val playing by vm.isPlaying.collectAsState()
    if (track != null && destination != AppDestination.Settings) {
        val shape: Shape = if (theme == PlayerTheme.Windows) RoundedCornerShape(9.dp) else RoundedCornerShape(16.dp)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(shape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                .clickable(role = Role.Button, onClick = onExpand).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(42.dp).clip(shape).background(accent.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(track!!.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(if (playing) "قيد التشغيل" else "متوقف مؤقتاً", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
            }
            ShapeIconButton(
                if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                if (playing) "إيقاف مؤقت" else "تشغيل",
                accent,
                theme,
                Modifier.size(48.dp)
            ) { vm.togglePlayback() }
        }
    }
}

@Composable
private fun ExpandedPlayerOverlay(theme: PlayerTheme, accent: Color, visible: Boolean, onCollapse: () -> Unit) {
    val vm = LocalMusicViewModel.current
    val track by vm.currentTrack.collectAsState()
    val playing by vm.isPlaying.collectAsState()
    val positionMs by vm.positionMs.collectAsState()
    val durationMs by vm.durationMs.collectAsState()
    val favoriteIds by vm.favoriteIds.collectAsState()
    val showPlayer = visible && track != null

    Box(Modifier.fillMaxSize().zIndex(10f)) {
        AnimatedVisibility(
            visible = showPlayer,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(200))
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)).clickable(onClick = onCollapse))
        }
        AnimatedVisibility(
            visible = showPlayer,
            modifier = Modifier.fillMaxSize(),
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(420, easing = FastOutSlowInEasing)) + fadeIn(tween(260)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(340, easing = FastOutSlowInEasing)) + fadeOut(tween(200))
        ) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.BottomCenter) {
                val topRadius = if (theme == PlayerTheme.Windows) 9.dp else 24.dp
                Column(
                    Modifier.fillMaxWidth().fillMaxHeight(0.96f)
                        .clip(RoundedCornerShape(topStart = topRadius, topEnd = topRadius))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.98f))
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("المشغل الآن", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        ShapeIconButton(Icons.Outlined.ArrowBack, "طي المشغل", MaterialTheme.colorScheme.onSurfaceVariant, theme, Modifier.size(48.dp), onCollapse)
                    }
                    Spacer(Modifier.height(8.dp))
                    track?.let { current ->
                        AlbumArtwork(theme, accent, RoundedCornerShape(topRadius), current.title)
                        Spacer(Modifier.height(16.dp))
                        Text(current.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
                        Spacer(Modifier.height(5.dp))
                        val subtitle = listOf(current.artist, current.album).filter(String::isNotBlank).joinToString("  •  ")
                        Text(subtitle.ifBlank { current.fileName }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1)
                        ShapeIconButton(
                            if (favoriteIds.contains(current.id)) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            if (favoriteIds.contains(current.id)) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                            if (favoriteIds.contains(current.id)) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            theme,
                            Modifier.size(48.dp)
                        ) { vm.toggleFavorite(current) }
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)).padding(horizontal = 16.dp, vertical = 6.dp)) {
                            val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                            Slider(
                                value = progress,
                                onValueChange = { value -> if (durationMs > 0L) vm.seekTo((value * durationMs).toLong()) },
                                valueRange = 0f..1f,
                                enabled = durationMs > 0L,
                                colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatDuration(positionMs), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                Text(formatDuration(durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        PlayerControls(theme, playing, accent, onPrevious = { vm.playPrevious() }, onToggle = { vm.togglePlayback() }, onNext = { vm.playNext() })
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerControls(theme: PlayerTheme, playing: Boolean, accent: Color, onPrevious: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit) {
    val buttonShape = if (theme == PlayerTheme.Windows) RoundedCornerShape(9.dp) else CircleShape
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        // Row is RTL: first item is on the right, so Next is intentionally first.
        ShapeIconButton(Icons.Outlined.SkipNext, "التالي", MaterialTheme.colorScheme.onSurface, theme, Modifier.size(54.dp), onNext)
        Box(Modifier.size(68.dp).clip(buttonShape).background(accent).clickable(role = Role.Button, onClick = onToggle), contentAlignment = Alignment.Center) {
            Icon(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = if (playing) "إيقاف مؤقت" else "تشغيل", tint = Color(0xFF09111C), modifier = Modifier.size(36.dp))
        }
        ShapeIconButton(Icons.Outlined.SkipPrevious, "السابق", MaterialTheme.colorScheme.onSurface, theme, Modifier.size(54.dp), onPrevious)
    }
}

@Composable
private fun ShapeIconButton(icon: ImageVector, description: String, tint: Color, theme: PlayerTheme, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = if (theme == PlayerTheme.Windows) RoundedCornerShape(9.dp) else CircleShape
    Box(modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(shape).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun InfoPanel(panel: Color, shape: Shape, message: String, actionLabel: String?, onAction: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().clip(shape).background(panel).padding(16.dp)) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onAction), contentAlignment = Alignment.CenterStart) {
                Text(actionLabel, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LocalTrackRow(track: LocalAudioTrack, selected: Boolean, isFavorite: Boolean, accent: Color, theme: PlayerTheme, onPlay: () -> Unit, onToggleFavorite: () -> Unit) {
    val rowShape = if (theme == PlayerTheme.Windows) RoundedCornerShape(12.dp) else RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onPlay).padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(rowShape).background(if (selected) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)), contentAlignment = Alignment.Center) {
            Icon(if (selected) Icons.Outlined.Pause else Icons.Outlined.MusicNote, contentDescription = null, tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(track.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
            Text(track.artist.ifBlank { track.fileName }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
        }
        Text(formatDuration(track.durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        ShapeIconButton(if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة", if (isFavorite) accent else MaterialTheme.colorScheme.onSurfaceVariant, theme, Modifier.size(48.dp), onToggleFavorite)
    }
}

@Composable
private fun AlbumArtwork(theme: PlayerTheme, accent: Color, shape: Shape, title: String?) {
    val artworkBrush = when (theme) {
        PlayerTheme.Glass -> Brush.linearGradient(listOf(Color(0xFF486A9D), Color(0xFF272C54), Color(0xFF1B6A76)))
        PlayerTheme.Minimal -> Brush.linearGradient(listOf(Color(0xFF323D4B), Color(0xFF161C25), accent.copy(alpha = 0.48f)))
        PlayerTheme.Material -> Brush.linearGradient(listOf(accent.copy(alpha = 0.92f), Color(0xFF6C5D91), Color(0xFF273550)))
        PlayerTheme.Windows -> Brush.linearGradient(listOf(Color(0xFF26456A), accent.copy(alpha = 0.72f), Color(0xFF27384A)))
    }
    Box(Modifier.fillMaxWidth().widthIn(max = 350.dp).aspectRatio(1f).clip(shape).background(artworkBrush), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), radius = 400f)))
        Box(Modifier.size(210.dp).blur(18.dp).background(accent.copy(alpha = 0.26f), CircleShape))
        Box(Modifier.size(174.dp).clip(CircleShape).background(Color(0xFF101522).copy(alpha = 0.35f)).border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.MusicNote, contentDescription = "غلاف الألبوم", tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(92.dp))
        }
        Text(title ?: "موسيقى من جهازك", color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp), maxLines = 1)
    }
}

@Composable
private fun SettingsContent(theme: PlayerTheme, accent: Color, setTheme: (PlayerTheme) -> Unit, accentIndex: Int, setAccent: (Int) -> Unit, darkMode: Boolean, setDarkMode: (Boolean) -> Unit) {
    val cardShape: Shape = if (theme == PlayerTheme.Windows) RoundedCornerShape(9.dp) else RoundedCornerShape(20.dp)
    val foreground = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val cardFill = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    Column(Modifier.fillMaxWidth().widthIn(max = 560.dp)) {
        Text("الثيمات", color = foreground, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(Modifier.height(10.dp))
        PlayerTheme.values().forEach { option ->
            val selected = option == theme
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(cardShape)
                    .background(if (selected) accent.copy(alpha = 0.16f) else cardFill)
                    .border(1.dp, if (selected) accent.copy(alpha = 0.68f) else foreground.copy(alpha = 0.08f), cardShape)
                    .clickable(role = Role.Button) { setTheme(option) }.padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(if (theme == PlayerTheme.Windows) RoundedCornerShape(8.dp) else CircleShape).background(themePreview(option, accent)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(option.title, color = foreground, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(option.subtitle, color = muted, fontSize = 11.sp)
                }
                if (selected) Text("✓", color = accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("اللون الأساسي", color = foreground, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(cardShape).background(cardFill).padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            accents.forEachIndexed { index, colorChoice ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(role = Role.Button) { setAccent(index) }.padding(horizontal = 4.dp).sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(colorChoice.color).then(if (index == accentIndex) Modifier.border(3.dp, foreground, CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                        if (index == accentIndex) Text("✓", color = Color(0xFF111827), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(colorChoice.name, color = muted, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().clip(cardShape).background(cardFill).clickable(role = Role.Switch) { setDarkMode(!darkMode) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("المظهر الداكن", color = foreground, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(if (darkMode) "مفعّل" else "غير مفعّل", color = muted, fontSize = 11.sp)
            }
            Switch(checked = darkMode, onCheckedChange = setDarkMode)
        }
        Spacer(Modifier.height(10.dp))
        Text("تُحفظ المفضلة محلياً في قاعدة بيانات Room.", color = muted, fontSize = 12.sp)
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

private val previewAccent = Color(0xFF579BFF)
private val previewTrack = LocalAudioTrack(1L, "ليلة هادئة", "نغمات عربية", "أصداء المدينة", 342_000L, "quiet-night.mp3", android.net.Uri.parse("content://media/external/audio/media/1"))

@Preview(name = "Material 3 · Songs · RTL", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun MaterialSongsPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = darkColorScheme(primary = previewAccent)) {
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171B2A), Color(0xFF0D1018)))).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("الأغاني", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(14.dp))
                Text("كل الأغاني", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(10.dp))
                LocalTrackRow(previewTrack, true, true, previewAccent, PlayerTheme.Material, {}, {})
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = previewAccent, modifier = Modifier.size(24.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(previewTrack.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("قيد التشغيل", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    ShapeIconButton(Icons.Outlined.Pause, "إيقاف مؤقت", previewAccent, PlayerTheme.Material, Modifier.size(48.dp)) {}
                }
                NavigationBar {
                    AppDestination.values().forEach { destination ->
                        NavigationBarItem(
                            selected = destination == AppDestination.Songs,
                            onClick = {},
                            icon = { Icon(Icons.Outlined.LibraryMusic, contentDescription = null) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Windows Acrylic · RTL", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun WindowsAcrylicPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = darkColorScheme(primary = previewAccent)) {
            Column(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF17263A), Color(0xFF101820)))).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("المفضلة", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(Color(0xFF30405A).copy(alpha = 0.52f)).padding(14.dp)) {
                    LocalTrackRow(previewTrack, false, true, previewAccent, PlayerTheme.Windows, {}, {})
                }
            }
        }
    }
}

@Preview(name = "Light settings · RTL", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LightSettingsPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = lightColorScheme(primary = previewAccent)) {
            Column(Modifier.fillMaxSize().background(Color(0xFFF4F6FA)).padding(20.dp)) {
                SettingsContent(PlayerTheme.Material, previewAccent, {}, 0, {}, false, {})
            }
        }
    }
}
