package id.siagamagma

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.about.AboutScreen
import id.siagamagma.ui.events.EventsScreen
import id.siagamagma.ui.home.HomeScreen
import id.siagamagma.ui.map.MapScreen
import id.siagamagma.ui.theme.Basalt
import id.siagamagma.ui.theme.Lava
import id.siagamagma.ui.theme.SiagaTheme
import id.siagamagma.ui.volcano.VolcanoDetailScreen
import id.siagamagma.ui.volcano.VolcanoListScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "Beranda", Icons.Filled.Home),
    Tab("map", "Peta", Icons.Filled.LocationOn),
    Tab("volcanoes", "Gunung Api", Icons.AutoMirrored.Filled.List),
    Tab("events", "Kejadian", Icons.Filled.Warning),
    Tab("about", "Pengaturan", Icons.Filled.Settings),
)

class MainActivity : ComponentActivity() {
    private val vm: SiagaViewModel by viewModels()
    private val pendingVolcano = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingVolcano.value = intent?.getStringExtra(EXTRA_VOLCANO_CODE)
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
                AppScaffold(nav, vm)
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, null) },
                            label = { Text(tab.label, maxLines = 1, style = MaterialTheme.typography.bodySmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Lava,
                                selectedTextColor = Lava,
                                indicatorColor = Lava.copy(alpha = 0.12f),
                                unselectedIconColor = Basalt.copy(alpha = 0.6f),
                                unselectedTextColor = Basalt.copy(alpha = 0.6f),
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") { HomeScreen(vm, openVolcano) }
            composable("map") { MapScreen(vm, openVolcano) }
            composable("volcanoes") { VolcanoListScreen(vm, openVolcano) }
            composable("events") { EventsScreen(vm) }
            composable("about") { AboutScreen(vm) }
            composable("volcano/{code}") { entry ->
                VolcanoDetailScreen(vm, entry.arguments?.getString("code").orEmpty(), onBack = { nav.popBackStack() })
            }
        }
    }
}
