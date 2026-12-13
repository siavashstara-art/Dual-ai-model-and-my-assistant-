package com.afrina.aimuse

import com.afrina.aimuse.ai.ActivationType
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.ai.CodeUpgradeArchitect
import com.afrina.aimuse.ai.GeminiProvider
import com.afrina.aimuse.ai.LocalFallbackProvider
import com.afrina.aimuse.ai.MemoryContextSelector
import com.afrina.aimuse.ai.NeuralNetworkEngine
import com.afrina.aimuse.ai.NeuralTrainingSample
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.data.database.TaskRecordEntity
import com.afrina.aimuse.data.repository.RuntimeInstructionBuilder
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.model.PersonalityCatalog
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.network.TokenCipher
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.components.STUDIO_ENVIRONMENTS
import com.afrina.aimuse.ui.viewmodel.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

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
    fun testMemoryContextSelectorRanksByRelevanceDeduplicatesAndEnforcesBudget() {
        val memories = listOf(
            CharacterMemoryEntity(
                characterId = "eastern_muse",
                memoryKey = "Bridal Gown Preference",
                memoryValue = "Client prefers champagne silk bridal gown with pearls",
                category = "Fashion",
                memoryTier = MemoryTier.LONG_TERM.name,
                importance = 5
            ),
            CharacterMemoryEntity(
                characterId = "eastern_muse",
                memoryKey = "Bridal Gown Preference",
                memoryValue = "Client prefers champagne silk bridal gown with pearls",
                category = "Fashion",
                memoryTier = MemoryTier.LONG_TERM.name,
                importance = 5
            ),
            CharacterMemoryEntity(
                characterId = "eastern_muse",
                memoryKey = "Unrelated Note",
                memoryValue = "Ordered coffee beans for pantry",
                category = "Misc",
                memoryTier = MemoryTier.SHORT_TERM.name,
                importance = 1,
                isUserApproved = false
            )
        ) + (1..12).map { idx ->
            CharacterMemoryEntity(
                characterId = "eastern_muse",
                memoryKey = "Filler Memory $idx",
                memoryValue = "Long atelier archive note number $idx " + "x".repeat(120),
                category = "Archive",
                memoryTier = MemoryTier.MEDIUM_TERM.name,
                importance = 2
            )
        }

        val selected = MemoryContextSelector.selectRelevantMemories(
            memories = memories,
            query = "champagne bridal gown silk",
            maxItems = 6,
            maxTotalChars = 700
        )

        assertTrue(selected.isNotEmpty())
        assertTrue(selected.size <= 6)
        assertTrue(selected.first().contains("Bridal Gown Preference"))
        assertEquals(1, selected.count { "Bridal Gown Preference" in it })
        assertTrue(selected.sumOf { it.length } <= 700)
    }

    @Test
    fun testGeminiTransientFailureClassification() {
        val provider = GeminiProvider()
        assertTrue(provider.isTransientServerMessage("HTTP 429 Too Many Requests"))
        assertTrue(provider.isTransientServerMessage("503 Service Unavailable - high demand"))
        assertTrue(provider.isTransientServerMessage("504 Deadline Exceeded"))
        assertTrue(provider.isTransientServerMessage("RESOURCE_EXHAUSTED quota"))

        assertFalse(provider.isTransientServerMessage("400 Bad Request invalid argument"))
        assertFalse(provider.isTransientServerMessage("401 Unauthorized"))
        assertFalse(provider.isTransientServerMessage("403 App Check token rejected"))
    }

    @Test
    fun testRuntimeInstructionBuilderEnforcesClientEditionLockAndBranding() {
        val config = AppEditionConfig(
            editionMode = AppEditionMode.CLIENT_CUSTOM,
            isPermanentClientLock = true,
            clientName = "Shabnam Atelier",
            clientStudioTitle = "Shabnam VIP Salon",
            clientCallName = "خانم نظیف عزیز",
            salonCategory = "زنانه / عروس VIP",
            salonAddress = "سعادت‌آباد",
            salonPhone = "02122365010"
        )
        val built = RuntimeInstructionBuilder.build(
            baseInstructions = "You are Darya.",
            charId = "eastern_muse",
            ownerProfile = UserVoiceProfile(obedientPartnerMode = true),
            edition = config,
            lang = AppLanguage.FA
        )
        assertTrue(built.contains("STRICTLY FORBIDDEN"))
        assertTrue(built.contains("Shabnam VIP Salon"))
        assertTrue(built.contains("خانم نظیف عزیز"))
        assertFalse(built.contains("MASTER EDITION ACTIVE"))
    }

    @Test
    fun testAesGcmCipherRoundTripAndTamperRejection() {
        val keyBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val cipher = object : TokenCipher {
            override fun encrypt(plaintext: String): String {
                if (plaintext.isBlank()) return ""
                val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                val out = c.doFinal(plaintext.toByteArray(Charsets.UTF_8))
                return "v1:" + Base64.getEncoder().encodeToString(iv + out)
            }

            override fun decrypt(ciphertext: String): String {
                if (!ciphertext.startsWith("v1:")) return ""
                return try {
                    val all = Base64.getDecoder().decode(ciphertext.removePrefix("v1:"))
                    val iv = all.copyOfRange(0, 12)
                    val payload = all.copyOfRange(12, all.size)
                    val c = Cipher.getInstance("AES/GCM/NoPadding")
                    c.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                    String(c.doFinal(payload), Charsets.UTF_8)
                } catch (_: Exception) {
                    ""
                }
            }
        }

        val token = "ghp_superSecretToken12345"
        val encrypted = cipher.encrypt(token)
        assertTrue(encrypted.startsWith("v1:"))
        assertFalse(encrypted.contains(token))
        assertEquals(token, cipher.decrypt(encrypted))

        // Corrupt last char to verify GCM authentication rejects tampering
        val tampered = encrypted.dropLast(1) + if (encrypted.last() == 'A') 'B' else 'A'
        assertEquals("", cipher.decrypt(tampered))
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
        val master = AppEditionConfig(
            editionMode = AppEditionMode.MASTER,
            allowAiSelfModification = true
        )
        assertTrue(master.effectiveCanSelfModify)

        val clientCustom = AppEditionConfig(
            editionMode = AppEditionMode.CLIENT_CUSTOM,
            clientName = "Luxury Client",
            allowAiSelfModification = true,
            allowExternalCodingAssistant = true
        )
        assertFalse(clientCustom.effectiveCanSelfModify)
        assertTrue(clientCustom.allowExternalCodingAssistant)
        val manifest = clientCustom.exportClientManifestJson()
        assertTrue(manifest.contains("\"aiSelfModificationAllowed\": false"))
        assertTrue(manifest.contains("\"externalIdeAndGitHubCodingAllowed\": true"))
    }

    @Test
    fun testSalonFinancialLedgerAndRoiLaunchDiscountMath() {
        val basePriceUsd = 2_000.0
        val discountedUsd = basePriceUsd * (1.0 - 0.21)
        assertEquals(1_580.0, discountedUsd, 0.01)

        val tetherRateToman = 65_000L
        val revenueToman = 8_500_000L
        val materialCost = 1_200_000L
        val commissionPercent = 45
        val commission = (revenueToman * commissionPercent) / 100
        val netProfit = revenueToman - materialCost - commission
        assertEquals(3_825_000L, commission)
        assertEquals(3_475_000L, netProfit)
        assertTrue((discountedUsd * tetherRateToman).toLong() > 100_000_000L)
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
        assertEquals(ConnectorCredentials(), ConnectorCredentials("", "", "", "", ""))
    }

    @Test
    fun testTimeoutCancellationOrderingVsParentCancellation() = runTest {
        // 1) withTimeout fires TimeoutCancellationException -> must produce Result.failure (not be swallowed by CancellationException)
        val timeoutResult: Result<String> = try {
            withTimeout(10L) {
                delay(500L)
                Result.success("ok")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Result.failure(RuntimeException("timeout handled cleanly", e))
        } catch (e: CancellationException) {
            throw e
        }
        assertTrue(timeoutResult.isFailure)
        assertTrue(timeoutResult.exceptionOrNull()?.message?.contains("timeout") == true)

        // 2) Parent job cancellation inside withTimeout -> must still propagate CancellationException cleanly
        var parentCancelledProperly = false
        coroutineScope {
            val job = launch {
                try {
                    withTimeout(5_000L) {
                        delay(2_000L)
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                } catch (e: CancellationException) {
                    parentCancelledProperly = true
                    throw e
                }
            }
            delay(10L)
            job.cancel()
            job.join()
        }
        assertTrue(parentCancelledProperly)
    }

    @Test
    fun testNeuralNetworkEngineTrainsXorPersistsJsonAndExportsCode() {
        val model = NeuralNetworkEngine.createModel(
            modelId = "xor_test_net",
            modelName = "XOR Neural Proof",
            targetRole = "Logic Verification AI",
            layerSizes = listOf(2, 6, 1),
            hiddenActivation = ActivationType.TANH,
            outputActivation = ActivationType.SIGMOID,
            seed = 7
        )
        val xorSamples = listOf(
            NeuralTrainingSample(floatArrayOf(0f, 0f), floatArrayOf(0f)),
            NeuralTrainingSample(floatArrayOf(0f, 1f), floatArrayOf(1f)),
            NeuralTrainingSample(floatArrayOf(1f, 0f), floatArrayOf(1f)),
            NeuralTrainingSample(floatArrayOf(1f, 1f), floatArrayOf(0f))
        )

        val (trained, report) = NeuralNetworkEngine.train(
            model = model,
            samples = xorSamples,
            epochs = 900,
            learningRate = 0.18f
        )

        assertTrue(report.finalLoss < report.initialLoss * 0.25f)
        assertEquals(100f, report.accuracyPercent, 0.1f)
        assertTrue(trained.predict(floatArrayOf(0f, 1f))[0] > 0.75f)
        assertTrue(trained.predict(floatArrayOf(1f, 0f))[0] > 0.75f)
        assertTrue(trained.predict(floatArrayOf(0f, 0f))[0] < 0.25f)
        assertTrue(trained.predict(floatArrayOf(1f, 1f))[0] < 0.25f)

        val ktCode = NeuralNetworkEngine.exportKotlinInferenceCode(trained)
        val pyCode = NeuralNetworkEngine.exportPyTorchCode(trained)
        assertTrue(ktCode.contains("fun predict(inputs: FloatArray)"))
        assertTrue(pyCode.contains("class GeneratedNeuralNetwork(nn.Module)"))
    }

    @Test
    fun testCodeUpgradeArchitectParsesStructuredXmlJsonAndMarkdownPatches() {
        val xmlRaw = """
            <EXPLANATION>رفع باگ نال‌پوینتر انجام شد</EXPLANATION>
            <UPDATED_CODE>
            ```kotlin
            fun safeRun() = println("ok")
            ```
            </UPDATED_CODE>
            <COMMIT_MESSAGE>Fix null safety in safeRun</COMMIT_MESSAGE>
            <AI_STUDIO_PROMPT>Replace MainActivity.safeRun</AI_STUDIO_PROMPT>
        """.trimIndent()

        val parsedXml = CodeUpgradeArchitect.parseStructuredResponse(xmlRaw, AiConnectionStatus.ONLINE_GEMINI)
        assertEquals("رفع باگ نال‌پوینتر انجام شد", parsedXml.explanationFa)
        assertEquals("fun safeRun() = println(\"ok\")", parsedXml.updatedCode)
        assertEquals("Fix null safety in safeRun", parsedXml.commitMessage)
        assertEquals("Replace MainActivity.safeRun", parsedXml.aiStudioCopyPrompt)

        val mdFallback = """
            علت خطا بررسی شد.
            ```kotlin
            val fixed = 42
            ```
        """.trimIndent()
        val parsedMd = CodeUpgradeArchitect.parseStructuredResponse(mdFallback, AiConnectionStatus.LOCAL_FALLBACK)
        assertTrue(parsedMd.explanationFa.contains("علت خطا"))
        assertEquals("val fixed = 42", parsedMd.updatedCode)
    }
}
