package com.linerse.store

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.Google
import kotlinx.coroutines.launch

private val Ink = Color(0xFF0A0D18)
private val Panel = Color(0xFF141A2B)
private val Panel2 = Color(0xFF20294A)
private val Violet = Color(0xFF9277FF)
private val Cyan = Color(0xFF60DDF0)
private val Mint = Color(0xFF75E0C0)
private val Muted = Color(0xFF9BA7C2)
private val White = Color(0xFFF7F8FF)

private val supabase = createSupabaseClient(
    supabaseUrl = BuildConfig.SUPABASE_URL,
    supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
) {
    install(Auth) {
        flowType = FlowType.PKCE
        scheme = "linerse"
        host = "auth-callback"
    }
}

data class StoreApp(
    val id: Int, val name: String, val category: String, val description: String,
    val version: String, val size: String, val icon: String, val tint: Color,
    val featured: Boolean = false, val tag: String = "POPULAR"
)

private val demoApps = listOf(
    StoreApp(1, "Pixel Notes", "Productividad", "Organiza tus ideas, crea listas y guarda tus notas en un espacio limpio y sencillo.", "1.4.2", "18 MB", "✎", Color(0xFF8D9BFF), true, "ELECCIÓN EDITORIAL"),
    StoreApp(2, "Orbit Weather", "Herramientas", "Consulta el tiempo en una experiencia visual clara y fácil de explorar.", "2.1.0", "24 MB", "☼", Color(0xFFFFB86B), true, "DESTACADA"),
    StoreApp(3, "Focus Timer", "Productividad", "Crea sesiones de concentración y organiza tus pausas de estudio o trabajo.", "1.0.3", "12 MB", "◷", Color(0xFF68D8B5)),
    StoreApp(4, "Nova Gallery", "Fotografía", "Explora álbumes y mantén tus recuerdos organizados.", "3.2.1", "31 MB", "▧", Color(0xFFFF86B7)),
    StoreApp(5, "Sound Wave", "Música y audio", "Una experiencia de muestra para descubrir y organizar audio.", "1.8.0", "27 MB", "♫", Color(0xFF75C9FF)),
    StoreApp(6, "Pocket Reader", "Educación", "Un espacio de lectura de ejemplo para aprender y descubrir contenido.", "1.2.0", "16 MB", "▤", Color(0xFFB99AFF))
)

private data class Category(val name: String, val icon: String, val color: Color)
private val categories = listOf(
    Category("Productividad", "✦", Color(0xFF8C7BFF)),
    Category("Herramientas", "⌘", Color(0xFF62D9E9)),
    Category("Fotografía", "▧", Color(0xFFFF86B7)),
    Category("Música y audio", "♫", Color(0xFF75C9FF)),
    Category("Educación", "▤", Color(0xFFB99AFF))
)

private enum class Tab(val label: String, val symbol: String) {
    HOME("Inicio", "⌂"), EXPLORE("Explorar", "◇"), SEARCH("Buscar", "⌕"), PROFILE("Perfil", "◎")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(10, 13, 24)
        window.navigationBarColor = android.graphics.Color.rgb(10, 13, 24)
        supabase.handleDeeplinks(intent)
        setContent { LinErseApp() }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        supabase.handleDeeplinks(intent)
    }
}

