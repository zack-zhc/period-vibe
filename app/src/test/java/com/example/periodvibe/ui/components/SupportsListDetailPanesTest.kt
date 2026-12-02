package com.example.periodvibe.ui.components

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * list/detail 分栏门限测试（整窗 WSC → 机位档 → 是否分栏）：
 * 只有 Tablet 档分栏 = 宽 Expanded（≥840dp）且高度非 Compact（≥480dp）；
 * 高度 Compact（<480dp）的宽窗落 WideCompact（手机横屏 / 桌面矮窗），不分栏。
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
class SupportsListDetailPanesTest {

    private fun supports(widthDp: Int, heightDp: Int): Boolean =
        supportsListDetailPanes(windowSizeClassFor(DpSize(widthDp.dp, heightDp.dp)))

    @Test
    fun `常规大屏（Tablet 档）分栏`() {
        assertTrue("平板竖屏 900x1200", supports(900, 1200))
        assertTrue("平板横屏 1280x800", supports(1280, 800))
        assertTrue("大折叠展开横屏 841x773", supports(841, 773))
    }

    @Test
    fun `高度 480dp 边界：非 Compact 起分栏`() {
        assertFalse("高度 479dp（Compact）", supports(900, 479))
        assertTrue("高度 480dp（Medium）", supports(900, 480))
        assertTrue("自由窗口 1200x500", supports(1200, 500))
    }

    @Test
    fun `手机横屏与桌面矮窗不分栏（高度 Compact，保留 WideCompact 构图）`() {
        assertFalse("手机横屏 914x411", supports(914, 411))
        assertFalse("手机横屏 844x390", supports(844, 390))
        assertFalse("桌面矮窗 1200x450", supports(1200, 450))
    }

    @Test
    fun `手机竖屏与折叠展开竖屏不分栏`() {
        assertFalse("手机竖屏 411x914", supports(411, 914))
        assertFalse("折叠展开竖屏 773x841", supports(773, 841))
        assertFalse("折叠展开竖屏 829x690", supports(829, 690))
    }
}
