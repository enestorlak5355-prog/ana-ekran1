@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.example.arcelikhome

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.tv.material3.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

val Red = Color(0xFFFF2A3C)
val Ink = Color(0xFF050505)
val Panel = Color(0xFF161011)
val PanelFocus = Color(0xFF2E1A1D)
val Muted = Color(0xFFB8ABAD)
val Soft = Color(0xFFF5F0F0)

data class AppItem(val label: String, val pkg: String, val intent: Intent, val icon: ImageBitmap, val banner: ImageBitmap?)
data class InputItem(val label: String, val intent: Intent)

val LocalLaunch = compositionLocalOf<(AppItem) -> Unit> { {} }
val LocalMenu = compositionLocalOf<(AppItem) -> Unit> { {} }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { HomeApp() } }
    }
}

fun loadApps(ctx: Context): List<AppItem> {
    val pm = ctx.packageManager
    val seen = HashSet<String>()
    val out = ArrayList<AppItem>()
    for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
        val q = Intent(Intent.ACTION_MAIN).addCategory(cat)
        for (ri in pm.queryIntentActivities(q, 0)) {
            val pkg = ri.activityInfo.packageName
            if (pkg == ctx.packageName || !seen.add(pkg)) continue
            val intent = pm.getLeanbackLaunchIntentForPackage(pkg)
                ?: pm.getLaunchIntentForPackage(pkg) ?: continue
            val icon = ri.loadIcon(pm).toBitmap(160, 160).asImageBitmap()
            val banner = try {
                ri.activityInfo.loadBanner(pm)?.toBitmap(320, 180)?.asImageBitmap()
            } catch (e: Exception) { null }
            out += AppItem(ri.loadLabel(pm).toString(), pkg, intent, icon, banner)
        }
    }
    val fav = listOf(
        "com.google.android.youtube.tv", "com.netflix.ninja",
        "com.amazon.amazonvideo.livingroom", "com.disney.disneyplus", "com.spotify.tv.android"
    )
    return out.sortedWith(
        compareBy({ val i = fav.indexOf(it.pkg); if (i < 0) 99 else i }, { it.label.lowercase() })
    )
}

fun loadInputs(ctx: Context): List<InputItem> = try {
    val tm = ctx.getSystemService(Context.TV_INPUT_SERVICE) as TvInputManager
    tm.tvInputList.filter { it.isPassthroughInput }.map {
        InputItem(
            (it.loadLabel(ctx) ?: it.id).toString(),
            Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(it.id))
        )
    }
} catch (e: Exception) {
    emptyList()
}

