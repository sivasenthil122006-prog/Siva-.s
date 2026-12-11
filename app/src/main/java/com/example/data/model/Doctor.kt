package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.min
import kotlin.math.roundToInt

@Keep
@IgnoreExtraProperties
data class Doctor(
    @DocumentId val id: String = "",
    val createdByUid: String = "",
    val name: String = "",
    val specialty: String = "",
    val qualification: String = "",
    val experienceYears: Long = 0L,
    val registrationNumber: String = "",
    val clinicName: String = "",
    val clinicAddress: String = "",
    val city: String = "",
    val timings: String = "",
    val consultationFee: Long = 0L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val verified: Boolean = false,
    val active: Boolean = true,
    val ratingSum: Double = 0.0,
    val reviewCount: Long = 0L,
    val languagesSpoken: List<String> = emptyList(),
    val availableSlots: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageRating: Double
        get() = if (reviewCount > 0L) (ratingSum / reviewCount.toDouble()).coerceIn(0.0, 5.0) else 0.0

    fun rankingBreakdown(): RankingBreakdown {
        val ratingPts = (averageRating / 5.0) * 45.0
        val reviewPts = (min(reviewCount.toDouble(), 100.0) / 100.0) * 20.0
        val expPts = (min(experienceYears.toDouble(), 25.0) / 25.0) * 20.0
        val verifiedPts = if (verified) 15.0 else 0.0
        val total = (ratingPts + reviewPts + expPts + verifiedPts).roundToInt().coerceIn(0, 100)
        return RankingBreakdown(
            ratingPoints = ratingPts,
            reviewPoints = reviewPts,
            experiencePoints = expPts,
            verifiedPoints = verifiedPts,
            totalScore = total
        )
    }
}

data class RankingBreakdown(
    val ratingPoints: Double,
    val reviewPoints: Double,
    val experiencePoints: Double,
    val verifiedPoints: Double,
    val totalScore: Int
)
