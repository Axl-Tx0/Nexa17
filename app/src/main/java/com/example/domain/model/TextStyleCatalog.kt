package com.example.domain.model

enum class TextStyleCategory(val label: String) {
    FUEGO("Fuego"),
    NEON("Neón"),
    GLITCH("Glitch"),
    ELECTRICO("Eléctrico"),
    METAL_3D("Metal 3D"),
    URBANO("Urbano"),
    AESTHETIC("Aesthetic"),
    CINE("Cine"),
    ARCADE("Arcade"),
    VIRAL("Viral"),
    GALAXIA("Galaxia"),
    TERROR("Terror"),
    LUJO("Lujo"),
    DEPORTE("Deporte")
}

data class TextStyleTemplate(
    val id: String,
    val name: String,
    val category: TextStyleCategory,
    val previewAccentArgb: Long,
    val style: SubtitleStyle
)

private data class StudioPalette(
    val label: String,
    val primary: Long,
    val highlight: Long,
    val accent: Long,
    val outline: Long = 0xFF050914
)

private data class LookArchetype(
    val tag: String,
    val fill: TextFillStyle,
    val backdrop: TextBackdropStyle,
    val extrude3d: Float = 0f,
    val skewX: Float = 0f,
    val letterSpacing: Float = 0.02f,
    val outlineW: Float = 3.4f,
    val upper: Boolean = true,
    val speed: Float = 1.0f
)

private data class CategoryRecipe(
    val category: TextStyleCategory,
    val prefix: String,
    val fonts: List<SubtitleFont>,
    val animations: List<SubtitleAnimation>,
    val palettes: List<StudioPalette>,
    val looks: List<LookArchetype>,
    val defaultPreset: SubtitlePreset = SubtitlePreset.KARAOKE,
    val position: SubtitlePosition = SubtitlePosition.CENTER,
    val yPercent: Float = 0.54f,
    val baseSizeSp: Float = 40f,
    val isFlameCategory: Boolean = false
)

/**
 * Curated studio library of 1,050+ distinct subtitle text styles across 14 categories,
 * utilizing all 79 bundled Google Fonts, all 36 procedural Canvas animation engines,
 * 8 text fill modes, 8 backdrop styles, 3D extrusion, kinetic skew, and all 11 Flame Text Pro modes.
 */
object NexaTextStyleCatalog {

    private val flameColorCycle = listOf(
        FlameColorPreset.ELECTRIC_BLUE to 0xFF1E88FF,
        FlameColorPreset.SKY_BLUE to 0xFF38BDF8,
        FlameColorPreset.RED to 0xFFFF2436,
        FlameColorPreset.ORANGE to 0xFFFF7A00,
        FlameColorPreset.YELLOW to 0xFFFFD600,
        FlameColorPreset.GREEN to 0xFF00E676,
        FlameColorPreset.VIOLET to 0xFFA855F7,
        FlameColorPreset.PINK to 0xFFFF2E93,
        FlameColorPreset.WHITE to 0xFFF8FAFC,
        FlameColorPreset.MULTICOLOR to 0xFF00E5FF,
        FlameColorPreset.CUSTOM_HEX to 0xFF00FFC8,
        FlameColorPreset.CUSTOM_HEX to 0xFFFF4D6D,
        FlameColorPreset.CUSTOM_HEX to 0xFF84CC16,
        FlameColorPreset.CUSTOM_HEX to 0xFF6366F1,
        FlameColorPreset.CUSTOM_HEX to 0xFFF59E0B
    )

