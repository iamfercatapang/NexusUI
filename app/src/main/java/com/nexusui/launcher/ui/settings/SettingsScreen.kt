package com.nexusui.launcher.ui.settings

import androidx.compose.material.icons.rounded.Code
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.nexusui.launcher.ui.components.avoidKeyboard
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.outlined.LocationOn as LocationOnOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexusui.launcher.BuildConfig
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import com.nexusui.launcher.data.NavApp
import com.nexusui.launcher.data.SpeedUnit
import com.nexusui.launcher.data.TempUnit
import com.nexusui.launcher.ui.components.IconButtonT
import com.nexusui.launcher.ui.components.PillButton
import com.nexusui.launcher.ui.components.Segmented
import com.nexusui.launcher.ui.components.pressable
import com.nexusui.launcher.ui.home.HomeActions
import com.nexusui.launcher.ui.home.HomeUiState
import com.nexusui.launcher.ui.theme.T
import com.nexusui.launcher.ui.theme.TShapes
import com.nexusui.launcher.ui.theme.TType
import com.nexusui.launcher.ui.theme.ThemeMode
import com.nexusui.launcher.ui.components.blockTouches
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.focus.focusRequester

/**
 * The settings menu, laid out like Tesla's (its names where they fit; NexusUI's own settings inside).
 * Car stands where Tesla has Pedals & Steering, Fuel where it has Charging.
 */
enum class Section(val label: String, val icon: ImageVector, val inMenu: Boolean = true) {
    // Opened from the header (the profile and the connection icons), not from the menu.
    PROFILE("Profile", com.nexusui.launcher.ui.components.TIcons.Person, inMenu = false),
    WIFI("Wi-Fi", com.nexusui.launcher.ui.components.TIcons.wifi(3), inMenu = false),
    BLUETOOTH("Bluetooth", com.nexusui.launcher.ui.components.TIcons.Bluetooth, inMenu = false),
    MOBILE("Mobile network", com.nexusui.launcher.ui.components.TIcons.signalBars(4, true), inMenu = false),
    CONTROLS("Controls", com.nexusui.launcher.ui.components.TIcons.Controls),
    CAR("Car", com.nexusui.launcher.ui.components.MpvFrontIcon),
    FUEL("Fuel", com.nexusui.launcher.ui.components.TIcons.FuelPump),
    LIGHTS("Lights", com.nexusui.launcher.ui.components.TIcons.Lights),
    DISPLAY("Display", com.nexusui.launcher.ui.components.TIcons.Display),
    TRIPS("Trips", com.nexusui.launcher.ui.components.TIcons.Trips),
    NAVIGATION("Navigation", com.nexusui.launcher.ui.components.TIcons.Navigate),
    SERVICE("Service", com.nexusui.launcher.ui.components.TIcons.Wrench),
    SOFTWARE("Software", com.nexusui.launcher.ui.components.TIcons.Software),
    /** Only in developer mode ([DeveloperTaps]). */
    DEVELOPER("Developer", androidx.compose.material.icons.Icons.Rounded.Code),
}

