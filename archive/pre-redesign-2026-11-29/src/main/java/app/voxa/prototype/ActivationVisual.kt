package app.voxa.prototype

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

enum class OrbMotionMode {
    Listening,
    Thinking,
    Speaking,
    HandOff
}

/**
 * Decorative, touch-through activation visual.
 * Renders a realistic clear-blue water droplet fall -> invisible surface impact ripple ->
 * upward swell -> luminous crystal-water orb with subtle high-frequency surface shimmer,
 * flowing water caustics, and distinct Listening / Thinking / Speaking / HandOff motion.
 */
internal class ActivationVisual(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    private var introProgress = 0f
    private var ambientPhase = 0f
    private var elapsedSec = 0f
    private var handOffProgress = 0f
    private var mode = OrbMotionMode.Listening

    private val waterOrbShader: RuntimeShader? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RuntimeShader(WATER_ORB_AGSL)
    } else {
        null
    }

    private var running = false
    private var orbOnly = false
    private var startTimeMs = 0L
    private var handOffStartMs = 0L
    private var onHandOffComplete: (() -> Unit)? = null

    private val density = resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val contourPoints = 48
    private val xs = FloatArray(contourPoints)
    private val ys = FloatArray(contourPoints)

    private val frameTick = object : Runnable {
        override fun run() {
            if (!running) return
            val now = SystemClock.uptimeMillis()
            val elapsed = (now - startTimeMs).coerceAtLeast(0L)
            introProgress = if (orbOnly) 1f else (elapsed / 1850f).coerceIn(0f, 1f)
            elapsedSec = elapsed / 1000f
            ambientPhase = ((elapsed % 3200L) / 3200f) * (2.0 * PI).toFloat()

            if (mode == OrbMotionMode.HandOff) {
                val hElapsed = (now - handOffStartMs).coerceAtLeast(0L)
                handOffProgress = (hElapsed / 420f).coerceIn(0f, 1f)
                invalidate()
                if (handOffProgress >= 1f) {
                    running = false
                    val cb = onHandOffComplete
                    onHandOffComplete = null
                    cb?.invoke()
                    return
                }
            } else {
                invalidate()
            }
            postOnAnimation(this)
        }
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setWillNotDraw(false)
    }

    fun startOrbOnly(initialMode: OrbMotionMode = OrbMotionMode.Listening) {
        stopAllAnimators()
        orbOnly = true
        mode = initialMode
        introProgress = 1f
        handOffProgress = 0f
        onHandOffComplete = null
        if (!ValueAnimator.areAnimatorsEnabled()) {
            ambientPhase = 0f
            invalidate()
            return
        }
        startTimeMs = SystemClock.uptimeMillis() - 2000L
        running = true
        invalidate()
        postOnAnimation(frameTick)
    }

    fun replay() {
        stopAllAnimators()
        orbOnly = false
        mode = OrbMotionMode.Listening
        handOffProgress = 0f
        onHandOffComplete = null

        if (!ValueAnimator.areAnimatorsEnabled()) {
            introProgress = 1f
            ambientPhase = 0f
            invalidate()
            return
        }

        introProgress = 0f
        ambientPhase = 0f
        startTimeMs = SystemClock.uptimeMillis()
        running = true
        invalidate()
        postOnAnimation(frameTick)
    }

    fun setMode(nextMode: OrbMotionMode, onHandOffDone: (() -> Unit)? = null) {
        if (nextMode == mode && nextMode != OrbMotionMode.HandOff) return
        mode = nextMode
        if (nextMode == OrbMotionMode.HandOff) {
            onHandOffComplete = onHandOffDone
            if (!ValueAnimator.areAnimatorsEnabled()) {
                handOffProgress = 1f
                stopAllAnimators()
                invalidate()
                onHandOffComplete?.invoke()
                onHandOffComplete = null
                return
            }
            handOffStartMs = SystemClock.uptimeMillis()
            handOffProgress = 0f
            if (!running) {
                running = true
                postOnAnimation(frameTick)
            }
        } else {
            handOffProgress = 0f
            invalidate()
        }
    }

    fun stop() {
        stopAllAnimators()
        onHandOffComplete = null
    }

    private fun stopAllAnimators() {
        running = false
        removeCallbacks(frameTick)
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    private fun ease(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun argb(alpha: Int, rgb: Int) = (alpha.coerceIn(0, 255) shl 24) or (rgb and 0x00ffffff)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val x = w / 2f
        val radius = if (orbOnly) min(w, h) * 0.42f else min(dp(70f), min(w, h) * 0.195f)
        // Invisible water plane right at the middle of the screen until droplet impact.
        val plane = h * 0.50f
        val t = introProgress.coerceIn(0f, 1f)
        val animEnabled = ValueAnimator.areAnimatorsEnabled()

        var rx: Float
        var ry: Float
        var cy: Float
        var topRound: Float
        var bottomRound: Float
        var glassiness: Float

        if (t < 0.30f) {
            val fall = (t / 0.30f).pow(1.65f)
            rx = dp(15f)
            ry = dp(24f)
            cy = lerp(-ry * 1.2f, plane - ry, fall)
            topRound = 0.08f
            bottomRound = 0.55f
            glassiness = 0.24f
        } else if (t < 0.45f) {
            val impact = ease((t - 0.30f) / 0.15f)
            rx = lerp(dp(15f), radius * 0.86f, impact)
            ry = lerp(dp(24f), dp(5f), impact)
            cy = plane - ry
            topRound = lerp(0.08f, 0.55f, impact)
            bottomRound = 0.55f
            glassiness = lerp(0.24f, 0.38f, impact)
        } else if (t < 0.80f) {
            val rise = ease((t - 0.45f) / 0.35f)
            rx = lerp(radius * 0.86f, radius, rise)
            ry = lerp(dp(5f), radius, rise)
            cy = plane - ry
            topRound = 0.55f
            bottomRound = lerp(0.55f, 0.26f, rise)
            glassiness = lerp(0.38f, 1f, rise)
        } else {
            val release = ease((t - 0.80f) / 0.20f)
            rx = radius
            ry = radius
            cy = lerp(plane - radius, h * 0.50f, release)
            topRound = 0.55f
            bottomRound = lerp(0.26f, 0.55f, release)
            glassiness = 1f
        }

        // Distinct fluid motion per assistant state once the orb emerges.
        var stateAlpha = 1f
        var morphAmp = 0f
        var sloshSpeed = 1f
        var haloStrength = 0f
        var wavePhase = ambientPhase
        var speakingRingProgress = -1f

        if (t >= 0.82f && animEnabled) {
            val blend = ((t - 0.82f) / 0.18f).coerceIn(0f, 1f)
            when (mode) {
                OrbMotionMode.Listening -> {
                    // Calm surface-tension breathing & gentle liquid wobble.
                    val breathe = sin(ambientPhase * 2f)
                    val uniformScale = 1f + 0.018f * breathe * blend
                    rx *= uniformScale
                    ry *= uniformScale
                    cy += dp(2.5f) * cos(ambientPhase * 2f) * blend
                    morphAmp = 0.034f * blend
                    sloshSpeed = 1.25f
                    haloStrength = (0.44f + 0.24f * (0.5f + 0.5f * breathe)) * blend
                }
                OrbMotionMode.Thinking -> {
                    // Lively multi-directional surface-tension ripples & faster caustic drift.
                    val fast = ambientPhase * 3f
                    val pulse = sin(fast)
                    val uniformScale = 1f + 0.024f * pulse * blend
                    rx *= uniformScale
                    ry *= uniformScale
                    morphAmp = 0.048f * blend
                    wavePhase = fast
                    sloshSpeed = 2.4f
                    haloStrength = (0.60f + 0.30f * (0.5f + 0.5f * cos(fast))) * blend
                }
                OrbMotionMode.Speaking -> {
                    // Vocal cadence radial pulse + expanding water sound-ripples.
                    val cadence = sin(ambientPhase * 4f) * 0.65f + sin(ambientPhase * 7f) * 0.35f
                    val uniformScale = 1f + 0.038f * cadence * blend
                    rx *= uniformScale
                    ry *= uniformScale
                    morphAmp = 0.042f * blend
                    wavePhase = ambientPhase * 2.5f
                    sloshSpeed = 1.85f
                    haloStrength = (0.72f + 0.24f * (0.5f + 0.5f * cadence)) * blend
                    speakingRingProgress = ((ambientPhase * 2f) % (2f * PI.toFloat())) / (2f * PI.toFloat())
                }
                OrbMotionMode.HandOff -> {
                    val hOff = ease(handOffProgress)
                    val targetY = h * 0.50f
                    cy = lerp(cy, targetY, hOff)
                    val shrink = lerp(1f, 0.25f, hOff)
                    rx *= shrink
                    ry *= shrink
                    stateAlpha = 1f - hOff
                }
            }
        } else if (mode == OrbMotionMode.HandOff) {
            val hOff = ease(handOffProgress)
            cy = lerp(cy, h * 0.50f, hOff)
            val shrink = lerp(1f, 0.25f, hOff)
            rx *= shrink
            ry *= shrink
            stateAlpha = 1f - hOff
        }

        if (stateAlpha <= 0.01f) return

        // Soft falling clear-water droplet trail before impact.
        if (t < 0.30f && animEnabled) {
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.shader = LinearGradient(
                x, cy - ry * 2.9f, x, cy - ry * 0.4f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(120, 110, 204, 255),
                    Color.argb(190, 200, 244, 255)
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawOval(RectF(x - dp(2.8f), cy - ry * 2.8f, x + dp(2.8f), cy - ry * 0.3f), paint)
            paint.shader = null
        }

        // Full-screen water ripple expanding from the center impact across the entire screen.
        if (!orbOnly && t >= 0.30f && t < 0.98f && mode != OrbMotionMode.HandOff) {
            val spread = ease((t - 0.30f) / 0.62f)
            val fade = (1f - ease((t - 0.62f) / 0.36f)) * stateAlpha
            val maxScreenR = kotlin.math.hypot(w.toDouble(), h.toDouble()).toFloat() * 0.62f
            val leadR = lerp(radius * 0.45f, maxScreenR, spread)

            // Soft translucent aqua wave-front wash
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(24f)
            paint.color = Color.argb((26 * fade).toInt(), 92, 204, 255)
            paint.shader = null
            canvas.drawCircle(x, plane, leadR * 0.94f, paint)

            // 5 concentric water ripples sweeping across the whole screen
            for (i in 0..4) {
                val fraction = (1f - i * 0.17f).coerceAtLeast(0.18f)
                val ringR = leadR * fraction
                val alpha = ((148 - i * 22) * fade).toInt().coerceIn(0, 255)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(2.8f - i * 0.38f)
                paint.color = argb(alpha, 0x10558C)
                canvas.drawCircle(x, plane, ringR, paint)

                // Crisp white-aqua specular crest on the leading edge of each ripple
                paint.strokeWidth = dp(1.8f - i * 0.24f)
                paint.color = argb((alpha * 0.95f).toInt(), 0xE8FBFF)
                val arcRect = RectF(x - ringR, plane - ringR, x + ringR, plane + ringR)
                canvas.drawArc(arcRect, 195f, 150f, false, paint)
            }
        }

        // Speaking harmonic sound-ripple ring.
        if (speakingRingProgress >= 0f) {
            val ringRadius = maxOf(rx, ry) * lerp(1.02f, 1.65f, speakingRingProgress)
            val ringAlpha = ((1f - speakingRingProgress) * 165 * stateAlpha).toInt()
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(2.2f)
            paint.color = Color.argb(ringAlpha, 56, 182, 248)
            canvas.drawCircle(x, cy, ringRadius, paint)
        }

        // Soft crystal-water aura halo (vivid aqua -> deep sky-water blue).
        if (haloStrength > 0.02f && mode != OrbMotionMode.HandOff) {
            val haloRadius = maxOf(rx, ry) * (1.48f + 0.24f * haloStrength)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.shader = RadialGradient(
                x, cy, haloRadius,
                intArrayOf(
                    Color.argb((96 * haloStrength * stateAlpha).toInt(), 120, 224, 255),
                    Color.argb((68 * haloStrength * stateAlpha).toInt(), 44, 164, 240),
                    Color.argb((34 * haloStrength * stateAlpha).toInt(), 16, 112, 202),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.28f, 0.56f, 0.80f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, cy, haloRadius, paint)
            paint.shader = null
        }

        // Build the real teardrop, impact-to-swell Bézier body, or round shimmering water orb.
        path.reset()
        if (morphAmp > 0.005f) {
            // Traveling surface-tension waves: gentle low-mode liquid wobble + fine capillary ripples
            // so the orb visibly undulates like real water while staying round overall.
            for (i in 0 until contourPoints) {
                val theta = (2.0 * PI * i / contourPoints).toFloat()
                val harmonic =
                    1f +
                        morphAmp * 0.42f * sin(2f * theta - wavePhase * 1.1f) +
                        morphAmp * 0.34f * cos(3f * theta + wavePhase * 1.4f) +
                        morphAmp * 0.24f * sin(5f * theta - wavePhase * 0.9f) +
                        morphAmp * 0.16f * cos(7f * theta + wavePhase * 1.7f)
                xs[i] = x + rx * harmonic * cos(theta)
                ys[i] = cy + ry * harmonic * sin(theta)
            }
            val startMidX = (xs[contourPoints - 1] + xs[0]) * 0.5f
            val startMidY = (ys[contourPoints - 1] + ys[0]) * 0.5f
            path.moveTo(startMidX, startMidY)
            for (i in 0 until contourPoints) {
                val next = (i + 1) % contourPoints
                val midX = (xs[i] + xs[next]) * 0.5f
                val midY = (ys[i] + ys[next]) * 0.5f
                path.quadTo(xs[i], ys[i], midX, midY)
            }
            path.close()
        } else if (t < 0.30f) {
            // Pinched teardrop with a tiny rounded top bead (matching water droplet reference).
            val beadTop = cy - ry * 1.24f
            val neckY = cy - ry * 0.88f
            val bellyY = cy + ry * 0.32f
            val bottomY = cy + ry
            path.moveTo(x, beadTop)
            // Top bead right -> pinched neck
            path.cubicTo(
                x + rx * 0.24f, beadTop,
                x + rx * 0.24f, cy - ry * 0.98f,
                x + rx * 0.14f, neckY
            )
            // Concave neck flaring smoothly into plump water belly
            path.cubicTo(
                x + rx * 0.26f, cy - ry * 0.56f,
                x + rx * 0.98f, cy - ry * 0.12f,
                x + rx, bellyY
            )
            // Heavy rounded bottom
            path.cubicTo(
                x + rx, cy + ry * 0.74f,
                x + rx * 0.56f, bottomY,
                x, bottomY
            )
            path.cubicTo(
                x - rx * 0.56f, bottomY,
                x - rx, cy + ry * 0.74f,
                x - rx, bellyY
            )
            // Left belly -> pinched neck -> top bead
            path.cubicTo(
                x - rx * 0.98f, cy - ry * 0.12f,
                x - rx * 0.26f, cy - ry * 0.56f,
                x - rx * 0.14f, neckY
            )
            path.cubicTo(
                x - rx * 0.24f, cy - ry * 0.98f,
                x - rx * 0.24f, beadTop,
                x, beadTop
            )
            path.close()
        } else {
            path.moveTo(x, cy - ry)
            path.cubicTo(x + rx * topRound, cy - ry, x + rx, cy - ry * 0.55f, x + rx, cy)
            path.cubicTo(x + rx, cy + ry * 0.55f, x + rx * bottomRound, cy + ry, x, cy + ry)
            path.cubicTo(x - rx * bottomRound, cy + ry, x - rx, cy + ry * 0.55f, x - rx, cy)
            path.cubicTo(x - rx, cy - ry * 0.55f, x - rx * topRound, cy - ry, x, cy - ry)
            path.close()
        }

        // Subtle cool-blue physical drop shadow underneath for 3D depth on light & dark UIs.
        if (ry > dp(6f)) {
            canvas.save()
            canvas.translate(0f, dp(4.5f))
            paint.shader = null
            paint.style = Paint.Style.FILL
            paint.color = Color.argb((52 * stateAlpha).toInt(), 8, 52, 98)
            canvas.drawPath(path, paint)
            canvas.restore()
        }

        // Fluid internal slosh coordinates (non-repeating Lissajous drift, no rigid rotation).
        val fluidPhase = ambientPhase * sloshSpeed
        val sloshX1 = sin(fluidPhase) * rx * 0.16f
        val sloshY1 = cos(fluidPhase * 1.3f) * ry * 0.14f
        val sloshX2 = cos(fluidPhase * 0.85f) * rx * 0.20f
        val sloshY2 = sin(fluidPhase * 1.45f) * ry * 0.16f
        val surfaceTiltDeg = sin(fluidPhase) * 6.5f

        val shader = waterOrbShader
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && glassiness > 0.35f) {
            // GPU-accelerated 3D turbulent liquid water orb shader (matching swirling water reference).
            val turb = when (mode) {
                OrbMotionMode.Listening -> 0.62f
                OrbMotionMode.Thinking -> 0.86f
                OrbMotionMode.Speaking -> 0.76f
                OrbMotionMode.HandOff -> 0.52f
            } * ((glassiness - 0.35f) / 0.65f).coerceIn(0.25f, 1f)
            shader.setFloatUniform("uCenter", x, cy)
            shader.setFloatUniform("uRadii", maxOf(rx, 1f), maxOf(ry, 1f))
            shader.setFloatUniform("uTime", elapsedSec * sloshSpeed * 0.72f)
            shader.setFloatUniform("uAlpha", stateAlpha)
            shader.setFloatUniform("uTurbulence", turb)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.shader = shader
            canvas.drawPath(path, paint)
            paint.shader = null
            paint.style = Paint.Style.FILL
            return
        }

        // Crystal-clear water body: nearly transparent lens core -> crisp aqua tint -> deep sapphire meniscus edge.
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        val bodyAlpha = lerp(0.88f, 1.0f, glassiness)
        paint.shader = RadialGradient(
            x - rx * 0.14f + sloshX1 * 0.40f,
            cy - ry * 0.16f + sloshY1 * 0.40f,
            maxOf(rx, ry) * 1.15f,
            intArrayOf(
                Color.argb((34 * bodyAlpha * stateAlpha).toInt(), 220, 249, 255),
                Color.argb((74 * bodyAlpha * stateAlpha).toInt(), 110, 214, 255),
                Color.argb((168 * bodyAlpha * stateAlpha).toInt(), 20, 140, 224),
                Color.argb((232 * bodyAlpha * stateAlpha).toInt(), 8, 66, 138)
            ),
            floatArrayOf(0f, 0.48f, 0.80f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, paint)

        // Fresnel outer-rim refraction: crisp, thin water-meniscus depth around the edge only.
        paint.shader = RadialGradient(
            x, cy, maxOf(rx, ry) * 1.02f,
            intArrayOf(
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                Color.argb((95 * stateAlpha).toInt(), 14, 96, 174),
                Color.argb((205 * stateAlpha).toInt(), 6, 48, 108)
            ),
            floatArrayOf(0f, 0.70f, 0.88f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, paint)

        // Fluidly sloshing internal caustic pools (sunlight refracting through clear water).
        if (ry > dp(8f)) {
            canvas.save()
            canvas.clipPath(path)

            // Primary bottom-right caustic lens flare (bright cyan-white focused light)
            paint.shader = RadialGradient(
                x + rx * 0.28f + sloshX1 * 1.15f,
                cy + ry * 0.44f + sloshY1 * 1.15f,
                maxOf(rx, ry) * 0.72f,
                intArrayOf(
                    Color.argb((225 * stateAlpha).toInt(), 245, 254, 255),
                    Color.argb((155 * stateAlpha).toInt(), 118, 240, 255),
                    Color.argb((45 * stateAlpha).toInt(), 36, 184, 248),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.28f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, paint)

            // Secondary drifting internal water refraction shimmer
            paint.shader = RadialGradient(
                x - rx * 0.18f + sloshX2 * 1.2f,
                cy + ry * 0.12f + sloshY2 * 1.2f,
                maxOf(rx, ry) * 0.58f,
                intArrayOf(
                    Color.argb((95 * stateAlpha).toInt(), 180, 246, 255),
                    Color.argb((38 * stateAlpha).toInt(), 56, 182, 244),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.46f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, paint)

            // Delicate wobbling water-surface specular arcs along the inner meniscus
            if (glassiness > 0.30f) {
                val arcAlpha = (((glassiness - 0.30f) / 0.70f).coerceIn(0f, 1f)) * stateAlpha
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND

                paint.strokeWidth = dp(2.4f)
                paint.color = Color.argb((230 * arcAlpha).toInt(), 255, 255, 255)
                val arc = RectF(x - rx * 0.84f, cy - ry * 0.83f, x + rx * 0.84f, cy + ry * 0.83f)
                canvas.drawArc(arc, 198f + surfaceTiltDeg * 1.3f, 74f, false, paint)

                paint.strokeWidth = dp(1.8f)
                paint.color = Color.argb((190 * arcAlpha).toInt(), 165, 245, 255)
                val bottomCausticArc = RectF(x - rx * 0.80f, cy - ry * 0.80f, x + rx * 0.80f, cy + ry * 0.80f)
                canvas.drawArc(bottomCausticArc, 20f - surfaceTiltDeg * 1.5f, 88f, false, paint)
            }

            canvas.restore()
        }

        // Sharp wet-glass primary specular highlight (gently tilts with the fluid surface)
        canvas.save()
        canvas.clipPath(path)
        canvas.rotate(-32f + surfaceTiltDeg * 0.6f, x - rx * 0.34f, cy - ry * 0.34f)
        paint.shader = LinearGradient(
            x - rx * 0.34f, cy - ry * 0.52f, x - rx * 0.34f, cy - ry * 0.16f,
            intArrayOf(
                Color.argb((245 * stateAlpha).toInt(), 255, 255, 255),
                Color.argb((140 * stateAlpha).toInt(), 230, 250, 255),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        paint.style = Paint.Style.FILL
        canvas.drawOval(
            RectF(
                x - rx * 0.60f + sloshX1 * 0.12f,
                cy - ry * 0.46f + sloshY1 * 0.12f,
                x - rx * 0.08f + sloshX1 * 0.12f,
                cy - ry * 0.18f + sloshY1 * 0.12f
            ),
            paint
        )
        canvas.restore()

        // Secondary pinpoint wet reflection dot
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = Color.argb((235 * stateAlpha).toInt(), 255, 255, 255)
        canvas.drawCircle(
            x - rx * 0.12f + sloshX1 * 0.10f,
            cy - ry * 0.56f + sloshY1 * 0.10f,
            maxOf(dp(1.8f), rx * 0.055f),
            paint
        )

        // Crisp droplet specular window-reflection + micro-bubbles during fall (matching droplet reference)
        if (t < 0.45f) {
            canvas.save()
            canvas.clipPath(path)

            // Crisp angled geometric white reflection streak on upper-right flank
            paint.shader = null
            paint.style = Paint.Style.FILL
            paint.color = Color.argb((235 * stateAlpha).toInt(), 255, 255, 255)
            val streak = Path().apply {
                moveTo(x + rx * 0.18f, cy - ry * 0.34f)
                lineTo(x + rx * 0.56f, cy - ry * 0.04f)
                lineTo(x + rx * 0.46f, cy + ry * 0.38f)
                lineTo(x + rx * 0.12f, cy + ry * 0.18f)
                close()
            }
            canvas.drawPath(streak, paint)

            // Tiny crisp water micro-bubbles suspended inside the droplet
            drawBubble(canvas, x - rx * 0.16f, cy + ry * 0.08f, dp(2.3f), stateAlpha)
            drawBubble(canvas, x + rx * 0.26f, cy + ry * 0.48f, dp(1.9f), stateAlpha)
            drawBubble(canvas, x - rx * 0.32f, cy + ry * 0.44f, dp(1.4f), stateAlpha)
            drawBubble(canvas, x + rx * 0.06f, cy - ry * 0.18f, dp(1.5f), stateAlpha)
            drawBubble(canvas, x - rx * 0.04f, cy + ry * 0.62f, dp(1.7f), stateAlpha)

            canvas.restore()
        }

        // High-contrast water meniscus rim: deep sapphire edge + crisp white specular edge
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1.6f)
        paint.color = Color.argb((175 * stateAlpha).toInt(), 11, 68, 128)
        canvas.drawPath(path, paint)
        paint.strokeWidth = dp(1.05f)
        paint.color = Color.argb((235 * stateAlpha).toInt(), 238, 252, 255)
        canvas.drawPath(path, paint)

        paint.shader = null
        paint.style = Paint.Style.FILL
    }

    private fun drawBubble(canvas: Canvas, bx: Float, by: Float, br: Float, alphaScale: Float) {
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = maxOf(dp(0.8f), br * 0.28f)
        paint.color = Color.argb((175 * alphaScale).toInt(), 12, 74, 138)
        canvas.drawCircle(bx, by, br, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.argb((235 * alphaScale).toInt(), 255, 255, 255)
        canvas.drawCircle(bx - br * 0.28f, by + br * 0.25f, br * 0.32f, paint)
    }

    companion object {
        // 3D turbulent liquid water sphere shader (AGSL for API 33+).
        private const val WATER_ORB_AGSL = """
            uniform float2 uCenter;
            uniform float2 uRadii;
            uniform float uTime;
            uniform float uAlpha;
            uniform float uTurbulence;

            float gyroid(float3 p) {
                return dot(sin(p), cos(p.yzx));
            }

            float waterHeight(float3 p, float t) {
                float3 p1 = p * 2.5 + float3(t * 0.42, -t * 0.31, t * 0.36);
                float3 q = float3(
                    gyroid(p1),
                    gyroid(p1 + float3(2.1, -1.4, 0.8)),
                    gyroid(p1 + float3(-1.3, 1.7, -2.2))
                );
                float h1 = gyroid(p * 3.4 + 1.35 * q + float3(0.0, t * 0.28, -t * 0.22));
                float h2 = gyroid(p * 6.4 - 1.15 * q + float3(t * 0.48, 0.0, t * 0.35));
                float h3 = gyroid(p * 11.8 + 0.75 * q - float3(0.0, t * 0.55, 0.0));
                return h1 * 0.56 + h2 * 0.30 + h3 * 0.14;
            }

            half4 main(float2 fragCoord) {
                float2 uv = (fragCoord - uCenter) / uRadii;
                float r2 = dot(uv, uv);
                if (r2 > 1.0) {
                    return half4(0.0);
                }

                float z = sqrt(max(0.0, 1.0 - r2));
                float3 nSphere = normalize(float3(uv.x, uv.y, z));

                // Finite-difference surface gradient for swirling 3D liquid ridges.
                float eps = 0.018;
                float h0 = waterHeight(nSphere, uTime);
                float hx = waterHeight(normalize(nSphere + float3(eps, 0.0, 0.0)), uTime);
                float hy = waterHeight(normalize(nSphere + float3(0.0, eps, 0.0)), uTime);
                float3 grad = float3((hx - h0) / eps, (hy - h0) / eps, 0.0);
                // Project gradient tangent to the sphere.
                grad -= nSphere * dot(grad, nSphere);
                float3 N = normalize(nSphere - grad * (0.28 * uTurbulence));

                float3 V = float3(0.0, 0.0, 1.0);
                float3 R = reflect(-V, N);
                float ndotv = clamp(dot(N, V), 0.0, 1.0);
                float fresnel = pow(1.0 - ndotv, 2.3);

                // Studio / sky environment reflection along liquid ridges.
                float3 L1 = normalize(float3(-0.55, -0.62, 0.56));
                float3 L2 = normalize(float3(0.65, 0.45, 0.61));
                float spec1 = pow(max(dot(R, L1), 0.0), 56.0);
                float ridgeGlint = smoothstep(0.76, 0.90, dot(R, L1)) * 0.62;
                float spec2 = pow(max(dot(R, L2), 0.0), 36.0) * 0.48;
                float skyBand = smoothstep(-0.18, 0.36, R.y) * 0.36;

                // Deep sapphire troughs, clear sky-aqua pockets, crisp white specular ridges.
                float3 deepWater = float3(0.03, 0.26, 0.60);
                float3 midWater = float3(0.20, 0.64, 0.95);
                float3 clearAqua = float3(0.68, 0.91, 1.0);

                float trough = clamp(0.5 - h0 * 0.35 + length(grad) * 0.16, 0.0, 1.0);
                float3 baseCol = mix(clearAqua, midWater, smoothstep(0.15, 0.68, trough));
                baseCol = mix(baseCol, deepWater, smoothstep(0.58, 1.0, trough) * 0.82);
                baseCol = mix(baseCol, float3(0.86, 0.97, 1.0), skyBand);
                baseCol = mix(baseCol, float3(0.95, 0.99, 1.0), fresnel * 0.68);

                // Add razor-sharp pure white water highlights along crests.
                float3 col = baseCol + float3(1.0) * (spec1 * 1.1 + ridgeGlint + spec2);
                col = clamp(col, 0.0, 1.0);

                // Crystal-clear translucent pockets, opaque on bright highlights and outer rim.
                float edgeAA = smoothstep(1.0, 0.965, sqrt(r2));
                float highlightAlpha = clamp(spec1 + ridgeGlint * 0.85 + spec2 * 0.6, 0.0, 1.0);
                float alpha = mix(0.42, 0.92, clamp(trough * 0.68 + fresnel * 0.85 + highlightAlpha, 0.0, 1.0));
                alpha *= edgeAA * uAlpha;

                return half4(col * alpha, alpha);
            }
        """
    }
}
