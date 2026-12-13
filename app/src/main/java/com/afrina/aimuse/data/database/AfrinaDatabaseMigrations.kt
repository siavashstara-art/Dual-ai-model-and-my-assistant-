package com.afrina.aimuse.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object AfrinaDatabaseMigrations {

    private fun addColumnIfMissing(
        db: SupportSQLiteDatabase,
        tableName: String,
        columnName: String,
        columnDefinition: String
    ) {
        db.query("PRAGMA table_info($tableName)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == columnName) {
                    return
                }
            }
        }
        db.execSQL("ALTER TABLE $tableName ADD COLUMN $columnName $columnDefinition")
    }

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            addColumnIfMissing(db, "ai_characters", "customAvatarPhotoUri", "TEXT NOT NULL DEFAULT ''")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS bespoke_couture_drafts (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    characterId TEXT NOT NULL,
                    title TEXT NOT NULL,
                    conceptPrompt TEXT NOT NULL,
                    fabricType TEXT NOT NULL,
                    silhouette TEXT NOT NULL,
                    colorPalette TEXT NOT NULL,
                    embroideryDetail TEXT NOT NULL,
                    generatedDescription TEXT NOT NULL,
                    timestamp INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS cinematic_scenarios (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL,
                    directorCharacter TEXT NOT NULL,
                    genre TEXT NOT NULL,
                    storyScriptFA TEXT NOT NULL,
                    storyScriptEN TEXT NOT NULL,
                    storyScriptAR TEXT NOT NULL,
                    sceneDirections TEXT NOT NULL,
                    timestamp INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS marketplace_packages (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL,
                    authorCharacter TEXT NOT NULL,
                    packageType TEXT NOT NULL,
                    jsonPayload TEXT NOT NULL,
                    tags TEXT NOT NULL,
                    downloadsCount INTEGER NOT NULL,
                    timestamp INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            addColumnIfMissing(db, "character_memories", "memoryTier", "TEXT NOT NULL DEFAULT 'LONG_TERM'")
            addColumnIfMissing(db, "character_memories", "importance", "INTEGER NOT NULL DEFAULT 3")
            addColumnIfMissing(db, "character_memories", "isUserApproved", "INTEGER NOT NULL DEFAULT 1")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS tehran_salons (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    genderCategory TEXT NOT NULL,
                    district TEXT NOT NULL,
                    address TEXT NOT NULL,
                    phone TEXT NOT NULL,
                    workingHours TEXT NOT NULL,
                    emailOrWebsite TEXT NOT NULL,
                    instagramHandle TEXT NOT NULL,
                    telegramHandle TEXT NOT NULL DEFAULT '',
                    exteriorPhotoUri TEXT NOT NULL DEFAULT '',
                    interiorPhotoUri TEXT NOT NULL DEFAULT '',
                    brandVibeSummary TEXT NOT NULL DEFAULT '',
                    isCustomAdded INTEGER NOT NULL DEFAULT 0,
                    updatedAt INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            addColumnIfMissing(db, "content_projects", "language", "TEXT NOT NULL DEFAULT 'FA'")
            addColumnIfMissing(db, "content_projects", "cinematicDirectorNotes", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "content_projects", "cameraAngle", "TEXT NOT NULL DEFAULT 'Close-up cinematic'")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS salon_clients (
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
                    lastWinBackMessage TEXT NOT NULL,
                    referrerName TEXT NOT NULL DEFAULT '',
                    satisfactionScore INTEGER NOT NULL DEFAULT 5,
                    customerFeedback TEXT NOT NULL DEFAULT '',
                    returnProbabilityPercent INTEGER NOT NULL DEFAULT 85
                )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS bridal_previews (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    brideGownStyle TEXT NOT NULL,
                    groomSuitStyle TEXT NOT NULL,
                    weddingSceneKey TEXT NOT NULL,
                    weddingSceneLabel TEXT NOT NULL,
                    savedImagePath TEXT NOT NULL,
                    createdAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS salon_financial_ledger (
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
                    referrerName TEXT NOT NULL DEFAULT '',
                    satisfactionScore INTEGER NOT NULL DEFAULT 5,
                    customerFeedback TEXT NOT NULL DEFAULT '',
                    createdAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            addColumnIfMissing(db, "salon_clients", "referrerName", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "salon_clients", "satisfactionScore", "INTEGER NOT NULL DEFAULT 5")
            addColumnIfMissing(db, "salon_clients", "customerFeedback", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "salon_clients", "returnProbabilityPercent", "INTEGER NOT NULL DEFAULT 85")

            addColumnIfMissing(db, "salon_financial_ledger", "referrerName", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "salon_financial_ledger", "satisfactionScore", "INTEGER NOT NULL DEFAULT 5")
            addColumnIfMissing(db, "salon_financial_ledger", "customerFeedback", "TEXT NOT NULL DEFAULT ''")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8
    )
}