/** Every setting by name (and a few other words for it), for the search field in the header. */
internal val SETTINGS_INDEX: List<Triple<String, String, Section>> = listOf(
    Triple("Google account", "profile email sign in", Section.PROFILE),
    Triple("Profile name", "driver user status bar", Section.PROFILE),
    Triple("Profile photo", "picture avatar", Section.PROFILE),
    Triple("Wi-Fi", "wifi wireless network internet hotspot", Section.WIFI),
    Triple("Bluetooth", "phone devices paired", Section.BLUETOOTH),
    Triple("Mobile network", "signal sim data lte 4g carrier", Section.MOBILE),
    Triple("Dock apps", "pin unpin order recent", Section.CONTROLS),
    Triple("Open the dashboard when the car starts", "start boot ignition", Section.CONTROLS),
    Triple("Resume music", "start spotify youtube", Section.CONTROLS),
    Triple("Car on the dashboard", "3d photos model", Section.CAR),
    Triple("Car Models", "3d model download corolla civic honda vehicle catalog", Section.CAR),
    Triple("Paint colour", "color white black", Section.CAR),
    Triple("Car views", "angle camera zoom rotate tilt reset", Section.CAR),
    Triple("Floor colour", "color ground stage background custom", Section.CAR),
    Triple("Car photos", "front picture image", Section.CAR),
    Triple("Tank level", "fuel gas range", Section.FUEL),
    Triple("Tank size", "fuel litres", Section.FUEL),
    Triple("Fuel economy", "km/l average consumption trip", Section.FUEL),
    Triple("Headlight indicator", "lamps lights night ill", Section.LIGHTS),
    Triple("Appearance", "theme dark light night day auto", Section.DISPLAY),
    Triple("Speed unit", "km/h mph", Section.DISPLAY),
    Triple("Temperature unit", "celsius fahrenheit", Section.DISPLAY),
    Triple("Time format", "clock 12 24 hour show hide", Section.DISPLAY),
    Triple("Date format", "day month show hide", Section.DISPLAY),
    Triple("Performance", "low slow animations", Section.DISPLAY),
    Triple("Trip log", "drives history distance", Section.TRIPS),
    Triple("Navigation app", "maps waze ask", Section.NAVIGATION),
    Triple("Google API key", "maps places routes search", Section.NAVIGATION),
    Triple("Search and routes", "google free photon osrm", Section.NAVIGATION),
    Triple("Chase view", "camera behind car driving 3d", Section.NAVIGATION),
    Triple("Lane lines", "dashes driving car view chase", Section.NAVIGATION),
    Triple("Route path", "blue band line driving car view chase", Section.NAVIGATION),
    Triple("Car steering", "wheels turn lean curves driving car view chase", Section.NAVIGATION),
    Triple("Home and work", "address saved places pin", Section.NAVIGATION),
    Triple("Offer to continue the trip", "resume route", Section.NAVIGATION),
    Triple("Offline maps", "download area", Section.NAVIGATION),
    Triple("Show frame rate", "fps stutter smooth lag performance diagnostics", Section.DEVELOPER),
    Triple("Developer mode", "developer options demo simulated obd data source", Section.DEVELOPER),
    Triple("Headlights test", "lamps lights on off force simulate", Section.DEVELOPER),
    Triple("OBD adapter", "elm327 bluetooth", Section.SERVICE),
    Triple("Trouble codes", "check engine light dtc", Section.SERVICE),
    Triple("Live data", "rpm coolant voltage", Section.SERVICE),
    Triple("Maintenance", "oil service odometer", Section.SERVICE),
    Triple("Updates", "version check", Section.SOFTWARE),
    Triple("Licenses & credits", "about open source attribution 3d models openstreetmap", Section.SOFTWARE),
    Triple("Free software", "gpl license licence source code github copyright", Section.SOFTWARE),
    Triple("Permissions", "notification location calls default home", Section.SOFTWARE),
)

/** Index entries matching [query] (title or other words, any order of words). */
internal fun searchSettings(query: String, developer: Boolean = false): List<Triple<String, String, Section>> {
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    return SETTINGS_INDEX.filter { (title, more, section) ->
        if (section == Section.DEVELOPER && !developer) return@filter false
        val hay = "$title $more ${section.label}".lowercase()
        words.all { it in hay }
    }
}

