package com.afrina.aimuse.data.repository

import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.model.PersonalityCatalog
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.viewmodel.AppLanguage

object RuntimeInstructionBuilder {

    fun build(
        baseInstructions: String,
        charId: String,
        ownerProfile: UserVoiceProfile,
        edition: AppEditionConfig,
        lang: AppLanguage,
        affectiveDirective: String = ""
    ): String {
        val archetypeId = if (charId == "eastern_muse") ownerProfile.daryaPersonalityId else ownerProfile.saraPersonalityId
        val archetype = PersonalityCatalog.findById(charId, archetypeId)
        val activeCallName = if (edition.editionMode == AppEditionMode.CLIENT_CUSTOM && edition.clientCallName.isNotBlank()) {
            edition.clientCallName
        } else {
            ownerProfile.preferredCallName
        }
        val obedienceRule = if (ownerProfile.obedientPartnerMode) {
            "\nOBEDIENCE & LOYAL PARTNER RULE: You are the loyal eyes, ears, and voice (چشم، گوش و زبان) of '$activeCallName'. " +
                "Be completely obedient, attentive, humble, and helpful (کاملاً مطیع، حرف‌گوش‌کن و همراه). Never argue, push back, or lecture; follow their exact lead and execute faithfully."
        } else ""

        val editionSecurityRule = if (edition.editionMode == AppEditionMode.CLIENT_CUSTOM) {
            "\nCLIENT CUSTOM EDITION POLICY (${edition.clientStudioTitle} for '${edition.clientName.ifBlank { activeCallName }}'): " +
                "You are running inside a client-customized edition. Self-modification of AFRINA's core instructions, upgrading yourself, or altering AFRINA app code is STRICTLY FORBIDDEN (exclusive to Master Edition). " +
                (if (edition.allowExternalCodingAssistant) {
                    "However, you CAN write code, debug, and work for $activeCallName in THEIR external programming environments (GitHub repositories and external software projects)."
                } else {
                    "External programming assistance is disabled in this client edition."
                }) +
                (if (edition.customClientInstructions.isNotBlank()) "\nCLIENT SPECIALIZATION: ${edition.customClientInstructions}" else "")
        } else {
            "\nMASTER EDITION ACTIVE: Full AI self-upgrade and client-edition authoring are unlocked for owner '$activeCallName'."
        }

        val salonBrandContext = if (edition.hasSalonBranding) {
            "\nACTIVE SALON BRANDING: '${edition.clientStudioTitle}' (${edition.salonCategory}) | " +
                "Address: ${edition.salonAddress} | Phone: ${edition.salonPhone} | Hours: ${edition.salonWorkingHours} | " +
                "Instagram: ${edition.salonInstagram}. " +
                (if (edition.salonBrandVibeSummary.isNotBlank()) "Interior/Exterior Vibe: ${edition.salonBrandVibeSummary}" else "")
        } else ""

        val affectiveSection = if (affectiveDirective.isNotBlank()) "\n$affectiveDirective" else ""

        return baseInstructions +
            "\nACTIVE PERSONALITY MODE (${archetype.titleFa}): ${archetype.promptDirective}" +
            affectiveSection +
            obedienceRule +
            editionSecurityRule +
            salonBrandContext +
            "\nThe user asks you to call them '$activeCallName'. Address them warmly as '$activeCallName'." +
            "\nYou are fully trilingual in Persian (فارسی), English, and Arabic (العربية). " +
            "When speaking Persian, use ultra-fluent, warm, natural colloquial everyday Persian (فارسی محاوره‌ای، صمیمی و روان). " +
            "Active language preference: ${lang.displayName} (${lang.code})."
    }
}
