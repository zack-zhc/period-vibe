package com.example.periodvibe.ui.onboarding

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.ui.theme.PeriodVibeTheme

// ============================================================================
// 引导页三机位 Preview（design-preview/onboarding-adaptive-preview.html 同源）
// 竖屏纵向构图 / 横屏页内双列一屏放尽 / 平板限宽居中放大
// ============================================================================

private val PREVIEW_PAGES = listOf(
    OnboardingPage(R.string.onb_welcome_title, R.string.onb_welcome_desc, "calendar"),
    OnboardingPage(R.string.onb_prediction_title, R.string.onb_prediction_desc, "prediction"),
    OnboardingPage(R.string.onb_health_title, R.string.onb_health_desc, "health"),
    OnboardingPage(R.string.onb_reminder_title, R.string.onb_reminder_desc, "notification"),
)

@Preview(showBackground = true, name = "引导页 - 竖屏纵向")
@Composable
private fun OnboardingPreview_Portrait() {
    PeriodVibeTheme {
        OnboardingContent(
            pages = PREVIEW_PAGES,
            onCompleteClick = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=844dp,height=390dp,dpi=420",
    name = "引导页 - 横屏页内双列（矮高度）"
)
@Composable
private fun OnboardingPreview_Landscape() {
    PeriodVibeTheme {
        OnboardingContent(
            pages = PREVIEW_PAGES,
            metrics = OnboardingMetrics.forWindowSize(DpSize(844.dp, 390.dp)),
            onCompleteClick = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=1180dp,height=820dp,dpi=280",
    name = "引导页 - 平板限宽双列"
)
@Composable
private fun OnboardingPreview_Tablet() {
    PeriodVibeTheme {
        OnboardingContent(
            pages = PREVIEW_PAGES,
            metrics = OnboardingMetrics.forWindowSize(DpSize(1180.dp, 820.dp)),
            onCompleteClick = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=844dp,height=390dp,dpi=420",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
    name = "引导页 - 横屏暗色"
)
@Composable
private fun OnboardingPreview_LandscapeDark() {
    PeriodVibeTheme(darkTheme = true) {
        OnboardingContent(
            pages = PREVIEW_PAGES,
            metrics = OnboardingMetrics.forWindowSize(DpSize(844.dp, 390.dp)),
            onCompleteClick = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