    private val recipes: List<CategoryRecipe> = listOf(
        // 1. FUEGO
        CategoryRecipe(
            category = TextStyleCategory.FUEGO,
            prefix = "Llama",
            fonts = listOf(
                SubtitleFont.BEBAS_NEUE, SubtitleFont.TEKO, SubtitleFont.ANTON, SubtitleFont.STAATLICHES,
                SubtitleFont.RUBIK_BURNED, SubtitleFont.OSWALD, SubtitleFont.BLACK_OPS_ONE, SubtitleFont.METAL_MANIA,
                SubtitleFont.BIG_SHOULDERS_DISPLAY, SubtitleFont.FJALLA_ONE, SubtitleFont.RUSSO_ONE, SubtitleFont.PERMANENT_MARKER
            ),
            animations = listOf(
                SubtitleAnimation.FLAME_PRO, SubtitleAnimation.FIRE_EMBERS, SubtitleAnimation.FLAME_PRO,
                SubtitleAnimation.SHAKE_BASS, SubtitleAnimation.SMOKE_MIST
            ),
            palettes = listOf(
                StudioPalette("Azul Pro", 0xFFB2ECFF, 0xFF2176F7, 0xFF00E5FF, 0xFF050C1B),
                StudioPalette("Celeste", 0xFFE0F7FF, 0xFF38BDF8, 0xFF7DD3FC, 0xFF041426),
                StudioPalette("Infierno", 0xFFFFE4D6, 0xFFFF2436, 0xFFFF7A00, 0xFF1A0406),
                StudioPalette("Solar", 0xFFFFF4CC, 0xFFFF7A00, 0xFFFACC15, 0xFF1F0C02),
                StudioPalette("Dorado", 0xFFFFFCE0, 0xFFFFD600, 0xFFFF9500, 0xFF1C1302),
                StudioPalette("Tóxico", 0xFFDCFFE8, 0xFF00E676, 0xFF84CC16, 0xFF041A0C),
                StudioPalette("Amatista", 0xFFF3E8FF, 0xFFA855F7, 0xFFEC4899, 0xFF160524),
                StudioPalette("Fucsia", 0xFFFFE4F5, 0xFFFF2E93, 0xFFFF6B9D, 0xFF210514),
                StudioPalette("Espectral", 0xFFFFFFFF, 0xFFE2E8F0, 0xFF94A3B8, 0xFF090D16),
                StudioPalette("Prisma", 0xFFF0FBFF, 0xFF38BDF8, 0xFFFF2E93, 0xFF050B18),
                StudioPalette("Turquesa", 0xFFD9FFF7, 0xFF00FFC8, 0xFF0EA5E9, 0xFF031B1C),
                StudioPalette("Magma", 0xFFFFEDD5, 0xFFEF4444, 0xFFF59E0B, 0xFF1F0705)
            ),
            looks = listOf(
                LookArchetype("Pro", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.NONE, 0f, 0f, 0.032f, 3.2f, true, 1.0f),
                LookArchetype("Turbo", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.NONE, 3f, -0.10f, 0.035f, 3.6f, true, 1.25f),
                LookArchetype("3D", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.UNDERLINE_GLOW, 5f, 0f, 0.04f, 3.8f, true, 1.1f),
                LookArchetype("Marco", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.NEON_FRAME, 0f, 0f, 0.03f, 3.0f, true, 0.95f),
                LookArchetype("Intenso", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.BRUSH_SWIPE, 4f, -0.06f, 0.04f, 4.0f, true, 1.35f)
            ),
            defaultPreset = SubtitlePreset.FLAME_TEXT_PRO,
            baseSizeSp = 44f,
            isFlameCategory = true
        ),

        // 2. NEÓN
        CategoryRecipe(
            category = TextStyleCategory.NEON,
            prefix = "Neón",
            fonts = listOf(
                SubtitleFont.RIGHTEOUS, SubtitleFont.MONOTON, SubtitleFont.AUDIOWIDE, SubtitleFont.YELLOWTAIL,
                SubtitleFont.SYNE, SubtitleFont.ORBITRON, SubtitleFont.PACIFICO, SubtitleFont.CHAKRA_PETCH,
                SubtitleFont.SYNCOPATE, SubtitleFont.EXO_2, SubtitleFont.SATISFY, SubtitleFont.GOLDMAN,
                SubtitleFont.POPPINS
            ),
            animations = listOf(
                SubtitleAnimation.NEON_PULSE, SubtitleAnimation.NEON_FLICKER, SubtitleAnimation.LASER_BEAM,
                SubtitleAnimation.LIQUID_MELT, SubtitleAnimation.MIRROR_REFLECT
            ),
            palettes = listOf(
                StudioPalette("Synth Rosa", 0xFFFFE4F5, 0xFFFF2E93, 0xFFA855F7, 0xFF26051D),
                StudioPalette("Cian Tubo", 0xFFE0FFFF, 0xFF00F0FF, 0xFF2563EB, 0xFF031A24),
                StudioPalette("Lima Láser", 0xFFECFFCE, 0xFF39FF14, 0xFF00E5FF, 0xFF071F04),
                StudioPalette("Ultravioleta", 0xFFF3E8FF, 0xFFA855F7, 0xFF38BDF8, 0xFF18052E),
                StudioPalette("Miami", 0xFFFFF0D9, 0xFFFF5E7E, 0xFF00E5FF, 0xFF240915),
                StudioPalette("Sakura", 0xFFFFEBF5, 0xFFF472B6, 0xFFFDE047, 0xFF26091B),
                StudioPalette("Ácido", 0xFFF7FEE7, 0xFF84CC16, 0xFF22D3EE, 0xFF0B1C04),
                StudioPalette("Eléctrico", 0xFFE0F2FE, 0xFF2563EB, 0xFF00F0FF, 0xFF040F2B),
                StudioPalette("Coral", 0xFFFFF1E6, 0xFFFF6B35, 0xFFFF2E93, 0xFF290E05),
                StudioPalette("Menta", 0xFFCCFBF1, 0xFF14B8A6, 0xFF38BDF8, 0xFF04211E),
                StudioPalette("Sol", 0xFFFEF9C3, 0xFFFACC15, 0xFFFF5E7E, 0xFF241B03),
                StudioPalette("Magenta", 0xFFFDF2F8, 0xFFE879F9, 0xFF6366F1, 0xFF1E0624)
            ),
            looks = listOf(
                LookArchetype("Tubo", TextFillStyle.DUAL_NEON_TUBE, TextBackdropStyle.NONE, 0f, 0f, 0.04f, 3.0f, true, 1.0f),
                LookArchetype("Hueco", TextFillStyle.HOLLOW_STROKE, TextBackdropStyle.NEON_FRAME, 0f, -0.06f, 0.06f, 2.8f, true, 1.15f),
                LookArchetype("Club", TextFillStyle.HORIZONTAL_GRADIENT, TextBackdropStyle.UNDERLINE_GLOW, 3f, 0f, 0.03f, 3.2f, false, 1.0f),
                LookArchetype("Cyber", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.CYBER_BRACKET, 0f, -0.10f, 0.05f, 3.0f, true, 1.2f),
                LookArchetype("Cristal", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.GLASS_PILL, 2f, 0f, 0.03f, 2.8f, false, 0.9f)
            ),
            defaultPreset = SubtitlePreset.SYNTHWAVE_NEON,
            baseSizeSp = 38f
        ),

        // 3. GLITCH
        CategoryRecipe(
            category = TextStyleCategory.GLITCH,
            prefix = "Glitch",
            fonts = listOf(
                SubtitleFont.RUBIK_GLITCH, SubtitleFont.ORBITRON, SubtitleFont.AUDIOWIDE, SubtitleFont.CHAKRA_PETCH,
                SubtitleFont.BLACK_OPS_ONE, SubtitleFont.SYNE_MONO, SubtitleFont.VT323, SubtitleFont.RAJDHANI,
                SubtitleFont.ARCHIVO_BLACK, SubtitleFont.MICHROMA, SubtitleFont.STAATLICHES, SubtitleFont.GOLDMAN
            ),
            animations = listOf(
                SubtitleAnimation.GLITCH_RGB, SubtitleAnimation.VHS_RETRO, SubtitleAnimation.HOLOGRAM_SCAN,
                SubtitleAnimation.CRT_SCANLINE, SubtitleAnimation.CYBER_GRID
            ),
            palettes = listOf(
                StudioPalette("Cyber RGB", 0xFFF8FAFC, 0xFF00F0FF, 0xFFFF0055, 0xFF040814),
                StudioPalette("Error 404", 0xFFFFE4E6, 0xFFFF1744, 0xFF00E5FF, 0xFF140307),
                StudioPalette("VHS 94", 0xFFF1F5F9, 0xFFFF3355, 0xFF00D9FF, 0xFF0B0E17),
                StudioPalette("Holo Cian", 0xFFE0FFFF, 0xFF00E5FF, 0xFF6366F1, 0xFF031926),
                StudioPalette("Vapor", 0xFFFFE6FA, 0xFFEC4899, 0xFF22D3EE, 0xFF1A071E),
                StudioPalette("Señal Verde", 0xFFDCFCE7, 0xFF22C55E, 0xFF00F0FF, 0xFF03170B),
                StudioPalette("Estática", 0xFFE2E8F0, 0xFF94A3B8, 0xFF38BDF8, 0xFF050810),
                StudioPalette("Neón Rojo", 0xFFFEE2E2, 0xFFEF4444, 0xFFFACC15, 0xFF1A0404),
                StudioPalette("Violeta HUD", 0xFFF3E8FF, 0xFFA855F7, 0xFF00F0FF, 0xFF120424),
                StudioPalette("Ámbar CRT", 0xFFFFF4CC, 0xFFFFB000, 0xFFFF5722, 0xFF170C02),
                StudioPalette("Plasma", 0xFFE0F2FE, 0xFF38BDF8, 0xFFE879F9, 0xFF040D1F),
                StudioPalette("Fósforo", 0xFFECFFCE, 0xFF84CC16, 0xFF14B8A6, 0xFF071704)
            ),
            looks = listOf(
                LookArchetype("Split", TextFillStyle.SOLID, TextBackdropStyle.NONE, 0f, 0f, 0.04f, 3.4f, true, 1.0f),
                LookArchetype("HUD", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.CYBER_BRACKET, 0f, -0.08f, 0.06f, 2.8f, true, 1.2f),
                LookArchetype("Hueco", TextFillStyle.HOLLOW_STROKE, TextBackdropStyle.NONE, 0f, 0f, 0.05f, 2.6f, true, 1.1f),
                LookArchetype("Tape", TextFillStyle.HORIZONTAL_GRADIENT, TextBackdropStyle.TAPE_STRIP, 2f, -0.05f, 0.03f, 3.2f, true, 0.9f),
                LookArchetype("Marco", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.NEON_FRAME, 3f, 0f, 0.04f, 3.4f, true, 1.3f)
            ),
            defaultPreset = SubtitlePreset.CYBER_GLITCH,
            baseSizeSp = 36f
        ),

        // 4. ELÉCTRICO Y HIELO
        CategoryRecipe(
            category = TextStyleCategory.ELECTRICO,
            prefix = "Volt",
            fonts = listOf(
                SubtitleFont.ANTON, SubtitleFont.RUSSO_ONE, SubtitleFont.BEBAS_NEUE, SubtitleFont.TEKO,
                SubtitleFont.OSWALD, SubtitleFont.BUNGEE, SubtitleFont.BUNGEE_INLINE, SubtitleFont.ARCHIVO_BLACK,
                SubtitleFont.SAIRA_CONDENSED, SubtitleFont.KANIT, SubtitleFont.GOLDMAN, SubtitleFont.SQUADA_ONE,
                SubtitleFont.TOURNEY
            ),
            animations = listOf(
                SubtitleAnimation.ELECTRIC_LIGHTNING, SubtitleAnimation.ICE_FROST, SubtitleAnimation.DIAMOND_GLINT,
                SubtitleAnimation.LASER_BEAM, SubtitleAnimation.SHAKE_BASS
            ),
            palettes = listOf(
                StudioPalette("Tormenta", 0xFFE0F7FF, 0xFF38BDF8, 0xFF1D4ED8, 0xFF040B1C),
                StudioPalette("Tesla", 0xFFE6FFFF, 0xFF00F0FF, 0xFF0EA5E9, 0xFF02111F),
                StudioPalette("Ártico", 0xFFFFFFFF, 0xFF7DD3FC, 0xFF0284C7, 0xFF071D36),
                StudioPalette("Rayo Morado", 0xFFF3E8FF, 0xFFA855F7, 0xFF6366F1, 0xFF140529),
                StudioPalette("Alto Voltaje", 0xFFFFE4E6, 0xFFFF2436, 0xFFFF7A00, 0xFF1F0307),
                StudioPalette("Trueno Oro", 0xFFFFFCE0, 0xFFFACC15, 0xFFEA580C, 0xFF1C1402),
                StudioPalette("Plasma Verde", 0xFFDCFFE8, 0xFF00E676, 0xFF06B6D4, 0xFF031C0D),
                StudioPalette("Glaciar", 0xFFECFEFF, 0xFF2DD4BF, 0xFF38BDF8, 0xFF042624),
                StudioPalette("Diamante", 0xFFF8FAFC, 0xFFA5F3FC, 0xFF818CF8, 0xFF061529),
                StudioPalette("Cobalto", 0xFFDBEAFE, 0xFF2563EB, 0xFF00E5FF, 0xFF030A1F),
                StudioPalette("Nieve Rosa", 0xFFFFF1F2, 0xFFF472B6, 0xFF7DD3FC, 0xFF1F0718),
                StudioPalette("Ión", 0xFFFEF9C3, 0xFF22D3EE, 0xFFA855F7, 0xFF05111F)
            ),
            looks = listOf(
                LookArchetype("Shock", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.NONE, 0f, -0.06f, 0.03f, 4.0f, true, 1.1f),
                LookArchetype("Cristal", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.UNDERLINE_GLOW, 3f, 0f, 0.04f, 3.4f, true, 1.0f),
                LookArchetype("3D", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.NONE, 5f, -0.10f, 0.03f, 3.8f, true, 1.25f),
                LookArchetype("HUD", TextFillStyle.DUAL_NEON_TUBE, TextBackdropStyle.CYBER_BRACKET, 0f, 0f, 0.05f, 3.0f, true, 1.0f),
                LookArchetype("Marco", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.NEON_FRAME, 2f, 0f, 0.03f, 3.6f, true, 0.9f)
            ),
            defaultPreset = SubtitlePreset.STORM_ELECTRIC,
            baseSizeSp = 40f
        ),

        // 5. METAL 3D
        CategoryRecipe(
            category = TextStyleCategory.METAL_3D,
            prefix = "Metal",
            fonts = listOf(
                SubtitleFont.OSWALD, SubtitleFont.BUNGEE_SHADE, SubtitleFont.ARCHIVO_BLACK, SubtitleFont.ULTRA,
                SubtitleFont.RUSSO_ONE, SubtitleFont.ANTON, SubtitleFont.BEBAS_NEUE, SubtitleFont.FJALLA_ONE,
                SubtitleFont.BIG_SHOULDERS_DISPLAY, SubtitleFont.SYNE, SubtitleFont.BUNGEE_INLINE, SubtitleFont.RIGHTEOUS,
                SubtitleFont.CONCERT_ONE
            ),
            animations = listOf(
                SubtitleAnimation.CHROME_SHINE, SubtitleAnimation.GOLD_LUXURY, SubtitleAnimation.CHROME_WAVE,
                SubtitleAnimation.MIRROR_REFLECT, SubtitleAnimation.DIAMOND_GLINT
            ),
            palettes = listOf(
                StudioPalette("Cromo Y2K", 0xFFF8FAFC, 0xFF94A3B8, 0xFF38BDF8, 0xFF0B1120),
                StudioPalette("Oro 24K", 0xFFFFFBEB, 0xFFFACC15, 0xFFB45309, 0xFF2B1402),
                StudioPalette("Plata Pura", 0xFFFFFFFF, 0xFFCBD5E1, 0xFF64748B, 0xFF0F172A),
                StudioPalette("Oro Rosa", 0xFFFFF1F2, 0xFFF472B6, 0xFFFB7185, 0xFF2E0B1A),
                StudioPalette("Acero Azul", 0xFFE0F2FE, 0xFF38BDF8, 0xFF1E40AF, 0xFF040D1E),
                StudioPalette("Bronce", 0xFFFFF7ED, 0xFFEA580C, 0xFF9A3412, 0xFF240F03),
                StudioPalette("Titanio", 0xFFF1F5F9, 0xFF64748B, 0xFF334155, 0xFF020617),
                StudioPalette("Cromo Rosa", 0xFFFDF2F8, 0xFFE879F9, 0xFF8B5CF6, 0xFF1A0626),
                StudioPalette("Esmeralda", 0xFFECFDF5, 0xFF10B981, 0xFF065F46, 0xFF031710),
                StudioPalette("Rubí", 0xFFFEF2F2, 0xFFEF4444, 0xFF991B1B, 0xFF1F0406),
                StudioPalette("Platino", 0xFFFFFFFF, 0xFFE2E8F0, 0xFFA5F3FC, 0xFF090D16),
                StudioPalette("Cobre", 0xFFFFEDD5, 0xFFD97706, 0xFF78350F, 0xFF1F0C02)
            ),
            looks = listOf(
                LookArchetype("3D", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.NONE, 6f, 0f, 0.03f, 3.6f, true, 1.0f),
                LookArchetype("Luxe", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.UNDERLINE_GLOW, 5f, -0.06f, 0.06f, 3.2f, true, 0.9f),
                LookArchetype("Espejo", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.GLASS_PILL, 4f, 0f, 0.04f, 3.4f, true, 1.1f),
                LookArchetype("Placa", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.GRADIENT_BADGE, 4f, 0f, 0.05f, 3.2f, true, 1.0f),
                LookArchetype("Veloz", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.NONE, 7f, -0.14f, 0.03f, 3.8f, true, 1.25f)
            ),
            defaultPreset = SubtitlePreset.CHROME_LUXE,
            baseSizeSp = 40f
        ),

        // 6. URBANO Y TRAP
        CategoryRecipe(
            category = TextStyleCategory.URBANO,
            prefix = "Street",
            fonts = listOf(
                SubtitleFont.SEDGWICK_AVE_DISPLAY, SubtitleFont.PERMANENT_MARKER, SubtitleFont.RUBIK_WET_PAINT,
                SubtitleFont.BANGERS, SubtitleFont.ROCK_SALT, SubtitleFont.RUBIK_MONO_ONE, SubtitleFont.ANTON,
                SubtitleFont.BUNGEE, SubtitleFont.BLACK_OPS_ONE, SubtitleFont.BEBAS_NEUE, SubtitleFont.ARCHIVO_BLACK,
                SubtitleFont.KANIT, SubtitleFont.LILITA_ONE, SubtitleFont.LUCKIEST_GUY
            ),
            animations = listOf(
                SubtitleAnimation.GRAFFITI_SPRAY, SubtitleAnimation.SHAKE_BASS, SubtitleAnimation.COMIC_HALFTONE,
                SubtitleAnimation.ECHO_TRAIL, SubtitleAnimation.LIQUID_MELT
            ),
            palettes = listOf(
                StudioPalette("Trap Rojo", 0xFFFFFFFF, 0xFFFF2436, 0xFFFF7A00, 0xFF000000),
                StudioPalette("Phonk Morado", 0xFFF5E6FF, 0xFFA855F7, 0xFFFF2E93, 0xFF080312),
                StudioPalette("Spray Oro", 0xFFFFF566, 0xFFFF6B00, 0xFFFF1E42, 0xFF000000),
                StudioPalette("Graffiti Cian", 0xFFE0FFFF, 0xFF00E5FF, 0xFF39FF14, 0xFF030914),
                StudioPalette("Cómic Pop", 0xFFFFFFFF, 0xFFFF1E42, 0xFFFACC15, 0xFF000000),
                StudioPalette("Venom", 0xFFECFFCE, 0xFF00E676, 0xFF84CC16, 0xFF021206),
                StudioPalette("Asfalto", 0xFFF8FAFC, 0xFFFACC15, 0xFFEF4444, 0xFF05070E),
                StudioPalette("Drip Rosa", 0xFFFFE4F5, 0xFFFF0099, 0xFF00E5FF, 0xFF14020E),
                StudioPalette("Militar", 0xFFFEF08A, 0xFFEA580C, 0xFF84CC16, 0xFF0A0906),
                StudioPalette("Barrio Azul", 0xFFE0F2FE, 0xFF0EA5E9, 0xFFF43F5E, 0xFF020B17),
                StudioPalette("Furia", 0xFFFFEDD5, 0xFFFF3B30, 0xFFFFCC00, 0xFF090404),
                StudioPalette("Acid Drip", 0xFFCCFBF1, 0xFF2DD4BF, 0xFFA855F7, 0xFF041414)
            ),
            looks = listOf(
                LookArchetype("Boom", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.NONE, 5f, -0.08f, 0.02f, 4.6f, true, 1.15f),
                LookArchetype("Cinta", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.TAPE_STRIP, 3f, -0.06f, 0.03f, 4.0f, true, 1.0f),
                LookArchetype("Pincel", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.BRUSH_SWIPE, 4f, 0f, 0.02f, 4.2f, false, 1.1f),
                LookArchetype("3D", TextFillStyle.SOLID, TextBackdropStyle.NONE, 7f, -0.10f, 0.02f, 4.8f, true, 1.25f),
                LookArchetype("Badge", TextFillStyle.HORIZONTAL_GRADIENT, TextBackdropStyle.GRADIENT_BADGE, 2f, 0f, 0.03f, 3.8f, true, 1.0f)
            ),
            defaultPreset = SubtitlePreset.TIKTOK,
            baseSizeSp = 40f
        ),

        // 7. AESTHETIC Y SCRIPT
        CategoryRecipe(
            category = TextStyleCategory.AESTHETIC,
            prefix = "Aura",
            fonts = listOf(
                SubtitleFont.PACIFICO, SubtitleFont.DANCING_SCRIPT, SubtitleFont.GREAT_VIBES, SubtitleFont.SATISFY,
                SubtitleFont.CAVEAT, SubtitleFont.LOBSTER, SubtitleFont.KAUSHAN_SCRIPT, SubtitleFont.YELLOWTAIL,
                SubtitleFont.SACRAMENTO, SubtitleFont.ALLURA, SubtitleFont.MR_DAFOE,
                SubtitleFont.PLAYFAIR_DISPLAY, SubtitleFont.SYNE, SubtitleFont.PLUS_JAKARTA_SANS,
                SubtitleFont.FREDOKA, SubtitleFont.SHRIKHAND
            ),
            animations = listOf(
                SubtitleAnimation.WAVE_FLOAT, SubtitleAnimation.RAINBOW_FLOW, SubtitleAnimation.SMOKE_MIST,
                SubtitleAnimation.MIRROR_REFLECT, SubtitleAnimation.ECHO_TRAIL
            ),
            palettes = listOf(
                StudioPalette("Pastel", 0xFFFFF7FE, 0xFFC084FC, 0xFFF472B6, 0xB3160A2B),
                StudioPalette("Lavanda", 0xFFF5F3FF, 0xFFA78BFA, 0xFF818CF8, 0xB3140A29),
                StudioPalette("Durazno", 0xFFFFF7ED, 0xFFFB923C, 0xFFF472B6, 0xB3261006),
                StudioPalette("Cielo", 0xFFE0F2FE, 0xFF38BDF8, 0xFFA78BFA, 0xB306182B),
                StudioPalette("Rosa Nube", 0xFFFFF1F2, 0xFFF472B6, 0xFFFDE047, 0xB3290819),
                StudioPalette("Menta Suave", 0xFFECFDF5, 0xFF34D399, 0xFF38BDF8, 0xB3042118),
                StudioPalette("Vainilla", 0xFFFEF9C3, 0xFFFBBF24, 0xFFFB7185, 0xB3211604),
                StudioPalette("Atardecer", 0xFFFFEDD5, 0xFFF97316, 0xFFEC4899, 0xB3240B08),
                StudioPalette("Perla", 0xFFFFFFFF, 0xFFE2E8F0, 0xFFC4B5FD, 0xB30F172A),
                StudioPalette("Chicle", 0xFFFFE4F5, 0xFFEC4899, 0xFF22D3EE, 0xB3240617),
                StudioPalette("Luna", 0xFFF1F5F9, 0xFF818CF8, 0xFF38BDF8, 0xB30A0D24),
                StudioPalette("Brisa", 0xFFE0F7FF, 0xFF2DD4BF, 0xFF818CF8, 0xB3041C24)
            ),
            looks = listOf(
                LookArchetype("Suave", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.NONE, 0f, 0f, 0.02f, 2.2f, false, 0.9f),
                LookArchetype("Cristal", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.GLASS_PILL, 0f, 0f, 0.03f, 2.0f, false, 1.0f),
                LookArchetype("Pincel", TextFillStyle.HORIZONTAL_GRADIENT, TextBackdropStyle.BRUSH_SWIPE, 0f, -0.04f, 0.02f, 2.2f, false, 0.95f),
                LookArchetype("Luz", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.UNDERLINE_GLOW, 0f, 0f, 0.03f, 2.0f, false, 1.05f),
                LookArchetype("Dream", TextFillStyle.DUAL_NEON_TUBE, TextBackdropStyle.NONE, 2f, 0f, 0.02f, 2.4f, false, 0.85f)
            ),
            defaultPreset = SubtitlePreset.AESTHETIC_WAVE,
            baseSizeSp = 40f
        ),

        // 8. CINE Y EDITORIAL
        CategoryRecipe(
            category = TextStyleCategory.CINE,
            prefix = "Cine",
            fonts = listOf(
                SubtitleFont.CINZEL, SubtitleFont.CINZEL_DECORATIVE, SubtitleFont.BODONI_MODA, SubtitleFont.PLAYFAIR_DISPLAY,
                SubtitleFont.ABRIL_FATFACE, SubtitleFont.BARLOW_CONDENSED, SubtitleFont.STAATLICHES, SubtitleFont.FJALLA_ONE,
                SubtitleFont.PLUS_JAKARTA_SANS, SubtitleFont.SPACE_GROTESK, SubtitleFont.SYNCOPATE, SubtitleFont.OSWALD,
                SubtitleFont.CORMORANT_GARAMOND, SubtitleFont.BEBAS_NEUE
            ),
            animations = listOf(
                SubtitleAnimation.CINEMATIC_GLOW, SubtitleAnimation.SPOTLIGHT_SWEEP, SubtitleAnimation.FADE,
                SubtitleAnimation.SLIDE_UP, SubtitleAnimation.SMOKE_MIST, SubtitleAnimation.MIRROR_REFLECT
            ),
            palettes = listOf(
                StudioPalette("Clásico", 0xFFF8FAFC, 0xFFBAE6FD, 0xFF94A3B8, 0xFF000000),
                StudioPalette("Foco Oro", 0xFFFFFBEB, 0xFFFACC15, 0xFFD97706, 0xFF140D02),
                StudioPalette("Noir", 0xFFF1F5F9, 0xFFCBD5E1, 0xFF64748B, 0xFF020617),
                StudioPalette("Vogue", 0xFFFFFFFF, 0xFFF472B6, 0xFFFDA4AF, 0xFF0F0712),
                StudioPalette("Tráiler", 0xFFE2E8F0, 0xFF38BDF8, 0xFF1D4ED8, 0xFF020617),
                StudioPalette("Ópera", 0xFFFFF7ED, 0xFFFDE047, 0xFFF59E0B, 0xFF170B03),
                StudioPalette("Drama", 0xFFFEE2E2, 0xFFEF4444, 0xFF991B1B, 0xFF120303),
                StudioPalette("Documental", 0xFFF8FAFC, 0xFF22D3EE, 0xFF0EA5E9, 0xFF030A14),
                StudioPalette("Marfil", 0xFFFEFCE8, 0xFFE2E8F0, 0xFFFDE68A, 0xFF0B0A07),
                StudioPalette("Ámbar", 0xFFFFEDD5, 0xFFFB923C, 0xFFF59E0B, 0xFF170902),
                StudioPalette("Zafiro", 0xFFE0F2FE, 0xFF60A5FA, 0xFF2563EB, 0xFF030B1A),
                StudioPalette("Esmeralda", 0xFFECFDF5, 0xFF34D399, 0xFF059669, 0xFF03140E)
            ),
            looks = listOf(
                LookArchetype("Wide", TextFillStyle.SOLID, TextBackdropStyle.NONE, 0f, 0f, 0.14f, 1.6f, true, 0.85f),
                LookArchetype("Cristal", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.GLASS_PILL, 0f, 0f, 0.08f, 1.4f, false, 0.9f),
                LookArchetype("Escena", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.UNDERLINE_GLOW, 2f, 0f, 0.12f, 1.8f, true, 1.0f),
                LookArchetype("Editorial", TextFillStyle.HORIZONTAL_GRADIENT, TextBackdropStyle.NONE, 0f, -0.05f, 0.06f, 1.5f, false, 0.95f),
                LookArchetype("Poster", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.GRADIENT_BADGE, 3f, 0f, 0.10f, 2.2f, true, 1.0f)
            ),
            defaultPreset = SubtitlePreset.CINEMATIC,
            position = SubtitlePosition.BOTTOM,
            yPercent = 0.82f,
            baseSizeSp = 34f
        ),

        // 9. ARCADE Y RETRO
        CategoryRecipe(
            category = TextStyleCategory.ARCADE,
            prefix = "Arcade",
            fonts = listOf(
                SubtitleFont.PRESS_START_2P, SubtitleFont.SILKSCREEN, SubtitleFont.VT323, SubtitleFont.MAJOR_MONO_DISPLAY,
                SubtitleFont.SYNE_MONO, SubtitleFont.JETBRAINS_MONO, SubtitleFont.BUNGEE, SubtitleFont.AUDIOWIDE,
                SubtitleFont.ORBITRON, SubtitleFont.CHAKRA_PETCH, SubtitleFont.RAJDHANI, SubtitleFont.SPACE_GROTESK
            ),
            animations = listOf(
                SubtitleAnimation.TYPEWRITER, SubtitleAnimation.MATRIX_RAIN, SubtitleAnimation.CRT_SCANLINE,
                SubtitleAnimation.CYBER_GRID, SubtitleAnimation.RAINBOW_FLOW
            ),
            palettes = listOf(
                StudioPalette("8-Bit Verde", 0xFFFEF08A, 0xFF00E676, 0xFF22C55E, 0xFF061209),
                StudioPalette("Matrix", 0xFFDCFFE8, 0xFF00FF66, 0xFF10B981, 0xFF020C06),
                StudioPalette("Coin Oro", 0xFFFFFBEB, 0xFFFACC15, 0xFFF97316, 0xFF1A1002),
                StudioPalette("Consola Cian", 0xFFE0FFFF, 0xFF00F0FF, 0xFF3B82F6, 0xFF030F1F),
                StudioPalette("Player Pink", 0xFFFFE4F5, 0xFFFF2E93, 0xFFA855F7, 0xFF1A0414),
                StudioPalette("GameBoy", 0xFFECFCCB, 0xFF84CC16, 0xFF4D7C0F, 0xFF0C1704),
                StudioPalette("Sega Azul", 0xFFDBEAFE, 0xFF2563EB, 0xFF00E5FF, 0xFF030B21),
                StudioPalette("Atari Rojo", 0xFFFEE2E2, 0xFFEF4444, 0xFFF59E0B, 0xFF1A0404),
                StudioPalette("Terminal", 0xFFFFF4CC, 0xFFFFB000, 0xFFEA580C, 0xFF140A02),
                StudioPalette("Synth Bit", 0xFFF3E8FF, 0xFFD946EF, 0xFF06B6D4, 0xFF140421),
                StudioPalette("Pixel Blanco", 0xFFFFFFFF, 0xFF38BDF8, 0xFFA855F7, 0xFF050814),
                StudioPalette("Turbo Lima", 0xFFECFDF5, 0xFF39FF14, 0xFFFACC15, 0xFF051A04)
            ),
            looks = listOf(
                LookArchetype("8-Bit", TextFillStyle.SOLID, TextBackdropStyle.NONE, 3f, 0f, 0.04f, 3.6f, true, 1.0f),
                LookArchetype("HUD", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.CYBER_BRACKET, 0f, 0f, 0.05f, 3.0f, true, 1.15f),
                LookArchetype("CRT", TextFillStyle.HORIZONTAL_GRADIENT, TextBackdropStyle.NEON_FRAME, 2f, 0f, 0.04f, 3.2f, true, 1.0f),
                LookArchetype("3D", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.NONE, 5f, -0.06f, 0.03f, 3.8f, true, 1.2f),
                LookArchetype("Badge", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.GRADIENT_BADGE, 2f, 0f, 0.04f, 3.0f, true, 0.95f)
            ),
            defaultPreset = SubtitlePreset.RETRO_ARCADE,
            baseSizeSp = 30f
        ),

        // 10. VIRAL / REELS / TIKTOK
        CategoryRecipe(
            category = TextStyleCategory.VIRAL,
            prefix = "Viral",
            fonts = listOf(
                SubtitleFont.BEBAS_NEUE, SubtitleFont.ANTON, SubtitleFont.ARCHIVO_BLACK, SubtitleFont.KANIT,
                SubtitleFont.SPACE_GROTESK, SubtitleFont.BANGERS, SubtitleFont.TEKO, SubtitleFont.STAATLICHES,
                SubtitleFont.FJALLA_ONE, SubtitleFont.OSWALD, SubtitleFont.SAIRA_CONDENSED, SubtitleFont.EXO_2,
                SubtitleFont.MONTSERRAT, SubtitleFont.RUSSO_ONE
            ),
            animations = listOf(
                SubtitleAnimation.INVERTED_DIFF, SubtitleAnimation.POP, SubtitleAnimation.GLOW,
                SubtitleAnimation.SHAKE_BASS, SubtitleAnimation.ECHO_TRAIL, SubtitleAnimation.NONE
            ),
            palettes = listOf(
                StudioPalette("TikTok Cian", 0xFFFFFFFF, 0xFF38BDF8, 0xFF007BFF, 0xFF000000),
                StudioPalette("Shorts Oro", 0xFFFFFFFF, 0xFFFACC15, 0xFFF97316, 0xFF000000),
                StudioPalette("Reels Rosa", 0xFFFFFFFF, 0xFFFF2E93, 0xFFA855F7, 0xFF000000),
                StudioPalette("Karaoke Azul", 0xFFD9E6FF, 0xFF00E5FF, 0xFF2563EB, 0xFF030712),
                StudioPalette("Impacto Rojo", 0xFFFFFFFF, 0xFFFF2436, 0xFFFF7A00, 0xFF000000),
                StudioPalette("Lima Viral", 0xFFFFFFFF, 0xFF00E676, 0xFF84CC16, 0xFF000000),
                StudioPalette("Morado Pro", 0xFFF5F3FF, 0xFFA855F7, 0xFFEC4899, 0xFF070312),
                StudioPalette("Naranja Pop", 0xFFFFFFFF, 0xFFFF6B00, 0xFFFACC15, 0xFF000000),
                StudioPalette("Menta Reels", 0xFFFFFFFF, 0xFF2DD4BF, 0xFF0EA5E9, 0xFF021212),
                StudioPalette("Blanco Puro", 0xFFFFFFFF, 0xFFE2E8F0, 0xFF38BDF8, 0xFF000000),
                StudioPalette("Fucsia Hit", 0xFFFFF0F7, 0xFFE879F9, 0xFFFF2E93, 0xFF0F0212),
                StudioPalette("Solar Edit", 0xFFFEF9C3, 0xFFF59E0B, 0xFFEF4444, 0xFF0A0602)
            ),
            looks = listOf(
                LookArchetype("Pop", TextFillStyle.SOLID, TextBackdropStyle.NONE, 4f, 0f, 0.02f, 5.8f, true, 1.0f),
                LookArchetype("Badge", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.GRADIENT_BADGE, 0f, 0f, 0.03f, 4.2f, true, 1.1f),
                LookArchetype("Cinta", TextFillStyle.HORIZONTAL_GRADIENT, TextBackdropStyle.TAPE_STRIP, 3f, -0.06f, 0.02f, 4.6f, true, 1.0f),
                LookArchetype("Cristal", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.GLASS_PILL, 0f, 0f, 0.02f, 3.8f, false, 1.0f),
                LookArchetype("3D", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.UNDERLINE_GLOW, 6f, -0.08f, 0.03f, 5.0f, true, 1.2f)
            ),
            defaultPreset = SubtitlePreset.TIKTOK,
            baseSizeSp = 44f
        ),

        // 11. GALAXIA Y CÓSMICO
        CategoryRecipe(
            category = TextStyleCategory.GALAXIA,
            prefix = "Cosmos",
            fonts = listOf(
                SubtitleFont.MICHROMA, SubtitleFont.SYNCOPATE, SubtitleFont.ORBITRON, SubtitleFont.SYNE,
                SubtitleFont.EXO_2, SubtitleFont.AUDIOWIDE, SubtitleFont.CINZEL, SubtitleFont.MAJOR_MONO_DISPLAY,
                SubtitleFont.RAJDHANI, SubtitleFont.SPACE_GROTESK, SubtitleFont.RIGHTEOUS, SubtitleFont.GOLDMAN,
                SubtitleFont.SYNE_TACTILE
            ),
            animations = listOf(
                SubtitleAnimation.STARDUST_GALAXY, SubtitleAnimation.DIAMOND_GLINT, SubtitleAnimation.HOLOGRAM_SCAN,
                SubtitleAnimation.SMOKE_MIST, SubtitleAnimation.WAVE_FLOAT
            ),
            palettes = listOf(
                StudioPalette("Andrómeda", 0xFFE0E7FF, 0xFF818CF8, 0xFFEC4899, 0xFF07051A),
                StudioPalette("Nebulosa", 0xFFF5D0FE, 0xFFD946EF, 0xFF38BDF8, 0xFF120424),
                StudioPalette("Supernova", 0xFFFFF7ED, 0xFFF59E0B, 0xFFEF4444, 0xFF170804),
                StudioPalette("Estelar", 0xFFE0F7FF, 0xFF00E5FF, 0xFF6366F1, 0xFF030B1F),
                StudioPalette("Aurora", 0xFFCCFBF1, 0xFF2DD4BF, 0xFFA855F7, 0xFF04171A),
                StudioPalette("Eclipse", 0xFFF8FAFC, 0xFFF97316, 0xFF4F46E5, 0xFF050512),
                StudioPalette("Cometa", 0xFFECFEFF, 0xFF22D3EE, 0xFFFDE047, 0xFF04141F),
                StudioPalette("Orión", 0xFFDBEAFE, 0xFF3B82F6, 0xFF14B8A6, 0xFF030A1C),
                StudioPalette("Quásar", 0xFFFCE7F3, 0xFFF43F5E, 0xFF8B5CF6, 0xFF1A0414),
                StudioPalette("Saturno", 0xFFFEF9C3, 0xFFEAB308, 0xFF38BDF8, 0xFF140F04),
                StudioPalette("Vía Láctea", 0xFFFFFFFF, 0xFFC4B5FD, 0xFF67E8F9, 0xFF080A1F),
                StudioPalette("Pulsar", 0xFFDCFCE7, 0xFF34D399, 0xFF818CF8, 0xFF031410)
            ),
            looks = listOf(
                LookArchetype("Estelar", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.NONE, 0f, 0f, 0.08f, 2.8f, true, 1.0f),
                LookArchetype("HUD", TextFillStyle.DUAL_NEON_TUBE, TextBackdropStyle.CYBER_BRACKET, 0f, 0f, 0.10f, 2.6f, true, 1.1f),
                LookArchetype("Cristal", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.GLASS_PILL, 3f, -0.05f, 0.06f, 2.6f, true, 0.9f),
                LookArchetype("Hueco", TextFillStyle.HOLLOW_STROKE, TextBackdropStyle.UNDERLINE_GLOW, 0f, 0f, 0.12f, 2.4f, true, 1.05f),
                LookArchetype("Órbita", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.NEON_FRAME, 2f, -0.08f, 0.07f, 2.8f, true, 1.15f)
            ),
            defaultPreset = SubtitlePreset.AESTHETIC_WAVE,
            baseSizeSp = 36f
        ),

        // 12. TERROR Y GÓTICO
        CategoryRecipe(
            category = TextStyleCategory.TERROR,
            prefix = "Oscuro",
            fonts = listOf(
                SubtitleFont.NOSIFER, SubtitleFont.CREEPSTER, SubtitleFont.BUTCHERMAN, SubtitleFont.EATER,
                SubtitleFont.METAL_MANIA, SubtitleFont.PIRATA_ONE, SubtitleFont.UNIFRAKTUR_MAGUNTIA, SubtitleFont.RUBIK_BURNED,
                SubtitleFont.RUBIK_WET_PAINT, SubtitleFont.ROCK_SALT, SubtitleFont.CINZEL_DECORATIVE,
                SubtitleFont.SEDGWICK_AVE_DISPLAY, SubtitleFont.SPECIAL_ELITE
            ),
            animations = listOf(
                SubtitleAnimation.BLOOD_DRIP, SubtitleAnimation.SMOKE_MIST, SubtitleAnimation.VHS_RETRO,
                SubtitleAnimation.NEON_FLICKER, SubtitleAnimation.FIRE_EMBERS
            ),
            palettes = listOf(
                StudioPalette("Carmesí", 0xFFFFE4E6, 0xFFDC2626, 0xFF7F1D1D, 0xFF0A0202),
                StudioPalette("Sangre", 0xFFFECACA, 0xFFFF1744, 0xFF991B1B, 0xFF0D0103),
                StudioPalette("Espectro", 0xFFE2E8F0, 0xFF94A3B8, 0xFF38BDF8, 0xFF05070E),
                StudioPalette("Veneno", 0xFFDCFCE7, 0xFF16A34A, 0xFF84CC16, 0xFF030F05),
                StudioPalette("Sombra", 0xFFF3E8FF, 0xFF7C3AED, 0xFFEC4899, 0xFF090214),
                StudioPalette("Ceniza", 0xFFF8FAFC, 0xFFCBD5E1, 0xFFEF4444, 0xFF050507),
                StudioPalette("Halloween", 0xFFFFEDD5, 0xFFFF6B00, 0xFFA855F7, 0xFF140702),
                StudioPalette("Abismo", 0xFFDBEAFE, 0xFF1D4ED8, 0xFF06B6D4, 0xFF020612),
                StudioPalette("Maldito", 0xFFFEF9C3, 0xFFCA8A04, 0xFFDC2626, 0xFF0F0A02),
                StudioPalette("Noche", 0xFFE0E7FF, 0xFF4F46E5, 0xFF0EA5E9, 0xFF03040D),
                StudioPalette("Fantasmal", 0xFFCCFBF1, 0xFF14B8A6, 0xFF22D3EE, 0xFF021210),
                StudioPalette("Infierno", 0xFFFFE4D6, 0xFFEA580C, 0xFFB91C1C, 0xFF120302)
            ),
            looks = listOf(
                LookArchetype("Gótico", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.NONE, 4f, 0f, 0.04f, 3.8f, true, 0.95f),
                LookArchetype("Niebla", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.BRUSH_SWIPE, 2f, -0.05f, 0.05f, 3.6f, false, 0.85f),
                LookArchetype("Drip", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.NONE, 5f, 0f, 0.03f, 4.2f, true, 1.1f),
                LookArchetype("VHS", TextFillStyle.SOLID, TextBackdropStyle.TAPE_STRIP, 0f, -0.06f, 0.04f, 3.4f, true, 1.2f),
                LookArchetype("Roto", TextFillStyle.HOLLOW_STROKE, TextBackdropStyle.UNDERLINE_GLOW, 0f, 0f, 0.06f, 3.0f, true, 1.15f)
            ),
            defaultPreset = SubtitlePreset.CYBER_GLITCH,
            baseSizeSp = 38f
        ),

        // 13. LUJO Y ROYAL
        CategoryRecipe(
            category = TextStyleCategory.LUJO,
            prefix = "Royal",
            fonts = listOf(
                SubtitleFont.CINZEL_DECORATIVE, SubtitleFont.CINZEL, SubtitleFont.BODONI_MODA, SubtitleFont.PLAYFAIR_DISPLAY,
                SubtitleFont.ABRIL_FATFACE, SubtitleFont.GREAT_VIBES, SubtitleFont.SACRAMENTO, SubtitleFont.DANCING_SCRIPT,
                SubtitleFont.PIRATA_ONE, SubtitleFont.UNIFRAKTUR_MAGUNTIA, SubtitleFont.ULTRA, SubtitleFont.LOBSTER
            ),
            animations = listOf(
                SubtitleAnimation.GOLD_SPARKLE, SubtitleAnimation.GOLD_LUXURY, SubtitleAnimation.DIAMOND_GLINT,
                SubtitleAnimation.SPOTLIGHT_SWEEP, SubtitleAnimation.MIRROR_REFLECT
            ),
            palettes = listOf(
                StudioPalette("Oro Real", 0xFFFFFBEB, 0xFFFACC15, 0xFFB45309, 0xFF1C0E02),
                StudioPalette("Champagne", 0xFFFEFCE8, 0xFFFDE68A, 0xFFD97706, 0xFF1A1205),
                StudioPalette("Diamante", 0xFFFFFFFF, 0xFFE0F2FE, 0xFF38BDF8, 0xFF071321),
                StudioPalette("Rosa Gold", 0xFFFFF1F2, 0xFFFDA4AF, 0xFFE11D48, 0xFF240712),
                StudioPalette("Esmeralda", 0xFFECFDF5, 0xFF10B981, 0xFFFACC15, 0xFF03170E),
                StudioPalette("Zafiro", 0xFFE0F2FE, 0xFF2563EB, 0xFF93C5FD, 0xFF040B21),
                StudioPalette("Rubí", 0xFFFEF2F2, 0xFFDC2626, 0xFFFCA5A5, 0xFF1F0306),
                StudioPalette("Amatista", 0xFFF5F3FF, 0xFF8B5CF6, 0xFFF472B6, 0xFF140526),
                StudioPalette("Perla", 0xFFFFFFFF, 0xFFF1F5F9, 0xFFCBD5E1, 0xFF0B1120),
                StudioPalette("Imperial", 0xFFFFF7ED, 0xFFF59E0B, 0xFFDC2626, 0xFF1F0A02),
                StudioPalette("Platino", 0xFFF8FAFC, 0xFF94A3B8, 0xFFFFFFFF, 0xFF050812),
                StudioPalette("Ámbar VIP", 0xFFFFEDD5, 0xFFEA580C, 0xFFFDE047, 0xFF1C0B02)
            ),
            looks = listOf(
                LookArchetype("VIP", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.NONE, 4f, 0f, 0.08f, 2.6f, true, 0.9f),
                LookArchetype("Gala", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.UNDERLINE_GLOW, 2f, 0f, 0.10f, 2.2f, false, 0.95f),
                LookArchetype("Cristal", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.GLASS_PILL, 3f, 0f, 0.07f, 2.4f, true, 1.0f),
                LookArchetype("Corona", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.NEON_FRAME, 5f, -0.04f, 0.09f, 2.8f, true, 0.85f),
                LookArchetype("Seda", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.BRUSH_SWIPE, 0f, -0.05f, 0.05f, 2.0f, false, 1.0f)
            ),
            defaultPreset = SubtitlePreset.CHROME_LUXE,
            baseSizeSp = 38f
        ),

        // 14. DEPORTE Y VELOCIDAD
        CategoryRecipe(
            category = TextStyleCategory.DEPORTE,
            prefix = "Turbo",
            fonts = listOf(
                SubtitleFont.FASTER_ONE, SubtitleFont.SQUADA_ONE, SubtitleFont.BIG_SHOULDERS_DISPLAY, SubtitleFont.SAIRA_CONDENSED,
                SubtitleFont.KANIT, SubtitleFont.EXO_2, SubtitleFont.CHAKRA_PETCH, SubtitleFont.RUSSO_ONE,
                SubtitleFont.ANTON, SubtitleFont.TEKO, SubtitleFont.BEBAS_NEUE, SubtitleFont.BARLOW_CONDENSED,
                SubtitleFont.TITAN_ONE
            ),
            animations = listOf(
                SubtitleAnimation.LASER_BEAM, SubtitleAnimation.SHAKE_BASS, SubtitleAnimation.CHROME_WAVE,
                SubtitleAnimation.ECHO_TRAIL, SubtitleAnimation.ELECTRIC_LIGHTNING
            ),
            palettes = listOf(
                StudioPalette("Racing Rojo", 0xFFFFFFFF, 0xFFFF2436, 0xFFFACC15, 0xFF0A0305),
                StudioPalette("Nitro Azul", 0xFFE0F7FF, 0xFF00E5FF, 0xFF2563EB, 0xFF030A1A),
                StudioPalette("Campeón Oro", 0xFFFFFBEB, 0xFFFACC15, 0xFFEA580C, 0xFF170D02),
                StudioPalette("Fórmula Lima", 0xFFECFFCE, 0xFF84CC16, 0xFF00E676, 0xFF061704),
                StudioPalette("Sprint Naranja", 0xFFFFF7ED, 0xFFFF6B00, 0xFFFF2436, 0xFF1A0802),
                StudioPalette("Drift Morado", 0xFFF3E8FF, 0xFFA855F7, 0xFF00E5FF, 0xFF110424),
                StudioPalette("Carbono", 0xFFF8FAFC, 0xFF64748B, 0xFFEF4444, 0xFF020617),
                StudioPalette("Volt Menta", 0xFFCCFBF1, 0xFF14B8A6, 0xFF38BDF8, 0xFF031717),
                StudioPalette("Arena Rosa", 0xFFFFE4F5, 0xFFFF2E93, 0xFFFACC15, 0xFF1A0412),
                StudioPalette("Titanio Pro", 0xFFFFFFFF, 0xFF38BDF8, 0xFF94A3B8, 0xFF050A14),
                StudioPalette("Fuego Gym", 0xFFFFEDD5, 0xFFEF4444, 0xFFF97316, 0xFF170404),
                StudioPalette("Ciber Sport", 0xFFE0F2FE, 0xFF22D3EE, 0xFFA855F7, 0xFF030D1C)
            ),
            looks = listOf(
                LookArchetype("Veloz", TextFillStyle.DIAGONAL_GRADIENT, TextBackdropStyle.NONE, 5f, -0.18f, 0.03f, 4.2f, true, 1.3f),
                LookArchetype("Cinta", TextFillStyle.HORIZONTAL_GRADIENT, TextBackdropStyle.TAPE_STRIP, 4f, -0.14f, 0.04f, 3.8f, true, 1.15f),
                LookArchetype("HUD", TextFillStyle.METALLIC_BEVEL, TextBackdropStyle.CYBER_BRACKET, 3f, -0.12f, 0.05f, 3.4f, true, 1.2f),
                LookArchetype("3D", TextFillStyle.TRIPLE_GRADIENT, TextBackdropStyle.UNDERLINE_GLOW, 7f, -0.16f, 0.03f, 4.4f, true, 1.25f),
                LookArchetype("Pro", TextFillStyle.VERTICAL_GRADIENT, TextBackdropStyle.GRADIENT_BADGE, 3f, -0.10f, 0.04f, 3.6f, true, 1.1f)
            ),
            defaultPreset = SubtitlePreset.STORM_ELECTRIC,
            baseSizeSp = 42f
        )
    )

