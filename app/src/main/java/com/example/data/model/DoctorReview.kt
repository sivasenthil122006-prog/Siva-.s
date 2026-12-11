package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class DoctorReview(
    @DocumentId val id: String = "",
    val appointmentId: String = "",
    val doctorId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val verifiedBooking: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)
