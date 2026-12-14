package com.example.carvo.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LicensePlateOcrHelperTest {

    @Test
    fun parsesStandardTurkishPlates() {
        assertEquals("34 ABC 123", LicensePlateOcrHelper.parsePlateCandidate("TR 34 ABC 123", false))
        assertEquals("06 K 9876", LicensePlateOcrHelper.parsePlateCandidate("06 K 9876", false))
        assertEquals("34 A 12345", LicensePlateOcrHelper.parsePlateCandidate("TR 34 A 12345", false))
        assertEquals("35 AB 1234", LicensePlateOcrHelper.parsePlateCandidate("35AB1234", false))
        assertEquals("81 CRV 101", LicensePlateOcrHelper.parsePlateCandidate("TR81 CRV 101", false))
        assertEquals("01 AA 123", LicensePlateOcrHelper.parsePlateCandidate("CARVO 01 AA 123 GALERI", false))
        assertEquals("34 FB 1907", LicensePlateOcrHelper.parsePlateCandidate("34 • FB • 1907", false))
    }

    @Test
    fun correctsCommonOcrConfusions() {
        assertEquals("34 ABC 123", LicensePlateOcrHelper.parsePlateCandidate("TR 34 A8C I23", true))
        assertEquals("06 K 5081", LicensePlateOcrHelper.parsePlateCandidate("O6 K S081", true))
        assertEquals("34 AV 456", LicensePlateOcrHelper.parsePlateCandidate("TR 34 4V 456", true))
    }

    @Test
    fun groupsSplitPlateTokensOnSameRowAndIgnoresSmallDealerFrame() {
        val tokens = listOf(
            // Büyük plaka karakterleri (yükseklik ~90px)
            PositionedToken("TR", left = 10, top = 210, right = 50, bottom = 290),
            PositionedToken("34", left = 65, top = 200, right = 140, bottom = 292),
            PositionedToken("CRV", left = 160, top = 202, right = 280, bottom = 290),
            PositionedToken("789", left = 300, top = 200, right = 420, bottom = 291),
            // Alt plakalık yazısı (küçük punto ~24px)
            PositionedToken("CARVO", left = 70, top = 315, right = 170, bottom = 339),
            PositionedToken("OTOMOTIV", left = 180, top = 315, right = 310, bottom = 339),
            PositionedToken("0212", left = 320, top = 315, right = 380, bottom = 339)
        )
        val rows = LicensePlateOcrHelper.groupTokensIntoRows(tokens)
        assertEquals(2, rows.size)
        assertEquals(listOf("TR", "34", "CRV", "789"), rows[0].map { it.text })
        assertEquals(listOf("CARVO", "OTOMOTIV", "0212"), rows[1].map { it.text })
    }

    @Test
    fun rejectsInvalidCityCodesAndNonPlates() {
        assertNull(LicensePlateOcrHelper.parsePlateCandidate("99 ABC 123", true))
        assertNull(LicensePlateOcrHelper.parsePlateCandidate("00 ABC 123", true))
        assertNull(LicensePlateOcrHelper.parsePlateCandidate("CARVO OTOMOTIV", true))
        assertNull(LicensePlateOcrHelper.parsePlateCandidate("0212 555 44 33", true))
    }
}
