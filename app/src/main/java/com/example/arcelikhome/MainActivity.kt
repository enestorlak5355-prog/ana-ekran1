@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.example.arcelikhome

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

data class AppItem(val label: String, val pkg: String, val intent: Intent, val icon: ImageBitmap)
data class InputItem(val label: String, val intent: Intent)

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
            out += AppItem(ri.loadLabel(pm).toString(), pkg, intent, icon)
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
    var tab by remember { mutableIntStateOf(0) }
    var apps by remember { mutableStateOf(emptyList<AppItem>()) }
    var inputs by remember { mutableStateOf(emptyList<InputItem>()) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        val a = withContext(Dispatchers.Default) { loadApps(ctx) }
        apps = a
        inputs = loadInputs(ctx)
    }
    LaunchedEffect(Unit) {
        while (true) { now = LocalDateTime.now(); delay(15_000) }
    }

    Box(Modifier.fillMaxSize().background(Ink)) {
        Box(
            Modifier.align(Alignment.TopEnd).size(380.dp)
                .background(Brush.radialGradient(listOf(Red.copy(alpha = 0.5f), Color.Transparent)))
        )
        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 28.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Text(
                    now.format(DateTimeFormatter.ofPattern("HH:mm")),
                    Modifier.align(Alignment.CenterStart),
                    color = Soft, fontSize = 20.sp, fontWeight = FontWeight.Bold
                )
                TabBar(tab, Modifier.align(Alignment.Center)) { tab = it }
            }
            Spacer(Modifier.height(28.dp))
            when (tab) {
                0 -> Home(apps, inputs, now) { tab = it }
                1 -> AppGrid(apps)
                2 -> InputsScreen(inputs)
                else -> SettingsScreen()
            }
        }
    }
}

@Composable
fun TabBar(sel: Int, modifier: Modifier, onSel: (Int) -> Unit) {
    val names = listOf("Ana Sayfa", "Uygulamalar", "Girişler", "Ayarlar")
    Row(modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(32.dp)).padding(4.dp)) {
        names.forEachIndexed { i, n ->
            Surface(
                onClick = { onSel(i) },
                modifier = Modifier.onFocusChanged { if (it.hasFocus) onSel(i) },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(24.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = if (sel == i) Soft else Color.Transparent,
                    contentColor = if (sel == i) Ink else Muted,
                    focusedContainerColor = Soft, focusedContentColor = Ink
                )
            ) {
                Text(n, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun Tile(onClick: () -> Unit, modifier: Modifier, radius: Int = 16, content: @Composable BoxScope.() -> Unit) {
    Surface(
        onClick = onClick, modifier = modifier,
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
fun Pill(text: String, primary: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (primary) Red else Color.White.copy(alpha = 0.12f),
            contentColor = Color.White,
            focusedContainerColor = if (primary) Red else Color.White.copy(alpha = 0.25f),
            focusedContentColor = Color.White
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, Soft)))
    ) {
        Text(text, Modifier.padding(horizontal = 24.dp, vertical = 12.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Label(t: String) =
    Text(t, Modifier.padding(bottom = 6.dp), color = Soft, fontSize = 16.sp, fontWeight = FontWeight.Bold)

@Composable
fun AppTile(app: AppItem) {
    val ctx = LocalContext.current
    Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Tile({ open(ctx, app.intent) }, Modifier.size(64.dp), 16) {
            Image(app.icon, app.label, Modifier.fillMaxSize().padding(10.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(app.label, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun InputTile(i: InputItem) {
    val ctx = LocalContext.current
    Tile({ open(ctx, i.intent) }, Modifier.size(width = 120.dp, height = 64.dp), 16) {
        Text(i.label, Modifier.align(Alignment.Center).padding(8.dp), fontSize = 14.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
fun Home(apps: List<AppItem>, inputs: List<InputItem>, now: LocalDateTime, goTab: (Int) -> Unit) {
    val ctx = LocalContext.current
    val hello = when { now.hour < 12 -> "Günaydın"; now.hour < 18 -> "İyi günler"; else -> "İyi akşamlar" }
    Column {
        Text(hello, color = Soft, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
        Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("tr", "TR"))), color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Pill("Canlı TV", true) { open(ctx, Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI)) }
            Pill("Tüm Uygulamalar", false) { goTab(1) }
        }
        Spacer(Modifier.height(24.dp))
        Label("Uygulamalar")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            items(apps.take(12)) { AppTile(it) }
        }
        if (inputs.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Label("Girişler")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                items(inputs) { InputTile(it) }
            }
        }
    }
}

@Composable
fun AppGrid(apps: List<AppItem>) {
    LazyVerticalGrid(
        GridCells.Adaptive(76.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) { items(apps) { AppTile(it) } }
}

@Composable
fun InputsScreen(inputs: List<InputItem>) {
    if (inputs.isEmpty()) {
        Text("Bu televizyonda giriş bulunamadı. Canlı TV veya sistem ayarlarından giriş seçebilirsin.", color = Muted, fontSize = 14.sp)
        return
    }
    LazyVerticalGrid(
        GridCells.Adaptive(120.dp), contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
    ) { items(inputs) { InputTile(it) } }
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val items = listOf(
        "Wi-Fi" to Settings.ACTION_WIFI_SETTINGS,
        "Bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
        "Ekran" to Settings.ACTION_DISPLAY_SETTINGS,
        "Varsayılan Ana Ekran" to Settings.ACTION_HOME_SETTINGS,
        "Tüm Ayarlar" to Settings.ACTION_SETTINGS
    )
    LazyVerticalGrid(
        GridCells.Adaptive(170.dp), contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(items) { (name, action) ->
            Tile({ open(ctx, Intent(action)) }, Modifier.height(72.dp), 18) {
                Text(name, Modifier.align(Alignment.Center), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
