/**
 * CampsiteQrLink.kt
 *
 * Defines the link encoded in every campsite QR code (basecamp://campsite/{listingId}). It is the
 * single shared definition used to build the code on the owner side and to match the deep link
 * that opens the campsite's details when an entrant scans it with their camera (US 01.12.01).
 *
 * AI use:
 * - Q: Why scan with the phone's camera app instead of an in-app scanner?
 *   A: The camera already reads QR codes, and a basecamp:// deep link opens the app directly, so
 *      no scanner screen or camera permission is needed.
 * - Q: Scanning opened a web page instead of the app. What's wrong?
 *   A: Use the app's own basecamp:// scheme, registered as a deep link in AndroidManifest.xml.
 * - Q: After scanning I can't go back. Should it go to search or home?
 *   A: Open the campsite on top of the home screen so Back returns home.
 * - Claude helped with parts of this code.
 */
package com.example.campsitereservationapp.qrcode

/**
 * The link stored inside a campsite's promotional QR code (US 02.02.01, US 01.12.01), for example
 * `basecamp://campsite/abc123`. The owner side builds it, and the same pattern is registered as a
 * deep link in AndroidManifest.xml and on the `userSignUp` route, so scanning it with the phone's
 * camera app opens the app on that campsite's details.
 */
object CampsiteQrLink {

    const val SCHEME = "basecamp"

    const val HOST = "campsite"

    const val URI_PATTERN = "$SCHEME://$HOST/{listingId}"

    private const val PREFIX = "$SCHEME://$HOST/"

    /** The link to put in the QR code for the campsite with [listingId]. */
    fun build(listingId: String): String = PREFIX + listingId
}
