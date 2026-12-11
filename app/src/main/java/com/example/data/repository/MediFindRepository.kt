package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.Doctor
import com.example.data.model.DoctorReview
import com.example.data.model.PatientProfile
import com.example.data.model.SlotLock
import com.example.data.model.buildSlotKey
import com.example.data.model.buildSlotLockId
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SlotAlreadyBookedException : IllegalStateException("Slot already booked")

class MediFindRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureSeededDoctors() {
        val uid = requireUserId()
        DoctorSeeder.seedIfEmpty(db, uid)
    }

    fun observeDoctors(): Flow<List<Doctor>> = flow {
        val uid = requireUserId()
        val path = "doctors"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Doctor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePatientProfile(userId: String): Flow<PatientProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "patients/$userId"
        emitAll(
            db.collection("patients").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PatientProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertPatientProfile(
        fullName: String,
        email: String,
        phone: String,
        preferredLanguage: String,
        city: String
    ): Result<Unit> {
        var docPath = "patients/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().ifBlank { "Patient" }.take(80)
            val cleanLang = if (preferredLanguage in listOf("en", "ta", "hi")) preferredLanguage else "en"
            val docRef = db.collection("patients").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "fullName" to cleanName,
                    "email" to email.trim().take(120),
                    "phone" to phone.trim().take(24),
                    "preferredLanguage" to cleanLang,
                    "city" to city.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "email" to email.trim().take(120),
                    "phone" to phone.trim().take(24),
                    "preferredLanguage" to cleanLang,
                    "city" to city.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeSlotLocks(doctorId: String): Flow<List<SlotLock>> = flow {
        val uid = requireUserId()
        val path = "slot_locks"
        emitAll(
            db.collection(path)
                .whereEqualTo("doctorId", doctorId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SlotLock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDoctorReviews(doctorId: String): Flow<List<DoctorReview>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection(path)
                .whereEqualTo("verifiedBooking", true)
                .whereEqualTo("doctorId", doctorId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DoctorReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyAppointments(userId: String): Flow<List<Appointment>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "appointments"
        emitAll(
            db.collection(path)
                .whereEqualTo("patientId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Appointment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun bookAppointment(
        doctor: Doctor,
        patientName: String,
        dateKey: String,
        timeSlot: String,
        symptomNote: String
    ): Result<String> {
        var logPath = "appointments"
        return try {
            val uid = requireUserId()
            require(doctor.id.isNotBlank()) { "Doctor ID is missing" }
            val cleanName = patientName.trim().ifBlank { auth.currentUser?.displayName ?: "Patient" }.take(80)
            val slotKey = buildSlotKey(timeSlot)
            val slotLockId = buildSlotLockId(doctor.id, dateKey, timeSlot)
            val appointmentId = "appt_${UUID.randomUUID().toString().replace("-", "").take(16)}"

            val slotLockRef = db.collection("slot_locks").document(slotLockId)
            val appointmentRef = db.collection("appointments").document(appointmentId)
            logPath = appointmentRef.path

            val cleanNote = symptomNote.trim().take(250)
            val appointmentPayload = mutableMapOf<String, Any>(
                "patientId" to uid,
                "patientName" to cleanName,
                "doctorId" to doctor.id,
                "doctorName" to doctor.name.take(100),
                "specialty" to doctor.specialty.take(60),
                "clinicName" to doctor.clinicName.take(100),
                "clinicAddress" to doctor.clinicAddress.take(200),
                "dateKey" to dateKey,
                "timeSlot" to timeSlot.take(20),
                "slotLockId" to slotLockId,
                "consultationFee" to doctor.consultationFee,
                "status" to AppointmentStatus.CONFIRMED.name,
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) {
                appointmentPayload["symptomNote"] = cleanNote
            }

            val slotLockPayload = mapOf(
                "doctorId" to doctor.id,
                "dateKey" to dateKey,
                "slotKey" to slotKey,
                "timeSlot" to timeSlot.take(20),
                "patientId" to uid,
                "appointmentId" to appointmentId,
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runTransaction { transaction ->
                val lockSnapshot = transaction.get(slotLockRef)
                if (lockSnapshot.exists()) {
                    throw SlotAlreadyBookedException()
                }
                transaction.set(appointmentRef, appointmentPayload)
                transaction.set(slotLockRef, slotLockPayload)
            }.await()

            Result.success(appointmentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, logPath)
            Result.failure(e)
        }
    }

    suspend fun markAppointmentCompleted(appointmentId: String): Result<Unit> {
        val docPath = "appointments/$appointmentId"
        return try {
            requireUserId()
            require(appointmentId.isNotBlank())
            db.collection("appointments").document(appointmentId)
                .update(
                    mapOf(
                        "status" to AppointmentStatus.COMPLETED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelAppointment(appointment: Appointment): Result<Unit> {
        val docPath = "appointments/${appointment.id}"
        return try {
            requireUserId()
            require(appointment.id.isNotBlank())
            val batch = db.batch()
            val apptRef = db.collection("appointments").document(appointment.id)
            batch.update(
                apptRef,
                mapOf(
                    "status" to AppointmentStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (appointment.slotLockId.isNotBlank()) {
                val lockRef = db.collection("slot_locks").document(appointment.slotLockId)
                batch.delete(lockRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitVerifiedReview(
        appointment: Appointment,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val reviewPath = "reviews/${appointment.id}"
        return try {
            val uid = requireUserId()
            require(appointment.id.isNotBlank()) { "Appointment ID required" }
            require(appointment.parsedStatus == AppointmentStatus.COMPLETED) { "Appointment must be completed" }
            require(!appointment.reviewed) { "Review already submitted" }
            val boundedRating = rating.coerceIn(1, 5)
            val cleanComment = comment.trim()
            require(cleanComment.length in 3..500) { "Review must be 3 to 500 characters" }

            val batch = db.batch()
            val reviewRef = db.collection("reviews").document(appointment.id)
            val apptRef = db.collection("appointments").document(appointment.id)
            val doctorRef = db.collection("doctors").document(appointment.doctorId)

            batch.set(
                reviewRef,
                mapOf(
                    "appointmentId" to appointment.id,
                    "doctorId" to appointment.doctorId,
                    "patientId" to uid,
                    "patientName" to appointment.patientName.ifBlank { "Verified Patient" }.take(80),
                    "rating" to boundedRating.toLong(),
                    "comment" to cleanComment,
                    "verifiedBooking" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                apptRef,
                mapOf(
                    "reviewed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                doctorRef,
                mapOf(
                    "ratingSum" to FieldValue.increment(boundedRating.toDouble()),
                    "reviewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reviewPath)
            Result.failure(e)
        }
    }
}
