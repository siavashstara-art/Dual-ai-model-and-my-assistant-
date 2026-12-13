package com.afrina.aimuse

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.afrina.aimuse.ai.AffectiveNeuralEngine
import com.afrina.aimuse.ai.AffectiveTemperamentPreset
import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.RuntimeErrorMonitor
import com.afrina.aimuse.ai.TrainedNeuralModel
import com.afrina.aimuse.data.database.AfrinaAppDatabase
import com.afrina.aimuse.data.database.AfrinaDatabaseMigrations
import com.afrina.aimuse.data.repository.ChatAndVoiceRepository
import com.afrina.aimuse.data.repository.KonkoorGrade
import com.afrina.aimuse.data.repository.KonkoorSubject
import com.afrina.aimuse.data.repository.LanguageStudioMode
import com.afrina.aimuse.data.repository.MasterLanguageTrack
import com.afrina.aimuse.data.repository.StoryAndAcademyRepository
import com.afrina.aimuse.data.repository.StoryDirectorGenre
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.network.ExternalAutomationService
import com.afrina.aimuse.network.SecureTokenStore
import com.afrina.aimuse.network.TokenCipher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
class AfrinaRobolectricTests {

    @Test
    fun testRoomMigration7To8PreservesExistingSalonCrmAndLedgerRows() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v7_v8.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(7) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE salon_clients (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        fullName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        gender TEXT NOT NULL,
                        preferredStylist TEXT NOT NULL,
                        lastService TEXT NOT NULL,
                        lastVisitMillis INTEGER NOT NULL,
                        returnCycleDays INTEGER NOT NULL,
                        visitCount INTEGER NOT NULL,
                        loyaltyPoints INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        lastWinBackMessage TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE salon_financial_ledger (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        clientName TEXT NOT NULL,
                        serviceName TEXT NOT NULL,
                        stylistName TEXT NOT NULL,
                        clientSource TEXT NOT NULL,
                        totalRevenueToman INTEGER NOT NULL,
                        materialCostToman INTEGER NOT NULL,
                        stylistCommissionPercent INTEGER NOT NULL,
                        discountToman INTEGER NOT NULL,
                        bonusToman INTEGER NOT NULL,
                        paidToStylistToman INTEGER NOT NULL,
                        isDebtor INTEGER NOT NULL,
                        debtCreditAmountToman INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )

        val db = helper.writableDatabase
        db.execSQL(
            """
            INSERT INTO salon_clients
            (fullName, phone, gender, preferredStylist, lastService, lastVisitMillis, returnCycleDays, visitCount, loyaltyPoints, notes, lastWinBackMessage)
            VALUES ('مهسا کریمی', '09120001122', 'خانم', 'دریا', 'بالیاژ', 1700000000000, 30, 4, 400, 'VIP', '')
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO salon_financial_ledger
            (clientName, serviceName, stylistName, clientSource, totalRevenueToman, materialCostToman, stylistCommissionPercent, discountToman, bonusToman, paidToStylistToman, isDebtor, debtCreditAmountToman, notes, createdAt)
            VALUES ('مهسا کریمی', 'میکاپ عروس', 'دریا', 'مشتری سالن', 9000000, 1200000, 45, 0, 0, 3500000, 0, 0, 'نقدی', 1700000000000)
            """.trimIndent()
        )

        AfrinaDatabaseMigrations.MIGRATION_7_8.migrate(db)

        db.query("SELECT fullName, referrerName, satisfactionScore, returnProbabilityPercent FROM salon_clients").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("مهسا کریمی", cursor.getString(0))
            assertEquals("", cursor.getString(1))
            assertEquals(5, cursor.getInt(2))
            assertEquals(85, cursor.getInt(3))
        }