@Composable
fun SettingsScreen(state: HomeUiState, actions: HomeActions, onClose: () -> Unit, modifier: Modifier = Modifier, initial: Section = Section.DISPLAY) {
    var section by rememberSaveable(initial) { mutableStateOf(initial) }
    val developer = state.settings.developerMode
    // Developer mode turned off on its own page: leave it.
    LaunchedEffect(developer) { if (!developer && section == Section.DEVELOPER) section = Section.SOFTWARE }
    // Developer mode: taps on the profile in the header, counted like Android's build number ([DeveloperTaps]).
    val context = androidx.compose.ui.platform.LocalContext.current
    val devTaps = remember { object { var count = 0; var lastMs = 0L; var toast: android.widget.Toast? = null } }
    val onProfileTap = {
        val now = android.os.SystemClock.uptimeMillis()
        devTaps.count = DeveloperTaps.next(devTaps.count, devTaps.lastMs, now); devTaps.lastMs = now
        DeveloperTaps.message(devTaps.count, developer)?.let { text ->
            devTaps.toast?.cancel()
            devTaps.toast = android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).also { it.show() }
        }
        if (!developer && devTaps.count >= DeveloperTaps.TAPS) { actions.setDeveloperMode(true); devTaps.count = 0 }
    }
    // The header's search field: while it has text, the page shows the matching settings.
    var query by rememberSaveable { mutableStateOf("") }
    // The search is active while its field is focused (keyboard up) or has text: the field then spans the header.
    var focused by remember { mutableStateOf(false) }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var fieldBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var boundsOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val open = { s: Section -> section = s; query = "" }
    // Swipe it down by the handle on top to close it.
    val swipe = com.nexusui.launcher.ui.components.rememberSwipeToClose(onClose)
    // Covers the whole map side, edge to edge, in one solid colour (Tesla's Settings window): the header is set off
    // from the menu and page only by a thin line.
    Column(
        swipe.modifier.then(modifier).background(T.colors.sheet).blockTouches()
            // Searching: a touch anywhere else in Settings puts the keyboard away (and ends the search when nothing
            // is typed). Seen before the touch reaches anything, without taking it, so a tapped result still opens.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    if (focused && !fieldBounds.contains(down.position + boundsOrigin)) { focusManager.clearFocus(); keyboard?.hide() }
                }
            }
            .onGloballyPositioned { boundsOrigin = it.positionInRoot() },
    ) {
    swipe.Handle(T.colors.muted.copy(alpha = 0.5f))
    SettingsHeader(
        state, section, query, onQuery = { query = it }, onOpen = { s -> if (s == Section.PROFILE) onProfileTap(); open(s) },
        active = focused || query.isNotEmpty(), onFocus = { focused = it }, focus = focus, onFieldBounds = { fieldBounds = it },
    )
    Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(1.dp).background(T.colors.divider))
    // Tesla's menu: icon and name, on the same colour as the page beside it; the open one gets a soft highlight.
    Row(Modifier.weight(1f)) {
        Column(
            Modifier.width(MENU_W).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Section.entries.filter { it.inMenu && (it != Section.DEVELOPER || developer) }.forEach { s ->
                val sel = s == section && query.isBlank()
                val ink = if (sel) T.colors.text else if (T.colors.isDark) com.nexusui.launcher.ui.theme.Tesla.N60 else com.nexusui.launcher.ui.theme.Tesla.N20
                Row(
                    Modifier.fillMaxWidth().height(44.dp).clip(TShapes.card)
                        .background(if (sel) T.colors.card else androidx.compose.ui.graphics.Color.Transparent)
                        .pressable(pressedScale = 0.97f) { open(s) }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(s.icon, null, tint = ink, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(s.label, style = TType.title, color = ink, maxLines = 1)
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().padding(start = 24.dp, end = 12.dp, top = 12.dp)) {
            Text(if (query.isNotBlank()) "Search" else section.label, style = TType.title, color = T.colors.text, modifier = Modifier.padding(bottom = 4.dp))
            // The keyboard (Home / Work addresses) shrinks the list instead of covering it; the focused field stays in view.
            Column(
                Modifier.weight(1f).then(Modifier.avoidKeyboard()).verticalScroll(rememberScrollState()).padding(end = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (query.isNotBlank()) SearchResults(query, developer, open)
                else when (section) {
                    Section.PROFILE -> ProfileSection(state, actions)
                    Section.WIFI -> com.nexusui.launcher.ui.home.WifiPage(state, actions)
                    Section.BLUETOOTH -> com.nexusui.launcher.ui.home.BluetoothPage(state, actions)
                    Section.MOBILE -> com.nexusui.launcher.ui.home.CellPage(state, actions)
                    Section.CONTROLS -> { HomeScreenSection(state, actions); Divider(); StartupSettings(state, actions) }
                    Section.CAR -> CarLookSection(state, actions)
                    Section.FUEL -> FuelSection(state, actions)
                    Section.LIGHTS -> HeadlightSetup(state, actions)
                    Section.DISPLAY -> DisplaySection(state, actions)
                    Section.TRIPS -> TripLogSettings(state, actions)
                    Section.NAVIGATION -> NavigationSection(state, actions)
                    Section.SERVICE -> ServiceSection(state, actions)
                    Section.DEVELOPER -> DeveloperSection(state, actions)
                    Section.SOFTWARE -> { AboutSection(state, actions); Divider(); SmallTitle("Permissions"); PermissionsSettings(state, actions) }
                }
            }
        }
    }
    }
}

@Composable
internal fun SettingRow(title: String, subtitle: String? = null, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = TType.body, color = T.colors.text)
            if (subtitle != null) Text(subtitle, style = TType.label, color = T.colors.muted)
        }
        trailing()
    }
}

@Composable
internal fun SmallTitle(text: String) {
    Text(text, style = TType.title, color = T.colors.text, modifier = Modifier.padding(top = 16.dp, bottom = 2.dp))
}

@Composable
internal fun Divider() { Box(Modifier.fillMaxWidth().height(1.dp).background(T.colors.divider)) }

/** Explains the Performance setting and what Auto picked for this head unit. */
private fun performanceNote(state: HomeUiState): String {
    val spec = state.deviceSpec?.label()?.let { " ($it)" } ?: ""
    val now = if (state.lowPerf) "Low-performance mode is on$spec" else "Full animations$spec"
    return "Low: fewer animations, slower engine readouts and a flat map, for slow head units. $now."
}

