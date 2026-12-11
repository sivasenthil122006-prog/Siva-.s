package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppointmentStatus {
    CONFIRMED,
    COMPLETED,
    CANCELLED;

    companion object {
        fun safeParse(raw: String?): AppointmentStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val doctorId: String = "",
    val doctorName: String = "",
    val specialty: String = "",
    val clinicName: String = "",
    val clinicAddress: String = "",
    val dateKey: String = "",
    val timeSlot: String = "",
    val slotLockId: String = "",
    val consultationFee: Long = 0L,
    val symptomNote: String = "",
    val status: String = AppointmentStatus.CONFIRMED.name,
    val reviewed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AppointmentStatus
        get() = AppointmentStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class SlotLock(
    @DocumentId val id: String = "",
    val doctorId: String = "",
    val dateKey: String = "",
    val slotKey: String = "",
    val timeSlot: String = "",
    val patientId: String = "",
    val appointmentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun buildSlotKey(timeSlot: String): String =
    timeSlot.replace(Regex("[^a-zA-Z0-9]"), "")

fun buildSlotLockId(doctorId: String, dateKey: String, timeSlot: String): String =
    "${doctorId}_${dateKey}_${buildSlotKey(timeSlot)}"
