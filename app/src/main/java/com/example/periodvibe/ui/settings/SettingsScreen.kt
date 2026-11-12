package com.example.periodvibe.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.utils.AppUtils
import com.example.periodvibe.ui.glass.AppleSegmentedBlock
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.settings.components.AboutDialog
import com.example.periodvibe.ui.settings.components.AppleGroup
import com.example.periodvibe.ui.settings.components.AppleGroupFootnote
import com.example.periodvibe.ui.settings.components.AppleNavRow
import com.example.periodvibe.ui.settings.components.AppleRowDivider
import com.example.periodvibe.ui.settings.components.AppleSegmentedRow
import com.example.periodvibe.ui.settings.components.AppleSettingsNav
import com.example.periodvibe.ui.settings.components.AppleStaticRow
import com.example.periodvibe.ui.settings.components.LocalSettingsListDetailPane
import com.example.periodvibe.ui.settings.components.LocalSettingsMetrics
import com.example.periodvibe.ui.settings.components.sysBlue
import com.example.periodvibe.ui.settings.components.sysGreen
import com.example.periodvibe.ui.settings.components.sysIndigo
import com.example.periodvibe.ui.settings.components.sysPurple
import com.example.periodvibe.ui.settings.components.sysRed
import com.example.periodvibe.ui.settings.components.sysTeal
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.components.iosLargeTitleCollapse
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.example.periodvibe.ui.glass.FrostedTopBar

// ============================================================================
// 设置主页（design-preview/settings-adaptive-preview.html）：iOS 分组列表——
// 大标题滚动收进悬浮导航，四组白卡分组（周期 / 个性化 / 数据与隐私 / 关于），
// 行 = 30dp 系统色图标瓷贴 + 标签 + chevron，组内发丝分隔，底部隐私承诺脚注。
// "关于"是原独立子页整块并进来的（版本行 + 应用介绍 + 能力清单脚注），不再是二级页。
// 横屏/大屏：根页双列（左 = 大标题+前两组 / 右 = 后两组+脚注），横屏一屏放尽、
// 平板限宽 760 居中 + 顶部留白光学居中；度量由 SettingsMetrics 四档提供。
// ============================================================================

