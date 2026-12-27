package com.example.domain.model

import androidx.annotation.FontRes
import com.example.R
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class AspectRatioFormat(val label: String, val ratioLabel: String, val ratio: Float) {
    VERTICAL_9_16("Vertical", "9:16", 9f / 16f),
    HORIZONTAL_16_9("Horizontal", "16:9", 16f / 9f),
    SQUARE_1_1("Cuadrado", "1:1", 1f)
}

@Serializable
enum class ExportQuality(val label: String, val shortDimension: Int, val videoBitrateBps: Int) {
    HD_720P("720p HD", 720, 6_000_000),
    FULL_HD_1080P("1080p Full HD", 1080, 12_000_000)
}

@Serializable
enum class VideoFitMode(val label: String, val description: String) {
    CROP_FILL("Llenar pantalla", "Escala y recorta para llenar todo el cuadro"),
    FIT_BLUR_BACKDROP("Completo + Blur", "Muestra el video completo sin recortar con fondo difuminado")
}

fun AspectRatioFormat.dimensionsFor(quality: ExportQuality): Pair<Int, Int> {
    val base = quality.shortDimension
    return when (this) {
        AspectRatioFormat.VERTICAL_9_16 -> base to (base * 16 / 9)
        AspectRatioFormat.HORIZONTAL_16_9 -> (base * 16 / 9) to base
        AspectRatioFormat.SQUARE_1_1 -> base to base
    }
}

fun estimateExportSizeBytes(durationMs: Long, quality: ExportQuality): Long {
    if (durationMs <= 0L) return 0L
    val totalBitsPerSec = quality.videoBitrateBps.toLong() + 192_000L
    return (durationMs * totalBitsPerSec) / 8_000L
}

@Serializable
enum class SubtitlePreset(val label: String, val description: String) {
    FLAME_TEXT_PRO("Flame Text Pro", "Llamas animadas sobre cada letra con degradado y doble contorno"),
    CYBER_GLITCH("Cyber Glitch", "Split RGB cromático, interferencias y energía cibernética"),
    STORM_ELECTRIC("Tormenta Neón", "Rayos eléctricos animados recorriendo el texto con brillo"),
    CHROME_LUXE("Cromo 3D", "Relieve metálico plateado con destello diagonal animado"),
    SYNTHWAVE_NEON("Synthwave Neón", "Doble tubo neón pulsante estilo retro ochentero"),
    AESTHETIC_WAVE("Onda Aesthetic", "Letras flotantes en onda suave con halo luminoso"),
    RETRO_ARCADE("Retro Arcade", "Revelado tipo máquina de escribir 8-bit con cursor vivo"),
    KARAOKE("Karaoke", "Resaltado progresivo palabra por palabra"),
    CINEMATIC_LYRICS("Cinematic Lyrics", "Edits cinematográficos con 3 tipografías y Golden Glow"),
    INVERTED_BOLD("INVERTED BOLD", "Ultra ancho con inversión de color Difference en tiempo real"),
    CINEMATIC("Cinematográfico", "Estética de cine con espaciado elegante"),
    MINIMAL("Minimalista", "Subtítulos limpios, modernos y sutiles"),
    TIKTOK("TikTok", "Alto impacto con contorno grueso y rebote")
}

