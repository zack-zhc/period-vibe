---
name: Aura Flow
colors:
  # Material 3 tone 板（tone = CIELAB L*），种子色 = 品牌粉 #FF2D55
  # 权威表：docs/色彩体系-M3令牌表.md ｜ 实现：ui/theme/Color.kt
  primary: '#BD0437'
  on-primary: '#FFFFFF'
  primary-container: '#FFDAD9'
  on-primary-container: '#400109'
  secondary: '#8A4D4E'
  on-secondary: '#FFFFFF'
  secondary-container: '#FEDAD9'
  on-secondary-container: '#3C060C'
  tertiary: '#6B5E1C'
  on-tertiary: '#FFFFFF'
  tertiary-container: '#F7E29A'
  on-tertiary-container: '#211B00'
  error: '#AA342B'
  on-error: '#FFFFFF'
  error-container: '#FEDBD4'
  on-error-container: '#390B00'
  background: '#F4ECEC'
  on-background: '#201A1A'
  surface: '#F4ECEC'
  on-surface: '#201A1A'
  surface-dim: '#DED5D5'
  surface-bright: '#FFFFFF'
  surface-container-lowest: '#FFFFFF'
  surface-container-low: '#FFFBFB'
  surface-container: '#E9E1E0'
  surface-container-high: '#E0D8D8'
  surface-container-highest: '#D8D0CF'
  on-surface-variant: '#514443'
  outline: '#827473'
  outline-variant: '#D3C3C2'
  inverse-surface: '#352F2F'
  inverse-on-surface: '#F7EFEF'
  inverse-primary: '#FFB3B3'
  # 周期阶段（自定角色，独立色相族）
  phase-menstrual: '#BA0F46'
  phase-follicular: '#096877'
  phase-ovulatory: '#774F89'
  phase-luteal: '#455B9D'
  phase-predicted: '#FEB3B9'
typography:
  headline-lg:
    fontFamily: Quicksand
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-lg-mobile:
    fontFamily: Quicksand
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 36px
    letterSpacing: -0.02em
  headline-md:
    fontFamily: Quicksand
    fontSize: 24px
    fontWeight: '700'
    lineHeight: 32px
  body-md:
    fontFamily: Quicksand
    fontSize: 16px
    fontWeight: '500'
    lineHeight: 24px
  body-sm:
    fontFamily: Quicksand
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  label-btn:
    fontFamily: Quicksand
    fontSize: 12px
    fontWeight: '700'
    lineHeight: 16px
rounded:
  sm: 0.5rem
  DEFAULT: 1rem
  md: 1.5rem
  lg: 2rem
  xl: 3rem
  full: 9999px
spacing:
  margin-standard: 20px
  margin-compact: 16px
  gutter: 16px
  stack-sm: 8px
  stack-md: 16px
  stack-lg: 24px
---

# Aura Flow 设计规范 (Design System)

这是 **Period Vibe** 的核心视觉规范，定义了颜色、文字及布局规则。

> **色彩部分已迁到 Material 3 tone 板**（2026-11）。本文件只保留决策摘要，
> 每个角色的完整色值、tone、对比度复核见 [docs/色彩体系-M3令牌表.md](docs/色彩体系-M3令牌表.md)，
> 代码实现见 [Color.kt](app/src/main/java/com/example/periodvibe/ui/theme/Color.kt)。
> 三处若不一致，以 `Color.kt` 为准并回来修文档。

---

## 🎨 颜色系统 (Colors)

### 生成方式

色板由**一个种子色**（品牌粉 `#FF2D55`）生成：每个色相族固定色相与彩度，角色只选 tone（tone = CIELAB L\*，与 M3 的 HCT 同一定义）。这是 Material 3 的做法，因此换品牌色只需换种子，不必逐角色手调。

### 品牌核心 (Brand)

- **Primary `#BD0437`（tone 40）**：CTA 按钮、选中态、关键强调。白字压在上面 6.5:1。
- **On-Primary `#FFFFFF`**：主色容器上的文字/图标。
- **Primary-Container `#FFDAD9` / On-Primary-Container `#400109`**：淡色强调底（选中胶囊、提示条）。

> 不要用 `primary` 当正文色堆大面积文字；需要「淡一点的主色」时用 `primaryContainer`，
> 不要用 `primary.copy(alpha = 0.1f)`。

### 表面层级 (Surface Containers)

页面与容器的层级**只能靠明度**表达（本设计不用描边、几乎不用阴影），顺序固定：

```
surfaceContainerLowest(白) ≥ surfaceContainerLow(卡面) > surface(页面) > surfaceContainer(凹槽/轨道) > surfaceContainerHigh(浮层) > surfaceContainerHighest(最深)
```

- **Surface `#F4ECEC`**：页面底。
- **Surface-Container-Low `#FFFBFB`**：卡片、列表分组。
- **Surface-Container `#E9E1E0`**：一级导航（底栏 / 导航轨）——M3 导航栏的默认容器语义，比页面深一档。
- **Surface-Container-High `#E0D8D8`**：对话框、菜单、键盘等浮层。
- **Surface-Container-Highest `#D8D0CF`**：进度条轨道、chips 底。