fun open(ctx: Context, intent: Intent) {
    try {
        ctx.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(ctx, "Bu televizyonda açılamadı", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun HomeApp() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("home", Context.MODE_PRIVATE) }
    var tab by remember { mutableIntStateOf(0) }
    var apps by remember { mutableStateOf(emptyList<AppItem>()) }
    var inputs by remember { mutableStateOf(emptyList<InputItem>()) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var favPk by remember { mutableStateOf(prefs.getString("favs", null)?.split(",")?.filter { it.isNotEmpty() }) }
    var recentPk by remember { mutableStateOf((prefs.getString("recent", "") ?: "").split(",").filter { it.isNotEmpty() }) }
    var menuApp by remember { mutableStateOf<AppItem?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    fun saveFavs(l: List<String>) {
        favPk = l
        prefs.edit().putString("favs", l.joinToString(",")).apply()
    }

    LaunchedEffect(Unit) {
        val a = withContext(Dispatchers.Default) { loadApps(ctx) }
        apps = a
        inputs = loadInputs(ctx)
        if (favPk == null) saveFavs(a.take(7).map { it.pkg })
    }
    LaunchedEffect(Unit) {
        while (true) { now = LocalDateTime.now(); delay(15_000) }
    }

    val byPkg = apps.associateBy { it.pkg }
    val favs = (favPk ?: emptyList()).mapNotNull { byPkg[it] }
    val recents = recentPk.mapNotNull { byPkg[it] }
    val launcher: (AppItem) -> Unit = { a ->
        open(ctx, a.intent)
        recentPk = (listOf(a.pkg) + recentPk.filter { it != a.pkg }).take(10)
        prefs.edit().putString("recent", recentPk.joinToString(",")).apply()
    }
    val openLive = { open(ctx, Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI)) }

    CompositionLocalProvider(
        LocalLaunch provides launcher,
        LocalMenu provides { a: AppItem -> menuApp = a }
    ) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            RedArt(Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().padding(start = 28.dp, end = 40.dp, top = 18.dp, bottom = 6.dp)) {
                TopBar(now) { open(ctx, Intent(Intent.ACTION_ASSIST)) }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.weight(1f)) {
                    Sidebar(tab, { tab = it }, openLive)
                    Spacer(Modifier.width(24.dp))
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            0 -> HomeScreen(favs, recents, now, { tab = it }, openLive)
                            1 -> FavoritesScreen(favs) { showAdd = true }
                            2 -> AppsScreen(apps)
                            3 -> InputsScreen(inputs)
                            else -> SettingsScreen()
                        }
                    }
                }
            }
        }
        menuApp?.let { m ->
            val isFav = favPk?.contains(m.pkg) == true
            MenuDialog(
                m, isFav,
                onFav = {
                    val cur = favPk ?: emptyList()
                    saveFavs(if (isFav) cur - m.pkg else cur + m.pkg)
                },
                onInfo = {
                    open(ctx, Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${m.pkg}")))
                },
                onClose = { menuApp = null }
            )
        }
        if (showAdd) {
            AddDialog(
                apps.filter { favPk?.contains(it.pkg) != true },
                onAdd = { saveFavs((favPk ?: emptyList()) + it.pkg) },
                onClose = { showAdd = false }
            )
        }
    }
}

