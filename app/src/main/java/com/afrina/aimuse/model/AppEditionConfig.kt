package com.afrina.aimuse.model

enum class AppEditionMode {
    MASTER,
    CLIENT_CUSTOM
}

data class AppEditionConfig(
    val editionMode: AppEditionMode = AppEditionMode.MASTER,
    val isPermanentClientLock: Boolean = false,
    val clientName: String = "",
    val clientStudioTitle: String = "AFRINA AI MUSE",
    val clientCallName: String = "دوست عزیز",
    val allowAiSelfModification: Boolean = true,
    val allowExternalCodingAssistant: Boolean = true,
    val enableBeautyAcademy: Boolean = true,
    val enableStoryAndModeling: Boolean = true,
    val enableLanguageTutor: Boolean = true,
    val customClientInstructions: String = "",
    val activeSalonId: Long = 0L,
    val salonCategory: String = "",
    val salonAddress: String = "",
    val salonPhone: String = "",
    val salonWorkingHours: String = "",
    val salonEmail: String = "",
    val salonInstagram: String = "",
    val salonTelegram: String = "",
    val salonExteriorPhotoUri: String = "",
    val salonInteriorPhotoUri: String = "",
    val salonBrandVibeSummary: String = ""
) {
    val effectiveCanSelfModify: Boolean
        get() = editionMode == AppEditionMode.MASTER && allowAiSelfModification && !isPermanentClientLock

    val hasSalonBranding: Boolean
        get() = activeSalonId > 0L || salonAddress.isNotBlank() || salonExteriorPhotoUri.isNotBlank() || salonInteriorPhotoUri.isNotBlank()

    fun exportClientManifestJson(): String {
        fun esc(v: String): String = v
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")

        return """
            {
              "editionType": "CLIENT_CUSTOM_EDITION",
              "clientName": "${esc(clientName.ifBlank { "Custom Client" })}",
              "studioTitle": "${esc(clientStudioTitle.ifBlank { "Custom AI Muse Studio" })}",
              "preferredCallName": "${esc(clientCallName.ifBlank { "رئیس عزیز" })}",
              "aiSelfModificationAllowed": false,
              "masterOnlySelfUpgradeLocked": true,
              "externalIdeAndGitHubCodingAllowed": $allowExternalCodingAssistant,
              "salonProfile": {
                "category": "${esc(salonCategory)}",
                "address": "${esc(salonAddress)}",
                "phone": "${esc(salonPhone)}",
                "workingHours": "${esc(salonWorkingHours)}",
                "emailOrWeb": "${esc(salonEmail)}",
                "instagram": "${esc(salonInstagram)}",
                "telegram": "${esc(salonTelegram)}",
                "brandVibe": "${esc(salonBrandVibeSummary)}"
              },
              "modules": {
                "beautyAndMakeupAcademy": $enableBeautyAcademy,
                "modelingAdsAndStorytelling": $enableStoryAndModeling,
                "trilingualLanguageTutor": $enableLanguageTutor
              },
              "customClientPersonaNotes": "${esc(customClientInstructions)}",
              "generatedBy": "AFRINA AI MUSE - Master Edition"
            }
        """.trimIndent()
    }
}
