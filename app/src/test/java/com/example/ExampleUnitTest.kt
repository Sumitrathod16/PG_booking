package com.example

import com.example.data.model.Bed
import com.example.data.model.BedStatus
import com.example.data.model.BookingStatus
import com.example.data.model.PgFormatters
import com.example.data.model.Property
import com.example.data.model.VisitStatus
import com.example.data.model.safeEnum
import com.example.ui.viewmodel.ExploreFilter
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ExampleUnitTest {
    @Test
    fun bedAvailability_respectsStatusAndReservationExpiry() {
        val now = 1_700_000_000_000L
        val availableBed = Bed(id = "b1", status = BedStatus.AVAILABLE.name)
        val activeReservedBed = Bed(
            id = "b2",
            status = BedStatus.RESERVED.name,
            reservationExpiresAt = Timestamp(Date(now + 60_000L))
        )
        val expiredReservedBed = Bed(
            id = "b3",
            status = BedStatus.RESERVED.name,
            reservationExpiresAt = Timestamp(Date(now - 60_000L))
        )
        val occupiedBed = Bed(id = "b4", status = BedStatus.OCCUPIED.name)

        assertTrue(availableBed.isEffectivelyAvailable(now))
        assertFalse(activeReservedBed.isEffectivelyAvailable(now))
        assertTrue(expiredReservedBed.isEffectivelyAvailable(now))
        assertFalse(occupiedBed.isEffectivelyAvailable(now))
    }

    @Test
    fun safeEnum_fallsBackGracefullyOnUnknownValues() {
        val parsed = safeEnum("UNKNOWN_STATUS", BookingStatus.PENDING_APPROVAL)
        assertEquals(BookingStatus.PENDING_APPROVAL, parsed)
        assertEquals(BookingStatus.REFUND_REQUESTED, safeEnum("REFUND_REQUESTED", BookingStatus.CONFIRMED))
        assertEquals(BookingStatus.REFUNDED, safeEnum("REFUNDED", BookingStatus.CONFIRMED))
        assertEquals(VisitStatus.CONFIRMED, safeEnum("CONFIRMED", VisitStatus.REQUESTED))
    }

    @Test
    fun exploreFilter_requiredAmenitiesMatchesCaseInsensitively() {
        val prop = Property(
            id = "p1",
            name = "Courtyard Living",
            amenities = listOf("High-Speed Wi-Fi", "Home-style Meals", "Air Conditioning")
        )
        val filter = ExploreFilter(requiredAmenities = setOf("high-speed wi-fi", "Air Conditioning"))
        val missingFilter = ExploreFilter(requiredAmenities = setOf("Gym Access"))

        assertTrue(filter.requiredAmenities.all { req -> prop.amenities.any { it.equals(req, ignoreCase = true) } })
        assertFalse(missingFilter.requiredAmenities.all { req -> prop.amenities.any { it.equals(req, ignoreCase = true) } })
    }

    @Test
    fun formatInr_formatsIndianRupees() {
        val formatted = PgFormatters.formatInr(14500L)
        assertTrue(formatted.contains("14,500"))
    }
}
