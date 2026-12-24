package com.linerse.store

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.Google
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101426)
private val Panel = Color(0xFF1B2238)
private val Violet = Color(0xFF8B7CFF)
private val Cyan = Color(0xFF55D6E8)
private val Muted = Color(0xFF9AA5BD)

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
    val id: Int,
    val name: String,
    val category: String,
    val description: String,
    val version: String,
    val size: String,
    val icon: String,
    val featured: Boolean = false
)

private val demoApps = listOf(
    StoreApp(1, "Pixel Notes", "Productividad", "Notas rápidas y organización personal en una interfaz sencilla.", "1.4.2", "18 MB", "📝", true),
    StoreApp(2, "Orbit Weather", "Herramientas", "Panel meteorológico de ejemplo para esta demostración.", "2.1.0", "24 MB", "🌤️", true),
    StoreApp(3, "Focus Timer", "Productividad", "Temporizador de concentración con sesiones personalizables.", "1.0.3", "12 MB", "⏱️"),
    StoreApp(4, "Nova Gallery", "Fotografía", "Galería de imágenes de muestra con álbumes.", "3.2.1", "31 MB", "🖼️"),
    StoreApp(5, "Sound Wave", "Música y audio", "Explora una interfaz de audio de demostración.", "1.8.0", "27 MB", "🎧"),
    StoreApp(6, "Pocket Reader", "Educación", "Lector de contenido de ejemplo para estudiar y leer.", "1.2.0", "16 MB", "📚")
)