@Serializable
enum class SubtitleFont(val label: String, @FontRes val fontRes: Int) {
    BEBAS_NEUE("Bebas Impact", R.font.bebas_neue),
    ANTON("Anton Condensed", R.font.anton),
    OSWALD("Oswald Editorial", R.font.oswald),
    TEKO("Teko Condensed", R.font.teko),
    STAATLICHES("Staatliches Poster", R.font.staatliches),
    BARLOW_CONDENSED("Barlow Pro", R.font.barlow_condensed),
    FJALLA_ONE("Fjalla Impact", R.font.fjalla_one),
    SAIRA_CONDENSED("Saira Condensed", R.font.saira_condensed),
    BIG_SHOULDERS_DISPLAY("Big Shoulders", R.font.big_shoulders_display),
    SQUADA_ONE("Squada Sport", R.font.squada_one),
    FASTER_ONE("Faster Racing", R.font.faster_one),
    RUSSO_ONE("Russo Power", R.font.russo_one),
    BLACK_OPS_ONE("Black Ops Stencil", R.font.black_ops_one),
    RUBIK_MONO_ONE("Rubik Heavy", R.font.rubik_mono_one),
    BUNGEE("Bungee Block", R.font.bungee),
    BUNGEE_SHADE("Bungee 3D Shade", R.font.bungee_shade),
    BUNGEE_INLINE("Bungee Inline", R.font.bungee_inline),
    ARCHIVO_BLACK("Archivo Bold", R.font.archivo_black),
    ULTRA("Ultra Slab", R.font.ultra),
    MONOTON("Monoton Neon", R.font.monoton),
    BANGERS("Bangers Comic", R.font.bangers),
    PERMANENT_MARKER("Marker Street", R.font.permanent_marker),
    SEDGWICK_AVE_DISPLAY("Sedgwick Graffiti", R.font.sedgwick_ave_display),
    RUBIK_GLITCH("Rubik Glitch", R.font.rubik_glitch),
    RUBIK_WET_PAINT("Rubik Wet Paint", R.font.rubik_wet_paint),
    RUBIK_BURNED("Rubik Burned", R.font.rubik_burned),
    CREEPSTER("Creepster Horror", R.font.creepster),
    NOSIFER("Nosifer Drip", R.font.nosifer),
    BUTCHERMAN("Butcherman Dark", R.font.butcherman),
    EATER("Eater Grunge", R.font.eater),
    ROCK_SALT("Rock Brush", R.font.rock_salt),
    METAL_MANIA("Metal Gothic", R.font.metal_mania),
    PIRATA_ONE("Pirata Blackletter", R.font.pirata_one),
    UNIFRAKTUR_MAGUNTIA("Gothic Fraktur", R.font.unifrakturmaguntia),
    RIGHTEOUS("Righteous Retro", R.font.righteous),
    PLAYFAIR_DISPLAY("Playfair Luxe", R.font.playfair_display),
    BODONI_MODA("Bodoni Fashion", R.font.bodoni_moda),
    ABRIL_FATFACE("Abril Editorial", R.font.abril_fatface),
    CINZEL("Cinzel Cine", R.font.cinzel),
    CINZEL_DECORATIVE("Cinzel Royal", R.font.cinzel_decorative),
    PACIFICO("Pacifico Script", R.font.pacifico),
    LOBSTER("Lobster Retro", R.font.lobster),
    KAUSHAN_SCRIPT("Kaushan Brush", R.font.kaushan_script),
    YELLOWTAIL("Yellowtail Neon", R.font.yellowtail),
    DANCING_SCRIPT("Dancing Script", R.font.dancing_script),
    GREAT_VIBES("Great Vibes", R.font.great_vibes),
    ALLURA("Allura Script", R.font.allura),
    MR_DAFOE("Mr Dafoe", R.font.mr_dafoe),
    SACRAMENTO("Sacramento Fine", R.font.sacramento),
    SATISFY("Satisfy Brush", R.font.satisfy),
    CAVEAT("Caveat Hand", R.font.caveat),
    PRESS_START_2P("Pixel Arcade", R.font.press_start_2p),
    SILKSCREEN("Silkscreen 8-Bit", R.font.silkscreen),
    VT323("VT323 Terminal", R.font.vt323),
    MAJOR_MONO_DISPLAY("Major Mono", R.font.major_mono_display),
    SYNE_MONO("Syne Mono", R.font.syne_mono),
    ORBITRON("Orbitron Tech", R.font.orbitron),
    AUDIOWIDE("Audiowide SciFi", R.font.audiowide),
    CHAKRA_PETCH("Chakra Cyber", R.font.chakra_petch),
    RAJDHANI("Rajdhani HUD", R.font.rajdhani),
    EXO_2("Exo Futura", R.font.exo_2),
    KANIT("Kanit Modern", R.font.kanit),
    SYNCOPATE("Syncopate Wide", R.font.syncopate),
    MICHROMA("Michroma Space", R.font.michroma),
    GOLDMAN("Goldman Mecha", R.font.goldman),
    SYNE("Syne Avant", R.font.syne),
    SPACE_GROTESK("Space Grotesk", R.font.space_grotesk),
    PLUS_JAKARTA_SANS("Plus Jakarta", R.font.plus_jakarta_sans),
    JETBRAINS_MONO("JetBrains Mono", R.font.jetbrains_mono),
    MONTSERRAT("Montserrat Pop", R.font.montserrat),
    POPPINS("Poppins Clean", R.font.poppins),
    FREDOKA("Fredoka Round", R.font.fredoka),
    LILITA_ONE("Lilita Bold", R.font.lilita_one),
    LUCKIEST_GUY("Luckiest Comic", R.font.luckiest_guy),
    TITAN_ONE("Titan Impact", R.font.titan_one),
    SHRIKHAND("Shrikhand Groovy", R.font.shrikhand),
    SPECIAL_ELITE("Special Typewriter", R.font.special_elite),
    CORMORANT_GARAMOND("Cormorant Gala", R.font.cormorant_garamond),
    CONCERT_ONE("Concert Poster", R.font.concert_one),
    SYNE_TACTILE("Syne Tactile", R.font.syne_tactile),
    TOURNEY("Tourney Cyber", R.font.tourney)
}

