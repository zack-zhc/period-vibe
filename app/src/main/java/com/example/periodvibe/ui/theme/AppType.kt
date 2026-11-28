package com.example.periodvibe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

// ============================================================================
// 屏幕级排版 token（Material 3 的「类型阶梯 → 屏幕角色」中间层）
//
// 问题：各屏此前直接 `MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, …)`，
// 同一语义（小节标题、统计数值、环心数字）在首页/历史/设置/记录抽屉各写一遍，
// 类型阶梯失去单一来源，改一次要翻四处。
//
// 规则：**静态部分（字族、字重、字距、行高比例）只在这里定义**；只有真正随布局变化的
// 字号（环径推导、瓦片数值分档）作为参数传入。屏幕层不再出现 `copy(fontSize = …)`。
// ============================================================================
object AppType {

    /** 首页环心大数字：字号随环径推导，其余固定 */
    @Composable
    fun ringNumber(size: TextUnit): TextStyle = MaterialTheme.typography.displayMedium.copy(
        fontSize = size,
        lineHeight = size * 1.05f,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.6).sp
    )

    /** 环心相位标签（13sp 半粗，带一点字距，小字要撑得开） */
    @Composable
    fun ringPhaseLabel(): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp
    )

    /** 环心大数字后的单位：字号随环径缩放，静态部分与数字同族 */
    @Composable
    fun ringUnit(size: TextUnit): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = size,
        fontWeight = FontWeight.SemiBold
    )

    /**
     * 首页 / 空态的眉心标签（eyebrow）：12–14sp、全大写式字距。
     *
     * 此前首页相位眉心 6sp 字距、空态 2sp，两处不一致；统一走这一档。
     */
    @Composable
    fun eyebrow(): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 2.sp
    )

    /** 首页主 CTA 文案（空态按钮与分隔主按钮共用 16sp Medium） */
    @Composable
    fun primaryActionLabel(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.Medium
    )

    /** 首页时间线卡片的次级标签（12sp） */
    @Composable
    fun timelineLabel(): TextStyle = MaterialTheme.typography.labelMedium

    /** 首页时间线卡片的数值（14sp SemiBold） */
    @Composable
    fun timelineValue(): TextStyle = MaterialTheme.typography.labelLarge

    /** 环心次级说明（周期共 N 天 / 预览） */
    @Composable
    fun ringCaption(): TextStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold
    )

    /** 统计瓦片数值：字号分档传入（天数 30sp / 日期 26sp） */
    @Composable
    fun statValue(size: TextUnit): TextStyle = MaterialTheme.typography.headlineMedium.copy(
        fontSize = size,
        lineHeight = size * 1.1f,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    )

    /** 统计瓦片标签 */
    @Composable
    fun statLabel(): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
    )

    /** 瓦片 / 卡片的次级说明文字 */
    @Composable
    fun supporting(): TextStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)

    /** 小节标题（今日概览 / 记录后可获得） */
    @Composable
    fun sectionLabel(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    )

    /** 卡片标题（功能预告卡） */
    @Composable
    fun cardTitle(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.SemiBold
    )

    /** 卡片正文（今日贴士） */
    @Composable
    fun cardBody(): TextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 16.sp,
        lineHeight = 23.sp
    )

    /** 空态主标题 */
    @Composable
    fun emptyTitle(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    )

    /** 空态说明 */
    @Composable
    fun emptyBody(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 15.sp,
        lineHeight = 22.sp
    )

    /** 预测可信度这类附注 */
    @Composable
    fun footnote(): TextStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)

    // ------------------------------------------------------------------
    // 日历页：星期行 / 日期数字 / 图例 / 周期天数
    // ------------------------------------------------------------------

    /**
     * 星期行。字号随矮窗分档传入（11sp / 10sp），字距略放宽让单字标签撑开。
     *
     * 这里只固定"静态部分"，字号仍由调用方按布局给出——与 [ringNumber] 同一口径。
     */
    @Composable
    fun calendarWeekday(size: TextUnit): TextStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = size,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp
    )

    /**
     * 日期格里的数字。字号只由布局（圆径 / 铺满进度）决定，行高按比例走，
     * 不再写 `lineHeight = 20.sp`：系统字号 2× 时行高必须跟着长，否则行高会
     * 比日期圆还高、把数字顶出去。
     */
    @Composable
    fun calendarDayNumber(size: TextUnit, weight: FontWeight): TextStyle =
        MaterialTheme.typography.bodyLarge.copy(
            fontSize = size,
            lineHeight = size * 1.25f,
            letterSpacing = 0.sp,
            fontWeight = weight
        )

    /** 图例标签（12sp / 矮窗 11sp） */
    @Composable
    fun calendarLegendLabel(size: TextUnit): TextStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = size,
        fontWeight = FontWeight.Medium
    )

    /** 日历选中日面板的日期（24sp 粗体，面板里唯一的标题级文字） */
    @Composable
    fun calendarPanelDate(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    )

    /** 日历格里的记录摘要（整屏档："量少/量中等/量多"）。字号要给格子宽度让路，取 9sp */
    @Composable
    fun calendarCellMeta(): TextStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 9.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp
    )

    /** 周期卡右侧的"12 天"这类数值 */
    @Composable
    fun calendarMetricValue(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
        fontWeight = FontWeight.Bold
    )

    // ------------------------------------------------------------------
    // 历史记录页：页标题 / 概览大数 / 卡片日期区间 / 年份组头 / 周期长度
    //
    // 本页此前 6 处就地 `typography.x.copy(fontSize = …)`，与首页/日历的令牌层脱节。
    // 这里只固定静态部分；随机位分档的字号（矮窗）仍由调用方传入，与 [ringNumber] 同口径。
    // ------------------------------------------------------------------

    /** 页标题（单列档由顶栏大标题承担，双栏档是左栏页内标题） */
    @Composable
    fun historyPageTitle(size: TextUnit): TextStyle = MaterialTheme.typography.displaySmall.copy(
        fontSize = size,
        lineHeight = size * 1.12f,
        letterSpacing = (-0.7).sp,
        fontWeight = FontWeight.Bold
    )

    /** 概览卡的平均周期（整页最大的数字） */
    @Composable
    fun historyAverageValue(size: TextUnit): TextStyle =
        MaterialTheme.typography.displayMedium.copy(
            fontSize = size,
            lineHeight = size * 1.08f,
            letterSpacing = (-1).sp,
            fontWeight = FontWeight.Bold
        )

    /** 周期卡的日期区间（卡面主标题） */
    @Composable
    fun historyCardDateRange(size: TextUnit): TextStyle =
        MaterialTheme.typography.titleLarge.copy(
            fontSize = size,
            lineHeight = size * 1.25f,
            letterSpacing = (-0.2).sp,
            fontWeight = FontWeight.Bold
        )

    /** 年份分组头 */
    @Composable
    fun historyYearHeader(size: TextUnit): TextStyle =
        MaterialTheme.typography.headlineMedium.copy(
            fontSize = size,
            lineHeight = size * 1.16f,
            letterSpacing = (-0.4).sp,
            fontWeight = FontWeight.Bold
        )

    /** 周期卡右侧的周期长度（22sp 粗体，比日期区间高半档，不与卡面标题抢层级） */
    @Composable
    fun historyMetricValue(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.Bold
    )

    // ------------------------------------------------------------------
    // 历史列表行（M3 list 文本档）
    //
    // 列表行按 M3 list 的 label / supporting / trailing text 三档取字：
    // 行高 72dp（双行），不再用 18–22sp 的"卡片标题"字号，保证列表是"行"而不是迷你卡。
    // ------------------------------------------------------------------

    /** 列表行主标签（M3 label text 档：16sp） */
    @Composable
    fun historyRowLabel(): TextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    )

    /** 列表行 supporting text（M3 supporting text 档：14sp） */
    @Composable
    fun historyRowSupporting(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    /** 列表行 trailing text（M3 trailing text 档：16sp，补足信息强度） */
    @Composable
    fun historyRowTrailing(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    )

    // ------------------------------------------------------------------
    // 设置页：列表行 / 概览卡 / 滑杆数值
    //
    // 设置页此前是唯一没接本令牌层的页面（12 处 `copy(fontSize = …)` 散在根页、
    // 组件库与子页三处）。这里只收静态部分；概览卡数字的字号随布局分档传入，
    // 与 [ringNumber] / [statValue] 同一口径。
    // ------------------------------------------------------------------

    /** 设置列表行标题（16sp Medium，行高 22） */
    @Composable
    fun settingsRowTitle(): TextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium
    )

    /** 设置列表行说明（14sp，行高 18，比正文紧一点） */
    @Composable
    fun settingsRowSupporting(): TextStyle = MaterialTheme.typography.bodySmall.copy(
        lineHeight = 18.sp
    )

    /** 滑杆行右侧的当前值（16sp SemiBold） */
    @Composable
    fun settingsSliderValue(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.SemiBold
    )

    /** 概览卡的周期数字：字号随卡宽分档（竖屏 40sp / 矮窗 32sp） */
    @Composable
    fun settingsHeroValue(size: TextUnit): TextStyle =
        MaterialTheme.typography.displaySmall.copy(
            fontSize = size,
            lineHeight = size * 1.1f,
            letterSpacing = 0.sp
        )

    /** 概览卡数字后的单位（天 / d） */
    @Composable
    fun settingsHeroUnit(): TextStyle = MaterialTheme.typography.labelLarge

    /** 概览卡三个数字下的标签 */
    @Composable
    fun settingsHeroLabel(): TextStyle = MaterialTheme.typography.labelMedium

    // ------------------------------------------------------------------
    // 首启流程：引导页 / 初始设置
    //
    // 这两页此前直接 `MaterialTheme.typography.*`，CTA 还就地
    // `titleMedium.copy(fontWeight = …, fontSize = 16.sp)`（与 token 等价但绕过令牌层）。
    // 这里只收静态部分；Hero 日期/空态仍按 compact 分档传入，与 ringNumber 同口径。
    // ------------------------------------------------------------------

    /** 引导页大标题（displaySmall 40sp 粗体） */
    @Composable
    fun onboardingTitle(): TextStyle = MaterialTheme.typography.displaySmall

    /** 引导页说明（bodyLarge 18sp） */
    @Composable
    fun onboardingBody(): TextStyle = MaterialTheme.typography.bodyLarge

    /** 首启流程主 CTA 文字（titleMedium 16sp SemiBold，M3 按钮默认档） */
    @Composable
    fun flowCta(): TextStyle = MaterialTheme.typography.titleMedium

    /** 初始设置页标题 */
    @Composable
    fun setupPageTitle(): TextStyle = MaterialTheme.typography.displaySmall

    /** 初始设置页副标题 */
    @Composable
    fun setupPageSubtitle(): TextStyle = MaterialTheme.typography.bodyLarge

    /** 初始设置 Hero 的眉心标签（titleSmall 14sp） */
    @Composable
    fun setupHeroKicker(): TextStyle = MaterialTheme.typography.titleSmall

    /** 初始设置 Hero 的日期：矮窗降一档（headlineLarge 32sp / headlineMedium 28sp） */
    @Composable
    fun setupHeroDate(compact: Boolean): TextStyle =
        if (compact) {
            MaterialTheme.typography.headlineMedium
        } else {
            MaterialTheme.typography.headlineLarge
        }

    /** 初始设置 Hero 空态主文案：矮窗降一档（headlineSmall 24sp / titleLarge 20sp） */
    @Composable
    fun setupHeroEmpty(compact: Boolean): TextStyle =
        if (compact) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.headlineSmall
        }

    /** 初始设置 Hero 有日期时的注脚 */
    @Composable
    fun setupHeroNote(): TextStyle = MaterialTheme.typography.bodyMedium

    /** 初始设置页脚说明（可选说明 / Hero 空态注脚） */
    @Composable
    fun setupFootnote(): TextStyle = MaterialTheme.typography.bodySmall
}
