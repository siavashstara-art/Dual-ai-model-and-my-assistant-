package com.afrina.aimuse

import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.TaskRecordEntity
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
            communicationStyle = "Warm and poetic",
            voiceConfig = "Melodic soprano",
            avatarType = "Eastern",
            systemInstructions = "Creative direction and fashion atelier guidance."
        )

        val westernMuse = AICharacterEntity(
            id = "western_muse",
            name = "Sara (سارا - Western Muse)",
            role = "Technology Director",
            personality = "Analytical and precise",
            communicationStyle = "Direct and structured",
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
    fun testIsolatedCharacterMemories() {
        val easternMemory = CharacterMemoryEntity(
            characterId = "eastern_muse",
            memoryKey = "Signature Color",
            memoryValue = "Champagne Gold",
            category = "Fashion",
            importance = 5
        )

        val westernMemory = CharacterMemoryEntity(
            characterId = "western_muse",
            memoryKey = "Architecture Standard",
            memoryValue = "Clean Architecture with MVVM",
            category = "Engineering",
            importance = 5
        )

        assertEquals("eastern_muse", easternMemory.characterId)
        assertEquals("western_muse", westernMemory.characterId)
        assertNotEquals(easternMemory.characterId, westernMemory.characterId)
        assertTrue(easternMemory.isUserApproved)
    }

    @Test
    fun testMultiAgentCollaborationTask() {
        val task = TaskRecordEntity(
            title = "Haute Couture Mobile Launch",
            assignedCharacter = "Both",
            status = "Completed",
            summary = "Design luxury app interface and deploy automated CI/CD pipeline",
            creativeReport = "Eastern Muse: Gold aesthetic and 9:16 story compositions.",
            technicalReport = "Western Muse: Clean Architecture and Gradle build automation.",
            finalCombinedReport = "Executive Master Report: Synthesis of creative and engineering deliverables."
        )

        assertEquals("Both", task.assignedCharacter)
        assertEquals("Completed", task.status)
        assertNotNull(task.creativeReport)
        assertNotNull(task.technicalReport)
        assertTrue(task.finalCombinedReport.contains("Executive Master Report"))
    }
}
