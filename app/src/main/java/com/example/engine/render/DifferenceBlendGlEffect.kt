package com.example.engine.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.annotation.OptIn
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitleStyle
import java.io.IOException

/**
 * Real-time OpenGL ES 2.0 Media3 GlEffect implementing true per-pixel DIFFERENCE blend mode
 * directly over decoded video pixels during MP4 export.
 *
 * Formula per pixel:
 *   diff    = abs(video.rgb - textColor.rgb)
 *   blended = mix(textColor.rgb, diff, invertIntensity)
 *   out.rgb = mix(video.rgb, blended, mask.a)
 *
 * Pure white (#FFFFFF) on:
 * - black  -> white
 * - white  -> black
 * - blue   -> yellow / orange
 * - orange -> bluish
 */
@OptIn(UnstableApi::class)
class DifferenceBlendGlEffect(
    private val context: Context,
    private val phrases: List<LyricPhrase>,
    private val style: SubtitleStyle,
    private val targetWidth: Int,
    private val targetHeight: Int
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return DifferenceBlendShaderProgram(
            appContext = this.context.applicationContext,
            phrases = phrases,
            style = style,
            fallbackWidth = targetWidth,
            fallbackHeight = targetHeight,
            useHdr = useHdr
        )
    }
}

@OptIn(UnstableApi::class)
private class DifferenceBlendShaderProgram(
    private val appContext: Context,
    private val phrases: List<LyricPhrase>,
    private val style: SubtitleStyle,
    private val fallbackWidth: Int,
    private val fallbackHeight: Int,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private val renderer = InvertedBoldRenderer()
    private val typefaceCache = mutableMapOf<SubtitleFont, Typeface>()

    private val glProgram: GlProgram
    private var overlayTexId: Int = TEXTURE_ID_UNSET
    private var maskBitmap: Bitmap? = null
    private var maskCanvas: Canvas? = null
    private var lastChunkSignature: String? = null
    private var currentWidth: Int = fallbackWidth.coerceAtLeast(2)
    private var currentHeight: Int = fallbackHeight.coerceAtLeast(2)

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        } catch (e: IOException) {
            throw VideoFrameProcessingException(e)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
    }

    private fun resolveTypeface(font: SubtitleFont): Typeface {
        return typefaceCache.getOrPut(font) {
            runCatching { ResourcesCompat.getFont(appContext, font.fontRes) }.getOrNull()
                ?: Typeface.DEFAULT_BOLD
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        currentWidth = inputWidth.coerceAtLeast(2)
        currentHeight = inputHeight.coerceAtLeast(2)
        ensureOverlayResources(currentWidth, currentHeight)
        lastChunkSignature = null
        return Size(currentWidth, currentHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
        ensureOverlayResources(currentWidth, currentHeight)

        val activePhrase = phrases.firstOrNull { timeMs in it.startMs..it.endMs }
            ?: phrases.firstOrNull { timeMs >= it.startMs && timeMs <= it.endMs + 40L }

        val chunkText = activePhrase?.let {
            InvertedBoldLayoutEngine.resolveActiveChunk(
                phrase = it,
                timeMs = timeMs,
                wordsPerGroup = style.invertedBold.wordsPerGroup
            )
        }

        val sig = chunkText.orEmpty()
        if (sig != lastChunkSignature) {
            lastChunkSignature = sig
            val bmp = maskBitmap
            val canvas = maskCanvas
            if (bmp != null && canvas != null) {
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                if (activePhrase != null && chunkText != null) {
                    renderer.drawTextMask(
                        canvas = canvas,
                        width = bmp.width.toFloat(),
                        height = bmp.height.toFloat(),
                        timeMs = timeMs,
                        activePhrase = activePhrase,
                        style = style,
                        resolveTypeface = ::resolveTypeface,
                        usePureWhiteMask = true
                    )
                }
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            }
        }

        val textColorArgb = style.primaryColorArgb.toInt()
        val r = Color.red(textColorArgb) / 255f
        val g = Color.green(textColorArgb) / 255f
        val b = Color.blue(textColorArgb) / 255f
        val intensity = if (style.invertedBold.invertEnabled) {
            style.invertedBold.invertIntensity.coerceIn(0f, 1f)
        } else {
            0f
        }

        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, /* texUnitIndex= */ 0)
            glProgram.setSamplerTexIdUniform("uOverlaySampler", overlayTexId, /* texUnitIndex= */ 1)
            glProgram.setFloatsUniform("uTextColor", floatArrayOf(r, g, b))
            glProgram.setFloatUniform("uInvertIntensity", intensity)
            glProgram.setFloatUniform("uHasText", if (chunkText != null) 1f else 0f)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    private fun ensureOverlayResources(w: Int, h: Int) {
        if (overlayTexId == TEXTURE_ID_UNSET) {
            val textures = IntArray(1)
            GLES20.glGenTextures(1, textures, 0)
            overlayTexId = textures[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        }
        val existing = maskBitmap
        if (existing == null || existing.isRecycled || existing.width != w || existing.height != h) {
            existing?.takeIf { !it.isRecycled }?.recycle()
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            maskBitmap = bmp
            maskCanvas = Canvas(bmp)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            lastChunkSignature = null
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
            if (overlayTexId != TEXTURE_ID_UNSET) {
                GLES20.glDeleteTextures(1, intArrayOf(overlayTexId), 0)
                overlayTexId = TEXTURE_ID_UNSET
            }
        } catch (_: GlUtil.GlException) {
            // Safe best-effort GL cleanup on encoder teardown
        }
        maskCanvas = null
        maskBitmap?.takeIf { !it.isRecycled }?.recycle()
        maskBitmap = null
    }

    companion object {
        private const val TEXTURE_ID_UNSET = -1

        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform sampler2D uOverlaySampler;
            uniform vec3 uTextColor;
            uniform float uInvertIntensity;
            uniform float uHasText;
            varying vec2 vTexSamplingCoord;
            void main() {
                vec4 vid = texture2D(uTexSampler, vTexSamplingCoord);
                if (uHasText < 0.5) {
                    gl_FragColor = vid;
                    return;
                }
                vec4 mask = texture2D(uOverlaySampler, vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y));
                vec3 diff = abs(vid.rgb - uTextColor);
                vec3 blended = mix(uTextColor, diff, uInvertIntensity);
                vec3 outRgb = mix(vid.rgb, blended, mask.a);
                gl_FragColor = vec4(outRgb, vid.a);
            }
        """
    }
}
