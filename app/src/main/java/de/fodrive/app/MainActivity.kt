package de.fodrive.app

import android.content.Context
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import de.fodrive.app.data.Graph
import de.fodrive.app.util.Lang
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fodrive.app.ui.theme.Ink
import de.fodrive.app.ui.theme.RacingFont
import de.fodrive.app.ui.theme.Red
import de.fodrive.app.ui.theme.TextLo
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import de.fodrive.app.ui.CompareScreen
import de.fodrive.app.ui.FitText
import de.fodrive.app.ui.HistoryScreen
import de.fodrive.app.ui.LiveScreen
import de.fodrive.app.ui.SettingsScreen
import de.fodrive.app.ui.StatsScreen
import de.fodrive.app.ui.TripDetailScreen
import de.fodrive.app.ui.theme.FoDriveTheme

class MainActivity : ComponentActivity() {
    /** Sprache, mit der diese Activity aufgebaut wurde */
    private var builtWithLanguage: String? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Lang.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        builtWithLanguage = Lang.code
        // Sprachwechsel in den Einstellungen → Activity mit neuer Sprache neu aufbauen
        lifecycleScope.launch {
            Graph.settings.flow.map { it.language }.distinctUntilChanged().collect {
                if (it != builtWithLanguage) recreate()
            }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent { FoDriveTheme { AppNav() } }
    }
}

private data class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab("live", R.string.tab_live, Icons.Filled.Speed),
    Tab("history", R.string.tab_history, Icons.Filled.History),
    Tab("stats", R.string.tab_stats, Icons.Filled.BarChart),
    Tab("settings", R.string.tab_settings, Icons.Filled.Settings),
)

@Composable
private fun AppNav() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Scaffold(
        containerColor = Ink,
        bottomBar = {
            if (tabs.any { it.route == route }) {
                Column {
                Box(
                    Modifier.fillMaxWidth().height(1.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, Red.copy(alpha = 0.7f), Color.Transparent)))
                )
                NavigationBar(containerColor = Color(0xFF0A0A0D), tonalElevation = 0.dp) {
                    tabs.forEach { tab ->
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
                            label = { FitText(stringResource(tab.label).uppercase(), maxSize = 11f) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Red,
                                indicatorColor = Red.copy(alpha = 0.85f),
                                unselectedIconColor = TextLo,
                                unselectedTextColor = TextLo,
                            ),
                        )
                    }
                }
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = "live", modifier = Modifier.padding(padding)) {
            val openTrip: (Long) -> Unit = { nav.navigate("trip/$it") }
            composable("live") { LiveScreen(onOpenTrip = openTrip) }
            composable("history") { HistoryScreen(onOpenTrip = openTrip, onCompare = { a, b -> nav.navigate("compare/$a/$b") }) }
            composable("stats") { StatsScreen() }
            composable("settings") { SettingsScreen() }
            composable(
                "compare/{a}/{b}",
                arguments = listOf(navArgument("a") { type = NavType.LongType }, navArgument("b") { type = NavType.LongType }),
            ) {
                CompareScreen(it.arguments?.getLong("a") ?: 0L, it.arguments?.getLong("b") ?: 0L, onBack = { nav.popBackStack() })
            }
            composable("trip/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                TripDetailScreen(it.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() })
            }
        }
    }
}

