# Bloom · Period Vibe

本地优先的经期记录 App：记录经期与每日状态，预测下次经期与易孕窗口，数据只保存在本机。
界面使用 Jetpack Compose + Material 3 Expressive，中文 / 英文双语，支持手机竖屏、横屏、折叠屏与平板。

## 功能

- 首页：相位环、今日概览、一周柱状图、快速记录
- 日历：整页月历，支持补记、调整起止日、结束经期
- 历史：经期列表与详情，滑动删除、自动选中最近一条
- 统计：周期长度趋势、规律性评估、情绪与症状分布
- 设置：周期参数、提醒、主题（含动态取色）、语言、应用锁、导入导出、开发者选项
- 通知与桌面小组件：经期开始 / 结束 / 排卵 / 每日记录提醒，隐私模式可隐藏内容

## 技术栈

| 项 | 版本 / 说明 |
|---|---|
| 语言 | Kotlin 2.3.10 |
| UI | Jetpack Compose、Material 3 `1.5.0-alpha18`（Expressive）、Material 3 Adaptive |
| 导航 | Navigation 3（类型安全目的地 + list-detail Scene） |
| 状态 / 依赖注入 | ViewModel + StateFlow、Hilt |
| 数据 | Room（三张表：cycles / daily_records / settings） |
| 其他 | Glance 桌面组件、AndroidX Security / Biometric、Gson、Baseline Profile |
| 构建 | AGP 9.4.0、Gradle 9.6.1、KSP、JDK 21 |
| 系统 | minSdk 31、targetSdk / compileSdk 36 |

## 目录结构

```
app/src/main/java/com/example/periodvibe/
├── data/          Room 实体、DAO、Mapper、Repository、导入导出
├── domain/        领域模型、预测引擎、UseCase
├── ui/            Compose 页面、通用组件、主题、小组件
├── navigation/    Navigation 3 目的地、顶层回退栈、页面转场
├── di/            Hilt 模块
└── utils/         通知 / 闹钟调度、日期格式、应用锁守卫
app/src/test/      JVM 单元测试
app/src/androidTest/  Compose UI 测试（Hilt + 内存 Room）
```

更细的分层与数据流见 [架构文档](docs/architecture.md)。

## 构建与验证

```bash
# 编译（日常改代码后必跑，增量约 5~20 秒）
./gradlew :app:compileDebugKotlin --console=plain

# 单元测试（涉及导航 / 状态 / 数据逻辑时）
./gradlew :app:testDebugUnitTest --console=plain

# 打包（仅发布 / 装机验证时，耗时）
./gradlew :app:assembleDebug

# Compose UI 测试（需要模拟器 / 真机；会卸载 App 并清空数据）
./gradlew :app:connectedDebugAndroidTest --console=plain
```

看 UI 效果优先用 Android Studio 的 Compose Preview / Live Edit，不为看效果跑 `assembleDebug`。

## 文档

| 文档 | 内容 |
|---|---|
| [UI 规范](docs/ui-guide.md) | 设计语言、色彩 / 字体 / 形状 / 间距、动效、自适应布局、组件、无障碍、文案 |
| [架构文档](docs/architecture.md) | 分层与数据流、数据模型、预测算法、导航、后台任务、导入导出、安全、测试架构 |
| [代码规范](docs/code-guide.md) | 命名与组织、Compose 规则、状态约定、注释规范、测试、构建、版本号、评审清单 |

写代码前先看代码规范；改 UI 前看 UI 规范。

## 约定

- **代码里默认不写注释**：代码应自解释，设计决策、约定与易踩的坑写进 `docs/`。详见[注释规范](docs/code-guide.md#注释规范)。
- 版本号采用 `MAJOR.MINOR.PATCH`，只在用户明确要求时更新，`versionCode` 单调递增。
- 提交信息使用 `type(scope): 中文摘要`，例如 `refactor(ui): 历史列表行模型预计算`。
- 数据只存本机，不设账号、不上传云端。
