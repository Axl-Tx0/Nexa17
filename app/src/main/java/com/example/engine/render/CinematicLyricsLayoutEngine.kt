package com.example.engine.render

import com.example.domain.model.WordTiming
import java.text.Normalizer
import kotlin.math.abs

data class CinematicPhraseLayout(
    val topWords: List<WordTiming>,
    val heroWords: List<WordTiming>,
    val bottomWords: List<WordTiming>,
    val heroIndices: Set<Int>
)

/**
 * Intelligently splits a lyric phrase into the 3 visual tiers of "Cinematic Lyrics":
 * - Top: subtle italic serif setup words
 * - Hero: emotionally/semantically important protagonist word(s) in large uppercase Cinzel
 * - Bottom: delicate handwritten cursive closing words overlapping the hero baseline
 */
object CinematicLyricsLayoutEngine {

    private val STOP_WORDS = setOf(
        // Spanish
        "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "al", "a",
        "en", "por", "para", "con", "sin", "sobre", "entre", "hacia", "hasta", "desde",
        "y", "e", "o", "u", "ni", "pero", "mas", "sino", "que", "si", "como", "cuando",
        "donde", "quien", "cual", "me", "te", "se", "nos", "os", "le", "les", "lo",
        "mi", "mis", "tu", "tus", "su", "sus", "nuestro", "nuestra", "yo", "es", "son",
        "fue", "era", "soy", "eres", "esta", "este", "esto", "esa", "ese", "eso", "hay",
        "ya", "no", "muy", "tan", "todo", "toda", "pa", "pal", "aunque", "porque",
        // English
        "the", "a", "an", "in", "on", "at", "to", "of", "for", "from", "with", "by",
        "and", "or", "but", "if", "as", "is", "are", "was", "were", "be", "am", "im",
        "i", "you", "your", "my", "me", "we", "our", "us", "he", "she", "it", "its",
        "they", "them", "their", "this", "that", "these", "those", "so", "just", "not",
        "no", "do", "did", "can", "will", "would", "all", "into", "out", "up", "down"
    )

    private val EMOTIONAL_KEYWORDS = setOf(
        // Spanish poetic/emotional lexicon
        "amor", "ama", "amar", "corazon", "alma", "mirada", "ojos", "cielo", "paraiso",
        "eternidad", "eterno", "eterna", "fuego", "llama", "luz", "sombra", "oscuridad",
        "noche", "luna", "sol", "estrella", "estrellas", "vida", "muerte", "sueno", "suenos",
        "paz", "dolor", "llanto", "lagrimas", "risa", "sonrisa", "voz", "brazos", "piel",
        "beso", "besos", "labios", "venas", "sangre", "diablo", "angel", "dios", "dama",
        "reina", "destino", "tiempo", "siempre", "nunca", "infinito", "silencio", "mar",
        "viento", "alas", "volar", "caminito", "camino", "hogar", "verdad", "mentira",
        "miedo", "fuerza", "gloria", "magia", "locura", "deseo", "pasión", "pasion",
        "recuerdo", "olvido", "promesa", "herida", "esperanza", "encontre", "consumio",
        "respiro", "sentir", "querer", "abrazar", "volver", "brillar", "caer", "mal",
        "bien", "cancion", "musica", "libre", "libertad", "soledad", "calor", "frio",
        // English poetic/emotional lexicon
        "love", "heart", "soul", "eyes", "sky", "heaven", "paradise", "eternity", "forever",
        "fire", "flame", "light", "shadow", "darkness", "night", "moon", "sun", "star",
        "stars", "life", "death", "dream", "dreams", "peace", "pain", "tears", "smile",
        "voice", "arms", "skin", "kiss", "lips", "blood", "angel", "devil", "god",
        "destiny", "time", "never", "always", "silence", "ocean", "wind", "wings", "fly",
        "home", "truth", "fear", "power", "magic", "desire", "memory", "promise", "hope",
        "breathe", "feel", "stay", "hold", "shine", "fall", "broken", "alone", "free",
        "glow", "golden", "beauty", "beautiful", "miss", "need", "want", "believe"
    )

    private val NON_ALPHA_REGEX = Regex("[^a-z0-9]")

