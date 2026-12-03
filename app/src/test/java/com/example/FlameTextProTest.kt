package com.example

import com.example.domain.model.FlameColorPreset
import com.example.domain.model.FlameHexCodec
import com.example.domain.model.NexaTextStyleCatalog
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.TextStyleCategory
import com.example.engine.render.FlamePaletteResolver
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlameTextProTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun flameTextProPresetHasAuthenticTypographyAndDefaults() {
        val style = SubtitleStyle.forPreset(SubtitlePreset.FLAME_TEXT_PRO)
        assertEquals(SubtitlePreset.FLAME_TEXT_PRO, style.preset)
        assertEquals(SubtitleFont.BEBAS_NEUE, style.font)
        assertEquals(SubtitleAnimation.FLAME_PRO, style.animation)
        assertTrue(style.uppercase)
        assertTrue(style.outlineEnabled)
        assertTrue(style.shadowEnabled)
        assertTrue(style.isFlameProActive)
        assertEquals(FlameColorPreset.ELECTRIC_BLUE, style.flameColorPreset)
    }

    @Test
    fun allElevenFlameColorPresetsExistAndProduceDistinctPalettes() {
        assertEquals(11, FlameColorPreset.entries.size)
        val requiredPresets = setOf(
            FlameColorPreset.ELECTRIC_BLUE,
            FlameColorPreset.SKY_BLUE,
            FlameColorPreset.RED,
            FlameColorPreset.ORANGE,
            FlameColorPreset.YELLOW,
            FlameColorPreset.GREEN,
            FlameColorPreset.VIOLET,
            FlameColorPreset.PINK,
            FlameColorPreset.WHITE,
            FlameColorPreset.MULTICOLOR,
            FlameColorPreset.CUSTOM_HEX
        )
        assertEquals(requiredPresets, FlameColorPreset.entries.toSet())

        val bluePalette = FlamePaletteResolver.resolveStaticPalette(FlameColorPreset.ELECTRIC_BLUE, 0xFF00B4FF)
        val redPalette = FlamePaletteResolver.resolveStaticPalette(FlameColorPreset.RED, 0xFF00B4FF)
        val greenPalette = FlamePaletteResolver.resolveStaticPalette(FlameColorPreset.GREEN, 0xFF00B4FF)

        assertNotEquals(bluePalette.midFire, redPalette.midFire)
        assertNotEquals(redPalette.midFire, greenPalette.midFire)
        assertNotEquals(bluePalette.coreDark, bluePalette.rimBright)
    }

    @Test
    fun customHexCodecParsesAndFormatsValidColors() {
        assertEquals(0xFFFF4500L, FlameHexCodec.parseHexToArgb("#FF4500"))
        assertEquals(0xFF00E5FFL, FlameHexCodec.parseHexToArgb("00e5ff"))
        assertEquals(0xFF123456L, FlameHexCodec.parseHexToArgb("#80123456"))
        assertNull(FlameHexCodec.parseHexToArgb("#12345"))
        assertNull(FlameHexCodec.parseHexToArgb("#GGGGGG"))
        assertEquals("#00E5FF", FlameHexCodec.formatArgbToHex(0xFF00E5FFL))

        val customPalette = FlamePaletteResolver.derivePaletteFromArgb(0xFFFF4500L)
        assertNotEquals(customPalette.coreDark, customPalette.rimBright)
        assertNotEquals(customPalette.midFire, customPalette.tipHot)
    }

    @Test
    fun multicolorPaletteVariesAcrossHorizontalPositionAndTime() {
        val left = FlamePaletteResolver.resolveMulticolorPalette(0.1f, 0f)
        val right = FlamePaletteResolver.resolveMulticolorPalette(0.8f, 0f)
        val later = FlamePaletteResolver.resolveMulticolorPalette(0.1f, 3.0f)

        assertNotEquals(left.midFire, right.midFire)
        assertNotEquals(left.midFire, later.midFire)
    }

    @Test
    fun noiseSamplerIsDeterministicAndBoundedInUnitInterval() {
        val a = FlamePaletteResolver.sampleNoise(12.34f, 56.78f)
        val b = FlamePaletteResolver.sampleNoise(12.34f, 56.78f)
        val c = FlamePaletteResolver.sampleNoise(12.34f, 59.10f)

        assertEquals(a, b, 0.0001f)
        assertTrue(a in 0f..1f)
        assertTrue(c in 0f..1f)
        assertNotEquals(a, c)
    }

    @Test
    fun legacySubtitleStyleJsonDeserializesWithFlameDisabledByDefault() {
        val legacyJson = """{"preset":"KARAOKE","font":"SPACE_GROTESK","fontSizeSp":36.0}"""
        val decoded = json.decodeFromString(SubtitleStyle.serializer(), legacyJson)
        assertEquals(SubtitlePreset.KARAOKE, decoded.preset)
        assertFalse(decoded.isFlameProActive)
        assertEquals(FlameColorPreset.ELECTRIC_BLUE, decoded.flameColorPreset)
    }

    @Test
    fun allPresetsFontsAndSpecialEffectsBuildValidStyles() {
        assertEquals(11, SubtitlePreset.entries.size)
        assertEquals(67, SubtitleFont.entries.size)
        assertEquals(36, SubtitleAnimation.entries.size)

        SubtitlePreset.entries.forEach { preset ->
            val style = SubtitleStyle.forPreset(preset)
            assertEquals(preset, style.preset)
            assertTrue(style.fontSizeSp in 18f..60f)
        }

        assertTrue(SubtitleStyle.forPreset(SubtitlePreset.CYBER_GLITCH).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle.forPreset(SubtitlePreset.STORM_ELECTRIC).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle.forPreset(SubtitlePreset.CHROME_LUXE).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle.forPreset(SubtitlePreset.SYNTHWAVE_NEON).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle.forPreset(SubtitlePreset.AESTHETIC_WAVE).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle(animation = SubtitleAnimation.GOLD_LUXURY).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle(animation = SubtitleAnimation.HOLOGRAM_SCAN).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle(animation = SubtitleAnimation.MATRIX_RAIN).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle(animation = SubtitleAnimation.LIQUID_MELT).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle(animation = SubtitleAnimation.STARDUST_GALAXY).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle(animation = SubtitleAnimation.FIRE_EMBERS).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle(animation = SubtitleAnimation.LASER_BEAM).hasContinuousVisualEffect)
        assertTrue(SubtitleStyle(animation = SubtitleAnimation.BLOOD_DRIP).hasContinuousVisualEffect)
        assertFalse(SubtitleStyle.forPreset(SubtitlePreset.MINIMAL).hasContinuousVisualEffect)
    }

    @Test
    fun textStyleCatalogHasOverThousandUniqueStylesCoveringAllFontsAndEffects() {
        val all = NexaTextStyleCatalog.allStyles
        assertTrue("Expected >= 1000 styles, found ${all.size}", all.size >= 1000)

        // All template IDs and names must be strictly unique
        assertEquals("Duplicate IDs found", all.size, all.map { it.id }.toSet().size)
        assertEquals("Duplicate names found", all.size, all.map { it.name }.toSet().size)

        // All 1,050 styles must have distinct visual signatures (no clone styles)
        val visualSignatures = all.map { t ->
            listOf(
                t.style.font,
                t.style.animation,
                t.style.primaryColorArgb,
                t.style.highlightColorArgb,
                t.style.accentColorArgb,
                t.style.textFillStyle,
                t.style.backdropStyle,
                t.style.extrude3dDepthDp,
                t.style.skewX,
                t.style.flameColorPreset,
                t.style.flameCustomHexArgb
            )
        }.toSet()
        assertEquals("Duplicate visual styles found", all.size, visualSignatures.size)

        // All 14 categories must be richly populated
        assertEquals(14, TextStyleCategory.entries.size)
        TextStyleCategory.entries.forEach { category ->
            val count = NexaTextStyleCatalog.byCategory(category).size
            assertTrue("Category $category should have >= 75 styles, got $count", count >= 75)
        }

        // All 67 bundled fonts and all 36 animation engines must be utilized
        val usedFonts = all.map { it.style.font }.toSet()
        val usedAnimations = all.map { it.style.animation }.toSet()
        assertEquals("Missing fonts: ${SubtitleFont.entries.toSet() - usedFonts}", SubtitleFont.entries.toSet(), usedFonts)
        assertEquals("Missing animations: ${SubtitleAnimation.entries.toSet() - usedAnimations}", SubtitleAnimation.entries.toSet(), usedAnimations)

        // Search must work across name, category, font, animation, fill, and backdrop
        assertTrue(NexaTextStyleCatalog.search("oro", null).isNotEmpty())
        assertTrue(NexaTextStyleCatalog.search("glitch", null).isNotEmpty())
        assertTrue(NexaTextStyleCatalog.search("galaxia", TextStyleCategory.GALAXIA).isNotEmpty())
        assertTrue(NexaTextStyleCatalog.search("fuego", TextStyleCategory.FUEGO).isNotEmpty())

        // Sample & boundary styles must serialize and deserialize cleanly
        all.filterIndexed { idx, _ -> idx % 7 == 0 || idx == all.lastIndex }.forEach { template ->
            val encoded = json.encodeToString(SubtitleStyle.serializer(), template.style)
            val decoded = json.decodeFromString(SubtitleStyle.serializer(), encoded)
            assertEquals(template.style, decoded)
        }
    }
}
