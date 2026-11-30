package app.voxa.prototype

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

const val SAMPLE_TASK = "Open Clock, then tap Stopwatch"

@Composable
private fun rememberConnections(): ConnectionsStore {
    val context = LocalContext.current
    return remember { ConnectionsStore(context.getSharedPreferences("voxa_demo_preferences", Context.MODE_PRIVATE)) }
}

@Composable
private fun AppIconBadge(pkg: String, label: String, size: Dp = 38.dp) {
    val pm = LocalContext.current.packageManager
    val icon: ImageBitmap? = remember(pkg) {
        runCatching { pm.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
    }
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(Vx.Well)
        ) {
            Icon(Icons.Rounded.Apps, contentDescription = null, tint = Vx.Tide, modifier = Modifier.size(20.dp))
        }
    }
}

/** Connect apps and a browser, and see/turn on screen control. Everything is opt-in and per app. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectionsScreen(controlOn: Boolean, overlayAllowed: Boolean, openControl: () -> Unit, openOverlay: () -> Unit, onBack: () -> Unit, onStored: () -> Unit) {
    val context = LocalContext.current
    val store = rememberConnections()
    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refreshTick++ }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val apps = remember(refreshTick) { ConnectionsStore.launchable(context.packageManager, context.packageName) }
    val browsers = remember(refreshTick) { ConnectionsStore.browsers(context.packageManager) }
    var allowed by remember { mutableStateOf(store.allowed) }
    var browser by remember { mutableStateOf(store.browser) }
    var appQuery by remember { mutableStateOf("") }
    val filteredApps = remember(apps, appQuery) {
        val q = appQuery.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, true) || it.pkg.contains(q, true) }
    }

    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Vx.Foam) }
            Text("Connections", style = MaterialTheme.typography.headlineSmall, color = Vx.Foam, modifier = Modifier.semantics { heading() })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Ask Voxa to do something — “$SAMPLE_TASK” — and it carries it out in apps you connect here, asking before every step.",
                style = MaterialTheme.typography.bodyMedium, color = Vx.Mist, modifier = Modifier.padding(horizontal = 8.dp))
            FrostPanel {
                Text("Screen control", style = MaterialTheme.typography.titleMedium, color = Vx.Ink)
                Text(if (controlOn) "On" else "Off", style = MaterialTheme.typography.labelLarge, color = if (controlOn) Vx.Kelp else Vx.Coral)
                Spacer(Modifier.height(8.dp))
                WellBlock {
                    Text("What this allows", style = MaterialTheme.typography.labelLarge, color = Vx.Ink)
                    listOf(
                        "Voxa reads what’s on screen in connected apps, only while a task you started is running.",
                        "It taps, types and scrolls only after you press Allow for that step. Stop ends it at once.",
                        "It never types into password fields and won’t act in apps you haven’t connected.",
                        "Nothing it reads is stored or leaves this phone."
                    ).forEach { Text("· $it", style = MaterialTheme.typography.bodyMedium, color = Vx.InkSoft) }
                }
                Spacer(Modifier.height(10.dp))
                PrimaryAction(if (controlOn) "Manage in Accessibility settings" else "Turn on in Accessibility settings", Modifier.fillMaxWidth(), onClick = openControl)
                if (!controlOn) Text("Choose “Voxa screen control”, switch it on, then come back.", style = MaterialTheme.typography.labelSmall, color = Vx.InkSoft, modifier = Modifier.padding(top = 8.dp))
                if (!overlayAllowed) QuietAction("Also allow the Voxa panel over other apps", color = Vx.Tide, onClick = openOverlay)
            }
            FrostPanel {
                Text("Browser", style = MaterialTheme.typography.titleMedium, color = Vx.Ink)
                Text("Links and web searches open here. Choosing one also connects it.", style = MaterialTheme.typography.labelMedium, color = Vx.InkSoft)
                Spacer(Modifier.height(10.dp))
                if (browsers.isEmpty()) Text("No browser installed.", style = MaterialTheme.typography.bodyMedium, color = Vx.InkSoft)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    browsers.forEach { b ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppIconBadge(b.pkg, b.label, size = 24.dp)
                            ChoicePill(b.label, browser == b.pkg) { store.setBrowser(b.pkg); browser = b.pkg; allowed = store.allowed; onStored() }
                        }
                    }
                }
            }
            FrostPanel(padding = 8.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Detected apps (${apps.size})", style = MaterialTheme.typography.titleMedium, color = Vx.Ink)
                            Text("${allowed.count { a -> apps.any { it.pkg == a } }} connected. Voxa can only open and act in these.", style = MaterialTheme.typography.labelMedium, color = Vx.InkSoft)
                        }
                        QuietAction(
                            if (allowed.size >= apps.size && apps.isNotEmpty()) "Clear" else "Connect all",
                            color = Vx.Tide
                        ) {
                            val connectAll = !(allowed.size >= apps.size && apps.isNotEmpty())
                            apps.forEach { a -> store.setAllowed(a.pkg, connectAll) }
                            allowed = store.allowed
                            onStored()
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = appQuery,
                        onValueChange = { appQuery = it },
                        placeholder = { Text("Filter installed apps…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (filteredApps.isEmpty()) {
                    Text("No matching apps found.", style = MaterialTheme.typography.bodyMedium, color = Vx.InkSoft, modifier = Modifier.padding(12.dp))
                }
                filteredApps.forEach { app ->
                    val on = app.pkg in allowed
                    ListItem(
                        leadingContent = { AppIconBadge(app.pkg, app.label) },
                        headlineContent = { Text(app.label, color = Vx.Ink) },
                        supportingContent = { Text(app.pkg, style = MaterialTheme.typography.labelSmall, color = Vx.InkSoft, maxLines = 1) },
                        trailingContent = { Switch(checked = on, onCheckedChange = null) },
                        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        modifier = Modifier.toggleRow(on, app.label) { store.setAllowed(app.pkg, it); allowed = store.allowed; onStored() }
                    )
                }
            }
            Text("Android hides Voxa’s panel on some system screens, such as Settings, so tasks can’t run there.",
                style = MaterialTheme.typography.labelSmall, color = Vx.Mist, modifier = Modifier.padding(horizontal = 8.dp))
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun Modifier.toggleRow(on: Boolean, label: String, onChange: (Boolean) -> Unit) =
    toggleable(value = on, role = Role.Switch, onValueChange = onChange)
        .semantics { contentDescription = "$label, ${if (on) "connected" else "not connected"}" }

/** Shown before a task starts: the steps, and anything missing. Starting hands it to the overlay. */
@Composable
fun TaskSheet(
    command: String, controlOn: Boolean, overlayAllowed: Boolean, openControl: () -> Unit, openOverlay: () -> Unit,
    onConnections: () -> Unit, onStart: () -> Unit
) {
    val context = LocalContext.current
    val store = rememberConnections()
    val steps = remember(command) { AgentCommands.parse(command).orEmpty() }
    val apps = remember { ConnectionsStore.launchable(context.packageManager, context.packageName) }
    val needsControl = steps.any { it.needsControl }
    var permTick by remember { mutableIntStateOf(0) }
    val askPerms = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { permTick++ }
    val missingPerms = remember(permTick, steps) {
        steps.flatMap { it.permissions() }.distinct().filter { androidx.core.content.ContextCompat.checkSelfPermission(context, it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
    }
    val missingApps = steps.filterIsInstance<AgentStep.OpenApp>().mapNotNull { s ->
        val app = ConnectionsStore.resolve(apps, s.name)
        when { app == null -> "“${s.name}” isn’t installed"; app.pkg !in store.allowed -> "${app.label} isn’t connected"; else -> null }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 28.dp)) {
        Text("Do this for you?", style = MaterialTheme.typography.headlineSmall, color = Vx.Ink, modifier = Modifier.semantics { heading() })
        Text("“$command”", style = MaterialTheme.typography.bodyMedium, color = Vx.InkSoft)
        Spacer(Modifier.height(12.dp))
        WellBlock {
            steps.forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = Vx.Tide, modifier = Modifier.width(24.dp))
                    if (s is AgentStep.OpenApp) {
                        val resolved = ConnectionsStore.resolve(apps, s.name)
                        if (resolved != null) {
                            AppIconBadge(resolved.pkg, resolved.label, size = 22.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                    Text(s.describe, style = MaterialTheme.typography.bodyMedium, color = Vx.Ink)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Voxa shows each step on screen and waits for you to press Allow. Sending, calling and buying always ask “Yes, do it”.", style = MaterialTheme.typography.labelSmall, color = Vx.InkSoft)
        Spacer(Modifier.height(14.dp))
        val blockers = buildList {
            if (!overlayAllowed) add("The Voxa panel needs “Display over other apps”." to openOverlay)
            if (needsControl && !controlOn) add("Tapping and typing need Screen control turned on." to openControl)
            if (missingPerms.isNotEmpty()) add("Allow ${missingPerms.joinToString { permissionName(it) }} for this task." to { askPerms.launch(missingPerms.toTypedArray()) })
            missingApps.forEach { add("$it." to onConnections) }
        }
        blockers.forEach { (why, fix) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(why, style = MaterialTheme.typography.bodyMedium, color = Vx.Coral, modifier = Modifier.weight(1f))
                QuietAction("Fix", color = Vx.Tide, onClick = fix)
            }
        }
        Spacer(Modifier.height(8.dp))
        PrimaryAction("Start", Modifier.fillMaxWidth(), Icons.Rounded.TouchApp, enabled = overlayAllowed && blockers.isEmpty(), onClick = onStart)
    }
}