@Composable
private fun DisplaySection(state: HomeUiState, a: HomeActions) {
    val s = state.settings
    SettingRow("Appearance", "Auto switches at sunrise and sunset") {
        Segmented(listOf(ThemeMode.AUTO to "Auto", ThemeMode.DARK to "Dark", ThemeMode.LIGHT to "Light"), s.themeMode, a::setTheme)
    }
    Divider()
    SettingRow("Speed") { Segmented(listOf(SpeedUnit.KMH to "km/h", SpeedUnit.MPH to "mph"), s.speedUnit, a::setSpeedUnit) }
    SettingRow("Temperature") { Segmented(listOf(TempUnit.C to "°C", TempUnit.F to "°F"), s.tempUnit, a::setTempUnit) }
    Divider()
    // The status bar's clock and date: each can be hidden, and has its own format.
    SettingRow("Time", "Shown in the status bar") { com.nexusui.launcher.ui.components.TSwitch(s.showTime, a::setShowTime) }
    if (s.showTime) SettingRow("Time format", "Auto follows Android") {
        Segmented(
            listOf(com.nexusui.launcher.data.TimeFormat.SYSTEM to "Auto", com.nexusui.launcher.data.TimeFormat.H12 to "1:30 PM", com.nexusui.launcher.data.TimeFormat.H24 to "13:30"),
            s.timeFormat, a::setTimeFormat, segmentWidth = 84.dp,
        )
    }
    SettingRow("Date", "Shown in the status bar") { com.nexusui.launcher.ui.components.TSwitch(s.showDate, a::setShowDate) }
    // The three dates are wide: their choice goes under the title rather than beside it.
    if (s.showDate) Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text("Date format", style = TType.body, color = T.colors.text)
        Spacer(Modifier.height(8.dp))
        Segmented(
            com.nexusui.launcher.data.DateFormat.entries.map { f -> f to state.now.format(java.time.format.DateTimeFormatter.ofPattern(f.pattern, java.util.Locale.getDefault())) },
            s.dateFormat, a::setDateFormat, segmentWidth = 120.dp,
        )
    }
    Divider()
    SettingRow("Performance", performanceNote(state)) {
        Segmented(
            listOf(com.nexusui.launcher.data.PerfMode.AUTO to "Auto", com.nexusui.launcher.data.PerfMode.ON to "Low", com.nexusui.launcher.data.PerfMode.OFF to "Full"),
            s.perfMode, a::setPerfMode,
        )
    }
}

private val MENU_W = 196.dp

/**
 * Tesla's Settings header: the search field over the menu; on the right the profile (avatar and name, opens
 * Profile) and the Wi-Fi, Bluetooth and mobile signal icons (each opens its page, highlighted while open). No close
 * button: swipe the window down by its handle (or tap the car panel).
 */
