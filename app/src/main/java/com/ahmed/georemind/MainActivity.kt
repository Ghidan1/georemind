package com.ahmed.georemind

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahmed.georemind.data.Place
import com.ahmed.georemind.geo.GeofenceManager
import com.ahmed.georemind.geo.Notifier
import com.ahmed.georemind.ui.CardWhite
import com.ahmed.georemind.ui.EditPlaceScreen
import com.ahmed.georemind.ui.GeoRemindTheme
import com.ahmed.georemind.ui.HomeScreen
import com.ahmed.georemind.ui.LineColor
import com.ahmed.georemind.ui.MapOverviewScreen
import com.ahmed.georemind.ui.MyPlacesScreen
import com.ahmed.georemind.ui.NavInactive
import com.ahmed.georemind.ui.PlaceDetailScreen
import com.ahmed.georemind.ui.SettingsScreen
import com.ahmed.georemind.ui.Teal
import com.ahmed.georemind.ui.WarmBg

private enum class Tab { REMINDERS, PLACES, MAP, SETTINGS }

private sealed interface Screen {
    data object Tabs : Screen
    data object AddPlace : Screen
    data class EditPlace(val place: Place) : Screen
    data class Detail(val placeId: Long) : Screen
}

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        GeofenceManager.registerAll(this)
        val openPlaceId = intent?.getLongExtra(Notifier.EXTRA_PLACE_ID, -1L) ?: -1L
        setContent {
            GeoRemindTheme {
                val direction = if (LocaleManager.currentLanguage(this) == "ar") {
                    LayoutDirection.Rtl
                } else {
                    LayoutDirection.Ltr
                }
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Scaffold(containerColor = WarmBg) { padding ->
                        AppRoot(
                            initialPlaceId = openPlaceId.takeIf { it >= 0 },
                            modifier = Modifier.fillMaxSize().padding(padding)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRoot(initialPlaceId: Long?, modifier: Modifier = Modifier) {
    val viewModel: GeoViewModel = viewModel()
    var tab by remember { mutableStateOf(Tab.REMINDERS) }
    var screen by remember {
        mutableStateOf<Screen>(
            if (initialPlaceId != null) Screen.Detail(initialPlaceId) else Screen.Tabs
        )
    }

    Box(modifier) {
        when (val current = screen) {
            Screen.Tabs -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        Tab.REMINDERS -> HomeScreen(
                            viewModel = viewModel,
                            onAddPlace = { screen = Screen.AddPlace },
                            onOpenPlace = { screen = Screen.Detail(it) },
                            onOpenSetup = { tab = Tab.SETTINGS },
                            onOpenPlaces = { tab = Tab.PLACES }
                        )
                        Tab.PLACES -> MyPlacesScreen(
                            viewModel = viewModel,
                            onOpenPlace = { screen = Screen.Detail(it) },
                            onAddPlace = { screen = Screen.AddPlace }
                        )
                        Tab.MAP -> MapOverviewScreen(viewModel = viewModel)
                        Tab.SETTINGS -> SettingsScreen()
                    }
                }
                BottomNav(tab) { tab = it }
            }
            Screen.AddPlace -> EditPlaceScreen(
                viewModel = viewModel,
                existing = null,
                onBack = { screen = Screen.Tabs },
                onSaved = { id -> screen = Screen.Detail(id) }
            )
            is Screen.EditPlace -> EditPlaceScreen(
                viewModel = viewModel,
                existing = current.place,
                onBack = { screen = Screen.Detail(current.place.id) },
                onSaved = { id -> screen = Screen.Detail(id) }
            )
            is Screen.Detail -> PlaceDetailScreen(
                viewModel = viewModel,
                placeId = current.placeId,
                onBack = { screen = Screen.Tabs },
                onEdit = { screen = Screen.EditPlace(it) }
            )
        }
    }
}

@Composable
private fun BottomNav(current: Tab, onSelect: (Tab) -> Unit) {
    val items: List<Triple<Tab, ImageVector, Int>> = listOf(
        Triple(Tab.REMINDERS, Icons.Filled.Notifications, R.string.tab_reminders),
        Triple(Tab.PLACES, Icons.Filled.Home, R.string.tab_places),
        Triple(Tab.MAP, Icons.Filled.Place, R.string.tab_map),
        Triple(Tab.SETTINGS, Icons.Filled.Settings, R.string.tab_settings)
    )
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(LineColor))
        NavigationBar(containerColor = CardWhite, modifier = Modifier.height(68.dp)) {
            items.forEach { (tab, icon, labelRes) ->
                NavigationBarItem(
                    selected = current == tab,
                    onClick = { onSelect(tab) },
                    icon = { Icon(icon, contentDescription = null) },
                    label = { Text(stringResource(labelRes)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Teal,
                        selectedTextColor = Teal,
                        unselectedIconColor = NavInactive,
                        unselectedTextColor = NavInactive,
                        indicatorColor = Color.Transparent
                    )
                )
            }
        }
    }
}