        db.query("SELECT clientName, totalRevenueToman, referrerName, satisfactionScore FROM salon_financial_ledger").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("مهسا کریمی", cursor.getString(0))
            assertEquals(9000000L, cursor.getLong(1))
            assertEquals("", cursor.getString(2))
            assertEquals(5, cursor.getInt(3))
        }

        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun testSecureTokenStoreEncryptsAtRestAndMigratesLegacyPlaintext() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_secure_tokens", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val testCipher = object : TokenCipher {
            override fun encrypt(plaintext: String): String {
                if (plaintext.isBlank()) return ""
                val xored = plaintext.toByteArray(Charsets.UTF_8).map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
                return "v1:" + Base64.getEncoder().encodeToString(xored)
            }

            override fun decrypt(ciphertext: String): String {
                if (!ciphertext.startsWith("v1:")) return ""
                val decoded = Base64.getDecoder().decode(ciphertext.removePrefix("v1:"))
                return String(decoded.map { (it.toInt() xor 0x5A).toByte() }.toByteArray(), Charsets.UTF_8)
            }
        }

        val store = SecureTokenStore(prefs = prefs, cipher = testCipher)
        var legacyCleared = false
        val legacy = ConnectorCredentials(
            githubToken = "ghp_legacy123",
            telegramBotToken = "123456:bot_secret",
            telegramChatId = "@salon_channel"
        )

        store.migrateLegacyPlaintextIfNeeded(legacy) {
            legacyCleared = true
        }

        assertTrue(legacyCleared)
        val storedCreds = store.credentialsFlow.first()
        assertEquals("ghp_legacy123", storedCreds.githubToken)
        assertEquals("123456:bot_secret", storedCreds.telegramBotToken)
        assertEquals("@salon_channel", storedCreds.telegramChatId)

        // Verify SharedPreferences does NOT contain plaintext
        val rawStored = prefs.getString("enc_github_token", "").orEmpty()
        assertTrue(rawStored.startsWith("v1:"))
        assertFalse(rawStored.contains("ghp_legacy123"))
    }

    @Test
    fun testColdStartEnsureCoreCharactersSeededPreservesCustomUpgrades() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AfrinaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.afrinaDao()
            val prefs = context.getSharedPreferences("test_seed_tokens", Context.MODE_PRIVATE)
            val passThroughCipher = object : TokenCipher {
                override fun encrypt(plaintext: String): String = plaintext
                override fun decrypt(ciphertext: String): String = ciphertext
            }
            val automation = ExternalAutomationService(
                context = context,
                tokenStore = SecureTokenStore(prefs = prefs, cipher = passThroughCipher)
            )
            val repo = ChatAndVoiceRepository(
                dao = dao,
                aiRepo = AfrinaAiRepository(),
                automationService = automation,
                voiceReferenceFile = File(context.cacheDir, "test_voice_ref.wav")
            )

            // Cold start before Callback runs: table is empty
            assertEquals(null, dao.getCharacterById("eastern_muse"))

            // ensureDefaultConversations runs ensureCoreCharactersSeeded deterministically
            val easternConvId = repo.ensureDefaultConversations()
            assertTrue(easternConvId > 0L)

            val darya = dao.getCharacterById("eastern_muse")
            val sara = dao.getCharacterById("western_muse")
            assertNotNull(darya)
            assertNotNull(sara)
            assertTrue(darya!!.systemInstructions.contains("Darya"))
            assertTrue(sara!!.systemInstructions.contains("Sara"))

            // Simulate user Master self-upgrade, then re-verify ensureCoreCharactersSeeded does NOT overwrite it
            val upgraded = darya.copy(systemInstructions = darya.systemInstructions + "\n[UPGRADED]: Always greet warmly")
            dao.insertCharacter(upgraded)
            repo.ensureCoreCharactersSeeded()
            assertTrue(dao.getCharacterById("eastern_muse")!!.systemInstructions.contains("[UPGRADED]: Always greet warmly"))
        } finally {
            db.close()
        }
    }

    @Test
    fun testAffectiveNeuralEngineTrainsPersistsEvaluatesAndExports() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val modelsDir = File(context.cacheDir, "test_neural_models").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            val (model, report) = AffectiveNeuralEngine.buildAndTrainForTarget(
                modelsDir = modelsDir,
                targetAiId = "eastern_muse",
                targetAiName = "Darya (دریا)",
                preset = AffectiveTemperamentPreset.WARM_EMPATHETIC,
                hiddenNeurons = 10,
                epochs = 360
            )
            assertTrue(report.finalLoss < report.initialLoss)

            val tiredPred = AffectiveNeuralEngine.evaluateForCharacterOrDefault(
                modelsDir = modelsDir,
                targetAiId = "eastern_muse",
                targetAiName = "Darya (دریا)",
                userText = "امروز خیلی خسته و نگران هستم"
            )
            val creativePred = AffectiveNeuralEngine.evaluateForCharacterOrDefault(
                modelsDir = modelsDir,
                targetAiId = "eastern_muse",
                targetAiName = "Darya (دریا)",
                userText = "یه ایده عالی برای طراحی لباس عروس زیبا دارم!"
            )

            assertNotNull(tiredPred)
            assertNotNull(creativePred)
            assertTrue(tiredPred!!.empathy > 0.70f)
            assertTrue(creativePred!!.valence > 0.70f)
            assertTrue(creativePred.arousal > tiredPred.arousal)
            assertTrue(tiredPred.runtimeDirective.contains("AFFECTIVE NEURAL NETWORK"))

            val roundTripped = TrainedNeuralModel.fromJson(model.toJson())
            assertEquals(model.modelId, roundTripped.modelId)
            assertEquals(model.layers.size, roundTripped.layers.size)

            val exported = AffectiveNeuralEngine.exportAffectiveNeuralKotlinForOtherAi(model, "Nova AI")
            assertTrue(exported.contains("data class EmotionalState"))
            assertTrue(exported.contains("fun computeEmotion"))
        } finally {
            modelsDir.deleteRecursively()
        }
    }

    @Test
    fun testRuntimeErrorMonitorWritesReadsAndClearsLogs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.cacheDir, "test_crash_logs").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            RuntimeErrorMonitor.clearLogs(dir)
            assertEquals("", RuntimeErrorMonitor.readRecentLogs(dir))

            RuntimeErrorMonitor.writeReport(
                filesDir = dir,
                tag = "TEST_CRASH",
                throwable = IllegalStateException("Simulated Compose state error")
            )
            val logs = RuntimeErrorMonitor.readRecentLogs(dir)
            assertTrue(logs.contains("TEST_CRASH"))
            assertTrue(logs.contains("Simulated Compose state error"))

            RuntimeErrorMonitor.clearLogs(dir)
            assertEquals("", RuntimeErrorMonitor.readRecentLogs(dir))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun testStoryDirectingLanguageMasterAndKonkoorPersistence() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AfrinaAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.afrinaDao()
            val prefs = context.getSharedPreferences("test_story_academy", Context.MODE_PRIVATE)
            val passCipher = object : TokenCipher {
                override fun encrypt(plaintext: String): String = plaintext
                override fun decrypt(ciphertext: String): String = ciphertext
            }
            val automation = ExternalAutomationService(
                context = context,
                tokenStore = SecureTokenStore(prefs = prefs, cipher = passCipher)
            )
            val repo = StoryAndAcademyRepository(
                dao = dao,
                aiRepo = AfrinaAiRepository(),
                automationService = automation
            )

            repo.generateDirectedStoryAndScreenplay(
                title = "شب حریر",
                genre = StoryDirectorGenre.CINEMATIC_SHORT,
                targetFormat = "9:16 Reels",
                premise = "یک طراح مد پیش از فشن‌شو",
                visualMood = "Golden hour 35mm",
                languageCode = "FA",
                charId = "eastern_muse",
                fallbackLang = com.afrina.aimuse.ui.viewmodel.AppLanguage.FA
            )
            repo.generateLanguageMasterPackage(
                track = MasterLanguageTrack.ENGLISH,
                level = "Intermediate",
                topic = "Conditionals",
                studioMode = LanguageStudioMode.VIDEO_PRODUCTION,
                characterId = "western_muse",
                fallbackLang = com.afrina.aimuse.ui.viewmodel.AppLanguage.FA
            )
            repo.generateKonkoorStudyContent(
                subject = KonkoorSubject.PHYSICS,
                grade = KonkoorGrade.TWELFTH,
                topic = "نوسان و موج",
                isVideoScript = false,
                testCount = 4,
                characterId = "western_muse",
                fallbackLang = com.afrina.aimuse.ui.viewmodel.AppLanguage.FA
            )

            val scenarios = dao.getAllCinematicScenarios().first()
            val lessons = dao.getAllLessons().first()
            assertEquals(1, scenarios.size)
            assertEquals("شب حریر", scenarios.first().title)
            assertEquals(2, lessons.size)
            assertTrue(lessons.any { it.category == "Language Video Script" && it.language == "EN" })
            assertTrue(lessons.any { it.category == "Konkoor Exam Prep" && it.title.contains("فیزیک") })
        } finally {
            db.close()
        }
    }
}