@Composable
private fun SettingsHeader(
    state: HomeUiState, section: Section, query: String, onQuery: (String) -> Unit, onOpen: (Section) -> Unit,
    /** The field is being typed in (or has text): it spans the whole header and the icons step aside. */
    active: Boolean, onFocus: (Boolean) -> Unit, focus: androidx.compose.ui.focus.FocusRequester,
    onFieldBounds: (androidx.compose.ui.geometry.Rect) -> Unit,
) {
    val searching = query.isNotBlank()
    Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 12.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        // Tesla's search: a plain magnifier and "Search Settings" on the panel itself, no box behind it.
        Row(
            Modifier.then(if (active) Modifier.weight(1f) else Modifier.width(MENU_W - 24.dp)).height(40.dp)
                .onGloballyPositioned { onFieldBounds(it.boundsInRoot()) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(com.nexusui.launcher.ui.components.TIcons.Search, null, tint = T.colors.muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Search Settings", style = TType.body, color = T.colors.muted, maxLines = 1)
                BasicTextField(
                    query, onQuery, singleLine = true, textStyle = TType.body.copy(color = T.colors.text),
                    cursorBrush = SolidColor(T.colors.accent),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { onFocus(it.isFocused) },
                )
            }
            // Typed something: a small ✕ in the field clears it (and ends the search once the keyboard is away).
            if (query.isNotEmpty()) Box(
                Modifier.size(32.dp).pressable { onQuery("") }, contentAlignment = Alignment.Center,
            ) { Icon(com.nexusui.launcher.ui.components.TIcons.Close, "Clear search", tint = T.colors.muted, modifier = Modifier.size(14.dp)) }
        }
        if (active) return@Row
        Spacer(Modifier.weight(1f))
        // profile
        val name = com.nexusui.launcher.ui.home.Profile.displayName(state.settings)
        val profileSel = section == Section.PROFILE && !searching
        Row(
            Modifier.height(40.dp).clip(TShapes.card).background(if (profileSel) T.colors.card else androidx.compose.ui.graphics.Color.Transparent)
                .pressable { onOpen(Section.PROFILE) }.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.nexusui.launcher.ui.home.ProfileAvatar(state.settings, 26.dp)
            if (name != null) {
                Spacer(Modifier.width(8.dp))
                Text(name, style = TType.button, color = T.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.sizeIn(maxWidth = 140.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        // connections: their state at a glance, a tap for the page
        val w = state.wifi
        val wifiIcon = when {
            !w.enabled -> com.nexusui.launcher.ui.components.TIcons.WifiOff
            !w.connected -> com.nexusui.launcher.ui.components.TIcons.wifi(0)
            else -> com.nexusui.launcher.ui.components.TIcons.wifi(w.level.coerceIn(1, 4).let { if (it >= 3) 3 else it })
        }
        HeaderIcon(wifiIcon, "Wi-Fi", section == Section.WIFI && !searching) { onOpen(Section.WIFI) }
        HeaderIcon(
            if (state.bluetooth == com.nexusui.launcher.system.BtStatus.OFF) com.nexusui.launcher.ui.components.TIcons.BluetoothOff else com.nexusui.launcher.ui.components.TIcons.Bluetooth,
            "Bluetooth", section == Section.BLUETOOTH && !searching,
        ) { onOpen(Section.BLUETOOTH) }
        // The signal: dim bars, with as many solid as the signal has (none without a SIM), like the status bar.
        val level = state.cell?.level ?: 0
        HeaderIcon(com.nexusui.launcher.ui.components.TIcons.signalBars(level, true), "Mobile network", section == Section.MOBILE && !searching,
            under = com.nexusui.launcher.ui.components.TIcons.signalBars(level, false)) { onOpen(Section.MOBILE) }
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, desc: String, selected: Boolean, under: ImageVector? = null, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(TShapes.card).background(if (selected) T.colors.card else androidx.compose.ui.graphics.Color.Transparent).pressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (under != null) Icon(under, null, tint = T.colors.muted, modifier = Modifier.size(22.dp))
        Icon(icon, desc, tint = if (selected) T.colors.accent else T.colors.text, modifier = Modifier.size(22.dp))
    }
}

/** Settings matching the header's search field; tap one to open its page. */
@Composable
private fun SearchResults(query: String, developer: Boolean, onOpen: (Section) -> Unit) {
    val results = remember(query, developer) { searchSettings(query, developer) }
    if (results.isEmpty()) Text("No setting matches \"${query.trim()}\".", style = TType.body, color = T.colors.secondary)
    results.forEach { (title, _, s) ->
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(TShapes.card).pressable { onOpen(s) }.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(s.icon, null, tint = T.colors.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = TType.body, color = T.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.label, style = TType.label, color = T.colors.muted)
            }
            Icon(com.nexusui.launcher.ui.components.TIcons.ChevronRight, null, tint = T.colors.muted, modifier = Modifier.size(18.dp))
        }
    }
}

/** Settings → Car: the car on the dashboard (3D model or photos) and its paint. */
@Composable
private fun CarLookSection(state: HomeUiState, a: HomeActions) {
    val s = state.settings
    val ctx = LocalContext.current
    val preview = androidx.compose.ui.platform.LocalInspectionMode.current
    val can3d = preview || remember(s.car3d) { com.nexusui.launcher.ui.home.Car3d.available(ctx) }
    val crashed = !preview && remember(s.car3d) { com.nexusui.launcher.ui.home.Car3d.crashed(ctx) }
    // Pictures rendered ahead of time instead of the 3D car: low-performance mode, no OpenGL ES 3, or 3D turned off.
    // The car and paint can be chosen; the custom colour, floor colour and views need the 3D car.
    val pictures = !preview && (state.lowPerf || !s.car3d || !can3d)
    SettingRow(
        "Car on the dashboard",
        when {
            can3d && state.lowPerf -> "Shown as pictures on this head unit (low-performance mode), which keeps it light. Choose the car and paint below. " +
                "Turning the car and the custom colour, floor and views need the 3D car (Settings → Display → Performance → Full)"
            can3d && s.car3d -> "A raised 3/4 view in split view, lower and more front-on in full screen. In full screen, drag the car to look around it"
            can3d -> "Shown as pictures. Choose 3D to turn and adjust the car"
            crashed -> "The 3D car stopped the app last time, so pictures are shown. Choose 3D to try again"
            else -> "This head unit's graphics can't draw the 3D car (needs OpenGL ES 3), so pictures are shown"
        },
    ) {
        if (!state.lowPerf && (can3d || crashed)) Segmented(listOf(true to "3D", false to "Pictures"), s.car3d, a::setCar3d)
    }
    run {
        CarModelList(state, a, pictures)
        SettingRow("Paint colour", if (s.carPaintCustom != null && !pictures) "Custom (metallic)" else s.carPaint.label) {}
        PaintPicker(s.carPaint, s.carPaintCustom.takeIf { !pictures }, a::setCarPaint, a::setCarPaintCustom, allowCustom = !pictures)
    }
    if (!pictures) {
        SettingRow("Floor colour", "The floor under the car; Default is the studio floor") {}
        FloorColorPicker(s.floorColor, a::setFloorColor)
        // Each view's own angle: long-press the car on the dashboard to adjust it.
        val custom = s.carAngles != com.nexusui.launcher.ui.home.CarFraming.CarAngles.DEFAULT
        SettingRow("Car views", "Long-press the car to turn, tilt and zoom the split view, full screen or driving view") {
            if (custom) com.nexusui.launcher.ui.components.PillButton("Reset all") { a.setCarAngles(com.nexusui.launcher.ui.home.CarFraming.CarAngles.DEFAULT) }
        }
    }
    val shownCar = if (pictures) (listOf(com.nexusui.launcher.car.CarCatalog.BUILT_IN) + state.carModels.available.orEmpty() + state.carModels.installed)
        .firstOrNull { it.id == s.carModel && (it.builtIn || it.id in state.carModels.pictures) } ?: com.nexusui.launcher.car.CarCatalog.BUILT_IN
    else com.nexusui.launcher.car.CarCatalog.shown(s.carModel, state.carModels.installed)
    Text("3D model: " + shownCar.credits, style = TType.label, color = T.colors.muted, modifier = Modifier.padding(top = 8.dp))
}

/**
 * Paint presets as swatches, and Custom (the colour wheel, a metallic finish); the chosen one has a ring.
 * [custom]: the custom colour in use, if any.
 */
@Composable
private fun PaintPicker(
    selected: com.nexusui.launcher.data.CarPaint, custom: Int?,
    onSelect: (com.nexusui.launcher.data.CarPaint) -> Unit, onCustom: (Int) -> Unit,
    /** False where the car shows as pictures: they come in the presets only. */
    allowCustom: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        com.nexusui.launcher.data.CarPaint.entries.forEach { p ->
            val sel = p == selected && custom == null
            Box(
                Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .then(if (sel) Modifier.border(2.dp, T.colors.text, androidx.compose.foundation.shape.CircleShape) else Modifier)
                    .pressable(pressedScale = 0.92f) { open = false; onSelect(p) }.padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.CircleShape)
                        .background(androidx.compose.ui.graphics.Color(0xFF000000 or p.rgb))
                        .border(1.dp, T.colors.divider, androidx.compose.foundation.shape.CircleShape),
                )
            }
        }
        if (allowCustom) CustomSwatch(custom, custom != null || open) { open = !open }
    }
    // The wheel starts from the current colour (the custom one, else the preset's).
    if (open) ColorWheel(custom ?: (0xFF000000 or selected.rgb).toInt(), onCustom, Modifier.padding(top = 12.dp), "A metallic finish, like the Silver and Blue paints")
}