@Composable
fun SettingsScreen(
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    // 关于已并进本页（独立子页已撤）：只剩"版本行连点 10 次"这个隐藏入口要去开发者选项
    onNavigateToDeveloperOptions: () -> Unit,
    // 设置已从底栏移除、改为从首页/日历 3 点菜单压栈进入的子页面：
    // 传入返回回调即在顶栏左侧出玻璃返回钮（宽屏 list/detail 的列表栏里自动隐藏）
    onNavigateBack: (() -> Unit)? = null,
    // edge-to-edge：Scaffold insets 交给滚动体 padding，不在外层裁剪视口
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        is SettingsUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                BloomLoadingIndicator()
            }
        }
        is SettingsUiState.Success -> {
            SettingsContent(
                onNavigateToCycleParameters = onNavigateToCycleParameters,
                onNavigateToReminders = onNavigateToReminders,
                onNavigateToPrivacy = onNavigateToPrivacy,
                onNavigateToDataManagement = onNavigateToDataManagement,
                onNavigateToDeveloperOptions = onNavigateToDeveloperOptions,
                onNavigateBack = onNavigateBack,
                glassEffect = (state as SettingsUiState.Success).glassEffect,
                onGlassEffectChange = viewModel::setGlassEffect,
                contentPadding = contentPadding,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
private fun SettingsContent(
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    onNavigateToDeveloperOptions: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    glassEffect: Settings.GlassEffect = Settings.GlassEffect.REGULAR,
    onGlassEffectChange: (Settings.GlassEffect) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val title = stringResource(R.string.set_title)
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()
    // 悬浮顶栏渐显驱动 + iOS 橡皮筋过滚（共享组件）
    val rubberBand = rememberIosRubberBand(scrollState)
    // 顶栏进度模糊的采样源：本页滚动体（见下方内容列与玻璃返回钮的共用 state）
    val hazeState = rememberHazeState()

    // ---- 关于（原独立子页，现并进本页末尾）----
    val context = LocalContext.current
    val versionName = remember { AppUtils.getVersionName(context) }
    // "应用介绍"弹窗（关于卡：图标 / 版本 / 简介 / 能力清单）
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    // 版本行的隐藏入口：8 秒内连点 10 次进开发者选项（原彩蛋，位置随关于行一起搬到根页）
    var versionClickCount by remember { mutableIntStateOf(0) }
    var versionFirstClickAt by remember { mutableLongStateOf(0L) }

    // 大标题滚动收起（预览 large-title-wrap：视差上移 + 渐隐，不缩放）；
    // 宽屏根页大标题移入左列常驻，不参与滚动收缩（同 StatisticsScreen 处理）。
    // 公式在共享 iosLargeTitleCollapse 内（含底部过滚跟手），此处不再自持 px 换算

    BoxWithConstraints(
        // **横向挖孔不在这里消费**：这个 Box 里还装着顶栏材质（AppleSettingsNav 的模糊带）。
        // 在外层消费会把顶栏一起推内缩，侧边留下一道没糊的缝；挖孔让位下放到内容列
        // （见下方 Column），顶栏模糊照旧通栏，按钮/标题由 FrostedTopBar 自己让开。
        modifier = modifier.fillMaxSize()
    ) {
        // 机位形态按整窗 Material Window Size Class 取档（design-preview/settings-adaptive-preview.html）：
        // 宽 Compact → 单列分组列表；宽 Medium → 根页双列基础度量；宽 Expanded → 760 限宽居中双列；
        // 高 Compact → 双列零滚动压缩度量。Activity 走系统默认销毁重建，WSC 配置链路每次重建都新鲜
        // 例外：整窗 Expanded 时设置页走 list/detail 双栏，本页即左侧列表栏——
        // 按面板自身宽高取档（否则 1180dp 平板的 Tablet 档度量会塞进 ~360dp 窄栏）
        val windowSizeClass = calculateWindowSizeClass(LocalContext.current as android.app.Activity)
        val listDetailPane = LocalSettingsListDetailPane.current
        val metrics = remember(windowSizeClass, listDetailPane, maxWidth, maxHeight) {
            if (listDetailPane) {
                SettingsMetrics.forPaneSize(DpSize(maxWidth, maxHeight))
            } else {
                SettingsMetrics.forWindowSizeClass(windowSizeClass)
            }
        }

        // 四组分组卡与脚注：双列分支与单列分支共用，DOM 级顺序不变（§16 Familiarity）
        val cycleGroup = @Composable {
            AppleGroup(header = stringResource(R.string.set_group_cycle)) {
                AppleNavRow(
                    label = stringResource(R.string.set_cycle_parameters),
                    icon = Icons.Default.BarChart,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateToCycleParameters
                )
                AppleRowDivider(insetStart = metrics.tileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_reminders),
                    icon = Icons.Default.Notifications,
                    iconTint = sysRed(),
                    onClick = onNavigateToReminders
                )
            }
        }
        val appearanceGroup = @Composable {
            AppleGroup(header = stringResource(R.string.set_group_appearance)) {
                AppleSegmentedRow(
                    label = stringResource(R.string.set_glass_effect),
                    // 横屏双列那档是"一屏放尽零滚动"：左列再挂两行副标题会把卡片顶到底栏下面，
                    // 只留标签 + 分段（分段本身已经说明了档位）
                    description = if (metrics.rootTwoColumn) {
                        null
                    } else {
                        stringResource(R.string.set_glass_effect_description)
                    },
                    options = listOf(
                        stringResource(R.string.set_glass_effect_regular),
                        stringResource(R.string.set_glass_effect_clear)
                    ),
                    selectedIndex = if (glassEffect == Settings.GlassEffect.CLEAR) 1 else 0,
                    onSelect = { index ->
                        onGlassEffectChange(
                            if (index == 1) Settings.GlassEffect.CLEAR else Settings.GlassEffect.REGULAR
                        )
                    }
                )
            }
        }
        val dataGroup = @Composable {
            AppleGroup(header = stringResource(R.string.set_group_data)) {
                AppleNavRow(
                    label = stringResource(R.string.set_privacy),
                    icon = Icons.Default.Lock,
                    iconTint = sysIndigo(),
                    onClick = onNavigateToPrivacy
                )
                AppleRowDivider(insetStart = metrics.tileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_data_management),
                    icon = Icons.Default.Folder,
                    iconTint = sysTeal(),
                    onClick = onNavigateToDataManagement
                )
            }
        }
        // 关于：原独立子页整块并进根页末尾（不再有"关于 App"二级页）——
        // 版本行（隐藏的开发者选项入口）+ 应用介绍（弹关于卡）+ 一句能力清单脚注
        val aboutGroup = @Composable {
            AppleGroup(header = stringResource(R.string.set_about)) {
                // 版本行：8 秒内连点 10 次进入开发者选项（隐藏入口，保留原彩蛋）
                AppleStaticRow(
                    label = stringResource(R.string.set_version_info),
                    value = stringResource(R.string.set_version_prefix, versionName),
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (versionFirstClickAt == 0L) {
                            versionClickCount = 1
                            versionFirstClickAt = now
                        } else if (now - versionFirstClickAt > 8000) {
                            versionClickCount = 1
                            versionFirstClickAt = now
                        } else {
                            versionClickCount++
                        }
                        if (versionClickCount >= 10) {
                            versionClickCount = 1
                            versionFirstClickAt = now
                            onNavigateToDeveloperOptions()
                        }
                    }
                )
                AppleRowDivider(insetStart = metrics.tileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_app_intro),
                    icon = Icons.Default.Info,
                    iconTint = sysIndigo(),
                    onClick = { showAboutDialog = true }
                )
            }
        }
        val aboutFootnote = @Composable {
            // 一句话简介 + 能力清单（预览 about.foot）：与关于卡同一份文案，
            // 卡里能看到每项的一句话说明，这里只留在页面上的一行摘要
            AppleGroupFootnote(
                icon = Icons.Default.Info,
                iconTint = sysIndigo(),
                text = stringResource(R.string.set_about_description) + " · " +
                    stringResource(R.string.set_feature_cycle_prediction) + " / " +
                    stringResource(R.string.set_feature_smart_reminders) + " / " +
                    stringResource(R.string.set_feature_privacy) + " / " +
                    stringResource(R.string.set_feature_data_export)
            )
        }
        val privacyFootnote = @Composable {
            // 隐私承诺脚注（预览 .gfoot：盾牌 + 弱文本）
            AppleGroupFootnote(
                icon = Icons.Default.Shield,
                iconTint = sysGreen(),
                text = stringResource(R.string.set_local_data_privacy)
            )
        }
        // iOS 大标题 + 副标题（预览 .large-title 34px/700 负字距）
        val largeTitle = @Composable {
            Column(
                modifier = Modifier
                    .padding(start = 4.dp, bottom = 18.dp)
                    .then(
                        // 宽屏左列大标题常驻（largeTitleShrinksOnScroll=false）时直接裸放；
                        // 收缩公式共享：iosLargeTitleCollapse
                        if (metrics.largeTitleShrinksOnScroll) {
                            Modifier.iosLargeTitleCollapse(scrollState)
                        } else Modifier
                    )
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = metrics.largeTitleSize,
                        lineHeight = metrics.largeTitleSize * 1.09f,
                        letterSpacing = (-0.75).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.set_large_sub),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = metrics.largeSubSize,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        CompositionLocalProvider(LocalSettingsMetrics provides metrics) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = metrics.rootMaxWidth)
                    // 撑满视口：内容下方的空白区也属于滚动体，任意位置拖拽都有橡皮筋
                    .fillMaxSize()
                    // 顶栏进度模糊采样源：源节点自带实心底色，保证静止（内容未滚到）时采样层不透明
                    .hazeSource(hazeState)
                    .background(MaterialTheme.colorScheme.surface)
                    .iosRubberBandSource(rubberBand)
                    .verticalScroll(scrollState)
                    // 内容让开横向挖孔（顶栏材质不受影响）
                    .horizontalCutoutInsets()
                    .padding(
                        start = metrics.rootHPadding,
                        // edge-to-edge：顶 inset 让位悬浮导航（46dp 导航带），底 inset 随内容滚动
                        top = metrics.rootTopPadding(topInset),
                        end = metrics.rootHPadding,
                        bottom = metrics.rootBottomPadding(bottomInset)
                    )
            ) {
                if (metrics.rootTwoColumn) {
                    // 矮高度横屏根页双列：左 = 大标题 + 周期 / 右 = 数据与隐私 + 通用 + 脚注，
                    // 一屏放尽零滚动。Wide/Tablet 走单列限宽 640 居中（见 rootMaxWidth）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(metrics.columnGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            largeTitle()
                            cycleGroup()
                            appearanceGroup()
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = metrics.columnBTopPad)
                        ) {
                            dataGroup()
                            aboutGroup()
                            aboutFootnote()
                            privacyFootnote()
                        }
                    }
                } else {
                    // 竖屏：单列瀑布流（现状不变）
                    largeTitle()
                    cycleGroup()
                    appearanceGroup()
                    dataGroup()
                    aboutGroup()
                    aboutFootnote()
                    privacyFootnote()
                }
            }
        }

        // 悬浮导航层：不透明纯色材质与标题随滚动渐显（顶部级 tab 根页无返回钮，
        // 从首页/日历 3 点菜单压栈进来时出玻璃返回钮）；
        // 宽屏材质通栏铺满内容区（预览 html.wide .nav），竖屏维持 640 限宽
        AppleSettingsNav(
            scrollY = scrollState.value,
            topInset = topInset,
            title = title,
            hazeState = hazeState,
            rubberBand = rubberBand,
            // 双栏的列表栏里不出返回钮（与设置子页同一约定：返回语义交给详情栏与系统返回）
            onBack = if (LocalSettingsListDetailPane.current) null else onNavigateBack,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(
                    if (metrics.isWide) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier.widthIn(max = 640.dp)
                    }
                )
        )
    }

    // 关于卡（"应用介绍"行触发）：内容是独立窗口，文案在窗口外解析后再传入（见 AboutDialog）
    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}


