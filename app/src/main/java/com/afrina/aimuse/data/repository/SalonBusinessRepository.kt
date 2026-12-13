package com.afrina.aimuse.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.ai.BeautyAndBridalAiEngine
import com.afrina.aimuse.ai.SkinBeautyDiagnosticReport
import com.afrina.aimuse.ai.WeddingScenePreset
import com.afrina.aimuse.data.database.AfrinaDao
import com.afrina.aimuse.data.database.BridalPreviewEntity
import com.afrina.aimuse.data.database.SalonClientEntity
import com.afrina.aimuse.data.database.SalonDirectoryEntity
import com.afrina.aimuse.data.database.SalonFinancialLedgerEntity
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.network.ExternalAutomationService
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.viewmodel.AppLanguage
import com.afrina.aimuse.util.PhotoCaptureHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class SalonBusinessRepository(
    private val context: Context,
    private val dao: AfrinaDao,
    private val aiRepo: AfrinaAiRepository,
    private val beautyBridalAi: BeautyAndBridalAiEngine,
    private val automationService: ExternalAutomationService
) {
    suspend fun customizeAppForSalonLive(
        salon: SalonDirectoryEntity,
        switchToClientEdition: Boolean,
        analyzeDecorPhotos: Boolean
    ): Result<String> {
        var vibeSummary = salon.brandVibeSummary

        if (analyzeDecorPhotos && (salon.exteriorPhotoUri.isNotBlank() || salon.interiorPhotoUri.isNotBlank())) {
            val extBitmap = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.decodeScaledBitmap(context, salon.exteriorPhotoUri, 896)
            }
            val intBitmap = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.decodeScaledBitmap(context, salon.interiorPhotoUri, 896)
            }
            val analysisResult = beautyBridalAi.analyzeSalonExteriorAndInterior(
                salonName = salon.name,
                category = salon.genderCategory,
                exteriorBitmap = extBitmap,
                interiorBitmap = intBitmap
            )
            extBitmap?.recycle()
            intBitmap?.recycle()
            analysisResult.onSuccess { summary ->
                vibeSummary = summary
                dao.insertSalon(salon.copy(brandVibeSummary = summary, updatedAt = System.currentTimeMillis()))
            }
        }

        val currentEdition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val updatedConfig = currentEdition.copy(
            editionMode = if (switchToClientEdition) AppEditionMode.CLIENT_CUSTOM else AppEditionMode.MASTER,
            isPermanentClientLock = false,
            clientName = salon.name,
            clientStudioTitle = salon.name,
            clientCallName = "مدیریت محترم ${salon.name}",
            allowAiSelfModification = !switchToClientEdition,
            allowExternalCodingAssistant = true,
            enableBeautyAcademy = true,
            enableStoryAndModeling = true,
            enableLanguageTutor = true,
            customClientInstructions = "دستیار اختصاصی ${salon.name} (${salon.genderCategory}) در ${salon.district}. خدمات، مشاوره زیبایی، مشتری‌برگردان و پرو مجازی عروس با هویت برند این سالن هماهنگ باشد.",
            activeSalonId = salon.id,
            salonCategory = salon.genderCategory,
            salonAddress = salon.address,
            salonPhone = salon.phone,
            salonWorkingHours = salon.workingHours,
            salonEmail = salon.emailOrWebsite,
            salonInstagram = salon.instagramHandle,
            salonTelegram = salon.telegramHandle,
            salonExteriorPhotoUri = salon.exteriorPhotoUri,
            salonInteriorPhotoUri = salon.interiorPhotoUri,
            salonBrandVibeSummary = vibeSummary
        )
        automationService.saveEditionConfig(updatedConfig)
        return Result.success(
            vibeSummary.ifBlank {
                "برنامه درجا برای «${salon.name}» (${salon.district}) شخصی‌سازی و فعال شد!"
            }
        )
    }

    suspend fun resetSalonBrandingToDefaultMaster() {
        automationService.saveEditionConfig(
            AppEditionConfig(
                editionMode = AppEditionMode.MASTER,
                isPermanentClientLock = false,
                clientStudioTitle = "AFRINA AI MUSE",
                allowAiSelfModification = true
            )
        )
    }

    suspend fun analyzeClientSkinAndBeauty(
        clientBitmap: Bitmap,
        genderFocus: String
    ): Result<SkinBeautyDiagnosticReport> =
        beautyBridalAi.analyzeClientSkinAndBeauty(clientBitmap, genderFocus)

    suspend fun applyVirtualSalonLook(
        clientBitmap: Bitmap,
        lookInstruction: String
    ): Result<Bitmap> =
        beautyBridalAi.applyVirtualSalonLook(clientBitmap, lookInstruction)

    suspend fun composeAndSaveBridalScene(
        primaryBitmap: Bitmap,
        optionalGroomBitmap: Bitmap?,
        gownStyle: String,
        suitStyle: String,
        scenePreset: WeddingScenePreset
    ): Result<Pair<Bitmap, String>> {
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val result = beautyBridalAi.composeBridalWeddingScene(
            primaryCoupleOrBrideBitmap = primaryBitmap,
            optionalGroomBitmap = optionalGroomBitmap,
            gownStyle = gownStyle,
            suitStyle = suitStyle,
            scenePreset = scenePreset,
            salonBrandName = if (edition.hasSalonBranding) edition.clientStudioTitle else "Afrina Bridal Studio"
        )
        return result.mapCatching { renderedBitmap ->
            val savedUri = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.saveBitmapToInternalPng(
                    context = context,
                    bitmap = renderedBitmap,
                    folderName = "bridal_previews",
                    prefix = "bridal_${scenePreset.key}"
                )
            }.orEmpty()
            if (savedUri.isNotBlank()) {
                dao.insertBridalPreview(
                    BridalPreviewEntity(
                        brideGownStyle = gownStyle,
                        groomSuitStyle = suitStyle,
                        weddingSceneKey = scenePreset.key,
                        weddingSceneLabel = scenePreset.titleFa,
                        savedImagePath = savedUri
                    )
                )
            }
            Pair(renderedBitmap, savedUri)
        }
    }

    suspend fun generateWinBackOffer(
        client: SalonClientEntity,
        offerCampaign: String,
        charId: String,
        lang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val salonTitle = if (edition.hasSalonBranding) edition.clientStudioTitle else "استودیو زیبایی آفرینا"
        val salonPhone = edition.salonPhone.ifBlank { "رزرو تلفنی سالن" }
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val charEntity = dao.getCharacterById(charId)
        val daysPassed = ((System.currentTimeMillis() - client.lastVisitMillis) / 86_400_000L).coerceAtLeast(0L)
        val prompt = """
            به عنوان مدیر ارتباط با مشتریان «$salonTitle» یک پیام دعوت بسیار محترمانه، گرم و ترغیب‌کننده برای بازگشت مشتری بنویس (حداکثر ۴ خط، آماده ارسال در پیامک/واتساپ):
            نام مشتری: ${client.fullName} (${client.gender})
            آخرین خدمت: ${client.lastService} ($daysPassed روز پیش)
            امتیاز وفاداری فعلی: ${client.loyaltyPoints}
            پیشنهاد مشتری‌برگردان: $offerCampaign
            شماره تماس رزرو: $salonPhone
            بدون کلیشه‌های ماشینی و با فارسی صمیمی و لوکس بنویس.
        """.trimIndent()
        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = "Salon VIP Retention Concierge",
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = charEntity?.systemInstructions ?: "",
                charId = charId,
                ownerProfile = ownerProfile,
                edition = edition,
                lang = lang
            ),
            languageCode = lang.code
        )
        dao.insertSalonClient(client.copy(lastWinBackMessage = reply))
        return Pair(reply, status)
    }

    suspend fun generateExecutiveSecretaryAction(
        actionKind: String,
        counterpartyName: String,
        topicOrOffer: String,
        charId: String,
        lang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val charEntity = dao.getCharacterById(charId)
        val callName = edition.clientCallName.takeIf { edition.editionMode == AppEditionMode.CLIENT_CUSTOM && it.isNotBlank() }
            ?: ownerProfile.preferredCallName

        val prompt = when (actionKind) {
            "ANSWER_CALL" -> """
                تو منشی رسمی و هوشمند $callName در استودیو «${edition.clientStudioTitle}» هستی و الان به جای $callName تلفن را پاسخ می‌دهی.
                تماس‌گیرنده: ${counterpartyName.ifBlank { "مخاطب جدید" }}
                موضوع یا سوال تماس‌گیرنده: $topicOrOffer
                جملات مکالمه تلفنی واقعی را بنویس: با سلام و معرفی محترمانه خودت به عنوان منشی هوشمند $callName شروع کن، دقیق و حرفه‌ای پاسخ بده و در صورت نیاز قرار ملاقات یا یادداشت بگیر.
            """.trimIndent()
            "OUTBOUND_NEGOTIATION" -> """
                تو مذاکره‌گر ارشد و نماینده رسمی $callName هستی که به جای او تماس کاری گرفته‌ای و مذاکره می‌کنی.
                طرف مذاکره: ${counterpartyName.ifBlank { "مدیر مجموعه" }}
                هدف و پیشنهاد مذاکره: $topicOrOffer
                یک اسکریپت کامل تماس کاری و مذاکره بده شامل:
                ۱. جمله شروع قدرتمند و مودبانه روی خط تلفن
                ۲. استدلال ارزش پیشنهادی و قیمت/شرایط
                ۳. پاسخ به ۲ اعتراض احتمالی طرف مقابل (Objection Handling)
                ۴. جمله بستن قرارداد یا گرفتن قرار بعدی.
            """.trimIndent()
            "EMAIL" -> """
                به عنوان دستیار اجرایی $callName یک ایمیل کاملاً رسمی، حرفه‌ای و تاثیرگذار بنویس:
                گیرنده: ${counterpartyName.ifBlank { "همکار گرامی" }}
                موضوع: $topicOrOffer
                خط اول دقیقاً بنویس: Subject: [موضوع کوتاه و رسمی]
                سپس متن کامل ایمیل با امضای رسمی استودیو «${edition.clientStudioTitle}».
            """.trimIndent()
            else -> """
                به عنوان دستیار $callName یک پیامک (SMS) کوتاه، شیک و دقیق بنویس (حداکثر ۲۲۰ کاراکتر):
                گیرنده: ${counterpartyName.ifBlank { "مشتری/همکار گرامی" }}
                موضوع: $topicOrOffer
            """.trimIndent()
        }

        return aiRepo.generateResponse(
            prompt = prompt,
            characterRole = "Executive AI Secretary & Negotiator",
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = charEntity?.systemInstructions ?: "",
                charId = charId,
                ownerProfile = ownerProfile,
                edition = edition,
                lang = lang
            ),
            languageCode = lang.code
        )
    }

    suspend fun pollAndAutoReplyTelegramBot(
        botToken: String,
        offset: Long,
        botPurpose: String,
        charId: String,
        lang: AppLanguage
    ): Result<Pair<Long, List<String>>> {
        val msgsResult = automationService.pollTelegramIncomingMessages(botToken, offset)
        return msgsResult.mapCatching { incomingList ->
            if (incomingList.isEmpty()) {
                return@mapCatching Pair(offset, emptyList())
            }
            val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
            val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
            val charEntity = dao.getCharacterById(charId)
            val logs = mutableListOf<String>()
            var nextOffset = offset

            for (msg in incomingList) {
                nextOffset = maxOf(nextOffset, msg.updateId + 1L)
                val prompt = """
                    تو ربات تلگرام هوشمند «${edition.clientStudioTitle}» هستی ($botPurpose).
                    کاربر تلگرام «${msg.senderName}» این پیام را فرستاده:
                    «${msg.text}»
                    یک پاسخ کوتاه، محترمانه، دقیق و کاربردی به فارسی بنویس.
                """.trimIndent()
                val (reply, _) = aiRepo.generateResponse(
                    prompt = prompt,
                    characterRole = "Telegram AI Receptionist Bot",
                    systemInstructions = RuntimeInstructionBuilder.build(
                        baseInstructions = charEntity?.systemInstructions ?: "",
                        charId = charId,
                        ownerProfile = ownerProfile,
                        edition = edition,
                        lang = lang
                    ),
                    languageCode = lang.code
                )
                val sendRes = automationService.sendTelegramMessage(botToken, msg.chatId, reply)
                logs.add("📩 ${msg.senderName}: ${msg.text}\n🤖 پاسخ ربات: $reply\n(${sendRes.getOrElse { it.message ?: "خطا" }})")
            }
            Pair(nextOffset, logs)
        }
    }

    suspend fun upsertSalon(salon: SalonDirectoryEntity) = dao.insertSalon(salon.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteSalon(salonId: Long) = dao.deleteSalon(salonId)
    suspend fun upsertFinancialLedger(entry: SalonFinancialLedgerEntity) = dao.insertFinancialLedgerEntry(entry)
    suspend fun deleteFinancialLedger(entryId: Long) = dao.deleteFinancialLedgerEntry(entryId)
    suspend fun upsertSalonClient(client: SalonClientEntity) = dao.insertSalonClient(client)
    suspend fun deleteSalonClient(clientId: Long) = dao.deleteSalonClient(clientId)
    suspend fun markClientVisitedToday(client: SalonClientEntity, newService: String) {
        dao.insertSalonClient(
            client.copy(
                lastService = newService,
                lastVisitMillis = System.currentTimeMillis(),
                visitCount = client.visitCount + 1,
                loyaltyPoints = client.loyaltyPoints + 100
            )
        )
    }
}
