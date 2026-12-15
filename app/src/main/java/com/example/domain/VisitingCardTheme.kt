package com.example.domain

import com.example.data.AppLanguage

/**
 * Shared 4-Theme Luxury Digital Visiting Card palette definitions used identically by both
 * the Jetpack Compose preview modal (`BusinessVisitingCardModal`) and the high-resolution
 * Canvas PNG exporter (`BusinessVisitingCardExporter`).
 *
 * Default auto-selected theme: [WARM_SANDSTONE] (ખાદી આઇવરી).
 */
enum class VisitingCardTheme(
    val id: String,
    val labelGu: String,
    val labelEn: String,
    val isLightPaper: Boolean,
    val bgStartArgb: Long,
    val bgEndArgb: Long,
    val borderArgb: Long,
    val primaryTextArgb: Long,
    val secondaryTextArgb: Long,
    val accentArgb: Long,
    val badgeBgArgb: Long,
    val badgeTextArgb: Long,
    val iconCircleBgArgb: Long,
    val iconTintArgb: Long,
    val qrDarkArgb: Long,
    val qrContainerBgArgb: Long,
    val mapsButtonBgArgb: Long,
    val mapsButtonTextArgb: Long,
    val actionButtonArgb: Long,
    val actionButtonSecondaryArgb: Long,
    val swatchFillArgb: Long,
    val swatchCheckArgb: Long,
    val paperTextureArgb: Long
) {
    /**
     * 1. Warm Sandstone (ખાદી આઇવરી) — Default Auto-Selected Theme.
     * Tactile handmade cotton-ivory paper gradient with antique bronze hairline & dark espresso ink.
     */
    WARM_SANDSTONE(
        id = "warm_sandstone",
        labelGu = "ખાદી આઇવરી",
        labelEn = "Warm Sandstone",
        isLightPaper = true,
        bgStartArgb = 0xFFF4EFE6L,
        bgEndArgb = 0xFFEAE1D0L,
        borderArgb = 0xFF9C7A3CL,
        primaryTextArgb = 0xFF2A1E17L,
        secondaryTextArgb = 0xFF5A4638L,
        accentArgb = 0xFF8C692EL,
        badgeBgArgb = 0xFFE7DCC7L,
        badgeTextArgb = 0xFF2A1E17L,
        iconCircleBgArgb = 0x1F9C7A3CL,
        iconTintArgb = 0xFF2A1E17L,
        qrDarkArgb = 0xFF2A1E17L,
        qrContainerBgArgb = 0xFFFBF8F1L,
        mapsButtonBgArgb = 0xFFE8DECBL,
        mapsButtonTextArgb = 0xFF2A1E17L,
        actionButtonArgb = 0xFF2A1E17L,
        actionButtonSecondaryArgb = 0xFF6E5328L,
        swatchFillArgb = 0xFFEAE1D0L,
        swatchCheckArgb = 0xFF2A1E17L,
        paperTextureArgb = 0xFF7A5F3AL
    ),

    /**
     * 2. Walnut Espresso (અખરોટ બ્રાઉન).
     * Warm dark walnut-espresso gradient with champagne-gold hairline & ivory-white text.
     */
    WALNUT_ESPRESSO(
        id = "walnut_espresso",
        labelGu = "અખરોટ બ્રાઉન",
        labelEn = "Walnut Espresso",
        isLightPaper = false,
        bgStartArgb = 0xFF261811L,
        bgEndArgb = 0xFF3B2418L,
        borderArgb = 0xFFE6C67AL,
        primaryTextArgb = 0xFFFAF6EEL,
        secondaryTextArgb = 0xFFE4D6C4L,
        accentArgb = 0xFFE6C67AL,
        badgeBgArgb = 0xFF1D120CL,
        badgeTextArgb = 0xFFFAF6EEL,
        iconCircleBgArgb = 0x24E6C67AL,
        iconTintArgb = 0xFFE6C67AL,
        qrDarkArgb = 0xFF261811L,
        qrContainerBgArgb = 0xFFFBF8F1L,
        mapsButtonBgArgb = 0xFF1E120CL,
        mapsButtonTextArgb = 0xFFFAF6EEL,
        actionButtonArgb = 0xFF3B2418L,
        actionButtonSecondaryArgb = 0xFF6F482CL,
        swatchFillArgb = 0xFF3B2418L,
        swatchCheckArgb = 0xFFFAF6EEL,
        paperTextureArgb = 0xFFF5E6C8L
    ),

    /**
     * 3. Obsidian Charcoal (મિડનાઈટ બ્લેક).
     * Matte black-charcoal gradient with metallic antique-bronze border & crisp white text.
     */
    OBSIDIAN_CHARCOAL(
        id = "obsidian_charcoal",
        labelGu = "મિડનાઈટ બ્લેક",
        labelEn = "Obsidian Charcoal",
        isLightPaper = false,
        bgStartArgb = 0xFF181A1DL,
        bgEndArgb = 0xFF25282DL,
        borderArgb = 0xFFDFC27DL,
        primaryTextArgb = 0xFFFFFFFFL,
        secondaryTextArgb = 0xFFD8DCE2L,
        accentArgb = 0xFFDFC27DL,
        badgeBgArgb = 0xFF121417L,
        badgeTextArgb = 0xFFFFFFFFL,
        iconCircleBgArgb = 0x24DFC27DL,
        iconTintArgb = 0xFFDFC27DL,
        qrDarkArgb = 0xFF181A1DL,
        qrContainerBgArgb = 0xFFFBF8F1L,
        mapsButtonBgArgb = 0xFF121417L,
        mapsButtonTextArgb = 0xFFFFFFFFL,
        actionButtonArgb = 0xFF1F2227L,
        actionButtonSecondaryArgb = 0xFF474C54L,
        swatchFillArgb = 0xFF1F2227L,
        swatchCheckArgb = 0xFFFFFFFFL,
        paperTextureArgb = 0xFFEAECEFL
    ),

    /**
     * 4. Royal Midnight Navy (શાહી નેવી બ્લુ).
     * Deep royal navy gradient with antique-gold border & crisp white text.
     */
    ROYAL_MIDNIGHT_NAVY(
        id = "royal_midnight_navy",
        labelGu = "શાહી નેવી બ્લુ",
        labelEn = "Royal Midnight Navy",
        isLightPaper = false,
        bgStartArgb = 0xFF102138L,
        bgEndArgb = 0xFF1A3456L,
        borderArgb = 0xFFF3D58DL,
        primaryTextArgb = 0xFFFFFFFFL,
        secondaryTextArgb = 0xFFD9E5F4L,
        accentArgb = 0xFFF3D58DL,
        badgeBgArgb = 0xFF0B1829L,
        badgeTextArgb = 0xFFFFFFFFL,
        iconCircleBgArgb = 0x24F3D58DL,
        iconTintArgb = 0xFFF3D58DL,
        qrDarkArgb = 0xFF102138L,
        qrContainerBgArgb = 0xFFFBF8F1L,
        mapsButtonBgArgb = 0xFF0C1A2CL,
        mapsButtonTextArgb = 0xFFFFFFFFL,
        actionButtonArgb = 0xFF142A47L,
        actionButtonSecondaryArgb = 0xFF284D7AL,
        swatchFillArgb = 0xFF152C4AL,
        swatchCheckArgb = 0xFFFFFFFFL,
        paperTextureArgb = 0xFFE6EEF8L
    );

    fun displayLabel(language: AppLanguage): String =
        if (language == AppLanguage.GUJARATI) labelGu else labelEn

    companion object {
        val DEFAULT: VisitingCardTheme = WARM_SANDSTONE
    }
}