@Composable
private fun LinErseApp() {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var selected by remember { mutableStateOf<StoreApp?>(null) }
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    val favorites = remember { mutableStateListOf<Int>() }
    val scope = rememberCoroutineScope()
    var authEmail by remember { mutableStateOf<String?>(null) }
    var authMessage by remember { mutableStateOf("Inicia sesión para tener tu cuenta LinErse.") }
    var authLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        supabase.auth.sessionStatus.collect { status ->
            when (status) {
                is SessionStatus.Authenticated -> {
                    authEmail = status.session.user?.email
                    authMessage = "Tu sesión está activa y protegida."
                    authLoading = false
                }
                is SessionStatus.NotAuthenticated -> {
                    authEmail = null
                    authMessage = "Inicia sesión para tener tu cuenta LinErse."
                    authLoading = false
                }
                else -> Unit
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Violet, onPrimary = White, secondary = Cyan,
        background = Ink, surface = Panel, onBackground = White, onSurface = White
    )) {
        Surface(Modifier.fillMaxSize(), color = Ink) {
            if (selected != null) {
                AppDetail(selected!!, favorites.contains(selected!!.id), { selected = null }) {
                    val id = selected!!.id
                    if (favorites.contains(id)) favorites.remove(id) else favorites.add(id)
                }
            } else {
                Scaffold(
                    containerColor = Ink,
                    bottomBar = {
                        NavigationBar(containerColor = Color(0xFF101629), tonalElevation = 0.dp) {
                            Tab.values().forEach { item ->
                                NavigationBarItem(
                                    selected = tab == item, onClick = { tab = item },
                                    icon = { Text(item.symbol, fontSize = 22.sp, fontWeight = FontWeight.SemiBold) },
                                    label = { Text(item.label, fontSize = 11.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Cyan, selectedTextColor = White,
                                        indicatorColor = Violet.copy(alpha = 0.20f),
                                        unselectedIconColor = Muted, unselectedTextColor = Muted
                                    )
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(Modifier.padding(padding)) {
                        when (tab) {
                            Tab.HOME -> HomeScreen(favorites, { selected = it }, { tab = Tab.EXPLORE }, { tab = Tab.SEARCH }, { category -> categoryFilter = category; tab = Tab.EXPLORE })
                            Tab.EXPLORE -> ExploreScreen(categoryFilter, { categoryFilter = it }, { selected = it })
                            Tab.SEARCH -> SearchScreen(query, { query = it }, { selected = it })
                            Tab.PROFILE -> ProfileScreen(
                                favorites.size, authEmail, authMessage, authLoading,
                                onGoogleSignIn = {
                                    scope.launch {
                                        authLoading = true
                                        authMessage = "Abriendo Google de forma segura..."
                                        try { supabase.auth.signInWith(Google) }
                                        catch (error: Exception) {
                                            authLoading = false
                                            authMessage = error.message ?: "No se pudo iniciar sesión. Inténtalo de nuevo."
                                        }
                                    }
                                },
                                onSignOut = {
                                    scope.launch {
                                        try { supabase.auth.signOut() }
                                        catch (error: Exception) { authMessage = error.message ?: "No se pudo cerrar la sesión." }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandHeader(showSearch: Boolean = false, onSearch: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(Violet, Color(0xFF5547B8)))),
            contentAlignment = Alignment.Center
        ) { Text("L", color = White, fontSize = 27.sp, fontWeight = FontWeight.Black) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("LinErse", color = White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
            Text("TU UNIVERSO DE APLICACIONES", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        }
        if (showSearch) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Panel).clickable { onSearch() }, contentAlignment = Alignment.Center) {
                Text("⌕", color = Cyan, fontSize = 25.sp)
            }
        }
    }
}

@Composable
private fun HomeScreen(favorites: List<Int>, onOpen: (StoreApp) -> Unit, onExplore: () -> Unit, onSearch: () -> Unit, onCategory: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 26.dp)) {
        item { BrandHeader(true, onSearch) }
        item {
            Column(
                Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF493D91), Color(0xFF242D58), Color(0xFF163B53))))
                    .padding(22.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(Mint, CircleShape))
                    Spacer(Modifier.width(7.dp))
                    Text("DESCUBRE · EXPLORA · DISFRUTA", color = Color(0xFFB8F4E5), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Spacer(Modifier.height(16.dp))
                Text("Todo lo que buscas,\nen un solo lugar.", color = White, fontSize = 29.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.7).sp)
                Spacer(Modifier.height(9.dp))
                Text("Encuentra nuevas aplicaciones para cada momento.", color = Color(0xFFD1D7F2), fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(19.dp))
                Button(
                    onClick = onExplore, shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Color(0xFF242044)),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) { Text("Explorar aplicaciones", fontWeight = FontWeight.Bold, fontSize = 13.sp); Spacer(Modifier.width(8.dp)); Text("→", fontSize = 17.sp) }
            }
        }
        item {
            SectionHeading("Categorías", "Explora por lo que te gusta")
            LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(categories) { c ->
                    Column(Modifier.width(112.dp).clip(RoundedCornerShape(19.dp)).background(Panel).clickable { onCategory(c.name) }.padding(13.dp)) {
                        Box(Modifier.size(39.dp).clip(RoundedCornerShape(13.dp)).background(c.color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                            Text(c.icon, color = c.color, fontSize = 21.sp)
                        }
                        Spacer(Modifier.height(11.dp))
                        Text(c.name, color = White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, minLines = 2, lineHeight = 14.sp)
                    }
                }
            }
        }
        item { SectionHeading("Selección LinErse", "Aplicaciones destacadas", "VER TODO", onExplore) }
        items(demoApps.filter { it.featured }) { app -> FeaturedAppCard(app) { onOpen(app) } }
        item { SectionHeading("También te puede gustar", "Descubre algo nuevo") }
        items(demoApps.filterNot { it.featured }) { app -> AppRow(app, { onOpen(app) }, favorites.contains(app.id)) }
        item {
            Text("CATÁLOGO DE DEMOSTRACIÓN · DESCARGAS AÚN NO DISPONIBLES", color = Muted.copy(alpha = 0.75f),
                fontSize = 9.sp, letterSpacing = 0.8.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp))
        }
    }
}

@Composable
private fun ExploreScreen(filter: String?, onFilter: (String?) -> Unit, onOpen: (StoreApp) -> Unit) {
    val filtered = demoApps.filter { filter == null || it.category == filter }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { BrandHeader() }
        item { SectionHeading("Explorar", "Encuentra tu próxima aplicación") }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = filter == null, onClick = { onFilter(null) }, label = { Text("Todo") }) }
                items(categories) { c -> FilterChip(selected = filter == c.name, onClick = { onFilter(if (filter == c.name) null else c.name) }, label = { Text(c.name) }) }
            }
        }
        item { SectionHeading(if (filter == null) "Todas las aplicaciones" else filter, filtered.size.toString() + " aplicaciones en el catálogo") }
        if (filtered.isEmpty()) item { EmptyState("Pronto habrá más aplicaciones", "Estamos preparando nuevas opciones para esta categoría.") }
        else items(filtered) { app -> AppRow(app, { onOpen(app) }) }
    }
}