@Serializable
enum class SubtitleAnimation(val label: String) {
    FLAME_PRO("Flame Text Pro"),
    GLITCH_RGB("Glitch RGB"),
    ELECTRIC_LIGHTNING("Rayo Eléctrico"),
    CHROME_SHINE("Cromo 3D"),
    NEON_PULSE("Neón 3D"),
    WAVE_FLOAT("Onda Fluida"),
    TYPEWRITER("Máquina Pro"),
    HOLOGRAM_SCAN("Holograma"),
    RAINBOW_FLOW("Arcoíris Vivo"),
    GOLD_LUXURY("Oro 3D"),
    VHS_RETRO("VHS 90s"),
    ECHO_TRAIL("Eco Triple"),
    SHAKE_BASS("Golpe Bass"),
    ICE_FROST("Hielo Cristal"),
    MATRIX_RAIN("Matrix Code"),
    COMIC_HALFTONE("Cómic Pop"),
    MIRROR_REFLECT("Reflejo Espejo"),
    LIQUID_MELT("Líquido Neón"),
    SPOTLIGHT_SWEEP("Foco Cine"),
    FIRE_EMBERS("Brasas Neón"),
    LASER_BEAM("Láser Cut"),
    STARDUST_GALAXY("Galaxia"),
    CHROME_WAVE("Cromo Ondulado"),
    CRT_SCANLINE("Monitor CRT"),
    BLOOD_DRIP("Gota Carmesí"),
    GRAFFITI_SPRAY("Spray Urbano"),
    NEON_FLICKER("Neón Roto"),
    DIAMOND_GLINT("Diamante"),
    CYBER_GRID("Malla Cyber"),
    SMOKE_MIST("Humo Etéreo"),
    GOLD_SPARKLE("Chispa Oro"),
    CINEMATIC_GLOW("Cinematic Lyrics"),
    INVERTED_DIFF("Inverted Bold"),
    FADE("Fundido"),
    POP("Rebote"),
    SLIDE_UP("Deslizar"),
    GLOW("Brillo Neón"),
    NONE("Estático")
}

@Serializable
enum class TextFillStyle(val label: String) {
    SOLID("Sólido"),
    VERTICAL_GRADIENT("Degradado V"),
    HORIZONTAL_GRADIENT("Degradado H"),
    DIAGONAL_GRADIENT("Degradado 45°"),
    TRIPLE_GRADIENT("Tricolor"),
    METALLIC_BEVEL("Metálico"),
    HOLLOW_STROKE("Contorno Hueco"),
    DUAL_NEON_TUBE("Doble Neón")
}

@Serializable
enum class TextBackdropStyle(val label: String) {
    NONE("Sin fondo"),
    GLASS_PILL("Cristal"),
    NEON_FRAME("Marco Neón"),
    TAPE_STRIP("Cinta Urbana"),
    CYBER_BRACKET("Corchete HUD"),
    BRUSH_SWIPE("Trazo Pincel"),
    GRADIENT_BADGE("Etiqueta Pro"),
    UNDERLINE_GLOW("Subrayado Luz")
}

@Serializable
enum class FlameColorPreset(
    val label: String,
    val previewArgb: Long
) {
    ELECTRIC_BLUE("Azul eléctrico", 0xFF1E88FF),
    SKY_BLUE("Celeste", 0xFF38BDF8),
    RED("Rojo", 0xFFFF2436),
    ORANGE("Naranja", 0xFFFF7A00),
    YELLOW("Amarillo", 0xFFFFD600),
    GREEN("Verde", 0xFF00E676),
    VIOLET("Violeta", 0xFFA855F7),
    PINK("Rosa", 0xFFFF2E93),
    WHITE("Blanco", 0xFFF8FAFC),
    MULTICOLOR("Multicolor", 0xFF38BDF8),
    CUSTOM_HEX("HEX", 0xFF00B4FF)
}

object FlameHexCodec {
    fun parseHexToArgb(input: String): Long? {
        val cleaned = input.trim().removePrefix("#").uppercase()
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or (it and 0x00FFFFFFL) }
            else -> null
        }
    }

    fun formatArgbToHex(argb: Long): String {
        val rgb = argb and 0x00FFFFFFL
        return String.format("#%06X", rgb)
    }
}

@Serializable
enum class SubtitlePosition(val label: String, val defaultYPercent: Float) {
    TOP("Superior", 0.20f),
    CENTER("Centro", 0.50f),
    BOTTOM("Inferior", 0.80f)
}

@Serializable
enum class SyncGranularity(val label: String) {
    WORD_BY_WORD("Palabra por palabra"),
    PHRASE_BY_PHRASE("Por frases")
}

@Serializable
enum class SyncEngineType(val label: String) {
    NONE("Sin sincronizar"),
    ONLINE_AI_CLOUD("IA Online (Alineación Vocal)"),
    CUSTOM_SERVER("Servidor Externo"),
    OFFLINE_ACOUSTIC_VAD("Motor Acústico Offline (VAD)"),
    MANUAL("Ajuste Manual / Tap-Sync")
}

