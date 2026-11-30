package app.voxa.prototype

import android.animation.ValueAnimator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Voxa "gallery" system, after recent.design: white page, near-black ink, grey 6% fills that turn
 * ink when selected, light cards with hairline borders, dark-glass round buttons, and one purple
 * "gem" accent kept for rewards. The water orb lives on dark media tiles, like imagery in a card.
 * Token names predate the light theme: Foam/Mist are now the page's primary/secondary text.
 */
object Vx {
    val Abyss = Color.White            // page
    val Deep = Color(0xFFFAFAFA)
    val Shoal = Color(0xFFF5F5F5)
    val Foam = Color(0xFF0B0B0B)       // primary text on the page
    val Mist = Color(0xFF666666)       // secondary text on the page, 5.7:1 on white
    val Ink = Color(0xFF0B0B0B)
    val InkSoft = Color(0xFF666666)    // secondary text on cards, 5.2:1 on Frost
    val OnInk = Color.White
    val Frost = Color(0xFFF5F5F5)      // card
    val FrostSolid = Color.White       // sheets
    val DockFrost = Color(0xFAFFFFFF)  // overlay panel, 98% so app text underneath never ghosts through
    val Well = Color(0x10000000)       // grey 6% fill: unselected pills, inner blocks
    val Fill = Color(0x10000000)
    val Rim = Color(0x17000000)        // hairline border, 9%
    val Hairline = Color(0x10000000)
    val Track = Color(0x14000000)
    val Tide = Color(0xFF0B0B0B)       // monochrome: actions are ink
    val TideBright = Color(0xFF666666)
    val Coral = Color(0xFFB3402F)
    val Kelp = Color(0xFF1C7A5A)
    val Gem = Color(0xFFAF6EFF)        // reward accent fill (oklch .68 .22 300)
    val GemInk = Color(0xFF7A31CA)     // reward accent text, 6.0:1 on white
    val Media = Color(0xFF0E0F12)      // dark tile the orb sits on
    val Glass = Color(0x72000000)      // dark-glass round button

    val Atmosphere: Brush = androidx.compose.ui.graphics.SolidColor(Abyss)
    val Panel = RoundedCornerShape(12.dp)
    val Block = RoundedCornerShape(8.dp)
    val Pill = RoundedCornerShape(50)
}

private val Sans = FontFamily.SansSerif // Roboto (Apache 2.0) ships with Android; the wordmark is bespoke art, not a font.

// Editorial scale: medium weights, slight negative tracking, small 13sp labels.
private val Tight = (-0.01).em
val VxType = Typography(
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.03).em),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.02).em),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = Tight),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = Tight),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = Tight),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = Tight),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = Tight),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = Tight)
)

@Composable
fun VoxaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(primary = Vx.Ink, onPrimary = Vx.OnInk, surface = Vx.FrostSolid, onSurface = Vx.Ink, background = Vx.Abyss, outline = Vx.Rim),
        typography = VxType,
        content = content
    )
}

fun motionEnabled() = ValueAnimator.areAnimatorsEnabled()

@Composable
fun VoxaWordmark(height: Dp, color: Color = Vx.Foam, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_voxa_wordmark),
        contentDescription = "Voxa",
        colorFilter = ColorFilter.tint(color),
        modifier = modifier.height(height).aspectRatio(640f / 200f)
    )
}

/** The original water orb (live AGSL/Canvas renderer). Static when system animations are off. */
@Composable
fun VoxaOrb(size: Dp, mode: OrbMotionMode, modifier: Modifier = Modifier, label: String? = null, onClick: (() -> Unit)? = null) {
    val base = modifier.size(size).clip(CircleShape)
    val m = if (onClick != null) base.clickable(role = Role.Button, onClickLabel = label, onClick = onClick).semantics { contentDescription = label ?: "Ask Voxa" } else base
    Box(m) {
        AndroidView(factory = { ActivationVisual(it).apply { startOrbOnly(mode) } }, update = { it.setMode(mode) }, modifier = Modifier.fillMaxSize())
    }
}

@Composable
fun FrostPanel(modifier: Modifier = Modifier, padding: Dp = 20.dp, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = Vx.Panel, color = Vx.Frost, border = BorderStroke(1.dp, Vx.Hairline), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun WellBlock(modifier: Modifier = Modifier, color: Color = Vx.Well, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(Vx.Block).background(color).padding(14.dp), content = content)
}

@Composable
fun PrimaryAction(label: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, shape = Vx.Pill,
        colors = ButtonDefaults.buttonColors(containerColor = Vx.Ink, contentColor = Vx.OnInk, disabledContainerColor = Vx.Well, disabledContentColor = Vx.InkSoft),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun QuietAction(label: String, modifier: Modifier = Modifier, color: Color = Vx.Ink, icon: ImageVector? = null, onClick: () -> Unit) {
    TextButton(onClick = onClick, shape = Vx.Pill, modifier = modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 14.dp)) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = color); Spacer(Modifier.width(6.dp)) }
        Text(label, color = color, style = MaterialTheme.typography.labelLarge)
    }
}

/** Selectable pill used for tones, priorities, durations. Selection carried by fill + checkmark semantics. */
@Composable
fun ChoicePill(label: String, selected: Boolean, modifier: Modifier = Modifier, onDark: Boolean = false, onClick: () -> Unit) {
    // Site pill: grey 6% with muted text; selected turns ink with white text. [onDark] = on a Media tile.
    val bg = when { selected && onDark -> Color.White; selected -> Vx.Ink; onDark -> Color(0x26FFFFFF); else -> Vx.Fill }
    val fg = when { selected && onDark -> Vx.Ink; selected -> Vx.OnInk; onDark -> Color.White; else -> Vx.InkSoft }
    Surface(
        onClick = onClick, shape = Vx.Pill, color = bg,
        modifier = modifier.heightIn(min = 40.dp).semantics { contentDescription = if (selected) "$label, selected" else label }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
            Text(label, color = fg, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
fun Eyebrow(text: String, color: Color = Vx.InkSoft) {
    Text(text, color = color, style = MaterialTheme.typography.labelSmall)
}

@Composable
fun LiveDot(color: Color = Vx.Tide) { Box(Modifier.size(8.dp).clip(CircleShape).background(color)) }

/** Dark tile the orb and droplet sit on: the one dark surface, like imagery inside a gallery card. */
@Composable
fun MediaTile(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxWidth().clip(Vx.Panel).background(Vx.Media), contentAlignment = Alignment.Center, content = content)
}

/** Dark-glass round icon button (28dp visual, 48dp touch target), as on the site's cards. */
@Composable
fun GlassButton(icon: ImageVector, label: String?, size: Dp = 28.dp, onClick: (() -> Unit)? = null) {
    val circle = Modifier.size(size).clip(CircleShape).background(Vx.Glass).border(1.dp, Color(0x29FFFFFF), CircleShape)
    val content: @Composable () -> Unit = { Box(circle, contentAlignment = Alignment.Center) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(size * 0.55f)) } }
    if (onClick == null) content() else Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) { content() }
}
