package com.pet.desktop.careloop.family

import com.pet.desktop.careloop.risk.RiskEvent

data class FamilyPermissionScope(
    val dailySummary: Boolean = true,
    val dietSummary: Boolean = true,
    val glucoseRisk: Boolean = true,
    val emotionTrend: Boolean = false,
    val memoryFragments: Boolean = false,
    val rawPhotos: Boolean = false,
    val rawAudio: Boolean = false,
    val fullDiary: Boolean = false
)

data class FamilyCareReport(
    val reportId: String,
    val careUserId: String,
    val dateText: String,
    val dailySummary: String,
    val dietSummary: String,
    val glucoseRiskSummary: String,
    val emotionTrendSummary: String,
    val riskAlerts: List<String>,
    val suggestedMessage: String,
    val permissionSnapshot: FamilyPermissionScope,
    val generatedAt: Long
)

data class FamilySummaryInput(
    val careUserId: String,
    val dateText: String,
    val entryCount: Int,
    val mealEntryCount: Int,
    val dailySummary: String? = null,
    val dietSummary: String? = null,
    val glucoseRiskSummary: String? = null,
    val emotionTrendSummary: String? = null,
    val riskEvents: List<RiskEvent> = emptyList(),
    val permissionScope: FamilyPermissionScope = FamilyPermissionScope(),
    val generatedAt: Long = System.currentTimeMillis()
)

class FamilySummaryGenerator {
    fun generate(input: FamilySummaryInput): FamilyCareReport {
        val scope = sanitizeScope(input.permissionScope)
        val daily = if (scope.dailySummary) {
            input.dailySummary?.takeIf { it.isNotBlank() }
                ?: "今天有${input.entryCount}条记录。"
        } else {
            "未授权分享今日摘要。"
        }
        val diet = if (scope.dietSummary) {
            input.dietSummary?.takeIf { it.isNotBlank() }
                ?: "今天有${input.mealEntryCount}条餐食线索。"
        } else {
            "未授权分享饮食摘要。"
        }
        val glucose = if (scope.glucoseRisk) {
            input.glucoseRiskSummary?.takeIf { it.isNotBlank() }
                ?: "暂未形成明确的升糖风险摘要。"
        } else {
            "未授权分享血糖风险摘要。"
        }
        val emotion = if (scope.emotionTrend) {
            input.emotionTrendSummary?.takeIf { it.isNotBlank() }
                ?: "今日情绪记录整体平稳。"
        } else {
            "未授权分享情绪趋势。"
        }
        val alerts = input.riskEvents
            .filter { it.riskLevel == "medium" || it.riskLevel == "high" || it.riskLevel == "urgent" }
            .map { "${it.reason} ${it.suggestedAction}" }
            .map { stripRawPrivateHints(it) }
            .take(5)
        return FamilyCareReport(
            reportId = "family-${input.careUserId}-${input.dateText}",
            careUserId = input.careUserId,
            dateText = input.dateText,
            dailySummary = stripRawPrivateHints(daily),
            dietSummary = stripRawPrivateHints(diet),
            glucoseRiskSummary = stripRawPrivateHints(glucose),
            emotionTrendSummary = stripRawPrivateHints(emotion),
            riskAlerts = alerts,
            suggestedMessage = buildSuggestedMessage(input.mealEntryCount, alerts.isNotEmpty()),
            permissionSnapshot = scope,
            generatedAt = input.generatedAt
        )
    }

    private fun sanitizeScope(scope: FamilyPermissionScope): FamilyPermissionScope = scope.copy(
        rawPhotos = false,
        rawAudio = false,
        fullDiary = false
    )

    private fun buildSuggestedMessage(mealCount: Int, hasAlert: Boolean): String = when {
        hasAlert -> "可以发一句轻松问候，先表达关心，不追问细节。"
        mealCount > 0 -> "可以问一句今天吃得还顺不顺口，语气轻一点就好。"
        else -> "可以简单问候今天过得怎么样，不需要催促记录。"
    }

    private fun stripRawPrivateHints(text: String): String =
        text.replace("原始语音", "语音内容")
            .replace("照片原图", "照片记录")
            .replace("完整聊天记录", "聊天摘要")
            .replace("完整日记", "日记摘要")
}