@Composable
fun RedArt(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.radialGradient(
                listOf(Red.copy(alpha = 0.28f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(w * 0.78f, h * 0.28f),
                radius = w * 0.4f
            )
        )
        val top = Path().apply {
            moveTo(w * 0.5f, 0f)
            cubicTo(w * 0.58f, h * 0.13f, w * 0.72f, h * 0.16f, w, h * 0.1f)
        }
        val bottom = Path().apply {
            moveTo(0f, h * 0.8f)
            cubicTo(w * 0.12f, h * 0.62f, w * 0.4f, h * 0.9f, w * 0.7f, h * 0.78f)
            cubicTo(w * 0.85f, h * 0.72f, w * 0.95f, h * 0.7f, w, h * 0.64f)
        }
        for (p in listOf(top, bottom)) {
            for ((wd, al) in listOf(26f to 0.05f, 14f to 0.1f, 6f to 0.3f, 2f to 1f)) {
                drawPath(p, Red.copy(alpha = al), style = Stroke(width = wd.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun TopBar(now: LocalDateTime, onSearch: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Surface(
            onClick = onSearch,
            modifier = Modifier.width(250.dp).height(36.dp),
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(18.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.White.copy(alpha = 0.08f), contentColor = Muted,
                focusedContainerColor = Color.White.copy(alpha = 0.2f), focusedContentColor = Soft
            ),
            border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, Red)))
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Search, null, Modifier.size(16.dp))
                Text("Film, dizi, uygulama ara...", fontSize = 12.sp)
            }
        }
        Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), color = Soft, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Sidebar(sel: Int, onTab: (Int) -> Unit, onLive: () -> Unit) {
    val items = listOf(
        Triple("Ana Sayfa", Icons.Filled.Home, 0),
        Triple("Favoriler", Icons.Filled.Favorite, 1),
        Triple("Uygulamalar", Icons.Filled.Menu, 2),
        Triple("Canlı TV", Icons.Filled.PlayArrow, -1),
        Triple("Girişler", Icons.Filled.ArrowForward, 3),
        Triple("Ayarlar", Icons.Filled.SettingsIcon, 4)
    )
    Column(Modifier.width(140.dp).padding(top = 30.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { (name, icon, key) ->
            val on = key == sel
            Surface(
                onClick = { if (key >= 0) onTab(key) else onLive() },
                modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.hasFocus && key >= 0) onTab(key) },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(24.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = if (on) Color.White.copy(alpha = 0.08f) else Color.Transparent,
                    contentColor = if (on) Soft else Muted,
                    focusedContainerColor = Soft, focusedContentColor = Ink
                ),
                border = ClickableSurfaceDefaults.border(
                    border = if (on) Border(BorderStroke(1.5.dp, Red)) else Border.None,
                    focusedBorder = Border(BorderStroke(2.dp, Red))
                )
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(icon, null, Modifier.size(18.dp))
                    Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun Tile(onClick: () -> Unit, modifier: Modifier, radius: Int = 16, onLong: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    Surface(
        onClick = onClick, onLongClick = onLong, modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(radius.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Panel, contentColor = Soft,
            focusedContainerColor = PanelFocus, focusedContentColor = Soft
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(3.dp, Soft)))
    ) { Box(Modifier.fillMaxSize(), content = content) }
}

@Composable
fun Pill(text: String, primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick, modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (primary) Soft else Color.White.copy(alpha = 0.12f),
            contentColor = if (primary) Ink else Soft,
            focusedContainerColor = if (primary) Soft else Color.White.copy(alpha = 0.25f),
            focusedContentColor = if (primary) Ink else Soft
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, Red)))
    ) {
        Text(text, Modifier.padding(horizontal = 20.dp, vertical = 10.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Label(t: String) =
    Text(t, Modifier.padding(bottom = 4.dp), color = Soft, fontSize = 15.sp, fontWeight = FontWeight.Bold)

@Composable
fun Header(title: String, sub: String) {
    Column(Modifier.padding(bottom = 8.dp)) {
        Text(title, color = Soft, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Text(sub, color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun AppCard(app: AppItem, modifier: Modifier, onClick: () -> Unit, onLong: (() -> Unit)? = null) {
    Tile(onClick, modifier, 14, onLong) {
        if (app.banner != null) {
            Image(app.banner, app.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Column(Modifier.fillMaxSize().padding(6.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Image(app.icon, null, Modifier.size(32.dp))
                Spacer(Modifier.height(4.dp))
                Text(app.label, fontSize = 10.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun AppLaunchCard(app: AppItem, modifier: Modifier) {
    val launch = LocalLaunch.current
    val menu = LocalMenu.current
    AppCard(app, modifier, { launch(app) }) { menu(app) }
}

@Composable
fun HomeScreen(favs: List<AppItem>, recents: List<AppItem>, now: LocalDateTime, goTab: (Int) -> Unit, openLive: () -> Unit) {
    val launch = LocalLaunch.current
    val hello = when { now.hour < 12 -> "Günaydın"; now.hour < 18 -> "İyi günler"; else -> "İyi akşamlar" }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)) {
        item {
            Column(Modifier.fillMaxWidth().height(150.dp), verticalArrangement = Arrangement.Center) {
                Text("Hoş geldin", color = Color(0xFFFF6B77), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(hello, color = Soft, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("tr", "TR"))), color = Muted, fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val last = recents.firstOrNull()
                    if (last != null) Pill("Devam Et · ${last.label}", true) { launch(last) }
                    else Pill("Canlı TV", true) { openLive() }
                    Pill("Favorileri Düzenle", false) { goTab(1) }
                }
            }
        }
        item {
            Column {
                Label("Favori Uygulamalar")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(favs) { AppLaunchCard(it, Modifier.size(128.dp, 72.dp)) }
                    item {
                        Tile({ goTab(2) }, Modifier.size(128.dp, 72.dp), 14) {
                            Text("+ Uygulamalar", Modifier.align(Alignment.Center), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        if (recents.isNotEmpty()) {
            item {
                Column {
                    Label("Son Kullanılanlar")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(recents) { AppLaunchCard(it, Modifier.size(176.dp, 99.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(favs: List<AppItem>, onAdd: () -> Unit) {
    Column {
        Header("Favoriler", "Bir uygulamaya basılı tutarak favorilerden çıkarabilirsin")
        LazyVerticalGrid(
            GridCells.Adaptive(150.dp), contentPadding = PaddingValues(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(favs) { AppLaunchCard(it, Modifier.aspectRatio(16f / 9f)) }
            item {
                Tile(onAdd, Modifier.aspectRatio(16f / 9f), 14) {
                    Text("+ Favori Ekle", Modifier.align(Alignment.Center), color = Soft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AppsScreen(apps: List<AppItem>) {
    Column {
        Header("Uygulamalar", "Basılı tutarak favorilere ekleyebilir veya uygulama bilgisine bakabilirsin")
        LazyVerticalGrid(
            GridCells.Adaptive(128.dp), contentPadding = PaddingValues(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
        ) { items(apps) { AppLaunchCard(it, Modifier.aspectRatio(16f / 9f)) } }
    }
}

@Composable
fun InputsScreen(inputs: List<InputItem>) {
    val ctx = LocalContext.current
    Column {
        Header("Girişler", "HDMI ve diğer kaynaklar")
        if (inputs.isEmpty()) {
            Text("Bu televizyonda giriş bulunamadı. Sol menüdeki Canlı TV'den giriş seçebilirsin.", color = Muted, fontSize = 13.sp)
        } else {
            LazyVerticalGrid(
                GridCells.Adaptive(130.dp), contentPadding = PaddingValues(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(inputs) { i ->
                    Tile({ open(ctx, i.intent) }, Modifier.aspectRatio(16f / 9f), 14) {
                        Text(i.label, Modifier.align(Alignment.Center).padding(8.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val list = listOf(
        "Wi-Fi" to AndroidSettings.ACTION_WIFI_SETTINGS,
        "Bluetooth" to AndroidSettings.ACTION_BLUETOOTH_SETTINGS,
        "Ekran" to AndroidSettings.ACTION_DISPLAY_SETTINGS,
        "Varsayılan Ana Ekran" to AndroidSettings.ACTION_HOME_SETTINGS,
        "Tüm Ayarlar" to AndroidSettings.ACTION_SETTINGS
    )
    Column {
        Header("Ayarlar", "Sistem ayarlarına kısayollar")
        LazyVerticalGrid(
            GridCells.Adaptive(170.dp), contentPadding = PaddingValues(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(list) { (name, action) ->
                Tile({ open(ctx, Intent(action)) }, Modifier.height(64.dp), 18) {
                    Text(name, Modifier.align(Alignment.Center), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MenuDialog(app: AppItem, isFav: Boolean, onFav: () -> Unit, onInfo: () -> Unit, onClose: () -> Unit) {
    val fr = remember { FocusRequester() }
    Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.width(280.dp).background(Panel, RoundedCornerShape(20.dp)).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(app.label, color = Soft, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Pill(if (isFav) "Favorilerden çıkar" else "Favorilere ekle", true, Modifier.fillMaxWidth().focusRequester(fr)) { onFav(); onClose() }
            Pill("Uygulama bilgisi", false, Modifier.fillMaxWidth()) { onInfo(); onClose() }
            Pill("Kapat", false, Modifier.fillMaxWidth()) { onClose() }
        }
    }
    LaunchedEffect(Unit) { try { fr.requestFocus() } catch (e: Exception) { } }
}

@Composable
fun AddDialog(candidates: List<AppItem>, onAdd: (AppItem) -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.width(640.dp).heightIn(max = 380.dp).background(Panel, RoundedCornerShape(20.dp)).padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Favorilere ekle", color = Soft, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Pill("Bitti", true) { onClose() }
            }
            Spacer(Modifier.height(10.dp))
            if (candidates.isEmpty()) {
                Text("Eklenecek başka uygulama kalmadı.", color = Muted, fontSize = 13.sp)
            } else {
                LazyVerticalGrid(
                    GridCells.Adaptive(120.dp), contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
                ) { items(candidates) { a -> AppCard(a, Modifier.aspectRatio(16f / 9f), { onAdd(a) }) } }
            }
        }
    }
}