@Composable
private fun SearchScreen(query: String, onQuery: (String) -> Unit, onOpen: (StoreApp) -> Unit) {
    val filtered = demoApps.filter {
        it.name.contains(query, true) || it.category.contains(query, true) || it.description.contains(query, true)
    }
    Column(Modifier.fillMaxSize()) {
        BrandHeader()
        SectionHeading("Buscar", "Encuentra aplicaciones por nombre o categoría")
        OutlinedTextField(
            value = query, onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            placeholder = { Text("¿Qué estás buscando?", color = Muted) },
            leadingIcon = { Text("⌕", color = Cyan, fontSize = 24.sp) },
            trailingIcon = { if (query.isNotEmpty()) Text("×", color = Muted, fontSize = 22.sp, modifier = Modifier.clickable { onQuery("") }.padding(horizontal = 8.dp)) },
            singleLine = true, shape = RoundedCornerShape(17.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Violet, unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                focusedTextColor = White, unfocusedTextColor = White, cursorColor = Cyan
            )
        )
        if (query.isBlank()) Text("RECOMENDADAS PARA TI", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp))
        if (filtered.isEmpty()) EmptyState("No encontramos resultados", "Prueba con otro nombre o busca por categoría.")
        else LazyColumn(contentPadding = PaddingValues(vertical = 10.dp)) { items(filtered) { app -> AppRow(app, { onOpen(app) }) } }
    }
}

@Composable
private fun ProfileScreen(favoriteCount: Int, email: String?, message: String, loading: Boolean, onGoogleSignIn: () -> Unit, onSignOut: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item { BrandHeader() }
        item {
            Column(
                Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF302B62), Color(0xFF182A43)))).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(76.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Violet, Color(0xFF4C78B8)))), contentAlignment = Alignment.Center) {
                    Text(if (email == null) "L" else "✓", color = White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
                Text(if (email == null) "Tu espacio LinErse" else "¡Qué bueno verte!", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(email ?: "Inicia sesión y disfruta tu espacio personal", color = Color(0xFFD0D5EA), fontSize = 12.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(13.dp))
                Text(message, color = if (email == null) Color(0xFFC7C1FF) else Mint, fontSize = 11.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(17.dp))
                if (email == null) {
                    Button(onClick = onGoogleSignIn, enabled = !loading, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Color(0xFF242044))) {
                        Text(if (loading) "Conectando con Google..." else "G  Continuar con Google", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))) {
                        Text("Cerrar sesión", color = White)
                    }
                }
            }
        }
        item { SectionHeading("Tu actividad", "Tu espacio personal") }
        item {
            Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("☆", "Favoritos", favoriteCount.toString(), Modifier.weight(1f))
                StatCard("↓", "Descargas", "0", Modifier.weight(1f))
            }
        }
        item { SectionHeading("Preferencias", "Más opciones para ti") }
        item { PreferenceRow("◉", "Privacidad y seguridad", "Tu cuenta protegida") }
        item { PreferenceRow("⚙", "Configuración", "Personaliza tu experiencia") }
        item { Text("LinErse · Tu universo de aplicaciones", color = Muted, fontSize = 10.sp, modifier = Modifier.fillMaxWidth().padding(22.dp), textAlign = TextAlign.Center) }
    }
}

