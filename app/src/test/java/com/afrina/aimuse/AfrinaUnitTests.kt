package com.afrina.aimuse

import com.afrina.aimuse.ai.LocalFallbackProvider
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.data.database.TaskRecordEntity
import com.afrina.aimuse.ui.components.STUDIO_ENVIRONMENTS
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AfrinaUnitTests {

    @Test
    fun testIndependentCharacterIdentities() {
        val easternMuse = AICharacterEntity(
            id = "eastern_muse",
            name = "Darya (دریا - Eastern Muse)",
            role = "Creative Director",
            personality = "Regal and artistic",
            communicationStyle = "Trilingual FA/AR/EN",
            voiceConfig = "Melodic soprano",
            avatarType = "Eastern",
            systemInstructions = "Creative direction and fashion atelier guidance."
        )

        val westernMuse = AICharacterEntity(
            id = "western_muse",
            name = "Sara (سارا - Western Muse)",
            role = "Technology Director",
            personality = "Analytical and precise",
            communicationStyle = "Trilingual FA/AR/EN",
            voiceConfig = "Crisp alto",
            avatarType = "Western",
            systemInstructions = "Software architecture and engineering leadership."
        )

        assertNotEquals(easternMuse.id, westernMuse.id)
        assertNotEquals(easternMuse.role, westernMuse.role)
        assertEquals("Eastern", easternMuse.avatarType)
        assertEquals("Western", westernMuse.avatarType)
    }

    @Test
    fun testIsolatedThreeTierMemories() {
        val easternShort = CharacterMemoryEntity(
            characterId = "eastern_muse",
            memoryKey = "Session Outfit",
            memoryValue = "Champagne Gold Silk",
            category = "Fashion",
            memoryTier = MemoryTier.SHORT_TERM.name,
            importance = 3
        )

        val easternMid = CharacterMemoryEntity(
            characterId = "eastern_muse",
            memoryKey = "Gala Project",
            memoryValue = "Summer Poolside Runway",
            category = "Project",
            memoryTier = MemoryTier.MEDIUM_TERM.name,
            importance = 4
        )

        val westernLong = CharacterMemoryEntity(
            characterId = "western_muse",
            memoryKey = "Architecture Standard",
            memoryValue = "Clean Architecture with MVVM",
            category = "Engineering",
            memoryTier = MemoryTier.LONG_TERM.name,
            importance = 5
        )

        assertEquals("SHORT_TERM", easternShort.memoryTier)
        assertEquals("MEDIUM_TERM", easternMid.memoryTier)
        assertEquals("LONG_TERM", westernLong.memoryTier)
        assertNotEquals(easternShort.characterId, westernLong.characterId)
        assertTrue(easternShort.isUserApproved)
    }

    @Test
    fun testMultiAgentCollaborationTask() {
        val task = TaskRecordEntity(
            title = "Haute Couture Mobile Launch",
            assignedCharacter = "Both",
            status = "Completed",
            summary = "Design luxury app interface and deploy automated CI/CD pipeline",
            creativeReport = "Darya: Gold aesthetic and 9:16 story compositions.",
            technicalReport = "Sara: Clean Architecture and Gradle build automation.",
            finalCombinedReport = "Executive Master Report: Synthesis of creative and engineering deliverables."
        )

        assertEquals("Both", task.assignedCharacter)
        assertEquals("Completed", task.status)
        assertNotNull(task.creativeReport)
        assertNotNull(task.technicalReport)
        assertTrue(task.finalCombinedReport.contains("Executive Master Report"))
    }

    @Test
    fun testAllRequestedStudioEnvironmentsExist() {
        val faLabels = STUDIO_ENVIRONMENTS.map { it.labelFa }.joinToString(" | ")
        assertTrue(faLabels.contains("لب استخر"))
        assertTrue(faLabels.contains("کنار ساحل"))
        assertTrue(faLabels.contains("دفتر کار"))
        assertTrue(faLabels.contains("اتاق خواب"))
        assertTrue(faLabels.contains("آشپزخانه"))
        assertTrue(faLabels.contains("سالن منزل"))
        assertEquals(10, STUDIO_ENVIRONMENTS.size)
    }

    @Test
    fun testColloquialPersianFallbackResponses() = runTest {
        val provider = LocalFallbackProvider()
        val daryaReply = provider.generateResponse(
            prompt = "سلام دریا! برام یه لباس عروس شیک طراحی کن",
            characterRole = "Darya (دریا - Eastern Muse)",
            systemInstructions = "",
            memories = listOf("Champagne Gold palette"),
            languageCode = "FA"
        )
        val saraReply = provider.generateResponse(
            prompt = "سارا وضعیت کد و گرادل چطوره؟",
            characterRole = "Sara (سارا - Western Muse)",
            systemInstructions = "",
            memories = emptyList(),
            languageCode = "FA"
        )

        assertTrue(daryaReply.contains("دریا:"))
        assertTrue(saraReply.contains("سارا:"))
    }
}