    fun splitPhrase(
        words: List<WordTiming>,
        manualHeroIndices: List<Int>? = null
    ): CinematicPhraseLayout {
        if (words.isEmpty()) {
            return CinematicPhraseLayout(emptyList(), emptyList(), emptyList(), emptySet())
        }
        if (words.size == 1) {
            return CinematicPhraseLayout(
                topWords = emptyList(),
                heroWords = words,
                bottomWords = emptyList(),
                heroIndices = setOf(0)
            )
        }

        val validManual = manualHeroIndices
            ?.filter { it in words.indices }
            ?.distinct()
            ?.sorted()
            .orEmpty()

        val heroRange: IntRange = if (validManual.isNotEmpty()) {
            val start = validManual.first()
            val end = validManual.last()
            // Keep hero tier contiguous around selected words for clean visual balance
            start..end
        } else {
            chooseAutoHeroRange(words)
        }

        val top = if (heroRange.first > 0) words.subList(0, heroRange.first) else emptyList()
        val hero = words.subList(heroRange.first, heroRange.last + 1)
        val bottom = if (heroRange.last < words.lastIndex) words.subList(heroRange.last + 1, words.size) else emptyList()

        return CinematicPhraseLayout(
            topWords = top,
            heroWords = hero,
            bottomWords = bottom,
            heroIndices = heroRange.toSet()
        )
    }

    fun resolveAutoHeroIndices(words: List<WordTiming>): Set<Int> {
        if (words.isEmpty()) return emptySet()
        return chooseAutoHeroRange(words).toSet()
    }

    private fun chooseAutoHeroRange(words: List<WordTiming>): IntRange {
        if (words.size == 2) {
            val s0 = scoreWord(words[0].text, 0, 2)
            val s1 = scoreWord(words[1].text, 1, 2)
            val best = if (s1 >= s0) 1 else 0
            return best..best
        }

        var bestIdx = words.size / 2
        var bestScore = Float.NEGATIVE_INFINITY
        words.forEachIndexed { idx, word ->
            val score = scoreWord(word.text, idx, words.size)
            if (score > bestScore) {
                bestScore = score
                bestIdx = idx
            }
        }

        // Occasionally pair a very short adjacent emotional noun/adjective? Keep crisp single hero word
        // for the iconic 3-tier look ("EN TU / MIRADA / encontré la paz") unless the phrase is tiny & punchy.
        val heroWordNorm = normalizeWord(words[bestIdx].text)
        if (words.size >= 4 && heroWordNorm.length <= 3 && bestIdx + 1 < words.lastIndex) {
            val nextNorm = normalizeWord(words[bestIdx + 1].text)
            if (nextNorm.length in 3..6 && nextNorm !in STOP_WORDS) {
                return bestIdx..(bestIdx + 1)
            }
        }
        return bestIdx..bestIdx
    }

    internal fun scoreWord(rawWord: String, index: Int, totalWords: Int): Float {
        val norm = normalizeWord(rawWord)
        if (norm.isBlank()) return -10f

        var score = 0f
        if (norm in EMOTIONAL_KEYWORDS) {
            score += 9.5f
        }
        if (norm in STOP_WORDS) {
            score -= 6.5f
        } else {
            score += 2.2f
        }

        // Favor impactful, readable hero words (4..10 chars)
        score += when (norm.length) {
            in 5..9 -> 3.0f
            4, 10, 11 -> 2.1f
            in 12..16 -> 0.8f
            3 -> 0.6f
            else -> -1.5f
        }

        // Slight poetic balance preference for inner words so top and bottom tiers feel framed
        if (totalWords >= 3) {
            val idealCenter = (totalWords - 1) * 0.42f
            val distance = abs(index - idealCenter) / totalWords.toFloat()
            score += (1f - distance) * 2.4f
            if (index == 0) score -= 0.7f
            if (index == totalWords - 1 && totalWords >= 4) score -= 1.2f
        }

        // Slightly boost words containing emphasis punctuation
        if (rawWord.contains('!') || rawWord.contains('?')) {
            score += 1.0f
        }

        return score
    }

    internal fun normalizeWord(raw: String): String {
        val decomposed = Normalizer.normalize(raw.lowercase().trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(NON_ALPHA_REGEX, "")
    }
}