@Composable
private fun HomeScreenSection(state: HomeUiState, a: HomeActions) {
    SmallTitle("Dock apps")
    val pinned = state.settings.pinnedApps.mapNotNull { k -> state.apps.firstOrNull { it.key == k } }
    Text(
        "Long-press an app in the dock or the app drawer to pin or unpin it. Up to ${com.nexusui.launcher.ui.home.MAX_DOCK_APPS} pinned apps are shown, " +
            "then the ${com.nexusui.launcher.ui.home.MAX_RECENT_APPS} you used last when there's room.",
        style = TType.label, color = T.colors.muted,
    )
    Spacer(Modifier.height(8.dp))
    if (pinned.isEmpty()) Text("No apps pinned yet", style = TType.body, color = T.colors.secondary)
    pinned.forEachIndexed { i, app ->
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            com.nexusui.launcher.ui.components.AppIcon(app, Modifier.size(36.dp))
            Spacer(Modifier.width(12.dp))
            Text(app.label, style = TType.body, color = T.colors.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButtonT(Icons.Rounded.Close, "Unpin", size = 36.dp, iconSize = 18.dp, tint = T.colors.secondary) { a.togglePin(app) }
            PillButton("↑", height = 32.dp, onClick = { a.movePin(app.key, -1) }, modifier = Modifier.padding(horizontal = 2.dp).alphaIf(i > 0))
            PillButton("↓", height = 32.dp, onClick = { a.movePin(app.key, 1) }, modifier = Modifier.alphaIf(i < pinned.size - 1))
        }
    }
}

private fun Modifier.alphaIf(visible: Boolean) = this.alpha(if (visible) 1f else 0.25f)