    private const val STYLES_PER_CATEGORY = 75

    val allStyles: List<TextStyleTemplate> by lazy { buildCatalog() }

    private fun buildCatalog(): List<TextStyleTemplate> {
        val result = ArrayList<TextStyleTemplate>(recipes.size * STYLES_PER_CATEGORY)
        val usedNames = HashSet<String>(recipes.size * STYLES_PER_CATEGORY)

        recipes.forEach { recipe ->
            val fCount = recipe.fonts.size
            val aCount = recipe.animations.size
            val pCount = recipe.palettes.size
            val lCount = recipe.looks.size

            for (i in 0 until STYLES_PER_CATEGORY) {
                val font = recipe.fonts[i % fCount]
                val anim = recipe.animations[(i / fCount + i) % aCount]
                val palette = recipe.palettes[(i * 7 + i / fCount) % pCount]
                val look = recipe.looks[(i / pCount + i * 3) % lCount]

                val isFlame = recipe.isFlameCategory && anim == SubtitleAnimation.FLAME_PRO
                val (flamePreset, flameHex) = flameColorCycle[i % flameColorCycle.size]

                val fontShort = font.label.substringBefore(' ')
                val baseName = "${recipe.prefix} ${palette.label} $fontShort"
                val uniqueName = if (usedNames.add(baseName)) {
                    baseName
                } else {
                    val alt = "$baseName ${look.tag}"
                    if (usedNames.add(alt)) alt else "$alt ${anim.label.substringBefore(' ')}"
                        .also { usedNames.add(it) }
                }

                val adjustedSize = when (font) {
                    SubtitleFont.PRESS_START_2P -> (recipe.baseSizeSp * 0.62f).coerceIn(22f, 28f)
                    SubtitleFont.SILKSCREEN, SubtitleFont.RUBIK_MONO_ONE, SubtitleFont.ROCK_SALT, SubtitleFont.SYNCOPATE ->
                        (recipe.baseSizeSp * 0.78f).coerceIn(26f, 34f)
                    SubtitleFont.GREAT_VIBES, SubtitleFont.SACRAMENTO, SubtitleFont.BEBAS_NEUE, SubtitleFont.TEKO ->
                        (recipe.baseSizeSp * 1.08f).coerceIn(36f, 48f)
                    else -> recipe.baseSizeSp
                }

                val isCinematicLyrics = anim == SubtitleAnimation.CINEMATIC_GLOW
                val isInvertedBold = anim == SubtitleAnimation.INVERTED_DIFF
                val presetForStyle = when {
                    isFlame -> SubtitlePreset.FLAME_TEXT_PRO
                    isCinematicLyrics -> SubtitlePreset.CINEMATIC_LYRICS
                    isInvertedBold -> SubtitlePreset.INVERTED_BOLD
                    anim == SubtitleAnimation.GLITCH_RGB -> SubtitlePreset.CYBER_GLITCH
                    anim == SubtitleAnimation.ELECTRIC_LIGHTNING -> SubtitlePreset.STORM_ELECTRIC
                    anim == SubtitleAnimation.CHROME_SHINE -> SubtitlePreset.CHROME_LUXE
                    anim == SubtitleAnimation.NEON_PULSE -> SubtitlePreset.SYNTHWAVE_NEON
                    anim == SubtitleAnimation.WAVE_FLOAT -> SubtitlePreset.AESTHETIC_WAVE
                    anim == SubtitleAnimation.TYPEWRITER -> SubtitlePreset.RETRO_ARCADE
                    else -> recipe.defaultPreset
                }

                val style = SubtitleStyle(
                    preset = presetForStyle,
                    font = font,
                    primaryColorArgb = palette.primary,
                    highlightColorArgb = palette.highlight,
                    outlineEnabled = !isCinematicLyrics && !isInvertedBold && look.outlineW > 0.2f,
                    outlineColorArgb = palette.outline,
                    outlineWidthDp = if (isCinematicLyrics || isInvertedBold) 0f else look.outlineW,
                    shadowEnabled = !isInvertedBold,
                    shadowColorArgb = (0xCC000000L) or (palette.highlight and 0x00FFFFFFL),
                    shadowRadiusDp = if (isInvertedBold) 0f else if (look.fill == TextFillStyle.DUAL_NEON_TUBE || isCinematicLyrics) 16f else 11f,
                    animation = anim,
                    position = if (isCinematicLyrics || isInvertedBold) SubtitlePosition.CENTER else recipe.position,
                    verticalOffsetPercent = if (isCinematicLyrics || isInvertedBold) 0.50f else recipe.yPercent,
                    fontSizeSp = if (isCinematicLyrics) 48f else if (isInvertedBold) 40f else adjustedSize,
                    uppercase = if (isInvertedBold) true else !isCinematicLyrics && (isFlame || look.upper),
                    flameEnabled = isFlame,
                    flameColorPreset = if (isFlame) flamePreset else FlameColorPreset.ELECTRIC_BLUE,
                    flameCustomHexArgb = if (isFlame) flameHex else 0xFF00B4FF,
                    flameIntensity = if (isFlame) (0.95f + (i % 4) * 0.12f) else 1.0f,
                    flameSpeed = if (isFlame) (0.85f + (i % 5) * 0.12f) else 1.0f,
                    accentColorArgb = palette.accent,
                    textFillStyle = look.fill,
                    backdropStyle = if (isCinematicLyrics || isInvertedBold) TextBackdropStyle.NONE else look.backdrop,
                    extrude3dDepthDp = if (isInvertedBold) 0f else look.extrude3d,
                    skewX = look.skewX,
                    letterSpacingEm = if (isInvertedBold) InvertedBoldConfig.DEFAULT_LETTER_SPACING_EM else look.letterSpacing,
                    effectSpeed = look.speed,
                    cinematicLyrics = if (isCinematicLyrics) {
                        CinematicLyricsConfig(
                            enabled = true,
                            glowColorArgb = palette.highlight
                        )
                    } else {
                        CinematicLyricsConfig()
                    },
                    invertedBold = if (isInvertedBold) {
                        InvertedBoldConfig(
                            enabled = true,
                            invertEnabled = true,
                            invertIntensity = 1.0f,
                            horizontalScale = InvertedBoldConfig.DEFAULT_HORIZONTAL_SCALE,
                            letterSpacingEm = InvertedBoldConfig.DEFAULT_LETTER_SPACING_EM,
                            sizeScale = 1.0f,
                            wordsPerGroup = 1
                        )
                    } else {
                        InvertedBoldConfig()
                    }
                )

                val accentPreview = if (isFlame) {
                    if (flamePreset == FlameColorPreset.CUSTOM_HEX) flameHex else flamePreset.previewArgb
                } else {
                    palette.highlight
                }

                result.add(
                    TextStyleTemplate(
                        id = "${recipe.category.name.lowercase()}_${i + 1}",
                        name = uniqueName,
                        category = recipe.category,
                        previewAccentArgb = accentPreview,
                        style = style
                    )
                )
            }
        }
        return result
    }

    fun byCategory(category: TextStyleCategory?): List<TextStyleTemplate> =
        if (category == null) allStyles else allStyles.filter { it.category == category }

    fun search(query: String, category: TextStyleCategory?): List<TextStyleTemplate> {
        val base = byCategory(category)
        val q = query.trim().lowercase()
        if (q.isEmpty()) return base
        return base.filter { tpl ->
            tpl.name.lowercase().contains(q) ||
                tpl.category.label.lowercase().contains(q) ||
                tpl.style.font.label.lowercase().contains(q) ||
                tpl.style.animation.label.lowercase().contains(q) ||
                tpl.style.textFillStyle.label.lowercase().contains(q) ||
                tpl.style.backdropStyle.label.lowercase().contains(q)
        }
    }
}
