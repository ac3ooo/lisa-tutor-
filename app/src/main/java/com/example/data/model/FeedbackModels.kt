package com.example.data.model

import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class FeedbackEntryType(val label: String) {
    SUGGESTION("Suggestion"),
    COMPLAINT("Complaint")
}

enum class FeedbackStatus(val label: String) {
    PENDING("Pending"),
    RESOLVED("Resolved")
}

enum class FeedbackFilter(val label: String) {
    ALL("All"),
    OPEN("Open"),
    RESOLVED("Resolved"),
    COMPLAINTS("Complaints"),
    SUGGESTIONS("Suggestions")
}

data class FeedbackEntry(
    val id: String,
    val firstName: String,
    val lastName: String,
    val city: String,
    val contactDetail: String = "",
    val targetLanguage: String,
    val type: FeedbackEntryType,
    val message: String,
    val dateText: String,
    val yearText: String,
    val status: FeedbackStatus = FeedbackStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

object FeedbackJsonCodec {
    val sampleComplaintJson: String = """
        {
          "id": "fb_2026_12_31_01",
          "type": "complaint",
          "first_name": "Rohan",
          "surname": "Deshmukh",
          "city": "Pune",
          "contact_optional": "",
          "language": "Japanese",
          "message": "Offline TTS voice sounds slightly fast on 1.0x during kana drills.",
          "date": "2026-12-31",
          "year": 2026,
          "status": "unresolved"
        }
    """.trimIndent()

    val defaultSeedEntry: FeedbackEntry = FeedbackEntry(
        id = "fb_2026_12_31_01",
        firstName = "Rohan",
        lastName = "Deshmukh",
        city = "Pune",
        contactDetail = "",
        targetLanguage = "Japanese",
        type = FeedbackEntryType.COMPLAINT,
        message = "Offline TTS voice sounds slightly fast on 1.0x during kana drills.",
        dateText = "2026-12-31",
        yearText = "2026",
        status = FeedbackStatus.PENDING,
        createdAt = 1798675200000L
    )

    fun parseEntry(rawJson: String): Result<FeedbackEntry> = runCatching {
        val obj = try {
            JSONObject(rawJson.trim())
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid JSON syntax: ${e.message}")
        }

        val firstName = obj.optString("first_name").trim()
        val message = obj.optString("message").trim()
        if (firstName.isEmpty()) {
            throw IllegalArgumentException("Missing required field: \"first_name\".")
        }
        if (message.isEmpty()) {
            throw IllegalArgumentException("Missing required field: \"message\".")
        }

        val rawType = obj.optString("type", "suggestion").trim().lowercase(Locale.ROOT)
        val entryType = when (rawType) {
            "complaint" -> FeedbackEntryType.COMPLAINT
            "suggestion" -> FeedbackEntryType.SUGGESTION
            else -> throw IllegalArgumentException(
                "Field \"type\" must be \"suggestion\" or \"complaint\"."
            )
        }

        val rawStatus = obj.optString("status", "unresolved").trim().lowercase(Locale.ROOT)
        val status = when (rawStatus) {
            "resolved" -> FeedbackStatus.RESOLVED
            "unresolved", "pending", "open", "" -> FeedbackStatus.PENDING
            else -> FeedbackStatus.PENDING
        }

        val rawYear = if (obj.has("year") && !obj.isNull("year")) {
            obj.opt("year")?.toString()?.trim().orEmpty()
        } else {
            obj.optString("year_text").trim()
        }

        val dateValue = obj.optString("date").trim().ifBlank {
            obj.optString("date_text").trim()
        }

        FeedbackEntry(
            id = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() },
            firstName = firstName,
            lastName = obj.optString("surname").trim().ifBlank { obj.optString("last_name").trim() },
            city = obj.optString("city").trim(),
            contactDetail = obj.optString("contact_optional").trim().ifBlank {
                obj.optString("contact_detail").trim()
            },
            targetLanguage = obj.optString("language").trim().ifBlank {
                obj.optString("target_language").trim().ifBlank { "General" }
            },
            type = entryType,
            message = message,
            dateText = dateValue,
            yearText = rawYear,
            status = status,
            createdAt = obj.optLong("created_at", System.currentTimeMillis())
        )
    }

    fun encodeEntry(entry: FeedbackEntry): JSONObject = JSONObject().apply {
        put("id", entry.id)
        put("type", entry.type.name.lowercase(Locale.ROOT))
        put("first_name", entry.firstName)
        put("surname", entry.lastName)
        put("city", entry.city)
        put("contact_optional", entry.contactDetail)
        put("language", entry.targetLanguage)
        put("message", entry.message)
        put("date", entry.dateText)
        put("year", entry.yearText.toIntOrNull() ?: entry.yearText)
        put("status", if (entry.status == FeedbackStatus.RESOLVED) "resolved" else "unresolved")
        put("created_at", entry.createdAt)
    }
}