@Composable
private fun NavigationSection(state: HomeUiState, a: HomeActions) {
    val s = state.settings
    SettingRow("Navigation app", "Used by Navigate, Home and Work") {
        Segmented(listOf(NavApp.MAPS to "Maps", NavApp.WAZE to "Waze", NavApp.ASK to "Ask"), s.navApp, a::setNavApp)
    }
    Divider()
    SettingRow(
        "Google API key",
        if (state.hasGoogleKey) "Saved on this head unit only (ends in …${s.googleKey.takeLast(4)}). Clear the field and save to remove it."
        else "Optional. With your own key, search, routes and traffic come from Google. Without one, the free services are used. " +
            "Enable Places API (New), Routes API and Geocoding API on the key in Google Cloud.",
    ) {
        com.nexusui.launcher.ui.settings.SmallField(s.googleKey, "Paste your key", number = false, width = 280) { a.setGoogleKey(it) }
    }
    if (state.hasGoogleKey) {
        SettingRow(
            "Search and routes",
            if (s.mapEngine == com.nexusui.launcher.data.MapEngine.GOOGLE) "Google: search, routes with traffic, voice guidance in Google Maps or Waze"
            else "Free: Photon search and OSRM routes, voice guidance by the launcher",
        ) {
            Segmented(listOf(com.nexusui.launcher.data.MapEngine.GOOGLE to "Google", com.nexusui.launcher.data.MapEngine.OPENFREEMAP to "Free"), s.mapEngine, a::setMapEngine)
        }
    }
    Divider()
    SmallTitle("Car view while driving")
    SettingRow("Chase view", "The camera moves behind the car while driving. Off: the car stays in its parked view, wheels turning") {
        com.nexusui.launcher.ui.components.TSwitch(s.driveChase, a::setDriveChase)
    }
    // The lane lines and the route path only show in the chase view.
    if (s.driveChase) {
        SettingRow("Lane lines", "Dashes either side of the car (white at night, grey by day); they follow the route while navigating") {
            com.nexusui.launcher.ui.components.TSwitch(s.driveLanes, a::setDriveLanes)
        }
        SettingRow("Route path", "The blue band along the route ahead while navigating") {
            com.nexusui.launcher.ui.components.TSwitch(s.drivePath, a::setDrivePath)
        }
        SettingRow("Car steering", "While navigating, the front wheels steer and the car leans into the route's curves") {
            com.nexusui.launcher.ui.components.TSwitch(s.driveSteer, a::setDriveSteer)
        }
    }
    Divider()
    SmallTitle("Saved places")
    AddressField("Home", s.homeAddress, s.homePos != null, a::setHome) { a.pickOnMap(com.nexusui.launcher.data.SavedSpot.HOME) }
    AddressField("Work", s.workAddress, s.workPos != null, a::setWork) { a.pickOnMap(com.nexusui.launcher.data.SavedSpot.WORK) }
    Text(
        "Type an address, or tap the pin and long-press the exact spot on the map. A pinned spot is used for directions; typing a new address replaces it.",
        style = TType.label, color = T.colors.muted, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
    )
    Divider()
    SettingRow("Offer to continue the trip", "If the car was switched off before arriving, the map asks whether to continue when it starts again") {
        com.nexusui.launcher.ui.components.TSwitch(s.offerTrip, a::setOfferTrip)
    }
    Divider()
    OfflineMapsSettings(state, a)
    Text(
        "While Google Maps or Waze is navigating, the next turn appears on the dashboard map. Requires notification access.",
        style = TType.label, color = T.colors.muted, modifier = Modifier.padding(top = 8.dp),
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AddressField(label: String, value: String, pinned: Boolean, onSave: (String) -> Unit, onPickOnMap: () -> Unit) {
    var text by remember(value) { mutableStateOf(value) }
    LaunchedEffect(text) { if (text != value) { kotlinx.coroutines.delay(800); onSave(text) } }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    // Once the keyboard is up, scroll this row into the space left above it.
    val bring = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val keyboardUp = androidx.compose.foundation.layout.WindowInsets.isImeVisible
    LaunchedEffect(focused, keyboardUp) { if (focused && keyboardUp) { kotlinx.coroutines.delay(150); bring.bringIntoView() } }
    Row(
        Modifier.fillMaxWidth().bringIntoViewRequester(bring).onFocusChanged { focused = it.hasFocus }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = TType.body, color = T.colors.text, modifier = Modifier.width(64.dp))
        Box(Modifier.weight(1f).height(42.dp).clip(TShapes.inner).background(T.colors.card).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (text.isEmpty()) Text("Address or place name", style = TType.body, color = T.colors.muted)
            BasicTextField(
                text, { text = it }, singleLine = true, textStyle = TType.body.copy(color = T.colors.text),
                cursorBrush = SolidColor(T.colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSave(text); keyboard?.hide(); focus.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.width(8.dp))
        // Pin on map; filled with the accent colour while a pinned spot is saved.
        IconButtonT(
            if (pinned) Icons.Rounded.LocationOn else Icons.Outlined.LocationOnOutline,
            if (pinned) "$label is pinned on the map: pin again" else "Pin $label on the map",
            size = 42.dp, iconSize = 20.dp, tint = if (pinned) T.colors.accent else T.colors.secondary,
        ) { keyboard?.hide(); focus.clearFocus(); onPickOnMap() }
    }
}

@Composable
private fun PermissionsSettings(state: HomeUiState, a: HomeActions) {
    SettingRow("Default home app", if (state.isDefaultLauncher) "This launcher opens when you press Home" else "Not set — press Home and choose NexusUI → Always") {
        if (!state.isDefaultLauncher) PillButton("Set", kind = com.nexusui.launcher.ui.components.ButtonKind.PRIMARY, onClick = a::setDefaultLauncher) else Text("On", style = TType.button, color = T.colors.muted)
    }
    Divider()
    SettingRow("Notification access", "Needed for the music card and Maps/Waze turn-by-turn") {
        if (!state.notificationAccess) PillButton("Allow", kind = com.nexusui.launcher.ui.components.ButtonKind.PRIMARY, onClick = a::requestNotificationAccess) else Text("On", style = TType.button, color = T.colors.muted)
    }
    Divider()
    SettingRow("Location", "Map position and automatic day/night") {
        if (!state.locationPermission) PillButton("Allow", onClick = a::requestLocation) else Text("On", style = TType.button, color = T.colors.muted)
    }
    Divider()
    SettingRow("Return to dashboard", "Come back to the dashboard after Start opens Google Maps, and when the car starts (Android calls this \"Display over other apps\")") {
        if (!state.returnPermission) PillButton("Allow", onClick = a::requestReturnPermission) else Text("On", style = TType.button, color = T.colors.muted)
    }
    Divider()
    SettingRow("Phone calls", "Answer and end Bluetooth calls from the dashboard") {
        if (!state.callPermission) PillButton("Allow", onClick = a::requestCallPermission) else Text("On", style = TType.button, color = T.colors.muted)
    }
    Text(
        "Calls are read from the head unit's phone app notification when it has Answer / Hang up buttons, otherwise from Android's call system. " +
            "Last call notification came from: ${state.callSource ?: "none yet"}.",
        style = TType.label, color = T.colors.muted, modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun AboutSection(state: HomeUiState, a: HomeActions) {
    val u = state.update
    val status = when (u) {
        is com.nexusui.launcher.update.UpdateState.Checking -> "Checking for updates…"
        is com.nexusui.launcher.update.UpdateState.UpToDate -> "You have the latest version"
        is com.nexusui.launcher.update.UpdateState.Available -> "Version ${u.version.versionName} is available"
        is com.nexusui.launcher.update.UpdateState.Downloading -> "Downloading ${(u.progress * 100).toInt()}%"
        is com.nexusui.launcher.update.UpdateState.Installing -> "Installing…"
        is com.nexusui.launcher.update.UpdateState.Failed -> u.message
        else -> "Checks GitHub for new versions every 6 hours"
    }
    SettingRow("NexusUI ${BuildConfig.VERSION_NAME}", status) {
        if (u is com.nexusui.launcher.update.UpdateState.Available) PillButton("Update", kind = com.nexusui.launcher.ui.components.ButtonKind.PRIMARY, onClick = a::startUpdate)
        else PillButton("Check for updates", onClick = a::checkForUpdates)
    }
    Divider()
    // NexusUI's own licence: free software under the GPL, with its author and where the source is.
    SettingRow(
        "Free software",
        "© 2026 iamfercatapang. NexusUI is licensed under the GNU GPL v3: its source code is at github.com/iamfercatapang/NexusUI, " +
            "and changed versions must stay open source under the same licence.",
    ) {}
    Divider()
    // The credits the licences require (CC BY 4.0 car models, OpenStreetMap, SIL OFL), one tap away.
    var credits by rememberSaveable { mutableStateOf(false) }
    SettingRow("Licenses & credits", "Map data, typeface and 3D car models used in the app") {
        PillButton(if (credits) "Hide" else "View", onClick = { credits = !credits })
    }
    if (credits) {
        val lines = listOf(
            "Map data © OpenStreetMap contributors, tiles by OpenFreeMap / OpenMapTiles. Free search by Photon (komoot), routes by OSRM on FOSSGIS servers.",
            "Inter typeface © The Inter Project Authors (SIL OFL 1.1).",
            "3D car: \"Tesla Model 3 (Realistic Graphics)\" by ChoochooLi (Sketchfab), CC BY 4.0, simplified and recoloured, lamps and wheels made separate parts. Rendered with Filament (Apache 2.0).",
        ) + state.carModels.installed.map { "Downloaded 3D car, ${it.name}: ${it.credits}" } +
            "Design language inspired by minimalist in-car displays; not affiliated with any car maker."
        lines.forEach { Text(it, style = TType.label, color = T.colors.muted, modifier = Modifier.padding(vertical = 4.dp)) }
    }
}
