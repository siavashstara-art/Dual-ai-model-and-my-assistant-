package com.afrina.aimuse

import com.afrina.aimuse.ai.LocalFallbackProvider
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.data.database.TaskRecordEntity
import com.afrina.aimuse.model.PersonalityCatalog
import com.afrina.aimuse.network.UserVoiceProfile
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

    @Test
    fun testPersonalityArchetypesAndObedientTurnDefaults() {
        assertEquals(5, PersonalityCatalog.daryaArchetypes.size)
        assertEquals(5, PersonalityCatalog.saraArchetypes.size)
        assertNotEquals(
            PersonalityCatalog.findById("eastern_muse", "darya_playful_witty").titleFa,
            PersonalityCatalog.findById("eastern_muse", "darya_royal_warm").titleFa
        )
        val profile = UserVoiceProfile()
        assertTrue(profile.obedientPartnerMode)
        assertTrue(profile.autoBargeInEnabled)
        assertTrue(profile.turnPatienceSeconds >= 2.5f)
    }

    @Test
    fun testMasterVsClientEditionLocks() {
        val master = com.afrina.aimuse.model.AppEditionConfig(
            editionMode = com.afrina.aimuse.model.AppEditionMode.MASTER,
            allowAiSelfModification = true
        )
        assertTrue(master.effectiveCanSelfModify)

        val clientCustom = com.afrina.aimuse.model.AppEditionConfig(
            editionMode = com.afrina.aimuse.model.AppEditionMode.CLIENT_CUSTOM,
            clientName = "Luxury Client",
            allowAiSelfModification = true, // even if requested true, CLIENT_CUSTOM must enforce false
            allowExternalCodingAssistant = true
        )
        assertTrue(!clientCustom.effectiveCanSelfModify)
        assertTrue(clientCustom.allowExternalCodingAssistant)
        val manifest = clientCustom.exportClientManifestJson()
        assertTrue(manifest.contains("\"aiSelfModificationAllowed\": false"))
        assertTrue(manifest.contains("\"externalIdeAndGitHubCodingAllowed\": true"))
    }

    @Test
    fun testSalonDirectoryAndWeddingScenes() {
        val salon = com.afrina.aimuse.data.database.SalonDirectoryEntity(
            id = 1L,
            name = "سالن زیبایی شبنم نظیف",
            genderCategory = "زنانه / عروس VIP",
            district = "سعادت‌آباد",
            address = "تهران، سعادت‌آباد",
            phone = "02122365010",
            workingHours = "10 تا 19",
            emailOrWebsite = "info@shabnam.ir",
            instagramHandle = "@shabnam"
        )
        assertEquals("سعادت‌آباد", salon.district)
        assertTrue("زنانه" in salon.genderCategory)

        val scenes = com.afrina.aimuse.ai.WeddingSceneCatalog.scenes
        assertEquals(4, scenes.size)
        assertTrue(scenes.any { it.key == "hall_entrance" })
        assertTrue(scenes.any { it.key == "wedding_car" })
        assertTrue(scenes.any { it.key == "hall_stage" })
        assertTrue(scenes.any { it.key == "romantic_dance" })
    }

    @Test
    fun testSalonClientReferrerSatisfactionAndReturnRate() {
        val client = com.afrina.aimuse.data.database.SalonClientEntity(
            id = 10L,
            fullName = "مریم حسینی",
            phone = "09121112233",
            gender = "خانم",
            preferredStylist = "دریا",
            lastService = "بالیاژ روسی و رنگساژ",
            lastVisitMillis = System.currentTimeMillis(),
            returnCycleDays = 30,
            visitCount = 5,
            loyaltyPoints = 550,
            referrerName = "آتلیه فرشته (خانم کریمی)",
            satisfactionScore = 5,
            customerFeedback = "رنگ مو کاملاً طبیعی و بدون سوختگی بود",
            returnProbabilityPercent = 94
        )
        assertEquals("آتلیه فرشته (خانم کریمی)", client.referrerName)
        assertEquals(5, client.satisfactionScore)
        assertEquals(94, client.returnProbabilityPercent)
        assertTrue(client.customerFeedback.contains("طبیعی"))
    }

    @Test
    fun testSalonFinancialLedgerCalculations() {
        val ledger = com.afrina.aimuse.data.database.SalonFinancialLedgerEntity(
            id = 1L,
            clientName = "الهام صادقی",
            serviceName = "میکاپ VIP",
            stylistName = "دریا",
            clientSource = "مشتری سالن",
            totalRevenueToman = 10_000_000L,
            materialCostToman = 1_500_000L,
            stylistCommissionPercent = 40,
            discountToman = 500_000L,
            bonusToman = 200_000L,
            paidToStylistToman = 4_000_000L,
            isDebtor = false,
            debtCreditAmountToman = 0L,
            referrerName = "سالن ویس",
            satisfactionScore = 5,
            customerFeedback = "عالی و بسیار ماندگار"
        )
        val calculatedCommission = (ledger.totalRevenueToman * ledger.stylistCommissionPercent) / 100
        val netProfit = ledger.totalRevenueToman - ledger.materialCostToman - calculatedCommission

        assertEquals(4_000_000L, calculatedCommission)
        assertEquals(4_500_000L, netProfit)
        assertEquals("سالن ویس", ledger.referrerName)
        assertEquals(5, ledger.satisfactionScore)
    }
}