@Preview(showBackground = true, name = "设置主页")
@Composable
private fun SettingsScreenPreview() {
    PeriodVibeTheme {
        SettingsContent(
            onNavigateToCycleParameters = { },
            onNavigateToReminders = { },
            onNavigateToPrivacy = { },
            onNavigateToDataManagement = { },
            onNavigateToDeveloperOptions = { }
        )
    }
}

@Preview(showBackground = true, name = "设置主页 - 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun SettingsScreenLandscapePreview() {
    PeriodVibeTheme {
        SettingsContent(
            onNavigateToCycleParameters = { },
            onNavigateToReminders = { },
            onNavigateToPrivacy = { },
            onNavigateToDataManagement = { },
            onNavigateToDeveloperOptions = { }
        )
    }
}

@Preview(showBackground = true, name = "设置主页 - 平板", widthDp = 1180, heightDp = 820)
@Composable
private fun SettingsScreenTabletPreview() {
    PeriodVibeTheme {
        SettingsContent(
            onNavigateToCycleParameters = { },
            onNavigateToReminders = { },
            onNavigateToPrivacy = { },
            onNavigateToDataManagement = { },
            onNavigateToDeveloperOptions = { }
        )
    }
}

@Preview(showBackground = true, name = "设置主页 - 平板暗色", widthDp = 1180, heightDp = 820, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenTabletDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        SettingsContent(
            onNavigateToCycleParameters = { },
            onNavigateToReminders = { },
            onNavigateToPrivacy = { },
            onNavigateToDataManagement = { },
            onNavigateToDeveloperOptions = { }
        )
    }
}

/**
 * list/detail 双栏的列表栏（整窗 Expanded 分栏时本页被约束为 ~360dp 宽）：
 * 面板取档（SettingsMetrics.forPaneSize）下度量落 Portrait 档，验证窄栏内行/组不溢出。
 */
@Preview(showBackground = true, name = "设置主页 - 双栏列表栏", widthDp = 360, heightDp = 820)
@Composable
private fun SettingsScreenListPanePreview() {
    PeriodVibeTheme {
        CompositionLocalProvider(LocalSettingsListDetailPane provides true) {
            SettingsContent(
                onNavigateToCycleParameters = { },
                onNavigateToReminders = { },
                onNavigateToPrivacy = { },
                onNavigateToDataManagement = { },
                onNavigateToDeveloperOptions = { }
            )
        }
    }
}
