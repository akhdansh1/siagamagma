package id.siagamagma

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import id.siagamagma.ui.splash.AnimatedSplash
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.about.AboutScreen
import id.siagamagma.ui.events.EventsScreen
import id.siagamagma.ui.home.HomeScreen
import id.siagamagma.ui.map.MapScreen
import id.siagamagma.ui.theme.SiagaTheme
import id.siagamagma.ui.volcano.VolcanoDetailScreen
import id.siagamagma.ui.volcano.VolcanoListScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "Beranda", Icons.Filled.Home),
    Tab("map", "Peta", Icons.Filled.LocationOn),
    Tab("volcanoes?level={level}", "Gunung", Icons.AutoMirrored.Filled.List),
    Tab("events", "Kejadian", Icons.Filled.Warning),
    Tab("about", "Setelan", Icons.Filled.Settings),
)

class MainActivity : ComponentActivity() {
    private val vm: SiagaViewModel by viewModels()
    private val pendingVolcano = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash sistem langsung diganti splash beranimasi (bingkai pertamanya identik, jadi tidak berkedip)
        installSplashScreen()
        super.onCreate(savedInstanceState)
        pendingVolcano.value = intent?.getStringExtra(EXTRA_VOLCANO_CODE)
        // Dibuka dari notifikasi: langsung ke detail gunung, tanpa animasi pembuka
        val showSplash = savedInstanceState == null && pendingVolcano.value == null
        setContent {
            SiagaTheme {
                val nav = rememberNavController()
                val pending by pendingVolcano
                LaunchedEffect(pending) {
                    pending?.let {
                        nav.navigate("volcano/$it")
                        pendingVolcano.value = null
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    AppScaffold(nav, vm)
                    var splash by rememberSaveable { mutableStateOf(showSplash) }
                    if (splash) AnimatedSplash(onFinished = { splash = false })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_VOLCANO_CODE)?.let { pendingVolcano.value = it }
    }

    companion object {
        const val EXTRA_VOLCANO_CODE = "volcano_code"
    }
}

@Composable
private fun AppScaffold(nav: NavHostController, vm: SiagaViewModel) {
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = TABS.any { it.route == route }
    val openVolcano: (String) -> Unit = { code -> nav.navigate("volcano/$code") }
    val openList: (Int?) -> Unit = { lvl ->
        nav.navigate(if (lvl != null) "volcanoes?level=$lvl" else "volcanoes") {
            popUpTo(nav.graph.findStartDestination().id) { saveState = lvl == null }
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route.substringBefore("?")) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, null) },
                            label = { Text(tab.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") { HomeScreen(vm, openVolcano, openList) }
            composable("map") { MapScreen(vm, openVolcano) }
            composable(
                "volcanoes?level={level}",
                arguments = listOf(navArgument("level") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { entry ->
                VolcanoListScreen(vm, openVolcano, initialLevel = entry.arguments?.getString("level")?.toIntOrNull())
            }
            composable("events") { EventsScreen(vm) }
            composable("about") { AboutScreen(vm) }
            composable("volcano/{code}") { entry ->
                VolcanoDetailScreen(vm, entry.arguments?.getString("code").orEmpty(), onBack = { nav.popBackStack() })
            }
        }
    }
}
