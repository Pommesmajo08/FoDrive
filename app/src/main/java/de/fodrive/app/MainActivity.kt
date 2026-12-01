package de.fodrive.app

import android.os.Bundle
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
import de.fodrive.app.ui.HistoryScreen
import de.fodrive.app.ui.LiveScreen
import de.fodrive.app.ui.SettingsScreen
import de.fodrive.app.ui.StatsScreen
import de.fodrive.app.ui.TripDetailScreen
import de.fodrive.app.ui.theme.FoDriveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent { FoDriveTheme { AppNav() } }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("live", "Fahrt", Icons.Filled.Speed),
    Tab("history", "Verlauf", Icons.Filled.History),
    Tab("stats", "Statistik", Icons.Filled.BarChart),
    Tab("settings", "Einstellungen", Icons.Filled.Settings),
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
                            label = { Text(tab.label.uppercase(), fontFamily = RacingFont, fontSize = 11.sp, letterSpacing = 0.8.sp, maxLines = 1) },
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
            composable("history") { HistoryScreen(onOpenTrip = openTrip) }
            composable("stats") { StatsScreen() }
            composable("settings") { SettingsScreen() }
            composable("trip/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                TripDetailScreen(it.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() })
            }
        }
    }
}
