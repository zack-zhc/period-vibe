---
name: Aura Flow
colors:
  surface: '#FFF8F7'
  surface-dim: '#EDD5D3'
  surface-bright: '#fff8f7'
  surface-container-lowest: '#FFFFFF'
  surface-container-low: '#FFF0EF'
  surface-container: '#FFE9E7'
  surface-container-high: '#fbe3e1'
  surface-container-highest: '#f5dddb'
  on-surface: '#2C1514'
  on-surface-variant: '#534342'
  inverse-surface: '#3b2d2c'
  inverse-on-surface: '#ffedeb'
  outline: '#857371'
  outline-variant: '#e0bfbd'
  surface-tint: '#ae2f34'
  primary: '#8d151f'
  on-primary: '#ffffff'
  primary-container: '#ae2f34'
  on-primary-container: '#ffcdca'
  inverse-primary: '#ffb3b0'
  secondary: '#825153'
  on-secondary: '#ffffff'
  secondary-container: '#ffbfc1'
  on-secondary-container: '#7b4b4d'
  tertiary: '#4f3d73'
  on-tertiary: '#ffffff'
  tertiary-container: '#68548d'
  on-tertiary-container: '#e2d0ff'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#ffdad8'
  primary-fixed-dim: '#ffb3b0'
  on-primary-fixed: '#410006'
  on-primary-fixed-variant: '#8c151f'
  secondary-fixed: '#ffdada'
  secondary-fixed-dim: '#f6b7b9'
  on-secondary-fixed: '#331013'
  on-secondary-fixed-variant: '#673a3c'
  tertiary-fixed: '#ebdcff'
  tertiary-fixed-dim: '#d3bcfc'
  on-tertiary-fixed: '#230f45'
  on-tertiary-fixed-variant: '#503d73'
  background: '#fff8f7'
  on-background: '#251818'
  surface-variant: '#f5dddb'
  phase-menstrual: '#AE2F34'
  phase-follicular: '#F4B5B7'
  phase-ovulatory: '#B39DDB'
  phase-luteal: '#90CAF9'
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

这是 **Bloom** 应用的核心视觉规范，定义了跨平台的颜色、文字及布局规则。

---

## 🎨 颜色系统 (Colors)

### 品牌核心 (Brand)
- **Primary (#AE2F34)**: 品牌主色（珊瑚红），用于 CTA 按钮、关键状态、品牌 Logo。
- **On-Primary (#FFFFFF)**: 主色上的文字或图标颜色。

### 🌸 周期阶段色彩 (Cycle Phases)
基于周期的生理与情绪特征，定义以下四个核心阶段色：
- **Phase-Menstrual (#AE2F34)**: 经期（珊瑚红）。品牌核心色，代表核心状态。
- **Phase-Follicular (#F4B5B7)**: 卵泡期（柔粉色）。代表轻盈与新生。
- **Phase-Ovulatory (#B39DDB)**: 排卵期/易孕期（薰衣草紫）。代表关键转折与活力。
- **Phase-Luteal (#90CAF9)**: 黄体期（静谧蓝）。代表平和、安静与过渡。

### 表面容器 (Surface Containers)
用于构建页面的背景与层级感。
- **Surface (#FFF8F7)**: 默认页面背景。
- **Surface Dim (#EDD5D3)**: 变暗的背景，常用于深色模式或背景叠加。
- **Surface Container Lowest (#FFFFFF)**: 最高层级容器，如浮动卡片、弹窗背景。
- **Surface Container Low (#FFF0EF)**: 次级背景，如列表项、非选中态区域。
- **Surface Container (#FFE9E7)**: 标准容器背景。

### 文字与描边 (Typography & Outline)
- **On-Surface (#2C1514)**: 主要正文颜色。
- **On-Surface Variant (#534342)**: 次次级辅助文本颜色。
- **Outline (#857371)**: 分割线与描边颜色。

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
深色模式遵循相同的令牌逻辑，但色值映射如下：
- **Surface-Dim**: #1A1111 (深炭色)
- **On-Surface**: #F0E0DF (浅粉白)
- **Primary**: 保持 #AE2F34
- **Phase-Menstrual**: #AE2F34
- **Phase-Follicular**: #D88E91 (调低明度的粉)
- **Phase-Ovulatory**: #9575CD (深薰衣草紫)
- **Phase-Luteal**: #64B5F6 (柔和蓝)
