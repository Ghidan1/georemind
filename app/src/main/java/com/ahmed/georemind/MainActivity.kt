package com.ahmed.georemind

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahmed.georemind.data.Place
import com.ahmed.georemind.geo.GeofenceManager
import com.ahmed.georemind.geo.Notifier
import com.ahmed.georemind.ui.EditPlaceScreen
import com.ahmed.georemind.ui.GeoRemindTheme
import com.ahmed.georemind.ui.HomeScreen
import com.ahmed.georemind.ui.PlaceDetailScreen
import com.ahmed.georemind.ui.SetupScreen
import com.ahmed.georemind.ui.WarmBg

private sealed interface Screen {
    data object Home : Screen
    data object Setup : Screen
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
    var screen by remember {
        mutableStateOf<Screen>(
            if (initialPlaceId != null) Screen.Detail(initialPlaceId) else Screen.Home
        )
    }

    androidx.compose.foundation.layout.Box(modifier) {
        when (val current = screen) {
            Screen.Home -> HomeScreen(
                viewModel = viewModel,
                onAddPlace = { screen = Screen.AddPlace },
                onOpenPlace = { screen = Screen.Detail(it) },
                onOpenSetup = { screen = Screen.Setup }
            )
            Screen.Setup -> SetupScreen(onBack = { screen = Screen.Home })
            Screen.AddPlace -> EditPlaceScreen(
                viewModel = viewModel,
                existing = null,
                onBack = { screen = Screen.Home },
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
                onBack = { screen = Screen.Home },
                onEdit = { screen = Screen.EditPlace(it) }
            )
        }
    }
}
