/**
 * # 玻璃组件库（`ui/glass`）
 *
 * 这里放的是**全站玻璃物件的唯一实现**：材质、边光、投影、按压反馈都在组件内部，
 * 页面只需要声明"是什么、点了做什么"，不必再碰 `GlassStyle` / `GlassPaneStyle` /
 * `LiquidGlassRim` / `elasticPress` 这些底层件。
 *
 * ## 一行就能用
 *
 * ```kotlin
 * // 玻璃按钮（浅片 + 墨字，按压自带弹性胀缩）
 * GlassButton(onClick = { save() }) { Text("保存") }
 *
 * // 实底主色按钮
 * GlassButton(variant = GlassButtonVariant.Filled, onClick = { ... }) { Text("开始") }
 *
 * // 纯图标圆钮 / 图标 + 文字
 * GlassIconButton(icon = Icons.Rounded.Close, contentDescription = "关闭", onClick = { ... })
 * GlassTextButton(icon = Icons.Rounded.Add, text = "新建", onClick = { ... })
 *
 * // 相邻动作合成一枚玻璃胶囊（单个 = 圆钮，多个 = 胶囊，自动做）
 * GlassActionGroup(actions = listOf(GlassAction(icon, "上个月", onPrev), GlassAction(icon, "下个月", onNext)))
 *
 * // 玻璃底部抽屉（形态度量默认取 LocalAppFormFactorMetrics，无需传）
 * AdaptiveSheet(onDismissRequest = { open = false }) { scope ->
 *     SheetHeader(title = "编辑", closeContentDescription = "取消", onClose = { ... })
 *     // 内容
 * }
 *
 * // 玻璃滑杆（刻度吸附 / 速度投射 / 按压形变都在内部）
 * GlassSlider(value = days, valueRange = 21..35, onValueChange = { days = it })
 *
 * // 玻璃开关（开/关轨道色由调用方给，默认走主题主色；滑动/胀起/收边全在内部）
 * GlassSwitch(checked = on, onCheckedChange = { on = it }, trackColorOn = Color(0xFF34C759))
 *
 * // 玻璃步进器（− 数值 +；淡色底 + 边光，按下缩到 0.92）
 * GlassStepper(value = days, range = 21..35, valueText = "$days 天", onValueChange = { days = it })
 *
 * // 玻璃 tab 栏（底部图标档 / 顶部分段档）
 * GlassTabBar(items = tabs, selectedIndex = index, onSelect = { index = it })
 * GlassSegmentedTabBar(items = listOf("首页", "日历"), selectedIndex = index, onSelect = { index = it })
 *
 * // 全站那条带透镜/光晕的底栏与宽屏顶栏（业务壳只做导航映射）
 * GlassDock(items, selectedIndex, onSelect, hazeState)
 * GlassTopTabBar(items = listOf("首页", "日历", "设置"), selectedIndex, onSelect, hazeState)
 *
 * // 玻璃警示框（内容槽 + 双动作）
 * IosConfirmAlert(title, message, confirmText, cancelText, onConfirm, onDismiss)
 * ```
 *
 * ## 分层
 *
 * | 层 | 文件 | 说明 |
 * |---|---|---|
 * | 材质 | `LiquidGlassShader.kt` / `LiquidGlassPane.kt` / `LiquidGlassRim.kt` | AGSL 液态玻璃 + haze 近似两条路，边光与 outside-only 投影 |
 * | 表面 | `GlassAppearance.kt` / `PageHaze.kt` / `FrostedTopBar.kt`（`hazeGlassButton`） | 把"Haze + 材质 + 边 + 降级"收成一个 `Modifier` |
 * | 交互 | `ElasticPress.kt` / `PressFeedback.kt` | FlClash 的按压物理（膨胀 / 跟手 / 回弹）与缩放档 |
 * | 组件 | `GlassButton.kt` / `GlassTabBar.kt` / `GlassDock.kt` / `GlassTopTabBar.kt` / `GlassSlider.kt` / `GlassSwitch.kt` / `GlassStepper.kt` / `AdaptiveSheet.kt` / `IosAlert.kt` / `IosFormSheet.kt` / `IosSegmented.kt` | 直接用这一层 |
 *
 * ## 约定
 *
 * - **深浅色、玻璃档位（普通 / 通透）自动跟随**：读 `LocalGlassTier` 与主题，不需要调用方判断；
 * - **拿不到页面采样源时自动降级**（应用锁这类整屏流程）：落回实底 + 同一圈边，几何不变；
 * - **投影只落在形状外**（`liquidGlassShadow` / `glassShadowLayer`）：玻璃半透，体内那半会被采进材质；
 * - **按钮不投外影**（FlClash 规则），浮起件（抽屉 / 警示框 / 抬起透镜）才有影；
 * - **小控件（< 32dp）不套整片磨砂**：开关旋钮、步进圆片这类尺寸上整片玻璃会淡到看不见，
 *   统一用"淡色底 + 边光"（`GlassSwitch` / `GlassStepper` 即此档），既读得出又能按。
 *
 * 带业务的壳（`ui/home` 的 `PeriodBottomNavigation` / `PeriodTopTabBar`）只剩"导航项 → 纯视觉项"
 * 的映射：换导航图、加 tab、改文案只动业务壳，玻璃与动画一行都不用碰。
 */
package com.example.periodvibe.ui.glass

/**
 * 组件库的说明锚点。
 *
 * 这个 object 本身不承载逻辑，存在的理由是：上面那段包说明需要**一个文件内的声明**
 * 作为落点——KSP2（2.3.x）在只有 `package` 行、没有任何声明的 Kotlin 文件上会给
 * `KSFile.getFilePath` 抛 `KaInvalidLifetimeOwnerAccessException`（Hilt 关联生成文件时
 * 必现，整包 `:app:kspDebugKotlin` 直接失败）。加一个空 object 即可绕开。
 */
object GlassKit
