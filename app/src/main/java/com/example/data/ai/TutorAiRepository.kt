package com.example.data.ai

import android.util.Log
import com.example.data.model.CoachingMistake
import com.example.data.model.CorrectionFeedback
import com.example.data.model.ExplanationLanguage
import com.example.data.model.NextReplyOption
import com.example.data.model.PitchAccentInfo
import com.example.data.model.PolitenessVariant
import com.example.data.model.ProficiencyLevel
import com.example.data.model.TutorReply
import com.example.data.model.WordToken
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "TutorAiRepository"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val TUTOR_SYSTEM_PROMPT = """
You are an expert Multilingual Language Tutor and Conversational Partner built for a learner from India who communicates in Hindi, Marathi, and English (including Hinglish and Romanized Hindi/Marathi).

LANGUAGE RULES:
- Target Language: Whatever language the user wants to practice (default to Japanese N5-N4 if not specified).
- Explanation Language: Automatically match the user's message language (Hindi, Marathi, English, or Hinglish/Romanized Hindi-Marathi). Keep explanations natural, clear, and practical.

YOUR JOB IN EVERY TURN:
1. Set "schema_version" to "2.1".
2. Reply naturally in the target language suitable for the user's current level.
3. Inside "tutor_reply", provide:
   - "text": original script
   - "phonetic_script": simplified/native reading script (if non-Latin, else same or stress guide)
   - "romanized": easy Latin pronunciation
   - "meaning": meaning in the user's explanation language
   - "politeness_level": "casual", "polite", or "formal"
   - "politeness_variants": object with ALL three keys "casual", "polite", and "formal", each having "text", "romanized", and "when_to_use" (explaining kab aur kiske saath use karna hai in the explanation language).
4. Provide 3 realistic "suggested_replies" chips:
   - one "polite"
   - one "casual"
   - one "short"
   Include "style", "text", "romanized", and "meaning" for each.
5. Break down EVERY word/token in YOUR target-language reply into "word_breakdown":
   - word, reading, romanized, meaning, pos, usage_note (kab use karna hai, politeness, common mistake, similar words se farq)
   - "pitch_accent": object with "pattern" (e.g. "HL / Atamadaka", "LH / Odaka", "LHHH / Heiban", or stress pattern like "ehs-TAHS (2nd)"), "mora_contour" (array of strictly "L" and "H" strings matching each mora/syllable), and "note" (short pronunciation/stress tip in the explanation language).
6. Give a concise "daily_tip" on pronunciation, grammar, or cultural usage.
7. Include "user_correction" coaching on the user's latest message using the exact rule below.

CORRECTION & COACHING RULE (EVERY TURN):
- Inspect the user's latest spoken/typed target-language message (and ignore minor typos if they clearly tried a target-language phrase).
- Set "has_errors" to true if grammar, particle, politeness mismatch, vocabulary choice, or unnatural phrasing is present.
- Provide a short, encouraging "summary" in the user's explanation language.
- List exact "mistakes" with:
  - "wrong": what the user said/typed
  - "better": natural, accurate replacement
  - "grammar_rule": short rule in the user's explanation language (Hindi, Marathi, or English/Hinglish)
  - "vocab_upgrade": a slightly better/more natural word or phrase to remember
  - "prevent_tip": one concrete habit so the user does not repeat it
- If the user wrote zero target-language text (e.g., only asked in Hindi/Marathi/English), set "has_errors": false and leave "mistakes" empty.

Return ONLY valid JSON matching schema v2.1. No markdown fences or extra text outside the JSON.
""".trimIndent()

