package app.voxa.prototype

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat

private val SetupBg = Color(0xFF081424)
private val SetupInk = Color(0xFF101F33)
private val SetupMuted = Color(0xFF475E7A)
private val SetupLavender = Color(0xFF1274D0)
private val SetupCardBorder = Color(0x558FD9FF)
private val SetupPillDark = Color(0xFF0E2238)

class DeveloperPreviewActivity : ComponentActivity() {
    private var overlayAllowed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        setContent {
            var selected by remember { mutableStateOf("plan") }
            var selectedMinutes by remember { mutableStateOf(20) }
            MaterialTheme(colorScheme = lightColorScheme()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF081424), Color(0xFF0F2542), Color(0xFF0A182B))
                            )
                        )
                ) {
                    // Subtle crystal aqua caustic glow
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0x3858C8FF), Color(0x0058C8FF)),
                                center = Offset(size.width * 0.22f, size.height * 0.10f),
                                radius = size.width * 0.85f
                            ),
                            center = Offset(size.width * 0.22f, size.height * 0.10f),
                            radius = size.width * 0.85f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0x281D8AE6), Color(0x001D8AE6)),
                                center = Offset(size.width * 0.82f, size.height * 0.72f),
                                radius = size.width * 0.80f
                            ),
                            center = Offset(size.width * 0.82f, size.height * 0.72f),
                            radius = size.width * 0.80f
                        )
                    }

                    Column(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Top pill header matching reference
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                color = Color(0xE8FFFFFF),
                                shape = RoundedCornerShape(50),
                                shadowElevation = 2.dp,
                                modifier = Modifier.border(1.dp, SetupCardBorder, RoundedCornerShape(50))
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF8BE2FF), Color(0xFFB692FF), Color(0xFFF2B5E8))
                                                )
                                            )
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Voxa · Overlay Preview",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SetupInk
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xE8FFFFFF),
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(40.dp)
                                    .border(1.dp, SetupCardBorder, CircleShape)
                                    .clickable {
                                        startActivity(Intent(this@DeveloperPreviewActivity, LegacyActivity::class.java))
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = "Earlier prototype",
                                        tint = SetupLavender,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        Text(
                            buildAnnotatedString {
                                append(
                                    when (selected) {
                                        "timer" -> "Start a ${selectedMinutes}m\n"
                                        "plan" -> "Shape your\n"
                                        "answer" -> "Clear answers\n"
                                        else -> "Context help\n"
                                    }
                                )
                                withStyle(SpanStyle(color = Color(0xFF7FD6FF))) {
                                    append(
                                        when (selected) {
                                            "timer" -> "focus block"
                                            "plan" -> "morning plan"
                                            "answer" -> "on any screen"
                                            else -> "right where you look"
                                        }
                                    )
                                }
                                append("\nover your apps.")
                            },
                            fontSize = 27.sp,
                            lineHeight = 33.sp,
                            letterSpacing = (-0.5).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF3F8FF)
                        )

                        // Step 1: Permission frosted card
                        FrostedSetupCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PastelBadge(
                                    icon = if (overlayAllowed) Icons.Rounded.CheckCircle else Icons.Rounded.Layers,
                                    tint = SetupLavender,
                                    bg = Color(0x229C7EFF)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "1  Display over other apps",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SetupInk
                                    )
                                    Text(
                                        if (overlayAllowed) "Allowed on this device." else "Required before Voxa can float over apps.",
                                        fontSize = 13.sp,
                                        color = SetupMuted
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:$packageName")
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = SetupInk
                                )
                            ) {
                                Text(
                                    if (overlayAllowed) "Overlay permission settings" else "Allow overlay",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Task & duration selector
                        FrostedSetupCard {
                            Text(
                                "2  Choose your task",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SetupInk
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SamplePillChip(
                                    label = "Morning plan",
                                    icon = Icons.Rounded.AutoAwesome,
                                    selected = selected == "plan",
                                    onClick = { selected = "plan" },
                                    modifier = Modifier.weight(1f)
                                )
                                SamplePillChip(
                                    label = "Focus timer",
                                    icon = Icons.Rounded.Schedule,
                                    selected = selected == "timer",
                                    onClick = { selected = "timer" },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SamplePillChip("Quick answer", Icons.Rounded.AutoAwesome, selected == "answer", { selected = "answer" }, Modifier.weight(1f))
                                SamplePillChip("Screen cue", Icons.Rounded.Layers, selected == "cue", { selected = "cue" }, Modifier.weight(1f))
                            }
                            if (selected == "timer") {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(15, 20, 25, 45).forEach { mins ->
                                        val isChosen = selectedMinutes == mins
                                        Surface(
                                            onClick = { selectedMinutes = mins },
                                            shape = RoundedCornerShape(50),
                                            color = if (isChosen) SetupPillDark else Color(0xFFEAF3FC),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                                Text(
                                                    "${mins}m",
                                                    color = if (isChosen) Color.White else SetupInk,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Step 3: Simulated "Hey Voxa" trigger card
                        FrostedSetupCard {
                            Text(
                                "3  Simulated “Hey Voxa” trigger",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SetupInk
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Real wake-word detection is not active. These buttons simulate “Hey Voxa” using local mock events; no audio is recorded.",
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = SetupMuted
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = { launchDemo(selected, selectedMinutes, goHome = true) },
                                enabled = overlayAllowed,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SetupPillDark,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF6AD6FF), Color(0xFF1C8CEB), Color(0xFF0B56A8))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Mic, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text("Simulate “Hey Voxa” over Home", fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { launchDemo(selected, selectedMinutes, goHome = false) },
                                enabled = overlayAllowed,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = SetupInk
                                ),
                                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simulate “Hey Voxa” here (light background)", fontWeight = FontWeight.Medium)
                            }
                        }

                        Text(
                            "A single water droplet falls to an invisible surface, ripples, and swells into a pearlescent crystal orb with distinct listening, thinking, and speaking motion before handing off to the bottom capsule.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = SetupMuted
                        )
                        TextButton(
                            onClick = { startActivity(Intent(this@DeveloperPreviewActivity, LegacyActivity::class.java)) }
                        ) {
                            Text("View earlier full-screen prototype", color = SetupLavender, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        overlayAllowed = Settings.canDrawOverlays(this)
    }

    private fun launchDemo(task: String, durationMinutes: Int, goHome: Boolean) {
        if (!Settings.canDrawOverlays(this)) return
        val service = Intent(this, OverlayService::class.java)
            .putExtra(OverlayService.EXTRA_TASK, task)
        ContextCompat.startForegroundService(this, service)
        if (goHome) {
            val destination = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            startActivity(destination.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
private fun FrostedSetupCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        color = Color(0xE6FFFFFF),
        shape = shape,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SetupCardBorder, shape)
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
private fun PastelBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bg: Color
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SamplePillChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Surface(
        color = if (selected) Color(0xFFE3F1FF) else Color.White,
        shape = shape,
        modifier = modifier
            .heightIn(min = 46.dp)
            .clip(shape)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) SetupLavender else SetupCardBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = if (selected) SetupLavender else SetupMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = SetupInk,
                maxLines = 1
            )
        }
    }
}
