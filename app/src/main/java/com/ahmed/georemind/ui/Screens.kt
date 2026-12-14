package com.ahmed.georemind.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ahmed.georemind.GeoViewModel
import com.ahmed.georemind.LocaleManager
import com.ahmed.georemind.R
import com.ahmed.georemind.data.Place
import com.ahmed.georemind.data.PlaceIcon
import com.ahmed.georemind.data.PlaceWithCounts
import com.ahmed.georemind.data.ReminderItem
import com.ahmed.georemind.data.TriggerType
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

// ---------------------------------------------------------------- helpers

fun placeIcon(icon: PlaceIcon): ImageVector = when (icon) {
    PlaceIcon.SHOP -> Icons.Filled.ShoppingCart
    PlaceIcon.PHARMACY -> Icons.Filled.Add
    PlaceIcon.HOME -> Icons.Filled.Home
    PlaceIcon.WORK -> Icons.Filled.Star
    PlaceIcon.OTHER -> Icons.Filled.Place
}

@Composable
fun placeIconLabel(icon: PlaceIcon): String = stringResource(
    when (icon) {
        PlaceIcon.SHOP -> R.string.icon_shop
        PlaceIcon.PHARMACY -> R.string.icon_pharmacy
        PlaceIcon.HOME -> R.string.icon_home
        PlaceIcon.WORK -> R.string.icon_work
        PlaceIcon.OTHER -> R.string.icon_other
    }
)

@Composable
fun triggerLabel(trigger: TriggerType): String = stringResource(
    when (trigger) {
        TriggerType.ENTER -> R.string.trigger_enter
        TriggerType.EXIT -> R.string.trigger_exit
        TriggerType.BOTH -> R.string.trigger_both
    }
)

/** 250م / 250 m under 1 km, 1.2 كم / 1.2 km above. Western digits always. */
@Composable
fun formatRadius(meters: Float): String =
    if (meters < 1000f) {
        stringResource(R.string.radius_m, meters.toInt().toString())
    } else {
        val km = meters / 1000f
        val text = if (km == km.toInt().toFloat()) {
            km.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", km)
        }
        stringResource(R.string.radius_km, text)
    }

/** Snap slider value: nearest 10 m under 500, nearest 50 m above. */
fun snapRadius(value: Float): Float {
    val step = if (value < 500f) 10f else 50f
    return (Math.round(value / step) * step).coerceIn(50f, 2000f)
}

@Composable
fun rememberPermissionState(): PermissionState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(readPermissionState(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state = readPermissionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return state
}

@Composable
private fun TopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

// ---------------------------------------------------------------- home

@Composable
fun HomeScreen(
    viewModel: GeoViewModel,
    onAddPlace: () -> Unit,
    onOpenPlace: (Long) -> Unit,
    onOpenSetup: () -> Unit
) {
    val places by viewModel.places.collectAsState()
    val permissions = rememberPermissionState()

    Scaffold(
        containerColor = WarmBg,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddPlace,
                containerColor = Teal,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.new_place), style = MaterialTheme.typography.labelLarge)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            TopBar(stringResource(R.string.home_title))
            LanguageSwitcher()
            Spacer(Modifier.height(8.dp))

            // Health pill
            val healthy = permissions.allGood
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(if (healthy) HealthGreenBg else HealthAmberBg)
                    .clickable { onOpenSetup() }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(12.dp).clip(CircleShape)
                        .background(if (healthy) Teal else Amber)
                )
                Spacer(Modifier.size(10.dp))
                Text(
                    stringResource(
                        if (healthy) R.string.health_ok else R.string.health_bad
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (healthy) Teal else HealthAmberInk
                )
            }

            Spacer(Modifier.height(20.dp))

            if (places.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Filled.LocationOn, contentDescription = null,
                        tint = Teal, modifier = Modifier.size(72.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        stringResource(R.string.empty_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        stringResource(R.string.empty_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Muted
                    )
                }
            } else {
                places.forEach { entry ->
                    PlaceCard(
                        entry = entry,
                        onClick = { onOpenPlace(entry.place.id) },
                        onToggle = { active -> viewModel.setPlaceActive(entry.place, active) }
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun PlaceCard(entry: PlaceWithCounts, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val place = entry.place
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardWhite)
            .border(1.dp, LineColor, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(Teal),
            contentAlignment = Alignment.Center
        ) {
            Icon(placeIcon(place.icon), contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.size(14.dp))
        Column(Modifier.weight(1f)) {
            Text(place.name, style = MaterialTheme.typography.titleMedium)
            val subtitle = when {
                entry.pendingCount == 0 -> stringResource(R.string.pending_none)
                entry.pendingCount == 1 -> entry.firstPendingText
                    ?: stringResource(R.string.pending_one_fallback)
                else -> stringResource(
                    R.string.pending_many,
                    entry.pendingCount.toString(),
                    triggerLabel(place.trigger)
                )
            }
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Muted)
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(HealthAmberBg)
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            ) {
                Text(
                    formatRadius(place.radiusMeters),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = HealthAmberInk
                )
            }
        }
        Switch(
            checked = place.isActive,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedTrackColor = Teal)
        )
    }
}