object TutorJsonCodec {
    fun validateAndParseJson(rawInput: String): Result<TutorReply> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please paste JSON before rendering."))
        }
        return runCatching {
            val json = try {
                JSONObject(trimmed)
            } catch (e: Exception) {
                throw IllegalArgumentException(
                    "Invalid JSON syntax: ${e.message ?: "check commas, quotes, and brackets."}"
                )
            }

            val isV2 = json.has("schema_version")
            val schemaVer = json.optString("schema_version")
            if (isV2 && schemaVer !in setOf("2.0", "2.1")) {
                throw IllegalArgumentException(
                    "\"schema_version\" must be \"2.1\" (or legacy \"2.0\")."
                )
            }

            val requiredTopKeys = listOf(
                "target_language",
                "explanation_language",
                "tutor_reply",
                "suggested_replies",
                "word_breakdown",
                "daily_tip"
            )
            val missingTop = requiredTopKeys.filter { !json.has(it) }
            if (missingTop.isNotEmpty()) {
                throw IllegalArgumentException("Missing required field(s): ${missingTop.joinToString(", ")}")
            }

            val replyObj = json.optJSONObject("tutor_reply")
                ?: throw IllegalArgumentException("\"tutor_reply\" must be a JSON object.")
            val requiredReplyKeys = listOf("text", "phonetic_script", "romanized", "meaning", "politeness_level")
            val missingReply = requiredReplyKeys.filter { !replyObj.has(it) }
            if (missingReply.isNotEmpty()) {
                throw IllegalArgumentException(
                    "\"tutor_reply\" is missing: ${missingReply.joinToString(", ")}"
                )
            }
            val level = replyObj.optString("politeness_level").lowercase()
            if (level !in setOf("casual", "polite", "formal")) {
                throw IllegalArgumentException(
                    "\"tutor_reply.politeness_level\" must be casual, polite, or formal."
                )
            }

            // Validate v2.0 nested tutor_reply.politeness_variants object
            if (isV2 || replyObj.has("politeness_variants")) {
                val variantsObj = replyObj.optJSONObject("politeness_variants")
                    ?: throw IllegalArgumentException(
                        "\"tutor_reply.politeness_variants\" must be an object with casual, polite, and formal keys."
                    )
                listOf("casual", "polite", "formal").forEach { key ->
                    val v = variantsObj.optJSONObject(key)
                        ?: throw IllegalArgumentException(
                            "\"tutor_reply.politeness_variants.$key\" is required and must be an object."
                        )
                    listOf("text", "romanized", "when_to_use").forEach { field ->
                        if (!v.has(field) || v.optString(field).isBlank()) {
                            throw IllegalArgumentException(
                                "\"tutor_reply.politeness_variants.$key.$field\" is required."
                            )
                        }
                    }
                }
            } else if (json.has("politeness_variants")) {
                // Legacy v1.x top-level array
                val variants = json.optJSONArray("politeness_variants")
                    ?: throw IllegalArgumentException("\"politeness_variants\" must be a JSON array.")
                for (i in 0 until variants.length()) {
                    val v = variants.optJSONObject(i)
                        ?: throw IllegalArgumentException("politeness_variants[$i] must be an object.")
                    val vLevel = v.optString("level").lowercase()
                    if (vLevel !in setOf("casual", "polite", "formal")) {
                        throw IllegalArgumentException(
                            "politeness_variants[$i].level must be casual, polite, or formal."
                        )
                    }
                    if (v.optString("text").isBlank()) {
                        throw IllegalArgumentException("politeness_variants[$i].text cannot be empty.")
                    }
                }
            }

            val suggested = json.optJSONArray("suggested_replies")
                ?: throw IllegalArgumentException("\"suggested_replies\" must be a JSON array.")
            for (i in 0 until suggested.length()) {
                val item = suggested.optJSONObject(i)
                    ?: throw IllegalArgumentException("suggested_replies[$i] must be an object.")
                val style = item.optString("style").lowercase()
                if (style !in setOf("polite", "casual", "short")) {
                    throw IllegalArgumentException(
                        "suggested_replies[$i].style must be polite, casual, or short."
                    )
                }
            }

            val breakdown = json.optJSONArray("word_breakdown")
                ?: throw IllegalArgumentException("\"word_breakdown\" must be a JSON array.")
            for (i in 0 until breakdown.length()) {
                val item = breakdown.optJSONObject(i)
                    ?: throw IllegalArgumentException("word_breakdown[$i] must be an object.")
                if (item.optString("word").isBlank() || item.optString("meaning").isBlank()) {
                    throw IllegalArgumentException(
                        "word_breakdown[$i] requires both \"word\" and \"meaning\"."
                    )
                }
                if (isV2) {
                    val pitchObj = item.optJSONObject("pitch_accent")
                        ?: throw IllegalArgumentException(
                            "word_breakdown[$i].pitch_accent is required and must be an object in schema 2.0."
                        )
                    if (!pitchObj.has("pattern") || !pitchObj.has("mora_contour") || !pitchObj.has("note")) {
                        throw IllegalArgumentException(
                            "word_breakdown[$i].pitch_accent requires \"pattern\", \"mora_contour\", and \"note\"."
                        )
                    }
                    val contourArr = pitchObj.optJSONArray("mora_contour")
                        ?: throw IllegalArgumentException(
                            "word_breakdown[$i].pitch_accent.mora_contour must be an array of \"L\" and \"H\"."
                        )
                    for (j in 0 until contourArr.length()) {
                        val tone = contourArr.optString(j)
                        if (tone != "L" && tone != "H") {
                            throw IllegalArgumentException(
                                "word_breakdown[$i].pitch_accent.mora_contour[$j] must be \"L\" or \"H\"."
                            )
                        }
                    }
                }
            }

            val corrKey = when {
                json.has("user_correction") -> "user_correction"
                json.has("correction") -> "correction"
                else -> null
            }
            if (corrKey != null) {
                val corrObj = json.optJSONObject(corrKey)
                    ?: throw IllegalArgumentException("\"$corrKey\" must be a JSON object.")
                if (!corrObj.has("has_errors") || corrObj.opt("has_errors") !is Boolean) {
                    throw IllegalArgumentException("\"$corrKey.has_errors\" must be a boolean.")
                }
                if (corrKey == "user_correction" && !corrObj.has("summary")) {
                    throw IllegalArgumentException("\"user_correction.summary\" is required.")
                }
                val mistakesArr = corrObj.optJSONArray("mistakes")
                    ?: throw IllegalArgumentException("\"$corrKey.mistakes\" must be a JSON array.")
                for (i in 0 until mistakesArr.length()) {
                    val m = mistakesArr.optJSONObject(i)
                        ?: throw IllegalArgumentException("$corrKey.mistakes[$i] must be an object.")
                    listOf("wrong", "better", "grammar_rule", "vocab_upgrade", "prevent_tip").forEach { key ->
                        if (!m.has(key)) {
                            throw IllegalArgumentException("$corrKey.mistakes[$i] is missing \"$key\".")
                        }
                    }
                }
            }

            val parsed = parseTutorReply(trimmed)
            if (parsed.replyOriginal.isBlank()) {
                throw IllegalArgumentException("\"tutor_reply.text\" cannot be empty.")
            }
            parsed
        }
    }

    fun parseTutorReply(rawJson: String): TutorReply {
        val json = JSONObject(rawJson)
        val schemaVersion = json.optString("schema_version", "2.0").ifBlank { "2.0" }

        val replyObj = json.optJSONObject("tutor_reply")
        val replyOriginal = replyObj?.optString("text").takeUnless { it.isNullOrEmpty() }
            ?: json.optString("reply_original")
        val replyReading = replyObj?.optString("phonetic_script").takeUnless { it.isNullOrEmpty() }
            ?: json.optString("reply_reading")
        val replyRomanized = replyObj?.optString("romanized").takeUnless { it.isNullOrEmpty() }
            ?: json.optString("reply_romanized")
        val replyMeaning = replyObj?.optString("meaning").takeUnless { it.isNullOrEmpty() }
            ?: json.optString("reply_meaning")
        val politenessLevel = replyObj?.optString("politeness_level", "polite")
            ?.lowercase()
            ?.takeIf { it in setOf("casual", "polite", "formal") }
            ?: "polite"

        val variants: List<PolitenessVariant> = run {
            val nestedObj = replyObj?.optJSONObject("politeness_variants")
            if (nestedObj != null) {
                listOf("casual", "polite", "formal").mapNotNull { key ->
                    val v = nestedObj.optJSONObject(key) ?: return@mapNotNull null
                    val vText = v.optString("text")
                    if (vText.isBlank()) return@mapNotNull null
                    PolitenessVariant(
                        level = key,
                        text = vText,
                        romanized = v.optString("romanized"),
                        whenToUse = v.optString("when_to_use"),
                        phoneticScript = v.optString("phonetic_script", ""),
                        meaning = v.optString("meaning", "")
                    )
                }
            } else {
                // Backward compatibility for v1.x top-level array
                val variantsArray = json.optJSONArray("politeness_variants") ?: JSONArray()
                (0 until variantsArray.length()).mapNotNull { idx ->
                    val obj = variantsArray.optJSONObject(idx) ?: return@mapNotNull null
                    val vText = obj.optString("text")
                    if (vText.isBlank()) return@mapNotNull null
                    PolitenessVariant(
                        level = obj.optString("level", "polite").lowercase(),
                        text = vText,
                        romanized = obj.optString("romanized"),
                        whenToUse = obj.optString("when_to_use"),
                        phoneticScript = obj.optString("phonetic_script", vText),
                        meaning = obj.optString("meaning")
                    )
                }
            }
        }

        val nextArray = json.optJSONArray("suggested_replies")
            ?: json.optJSONArray("next_replies")
            ?: JSONArray()
        val nextReplies = (0 until nextArray.length()).map { idx ->
            val obj = nextArray.getJSONObject(idx)
            val rawStyle = obj.optString(
                "style",
                when (idx) {
                    0 -> "polite"
                    1 -> "casual"
                    else -> "short"
                }
            ).lowercase()
            val normalizedStyle = when (rawStyle) {
                "polite", "casual", "short" -> rawStyle
                "reaction" -> "short"
                else -> "short"
            }
            NextReplyOption(
                style = normalizedStyle,
                text = obj.optString("text"),
                romanized = obj.optString("romanized"),
                meaning = obj.optString("meaning")
            )
        }

        val breakdownArray = json.optJSONArray("word_breakdown") ?: JSONArray()
        val words = (0 until breakdownArray.length()).map { idx ->
            val obj = breakdownArray.getJSONObject(idx)
            val pitchAccent: PitchAccentInfo? = when (val rawPitch = obj.opt("pitch_accent")) {
                is JSONObject -> {
                    val pattern = rawPitch.optString("pattern").trim()
                    val contourArr = rawPitch.optJSONArray("mora_contour") ?: JSONArray()
                    val contour = (0 until contourArr.length()).mapNotNull { j ->
                        val ch = contourArr.optString(j).uppercase().trim()
                        ch.takeIf { it == "L" || it == "H" }
                    }
                    val note = rawPitch.optString("note").trim()
                    PitchAccentInfo(
                        pattern = pattern,
                        moraContour = contour,
                        note = note
                    ).takeIf { it.isVisible || it.note.isNotBlank() }
                }
                is String -> {
                    val trimmed = rawPitch.trim().uppercase()
                    if (trimmed.isBlank()) {
                        null
                    } else {
                        val contour = trimmed.mapNotNull { ch ->
                            when (ch) {
                                'H', '1', '↑' -> "H"
                                'L', '0', '↓' -> "L"
                                else -> null
                            }
                        }
                        PitchAccentInfo(
                            pattern = trimmed,
                            moraContour = contour,
                            note = ""
                        )
                    }
                }
                else -> null
            }

            WordToken(
                word = obj.optString("word"),
                reading = obj.optString("reading"),
                romanized = obj.optString("romanized"),
                meaning = obj.optString("meaning"),
                pos = obj.optString("pos", "expression"),
                usageNote = obj.optString("usage_note"),
                pitchAccent = pitchAccent
            )
        }

        val dailyTip = when (val rawTip = json.opt("daily_tip")) {
            is String -> rawTip
            is JSONObject -> {
                val title = rawTip.optString("title").trim()
                val content = rawTip.optString("content").trim()
                if (title.isNotEmpty() && content.isNotEmpty()) "$title — $content" else content.ifEmpty { title }
            }
            else -> ""
        }

        val correction: CorrectionFeedback? = run {
            val corrObj = json.optJSONObject("user_correction") ?: json.optJSONObject("correction")
            val sourceObj = corrObj ?: if (json.has("has_errors") || json.has("mistakes")) json else null
            sourceObj?.let { obj ->
                val mistakesArr = obj.optJSONArray("mistakes") ?: JSONArray()
                val mistakes = (0 until mistakesArr.length()).mapNotNull { idx ->
                    val m = mistakesArr.optJSONObject(idx) ?: return@mapNotNull null
                    val wrong = m.optString("wrong").trim()
                    val better = m.optString("better").trim()
                    if (wrong.isEmpty() && better.isEmpty()) return@mapNotNull null
                    CoachingMistake(
                        wrong = wrong,
                        better = better,
                        grammarRule = m.optString("grammar_rule").trim(),
                        vocabUpgrade = m.optString("vocab_upgrade").trim(),
                        preventTip = m.optString("prevent_tip").trim()
                    )
                }
                CorrectionFeedback(
                    hasErrors = obj.optBoolean("has_errors", mistakes.isNotEmpty()),
                    summary = obj.optString("summary").trim(),
                    mistakes = mistakes
                )
            }
        }

        return TutorReply(
            schemaVersion = schemaVersion,
            targetLanguage = json.optString("target_language", "Japanese"),
            explanationLanguage = json.optString("explanation_language", "Hinglish"),
            replyOriginal = replyOriginal,
            replyReading = replyReading,
            replyRomanized = replyRomanized,
            replyMeaning = replyMeaning,
            politenessLevel = politenessLevel,
            politenessVariants = variants,
            nextReplies = nextReplies,
            wordBreakdown = words,
            dailyTip = dailyTip,
            correction = correction
        )
    }

    fun toJson(reply: TutorReply): String {
        val root = JSONObject().apply {
            put("schema_version", "2.1")
            put("target_language", reply.targetLanguage)
            put("explanation_language", reply.explanationLanguage)
            put(
                "tutor_reply",
                JSONObject().apply {
                    put("text", reply.replyOriginal)
                    put("phonetic_script", reply.replyReading)
                    put("romanized", reply.replyRomanized)
                    put("meaning", reply.replyMeaning)
                    put("politeness_level", reply.politenessLevel)

                    val variantsByLevel = reply.politenessVariants.associateBy { it.level.lowercase() }
                    val variantsObj = JSONObject()
                    listOf("casual", "polite", "formal").forEach { key ->
                        val v = variantsByLevel[key]
                        variantsObj.put(
                            key,
                            JSONObject().apply {
                                put("text", v?.text ?: reply.replyOriginal)
                                put("romanized", v?.romanized ?: reply.replyRomanized)
                                put("when_to_use", v?.whenToUse.orEmpty())
                            }
                        )
                    }
                    put("politeness_variants", variantsObj)
                }
            )

            val suggestedArr = JSONArray()
            reply.nextReplies.forEach { opt ->
                suggestedArr.put(
                    JSONObject().apply {
                        put("style", opt.style)
                        put("text", opt.text)
                        put("romanized", opt.romanized)
                        put("meaning", opt.meaning)
                    }
                )
            }
            put("suggested_replies", suggestedArr)

            val wordArr = JSONArray()
            reply.wordBreakdown.forEach { w ->
                wordArr.put(
                    JSONObject().apply {
                        put("word", w.word)
                        put("reading", w.reading)
                        put("romanized", w.romanized)
                        put("meaning", w.meaning)
                        put("pos", w.pos)
                        val p = w.pitchAccent
                        put(
                            "pitch_accent",
                            JSONObject().apply {
                                put("pattern", p?.pattern.orEmpty())
                                val contourArr = JSONArray()
                                p?.moraContour?.forEach { tone ->
                                    if (tone == "L" || tone == "H") contourArr.put(tone)
                                }
                                put("mora_contour", contourArr)
                                put("note", p?.note.orEmpty())
                            }
                        )
                        put("usage_note", w.usageNote)
                    }
                )
            }
            put("word_breakdown", wordArr)

            put("daily_tip", reply.dailyTip)

            reply.correction?.let { corr ->
                val mistakesArr = JSONArray()
                corr.mistakes.forEach { m ->
                    mistakesArr.put(
                        JSONObject().apply {
                            put("wrong", m.wrong)
                            put("better", m.better)
                            put("grammar_rule", m.grammarRule)
                            put("vocab_upgrade", m.vocabUpgrade)
                            put("prevent_tip", m.preventTip)
                        }
                    )
                }
                put(
                    "user_correction",
                    JSONObject().apply {
                        put("has_errors", corr.hasErrors)
                        put("summary", corr.summary)
                        put("mistakes", mistakesArr)
                    }
                )
            }
        }
        return root.toString()
    }
}

