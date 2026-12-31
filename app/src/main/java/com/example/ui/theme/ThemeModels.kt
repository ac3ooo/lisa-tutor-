package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class TutorThemeTokens(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val bg: Color,
    val bgEnd: Color,
    val bgGlowPrimary: Color,
    val bgGlowSecondary: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val text: Color,
    val textMuted: Color,
    val border: Color,
    val accent: Color,
    val accentSecondary: Color,
    val tertiary: Color,
    val radiusDp: Int = 18,
    val chipRadiusDp: Int = 999,
    val tiltMaxDeg: Float = 6f,
    val hoverLiftPx: Float = 3f
)

object ThemeCatalog {
    val animeNeoTokyo3D = TutorThemeTokens(
        id = "anime_neo_tokyo_3d",
        name = "Anime Neo-Tokyo 3D",
        isDark = true,
        bg = Color(0xFF090B14),
        bgEnd = Color(0xFF0D1224),
        bgGlowPrimary = Color(0x29FF5EA8),
        bgGlowSecondary = Color(0x2E22D3EE),
        surface = Color(0xC711172D),
        surfaceElevated = Color(0xE6192242),
        text = Color(0xFFF3F6FF),
        textMuted = Color(0xFF9AA8CF),
        border = Color(0x3D7DD3FC),
        accent = Color(0xFFFF5EA8),
        accentSecondary = Color(0xFF22D3EE),
        tertiary = Color(0xFF818CF8),
        radiusDp = 18,
        chipRadiusDp = 999,
        tiltMaxDeg = 6f,
        hoverLiftPx = 3f
    )

    val realisticCyberGlass = TutorThemeTokens(
        id = "realistic_cyber_glass",
        name = "Realistic Cyber-Glass",
        isDark = true,
        bg = Color(0xFF070D12),
        bgEnd = Color(0xFF0C1720),
        bgGlowPrimary = Color(0x2638BDF8),
        bgGlowSecondary = Color(0x1F10B981),
        surface = Color(0xAD0E1A24),
        surfaceElevated = Color(0xD6152735),
        text = Color(0xFFE6F4F9),
        textMuted = Color(0xFF8FB2C2),
        border = Color(0x3394C5D9),
        accent = Color(0xFF38BDF8),
        accentSecondary = Color(0xFF34D399),
        tertiary = Color(0xFF60A5FA),
        radiusDp = 16,
        chipRadiusDp = 12,
        tiltMaxDeg = 4f,
        hoverLiftPx = 2f
    )

    val cleanDaylightHud = TutorThemeTokens(
        id = "clean_daylight_hud",
        name = "Clean Daylight HUD",
        isDark = false,
        bg = Color(0xFFF4F7FB),
        bgEnd = Color(0xFFEAF0F7),
        bgGlowPrimary = Color(0x1F284B63),
        bgGlowSecondary = Color(0x1CC85A32),
        surface = Color(0xDEFFFFFF),
        surfaceElevated = Color(0xF5FFFFFF),
        text = Color(0xFF152230),
        textMuted = Color(0xFF536578),
        border = Color(0x2B284B63),
        accent = Color(0xFF284B63),
        accentSecondary = Color(0xFFC85A32),
        tertiary = Color(0xFF2B7A62),
        radiusDp = 16,
        chipRadiusDp = 12,
        tiltMaxDeg = 3f,
        hoverLiftPx = 2f
    )

    val presets: List<TutorThemeTokens> = listOf(
        animeNeoTokyo3D,
        realisticCyberGlass,
        cleanDaylightHud
    )

    val defaultTheme: TutorThemeTokens = animeNeoTokyo3D

    val exampleThemeTokensJson: String = """
{
  "schema": "theme-tokens.v1",
  "themes": {
    "anime_neo_tokyo_3d": {
      "name": "Anime Neo-Tokyo 3D",
      "mode": "dark",
      "motion": {
        "tilt_max_deg": 6,
        "hover_lift_px": 3
      },
      "css_vars": {
        "--bg": "#090b14",
        "--surface": "rgba(17, 23, 45, 0.78)",
        "--surface-elevated": "rgba(25, 34, 66, 0.9)",
        "--text": "#f3f6ff",
        "--text-muted": "#9aa8cf",
        "--border": "rgba(125, 211, 252, 0.24)",
        "--accent": "#ff5ea8",
        "--accent-secondary": "#22d3ee",
        "--radius": "18px",
        "--chip-radius": "999px"
      }
    }
  }
}
    """.trimIndent()
}

object ThemeTokenCodec {
    private val HEX_REGEX = Regex("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")
    private val RGBA_REGEX = Regex(
        "^rgba?\\(\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})(?:\\s*,\\s*([0-9.]+))?\\s*\\)$",
        RegexOption.IGNORE_CASE
    )
    private val NUMBER_REGEX = Regex("([0-9]+)")