// ---------------------------------------------------------------- setup / onboarding

@Composable
fun SetupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val permissions = rememberPermissionState()
    LaunchedEffect(refresh) { /* recompose reads fresh state on resume */ }

    val fineLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refresh++ }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refresh++ }

    Scaffold(containerColor = WarmBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            TopBar(stringResource(R.string.setup_title), onBack)
            Text(
                stringResource(R.string.setup_intro),
                style = MaterialTheme.typography.bodyLarge, color = Muted
            )
            Spacer(Modifier.height(20.dp))

            if (permissions.approximateOnly) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(HealthAmberBg).padding(16.dp)
                ) {
                    Text(
                        stringResource(R.string.approx_warning),
                        style = MaterialTheme.typography.bodyLarge, color = HealthAmberInk
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            SetupStep(
                number = 1,
                title = stringResource(R.string.step1_title),
                body = stringResource(R.string.step1_body),
                done = permissions.fineLocation,
                buttonText = stringResource(R.string.step1_button),
                onClick = {
                    fineLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            )
            SetupStep(
                number = 2,
                title = stringResource(R.string.step2_title),
                body = stringResource(R.string.step2_body),
                done = permissions.backgroundLocation,
                buttonText = stringResource(R.string.step2_button),
                onClick = { openAppSettings(context) }
            )
            SetupStep(
                number = 3,
                title = stringResource(R.string.step3_title),
                body = stringResource(R.string.step3_body),
                done = permissions.notifications,
                buttonText = stringResource(R.string.step3_button),
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
            SetupStep(
                number = 4,
                title = stringResource(R.string.step4_title),
                body = stringResource(R.string.step4_body, stringResource(R.string.app_name)),
                done = permissions.batteryExempt,
                buttonText = stringResource(R.string.step4_button),
                onClick = { requestBatteryExemption(context) }
            )

            Spacer(Modifier.height(12.dp))
            if (permissions.allGood) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(HealthGreenBg).padding(16.dp)
                ) {
                    Text(
                        stringResource(R.string.setup_done),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold, color = Teal
                    )
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    body: String,
    done: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardWhite)
            .border(1.dp, LineColor, RoundedCornerShape(24.dp))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape)
                    .background(if (done) Teal else HealthAmberBg),
                contentAlignment = Alignment.Center
            ) {
                if (done) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                } else {
                    Text(
                        number.toString(),
                        fontWeight = FontWeight.Bold, color = HealthAmberInk
                    )
                }
            }
            Spacer(Modifier.size(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = Muted)
        if (!done) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = Teal),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(50)
            ) {
                Text(buttonText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
}

// ---------------------------------------------------------------- map

@Composable
fun PlaceMap(
    latitude: Double,
    longitude: Double,
    radiusMeters: Float,
    onPick: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            controller.setCenter(GeoPoint(latitude, longitude))
        }
    }
    // When the pin moves programmatically (e.g. "my location"), follow it.
    LaunchedEffect(latitude, longitude) {
        val target = GeoPoint(latitude, longitude)
        val current = mapView.mapCenter
        val moved = Math.abs(current.latitude - latitude) > 0.0005 ||
            Math.abs(current.longitude - longitude) > 0.0005
        if (moved) mapView.controller.animateTo(target)
    }
    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose { mapView.onPause() }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlays.clear()
            val center = GeoPoint(latitude, longitude)
            val circle = Polygon(map).apply {
                points = Polygon.pointsAsCircle(center, radiusMeters.toDouble())
                fillPaint.color = android.graphics.Color.argb(46, 15, 118, 110)
                outlinePaint.color = android.graphics.Color.rgb(15, 118, 110)
                outlinePaint.strokeWidth = 4f
            }
            val marker = Marker(map).apply {
                position = center
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                isDraggable = true
                setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                    override fun onMarkerDrag(marker: Marker?) = Unit
                    override fun onMarkerDragStart(marker: Marker?) = Unit
                    override fun onMarkerDragEnd(marker: Marker?) {
                        marker?.position?.let { onPick(it.latitude, it.longitude) }
                    }
                })
            }
            map.overlays.add(circle)
            map.overlays.add(marker)
            map.setOnTouchListener { _, event ->
                if (event.action == android.view.MotionEvent.ACTION_UP &&
                    event.eventTime - event.downTime < 250
                ) {
                    val point = map.projection.fromPixels(
                        event.x.toInt(), event.y.toInt()
                    ) as GeoPoint
                    onPick(point.latitude, point.longitude)
                }
                false
            }
            map.invalidate()
        }
    )
}

