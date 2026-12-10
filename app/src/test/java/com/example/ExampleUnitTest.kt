package com.example

import com.example.data.model.Bed
import com.example.data.model.BedStatus
import com.example.data.model.BookingStatus
import com.example.data.model.PgFormatters
import com.example.data.model.AuthInputValidator
import com.example.data.model.Property
import com.example.data.model.SignUpDraft
import com.example.data.model.UserRole
import com.example.data.model.VisitStatus
import com.example.data.model.safeEnum
import com.example.ui.viewmodel.ExploreFilter
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        val unexpiringReservedBed = Bed(id = "b5", status = BedStatus.RESERVED.name, reservationExpiresAt = null)

        assertTrue(availableBed.isEffectivelyAvailable(now))
        assertFalse(activeReservedBed.isEffectivelyAvailable(now))
        assertTrue(expiredReservedBed.isEffectivelyAvailable(now))
        assertFalse(occupiedBed.isEffectivelyAvailable(now))
        assertFalse(unexpiringReservedBed.isEffectivelyAvailable(now))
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

    @Test
    fun authInputValidator_validatesEmailAndNormalizesPhone() {
        assertTrue(AuthInputValidator.isValidEmail("sr8705589@gmail.com"))
        assertTrue(AuthInputValidator.isValidEmail("  user.name+pg@domain.co.in "))
        assertFalse(AuthInputValidator.isValidEmail("invalid-email"))
        assertFalse(AuthInputValidator.isValidEmail("missing@tld"))

        assertEquals("+919876543210", AuthInputValidator.normalizeE164Phone("98765 43210"))
        assertEquals("+919876543210", AuthInputValidator.normalizeE164Phone("09876543210"))
        assertEquals("+14155552671", AuthInputValidator.normalizeE164Phone("+1 (415) 555-2671"))
        assertNull(AuthInputValidator.normalizeE164Phone("12345"))
    }

    @Test
    fun signUpDraft_validatesTenantAndOwnerKycRules() {
        val missingEmail = SignUpDraft(displayName = "Aarav Sharma", email = "", role = UserRole.TENANT)
        assertFalse(missingEmail.isValidUserSignUp())

        val blankName = SignUpDraft(displayName = "   ", email = "aarav@example.com", role = UserRole.TENANT)
        assertFalse(blankName.isValidUserSignUp())

        val validTenant = SignUpDraft(
            displayName = "  Aarav Sharma ",
            email = "aarav@example.com",
            role = UserRole.TENANT,
            phone = "  ",
            city = "Bengaluru"
        )
        assertTrue(validTenant.isValidUserSignUp())
        assertEquals("Aarav Sharma", validTenant.trimmedName)
        assertEquals("aarav@example.com", validTenant.trimmedEmail)
        assertNull(validTenant.trimmedPhone)
        assertEquals("Bengaluru", validTenant.trimmedCity)
        assertFalse(validTenant.hasCompleteOwnerKyc())

        val ownerWithoutOptionalKyc = SignUpDraft(
            displayName = "Meera Nair",
            email = "meera@example.com",
            role = UserRole.OWNER
        )
        assertTrue(ownerWithoutOptionalKyc.isValidUserSignUp())
        assertFalse(ownerWithoutOptionalKyc.hasCompleteOwnerKyc())

        val ownerPartialKycMissingUpi = SignUpDraft(
            displayName = "Meera Nair",
            email = "meera@example.com",
            role = UserRole.OWNER,
            phone = "9876543210",
            city = "Pune",
            businessName = "Courtyard Stay"
        )
        assertFalse(ownerPartialKycMissingUpi.isValidUserSignUp())
        assertFalse(ownerPartialKycMissingUpi.hasCompleteOwnerKyc())

        val ownerCompleteKyc = SignUpDraft(
            displayName = "Meera Nair",
            email = "meera@example.com",
            role = UserRole.OWNER,
            phone = "9876543210",
            city = "Pune",
            businessName = "Courtyard Stay",
            upiId = "courtyard@okicici"
        )
        assertTrue(ownerCompleteKyc.isValidUserSignUp())
        assertTrue(ownerCompleteKyc.hasCompleteOwnerKyc())

        val invalidPhoneSignUp = SignUpDraft(
            displayName = "Aarav Sharma",
            email = "aarav@example.com",
            role = UserRole.TENANT,
            phone = "12345"
        )
        assertFalse(invalidPhoneSignUp.isValidUserSignUp())

        val validLoginDraft = SignUpDraft(
            email = "aarav@example.com",
            phone = "+14155552671",
            isSignUp = false
        )
        assertNull(validLoginDraft.validationError())
    }
}