    fun encode(theme: TutorThemeTokens): String {
        val cssVars = JSONObject().apply {
            put("--bg", toHex(theme.bg))
            put("--bg-end", toHex(theme.bgEnd))
            put("--bg-glow-primary", toRgba(theme.bgGlowPrimary))
            put("--bg-glow-secondary", toRgba(theme.bgGlowSecondary))
            put("--surface", toRgba(theme.surface))
            put("--surface-elevated", toRgba(theme.surfaceElevated))
            put("--text", toHex(theme.text))
            put("--text-muted", toHex(theme.textMuted))
            put("--border", toRgba(theme.border))
            put("--accent", toHex(theme.accent))
            put("--accent-secondary", toHex(theme.accentSecondary))
            put("--tertiary", toHex(theme.tertiary))
            put("--radius", "${theme.radiusDp}px")
            put("--chip-radius", "${theme.chipRadiusDp}px")
        }
        val themeObj = JSONObject().apply {
            put("name", theme.name)
            put("mode", if (theme.isDark) "dark" else "light")
            put(
                "motion",
                JSONObject().apply {
                    put("tilt_max_deg", theme.tiltMaxDeg.toDouble())
                    put("hover_lift_px", theme.hoverLiftPx.toDouble())
                }
            )
            put("css_vars", cssVars)
        }
        val themesMap = JSONObject().apply {
            put(theme.id.ifBlank { "custom_theme" }, themeObj)
        }
        return JSONObject().apply {
            put("schema", "theme-tokens.v1")
            put("themes", themesMap)
        }.toString()
    }

    fun decode(rawInput: String): Result<TutorThemeTokens> = runCatching {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("Please paste theme token JSON first.")
        }
        val root = try {
            JSONObject(trimmed)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid JSON syntax: ${e.message ?: "check braces and commas."}")
        }

        // Support theme-tokens.v1 envelope, single theme object, or flat css_vars object
        val (themeId, themeObj) = if (root.has("themes")) {
            val themes = root.optJSONObject("themes")
                ?: throw IllegalArgumentException("\"themes\" must be a JSON object.")
            val keys = themes.keys()
            if (!keys.hasNext()) {
                throw IllegalArgumentException("\"themes\" object is empty.")
            }
            val firstKey = keys.next()
            val entry = themes.optJSONObject(firstKey)
                ?: throw IllegalArgumentException("themes.$firstKey must be an object.")
            firstKey to entry
        } else {
            root.optString("id", "custom_theme") to root
        }

        val cssVars = themeObj.optJSONObject("css_vars") ?: themeObj
        val name = themeObj.optString("name", themeId.replace('_', ' '))
            .trim()
            .ifBlank { "Custom Theme" }
        val mode = themeObj.optString("mode", "").lowercase()

        val bg = parseColorOrNull(cssVars.optString("--bg"))
            ?: parseColorOrNull(cssVars.optString("bg"))
            ?: throw IllegalArgumentException("Missing valid \"--bg\" color token (hex or rgba).")
        val accent = parseColorOrNull(cssVars.optString("--accent"))
            ?: parseColorOrNull(cssVars.optString("accent"))
            ?: throw IllegalArgumentException("Missing valid \"--accent\" color token (hex or rgba).")

        val inferredDark = when (mode) {
            "dark" -> true
            "light" -> false
            else -> relativeLuminance(bg) < 0.45f
        }
        val fallback = if (inferredDark) ThemeCatalog.animeNeoTokyo3D else ThemeCatalog.cleanDaylightHud

        val bgEnd = parseColorOrNull(cssVars.optString("--bg-end")) ?: shiftColor(bg, if (inferredDark) 0.04f else -0.04f)
        val accentSecondary = parseColorOrNull(cssVars.optString("--accent-secondary"))
            ?: fallback.accentSecondary
        val tertiary = parseColorOrNull(cssVars.optString("--tertiary"))
            ?: lerpColor(accent, accentSecondary, 0.5f)
        val bgGlowPrimary = parseColorOrNull(cssVars.optString("--bg-glow-primary"))
            ?: accent.copy(alpha = if (inferredDark) 0.16f else 0.11f)
        val bgGlowSecondary = parseColorOrNull(cssVars.optString("--bg-glow-secondary"))
            ?: accentSecondary.copy(alpha = if (inferredDark) 0.18f else 0.10f)
        val surface = parseColorOrNull(cssVars.optString("--surface")) ?: fallback.surface
        val surfaceElevated = parseColorOrNull(cssVars.optString("--surface-elevated"))
            ?: shiftColor(surface, if (inferredDark) 0.05f else -0.02f).copy(alpha = min(1f, surface.alpha + 0.12f))
        val text = parseColorOrNull(cssVars.optString("--text")) ?: fallback.text
        val textMuted = parseColorOrNull(cssVars.optString("--text-muted")) ?: fallback.textMuted
        val border = parseColorOrNull(cssVars.optString("--border")) ?: accentSecondary.copy(alpha = 0.24f)