@Composable
private fun StatCard(icon: String, label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp)) {
        Text(icon, color = Cyan, fontSize = 21.sp); Spacer(Modifier.height(9.dp))
        Text(value, color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun PreferenceRow(icon: String, title: String, subtitle: String) {
    Row(Modifier.padding(horizontal = 18.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(12.dp)).background(Panel2), contentAlignment = Alignment.Center) { Text(icon, color = Cyan, fontSize = 19.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(title, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 11.sp) }
        Text("›", color = Muted, fontSize = 23.sp)
    }
}

@Composable
private fun AppDetail(app: StoreApp, isFavorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = Cyan, fontSize = 30.sp, modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.width(12.dp)); Text("Detalles de la aplicación", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(20.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(app.tint.copy(alpha = 0.30f), Panel2))).padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(100.dp).clip(RoundedCornerShape(28.dp)).background(app.tint.copy(alpha = 0.20f)), contentAlignment = Alignment.Center) {
                    Text(app.icon, color = app.tint, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(22.dp)); Text(app.name, color = White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
            Text(app.category, color = app.tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { DetailPill("VERSIÓN", app.version); DetailPill("TAMAÑO", app.size); DetailPill("ESTADO", "Demo") }
            Spacer(Modifier.height(25.dp)); Text("Acerca de esta aplicación", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(9.dp)); Text(app.description, color = Muted, fontSize = 14.sp, lineHeight = 22.sp)
            Spacer(Modifier.height(20.dp)); Text("Información", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp)); Text("Esta ficha forma parte del catálogo de demostración de LinErse. La descarga todavía no está habilitada.", color = Muted, fontSize = 12.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(25.dp))
        }
        Column(Modifier.fillMaxWidth().background(Panel).padding(16.dp)) {
            OutlinedButton(onClick = onFavorite, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Violet.copy(alpha = 0.7f))) {
                Text(if (isFavorite) "♥  Quitar de favoritos" else "♡  Añadir a favoritos", color = Violet, fontWeight = FontWeight.Bold)
            }
            Text("Descargas verificadas próximamente", color = Muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
        }
    }
}

@Composable
private fun DetailPill(label: String, value: String) {
    Column(Modifier.clip(RoundedCornerShape(13.dp)).background(Panel).padding(horizontal = 13.dp, vertical = 10.dp)) {
        Text(label, color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
        Spacer(Modifier.height(4.dp)); Text(value, color = White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FeaturedAppCard(app: StoreApp, onClick: () -> Unit) {
    Row(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).clickable { onClick() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIcon(app, 62); Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(app.tag, color = app.tint, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
            Spacer(Modifier.height(4.dp)); Text(app.name, color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(app.category, color = Muted, fontSize = 11.sp); Text(app.size + "  ·  v" + app.version, color = Muted, fontSize = 10.sp)
        }
        Text("›", color = Cyan, fontSize = 27.sp)
    }
}

@Composable
private fun AppRow(app: StoreApp, onClick: () -> Unit, isFavorite: Boolean = false) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 18.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIcon(app, 54); Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(app.name, color = White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(app.category, color = Muted, fontSize = 11.sp)
            Text(app.size + "  ·  v" + app.version, color = Muted, fontSize = 10.sp)
        }
        if (isFavorite) Text("♥", color = Color(0xFFFF82AC), fontSize = 15.sp) else Text("›", color = Cyan, fontSize = 25.sp)
    }
}

@Composable
private fun AppIcon(app: StoreApp, size: Int) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(app.tint.copy(alpha = 0.30f), Panel2))), contentAlignment = Alignment.Center) {
        Text(app.icon, color = app.tint, fontSize = (size * 0.48f).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 25.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        if (action != null) Text(action, color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp, modifier = Modifier.clickable { onAction() })
    }
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(66.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) { Text("⌕", color = Cyan, fontSize = 32.sp) }
        Spacer(Modifier.height(15.dp)); Text(title, color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(5.dp)); Text(subtitle, color = Muted, fontSize = 12.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
    }
}