private enum class Tab(val label: String, val symbol: String) {
    HOME("Inicio", "⌂"), EXPLORE("Explorar", "◈"), SEARCH("Buscar", "⌕"), PROFILE("Perfil", "◎")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    val favorites = remember { mutableStateListOf<Int>() }
    val scope = rememberCoroutineScope()
    var authEmail by remember { mutableStateOf<String?>(null) }
    var authMessage by remember { mutableStateOf("Inicia sesión para sincronizar tu cuenta.") }
    var authLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        supabase.auth.sessionStatus.collect { status ->
            when (status) {
                is SessionStatus.Authenticated -> {
                    authEmail = status.session.user?.email
                    authMessage = "Cuenta conectada y sesión protegida."
                    authLoading = false
                }
                is SessionStatus.NotAuthenticated -> {
                    authEmail = null
                    authMessage = "Inicia sesión para sincronizar tu cuenta."
                    authLoading = false
                }
                else -> Unit
            }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Ink,
            surface = Panel,
            primary = Violet,
            secondary = Cyan,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            if (selected != null) {
                AppDetail(
                    app = selected!!,
                    isFavorite = favorites.contains(selected!!.id),
                    onBack = { selected = null },
                    onFavorite = {
                        val id = selected!!.id
                        if (favorites.contains(id)) favorites.remove(id) else favorites.add(id)
                    }
                )
            } else {
                Scaffold(
                    containerColor = Ink,
                    bottomBar = {
                        NavigationBar(containerColor = Panel) {
                            Tab.values().forEach { item ->
                                NavigationBarItem(
                                    selected = tab == item,
                                    onClick = { tab = item },
                                    icon = { Text(item.symbol, fontSize = 21.sp) },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Cyan,
                                        selectedTextColor = Color.White,
                                        indicatorColor = Violet.copy(alpha = 0.22f),
                                        unselectedTextColor = Muted
                                    )
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(Modifier.padding(padding)) {
                        when (tab) {
                            Tab.HOME -> HomeScreen(
                                onOpen = { selected = it },
                                onExplore = { tab = Tab.EXPLORE }
                            )
                            Tab.EXPLORE -> ExploreScreen(onOpen = { selected = it })
                            Tab.SEARCH -> SearchScreen(
                                query = query,
                                onQuery = { query = it },
                                onOpen = { selected = it }
                            )
                            Tab.PROFILE -> ProfileScreen(
                                favoriteCount = favorites.size,
                                email = authEmail,
                                message = authMessage,
                                loading = authLoading,
                                onGoogleSignIn = {
                                    scope.launch {
                                        authLoading = true
                                        authMessage = "Conectando con Google..."
                                        try {
                                            supabase.auth.signInWith(Google)
                                        } catch (error: Exception) {
                                            authLoading = false
                                            authMessage = error.message ?: "No se pudo iniciar sesión. Inténtalo de nuevo."
                                        }
                                    }
                                },
                                onSignOut = {
                                    scope.launch {
                                        try {
                                            supabase.auth.signOut()
                                        } catch (error: Exception) {
                                            authMessage = error.message ?: "No se pudo cerrar la sesión."
                                        }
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
private fun Header() {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
        Text("LinErse", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text("Descubre aplicaciones para tu mundo", color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun HomeScreen(onOpen: (StoreApp) -> Unit, onExplore: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Header() }
        item {
            Column(Modifier.padding(horizontal = 18.dp).fillMaxWidth()
                .background(Panel, RoundedCornerShape(24.dp)).padding(20.dp)) {
                Text("TU PRÓXIMA APP FAVORITA", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Un universo de apps,
a un solo toque.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onExplore, colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
                    Text("Explorar catálogo")
                }
            }
        }
        item { SectionTitle("Destacadas", "Selección LinErse") }
        items(demoApps.filter { it.featured }) { app -> AppRow(app, onClick = { onOpen(app) }) }
        item { SectionTitle("Populares", "Descubre más") }
        items(demoApps.filterNot { it.featured }) { app -> AppRow(app, onClick = { onOpen(app) }) }
        item {
            Text("Contenido de demostración · Las descargas reales aún no están activas.",
                color = Muted, fontSize = 11.sp, modifier = Modifier.padding(20.dp))
        }
    }
}

@Composable
private fun ExploreScreen(onOpen: (StoreApp) -> Unit) {
    val categories = listOf("Productividad", "Herramientas", "Fotografía", "Música y audio", "Educación")
    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
        item { Header() }
        item { SectionTitle("Categorías", "Encuentra lo que necesitas") }
        items(categories) { category ->
            Row(
                Modifier.padding(horizontal = 18.dp, vertical = 5.dp).fillMaxWidth()
                    .background(Panel, RoundedCornerShape(14.dp)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("◈", color = Cyan, fontSize = 20.sp)
                Spacer(Modifier.width(12.dp))
                Text(category, color = Color.White, fontWeight = FontWeight.Medium)
            }
        }
        item { SectionTitle("Todas las aplicaciones", "Catálogo de prueba") }
        items(demoApps) { app -> AppRow(app, onClick = { onOpen(app) }) }
    }
}

@Composable
private fun SearchScreen(query: String, onQuery: (String) -> Unit, onOpen: (StoreApp) -> Unit) {
    val filtered = demoApps.filter {
        it.name.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
    }
    Column(Modifier.fillMaxSize()) {
        Header()
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            placeholder = { Text("Buscar aplicaciones...") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        if (query.isBlank()) {
            Text("Busca por nombre o categoría", color = Muted, modifier = Modifier.padding(20.dp))
        }
        LazyColumn(contentPadding = PaddingValues(vertical = 12.dp)) {
            items(filtered) { app -> AppRow(app, onClick = { onOpen(app) }) }
        }
    }
}

@Composable
private fun ProfileScreen(
    favoriteCount: Int,
    email: String?,
    message: String,
    loading: Boolean,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Header()
        Box(
            Modifier.size(76.dp).background(Panel, CircleShape).align(Alignment.CenterHorizontally),
            contentAlignment = Alignment.Center
        ) { Text(if (email == null) "👤" else "✓", fontSize = 32.sp, color = Cyan) }
        Spacer(Modifier.height(14.dp))
        Text("Tu espacio LinErse", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(email ?: "Cuenta no conectada", color = Muted, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(12.dp))
        Text(message, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        if (email == null) {
            Button(
                onClick = onGoogleSignIn,
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Violet)
            ) {
                Text(if (loading) "Conectando..." else "Continuar con Google")
            }
        } else {
            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                Text("Cerrar sesión")
            }
        }
        Spacer(Modifier.height(24.dp))
        ProfileItem("☆", "Favoritos guardados", favoriteCount.toString())
        ProfileItem("⇩", "Historial de descargas", "Aún sin actividad")
        ProfileItem("⚙", "Ajustes", "Tema e idioma próximamente")
    }
}

@Composable
private fun ProfileItem(icon: String, title: String, detail: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)
        .background(Panel, RoundedCornerShape(14.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(icon, color = Cyan, fontSize = 20.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun AppDetail(app: StoreApp, isFavorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("← Volver", color = Cyan, modifier = Modifier.clickable { onBack() }.padding(vertical = 10.dp))
        Spacer(Modifier.height(28.dp))
        Box(Modifier.size(88.dp).background(Panel, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
            Text(app.icon, fontSize = 42.sp)
        }
        Spacer(Modifier.height(18.dp))
        Text(app.name, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(app.category, color = Cyan)
        Spacer(Modifier.height(18.dp))
        Row {
            Meta("Versión", app.version)
            Spacer(Modifier.width(24.dp))
            Meta("Tamaño", app.size)
        }
        Spacer(Modifier.height(22.dp))
        Text("Acerca de esta aplicación", color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(app.description, color = Muted, lineHeight = 22.sp)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onFavorite, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
            Text(if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos")
        }
        Text("La instalación estará disponible cuando se conecten paquetes APK verificados.",
            color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
    }
}

@Composable
private fun Meta(label: String, value: String) {
    Column {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AppRow(app: StoreApp, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(54.dp).background(Panel, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
            Text(app.icon, fontSize = 27.sp)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(app.name, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(app.category, color = Muted, fontSize = 12.sp)
            Text(app.size + " · v" + app.version, color = Muted, fontSize = 11.sp)
        }
        Text("›", color = Cyan, fontSize = 27.sp)
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp)) {
        Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}