@Serializable
enum class SyncPreference(val label: String, val description: String) {
    AUTO("Automático", "Usa IA online si hay red; motor offline/manual sin red"),
    ONLINE_ONLY("Solo Online", "Prioriza siempre el servicio de alineación vocal en la nube"),
    OFFLINE_ONLY("Solo Offline", "Trabaja 100% en el dispositivo con modelos locales o manual")
}

@Serializable
data class CinematicLyricsConfig(
    val enabled: Boolean = false,
    val glowColorArgb: Long = 0xFFFFB52E,
    val glowIntensity: Float = 1.0f,
    val topFont: SubtitleFont = SubtitleFont.CORMORANT_GARAMOND,
    val topFontItalic: Boolean = true,
    val heroFont: SubtitleFont = SubtitleFont.CINZEL,
    val bottomFont: SubtitleFont = SubtitleFont.MR_DAFOE,
    val topSizeRatio: Float = 0.34f,
    val heroSizeScale: Float = 1.0f,
    val bottomSizeRatio: Float = 0.62f,
    val topLetterSpacingEm: Float = 0.14f,
    val heroLetterSpacingEm: Float = 0.08f,
    val bottomLetterSpacingEm: Float = 0.01f,
    val topGapRatio: Float = 0.08f,
    val bottomOverlapRatio: Float = 0.24f,
    val animationSpeed: Float = 1.0f,
    val opacity: Float = 1.0f,
    val blurAmount: Float = 1.0f,
    val manualHighlightsByPhraseId: Map<String, List<Int>> = emptyMap()
) {
    companion object {
        const val DEMO_PHRASE_KEY = "__demo__"
        const val WARM_WHITE_ARGB = 0xFFFFF9E8L
        const val GOLDEN_GLOW_ARGB = 0xFFFFB52EL
        const val RED_GLOW_ARGB = 0xFFFF2A3BL
        const val BLUE_GLOW_ARGB = 0xFF2DA8FFL
        const val WHITE_GLOW_ARGB = 0xFFFFF9E8L
    }
}

@Serializable
data class InvertedBoldConfig(
    val enabled: Boolean = false,
    val invertEnabled: Boolean = true,
    val invertIntensity: Float = 1.0f,
    val horizontalScale: Float = 1.42f,
    val letterSpacingEm: Float = -0.03f,
    val sizeScale: Float = 1.0f,
    val wordsPerGroup: Int = 1
) {
    companion object {
        const val PURE_WHITE_ARGB = 0xFFFFFFFFL
        const val DEFAULT_HORIZONTAL_SCALE = 1.42f
        const val DEFAULT_LETTER_SPACING_EM = -0.03f
        const val MIN_WORDS = 1
        const val MAX_WORDS = 5
    }
}