// ---------------------------------------------------------------- add / edit place

@Composable
fun EditPlaceScreen(
    viewModel: GeoViewModel,
    existing: Place?,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var lat by remember { mutableStateOf(existing?.latitude ?: 30.0131) }   // Giza default
    var lng by remember { mutableStateOf(existing?.longitude ?: 31.2089) }
    var radius by remember { mutableStateOf(existing?.radiusMeters ?: 250f) }
    var trigger by remember { mutableStateOf(existing?.trigger ?: TriggerType.ENTER) }
    var icon by remember { mutableStateOf(existing?.icon ?: PlaceIcon.SHOP) }
    var firstItem by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var locating by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun fetchMyLocation() {
        locating = true
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cancellation = CancellationTokenSource()
        try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellation.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        locating = false
                        lat = location.latitude
                        lng = location.longitude
                    } else {
                        // No fresh fix: fall back to last known location.
                        try {
                            client.lastLocation
                                .addOnSuccessListener { last ->
                                    locating = false
                                    if (last != null) {
                                        lat = last.latitude
                                        lng = last.longitude
                                    } else {
                                        showMessage(context.getString(R.string.loc_error))
                                    }
                                }
                                .addOnFailureListener {
                                    locating = false
                                    showMessage(context.getString(R.string.loc_error))
                                }
                        } catch (_: SecurityException) {
                            locating = false
                            showMessage(context.getString(R.string.loc_permission_off))
                        }
                    }
                }
                .addOnFailureListener {
                    locating = false
                    showMessage(context.getString(R.string.loc_error))
                }
        } catch (_: SecurityException) {
            locating = false
            showMessage(context.getString(R.string.loc_permission_off))
        }
    }

    val fineLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchMyLocation()
        } else {
            showMessage(context.getString(R.string.loc_permission_denied))
        }
    }

    fun goToMyLocation() {
        if (locating) return
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) {
            fineLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }
        fetchMyLocation()
    }

    // New place + permission already granted: start centered on the user.
    LaunchedEffect(Unit) {
        if (existing == null) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (granted) fetchMyLocation()
        }
    }

    Scaffold(
        containerColor = WarmBg,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            TopBar(stringResource(if (existing == null) R.string.new_place else R.string.edit_place), onBack)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.place_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlaceIcon.entries.forEach { option ->
                    FilterChip(
                        selected = icon == option,
                        onClick = { icon = option },
                        label = { Text(placeIconLabel(option)) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            Box(
                Modifier.fillMaxWidth().height(320.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, LineColor, RoundedCornerShape(24.dp))
            ) {
                PlaceMap(
                    latitude = lat,
                    longitude = lng,
                    radiusMeters = radius,
                    onPick = { newLat, newLng -> lat = newLat; lng = newLng },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.map_hint),
                style = MaterialTheme.typography.bodyMedium, color = Muted
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { goToMyLocation() },
                enabled = !locating,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(50)
            ) {
                if (locating) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.locating), style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Filled.LocationOn, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.my_location), style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.radius_title),
                    style = MaterialTheme.typography.titleMedium)
                Text(
                    formatRadius(radius),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = Teal
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    150f to R.string.radius_preset_place,
                    250f to R.string.radius_preset_street,
                    500f to R.string.radius_preset_area
                ).forEach { (value, labelRes) ->
                    FilterChip(
                        selected = radius == value,
                        onClick = { radius = value },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }
            Slider(
                value = radius,
                onValueChange = { radius = snapRadius(it) },
                valueRange = 50f..2000f,
                colors = SliderDefaults.colors(
                    thumbColor = Teal, activeTrackColor = Teal
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (radius < 100f) {
                Text(
                    stringResource(R.string.radius_small_hint),
                    style = MaterialTheme.typography.bodyMedium, color = HealthAmberInk
                )
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(16.dp))

            Text(stringResource(R.string.trigger_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TriggerType.entries.forEach { option ->
                    FilterChip(
                        selected = trigger == option,
                        onClick = { trigger = option },
                        label = { Text(triggerLabel(option)) }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            if (existing == null) {
                OutlinedTextField(
                    value = firstItem,
                    onValueChange = { firstItem = it },
                    label = { Text(stringResource(R.string.first_item_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(10.dp))
            }

            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = context.getString(R.string.name_required)
                        return@Button
                    }
                    val place = (existing ?: Place(name = "", latitude = lat, longitude = lng))
                        .copy(
                            name = name.trim(),
                            latitude = lat,
                            longitude = lng,
                            radiusMeters = radius,
                            triggerType = trigger.name,
                            iconType = icon.name
                        )
                    viewModel.savePlace(place, firstItem.ifBlank { null }, onSaved)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Amber),
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.save_reminder), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

// ---------------------------------------------------------------- place detail

@Composable
fun PlaceDetailScreen(
    viewModel: GeoViewModel,
    placeId: Long,
    onBack: () -> Unit,
    onEdit: (Place) -> Unit
) {
    val place by viewModel.observePlace(placeId).collectAsState(initial = null)
    val items by viewModel.observeItems(placeId).collectAsState(initial = emptyList())
    var newItem by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(containerColor = WarmBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            TopBar(place?.name ?: stringResource(R.string.place_fallback), onBack)
            val current = place
            if (current == null) {
                Text(stringResource(R.string.place_deleted), style = MaterialTheme.typography.bodyLarge, color = Muted)
                return@Column
            }

            Text(
                stringResource(
                    R.string.detail_subtitle,
                    triggerLabel(current.trigger),
                    formatRadius(current.radiusMeters)
                ) + if (current.isActive) "" else stringResource(R.string.detail_paused_suffix),
                style = MaterialTheme.typography.bodyLarge, color = Muted
            )
            Spacer(Modifier.height(18.dp))

            if (items.isEmpty()) {
                Text(
                    stringResource(R.string.items_empty),
                    style = MaterialTheme.typography.bodyLarge, color = Muted
                )
                Spacer(Modifier.height(14.dp))
            }

            items.forEach { item ->
                ItemRow(
                    item = item,
                    onToggle = { done -> viewModel.setItemDone(item, done) },
                    onDelete = { viewModel.deleteItem(item) }
                )
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newItem,
                    onValueChange = { newItem = it },
                    label = { Text(stringResource(R.string.add_item_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(10.dp))
                Button(
                    onClick = {
                        viewModel.addItem(placeId, newItem)
                        newItem = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(56.dp)
                ) {
                    Text(stringResource(R.string.add_button), style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(28.dp))
            OutlinedButton(
                onClick = { onEdit(current) },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.edit_place_location), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(12.dp))
            if (!confirmDelete) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null,
                        tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.delete_place), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error)
                }
            } else {
                Button(
                    onClick = {
                        viewModel.deletePlace(current)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(stringResource(R.string.delete_confirm),
                        style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun ItemRow(item: ReminderItem, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, LineColor, RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = item.isDone,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(checkedColor = Teal),
            modifier = Modifier.size(48.dp)
        )
        Text(
            item.text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (item.isDone) Muted else Ink,
            textDecoration = if (item.isDone) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item_cd), tint = Muted)
        }
    }
}

// ---------------------------------------------------------------- language

@Composable
private fun LanguageSwitcher() {
    val context = LocalContext.current
    val current = LocaleManager.currentLanguage(context)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.language_label),
            style = MaterialTheme.typography.bodyMedium, color = Muted
        )
        listOf("ar" to "العربية", "en" to "English").forEach { (code, label) ->
            FilterChip(
                selected = current == code,
                onClick = {
                    if (current != code) {
                        LocaleManager.setLanguage(context, code)
                        (context as? android.app.Activity)?.recreate()
                    }
                },
                label = { Text(label) }
            )
        }
    }
}
