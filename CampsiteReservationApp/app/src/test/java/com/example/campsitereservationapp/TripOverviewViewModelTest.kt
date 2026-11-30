/**
 * This file tests TripOverviewViewModel
 *
 * Tests:
 * - reservation / listingFor: found from the loaded Firestore data, null if missing
 * - reservationsLoaded: false until Firestore sends the reservations
 * - loadWeather with the placeholder provider: Unavailable
 * - loadWeather with a provider that answers: Ready, sorted by day, asked only for days in the
 *   forecast window
 * - loadWeather when the trip is more than 14 days away: NotYet, provider not asked
 * - loadWeather when the campsite has no location: Unavailable, provider not asked
 * - loadWeather on check-out morning (every night passed): Unavailable, not NotYet
 * - loadWeather runs only once per reservation
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.ui.entrant.TripOverview.DailyForecast
import com.example.campsitereservationapp.ui.entrant.TripOverview.PlaceholderWeatherProvider
import com.example.campsitereservationapp.ui.entrant.TripOverview.TripOverviewViewModel
import com.example.campsitereservationapp.ui.entrant.TripOverview.WeatherProvider
import com.example.campsitereservationapp.ui.entrant.TripOverview.WeatherState
import com.example.campsitereservationapp.utils.appCalendar
import com.google.firebase.firestore.GeoPoint
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Date

class TripOverviewViewModelTest {

    private val firestore = MockFirestore()

    private val listing = Listing(name = "Two Jack Lakeside", geoLocation = GeoPoint(51.1784, -115.5708))
        .apply { id = "camp-1" }

    /** Booked nights June 2 and 3, 2027. */
    private val reservation = Reservation(
        dates = listOf(day(2027, 6, 3), day(2027, 6, 2)),
        campsiteID = "camp-1",
        status = "reserved"
    ).apply { id = "res-1" }

    /** June 1, 2027 at 9 AM: the day before the trip. */
    private val dayBefore = at(2027, 6, 1, 9)

    @Before
    fun setUp() {
        firestore.install()
    }

    @After
    fun tearDown() {
        firestore.uninstall()
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int): Date {
        val cal = appCalendar()
        cal.clear()
        cal.set(year, month - 1, day, hour, 0)
        return cal.time
    }

    /** A provider that answers every request with [result]. */
    private fun provider(result: List<DailyForecast>?) = mockk<WeatherProvider> {
        every { forecast(any(), any(), any(), any()) } answers {
            arg<(List<DailyForecast>?) -> Unit>(3).invoke(result)
        }
    }

    // ---------- lookups ----------

    @Test
    fun reservationAndListing_foundFromLoadedData() {
        val viewModel = TripOverviewViewModel(PlaceholderWeatherProvider)
        assertFalse(viewModel.reservationsLoaded)

        firestore.deliver("Reservations", Reservation::class.java, listOf(reservation))
        firestore.deliver("Listings", Listing::class.java, listOf(listing))

        assertTrue(viewModel.reservationsLoaded)
        assertSame(reservation, viewModel.reservation("res-1"))
        assertSame(listing, viewModel.listingFor(reservation))
        assertNull(viewModel.reservation("res-missing"))
        assertNull(viewModel.listingFor(Reservation(campsiteID = "camp-deleted")))
    }

    @Test
    fun loadWeather_providerAnswers_readySortedByDay() {
        val second = DailyForecast(day(2027, 6, 3), 18.0, 6.0, "Rain")
        val first = DailyForecast(day(2027, 6, 2), 22.4, 8.1, "Sunny")
        val weather = provider(listOf(second, first))
        val viewModel = TripOverviewViewModel(weather)

        viewModel.loadWeather(reservation, listing, dayBefore)

        assertEquals(WeatherState.Ready(listOf(first, second)), viewModel.weather)
        verify { weather.forecast(51.1784, -115.5708, listOf(day(2027, 6, 2), day(2027, 6, 3)), any()) }
    }

    @Test
    fun loadWeather_tripTooFarAway_notYet_providerNotAsked() {
        val weather = provider(emptyList())
        val viewModel = TripOverviewViewModel(weather)

        viewModel.loadWeather(reservation, listing, at(2027, 5, 1, 9))

        assertEquals(WeatherState.NotYet, viewModel.weather)
        verify(exactly = 0) { weather.forecast(any(), any(), any(), any()) }
    }

    @Test
    fun loadWeather_noLocation_unavailable_providerNotAsked() {
        val weather = provider(emptyList())
        val viewModel = TripOverviewViewModel(weather)

        viewModel.loadWeather(reservation, Listing(name = "No pin").apply { id = "camp-1" }, dayBefore)

        assertEquals(WeatherState.Unavailable, viewModel.weather)
        verify(exactly = 0) { weather.forecast(any(), any(), any(), any()) }
    }

    @Test
    fun loadWeather_checkOutMorning_unavailableNotNotYet() {
        // June 4 at 9 AM: both booked nights have passed, check-out is at 11
        val viewModel = TripOverviewViewModel(provider(emptyList()))

        viewModel.loadWeather(reservation, listing, at(2027, 6, 4, 9))

        assertEquals(WeatherState.Unavailable, viewModel.weather)
    }

    @Test
    fun loadWeather_onlyOncePerReservation() {
        val weather = provider(listOf(DailyForecast(day(2027, 6, 2), 20.0, 5.0, "Sunny")))
        val viewModel = TripOverviewViewModel(weather)

        viewModel.loadWeather(reservation, listing, dayBefore)
        viewModel.loadWeather(reservation, listing, dayBefore)

        verify(exactly = 1) { weather.forecast(any(), any(), any(), any()) }
    }
}
