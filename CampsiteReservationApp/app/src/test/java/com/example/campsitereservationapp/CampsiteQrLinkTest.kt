/**
 * This file tests CampsiteQrLink, the link stored in every campsite's QR code
 *
 * AI use:
 * - These tests were written help of gemini.
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.qrcode.CampsiteQrLink
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests for [CampsiteQrLink] (US 02.02.01, US 01.12.01). */
class CampsiteQrLinkTest {

    @Test
    fun build_shouldMatchTheDeepLinkPattern() {
        assertEquals("basecamp://campsite/listing-two-jack", CampsiteQrLink.build("listing-two-jack"))
        assertEquals(CampsiteQrLink.URI_PATTERN.replace("{listingId}", "abc"), CampsiteQrLink.build("abc"))
    }
}