> 浅色下卡面(99) 高于页面(94) 是有意偏离 M3 基线的：基线里 `Low` 在 `surface` 之下、层级靠投影补，
> 本设计无描边无投影，只能靠明度。深色侧则严格按 M3 阶梯（Lowest 4 < surface 6 < Low 12）。

### 文字与描边 (Text & Outline)

- **On-Surface `#201A1A`（tone 10）**：正文。
- **On-Surface-Variant `#514443`（tone 30）**：次级正文、说明、图表刻度。**不透明**，9:1，可直接当正文用。
- **Outline `#827473`（tone 50）**：功能描边——输入框边界、未选中开关/勾选、描边按钮。≥3:1。
- **Outline-Variant `#D3C3C2`（tone 80）**：装饰分隔线。

> `outline` 与 `outlineVariant` **不可互换、不可同值**。把装饰色灌进功能描边会让开关和输入框「消失」。
>
> 例外：**彩色容器（`*-Container`）上的描边不能用 `outline`** —— 它是按 `surface` 定的，
> 压到深色 tone-30 容器上只有 2.93:1。那种场景用 `onSurfaceVariant` 或该容器的 `on*Container`。

### 🌸 周期阶段色彩 (Cycle Phases)

四个阶段各自独立成族（不再借用 primary/secondary/tertiary/error 的角色值）：

- **Phase-Menstrual `#BA0F46`**：经期（品牌红 −7°，tone 40）。淡底 `#FEDADC`。
- **Phase-Follicular `#096877`**：卵泡期（青，tone 40）。淡底 `#A7EEFE`。
- **Phase-Ovulatory `#774F89`**：排卵期/易孕期（紫，tone 40）。淡底 `#F4D9FE`。
- **Phase-Luteal `#455B9D`**：黄体期（蓝，tone 40）。淡底 `#DDE1FF`。
- **Phase-Predicted `#FEB3B9`**：预测经期（同族 tone 80），与已记录经期靠明度区分。

深色主题对应 tone 80 的强调色与 tone 30 的淡底，`on*` 全部成对提供。
「周日」这类强调**不再借用 error 红**，改用品牌 `primary`。

### 分类色（图表 / 情绪 / 状态）

统计页的图表序列与情绪分布使用一组自定角色，一律 tone 40 / 80，只做图形填充、不承载正文：
`sysGreen #2C6B36`、`sysIndigo #5F5697`、`sysOrange #8B5004`，
情绪五档 `moodHappy #735C06`（芥末金）、`moodCalm #2A6A40`、`moodIrritable #974816`、
`moodAnxious #824B7C`、`moodSad #00629D`。

### 硬性规则

1. 屏幕代码里不写 `Color(0x...)`。插画要用的固定色也先在 `Color.kt` 登记成令牌再引用
   （目前只有相位花的暖色花心 `BloomCore*` 属于这一类）；引导页插画的其余用色全部由主题角色派生。
2. 不给方案角色叠透明度来「调淡」——淡色底用 `*-Container` 角色；`on*` 角色也必须保持不透明
   （深色下 `onPrimaryContainer` 叠 72% 会把 7.2:1 压到 4.28:1）。
3. `error` 只用于错误与破坏性语义，不得借用给其他含义。
4. 新增角色必须同时给出浅/深两档和成对的 `on*`，并在令牌表里登记 tone 与实测对比度。
5. 禁用态的 `onSurface` 12% / 38% 是 M3 自身规定，不要「修正」成容器角色。

---

## ✍️ 字体规范 (Typography)

- **字体族**: `Quicksand`, sans-serif (以圆润、亲和感为核心)
- **Headline (标题)**:
  - 大标题 (L): 32px, Bold, Tracking -0.02em
  - 中标题 (M): 24px, Bold
- **Body (正文)**:
  - 标准 (M): 16px, Medium
  - 辅助 (S): 14px, Regular
- **Label (标签)**:
  - 按钮/小标签: 12px, Bold, All Caps (Optional)

---

## 📐 布局与圆角 (Layout & Shape)

- **圆角 (Roundness)**: `Round Full` (极简圆润风格)，所有卡片、按钮均采用大圆角。
- **容器间距 (Container Padding)**: `16px` 或 `20px`。
- **阴影 (Shadows)**: 几乎不使用硬阴影，通过 **色阶对比 (Color Elevation)** 来区分层级。

---

## 🌙 深色模式 (Dark Mode)

同一套角色，映射到深色 tone，**不另起一套色板**：

- `surface` / `background` = tone 6 `#181212`（不再用纯黑）
- `surfaceContainerLow` = tone 12 `#241E1E`（卡面），`surfaceContainerHigh` = tone 19 `#332D2D`（浮层）
- `onSurface` = tone 90 `#E9E1E0`，`onSurfaceVariant` = tone 80 `#D3C3C2`
- `primary` = tone 80 `#FFB3B3`，配 `onPrimary` tone 20 `#67021A`
- 阶段色 = 各族的 tone 80（`#FEB3B9` / `#73D4E9` / `#E4B6F7` / `#B9C3FE`），淡底为 tone 30

深色下卡面(12) 与页面(6) 的比值 1.13:1，与浅色侧一致。