@Serializable
data class SubtitleStyle(
    val preset: SubtitlePreset = SubtitlePreset.KARAOKE,
    val font: SubtitleFont = SubtitleFont.SPACE_GROTESK,
    val primaryColorArgb: Long = 0xFFFFFFFF,
    val highlightColorArgb: Long = 0xFF38BDF8,
    val outlineEnabled: Boolean = true,
    val outlineColorArgb: Long = 0xFF000000,
    val outlineWidthDp: Float = 4f,
    val shadowEnabled: Boolean = true,
    val shadowColorArgb: Long = 0xCC007BFF,
    val shadowRadiusDp: Float = 10f,
    val animation: SubtitleAnimation = SubtitleAnimation.GLOW,
    val position: SubtitlePosition = SubtitlePosition.BOTTOM,
    val verticalOffsetPercent: Float = 0.78f,
    val fontSizeSp: Float = 36f,
    val uppercase: Boolean = false,
    val showSpanishSubtitle: Boolean = true,
    val spanishColorArgb: Long = 0xFFBAE6FD,
    val flameEnabled: Boolean = false,
    val flameColorPreset: FlameColorPreset = FlameColorPreset.ELECTRIC_BLUE,
    val flameCustomHexArgb: Long = 0xFF00B4FF,
    val flameIntensity: Float = 1.05f,
    val flameSpeed: Float = 1.0f,
    val accentColorArgb: Long = 0xFF38BDF8,
    val textFillStyle: TextFillStyle = TextFillStyle.SOLID,
    val backdropStyle: TextBackdropStyle = TextBackdropStyle.NONE,
    val extrude3dDepthDp: Float = 0f,
    val skewX: Float = 0f,
    val letterSpacingEm: Float = 0.02f,
    val effectSpeed: Float = 1.0f,
    val cinematicLyrics: CinematicLyricsConfig = CinematicLyricsConfig(),
    val invertedBold: InvertedBoldConfig = InvertedBoldConfig()
) {
    val isFlameProActive: Boolean
        get() = flameEnabled || preset == SubtitlePreset.FLAME_TEXT_PRO || animation == SubtitleAnimation.FLAME_PRO

    val isCinematicLyricsActive: Boolean
        get() = cinematicLyrics.enabled ||
            preset == SubtitlePreset.CINEMATIC_LYRICS ||
            animation == SubtitleAnimation.CINEMATIC_GLOW

    val isInvertedBoldActive: Boolean
        get() = invertedBold.enabled ||
            preset == SubtitlePreset.INVERTED_BOLD ||
            animation == SubtitleAnimation.INVERTED_DIFF

    val hasContinuousVisualEffect: Boolean
        get() = isFlameProActive ||
            isCinematicLyricsActive ||
            isInvertedBoldActive ||
            animation == SubtitleAnimation.GLITCH_RGB ||
            animation == SubtitleAnimation.ELECTRIC_LIGHTNING ||
            animation == SubtitleAnimation.CHROME_SHINE ||
            animation == SubtitleAnimation.NEON_PULSE ||
            animation == SubtitleAnimation.WAVE_FLOAT ||
            animation == SubtitleAnimation.HOLOGRAM_SCAN ||
            animation == SubtitleAnimation.RAINBOW_FLOW ||
            animation == SubtitleAnimation.GOLD_LUXURY ||
            animation == SubtitleAnimation.VHS_RETRO ||
            animation == SubtitleAnimation.ECHO_TRAIL ||
            animation == SubtitleAnimation.SHAKE_BASS ||
            animation == SubtitleAnimation.ICE_FROST ||
            animation == SubtitleAnimation.MATRIX_RAIN ||
            animation == SubtitleAnimation.COMIC_HALFTONE ||
            animation == SubtitleAnimation.MIRROR_REFLECT ||
            animation == SubtitleAnimation.LIQUID_MELT ||
            animation == SubtitleAnimation.SPOTLIGHT_SWEEP ||
            animation == SubtitleAnimation.FIRE_EMBERS ||
            animation == SubtitleAnimation.LASER_BEAM ||
            animation == SubtitleAnimation.STARDUST_GALAXY ||
            animation == SubtitleAnimation.CHROME_WAVE ||
            animation == SubtitleAnimation.CRT_SCANLINE ||
            animation == SubtitleAnimation.BLOOD_DRIP ||
            animation == SubtitleAnimation.GRAFFITI_SPRAY ||
            animation == SubtitleAnimation.NEON_FLICKER ||
            animation == SubtitleAnimation.DIAMOND_GLINT ||
            animation == SubtitleAnimation.CYBER_GRID ||
            animation == SubtitleAnimation.SMOKE_MIST ||
            animation == SubtitleAnimation.GOLD_SPARKLE

    companion object {
        fun forPreset(preset: SubtitlePreset): SubtitleStyle = when (preset) {
            SubtitlePreset.FLAME_TEXT_PRO -> SubtitleStyle(
                preset = SubtitlePreset.FLAME_TEXT_PRO,
                font = SubtitleFont.BEBAS_NEUE,
                primaryColorArgb = 0xFFB2ECFF,
                highlightColorArgb = 0xFF2176F7,
                outlineEnabled = true,
                outlineColorArgb = 0xFF050C1B,
                outlineWidthDp = 3.2f,
                shadowEnabled = true,
                shadowColorArgb = 0xE6020714,
                shadowRadiusDp = 9f,
                animation = SubtitleAnimation.FLAME_PRO,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.48f,
                fontSizeSp = 44f,
                uppercase = true,
                flameEnabled = true,
                flameColorPreset = FlameColorPreset.ELECTRIC_BLUE,
                flameCustomHexArgb = 0xFF00B4FF,
                flameIntensity = 1.0f,
                flameSpeed = 1.0f
            )
            SubtitlePreset.CYBER_GLITCH -> SubtitleStyle(
                preset = SubtitlePreset.CYBER_GLITCH,
                font = SubtitleFont.ORBITRON,
                primaryColorArgb = 0xFFF8FAFC,
                highlightColorArgb = 0xFF00F0FF,
                outlineEnabled = true,
                outlineColorArgb = 0xFF040814,
                outlineWidthDp = 3.5f,
                shadowEnabled = true,
                shadowColorArgb = 0xCCFF0055,
                shadowRadiusDp = 10f,
                animation = SubtitleAnimation.GLITCH_RGB,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.54f,
                fontSizeSp = 36f,
                uppercase = true,
                flameEnabled = false
            )
            SubtitlePreset.STORM_ELECTRIC -> SubtitleStyle(
                preset = SubtitlePreset.STORM_ELECTRIC,
                font = SubtitleFont.ANTON,
                primaryColorArgb = 0xFFE0F7FF,
                highlightColorArgb = 0xFF38BDF8,
                outlineEnabled = true,
                outlineColorArgb = 0xFF040B1C,
                outlineWidthDp = 4.2f,
                shadowEnabled = true,
                shadowColorArgb = 0xE60094FF,
                shadowRadiusDp = 14f,
                animation = SubtitleAnimation.ELECTRIC_LIGHTNING,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.52f,
                fontSizeSp = 42f,
                uppercase = true,
                flameEnabled = false
            )
            SubtitlePreset.CHROME_LUXE -> SubtitleStyle(
                preset = SubtitlePreset.CHROME_LUXE,
                font = SubtitleFont.OSWALD,
                primaryColorArgb = 0xFFF8FAFC,
                highlightColorArgb = 0xFF94A3B8,
                outlineEnabled = true,
                outlineColorArgb = 0xFF0B1120,
                outlineWidthDp = 3.6f,
                shadowEnabled = true,
                shadowColorArgb = 0xE6000000,
                shadowRadiusDp = 10f,
                animation = SubtitleAnimation.CHROME_SHINE,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.55f,
                fontSizeSp = 42f,
                uppercase = true,
                flameEnabled = false
            )
            SubtitlePreset.SYNTHWAVE_NEON -> SubtitleStyle(
                preset = SubtitlePreset.SYNTHWAVE_NEON,
                font = SubtitleFont.RIGHTEOUS,
                primaryColorArgb = 0xFFFFE4F5,
                highlightColorArgb = 0xFFFF2E93,
                outlineEnabled = true,
                outlineColorArgb = 0xFF2A0622,
                outlineWidthDp = 3.0f,
                shadowEnabled = true,
                shadowColorArgb = 0xE6FF2E93,
                shadowRadiusDp = 16f,
                animation = SubtitleAnimation.NEON_PULSE,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.54f,
                fontSizeSp = 40f,
                uppercase = false,
                flameEnabled = false
            )
            SubtitlePreset.AESTHETIC_WAVE -> SubtitleStyle(
                preset = SubtitlePreset.AESTHETIC_WAVE,
                font = SubtitleFont.PACIFICO,
                primaryColorArgb = 0xFFFFF7FE,
                highlightColorArgb = 0xFFC084FC,
                outlineEnabled = true,
                outlineColorArgb = 0xB3160A2B,
                outlineWidthDp = 2.4f,
                shadowEnabled = true,
                shadowColorArgb = 0xCCA855F7,
                shadowRadiusDp = 12f,
                animation = SubtitleAnimation.WAVE_FLOAT,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.62f,
                fontSizeSp = 38f,
                uppercase = false,
                flameEnabled = false
            )
            SubtitlePreset.RETRO_ARCADE -> SubtitleStyle(
                preset = SubtitlePreset.RETRO_ARCADE,
                font = SubtitleFont.PRESS_START_2P,
                primaryColorArgb = 0xFFFEF08A,
                highlightColorArgb = 0xFF00E676,
                outlineEnabled = true,
                outlineColorArgb = 0xFF090D16,
                outlineWidthDp = 3.8f,
                shadowEnabled = true,
                shadowColorArgb = 0xE6000000,
                shadowRadiusDp = 4f,
                animation = SubtitleAnimation.TYPEWRITER,
                position = SubtitlePosition.BOTTOM,
                verticalOffsetPercent = 0.78f,
                fontSizeSp = 24f,
                uppercase = true,
                flameEnabled = false
            )
            SubtitlePreset.KARAOKE -> SubtitleStyle(
                preset = SubtitlePreset.KARAOKE,
                font = SubtitleFont.SPACE_GROTESK,
                primaryColorArgb = 0xFFD9E6FF,
                highlightColorArgb = 0xFF00E5FF,
                outlineEnabled = true,
                outlineColorArgb = 0xFF030712,
                outlineWidthDp = 4.5f,
                shadowEnabled = true,
                shadowColorArgb = 0xCC007BFF,
                shadowRadiusDp = 12f,
                animation = SubtitleAnimation.GLOW,
                position = SubtitlePosition.BOTTOM,
                verticalOffsetPercent = 0.78f,
                fontSizeSp = 38f,
                uppercase = false,
                flameEnabled = false
            )
            SubtitlePreset.CINEMATIC_LYRICS -> SubtitleStyle(
                preset = SubtitlePreset.CINEMATIC_LYRICS,
                font = SubtitleFont.CINZEL,
                primaryColorArgb = CinematicLyricsConfig.WARM_WHITE_ARGB,
                highlightColorArgb = CinematicLyricsConfig.GOLDEN_GLOW_ARGB,
                outlineEnabled = false,
                outlineColorArgb = 0xFF000000,
                outlineWidthDp = 0f,
                shadowEnabled = true,
                shadowColorArgb = 0xCCFFB52E,
                shadowRadiusDp = 16f,
                animation = SubtitleAnimation.CINEMATIC_GLOW,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.50f,
                fontSizeSp = 48f,
                uppercase = false,
                flameEnabled = false,
                letterSpacingEm = 0.08f,
                cinematicLyrics = CinematicLyricsConfig(
                    enabled = true,
                    glowColorArgb = CinematicLyricsConfig.GOLDEN_GLOW_ARGB,
                    glowIntensity = 1.0f,
                    topFont = SubtitleFont.CORMORANT_GARAMOND,
                    topFontItalic = true,
                    heroFont = SubtitleFont.CINZEL,
                    bottomFont = SubtitleFont.MR_DAFOE,
                    topSizeRatio = 0.34f,
                    heroSizeScale = 1.0f,
                    bottomSizeRatio = 0.62f,
                    topLetterSpacingEm = 0.14f,
                    heroLetterSpacingEm = 0.08f,
                    bottomLetterSpacingEm = 0.01f,
                    topGapRatio = 0.08f,
                    bottomOverlapRatio = 0.24f,
                    animationSpeed = 1.0f,
                    opacity = 1.0f,
                    blurAmount = 1.0f
                )
            )
            SubtitlePreset.INVERTED_BOLD -> SubtitleStyle(
                preset = SubtitlePreset.INVERTED_BOLD,
                font = SubtitleFont.ARCHIVO_BLACK,
                primaryColorArgb = InvertedBoldConfig.PURE_WHITE_ARGB,
                highlightColorArgb = InvertedBoldConfig.PURE_WHITE_ARGB,
                outlineEnabled = false,
                outlineColorArgb = 0xFF000000,
                outlineWidthDp = 0f,
                shadowEnabled = false,
                shadowColorArgb = 0x00000000,
                shadowRadiusDp = 0f,
                animation = SubtitleAnimation.INVERTED_DIFF,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.50f,
                fontSizeSp = 40f,
                uppercase = true,
                flameEnabled = false,
                letterSpacingEm = InvertedBoldConfig.DEFAULT_LETTER_SPACING_EM,
                accentColorArgb = 0xFFFFFFFF,
                textFillStyle = TextFillStyle.SOLID,
                backdropStyle = TextBackdropStyle.NONE,
                invertedBold = InvertedBoldConfig(
                    enabled = true,
                    invertEnabled = true,
                    invertIntensity = 1.0f,
                    horizontalScale = InvertedBoldConfig.DEFAULT_HORIZONTAL_SCALE,
                    letterSpacingEm = InvertedBoldConfig.DEFAULT_LETTER_SPACING_EM,
                    sizeScale = 1.0f,
                    wordsPerGroup = 1
                )
            )
            SubtitlePreset.CINEMATIC -> SubtitleStyle(
                preset = SubtitlePreset.CINEMATIC,
                font = SubtitleFont.CINZEL,
                primaryColorArgb = 0xFFF8FAFC,
                highlightColorArgb = 0xFFBAE6FD,
                outlineEnabled = false,
                outlineColorArgb = 0xFF000000,
                outlineWidthDp = 1.5f,
                shadowEnabled = true,
                shadowColorArgb = 0xE6000000,
                shadowRadiusDp = 10f,
                animation = SubtitleAnimation.FADE,
                position = SubtitlePosition.BOTTOM,
                verticalOffsetPercent = 0.84f,
                fontSizeSp = 30f,
                uppercase = true,
                flameEnabled = false
            )
            SubtitlePreset.MINIMAL -> SubtitleStyle(
                preset = SubtitlePreset.MINIMAL,
                font = SubtitleFont.PLUS_JAKARTA_SANS,
                primaryColorArgb = 0xFFE2E8F0,
                highlightColorArgb = 0xFFFFFFFF,
                outlineEnabled = false,
                outlineColorArgb = 0xFF000000,
                outlineWidthDp = 0f,
                shadowEnabled = true,
                shadowColorArgb = 0xB3000000,
                shadowRadiusDp = 6f,
                animation = SubtitleAnimation.SLIDE_UP,
                position = SubtitlePosition.BOTTOM,
                verticalOffsetPercent = 0.80f,
                fontSizeSp = 32f,
                uppercase = false,
                flameEnabled = false
            )
            SubtitlePreset.TIKTOK -> SubtitleStyle(
                preset = SubtitlePreset.TIKTOK,
                font = SubtitleFont.BEBAS_NEUE,
                primaryColorArgb = 0xFFFFFFFF,
                highlightColorArgb = 0xFF38BDF8,
                outlineEnabled = true,
                outlineColorArgb = 0xFF000000,
                outlineWidthDp = 6.5f,
                shadowEnabled = true,
                shadowColorArgb = 0xCC000000,
                shadowRadiusDp = 8f,
                animation = SubtitleAnimation.POP,
                position = SubtitlePosition.CENTER,
                verticalOffsetPercent = 0.56f,
                fontSizeSp = 46f,
                uppercase = true,
                flameEnabled = false
            )
        }
    }
}

