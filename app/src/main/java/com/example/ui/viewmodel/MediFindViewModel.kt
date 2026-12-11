package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.location.LocationHelper
import com.example.data.location.UserLocation
import com.example.data.model.Appointment
import com.example.data.model.Doctor
import com.example.data.model.DoctorReview
import com.example.data.model.PatientProfile
import com.example.data.model.SlotLock
import com.example.data.model.SymptomGuide
import com.example.data.model.SymptomSuggestion
import com.example.data.places.GooglePlacesClient
import com.example.data.places.NearbyPlaceClinic
import com.example.data.repository.MediFindRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DoctorSortMode {
    TOP_RANKED,
    NEAREST,
    LOWEST_FEE,
    MOST_EXPERIENCED
}

data class RankedDoctorItem(
    val doctor: Doctor,
    val distanceKm: Double?,
    val score: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
class MediFindViewModel(
    private val repository: MediFindRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String
) : ViewModel() {

    private val placesClient = GooglePlacesClient()

    private val _userLocation = MutableStateFlow<UserLocation?>(null)
    val userLocation: StateFlow<UserLocation?> = _userLocation.asStateFlow()

    private val _isFetchingLocation = MutableStateFlow(false)
    val isFetchingLocation: StateFlow<Boolean> = _isFetchingLocation.asStateFlow()

    private val _nearbyPlaces = MutableStateFlow<List<NearbyPlaceClinic>>(emptyList())
    val nearbyPlaces: StateFlow<List<NearbyPlaceClinic>> = _nearbyPlaces.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSpecialty = MutableStateFlow<String?>(null)
    val selectedSpecialty: StateFlow<String?> = _selectedSpecialty.asStateFlow()

    private val _selectedSymptom = MutableStateFlow<SymptomSuggestion?>(null)
    val selectedSymptom: StateFlow<SymptomSuggestion?> = _selectedSymptom.asStateFlow()

    private val _sortMode = MutableStateFlow(DoctorSortMode.TOP_RANKED)
    val sortMode: StateFlow<DoctorSortMode> = _sortMode.asStateFlow()

    private val _selectedDoctorId = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureSeededDoctors()
        }
    }

    val doctorsState: StateFlow<UiState<List<Doctor>>> = repository.observeDoctors()
        .map<List<Doctor>, UiState<List<Doctor>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing doctors", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load doctors"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val patientProfileState: StateFlow<UiState<PatientProfile?>> = repository.observePatientProfile(currentUserId)
        .map<PatientProfile?, UiState<PatientProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing patient profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val appointmentsState: StateFlow<UiState<List<Appointment>>> = repository.observeMyAppointments(currentUserId)
        .map<List<Appointment>, UiState<List<Appointment>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing appointments", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load appointments"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val selectedDoctorReviews: StateFlow<List<DoctorReview>> = _selectedDoctorId
        .flatMapLatest { doctorId ->
            if (doctorId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDoctorReviews(doctorId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing doctor reviews", error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val selectedDoctorSlotLocks: StateFlow<List<SlotLock>> = _selectedDoctorId
        .flatMapLatest { doctorId ->
            if (doctorId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSlotLocks(doctorId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing slot locks", error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val rankedDoctors: StateFlow<UiState<List<RankedDoctorItem>>> = combine(
        doctorsState,
        _userLocation,
        _searchQuery,
        _selectedSpecialty,
        _sortMode
    ) { docState, loc, query, specialtyFilter, sort ->
        when (docState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> UiState.Error(docState.message)
            is UiState.Success -> {
                val suggestedByQuery = SymptomGuide.suggestForQuery(query)
                val q = query.trim().lowercase()

                val mapped = docState.data.map { doctor ->
                    val dist = loc?.let {
                        LocationHelper.haversineKm(it.latitude, it.longitude, doctor.latitude, doctor.longitude)
                    }
                    val score = doctor.rankingBreakdown().totalScore
                    RankedDoctorItem(doctor = doctor, distanceKm = dist, score = score)
                }

                val filtered = mapped.filter { item ->
                    val d = item.doctor
                    val matchesSpecialty = specialtyFilter == null ||
                        d.specialty.equals(specialtyFilter, ignoreCase = true)
                    val matchesQuery = q.isBlank() ||
                        d.name.lowercase().contains(q) ||
                        d.specialty.lowercase().contains(q) ||
                        d.clinicName.lowercase().contains(q) ||
                        d.city.lowercase().contains(q) ||
                        (suggestedByQuery != null && d.specialty.equals(suggestedByQuery.specialistKey, ignoreCase = true))
                    matchesSpecialty && matchesQuery
                }

                val sorted = when (sort) {
                    DoctorSortMode.TOP_RANKED -> filtered.sortedByDescending { it.score }
                    DoctorSortMode.NEAREST -> filtered.sortedWith(
                        compareBy<RankedDoctorItem> { it.distanceKm ?: Double.MAX_VALUE }
                            .thenByDescending { it.score }
                    )
                    DoctorSortMode.LOWEST_FEE -> filtered.sortedBy { it.doctor.consultationFee }
                    DoctorSortMode.MOST_EXPERIENCED -> filtered.sortedByDescending { it.doctor.experienceYears }
                }
                UiState.Success(sorted)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    fun selectDoctorForDetail(doctorId: String) {
        _selectedDoctorId.value = doctorId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        val matched = SymptomGuide.suggestForQuery(query)
        _selectedSymptom.value = matched
    }

    fun applySymptomSuggestion(symptom: SymptomSuggestion) {
        _selectedSymptom.value = symptom
        _selectedSpecialty.value = symptom.specialistKey
        _searchQuery.value = ""
    }

    fun clearSpecialtyFilter() {
        _selectedSpecialty.value = null
        _selectedSymptom.value = null
        _searchQuery.value = ""
    }

    fun setSortMode(mode: DoctorSortMode) {
        _sortMode.value = mode
    }

    fun refreshUserLocation(context: Context, switchToNearestSort: Boolean = false) {
        viewModelScope.launch {
            _isFetchingLocation.value = true
            val loc = LocationHelper.fetchCurrentLocation(context)
            _userLocation.value = loc
            if (loc != null) {
                if (switchToNearestSort) {
                    _sortMode.value = DoctorSortMode.NEAREST
                }
                if (placesClient.isConfigured()) {
                    _nearbyPlaces.value = placesClient.fetchNearbyClinics(loc.latitude, loc.longitude)
                }
            }
            _isFetchingLocation.value = false
        }
    }

    fun isGooglePlacesEnabled(): Boolean = placesClient.isConfigured()

    fun resolvedPatientName(): String {
        val profile = (patientProfileState.value as? UiState.Success)?.data
        return profile?.fullName?.takeIf { it.isNotBlank() }
            ?: userDisplayName.ifBlank { "Patient" }
    }

    fun defaultDisplayName(): String = userDisplayName
    fun defaultEmail(): String = userEmail

    suspend fun saveProfile(
        fullName: String,
        phone: String,
        preferredLanguage: String,
        city: String
    ): Result<Unit> = repository.upsertPatientProfile(
        fullName = fullName,
        email = userEmail,
        phone = phone,
        preferredLanguage = preferredLanguage,
        city = city
    )

    suspend fun bookAppointment(
        doctor: Doctor,
        dateKey: String,
        timeSlot: String,
        symptomNote: String
    ): Result<String> = repository.bookAppointment(
        doctor = doctor,
        patientName = resolvedPatientName(),
        dateKey = dateKey,
        timeSlot = timeSlot,
        symptomNote = symptomNote
    )

    suspend fun markCompleted(appointmentId: String): Result<Unit> =
        repository.markAppointmentCompleted(appointmentId)

    suspend fun cancelAppointment(appointment: Appointment): Result<Unit> =
        repository.cancelAppointment(appointment)

    suspend fun submitVerifiedReview(
        appointment: Appointment,
        rating: Int,
        comment: String
    ): Result<Unit> = repository.submitVerifiedReview(appointment, rating, comment)

    private companion object {
        const val TAG = "MediFindVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

fun resolveDisplayName(user: FirebaseUser): String =
    user.displayName?.takeIf { it.isNotBlank() }
        ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Patient"
