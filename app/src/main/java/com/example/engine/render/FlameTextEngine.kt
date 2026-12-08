package com.example.engine.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.example.domain.model.FlameColorPreset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Five-stop combustion palette used exclusively to shade the fire layer.
 * Swapping palettes preserves 100% of the noise field, warped glyph-flame silhouette,
 * crisp luminous rim, dark combustion interior, motion, and intensity.
 */
data class FlameColorPalette(
    val outerGlow: Int,
    val coreDark: Int,
    val midFire: Int,
    val rimBright: Int,
    val tipHot: Int
)

/**
 * Pure-JVM deterministic color palette and fast tileable noise utilities so both
 * Android rendering and JVM unit tests share the exact same math.
 */
object FlamePaletteResolver {

    private const val NOISE_SIZE = 128
    private const val NOISE_MASK = NOISE_SIZE - 1

    // Precomputed tileable 128x128 smooth value-noise table (zero allocations during rendering)
    private val noiseTable: FloatArray = FloatArray(NOISE_SIZE * NOISE_SIZE).apply {
        val raw = FloatArray(NOISE_SIZE * NOISE_SIZE) { idx ->
            val x = idx and NOISE_MASK
            val y = idx ushr 7
            hash2D(x, y)
        }
        // Single 3x3 periodic blur pass for smooth organic flame contours
        for (y in 0 until NOISE_SIZE) {
            val ym = (y - 1) and NOISE_MASK
            val yp = (y + 1) and NOISE_MASK
            for (x in 0 until NOISE_SIZE) {
                val xm = (x - 1) and NOISE_MASK
                val xp = (x + 1) and NOISE_MASK
                val center = raw[(y shl 7) + x] * 0.36f
                val cardinals = (
                    raw[(ym shl 7) + x] +
                        raw[(yp shl 7) + x] +
                        raw[(y shl 7) + xm] +
                        raw[(y shl 7) + xp]
                    ) * 0.11f
                val corners = (
                    raw[(ym shl 7) + xm] +
                        raw[(ym shl 7) + xp] +
                        raw[(yp shl 7) + xm] +
                        raw[(yp shl 7) + xp]
                    ) * 0.05f
                this[(y shl 7) + x] = (center + cardinals + corners).coerceIn(0f, 1f)
            }
        }
    }

