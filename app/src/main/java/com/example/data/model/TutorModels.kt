package com.example.data.model

data class PitchAccentInfo(
    val pattern: String,
    val moraContour: List<String>, // Each item "L" or "H"
    val note: String = ""
) {
    val contourString: String
        get() = moraContour.joinToString("")

    val isVisible: Boolean
        get() = moraContour.isNotEmpty() || pattern.isNotBlank()
}

data class WordToken(
    val word: String,
    val reading: String,
    val romanized: String,
    val meaning: String,
    val pos: String,
    val usageNote: String,
    val pitchAccent: PitchAccentInfo? = null
)

data class NextReplyOption(
    val style: String, // "polite", "casual", "short"
    val text: String,
    val romanized: String,
    val meaning: String
)

data class PolitenessVariant(
    val level: String, // "casual", "polite", "formal"
    val text: String,
    val romanized: String,
    val whenToUse: String = "",
    val phoneticScript: String = "",
    val meaning: String = ""
)

data class CoachingMistake(
    val wrong: String,
    val better: String,
    val grammarRule: String,
    val vocabUpgrade: String,
    val preventTip: String
)

data class CorrectionFeedback(
    val hasErrors: Boolean = false,
    val summary: String = "",
    val mistakes: List<CoachingMistake> = emptyList()
)

data class TutorReply(
    val schemaVersion: String = "2.1",
    val targetLanguage: String,
    val explanationLanguage: String,
    val replyOriginal: String,
    val replyReading: String,
    val replyRomanized: String,
    val replyMeaning: String,
    val politenessLevel: String = "polite", // "casual", "polite", "formal"
    val politenessVariants: List<PolitenessVariant> = emptyList(),
    val nextReplies: List<NextReplyOption>,
    val wordBreakdown: List<WordToken>,
    val dailyTip: String,
    val correction: CorrectionFeedback? = null
)

data class ChatMessage(
    val id: Long,
    val sessionId: Long,
    val isUser: Boolean,
    val userText: String = "",
    val tutorReply: TutorReply? = null,
    val timestamp: Long
)

data class ChatSessionSummary(
    val id: Long,
    val title: String,
    val targetLanguage: String,
    val updatedAt: Long,
    val preview: String
)

data class SavedWord(
    val id: Long,
    val targetLanguage: String,
    val word: String,
    val reading: String,
    val romanized: String,
    val meaning: String,
    val pos: String,
    val usageNote: String,
    val savedAt: Long
)

data class SavedTip(
    val id: Long,
    val targetLanguage: String,
    val category: String,
    val title: String,
    val content: String,
    val exampleSentence: String,
    val savedAt: Long
)

data class LanguagePreset(
    val name: String,
    val nativeLabel: String,
    val defaultLevel: String,
    val badge: String,
    val starters: List<String>
)

enum class ExplanationLanguage(val label: String, val instruction: String) {
    AUTO(
        label = "Auto",
        instruction = "Automatically match the user's message language (Hindi, Marathi, English, or Hinglish/Romanized Hindi-Marathi)."
    ),
    HINDI(
        label = "हिन्दी (Hindi)",
        instruction = "Always write meanings, usage notes, and daily tips in natural Hindi (Devanagari script)."
    ),
    MARATHI(
        label = "मराठी (Marathi)",
        instruction = "Always write meanings, usage notes, and daily tips in natural Marathi (Devanagari script)."
    ),
    HINGLISH(
        label = "Hinglish",
        instruction = "Always write meanings, usage notes, and daily tips in clear, friendly Hinglish (Romanized Hindi)."
    ),
    ENGLISH(
        label = "English",
        instruction = "Always write meanings, usage notes, and daily tips in clear, practical Indian English."
    )
}

enum class ProficiencyLevel(val label: String, val shortCode: String) {
    BEGINNER("Beginner (N5 / A1)", "Beginner"),
    ELEMENTARY("Elementary (N4 / A2)", "Elementary"),
    INTERMEDIATE("Intermediate (N3 / B1)", "Intermediate")
}

data class TutorPreferences(
    val targetLanguage: String = "Japanese",
    val proficiencyLevel: ProficiencyLevel = ProficiencyLevel.BEGINNER,
    val explanationLanguage: ExplanationLanguage = ExplanationLanguage.AUTO,
    val showReading: Boolean = true,
    val showRomanized: Boolean = true,
    val expandBreakdownByDefault: Boolean = true,
    val playbackSpeed: Float = 1.0f // 0.75f slow or 1.0f normal
)

object LanguageCatalog {
    val presets: List<LanguagePreset> = listOf(
        LanguagePreset(
            name = "Japanese",
            nativeLabel = "日本語",
            defaultLevel = "N5–N4",
            badge = "JA",
            starters = listOf(
                "Namaste! Japanese N5 start karte hain",
                "Cafe mein coffee order karna sikhao",
                "Apna introduction kaise dein?",
                "Station ka rasta puchna hai"
            )
        ),
        LanguagePreset(
            name = "Korean",
            nativeLabel = "한국어",
            defaultLevel = "TOPIK 1",
            badge = "KO",
            starters = listOf(
                "Korean beginner se shuru karte hain",
                "Hello aur thank you kaise bolte hain?",
                "Restaurant mein khana order karna hai"
            )
        ),
        LanguagePreset(
            name = "Spanish",
            nativeLabel = "Español",
            defaultLevel = "A1–A2",
            badge = "ES",
            starters = listOf(
                "Hola! Let's practice beginner Spanish",
                "Mujhe travel ke liye phrases chahiye",
                "How to introduce myself politely?"
            )
        ),
        LanguagePreset(
            name = "French",
            nativeLabel = "Français",
            defaultLevel = "A1–A2",
            badge = "FR",
            starters = listOf(
                "Bonjour! French basics start karte hain",
                "Bakery mein croissant kaise maangein?",
                "How to greet elders politely in French?"
            )
        ),
        LanguagePreset(
            name = "German",
            nativeLabel = "Deutsch",
            defaultLevel = "A1",
            badge = "DE",
            starters = listOf(
                "Hallo! German A1 practice karni hai",
                "Supermarket mein shopping conversation",
                "How do I introduce my city and job?"
            )
        ),
        LanguagePreset(
            name = "Mandarin",
            nativeLabel = "中文",
            defaultLevel = "HSK 1–2",
            badge = "ZH",
            starters = listOf(
                "Ni hao! Mandarin tones aur basics sikhao",
                "Market mein price kaise puchhte hain?",
                "Polite greetings and thanks"
            )
        ),
        LanguagePreset(
            name = "Italian",
            nativeLabel = "Italiano",
            defaultLevel = "A1",
            badge = "IT",
            starters = listOf(
                "Ciao! Let's chat in simple Italian",
                "Ordering espresso or gelato politely",
                "Small talk about hobbies"
            )
        ),
        LanguagePreset(
            name = "Arabic",
            nativeLabel = "العربية",
            defaultLevel = "MSA A1",
            badge = "AR",
            starters = listOf(
                "Marhaba! Basic Arabic start karte hain",
                "Polite greetings and asking how are you",
                "Asking for directions in Arabic"
            )
        )
    )

    fun startersFor(language: String): List<String> {
        return presets.firstOrNull { it.name.equals(language, ignoreCase = true) }?.starters
            ?: listOf(
                "Namaste! $language basics start karte hain",
                "Daily greetings aur polite phrases sikhao",
                "How do I introduce myself in $language?"
            )
    }

    fun badgeFor(language: String): String {
        return presets.firstOrNull { it.name.equals(language, ignoreCase = true) }?.badge
            ?: language.take(2).uppercase()
    }
}