        val radiusDp = parsePxDp(cssVars.optString("--radius"), fallback.radiusDp).coerceIn(6, 28)
        val chipRadiusDp = parsePxDp(cssVars.optString("--chip-radius"), fallback.chipRadiusDp).coerceIn(6, 999)

        val motion = themeObj.optJSONObject("motion")
        val tiltMaxDeg = motion?.optDouble("tilt_max_deg", 5.0)?.toFloat()?.coerceIn(0f, 10f) ?: 5f
        val hoverLiftPx = motion?.optDouble("hover_lift_px", 2.0)?.toFloat()?.coerceIn(0f, 8f) ?: 2f

        TutorThemeTokens(
            id = themeId.ifBlank { "custom_theme" },
            name = name,
            isDark = inferredDark,
            bg = bg,
            bgEnd = bgEnd,
            bgGlowPrimary = bgGlowPrimary,
            bgGlowSecondary = bgGlowSecondary,
            surface = surface,
            surfaceElevated = surfaceElevated,
            text = text,
            textMuted = textMuted,
            border = border,
            accent = accent,
            accentSecondary = accentSecondary,
            tertiary = tertiary,
            radiusDp = radiusDp,
            chipRadiusDp = chipRadiusDp,
            tiltMaxDeg = tiltMaxDeg,
            hoverLiftPx = hoverLiftPx
        )
    }

    private fun parseColorOrNull(raw: String): Color? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        if (HEX_REGEX.matches(value)) {
            val hex = value.removePrefix("#")
            val argb = when (hex.length) {
                3 -> {
                    val r = "${hex[0]}${hex[0]}"
                    val g = "${hex[1]}${hex[1]}"
                    val b = "${hex[2]}${hex[2]}"
                    "FF$r$g$b".toLong(16)
                }
                6 -> "FF$hex".toLong(16)
                8 -> hex.toLong(16)
                else -> return null
            }
            return Color(argb.toInt())
        }
        val rgbaMatch = RGBA_REGEX.matchEntire(value) ?: return null
        val r = rgbaMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val g = rgbaMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val b = rgbaMatch.groupValues[3].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val a = rgbaMatch.groupValues[4].takeIf { it.isNotBlank() }?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
        return Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = a)
    }

    private fun parsePxDp(raw: String, fallback: Int): Int {
        val match = NUMBER_REGEX.find(raw) ?: return fallback
        return match.groupValues[1].toIntOrNull() ?: fallback
    }

    private fun toHex(color: Color): String {
        val r = (color.red * 255).toInt().coerceIn(0, 255)
        val g = (color.green * 255).toInt().coerceIn(0, 255)
        val b = (color.blue * 255).toInt().coerceIn(0, 255)
        return "#%02x%02x%02x".format(r, g, b)
    }

    private fun toRgba(color: Color): String {
        val r = (color.red * 255).toInt().coerceIn(0, 255)
        val g = (color.green * 255).toInt().coerceIn(0, 255)
        val b = (color.blue * 255).toInt().coerceIn(0, 255)
        val a = "%.2f".format(color.alpha.coerceIn(0f, 1f))
        return "rgba($r, $g, $b, $a)"
    }
}

