package com.example.data.model

import com.example.i18n.AppLanguage

data class SymptomSuggestion(
    val id: String,
    val labelEn: String,
    val labelTa: String,
    val labelHi: String,
    val specialistKey: String,
    val specialistTa: String,
    val specialistHi: String,
    val keywords: List<String>
) {
    fun localizedLabel(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> labelEn
        AppLanguage.TA -> labelTa
        AppLanguage.HI -> labelHi
    }

    fun localizedSpecialist(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> specialistKey
        AppLanguage.TA -> "$specialistTa ($specialistKey)"
        AppLanguage.HI -> "$specialistHi ($specialistKey)"
    }
}

object SymptomGuide {
    val items: List<SymptomSuggestion> = listOf(
        SymptomSuggestion(
            id = "fever",
            labelEn = "Fever & Cold",
            labelTa = "காய்ச்சல் & சளி",
            labelHi = "बुखार और जुकाम",
            specialistKey = "General Physician",
            specialistTa = "பொது மருத்துவர்",
            specialistHi = "सामान्य चिकित्सक",
            keywords = listOf("fever", "cold", "cough", "flu", "body ache", "viral", "காய்ச்சல்", "சளி", "இருமல்", "बुखार", "जुकाम", "खांसी", "general")
        ),
        SymptomSuggestion(
            id = "skin",
            labelEn = "Skin Rash",
            labelTa = "தோல் அரிப்பு",
            labelHi = "त्वचा पर दाने",
            specialistKey = "Dermatologist",
            specialistTa = "தோல் மருத்துவர்",
            specialistHi = "त्वचा विशेषज्ञ",
            keywords = listOf("skin", "rash", "itch", "acne", "allergy", "hair", "eczema", "தோல்", "அரிப்பு", "பரு", "त्वचा", "दाने", "खुजली", "एलर्जी", "dermat")
        ),
        SymptomSuggestion(
            id = "back_pain",
            labelEn = "Back / Joint Pain",
            labelTa = "முதுகு / மூட்டு வலி",
            labelHi = "कमर / जोड़ों का दर्द",
            specialistKey = "Orthopedic",
            specialistTa = "எலும்பியல் மருத்துவர்",
            specialistHi = "हड्डी रोग विशेषज्ञ",
            keywords = listOf("back", "pain", "joint", "knee", "neck", "bone", "fracture", "spine", "முதுகு", "மூட்டு", "வலி", "எலும்பு", "कमर", "दर्द", "जोड़", "हड्डी", "ortho")
        ),
        SymptomSuggestion(
            id = "heart",
            labelEn = "Chest / BP",
            labelTa = "நெஞ்சு / இரத்த அழுத்தம்",
            labelHi = "सीने / बीपी",
            specialistKey = "Cardiologist",
            specialistTa = "இதய மருத்துவர்",
            specialistHi = "हृदय रोग विशेषज्ञ",
            keywords = listOf("chest", "heart", "bp", "pressure", "palpitation", "breath", "இதயம்", "நெஞ்சு", "ரத்த அழுத்தம்", "दिल", "सीने", "बीपी", "cardio")
        ),
        SymptomSuggestion(
            id = "child",
            labelEn = "Child Care",
            labelTa = "குழந்தை நலம்",
            labelHi = "बच्चों की सेहत",
            specialistKey = "Pediatrician",
            specialistTa = "குழந்தை நல மருத்துவர்",
            specialistHi = "बाल रोग विशेषज्ञ",
            keywords = listOf("child", "baby", "kid", "vaccine", "infant", "குழந்தை", "தடுப்பூசி", "बच्चा", "शिशु", "टीका", "pediatric")
        ),
        SymptomSuggestion(
            id = "ent",
            labelEn = "Ear / Throat",
            labelTa = "காது / தொண்டை",
            labelHi = "कान / गला",
            specialistKey = "ENT Specialist",
            specialistTa = "காது மூக்கு தொண்டை",
            specialistHi = "ईएनटी विशेषज्ञ",
            keywords = listOf("ear", "throat", "nose", "sinus", "tonsil", "hearing", "காது", "தொண்டை", "மூக்கு", "कान", "गला", "नाक", "ent")
        ),
        SymptomSuggestion(
            id = "dental",
            labelEn = "Toothache",
            labelTa = "பல் வலி",
            labelHi = "दांत दर्द",
            specialistKey = "Dentist",
            specialistTa = "பல் மருத்துவர்",
            specialistHi = "दंत चिकित्सक",
            keywords = listOf("tooth", "dental", "gum", "cavity", "jaw", "பல்", "ஈறு", "दांत", "मसूड़े", "dentist")
        ),
        SymptomSuggestion(
            id = "eye",
            labelEn = "Eye Care",
            labelTa = "கண் பரிசோதனை",
            labelHi = "आंखों की जांच",
            specialistKey = "Ophthalmologist",
            specialistTa = "கண் மருத்துவர்",
            specialistHi = "नेत्र विशेषज्ञ",
            keywords = listOf("eye", "vision", "blur", "glasses", "red eye", "கண்", "பார்வை", "आंख", "नज़र", "ophthalm")
        )
    )

    fun suggestForQuery(query: String): SymptomSuggestion? {
        val q = query.trim().lowercase()
        if (q.length < 2) return null
        return items.firstOrNull { suggestion ->
            suggestion.specialistKey.lowercase().contains(q) ||
                suggestion.labelEn.lowercase().contains(q) ||
                suggestion.labelTa.lowercase().contains(q) ||
                suggestion.labelHi.lowercase().contains(q) ||
                suggestion.keywords.any { kw -> q.contains(kw) || kw.contains(q) }
        }
    }

    fun localizeSpecialty(specialty: String, language: AppLanguage): String {
        val match = items.firstOrNull { it.specialistKey.equals(specialty, ignoreCase = true) }
        return match?.localizedSpecialist(language) ?: specialty
    }
}
