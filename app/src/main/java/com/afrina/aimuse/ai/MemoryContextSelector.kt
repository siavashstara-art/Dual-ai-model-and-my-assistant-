package com.afrina.aimuse.ai

import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.MemoryTier

object MemoryContextSelector {
    private const val DEFAULT_MAX_ITEMS = 8
    private const val DEFAULT_MAX_CHARS = 1200
    private const val MAX_ITEM_VALUE_CHARS = 180
    private val TOKEN_SPLIT_REGEX = Regex("[\\s,.;:!?()\\[\\]\"'«»/\\\\|]+")

    fun selectRelevantMemories(
        memories: List<CharacterMemoryEntity>,
        query: String,
        maxItems: Int = DEFAULT_MAX_ITEMS,
        maxTotalChars: Int = DEFAULT_MAX_CHARS
    ): List<String> {
        if (memories.isEmpty() || maxItems <= 0 || maxTotalChars <= 0) return emptyList()

        val queryTokens = query.lowercase()
            .split(TOKEN_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()

        val scored = memories
            .filter { it.memoryValue.isNotBlank() }
            .distinctBy { "${it.memoryKey.trim().lowercase()}|${it.memoryValue.trim().lowercase()}" }
            .map { entity ->
                entity to scoreMemory(entity, queryTokens)
            }
            .sortedWith(
                compareByDescending<Pair<CharacterMemoryEntity, Int>> { it.second }
                    .thenByDescending { it.first.importance }
                    .thenByDescending { it.first.timestamp }
            )

        val selected = mutableListOf<String>()
        var usedChars = 0

        for ((entity, _) in scored) {
            if (selected.size >= maxItems) break
            val cleanValue = entity.memoryValue.trim().replace("\n", " ").take(MAX_ITEM_VALUE_CHARS)
            val cleanKey = entity.memoryKey.trim().take(60)
            val formatted = "[${entity.memoryTier}] $cleanKey: $cleanValue"
            if (usedChars + formatted.length > maxTotalChars && selected.isNotEmpty()) {
                continue
            }
            val bounded = if (formatted.length > maxTotalChars) formatted.take(maxTotalChars) else formatted
            selected.add(bounded)
            usedChars += bounded.length + 3
        }

        return selected
    }

    internal fun scoreMemory(entity: CharacterMemoryEntity, queryTokens: List<String>): Int {
        val importanceScore = entity.importance.coerceIn(1, 5) * 12
        val tierWeight = when (entity.memoryTier) {
            MemoryTier.LONG_TERM.name -> 20
            MemoryTier.MEDIUM_TERM.name -> 12
            MemoryTier.SHORT_TERM.name -> 8
            else -> 6
        }
        val approvalBonus = if (entity.isUserApproved) 10 else -25

        val haystack = "${entity.memoryKey} ${entity.memoryValue} ${entity.category}".lowercase()
        var keywordMatches = 0
        for (token in queryTokens) {
            if (token in haystack) {
                keywordMatches++
            }
        }
        val overlapBonus = keywordMatches * 25
        return importanceScore + tierWeight + approvalBonus + overlapBonus
    }
}
