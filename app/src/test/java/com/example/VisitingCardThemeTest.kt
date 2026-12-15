package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.FamilyBusiness
import com.example.domain.BusinessVisitingCardExporter
import com.example.domain.VCardQrHelper
import com.example.domain.VisitingCardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VisitingCardThemeTest {

    @Test
    fun defaultTheme_isWarmSandstoneWithExactLuxuryPalette() {
        assertEquals(VisitingCardTheme.WARM_SANDSTONE, VisitingCardTheme.DEFAULT)
        assertEquals(4, VisitingCardTheme.entries.size)

        val ws = VisitingCardTheme.WARM_SANDSTONE
        assertEquals("ખાદી આઇવરી", ws.labelGu)
        assertEquals(0xFFF4EFE6L, ws.bgStartArgb)
        assertEquals(0xFFEAE1D0L, ws.bgEndArgb)
        assertEquals(0xFF9C7A3CL, ws.borderArgb)
        assertEquals(0xFF2A1E17L, ws.primaryTextArgb)
        assertEquals(0xFF2A1E17L, ws.actionButtonArgb)
        assertEquals(0xFFFBF8F1L, ws.qrContainerBgArgb)

        val we = VisitingCardTheme.WALNUT_ESPRESSO
        assertEquals(0xFF261811L, we.bgStartArgb)
        assertEquals(0xFF3B2418L, we.bgEndArgb)
        assertEquals(0xFFE6C67AL, we.borderArgb)
        assertEquals(0xFFFAF6EEL, we.primaryTextArgb)

        val oc = VisitingCardTheme.OBSIDIAN_CHARCOAL
        assertEquals(0xFF181A1DL, oc.bgStartArgb)
        assertEquals(0xFF25282DL, oc.bgEndArgb)
        assertEquals(0xFFDFC27DL, oc.borderArgb)
        assertEquals(0xFFFFFFFFL, oc.primaryTextArgb)

        val rn = VisitingCardTheme.ROYAL_MIDNIGHT_NAVY
        assertEquals(0xFF102138L, rn.bgStartArgb)
        assertEquals(0xFF1A3456L, rn.bgEndArgb)
        assertEquals(0xFFF3D58DL, rn.borderArgb)
        assertEquals(0xFFFFFFFFL, rn.primaryTextArgb)
    }

    @Test
    fun formatProprietorNameAndBusinessHours_producesCleanGujaratiAndEnglish() {
        assertEquals("Okhabhai J. Patel", VCardQrHelper.formatProprietorName("Okhabhai J.Patel"))
        assertEquals(
            "સવારે ૯:૦૦ થી રાત્રે ૮:૦૦",
            VCardQrHelper.formatBusinessHours("9:00 AM - 8:00 PM", isGu = true)
        )
        assertEquals(
            "9:00 AM – 8:00 PM",
            VCardQrHelper.formatBusinessHours("9:00 AM - 8:00 PM", isGu = false)
        )
        assertEquals(
            "સવારે ૧૦:૩૦ થી સાંજે ૬:૩૦",
            VCardQrHelper.formatBusinessHours("10:30 AM to 6:30 PM", isGu = true)
        )
    }

    @Test
    fun exporter_rendersAllFourThemesToHighResBitmaps() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val sampleBiz = FamilyBusiness(
            id = "biz_1",
            businessName = "Okhabhai LIC Office",
            ownerName = "Okhabhai J.Patel",
            category = "વીમા & ફાઇનાન્સ",
            phone = "+91 98250 12345",
            city = "Palanpur",
            address = "Station Road, Palanpur, Gujarat",
            openingHours = "9:00 AM - 8:00 PM"
        )

        VisitingCardTheme.entries.forEach { theme ->
            val bmp = BusinessVisitingCardExporter.renderVisitingCardBitmap(
                context = context,
                business = sampleBiz,
                displayTitle = sampleBiz.businessName,
                displaySubtitle = sampleBiz.category,
                displayCategory = sampleBiz.category,
                displayOwner = sampleBiz.ownerName,
                displayPhone = sampleBiz.phone,
                displayAddress = sampleBiz.address,
                displayHours = sampleBiz.openingHours,
                language = AppLanguage.GUJARATI,
                theme = theme
            )
            assertEquals(1200, bmp.width)
            assertEquals(720, bmp.height)
            assertTrue("Rendered bitmap must not be recycled", !bmp.isRecycled)
            bmp.recycle()
        }
    }
}