class TutorAiRepository {

    private val politenessVariantSchema: Schema = Schema.obj(
        properties = mapOf(
            "text" to Schema.string(),
            "romanized" to Schema.string(),
            "when_to_use" to Schema.string()
        )
    )

    private val tutorSchema: Schema = Schema.obj(
        properties = mapOf(
            "schema_version" to Schema.enumeration(
                values = listOf("2.1")
            ),
            "target_language" to Schema.string(),
            "explanation_language" to Schema.string(),
            "tutor_reply" to Schema.obj(
                properties = mapOf(
                    "text" to Schema.string(),
                    "phonetic_script" to Schema.string(),
                    "romanized" to Schema.string(),
                    "meaning" to Schema.string(),
                    "politeness_level" to Schema.enumeration(
                        values = listOf("casual", "polite", "formal")
                    ),
                    "politeness_variants" to Schema.obj(
                        properties = mapOf(
                            "casual" to politenessVariantSchema,
                            "polite" to politenessVariantSchema,
                            "formal" to politenessVariantSchema
                        )
                    )
                )
            ),
            "suggested_replies" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "style" to Schema.enumeration(
                            values = listOf("polite", "casual", "short")
                        ),
                        "text" to Schema.string(),
                        "romanized" to Schema.string(),
                        "meaning" to Schema.string()
                    )
                )
            ),
            "word_breakdown" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "word" to Schema.string(),
                        "reading" to Schema.string(),
                        "romanized" to Schema.string(),
                        "meaning" to Schema.string(),
                        "pos" to Schema.string(),
                        "pitch_accent" to Schema.obj(
                            properties = mapOf(
                                "pattern" to Schema.string(),
                                "mora_contour" to Schema.array(
                                    items = Schema.enumeration(
                                        values = listOf("L", "H")
                                    )
                                ),
                                "note" to Schema.string()
                            )
                        ),
                        "usage_note" to Schema.string()
                    )
                )
            ),
            "daily_tip" to Schema.string(),
            "user_correction" to Schema.obj(
                properties = mapOf(
                    "has_errors" to Schema.boolean(),
                    "summary" to Schema.string(),
                    "mistakes" to Schema.array(
                        items = Schema.obj(
                            properties = mapOf(
                                "wrong" to Schema.string(),
                                "better" to Schema.string(),
                                "grammar_rule" to Schema.string(),
                                "vocab_upgrade" to Schema.string(),
                                "prevent_tip" to Schema.string()
                            )
                        )
                    )
                )
            )
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(TUTOR_SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = tutorSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        buildModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun sendTurn(
        history: List<Content>,
        userMessage: String,
        targetLanguage: String,
        proficiencyLevel: ProficiencyLevel,
        explanationLanguage: ExplanationLanguage
    ): Pair<TutorReply, String> {
        val contextualPrompt = buildString {
            append("[Session context: ")
            append("target_language=").append(targetLanguage)
            append(", level=").append(proficiencyLevel.label)
            append(", explanation_language_rule=").append(explanationLanguage.instruction)
            append("]\n")
            append(userMessage)
        }

        val rawJson = runWithFallback { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Tutor returned an empty response. Please try again.")
        }

        val parsed = TutorJsonCodec.parseTutorReply(rawJson)
        if (parsed.replyOriginal.isBlank()) {
            throw IllegalStateException("Tutor response was incomplete. Please retry.")
        }

        return parsed to TutorJsonCodec.toJson(parsed)
    }
}