object ThemePromptGenerator {
    fun generateFromPrompt(rawPrompt: String): TutorThemeTokens {
        val prompt = rawPrompt.trim()
        val lower = prompt.lowercase()

        val isLight = listOf("light", "day", "paper", "pearl", "clean", "white", "cream", "minimal daylight", "pastel")
            .any { it in lower }

        val seed = abs(lower.hashCode())
        val baseHue = when {
            "sunset" in lower || "amber" in lower || "solar" in lower || "autumn" in lower -> 22f
            "sakura" in lower || "pink" in lower || "rose" in lower || "anime" in lower -> 332f
            "matcha" in lower || "forest" in lower || "green" in lower || "zen" in lower || "kyoto" in lower -> 148f
            "ocean" in lower || "cyber" in lower || "cyan" in lower || "arctic" in lower || "ice" in lower -> 196f
            "mecha" in lower || "slate" in lower || "steel" in lower || "minimal" in lower -> 212f
            "violet" in lower || "indigo" in lower || "galaxy" in lower || "space" in lower -> 258f
            "gold" in lower || "desert" in lower || "dune" in lower -> 40f
            else -> (seed % 360).toFloat()
        }
        val secondaryHue = (baseHue + when {
            "sunset" in lower -> 305f - baseHue + 360f
            "sakura" in lower -> 192f - baseHue + 360f
            "mecha" in lower -> 168f - baseHue + 360f
            else -> 145f
        }) % 360f

        val accent = Color.hsl(baseHue, if (isLight) 0.58f else 0.85f, if (isLight) 0.36f else 0.65f)
        val accentSecondary = Color.hsl(secondaryHue, if (isLight) 0.54f else 0.78f, if (isLight) 0.40f else 0.64f)
        val tertiary = Color.hsl((baseHue + 48f) % 360f, if (isLight) 0.45f else 0.68f, if (isLight) 0.38f else 0.68f)

        val bg = if (isLight) {
            Color.hsl(baseHue, 0.24f, 0.96f)
        } else {
            Color.hsl(baseHue, if ("mecha" in lower || "slate" in lower) 0.22f else 0.34f, 0.06f)
        }
        val bgEnd = if (isLight) {
            Color.hsl((baseHue + 12f) % 360f, 0.28f, 0.92f)
        } else {
            Color.hsl((baseHue + 16f) % 360f, 0.36f, 0.10f)
        }
        val surface = if (isLight) {
            Color.White.copy(alpha = 0.86f)
        } else {
            Color.hsl(baseHue, 0.28f, 0.12f).copy(alpha = 0.80f)
        }
        val surfaceElevated = if (isLight) {
            Color.White.copy(alpha = 0.96f)
        } else {
            Color.hsl(baseHue, 0.30f, 0.17f).copy(alpha = 0.92f)
        }
        val text = if (isLight) Color(0xFF141B24) else Color(0xFFF2F5FA)
        val textMuted = if (isLight) Color(0xFF4F6072) else Color(0xFF9BA8BE)
        val border = if (isLight) accent.copy(alpha = 0.18f) else accentSecondary.copy(alpha = 0.26f)
        val radiusDp = when {
            "sharp" in lower || "mecha" in lower || "cyber" in lower -> 12
            "soft" in lower || "cozy" in lower || "sakura" in lower -> 22
            else -> 18
        }
        val chipRadiusDp = if ("mecha" in lower || "sharp" in lower) 10 else 999
        val title = prompt.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(4)
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
            .ifBlank { "Custom HUD" }

        return TutorThemeTokens(
            id = "gen_${abs(seed)}",
            name = title,
            isDark = !isLight,
            bg = bg,
            bgEnd = bgEnd,
            bgGlowPrimary = accent.copy(alpha = if (isLight) 0.11f else 0.18f),
            bgGlowSecondary = accentSecondary.copy(alpha = if (isLight) 0.10f else 0.16f),
            surface = surface,
            surfaceElevated = surfaceElevated,
            text = text,
            textMuted = textMuted,
            border = border,
            accent = accent,
            accentSecondary = accentSecondary,
            tertiary = tertiary,
            radiusDp = radiusDp,
            chipRadiusDp = chipRadiusDp,
            tiltMaxDeg = if (isLight) 3f else 5f,
            hoverLiftPx = 2f
        )
    }
}

object ThemeUrlFetcher {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_BYTES = 128 * 1024

    suspend fun fetchThemeJson(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawUrl.trim()
            if (!trimmed.startsWith("https://", ignoreCase = true) &&
                !trimmed.startsWith("http://", ignoreCase = true)
            ) {
                throw IllegalArgumentException("URL must start with https:// or http://")
            }
            val url = URL(trimmed)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json, text/plain")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Server returned HTTP $code. Paste the theme JSON directly instead.")
                }
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    val sb = StringBuilder()
                    var total = 0
                    val buffer = CharArray(4096)
                    while (true) {
                        val read = reader.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_BYTES) {
                            throw IllegalStateException("Theme file is too large (max 128 KB).")
                        }
                        sb.append(buffer, 0, read)
                    }
                    sb.toString()
                }
                if (body.isBlank()) {
                    throw IllegalStateException("Remote URL returned an empty response.")
                }
                body
            } finally {
                conn.disconnect()
            }
        }
    }
}

private fun relativeLuminance(color: Color): Float =
    0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * clamped,
        green = a.green + (b.green - a.green) * clamped,
        blue = a.blue + (b.blue - a.blue) * clamped,
        alpha = a.alpha + (b.alpha - a.alpha) * clamped
    )
}

private fun shiftColor(color: Color, delta: Float): Color = Color(
    red = (color.red + delta).coerceIn(0f, 1f),
    green = (color.green + delta).coerceIn(0f, 1f),
    blue = (color.blue + delta).coerceIn(0f, 1f),
    alpha = color.alpha
)

fun compositeOver(foreground: Color, background: Color): Color {
    val a = foreground.alpha.coerceIn(0f, 1f)
    val inv = 1f - a
    return Color(
        red = foreground.red * a + background.red * inv,
        green = foreground.green * a + background.green * inv,
        blue = foreground.blue * a + background.blue * inv,
        alpha = max(background.alpha, a)
    )
}
