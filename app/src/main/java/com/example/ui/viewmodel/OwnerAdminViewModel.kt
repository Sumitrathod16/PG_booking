package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ApprovalStatus
import com.example.data.model.Bed
import com.example.data.model.BedStatus
import com.example.data.model.Booking
import com.example.data.model.CommissionRecord
import com.example.data.model.GenderType
import com.example.data.model.OwnerProfile
import com.example.data.model.OwnerVerificationStatus
import com.example.data.model.Payment
import com.example.data.model.PayoutRecord
import com.example.data.model.PlatformConfig
import com.example.data.model.Property
import com.example.data.model.PropertyType
import com.example.data.model.Review
import com.example.data.model.Room
import com.example.data.model.SharingType
import com.example.data.model.VisitRequest
import com.example.data.model.VisitStatus
import com.example.data.repository.MediaRepository
import com.example.data.repository.OwnerAndAdminRepository
import com.example.data.repository.PaymentBackendClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class OwnerAdminViewModel(
    private val repo: OwnerAndAdminRepository,
    private val mediaRepo: MediaRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedOwnerPropertyId = MutableStateFlow<String?>(null)
    private val _selectedAdminReviewPropertyId = MutableStateFlow<String?>(null)
    private val _adminEnabled = MutableStateFlow(false)
    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _mediaUploading = MutableStateFlow(false)
    val mediaUploading: StateFlow<Boolean> = _mediaUploading.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            _adminEnabled.value = repo.isCurrentUserAdmin()
        }
    }

    // --- Owner Flows ---
    val ownerProfileState: StateFlow<UiState<OwnerProfile?>> =
        repo.observeOwnerProfile(currentUserId)
            .asUiState(TAG, "Failed to load owner profile")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerPropertiesState: StateFlow<UiState<List<Property>>> =
        repo.observeOwnerProperties(currentUserId)
            .asUiState(TAG, "Failed to load your properties")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerRoomsState: StateFlow<UiState<List<Room>>> =
        _selectedOwnerPropertyId.flatMapLatest { propId ->
            if (propId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repo.observeOwnerRooms(propId, currentUserId).asUiState(TAG, "Failed to load rooms")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerBedsState: StateFlow<UiState<List<Bed>>> =
        _selectedOwnerPropertyId.flatMapLatest { propId ->
            if (propId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repo.observeOwnerBeds(propId, currentUserId).asUiState(TAG, "Failed to load beds")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerBookingsState: StateFlow<UiState<List<Booking>>> =
        repo.observeOwnerBookings(currentUserId)
            .asUiState(TAG, "Failed to load owner bookings")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerVisitsState: StateFlow<UiState<List<VisitRequest>>> =
        repo.observeOwnerVisits(currentUserId)
            .asUiState(TAG, "Failed to load visit requests")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerCommissionsState: StateFlow<UiState<List<CommissionRecord>>> =
        repo.observeOwnerCommissions(currentUserId)
            .asUiState(TAG, "Failed to load commission records")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerPayoutsState: StateFlow<UiState<List<PayoutRecord>>> =
        repo.observeOwnerPayouts(currentUserId)
            .asUiState(TAG, "Failed to load payout history")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // --- Admin Flows (Strictly gated behind verified admin status) ---
    val adminOwnersState: StateFlow<UiState<List<OwnerProfile>>> =
        _adminEnabled.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(UiState.Success(emptyList()))
            else repo.observeAllOwnerProfiles().asUiState(TAG, "Failed to load owner profiles")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminPropertiesState: StateFlow<UiState<List<Property>>> =
        _adminEnabled.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(UiState.Success(emptyList()))
            else repo.observeAllProperties().asUiState(TAG, "Failed to load properties")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminBookingsState: StateFlow<UiState<List<Booking>>> =
        _adminEnabled.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(UiState.Success(emptyList()))
            else repo.observeAllBookings().asUiState(TAG, "Failed to load bookings")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminPaymentsState: StateFlow<UiState<List<Payment>>> =
        _adminEnabled.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(UiState.Success(emptyList()))
            else repo.observeAllPayments().asUiState(TAG, "Failed to load payments")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminPayoutsState: StateFlow<UiState<List<PayoutRecord>>> =
        _adminEnabled.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(UiState.Success(emptyList()))
            else repo.observeAllPayouts().asUiState(TAG, "Failed to load payouts")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminVisitsState: StateFlow<UiState<List<VisitRequest>>> =
        _adminEnabled.flatMapLatest { isAdmin ->
            if (!isAdmin) flowOf(UiState.Success(emptyList()))
            else repo.observeAllVisits().asUiState(TAG, "Failed to load visits")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val selectedAdminReviewPropertyId: StateFlow<String?> = _selectedAdminReviewPropertyId.asStateFlow()

    val adminReviewsState: StateFlow<UiState<List<Review>>> =
        kotlinx.coroutines.flow.combine(_adminEnabled, _selectedAdminReviewPropertyId) { isAdmin, propId ->
            isAdmin to propId
        }.flatMapLatest { (isAdmin, propId) ->
            if (!isAdmin || propId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repo.observePropertyReviewsForAdmin(propId).asUiState(TAG, "Failed to load property reviews")
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val platformConfigState: StateFlow<UiState<PlatformConfig>> =
        repo.observePlatformConfig()
            .asUiState(TAG, "Failed to load platform config")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun selectAdminReviewProperty(propertyId: String?) {
        _selectedAdminReviewPropertyId.value = propertyId
    }

    fun selectOwnerProperty(propertyId: String?) {
        _selectedOwnerPropertyId.value = propertyId
    }

    fun saveOwnerProfile(businessName: String, contactPhone: String, city: String, upiId: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.saveOwnerProfile(businessName, contactPhone, city, upiId)
                .onSuccess { _events.tryEmit("Owner KYC profile submitted!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save owner profile") }
            _actionBusy.value = false
        }
    }

    fun uploadPickedPhotos(
        context: Context,
        uris: List<Uri>,
        maxCount: Int,
        onUploaded: (List<String>) -> Unit
    ) {
        if (uris.isEmpty() || maxCount <= 0) return
        viewModelScope.launch {
            _mediaUploading.value = true
            mediaRepo.uploadPickedImages(context, uris, maxCount)
                .onSuccess { keys ->
                    if (keys.isNotEmpty()) {
                        onUploaded(keys)
                        _events.tryEmit("Uploaded ${keys.size} photo(s) to cloud storage.")
                    }
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Could not upload selected photo(s).")
                }
            _mediaUploading.value = false
        }
    }

    fun createProperty(
        ownerName: String,
        name: String,
        city: String,
        locality: String,
        address: String,
        genderType: GenderType,
        propertyType: PropertyType = PropertyType.PG,
        monthlyRentStart: Long,
        securityDeposit: Long,
        instantBookingEnabled: Boolean,
        description: String,
        amenities: List<String>,
        houseRules: List<String>,
        imageKeys: List<String>,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.createProperty(
                ownerName = ownerName,
                name = name,
                city = city,
                locality = locality,
                address = address,
                genderType = genderType,
                propertyType = propertyType,
                monthlyRentStart = monthlyRentStart,
                securityDeposit = securityDeposit,
                instantBookingEnabled = instantBookingEnabled,
                description = description,
                amenities = amenities,
                houseRules = houseRules,
                imageKeys = imageKeys
            )
                .onSuccess { id ->
                    _events.tryEmit("Property created! Add rooms & beds, then await Admin approval.")
                    onCreated(id)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not create property") }
            _actionBusy.value = false
        }
    }

    fun updateProperty(
        property: Property,
        name: String,
        city: String,
        locality: String,
        address: String,
        genderType: GenderType,
        propertyType: PropertyType = PropertyType.PG,
        monthlyRentStart: Long,
        securityDeposit: Long,
        instantBookingEnabled: Boolean,
        description: String,
        amenities: List<String>,
        houseRules: List<String>,
        imageKeys: List<String>
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.updateProperty(
                property = property,
                name = name,
                city = city,
                locality = locality,
                address = address,
                genderType = genderType,
                propertyType = propertyType,
                monthlyRentStart = monthlyRentStart,
                securityDeposit = securityDeposit,
                instantBookingEnabled = instantBookingEnabled,
                description = description,
                amenities = amenities,
                houseRules = houseRules,
                imageKeys = imageKeys
            )
                .onSuccess { _events.tryEmit("Listing details updated!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update property") }
            _actionBusy.value = false
        }
    }

    fun addRoomWithBeds(
        property: Property,
        roomNumber: String,
        floor: String,
        sharingType: SharingType,
        monthlyRent: Long,
        securityDeposit: Long,
        imageKeys: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.addRoomWithBeds(property, roomNumber, floor, sharingType, monthlyRent, securityDeposit, imageKeys)
                .onSuccess { _events.tryEmit("Room $roomNumber (${sharingType.defaultBeds} beds) added!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to add room") }
            _actionBusy.value = false
        }
    }

    fun updateRoom(
        property: Property,
        room: Room,
        roomNumber: String,
        floor: String,
        monthlyRent: Long,
        securityDeposit: Long,
        imageKeys: List<String>
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.updateRoom(property, room, roomNumber, floor, monthlyRent, securityDeposit, imageKeys)
                .onSuccess { _events.tryEmit("Room $roomNumber updated!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update room") }
            _actionBusy.value = false
        }
    }

    fun deleteRoom(property: Property, room: Room) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.deleteRoom(property, room)
                .onSuccess { _events.tryEmit("Room ${room.roomNumber} deleted") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not delete room") }
            _actionBusy.value = false
        }
    }

    fun deleteProperty(property: Property, asAdmin: Boolean = false, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.deleteProperty(property, asAdmin)
                .onSuccess {
                    _events.tryEmit("${property.name} deleted")
                    onDeleted()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not delete listing") }
            _actionBusy.value = false
        }
    }

    fun updateBedStatus(property: Property, bed: Bed, status: BedStatus) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.updateBedStatus(property, bed, status)
                .onSuccess { _events.tryEmit("Bed ${bed.bedCode} set to ${status.label}") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update bed") }
            _actionBusy.value = false
        }
    }

    fun processBookingRequest(booking: Booking, approve: Boolean) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.processBookingRequest(booking, approve)
                .onSuccess {
                    _events.tryEmit(if (approve) "Booking approved & bed locked for tenant!" else "Booking rejected")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Action failed") }
            _actionBusy.value = false
        }
    }

    fun processVisitRequest(visit: VisitRequest, confirm: Boolean) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.processVisitRequest(visit, confirm)
                .onSuccess {
                    _events.tryEmit(if (confirm) "Visit confirmed & tenant notified!" else "Visit request declined")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update visit request") }
            _actionBusy.value = false
        }
    }

    fun requestPayout(ownerProfile: OwnerProfile?, commissions: List<CommissionRecord>) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.requestOwnerPayout(ownerProfile, commissions)
                .onSuccess { _events.tryEmit("Payout request submitted to Admin!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Payout request failed") }
            _actionBusy.value = false
        }
    }

    fun verifyOwner(ownerId: String, status: OwnerVerificationStatus, reason: String? = null) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.verifyOwner(ownerId, status, reason)
                .onSuccess { _events.tryEmit("Owner marked ${status.label}") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update owner") }
            _actionBusy.value = false
        }
    }

    fun updatePropertyApproval(property: Property, status: ApprovalStatus, reason: String? = null) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.updatePropertyApproval(property, status, reason)
                .onSuccess { _events.tryEmit("${property.name} marked ${status.label}") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update property status") }
            _actionBusy.value = false
        }
    }

    fun adminUpdateVisitStatus(visit: VisitRequest, nextStatus: VisitStatus) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.adminUpdateVisitStatus(visit, nextStatus)
                .onSuccess { _events.tryEmit("Visit marked ${nextStatus.label}") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update visit") }
            _actionBusy.value = false
        }
    }

    fun deleteReviewAsAdmin(propertyId: String, reviewId: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.deleteReviewAsAdmin(propertyId, reviewId)
                .onSuccess { _events.tryEmit("Review deleted & rating recalculated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete review") }
            _actionBusy.value = false
        }
    }

    fun settlePayout(payout: PayoutRecord, referenceNote: String, context: Context? = null) {
        viewModelScope.launch {
            _actionBusy.value = true
            val result = if (context != null && PaymentBackendClient.isConfigured(context)) {
                PaymentBackendClient.settleOwnerPayout(context, payout.id, referenceNote)
            } else {
                repo.settlePayout(payout, referenceNote)
            }
            result
                .onSuccess { _events.tryEmit("Payout settled!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Settlement failed") }
            _actionBusy.value = false
        }
    }

    fun processAdminRefund(booking: Booking, context: Context? = null) {
        viewModelScope.launch {
            _actionBusy.value = true
            val result = if (context != null && PaymentBackendClient.isConfigured(context)) {
                PaymentBackendClient.processRazorpayRefund(context, booking.id).map { }
            } else {
                repo.processAdminRefund(booking)
            }
            result
                .onSuccess { _events.tryEmit("Refund processed & bed released!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Refund processing failed") }
            _actionBusy.value = false
        }
    }

    fun updatePlatformConfig(commissionPercent: Long, reservationMinutes: Long) {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.updatePlatformConfig(commissionPercent, reservationMinutes)
                .onSuccess { _events.tryEmit("Platform config updated!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Config update failed") }
            _actionBusy.value = false
        }
    }

    fun seedStarterMarketplace() {
        viewModelScope.launch {
            _actionBusy.value = true
            repo.seedStarterMarketplace()
                .onSuccess { _events.tryEmit("Published 3 curated PG listings!") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to publish starter PGs") }
            _actionBusy.value = false
        }
    }

    private companion object {
        const val TAG = "OwnerAdminVM"
    }
}
