package com.example.domain

import kotlin.math.min

object FuzzyStringMatcher {

    /**
     * Common OCR digit/letter confusion replacements, additive standardizations
     */
    fun normalizeOcrText(input: String): String {
        return input
            // Normalize E-codes e.g., E471, E-471, E 471, E-I20 (require at least 1 real digit)
            .replace(Regex("""(?i)\bE\s*[-–—]?\s*([0-9IlSOoBZA]{3,4}[a-z]?)\b""")) { matchResult ->
                val rawBody = matchResult.groupValues[1]
                if (rawBody.none { it.isDigit() }) {
                    matchResult.value
                } else {
                    val codeBody = rawBody
                        .replace('I', '1')
                        .replace('l', '1')
                        .replace('S', '5')
                        .replace('O', '0')
                        .replace('o', '0')
                        .replace('B', '8')
                        .replace('Z', '2')
                        .replace('A', '4')
                    "E$codeBody"
                }
            }
            // Normalize INS codes e.g. INS 471, INS-471, INS471 (require at least 1 real digit)
            .replace(Regex("""(?i)\bINS\s*[-–—]?\s*([0-9IlSOoBZA]{3,4}[a-z]?)\b""")) { matchResult ->
                val rawBody = matchResult.groupValues[1]
                if (rawBody.none { it.isDigit() }) {
                    matchResult.value
                } else {
                    val codeBody = rawBody
                        .replace('I', '1')
                        .replace('l', '1')
                        .replace('S', '5')
                        .replace('O', '0')
                        .replace('o', '0')
                        .replace('B', '8')
                        .replace('Z', '2')
                        .replace('A', '4')
                    "E$codeBody"
                }
            }
            // Normalize parenthesized codes e.g. (471) or (120) or (428) when preceded by emulsifier/thickener/gelling/colour/stabilizer
            .replace(Regex("""(?i)\b(emulsifier|stabilizer|gelling agent|thickener|colour|color|preservative|antioxidant|flavour enhancer)\s*[:(]\s*([0-9]{3,4}[a-z]?)\s*\)?""")) { matchResult ->
                val role = matchResult.groupValues[1]
                val code = matchResult.groupValues[2]
                "$role E$code"
            }
    }

    /**
     * Compute standard Levenshtein Distance between two strings.
     */
    fun levenshteinDistance(s1: CharSequence, s2: CharSequence): Int {
        val len1 = s1.length
        val len2 = s2.length
        var prev = IntArray(len2 + 1) { it }
        var curr = IntArray(len2 + 1)

        for (i in 1..len1) {
            curr[0] = i
            for (j in 1..len2) {
                val cost = if (s1[i - 1].equals(s2[j - 1], ignoreCase = true)) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
            }
            val temp = prev
            prev = curr
            curr = temp
        }
        return prev[len2]
    }

    /**
     * Calculates similarity ratio [0.0..1.0]
     */
    fun similarity(s1: String, s2: String): Double {
        val maxLen = maxOf(s1.length, s2.length)
        if (maxLen == 0) return 1.0
        val dist = levenshteinDistance(s1.lowercase().trim(), s2.lowercase().trim())
        return 1.0 - (dist.toDouble() / maxLen)
    }

    /**
     * Check if a text contains a target keyword using strict boundary logic for short words
     * and fuzzy distance for longer terms, strictly preventing false positives (e.g. pepsi vs pepsin, graham vs ham)
     * and properly handling negations (e.g., "alcohol-free", "pork-free", "without gelatin").
     */
    fun containsFuzzy(text: String, target: String, threshold: Double = 0.88): Boolean {
        val lowerText = text.lowercase()
        val lowerTarget = target.lowercase().trim()

        if (lowerTarget.isEmpty()) return false

        // 1. Check exact word boundary match first
        val escapedTarget = Regex.escape(lowerTarget)
        val boundaryRegex = Regex("""(?i)(^|[^a-zA-Z0-9])$escapedTarget([^a-zA-Z0-9]|$)""")
        val matchResult = boundaryRegex.find(lowerText)
        if (matchResult != null) {
            val matchStart = matchResult.range.first
            val matchEnd = matchResult.range.last + 1
            val startIndex = maxOf(0, matchStart - 30)
            val snippetBefore = lowerText.substring(startIndex, matchStart).trim()
            val endIndex = minOf(lowerText.length, matchEnd + 30)
            val snippetAfter = lowerText.substring(matchEnd, endIndex).trim()

            val isTargetNegation = lowerTarget.contains("free") || lowerTarget.contains("no ") || lowerTarget.contains("without")

            if (!isTargetNegation) {
                // Check if preceded by negation terms
                val negationPrefixes = listOf(
                    "no", "without", "free from", "free-from", "0%", "zero", "non", "non-", "not containing", "contains no"
                )
                val precededByNegation = negationPrefixes.any { neg ->
                    snippetBefore.endsWith(neg) || snippetBefore.endsWith("$neg ") || snippetBefore.endsWith("$neg-")
                }

                // Check if followed by negation terms
                val negationSuffixes = listOf("-free", "free", "-less", "less")
                val followedByNegation = negationSuffixes.any { neg ->
                    snippetAfter.startsWith(neg) || snippetAfter.startsWith(" $neg")
                }

                if (precededByNegation || followedByNegation) {
                    return false
                }
            }
            return true
        }

        // 2. For short words (length <= 5, e.g. "pork", "lard", "bacon", "ham", "rum", "wine", "beer"),
        // require exact boundary match to eliminate false positives like "graham", "drumstick", "champagne glass", "port"
        if (lowerTarget.length <= 5) {
            return false
        }

        // 3. Special safeguard for Pepsi vs Pepsin
        if (lowerTarget == "pepsin" && lowerText.contains("pepsi") && !lowerText.contains("pepsin")) {
            return false
        }

        // 4. Multi-word phrase search
        val words = lowerText.split(Regex("[^a-zA-Z0-9]+")).filter { it.isNotBlank() }
        val targetWords = lowerTarget.split(Regex("[^a-zA-Z0-9]+")).filter { it.isNotBlank() }

        if (targetWords.size <= 1) {
            for (word in words) {
                if (word.length >= lowerTarget.length - 1 && similarity(word, lowerTarget) >= threshold) {
                    return true
                }
            }
        } else {
            val targetWordCount = targetWords.size
            if (words.size >= targetWordCount) {
                for (i in 0..(words.size - targetWordCount)) {
                    val windowPhrase = words.subList(i, i + targetWordCount).joinToString(" ")
                    if (similarity(windowPhrase, lowerTarget) >= threshold) {
                        return true
                    }
                }
            }
        }
        return false
    }
}
