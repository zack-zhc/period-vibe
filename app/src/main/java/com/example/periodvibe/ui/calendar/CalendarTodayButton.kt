package com.example.periodvibe.ui.calendar

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.glass.GlassButtonTone
import com.example.periodvibe.ui.glass.GlassButtonVariant
import com.example.periodvibe.ui.glass.GlassTextButton
import com.example.periodvibe.ui.theme.PillShape

// ============================================================================
// "回到今天"悬浮钮：离开当前月时，浮在底栏之上的一枚浅蓝玻璃胶囊（白字"今天 / Today"）。
//
// 原先是月头部右端那枚日历图标圆钮——头部那里现在归"记录动作组"；
// 而"回到今天"是**页面级**的导航动作，落在拇指区、贴着底栏更好按。
// 蓝色底刻意压淡（见 [TodayWashAlpha]）：读作"浅蓝玻璃片"，而不是一块实蓝。
// ============================================================================

/** 胶囊底缘到底栏上沿的呼吸：16dp（底栏自身另有它的悬浮间隙） */
val CalendarTodayButtonBottomGap = 16.dp

/** 内容区底部为这枚胶囊预留的高度（胶囊 44 + 上下呼吸 + 一点余量），滚到末尾不压住卡片 */
val CalendarTodayButtonReservedSpace = 72.dp

/**
 * 蓝色底的不透明度：Filled 档缺省 82%（`FilledGlassWashAlpha`）压到 62%，
 * 让玻璃采到的页面底色透上来一档——读作"浅蓝玻璃"，而不是一块实蓝（白字仍立得住）。
 */
private const val TodayWashAlpha = 0.62f

@Composable
fun CalendarTodayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * 0..1 的"在场"进度：交给玻璃材质自己落笔（`GlassButton.presence`）——
     * 淡入 / 淡出**不要**用外层图层的 alpha，否则 AGSL 玻璃的形状会在过渡帧塌掉
     * （胶囊先"变方"再消失）。玻璃图层、白字、柔影一起按这一档淡。
     */
    presence: Float = 1f
) {
    GlassTextButton(
        text = stringResource(R.string.cal_today),
        onClick = onClick,
        variant = GlassButtonVariant.Filled,
        tone = GlassButtonTone.Accent,
        shape = PillShape,
        height = 44.dp,
        fontSize = 15.sp,
        // 蓝色取自全站 systemBlue（secondary），只调透明度
        wash = MaterialTheme.colorScheme.secondary.copy(alpha = TodayWashAlpha),
        contentColor = Color.White,
        // 浮在内容之上：按钮族缺省不投影，这一枚是"浮起来的件"，补一层柔影（跟着一起淡）
        elevation = 10.dp,
        presence = presence,
        modifier = modifier
    )
}