@Serializable
data class WordTiming(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val confidence: Float = 1f
)

@Serializable
data class LyricPhrase(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val words: List<WordTiming> = emptyList(),
    val confidence: Float = 1f,
    val warning: String? = null,
    val translationText: String? = null,
    val translationWords: List<WordTiming> = emptyList()
)

@Serializable
enum class DiagnosticSeverity { INFO, WARNING, ERROR }

@Serializable
data class SyncDiagnostic(
    val severity: DiagnosticSeverity,
    val title: String,
    val detail: String,
    val phraseIndex: Int? = null
)

@Serializable
data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val videoUri: String? = null,
    val videoDisplayName: String? = null,
    val videoDurationMs: Long = 0L,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val useOriginalAudio: Boolean = true,
    val audioUri: String? = null,
    val audioDisplayName: String? = null,
    val audioDurationMs: Long = 0L,
    val backgroundImageUri: String? = null,
    val backgroundImageDisplayName: String? = null,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val rawLyrics: String = "",
    val spanishLyrics: String = "",
    val syncGranularity: SyncGranularity = SyncGranularity.WORD_BY_WORD,
    val phrases: List<LyricPhrase> = emptyList(),
    val syncEngineUsed: SyncEngineType = SyncEngineType.NONE,
    val syncDiagnostics: List<SyncDiagnostic> = emptyList(),
    val subtitleStyle: SubtitleStyle = SubtitleStyle.forPreset(SubtitlePreset.KARAOKE),
    val ownerUid: String = "",
    val aspectRatio: AspectRatioFormat = AspectRatioFormat.VERTICAL_9_16,
    val exportQuality: ExportQuality = ExportQuality.FULL_HD_1080P,
    val videoFitMode: VideoFitMode = VideoFitMode.CROP_FILL,
    val audioVolumePercent: Float = 1.0f,
    val audioFadeInMs: Long = 0L,
    val audioFadeOutMs: Long = 0L,
    val lastExportPath: String? = null
) {
    val effectiveAudioUri: String?
        get() = if (useOriginalAudio) videoUri else audioUri

    val rawDurationMs: Long
        get() = when {
            !useOriginalAudio && audioDurationMs > 0L -> audioDurationMs
            videoDurationMs > 0L -> videoDurationMs
            audioDurationMs > 0L -> audioDurationMs
            else -> 0L
        }

    val resolvedTrimStartMs: Long
        get() = if (rawDurationMs > 0L) {
            trimStartMs.coerceIn(0L, (rawDurationMs - 500L).coerceAtLeast(0L))
        } else {
            trimStartMs.coerceAtLeast(0L)
        }

    val resolvedTrimEndMs: Long
        get() = when {
            rawDurationMs <= 0L -> trimEndMs.coerceAtLeast(0L)
            trimEndMs <= resolvedTrimStartMs -> rawDurationMs
            else -> trimEndMs.coerceIn((resolvedTrimStartMs + 500L).coerceAtMost(rawDurationMs), rawDurationMs)
        }

    val isTrimmed: Boolean
        get() = rawDurationMs > 0L && (resolvedTrimStartMs > 0L || resolvedTrimEndMs < rawDurationMs)

    val effectiveDurationMs: Long
        get() = if (rawDurationMs > 0L) {
            (resolvedTrimEndMs - resolvedTrimStartMs).coerceAtLeast(500L)
        } else {
            0L
        }

    val totalWordCount: Int
        get() = phrases.sumOf { phrase ->
            if (phrase.words.isNotEmpty()) phrase.words.size
            else phrase.text.split(Regex("\\s+")).count { it.isNotBlank() }
        }

    val isSynced: Boolean
        get() = phrases.isNotEmpty() && syncEngineUsed != SyncEngineType.NONE

    val primaryLyricLines: List<String>
        get() = rawLyrics.ifBlank { spanishLyrics }
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

    val hasLyricsSyncMismatch: Boolean
        get() {
            if (phrases.isEmpty()) return false
            val lines = primaryLyricLines
            if (lines.isEmpty()) return false
            if (phrases.size != lines.size) return true
            return phrases.indices.any { idx ->
                phrases[idx].text.trim() != lines[idx]
            }
        }

    val canUpdateSyncedTextsKeepingTiming: Boolean
        get() = hasLyricsSyncMismatch && phrases.size == primaryLyricLines.size
}

@Serializable
data class AppSettings(
    val syncPreference: SyncPreference = SyncPreference.AUTO,
    val defaultQuality: ExportQuality = ExportQuality.FULL_HD_1080P,
    val defaultAspectRatio: AspectRatioFormat = AspectRatioFormat.VERTICAL_9_16,
    val autoSaveEnabled: Boolean = true,
    val customAlignmentServerUrl: String = "",
    val favoriteStyleIds: List<String> = emptyList(),
    val recentStyleIds: List<String> = emptyList(),
    val githubRepoSlug: String = ""
)

@Serializable
data class CustomSubtitlePreset(
    val id: String,
    val name: String,
    val style: SubtitleStyle,
    val createdAt: Long = System.currentTimeMillis()
)