    private fun hash2D(x: Int, y: Int): Float {
        var h = (x * 374761393) xor (y * 668265263) xor 0x5BF03635
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0x7FFFFFFF).toFloat() / 2147483647f
    }

    /**
     * Fast Hermite-interpolated smooth 2D tileable noise in [0, 1].
     */
    fun sampleNoise(x: Float, y: Float): Float {
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val fx = x - xi
        val fy = y - yi
        val sx = fx * fx * (3f - 2f * fx)
        val sy = fy * fy * (3f - 2f * fy)

        val x0 = xi and NOISE_MASK
        val x1 = (xi + 1) and NOISE_MASK
        val y0 = (yi and NOISE_MASK) shl 7
        val y1 = ((yi + 1) and NOISE_MASK) shl 7

        val v00 = noiseTable[y0 + x0]
        val v10 = noiseTable[y0 + x1]
        val v01 = noiseTable[y1 + x0]
        val v11 = noiseTable[y1 + x1]

        val top = v00 + (v10 - v00) * sx
        val bot = v01 + (v11 - v01) * sx
        return top + (bot - top) * sy
    }

    fun resolveStaticPalette(preset: FlameColorPreset, customHexArgb: Long): FlameColorPalette {
        return when (preset) {
            FlameColorPreset.ELECTRIC_BLUE -> FlameColorPalette(
                outerGlow = 0xFF1474FF.toInt(),
                coreDark = 0xFF06163B.toInt(),
                midFire = 0xFF1F85FF.toInt(),
                rimBright = 0xFF56D8FF.toInt(),
                tipHot = 0xFFE8FBFF.toInt()
            )
            FlameColorPreset.SKY_BLUE -> FlameColorPalette(
                outerGlow = 0xFF0EA5E9.toInt(),
                coreDark = 0xFF072844.toInt(),
                midFire = 0xFF38BDF8.toInt(),
                rimBright = 0xFF9EEFFF.toInt(),
                tipHot = 0xFFF2FEFF.toInt()
            )
            FlameColorPreset.RED -> FlameColorPalette(
                outerGlow = 0xFFDC1C2E.toInt(),
                coreDark = 0xFF33040A.toInt(),
                midFire = 0xFFFF2136.toInt(),
                rimBright = 0xFFFF7A66.toInt(),
                tipHot = 0xFFFFECE6.toInt()
            )
            FlameColorPreset.ORANGE -> FlameColorPalette(
                outerGlow = 0xFFEA4C00.toInt(),
                coreDark = 0xFF3A0F03.toInt(),
                midFire = 0xFFFF6D00.toInt(),
                rimBright = 0xFFFFBE3B.toInt(),
                tipHot = 0xFFFFF8DC.toInt()
            )
            FlameColorPreset.YELLOW -> FlameColorPalette(
                outerGlow = 0xFFEAB308.toInt(),
                coreDark = 0xFF3D1F03.toInt(),
                midFire = 0xFFFFC400.toInt(),
                rimBright = 0xFFFFF16A.toInt(),
                tipHot = 0xFFFFFFF2.toInt()
            )
            FlameColorPreset.GREEN -> FlameColorPalette(
                outerGlow = 0xFF00C853.toInt(),
                coreDark = 0xFF042B15.toInt(),
                midFire = 0xFF00E676.toInt(),
                rimBright = 0xFF7EFFB4.toInt(),
                tipHot = 0xFFEDFFF5.toInt()
            )
            FlameColorPreset.VIOLET -> FlameColorPalette(
                outerGlow = 0xFF7C3AED.toInt(),
                coreDark = 0xFF1E083E.toInt(),
                midFire = 0xFFA855F7.toInt(),
                rimBright = 0xFFE1A0FF.toInt(),
                tipHot = 0xFFFBF2FF.toInt()
            )
            FlameColorPreset.PINK -> FlameColorPalette(
                outerGlow = 0xFFDB2777.toInt(),
                coreDark = 0xFF3B0620.toInt(),
                midFire = 0xFFFF2E93.toInt(),
                rimBright = 0xFFFF92CA.toInt(),
                tipHot = 0xFFFFF0F8.toInt()
            )
            FlameColorPreset.WHITE -> FlameColorPalette(
                outerGlow = 0xFF94A3B8.toInt(),
                coreDark = 0xFF192336.toInt(),
                midFire = 0xFFCBD5E1.toInt(),
                rimBright = 0xFFF8FAFC.toInt(),
                tipHot = 0xFFFFFFFF.toInt()
            )
            FlameColorPreset.MULTICOLOR -> resolveMulticolorPalette(0.5f, 0f)
            FlameColorPreset.CUSTOM_HEX -> derivePaletteFromArgb(customHexArgb)
        }
    }

    /**
     * Generates a flowing rainbow combustion palette at a given horizontal position [xNorm]
     * and animation time [timeSec], preserving identical luminous-rim vs dark-core contrast.
     */
    fun resolveMulticolorPalette(xNorm: Float, timeSec: Float): FlameColorPalette {
        val hue = ((xNorm * 310f + timeSec * 52f) % 360f + 360f) % 360f
        val hueShift = (hue + 24f) % 360f
        return FlameColorPalette(
            outerGlow = hsvToRgb(hue, 0.92f, 0.92f),
            coreDark = hsvToRgb((hue + 345f) % 360f, 0.88f, 0.20f),
            midFire = hsvToRgb(hue, 0.92f, 1.0f),
            rimBright = hsvToRgb(hueShift, 0.54f, 1.0f),
            tipHot = hsvToRgb(hueShift, 0.14f, 1.0f)
        )
    }

    /**
     * Automatically derives a harmonious 5-stop fire combustion palette from any user HEX color.
     */
    fun derivePaletteFromArgb(argb: Long): FlameColorPalette {
        val r = ((argb ushr 16) and 0xFFL).toInt()
        val g = ((argb ushr 8) and 0xFFL).toInt()
        val b = (argb and 0xFFL).toInt()
        val hsv = rgbToHsv(r, g, b)
        val h = hsv[0]
        val s = hsv[1]
        val v = hsv[2]

        if (s < 0.12f) {
            val baseV = v.coerceIn(0.45f, 1.0f)
            return FlameColorPalette(
                outerGlow = hsvToRgb(215f, 0.14f, (baseV * 0.78f).coerceIn(0.35f, 0.92f)),
                coreDark = hsvToRgb(220f, 0.26f, 0.16f),
                midFire = hsvToRgb(215f, 0.10f, baseV),
                rimBright = hsvToRgb(210f, 0.05f, 0.98f),
                tipHot = 0xFFFFFFFF.toInt()
            )
        }

        val shiftedHue = (h + 16f) % 360f
        return FlameColorPalette(
            outerGlow = hsvToRgb(h, (s * 0.96f).coerceIn(0.45f, 1f), (v * 0.90f).coerceIn(0.55f, 0.98f)),
            coreDark = hsvToRgb((h + 348f) % 360f, (s * 0.92f).coerceIn(0.50f, 1f), 0.19f),
            midFire = hsvToRgb(h, s.coerceIn(0.45f, 1f), v.coerceIn(0.75f, 1f)),
            rimBright = hsvToRgb(shiftedHue, (s * 0.54f).coerceIn(0.20f, 0.70f), 1.0f),
            tipHot = hsvToRgb(shiftedHue, (s * 0.14f).coerceIn(0.05f, 0.22f), 1.0f)
        )
    }

    fun rgbToHsv(r: Int, g: Int, b: Int): FloatArray {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val cMax = max(rf, max(gf, bf))
        val cMin = min(rf, min(gf, bf))
        val delta = cMax - cMin

        val h = when {
            delta < 1e-5f -> 0f
            cMax == rf -> 60f * (((gf - bf) / delta) % 6f)
            cMax == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val s = if (cMax < 1e-5f) 0f else delta / cMax
        return floatArrayOf(h, s, cMax)
    }

    fun hsvToRgb(hue: Float, sat: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = sat.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    inline fun lerpRgb(c1: Int, c2: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val r1 = (c1 ushr 16) and 0xFF
        val g1 = (c1 ushr 8) and 0xFF
        val b1 = c1 and 0xFF
        val r2 = (c2 ushr 16) and 0xFF
        val g2 = (c2 ushr 8) and 0xFF
        val b2 = c2 and 0xFF
        val r = (r1 + (r2 - r1) * f).toInt()
        val g = (g1 + (g2 - g1) * f).toInt()
        val b = (b1 + (b2 - b1) * f).toInt()
        return (r shl 16) or (g shl 8) or b
    }
}

/**
 * Reference-accurate FLAME TEXT PRO combustion engine.
 *
 * Reproduces the exact visual structure of the reference video:
 * 1) Renders a cached high-resolution source silhouette of the actual line glyphs
 *    rising directly from the upper half of each letter (strictly keeping empty spaces
 *    between words clean with zero flame bridge).
 * 2) Applies continuous upward liquid-fire domain warping (horizontal wave curl +
 *    vertical upward flame licking with irregular varying peak heights per letter).
 * 3) Shades the warped glyph-flame mask using crisp morphological contour detection:
 *    - Tight radiant outer bloom halo
 *    - Razor-sharp glowing electric luminous contour tracing every wavy flame peak
 *    - Dark, smoky, semi-transparent combustion core textured with rising internal veins
 *
 * Runs identically on Compose hardware Canvas (live preview) and software Bitmap Canvas
 * (Media3 Transformer MP4 export) with zero per-frame bitmap allocations.
 */
class FlameTextEngine {

    private data class GlyphTemplateKey(
        val text: String,
        val fontId: Int,
        val sizePxBucket: Int,
        val scaleXBucket: Int,
        val letterSpacingBucket: Int,
        val reinforceStrokeBucket: Int,
        val intensityBucket: Int,
        val simW: Int,
        val simH: Int
    )

    private class GlyphTemplate(
        val simW: Int,
        val simH: Int,
        val srcAlpha: FloatArray,
        val fgTopSim: Float,
        val fgBaseSim: Float,
        val capHeightSim: Float,
        val minActiveX: Int,
        val maxActiveX: Int,
        val minActiveY: Int,
        val maxActiveY: Int,
        val sparkAnchorXs: FloatArray,
        val sparkAnchorYs: FloatArray
    )

    private val templateCache = object : LinkedHashMap<GlyphTemplateKey, GlyphTemplate>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<GlyphTemplateKey, GlyphTemplate>?): Boolean {
            return size > 24
        }
    }

    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = Color.WHITE
        textAlign = Paint.Align.LEFT
    }

    private val bitmapDrawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val emberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val srcRect = Rect()
    private val dstRect = RectF()

    private var maskBitmap: Bitmap? = null
    private var maskCanvas: Canvas? = null
    private var maskPixels: IntArray = IntArray(0)

    private var flameBitmap: Bitmap? = null
    private var flamePixels: IntArray = IntArray(0)
    private var warpedField: FloatArray = FloatArray(0)

    private var colOuterGlow: IntArray = IntArray(0)
    private var colCoreDark: IntArray = IntArray(0)
    private var colMidFire: IntArray = IntArray(0)
    private var colRimBright: IntArray = IntArray(0)
    private var colTipHot: IntArray = IntArray(0)
    private var colSpireBoost: FloatArray = FloatArray(0)

    fun drawLineFlames(
        canvas: Canvas,
        lineText: String,
        fontId: Int,
        typeface: Typeface,
        textSizePx: Float,
        textScaleX: Float,
        letterSpacing: Float,
        reinforceStrokePx: Float,
        lineStartX: Float,
        lineWidth: Float,
        baselineY: Float,
        capHeightPx: Float,
        effectTimeMs: Long,
        flameColorPreset: FlameColorPreset,
        flameCustomHexArgb: Long,
        flameIntensity: Float,
        flameSpeed: Float,
        alphaFactor: Float,
        extraVerticalRisePx: Float = 0f
    ) {
        if (lineText.isBlank() || lineWidth <= 2f || capHeightPx <= 2f || alphaFactor <= 0.01f) return

        val clampedIntensity = flameIntensity.coerceIn(0.25f, 1.85f)
        val clampedSpeed = flameSpeed.coerceIn(0.25f, 2.40f)

        // Compact, tight vertical framing matching the reference video's proportions:
        // flames rise ~55% to ~105% of capHeight above the letter crowns (never an oversized fuzzy cloud)
        val sidePad = (capHeightPx * 0.34f).coerceAtLeast(10f)
        val flameHeadroomPx = capHeightPx * (0.68f + 0.44f * clampedIntensity)
        val bottomPadPx = capHeightPx * 0.22f

        val boxLeft = lineStartX - sidePad
        val boxWidth = lineWidth + sidePad * 2f
        val textTopY = baselineY - capHeightPx
        val boxTop = textTopY - flameHeadroomPx
        val boxHeight = flameHeadroomPx + capHeightPx + bottomPadPx

        // High-resolution simulation grid so curved letter-flames and bright contour rims stay razor-sharp
        val targetSimW = when {
            boxWidth >= 720f -> 440
            boxWidth >= 460f -> 360
            else -> 296
        }
        val aspect = (boxHeight / boxWidth).coerceIn(0.20f, 0.72f)
        val simW = targetSimW.coerceIn(180, 440)
        val simH = (simW * aspect).roundToInt().coerceIn(88, 184)

        val template = obtainGlyphTemplate(
            lineText = lineText,
            fontId = fontId,
            typeface = typeface,
            textSizePx = textSizePx,
            textScaleX = textScaleX,
            letterSpacing = letterSpacing,
            reinforceStrokePx = reinforceStrokePx,
            boxWidth = boxWidth,
            boxHeight = boxHeight,
            sidePad = sidePad,
            baselineOffsetInBox = baselineY - boxTop,
            capHeightPx = capHeightPx,
            clampedIntensity = clampedIntensity,
            simW = simW,
            simH = simH
        )

        ensureWorkingBuffers(simW, simH)
        val totalPixels = simW * simH
        val field = warpedField
        val pixels = flamePixels
        field.fill(0f, 0, totalPixels)
        pixels.fill(0, 0, totalPixels)

        val rawSec = (effectTimeMs / 1000.0) * clampedSpeed.toDouble()
        val timeSec = (rawSec % 10000.0).toFloat()
        val organicFlicker = 1f + 0.048f * sin(timeSec * 4.3f) + 0.028f * sin(timeSec * 8.9f + 1.1f)

        // Precompute per-column irregular flame spire height modulation so adjacent letters have distinct peak heights
        if (colSpireBoost.size < simW) {
            colSpireBoost = FloatArray(simW)
        }
        for (x in 0 until simW) {
            val xf = x.toFloat()
            val nA = FlamePaletteResolver.sampleNoise(xf * 0.078f + timeSec * 0.34f, timeSec * 0.78f + 4.1f)
            val nB = FlamePaletteResolver.sampleNoise(xf * 0.195f - timeSec * 0.52f, timeSec * 1.55f + 23.7f)
            val nC = FlamePaletteResolver.sampleNoise(xf * 0.39f + timeSec * 0.27f, timeSec * 2.40f + 57.9f)
            val wave = nA * 0.48f + nB * 0.34f + nC * 0.18f
            // Irregular varying heights from 0.52x to 1.38x
            colSpireBoost[x] = 0.52f + wave * wave * 1.18f
        }

        val srcAlpha = template.srcAlpha
        val capSim = template.capHeightSim
        val fgTopSim = template.fgTopSim
        val fgBaseSim = template.fgBaseSim

        // Active bounding box padded slightly for wave curl & outer glow halo
        val curlPadX = (capSim * 0.34f * clampedIntensity).roundToInt().coerceIn(8, 28)
        val lickPadTop = (capSim * 0.52f * clampedIntensity).roundToInt().coerceIn(12, 46)
        val xStart = (template.minActiveX - curlPadX).coerceAtLeast(1)
        val xEnd = (template.maxActiveX + curlPadX).coerceAtMost(simW - 2)
        val yStart = (template.minActiveY - lickPadTop).coerceAtLeast(1)
        val yEnd = (template.maxActiveY + 6).coerceAtMost(simH - 2)

        // Continuous upward advection speeds (flames rise, wave, curl, and lick upward continuously)
        val waveAdv1 = timeSec * 2.35f
        val waveAdv2 = timeSec * 4.65f
        val lickAdv1 = timeSec * 3.15f
        val lickAdv2 = timeSec * 5.60f
        val tipAdv = timeSec * 7.20f

        val waveAmpX = capSim * (0.115f + 0.065f * clampedIntensity)
        val fineAmpX = capSim * (0.045f + 0.028f * clampedIntensity)
        val lickAmpY = capSim * (0.24f + 0.24f * clampedIntensity) * organicFlicker
        val simWm1f = (simW - 1).toFloat()
        val simHm1f = (simH - 1).toFloat()
        val invFlameSpan = 1f / (capSim * (0.72f + 0.38f * clampedIntensity)).coerceAtLeast(8f)

        // -------------------------------------------------------------------------
        // PASS 1: Continuous Upward Liquid-Fire Domain Warping of Real Glyph Mask
        // -------------------------------------------------------------------------
        for (y in yStart..yEnd) {
            val rowOff = y * simW
            val yf = y.toFloat()
            // h = 0 near foreground letter base, ~0.5 near letter top crown, 1.0+ at upper flame tips
            val hAboveCrown = ((fgTopSim - yf) * invFlameSpan).coerceIn(-0.45f, 1.45f)
            val hPos = if (hAboveCrown > 0f) hAboveCrown else 0f
            // Deformation grows organically with height so base stays anchored to letters while upper flames dance
            val curlGrowth = 0.28f + 1.05f * ((fgBaseSim - yf) / (capSim * 1.45f)).coerceIn(0f, 1.25f)

            val nyWave1 = yf * 0.056f + waveAdv1
            val nyWave2 = yf * 0.128f + waveAdv2
            val nyLick1 = yf * 0.052f + lickAdv1
            val nyLick2 = yf * 0.118f + lickAdv2
            val nyTip = yf * 0.21f + tipAdv

            for (x in xStart..xEnd) {
                val xf = x.toFloat()

                // Horizontal organic flame sway + licking edge curl
                val wx1 = (FlamePaletteResolver.sampleNoise(xf * 0.048f, nyWave1) - 0.5f) * waveAmpX * curlGrowth
                val wx2 = (FlamePaletteResolver.sampleNoise(xf * 0.118f + 19.3f, nyWave2) - 0.5f) * fineAmpX * curlGrowth
                val sampleX = (xf + wx1 + wx2).coerceIn(0f, simWm1f)

                // Upward flame licking pulling real glyph silhouette upward into irregular peaks of different heights
                val l1 = FlamePaletteResolver.sampleNoise(xf * 0.072f + timeSec * 0.24f, nyLick1)
                val l2 = FlamePaletteResolver.sampleNoise(xf * 0.168f - timeSec * 0.31f, nyLick2)
                val l3 = FlamePaletteResolver.sampleNoise(xf * 0.34f + 41.7f, nyTip)
                val lickNoise = l1 * 0.50f + l2 * 0.34f + l3 * 0.16f

                val spire = colSpireBoost[x]
                // Positive dy samples LOWER in srcAlpha -> pulls glyph shapes UPWARD into jagged rising flame tongues!
                val pullUp = ((lickNoise - 0.26f) * lickAmpY * spire) + (hPos * capSim * 0.10f * clampedIntensity)
                val sampleY = (yf + pullUp).coerceIn(0f, simHm1f)

                // Bilinear sample from cached glyph-flame silhouette mask
                val ix = sampleX.toInt()
                val iy = sampleY.toInt()
                val fx = sampleX - ix
                val fy = sampleY - iy
                val ix1 = if (ix + 1 < simW) ix + 1 else ix
                val iy1 = if (iy + 1 < simH) iy + 1 else iy

                val r0 = iy * simW
                val r1 = iy1 * simW
                val a00 = srcAlpha[r0 + ix]
                val a10 = srcAlpha[r0 + ix1]
                val a01 = srcAlpha[r1 + ix]
                val a11 = srcAlpha[r1 + ix1]
                val topA = a00 + (a10 - a00) * fx
                val botA = a01 + (a11 - a01) * fx
                var maskVal = topA + (botA - topA) * fy

                // Sculpt sharp organic flame notches & jagged flickering tips on the upper portion
                if (maskVal > 0.01f && hPos > 0.06f) {
                    val erode = (0.48f - lickNoise) * 0.62f * hPos
                    val ceilingFade = if (hPos > 0.92f * spire) {
                        ((1.22f * spire - hPos) / (0.30f * spire)).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    maskVal = ((maskVal - erode) * ceilingFade).coerceIn(0f, 1f)
                }

                // Sharpen silhouette transition so warped flame edges are crisp & graphic (never blurry smoke!)
                if (maskVal > 0.01f) {
                    val crisp = ((maskVal - 0.18f) * 1.55f).coerceIn(0f, 1f)
                    field[rowOff + x] = crisp * crisp * (3f - 2f * crisp)
                }
            }
        }

        // Prepare color palette(s) (100% independent of typography colors!)
        val isMulticolor = flameColorPreset == FlameColorPreset.MULTICOLOR
        val staticPalette = if (!isMulticolor) {
            FlamePaletteResolver.resolveStaticPalette(flameColorPreset, flameCustomHexArgb)
        } else {
            null
        }
        if (isMulticolor) {
            ensureColumnArrays(simW)
            for (x in 0 until simW) {
                val pal = FlamePaletteResolver.resolveMulticolorPalette(x.toFloat() / simW.toFloat(), timeSec)
                colOuterGlow[x] = pal.outerGlow
                colCoreDark[x] = pal.coreDark
                colMidFire[x] = pal.midFire
                colRimBright[x] = pal.rimBright
                colTipHot[x] = pal.tipHot
            }
        }

        // Contour rim thickness & outer halo radius in simulation pixels (proportional to cap height!)
        val rRim = (capSim * 0.062f).roundToInt().coerceIn(2, 3)
        val rGlow = (capSim * 0.135f).roundToInt().coerceIn(4, 6)
        val combustAdv = timeSec * 4.10f

        val shadeXStart = (xStart - rGlow).coerceAtLeast(rGlow)
        val shadeXEnd = (xEnd + rGlow).coerceAtMost(simW - 1 - rGlow)
        val shadeYStart = (yStart - rGlow).coerceAtLeast(rGlow)
        val shadeYEnd = (yEnd + rGlow).coerceAtMost(simH - 1 - rGlow)

        // -------------------------------------------------------------------------
        // PASS 2: Crisp Electric Luminous Contour + Dark Combustion Interior + Aura
        // -------------------------------------------------------------------------
        for (y in shadeYStart..shadeYEnd) {
            val rowOff = y * simW
            val yf = y.toFloat()
            val nyComb = yf * 0.145f + combustAdv
            val nyFine = yf * 0.28f + timeSec * 6.4f

            val rowUpRim = (y - rRim) * simW
            val rowDnRim = (y + rRim) * simW
            val rowUp1 = (y - 1) * simW
            val rowDn1 = (y + 1) * simW
            val rowUpGlow = (y - rGlow) * simW
            val rowDnGlow = (y + rGlow) * simW
            val rDiag = (rGlow * 7) / 10
            val rowUpDiag = (y - rDiag) * simW
            val rowDnDiag = (y + rDiag) * simW

            for (x in shadeXStart..shadeXEnd) {
                val idx = rowOff + x
                val m = field[idx]

                val outerGlowColor = staticPalette?.outerGlow ?: colOuterGlow[x]
                val coreDarkColor = staticPalette?.coreDark ?: colCoreDark[x]
                val midFireColor = staticPalette?.midFire ?: colMidFire[x]
                val rimBrightColor = staticPalette?.rimBright ?: colRimBright[x]
                val tipHotColor = staticPalette?.tipHot ?: colTipHot[x]

                if (m < 0.24f) {
                    // Outside the sharp flame boundary: tight, glowing outer aura around every contour
                    val nearMax = max(
                        max(field[rowOff + x - rRim], field[rowOff + x + rRim]),
                        max(field[rowUpRim + x], field[rowDnRim + x])
                    )
                    val farMax = max(
                        max(
                            max(field[rowOff + x - rGlow], field[rowOff + x + rGlow]),
                            max(field[rowUpGlow + x], field[rowDnGlow + x])
                        ),
                        max(
                            max(field[rowUpDiag + x - rDiag], field[rowUpDiag + x + rDiag]),
                            max(field[rowDnDiag + x - rDiag], field[rowDnDiag + x + rDiag])
                        )
                    )
                    val halo = nearMax * 0.62f + farMax * 0.38f
                    if (halo > 0.08f) {
                        val t = ((halo - 0.08f) / 0.92f).coerceIn(0f, 1f)
                        val rgb = FlamePaletteResolver.lerpRgb(outerGlowColor, midFireColor, t * 0.65f)
                        val auraA = (t * t * 0.58f * alphaFactor * 255f).toInt().coerceIn(0, 255)
                        if (auraA > 0) {
                            pixels[idx] = (auraA shl 24) or (rgb and 0x00FFFFFF)
                        }
                    }
                    continue
                }

                // Inside the warped glyph-flame body: check inner erosion to isolate the razor-sharp luminous contour!
                val minCard = min(
                    min(field[rowOff + x - rRim], field[rowOff + x + rRim]),
                    min(field[rowUpRim + x], field[rowDnRim + x])
                )
                val minDiag = min(
                    min(field[rowUp1 + x - 1], field[rowUp1 + x + 1]),
                    min(field[rowDn1 + x - 1], field[rowDn1 + x + 1])
                )
                val innerMin = min(minCard, minDiag)

                // Anti-aliased outer silhouette coverage
                val edgeCoverage = ((m - 0.24f) / 0.20f).coerceIn(0f, 1f)

                val rgb: Int
                val pixAlpha: Float

                if (innerMin < 0.78f) {
                    // RAZOR-SHARP BRIGHT LUMINOUS FLAME CONTOUR (exact signature look of reference video!)
                    val rimWeight = (1f - innerMin / 0.78f).coerceIn(0f, 1f)
                    val crest = (rimWeight * 1.18f).coerceIn(0f, 1f)
                    // Bright electric cyan/fire rim with luminous white-tinted highlight on outer crest
                    val baseRim = FlamePaletteResolver.lerpRgb(midFireColor, rimBrightColor, 0.45f + 0.55f * crest)
                    rgb = FlamePaletteResolver.lerpRgb(baseRim, tipHotColor, (crest * crest * 0.48f).coerceIn(0f, 0.55f))
                    pixAlpha = (0.86f + 0.14f * crest) * edgeCoverage
                } else {
                    // DARK SMOKY TRANSLUCENT COMBUSTION INTERIOR with subtle rising internal fire veins!
                    val xf = x.toFloat()
                    val c1 = FlamePaletteResolver.sampleNoise(xf * 0.155f + 33.4f, nyComb)
                    val c2 = FlamePaletteResolver.sampleNoise(xf * 0.31f + 77.1f, nyFine)
                    val ridge = 1f - abs((c1 * 0.68f + c2 * 0.32f) * 2f - 1f)
                    val vein = ridge * ridge * ridge

                    // Keep interior unmistakably dark & smoky like the video, with delicate glowing veins
                    val coreWithMid = FlamePaletteResolver.lerpRgb(coreDarkColor, midFireColor, vein * 0.52f)
                    rgb = FlamePaletteResolver.lerpRgb(coreWithMid, rimBrightColor, (vein * vein * 0.38f).coerceIn(0f, 0.45f))
                    // Semi-transparent smoky interior (0.68..0.84) so video background subtly shows through dark flame pockets
                    pixAlpha = (0.70f + 0.16f * vein) * edgeCoverage
                }

                val finalA = (pixAlpha * alphaFactor * 255f).toInt().coerceIn(0, 255)
                if (finalA > 0) {
                    pixels[idx] = (finalA shl 24) or (rgb and 0x00FFFFFF)
                }
            }
        }

        val bmp = flameBitmap ?: return
        bmp.setPixels(pixels, 0, simW, 0, 0, simW, simH)
        srcRect.set(0, 0, simW, simH)

        // Subtle upward offset during phrase exit dissolve (matches frames 00:19 / 00:35)
        val drawTop = boxTop - extraVerticalRisePx

        // Pass A: Tight outer atmospheric glow
        val bloomX = capHeightPx * 0.032f
        val bloomY = capHeightPx * 0.036f
        bitmapDrawPaint.alpha = (82f * alphaFactor * clampedIntensity.coerceAtMost(1.25f)).toInt().coerceIn(0, 120)
        dstRect.set(
            boxLeft - bloomX,
            drawTop - bloomY,
            boxLeft + boxWidth + bloomX,
            drawTop + boxHeight + bloomY * 0.25f
        )
        canvas.drawBitmap(bmp, srcRect, dstRect, bitmapDrawPaint)

        // Pass B: Razor-sharp warped glyph-flame layer
        bitmapDrawPaint.alpha = 255
        dstRect.set(boxLeft, drawTop, boxLeft + boxWidth, drawTop + boxHeight)
        canvas.drawBitmap(bmp, srcRect, dstRect, bitmapDrawPaint)

        // Pass C: Subtle micro-embers rising strictly above real letter peaks
        drawSubtleSparks(
            canvas = canvas,
            template = template,
            boxLeft = boxLeft,
            boxTop = drawTop,
            scaleX = boxWidth / simW.toFloat(),
            scaleY = boxHeight / simH.toFloat(),
            capHeightPx = capHeightPx,
            timeSec = timeSec,
            staticPalette = staticPalette,
            clampedIntensity = clampedIntensity,
            alphaFactor = alphaFactor
        )
    }

    private fun drawSubtleSparks(
        canvas: Canvas,
        template: GlyphTemplate,
        boxLeft: Float,
        boxTop: Float,
        scaleX: Float,
        scaleY: Float,
        capHeightPx: Float,
        timeSec: Float,
        staticPalette: FlameColorPalette?,
        clampedIntensity: Float,
        alphaFactor: Float
    ) {
        val anchorCount = template.sparkAnchorXs.size
        if (anchorCount == 0) return

        val sparkCount = (anchorCount.coerceIn(3, 12) * clampedIntensity.coerceIn(0.6f, 1.25f)).roundToInt()
            .coerceIn(3, 14)
        val maxRise = capHeightPx * (0.68f + 0.34f * clampedIntensity)

        for (i in 0 until sparkCount) {
            val anchorIdx = (i * 5 + 2) % anchorCount
            val simX = template.sparkAnchorXs[anchorIdx]
            val simY = template.sparkAnchorYs[anchorIdx]

            val speedFactor = 0.78f + (i % 4) * 0.18f
            val phase = ((timeSec * speedFactor * 0.85f + i * 0.413f) % 1f + 1f) % 1f

            val worldX = boxLeft + simX * scaleX +
                sin(phase * PI.toFloat() * 2.4f + i * 2.1f) * capHeightPx * (0.06f + 0.10f * phase)
            val worldY = boxTop + simY * scaleY - phase * maxRise

            val lifeAlpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f)
            val sparkA = (lifeAlpha * alphaFactor * 185f).toInt().coerceIn(0, 255)
            if (sparkA <= 10) continue

            val palette = staticPalette ?: FlamePaletteResolver.resolveMulticolorPalette(
                (simX / template.simW.toFloat()).coerceIn(0f, 1f),
                timeSec
            )
            val radius = (capHeightPx * (0.018f + (i % 3) * 0.008f) * (1f - phase * 0.52f))
                .coerceAtLeast(1.0f)

            emberPaint.color = ((sparkA / 3) shl 24) or (palette.rimBright and 0x00FFFFFF)
            canvas.drawCircle(worldX, worldY, radius * 2.1f, emberPaint)

            emberPaint.color = (sparkA shl 24) or (palette.tipHot and 0x00FFFFFF)
            canvas.drawCircle(worldX, worldY, radius, emberPaint)
        }
    }

    /**
     * Builds & caches the source glyph-flame mask directly from the line's actual glyphs:
     * places a vertically-stretched, upward-shifted glyph flame core directly above the
     * upper contour of every letter so the warped flames authentically follow every letter's
     * silhouette (including hollow curves and clean gaps over spaces between words).
     */
    private fun obtainGlyphTemplate(
        lineText: String,
        fontId: Int,
        typeface: Typeface,
        textSizePx: Float,
        textScaleX: Float,
        letterSpacing: Float,
        reinforceStrokePx: Float,
        boxWidth: Float,
        boxHeight: Float,
        sidePad: Float,
        baselineOffsetInBox: Float,
        capHeightPx: Float,
        clampedIntensity: Float,
        simW: Int,
        simH: Int
    ): GlyphTemplate {
        val key = GlyphTemplateKey(
            text = lineText,
            fontId = fontId,
            sizePxBucket = (textSizePx * 2f).roundToInt(),
            scaleXBucket = (textScaleX * 100f).roundToInt(),
            letterSpacingBucket = (letterSpacing * 1000f).roundToInt(),
            reinforceStrokeBucket = (reinforceStrokePx * 10f).roundToInt(),
            intensityBucket = (clampedIntensity * 20f).roundToInt(),
            simW = simW,
            simH = simH
        )
        templateCache[key]?.let { return it }

        ensureMaskBuffer(simW, simH)
        val mBitmap = maskBitmap!!
        val mCanvas = maskCanvas!!
        mBitmap.eraseColor(Color.TRANSPARENT)

        val sx = simW.toFloat() / boxWidth.coerceAtLeast(1f)
        val sy = simH.toFloat() / boxHeight.coerceAtLeast(1f)

        maskPaint.typeface = typeface
        maskPaint.textSize = textSizePx
        maskPaint.textScaleX = textScaleX
        maskPaint.letterSpacing = letterSpacing
        // Slight thickening so even thin vertical stems (I, L, T) hold both bright contour + dark combustion interior
        maskPaint.strokeWidth = reinforceStrokePx + (textSizePx * 0.055f)

        // Upward flame shift & vertical stretch matching the exact proportions in the reference video
        val flameShiftUpPx = capHeightPx * (0.28f + 0.22f * clampedIntensity)
        val flameStretchY = 1.06f + 0.14f * clampedIntensity

        mCanvas.save()
        mCanvas.scale(sx, sy)

        // 1) Upper rising glyph-flame silhouette (stretched upward directly off the letters!)
        mCanvas.save()
        mCanvas.translate(0f, -flameShiftUpPx)
        mCanvas.scale(1f, flameStretchY, boxWidth / 2f, baselineOffsetInBox)
        mCanvas.drawText(lineText, sidePad, baselineOffsetInBox, maskPaint)
        mCanvas.restore()

        // 2) Seamless root bridge tying the rising flame silhouette right into the top half of each letter
        mCanvas.save()
        mCanvas.translate(0f, -flameShiftUpPx * 0.42f)
        mCanvas.drawText(lineText, sidePad, baselineOffsetInBox, maskPaint)
        mCanvas.restore()

        mCanvas.restore()

        mBitmap.getPixels(maskPixels, 0, simW, 0, 0, simW, simH)

        val srcAlpha = FloatArray(simW * simH)
        var minX = simW - 1
        var maxX = 0
        var minY = simH - 1
        var maxY = 0

        val colTopY = IntArray(simW) { -1 }

        for (y in 0 until simH) {
            val rowOff = y * simW
            for (x in 0 until simW) {
                val a = (maskPixels[rowOff + x] ushr 24) and 0xFF
                if (a > 0) {
                    val af = a / 255f
                    srcAlpha[rowOff + x] = af
                    if (a > 36) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                        if (colTopY[x] == -1) colTopY[x] = y
                    }
                }
            }
        }

        if (maxX < minX || maxY < minY) {
            minX = 0
            maxX = simW - 1
            minY = 0
            maxY = simH - 1
        }

        val anchorXList = ArrayList<Float>(16)
        val anchorYList = ArrayList<Float>(16)
        val step = ((maxX - minX).coerceAtLeast(12) / 14).coerceAtLeast(6)
        var x = minX + step / 2
        while (x <= maxX) {
            val ty = colTopY[x]
            if (ty >= 0) {
                anchorXList.add(x.toFloat())
                anchorYList.add(ty.toFloat())
            }
            x += step
        }

        val fgBaseSim = baselineOffsetInBox * sy
        val capHeightSim = (capHeightPx * sy).coerceAtLeast(10f)
        val fgTopSim = (fgBaseSim - capHeightSim).coerceAtLeast(0f)

        val template = GlyphTemplate(
            simW = simW,
            simH = simH,
            srcAlpha = srcAlpha,
            fgTopSim = fgTopSim,
            fgBaseSim = fgBaseSim,
            capHeightSim = capHeightSim,
            minActiveX = minX,
            maxActiveX = maxX,
            minActiveY = minY,
            maxActiveY = maxY,
            sparkAnchorXs = anchorXList.toFloatArray(),
            sparkAnchorYs = anchorYList.toFloatArray()
        )
        templateCache[key] = template
        return template
    }

    private fun ensureMaskBuffer(w: Int, h: Int) {
        val current = maskBitmap
        if (current == null || current.isRecycled || current.width != w || current.height != h) {
            current?.takeIf { !it.isRecycled }?.recycle()
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            maskBitmap = bmp
            maskCanvas = Canvas(bmp)
        }
        val needed = w * h
        if (maskPixels.size < needed) {
            maskPixels = IntArray(needed)
        }
    }

    private fun ensureWorkingBuffers(w: Int, h: Int) {
        val current = flameBitmap
        if (current == null || current.isRecycled || current.width != w || current.height != h) {
            current?.takeIf { !it.isRecycled }?.recycle()
            flameBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        }
        val needed = w * h
        if (flamePixels.size < needed) {
            flamePixels = IntArray(needed)
        }
        if (warpedField.size < needed) {
            warpedField = FloatArray(needed)
        }
    }

    private fun ensureColumnArrays(w: Int) {
        if (colOuterGlow.size < w) {
            colOuterGlow = IntArray(w)
            colCoreDark = IntArray(w)
            colMidFire = IntArray(w)
            colRimBright = IntArray(w)
            colTipHot = IntArray(w)
        }
    }

    fun release() {
        templateCache.clear()
        maskCanvas = null
        maskBitmap?.takeIf { !it.isRecycled }?.recycle()
        maskBitmap = null
        flameBitmap?.takeIf { !it.isRecycled }?.recycle()
        flameBitmap = null
    }
}
