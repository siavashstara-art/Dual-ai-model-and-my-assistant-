package com.afrina.aimuse.ai

import org.json.JSONObject

data class CodePatchProposal(
    val explanationFa: String,
    val updatedCode: String,
    val commitMessage: String,
    val aiStudioCopyPrompt: String,
    val rawReply: String,
    val status: AiConnectionStatus = AiConnectionStatus.ONLINE_GEMINI
)

enum class CodingAssistantMode(val titleFa: String, val hintFa: String) {
    SELF_UPGRADE_THIS_APP("ارتقای همین برنامه (Master)", "ارتقا یا رفع باگ سورس AFRINA روی گیت‌هاب خودتان"),
    FIX_CRASH_OR_CI("رفع ارور و باگ بیلد / کرش", "تحلیل Stack Trace یا خطای GitHub Actions و ارائه پچ اصلاحی"),
    BUILD_NEW_AI_OR_NEURAL("ساخت هوش جدید / شبکه عصبی", "تولید کد کامل یک AI جدید یا شبکه عصبی و عاطفی"),
    AI_STUDIO_COPILOT("دستیار Google AI Studio & GitHub", "تولید پرامپت دقیق و کد آماده برای کپی در AI Studio یا Push به گیت‌هاب")
}

object CodeUpgradeArchitect {

    fun parseStructuredResponse(
        rawReply: String,
        status: AiConnectionStatus,
        fallbackCommitMessage: String = "AI Upgrade & Repair via Sara (AFRINA AI MUSE)"
    ): CodePatchProposal {
        val trimmed = rawReply.trim()

        // 1. Try explicit tags <EXPLANATION>...</EXPLANATION>, <UPDATED_CODE>...</UPDATED_CODE>, etc.
        val expTag = extractTag(trimmed, "EXPLANATION")
        val codeTag = extractTag(trimmed, "UPDATED_CODE")
        val commitTag = extractTag(trimmed, "COMMIT_MESSAGE")
        val studioTag = extractTag(trimmed, "AI_STUDIO_PROMPT")

        if (codeTag.isNotBlank() || expTag.isNotBlank()) {
            return CodePatchProposal(
                explanationFa = expTag.ifBlank { trimmed.take(400) },
                updatedCode = stripCodeFences(codeTag),
                commitMessage = commitTag.ifBlank { fallbackCommitMessage },
                aiStudioCopyPrompt = studioTag.ifBlank { buildAiStudioPrompt(expTag, codeTag) },
                rawReply = trimmed,
                status = status
            )
        }

        // 2. Try JSON object extraction if model returned JSON
        val jsonStart = trimmed.indexOf('{')
        val jsonEnd = trimmed.lastIndexOf('}')
        if (jsonStart in 0 until jsonEnd) {
            val maybeJson = runCatching { JSONObject(trimmed.substring(jsonStart, jsonEnd + 1)) }.getOrNull()
            if (maybeJson != null && (maybeJson.has("updatedCode") || maybeJson.has("explanationFa"))) {
                val exp = maybeJson.optString("explanationFa").ifBlank { maybeJson.optString("explanation") }
                val code = stripCodeFences(maybeJson.optString("updatedCode").ifBlank { maybeJson.optString("code") })
                val msg = maybeJson.optString("commitMessage").ifBlank { fallbackCommitMessage }
                val prompt = maybeJson.optString("aiStudioCopyPrompt").ifBlank { buildAiStudioPrompt(exp, code) }
                return CodePatchProposal(
                    explanationFa = exp.ifBlank { trimmed.take(400) },
                    updatedCode = code,
                    commitMessage = msg,
                    aiStudioCopyPrompt = prompt,
                    rawReply = trimmed,
                    status = status
                )
            }
        }

        // 3. Fallback: extract largest fenced code block ```...```
        val fencedCode = extractLargestFencedBlock(trimmed)
        val explanationOnly = if (fencedCode.isNotBlank()) {
            trimmed.replace(Regex("```[a-zA-Z0-9_-]*\\n[\\s\\S]*?```"), "").trim()
                .ifBlank { "تحلیل و کد پیشنهادی توسط سارا آماده شد." }
        } else {
            trimmed
        }

        return CodePatchProposal(
            explanationFa = explanationOnly,
            updatedCode = fencedCode,
            commitMessage = fallbackCommitMessage,
            aiStudioCopyPrompt = buildAiStudioPrompt(explanationOnly, fencedCode),
            rawReply = trimmed,
            status = status
        )
    }

    private fun extractTag(text: String, tagName: String): String {
        val regex = Regex("<$tagName>\\s*([\\s\\S]*?)\\s*</$tagName>", RegexOption.IGNORE_CASE)
        return regex.find(text)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun extractLargestFencedBlock(text: String): String {
        val regex = Regex("```[a-zA-Z0-9_-]*\\s*\\n([\\s\\S]*?)\\n```")
        return regex.findAll(text)
            .map { it.groupValues[1].trim() }
            .maxByOrNull { it.length }
            .orEmpty()
    }

    private fun stripCodeFences(code: String): String {
        return code.trim()
            .removePrefix("```kotlin")
            .removePrefix("```python")
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    private fun buildAiStudioPrompt(explanation: String, code: String): String {
        return buildString {
            appendLine("Apply this verified update cleanly while preserving all existing signatures and Material 3 styling:")
            if (explanation.isNotBlank()) {
                appendLine("Summary: ${explanation.take(300)}")
            }
            if (code.isNotBlank()) {
                appendLine("Target implementation / patch:")
                appendLine(code.take(3500))
            }
        }.trim()
    }
}
