package com.example.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object DoctorSeeder {

    private data class SeedDoctorSpec(
        val docId: String,
        val name: String,
        val specialty: String,
        val qualification: String,
        val experienceYears: Long,
        val registrationNumber: String,
        val clinicName: String,
        val clinicAddress: String,
        val city: String,
        val timings: String,
        val consultationFee: Long,
        val latitude: Double,
        val longitude: Double,
        val verified: Boolean,
        val ratingSum: Double,
        val reviewCount: Long,
        val languagesSpoken: List<String>,
        val availableSlots: List<String>
    )

    private val initialDoctors = listOf(
        SeedDoctorSpec(
            docId = "doc_ananya_gp",
            name = "Dr. Ananya Krishnan",
            specialty = "General Physician",
            qualification = "MBBS, MD (General Medicine)",
            experienceYears = 14L,
            registrationNumber = "TNMC-84921",
            clinicName = "Arogya Care Clinic",
            clinicAddress = "42 Cathedral Road, Gopalapuram",
            city = "Chennai",
            timings = "Mon–Sat, 9:00 AM – 1:30 PM & 5:00 PM – 8:30 PM",
            consultationFee = 450L,
            latitude = 13.0475,
            longitude = 80.2546,
            verified = true,
            ratingSum = 235.0,
            reviewCount = 48L,
            languagesSpoken = listOf("Tamil", "English", "Hindi"),
            availableSlots = listOf("09:30 AM", "10:15 AM", "11:00 AM", "05:30 PM", "06:15 PM", "07:00 PM")
        ),
        SeedDoctorSpec(
            docId = "doc_karthik_derm",
            name = "Dr. Karthik Subramanian",
            specialty = "Dermatologist",
            qualification = "MBBS, DDVL, MD (Dermatology)",
            experienceYears = 11L,
            registrationNumber = "TNMC-91204",
            clinicName = "ClearSkin & Laser Centre",
            clinicAddress = "18 Wallace Garden, Nungambakkam",
            city = "Chennai",
            timings = "Mon–Sat, 10:00 AM – 2:00 PM & 4:30 PM – 7:30 PM",
            consultationFee = 650L,
            latitude = 13.0589,
            longitude = 80.2498,
            verified = true,
            ratingSum = 301.0,
            reviewCount = 62L,
            languagesSpoken = listOf("Tamil", "English"),
            availableSlots = listOf("10:00 AM", "10:45 AM", "11:30 AM", "04:30 PM", "05:15 PM", "06:00 PM")
        ),
        SeedDoctorSpec(
            docId = "doc_rajesh_ortho",
            name = "Dr. Rajeshwar Nair",
            specialty = "Orthopedic",
            qualification = "MBBS, MS (Orthopedics), Fellowship in Spine",
            experienceYears = 19L,
            registrationNumber = "TNMC-66318",
            clinicName = "Spine & Joint Mobility Clinic",
            clinicAddress = "105 Sardar Patel Road, Adyar",
            city = "Chennai",
            timings = "Mon–Fri, 9:30 AM – 1:00 PM & 5:30 PM – 8:00 PM",
            consultationFee = 750L,
            latitude = 13.0067,
            longitude = 80.2565,
            verified = true,
            ratingSum = 432.0,
            reviewCount = 90L,
            languagesSpoken = listOf("Tamil", "English", "Hindi"),
            availableSlots = listOf("09:30 AM", "10:30 AM", "11:30 AM", "05:30 PM", "06:30 PM", "07:15 PM")
        ),
        SeedDoctorSpec(
            docId = "doc_priya_cardio",
            name = "Dr. Priya Deshmukh",
            specialty = "Cardiologist",
            qualification = "MBBS, MD, DM (Cardiology)",
            experienceYears = 16L,
            registrationNumber = "MMC-74512",
            clinicName = "Pulse Heart Care",
            clinicAddress = "77 Luz Church Road, Mylapore",
            city = "Chennai",
            timings = "Mon–Sat, 10:00 AM – 1:30 PM & 6:00 PM – 8:30 PM",
            consultationFee = 900L,
            latitude = 13.0339,
            longitude = 80.2676,
            verified = true,
            ratingSum = 384.0,
            reviewCount = 78L,
            languagesSpoken = listOf("English", "Hindi", "Tamil"),
            availableSlots = listOf("10:00 AM", "11:00 AM", "12:00 PM", "06:00 PM", "07:00 PM")
        ),
        SeedDoctorSpec(
            docId = "doc_meera_peds",
            name = "Dr. Meera Venkatesh",
            specialty = "Pediatrician",
            qualification = "MBBS, DCH, MD (Pediatrics)",
            experienceYears = 13L,
            registrationNumber = "TNMC-80145",
            clinicName = "LittleSteps Child Clinic",
            clinicAddress = "29 2nd Avenue, Anna Nagar",
            city = "Chennai",
            timings = "Mon–Sat, 9:00 AM – 12:30 PM & 5:00 PM – 8:00 PM",
            consultationFee = 500L,
            latitude = 13.0850,
            longitude = 80.2101,
            verified = true,
            ratingSum = 268.0,
            reviewCount = 55L,
            languagesSpoken = listOf("Tamil", "English", "Hindi"),
            availableSlots = listOf("09:00 AM", "09:45 AM", "10:30 AM", "05:00 PM", "05:45 PM", "06:30 PM")
        ),
        SeedDoctorSpec(
            docId = "doc_arvind_ent",
            name = "Dr. Arvind Sharma",
            specialty = "ENT Specialist",
            qualification = "MBBS, MS (ENT & Head-Neck)",
            experienceYears = 9L,
            registrationNumber = "DMC-95401",
            clinicName = "Sound & Sinus ENT Centre",
            clinicAddress = "14 Greams Lane, Thousand Lights",
            city = "Chennai",
            timings = "Mon–Sat, 10:30 AM – 2:00 PM & 5:30 PM – 8:00 PM",
            consultationFee = 550L,
            latitude = 13.0604,
            longitude = 80.2535,
            verified = true,
            ratingSum = 148.0,
            reviewCount = 32L,
            languagesSpoken = listOf("Hindi", "English", "Tamil"),
            availableSlots = listOf("10:30 AM", "11:15 AM", "12:00 PM", "05:30 PM", "06:15 PM")
        ),
        SeedDoctorSpec(
            docId = "doc_divya_dental",
            name = "Dr. Divya Sundaram",
            specialty = "Dentist",
            qualification = "BDS, MDS (Endodontics)",
            experienceYears = 8L,
            registrationNumber = "TNDC-41209",
            clinicName = "BrightSmile Dental Studio",
            clinicAddress = "56 Velachery Main Road, Guindy",
            city = "Chennai",
            timings = "Tue–Sun, 10:00 AM – 1:30 PM & 4:00 PM – 8:00 PM",
            consultationFee = 400L,
            latitude = 13.0068,
            longitude = 80.2206,
            verified = true,
            ratingSum = 190.0,
            reviewCount = 40L,
            languagesSpoken = listOf("Tamil", "English"),
            availableSlots = listOf("10:00 AM", "11:00 AM", "04:00 PM", "05:00 PM", "06:00 PM")
        ),
        SeedDoctorSpec(
            docId = "doc_vikram_eye",
            name = "Dr. Vikram Patel",
            specialty = "Ophthalmologist",
            qualification = "MBBS, MS (Ophthalmology)",
            experienceYears = 15L,
            registrationNumber = "KMC-62190",
            clinicName = "ClearView Eye Clinic",
            clinicAddress = "88 TTK Road, Alwarpet",
            city = "Chennai",
            timings = "Mon–Sat, 9:30 AM – 1:00 PM & 4:30 PM – 7:30 PM",
            consultationFee = 600L,
            latitude = 13.0358,
            longitude = 80.2529,
            verified = false,
            ratingSum = 126.0,
            reviewCount = 28L,
            languagesSpoken = listOf("Hindi", "English"),
            availableSlots = listOf("09:30 AM", "10:15 AM", "11:00 AM", "04:30 PM", "05:15 PM")
        )
    )

    suspend fun seedIfEmpty(db: FirebaseFirestore, uid: String) {
        try {
            val existing = db.collection("doctors")
                .whereEqualTo("active", true)
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return

            val batch = db.batch()
            for (spec in initialDoctors) {
                val docRef = db.collection("doctors").document(spec.docId)
                val payload = mapOf(
                    "createdByUid" to uid,
                    "name" to spec.name,
                    "specialty" to spec.specialty,
                    "qualification" to spec.qualification,
                    "experienceYears" to spec.experienceYears,
                    "registrationNumber" to spec.registrationNumber,
                    "clinicName" to spec.clinicName,
                    "clinicAddress" to spec.clinicAddress,
                    "city" to spec.city,
                    "timings" to spec.timings,
                    "consultationFee" to spec.consultationFee,
                    "latitude" to spec.latitude,
                    "longitude" to spec.longitude,
                    "verified" to spec.verified,
                    "active" to true,
                    "ratingSum" to spec.ratingSum,
                    "reviewCount" to spec.reviewCount,
                    "languagesSpoken" to spec.languagesSpoken,
                    "availableSlots" to spec.availableSlots,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "doctors")
        }
    }
}
