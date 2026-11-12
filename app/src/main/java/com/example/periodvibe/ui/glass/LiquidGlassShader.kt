package com.example.periodvibe.ui.glass

import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ============================================================================
// 液态玻璃片：FlClash 的 `shaders/liquid_glass.frag` 在 Android 上的对应物
//
// FlClash 的玻璃之所以"像玻璃"，靠的是**对背后内容逐像素做光学**，而不是给一层半透明白：
//   1. 圆角矩形 SDF + 法线 → 边缘的圆形斜面把背景**折弯**（最深处在斜面里侧一个斜面上，
//      小面板的斜面按短边收缩：`bevel = min(bevel, 短边/2)`）；
//   2. 色散：红/蓝沿法线镜像方向分开，贴边最强、往内收；
//   3. 饱和度 / 亮度：玻璃把背景"提浓"一档（FlClash `regular` 是 2.08）；
//   4. 边：贴边 0.67dp 暗线（两侧 |normal.x|³ 加权）+ 上下 normal.y² 的高光
//      （1.2dp 内衰减完，1/6 摊成 4.5dp 尾巴，screen + 加光两笔）；
//   5. 按压光（`LiquidGlassGlow`）：指尖处最亮、向外散开的一片光，松手慢退
//      （FlClash `glowIn` 120ms / `glowOut` 360ms，峰值 strength = press × 0.16）；
//   6. 保字可读性（`contrast`）：取背后**整块**的平均亮度与 tint 的亮度比一比，
//      差得越多 tint 越厚（最多厚到不透明），于是深色内容上仍看得清按钮上的字。
//
// 这份 AGSL 就是上面六条的逐像素实现。背景纹理由 haze 提供：自定义 Haze effect 把
// `drawInput()` 录进一张带 padding 的图层，再把本 shader 作为 RenderEffect 贴上去——
// 于是 shader 里的 `content` 就是**按钮背后真正的画面**（已按 frost 半径模糊过）。
//
// 平台门槛：`RuntimeShader` / `RenderEffect.createRuntimeShaderEffect` 要 API 33。
// 低版本由调用方落回 haze 的 GlassStyle 近似（见 hazeGlassButton）。
// ============================================================================

/**
 * 按压时从指尖亮起的一片光（FlClash `LiquidGlassGlow`）：[center] 处最亮，
 * 按 `exp(-d²/reach²)` 散开；[wash] 是摊在整片上的那一份（FlClash 的 `glow.wash`）。
 *
 * 长度都是**玻璃片本地 px**；[reach] 由调用方按玻璃片高度算（见 [GlassPaneStyle.glow]）。
 */
@Immutable
data class GlassGlow(
    /** 光心（玻璃片本地坐标 px） */
    val center: Offset = Offset.Zero,
    /** 强度：0 = 不亮（FlClash 按下峰值 0.16） */
    val strength: Float = 0f,
    /** 退出时向外扩的那一份：reach = 玻璃片高 / √2 × (1 + spread)（FlClash 同式） */
    val spread: Float = 0f,
    /** 摊在整片上的那一份（0 = 纯指尖光，1 = 全片均匀亮） */
    val wash: Float = 0f
) {
    companion object {
        val none = GlassGlow()
    }
}

/** 玻璃片的材质参数。数值缺省 = FlClash `LiquidGlassStyle.regular`（浅色档）。 */
@Immutable
data class GlassPaneStyle(
    /** 玻璃自身的色（straight alpha）：按钮的 wash / 实底色都走它 */
    val tint: Color,
    /** 圆角：`Dp.Unspecified` = 药丸（取短边一半） */
    val cornerRadius: Dp = Dp.Unspecified,
    /** 霜化半径：FlClash `regular` 只有 2.5dp——玻璃按钮要"看得见背后" */
    val frost: Dp = 2.5.dp,
    /** 折射深度上限（FlClash `refraction` = 60dp）；shader 会再按短边收 */
    val refraction: Dp = 60.dp,
    /** 斜面宽度（FlClash `bevel` = 20dp）；同样按短边收 */
    val bevel: Dp = 20.dp,
    /** 饱和度（FlClash 浅色 2.08 / 深色 2.84；AGSL 里没有上限） */
    val saturation: Float = 2.08f,
    /** 亮度（深色档提亮用，FlClash 深色透镜是 1.33） */
    val brightness: Float = 1f,
    /** 色散分离量（dp）：0 = 不拆色（FlClash 标准档），>0 = 通透档 / 透镜 */
    val dispersion: Dp = 0.dp,
    /**
     * 背后内容里**保留清晰**的那一份（FlClash pill 的 `haze: 0.72` → 这里 0.28）：
     * 0 = 整片雾化（按钮 / 标准档），0.28 = 七成过 blur、三成保持清晰（FlClash 的底栏）。
     *
     * 实现：把"模糊版"和"清晰版"两张图按 0.28 混进 shader 的输入再上光学——
     * 与 FlClash 先在 backdrop 上混、再上光学是同一件事（tint 是线性的）。
     */
    val sharpShare: Float = 0f,
    /**
     * 保字可读性（FlClash `LiquidGlassStyle.contrast`：浅色 +0.4 / 深色 −0.4）：
     * 正数 = 背后比 tint **暗**得多时加厚 tint，负数 = 亮得多时加厚。0 = 关。
     */
    val contrast: Float = 0.4f,
    /** 按压光；跟着手指动，故调用方会逐帧 copy 一份新的（见 liquidGlassPane） */
    val glow: GlassGlow = GlassGlow.none,
    /**
     * 整片玻璃的"在场度"（0..1）：淡入 / 淡出**只走这一档**，不要给子树挂动态 alpha。
     *
     * 实现上由 [liquidGlassPane] 在落笔时对整块玻璃图层乘 alpha（见其说明），
     * shader 的 uniform 与形状都不受影响——于是胶囊淡出全程还是胶囊，
     * 不会出现"先变方再消失"（外层图层 alpha 会把 RenderEffect 的合成次序打乱，
     * 圆角在那几帧塌成小圆角矩形）。
     */
    val opacity: Float = 1f,
    /** 边：暗线 + 高光，和 Compose 版共用同一份规格 */
    val rim: LiquidGlassRim = LiquidGlassRim.button(false)
) {
    companion object {
        /** FlClash `regular` 浅色档的 tint：54% 的 #FDFDFD（玻璃按钮 / 动作组共用同一片） */
        val lightTint: Color = Color(0x8AFDFDFD)

        /** 深色档 tint 的不透明度：surfaceContainerHighest@62%（FlClash `regular` 深色档） */
        const val darkTintAlpha = 0.62f

        /** 浅色玻璃按钮（FlClash `regular`）：tint 由调用方给（54% 的 #FDFDFD） */
        fun buttonLight(tint: Color): GlassPaneStyle = GlassPaneStyle(tint = tint)

        /** 深色档：饱和 2.84、亮度 1，tint 由调用方给。contrast 取负（= FlClash 深色档） */
        fun buttonDark(tint: Color): GlassPaneStyle =
            GlassPaneStyle(
                tint = tint,
                saturation = 2.84f,
                contrast = -0.4f,
                rim = LiquidGlassRim.button(true)
            )

        /** 着色实底（FlClash `tinted`）：饱和 1.2、高光减半 */
        fun tintedLight(tint: Color): GlassPaneStyle =
            GlassPaneStyle(tint = tint, saturation = 1.2f, rim = LiquidGlassRim.tinted(false))

        fun tintedDark(tint: Color): GlassPaneStyle =
            GlassPaneStyle(
                tint = tint,
                saturation = 1.2f,
                contrast = -0.4f,
                rim = LiquidGlassRim.tinted(true)
            )

        /**
         * **浅玻璃片**（FlClash `regular`）——按钮 / 动作组 / 警示框薄片共用这一支。
         *
         * 单独抽出来是因为"单个动作 = 圆钮"和"多个动作 = 胶囊"必须是同一片玻璃：
         * 之前两处各写一份，组的这份漏了通透档的色散、深色档的 contrast 方向也写反了，
         * 于是同一个工具栏上圆钮和胶囊读起来不是一种材质。
         *
         * @param ultra 「通透」档：加一点色散（对应 FlClash 的 ultra，标准档为 0）
         */
        fun plain(tint: Color, dark: Boolean, ultra: Boolean = false): GlassPaneStyle {
            val base = if (dark) buttonDark(tint) else buttonLight(tint)
            return if (ultra) base.copy(dispersion = ultraDispersion) else base
        }

        /** 着色实底（FlClash `tinted`）的「通透」档：同样只多一份色散 */
        fun tinted(tint: Color, dark: Boolean, ultra: Boolean = false): GlassPaneStyle {
            val base = if (dark) tintedDark(tint) else tintedLight(tint)
            return if (ultra) base.copy(dispersion = ultraDispersion) else base
        }

        /** 「通透」档的色散分离量：玻璃片越小越要收着，1.6dp 在 28dp 圆片上刚好读得出彩边 */
        private val ultraDispersion = 1.6.dp
    }
}

/**
 * 这份 AGSL 是否可用（API 33+ 才有 `RuntimeShader`）。
 *
 * 低于 33 时全站玻璃件落回 haze 的 GlassStyle 近似（见 `hazeGlassButton`）——两条路径的
 * **边**与**tint** 是同一套数值，所以降级后观感只在"折射 / 色散"上退化。
 */
val isLiquidGlassShaderSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * 一份 AGSL 程序 + 它当前记录的形状参数。
 *
 * 与 FlClash 的 `_GlassProgram` 同一策略：**编译失败就记住、不再重试**——一次编译失败的程序
 * 会一直失败，而每次尝试都在 UI 线程上同步编译。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class LiquidGlassProgram private constructor(private val shader: RuntimeShader) {

    /**
     * 把 [style] + 形状写进 uniform，返回可直接贴到 `GraphicsLayer.renderEffect` 上的效果。
     *
     * @param paneWidth / paneHeight 玻璃片本身的尺寸（px）
     * @param layerWidth / layerHeight 承载背景纹理的图层尺寸（px，= 玻璃片 + 两侧 padding）
     * @param padding 玻璃片左上角在图层里的偏移（px）
     */
    fun effect(
        style: GlassPaneStyle,
        cornerRadiusPx: Float,
        paneWidth: Float,
        paneHeight: Float,
        layerWidth: Float,
        layerHeight: Float,
        padding: Float,
        density: Float
    ): android.graphics.RenderEffect {
        shader.setFloatUniform("uPane", paneWidth, paneHeight)
        shader.setFloatUniform("uOrigin", padding, padding)
        shader.setFloatUniform("uLayer", layerWidth, layerHeight)
        shader.setFloatUniform("uRadius", cornerRadiusPx)
        shader.setFloatUniform(
            "uOptics",
            style.refraction.value * density,
            style.saturation,
            style.brightness
        )
        shader.setFloatUniform(
            "uTint",
            style.tint.red,
            style.tint.green,
            style.tint.blue,
            style.tint.alpha
        )
        shader.setFloatUniform(
            "uEdge",
            style.bevel.value * density,
            style.dispersion.value * density,
            style.rim.lineWidth.value * density
        )
        shader.setFloatUniform(
            "uLine",
            style.rim.line.alpha,
            style.rim.lineSide.alpha,
            0f
        )
        shader.setFloatUniform(
            "uLight",
            style.rim.light,
            style.rim.lightWidth.value * density,
            style.rim.added
        )
        shader.setFloatUniform(
            "uLightReach",
            style.rim.tail.value * density,
            style.rim.tailShare
        )
        // 按压光：FlClash 的 glow（指尖处最亮、向外散开）
        // 按压光：FlClash 的 glow（指尖处最亮、向外散开）。reach 按玻璃片高度算，
        // 与 FlClash `size.height / √2 × (1 + spread)` 同式。
        val glowReach = paneHeight / 1.4142135f * (1f + style.glow.spread)
        shader.setFloatUniform(
            "uGlow",
            style.glow.center.x,
            style.glow.center.y,
            style.glow.strength,
            style.glow.wash
        )
        shader.setFloatUniform("uGlowReach", glowReach)
        // 保字可读性：背后亮度与 tint 差得越多，tint 越厚
        shader.setFloatUniform("uContrast", style.contrast)

        val shaderEffect =
            android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content")
        val frostPx = style.frost.value * density
        val blurred = if (frostPx > 0.05f) {
            android.graphics.RenderEffect.createBlurEffect(
                frostPx,
                frostPx,
                Shader.TileMode.CLAMP
            )
        } else {
            null
        }
        val sharpShare = style.sharpShare.coerceIn(0f, 1f)
        // 霜化 + "留三成清晰"（FlClash 底栏的 72% 雾 / 28% 清晰两路混合）：
        // 先把清晰版按 alpha 叠在模糊版上（SRC_OVER = sharp×s + blur×(1−s)），
        // 再把混合结果喂给 shader —— 与 FlClash 在 backdrop 上先混、后上光学等价。
        val mixed = if (blurred != null && sharpShare > 0.001f) {
            val sharp = android.graphics.RenderEffect.createBlurEffect(
                0f,
                0f,
                Shader.TileMode.CLAMP
            )
            val alpha = android.graphics.ColorMatrixColorFilter(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, 0f,
                        0f, 1f, 0f, 0f, 0f,
                        0f, 0f, 1f, 0f, 0f,
                        0f, 0f, 0f, sharpShare, 0f
                    )
                )
            )
            android.graphics.RenderEffect.createBlendModeEffect(
                blurred,
                android.graphics.RenderEffect.createColorFilterEffect(alpha, sharp),
                android.graphics.BlendMode.SRC_OVER
            )
        } else {
            blurred
        }
        // 霜化交给硬件：inner 先跑（把背景糊掉 / 混上清晰版），outer 再跑本 shader 的光学。
        return if (mixed == null) {
            shaderEffect
        } else {
            android.graphics.RenderEffect.createChainEffect(shaderEffect, mixed)
        }
    }

    companion object {
        private var program: LiquidGlassProgram? = null
        private var failed = false

        /** 取共享程序；编译失败返回 null（调用方落回 Compose 近似） */
        fun obtain(): LiquidGlassProgram? {
            if (!isLiquidGlassShaderSupported) return null
            program?.let { return it }
            if (failed) return null
            return try {
                LiquidGlassProgram(RuntimeShader(AGSL_LIQUID_GLASS)).also { program = it }
            } catch (error: Throwable) {
                failed = true
                android.util.Log.w(
                    "LiquidGlass",
                    "AGSL 编译失败，落回 Compose 近似: ${error.javaClass.simpleName}: ${error.message}",
                    error
                )
                null
            }
        }
    }
}

/**
 * FlClash `shaders/liquid_glass.frag` 的骨架移植（去掉雾化盘、超椭圆角、菜单光带）。
 *
 * 逐段对应：
 * - `roundedBoxDistance` / `roundedBoxNormal`：原样搬；
 * - 折射：圆形剖面 `depth = min(refraction, 短边) * (1 - sqrt(1 - rise²))`，沿法线**向外**折，
 *   斜面按 `min(bevel, 短边/2)` 收缩（小面板因此折得也像小面板）；
 * - 色散：红/蓝沿 `normal.yx` 分开，贴边最强；
 * - 光学：保亮度提饱和 + 亮度系数，再按 tint 的 alpha 混入玻璃自身的色；
 * - 边：`normal.y²` 高光（1.2dp 带宽 + 4.5dp 尾巴，screen 与加光两笔）
 *   + `|normal.x|³` 加权的贴边暗线。
 */
private const val AGSL_LIQUID_GLASS = """
uniform shader content;

uniform float2 uPane;      // 玻璃片尺寸（px）
uniform float2 uOrigin;    // 玻璃片左上角在图层的偏移（px）
uniform float2 uLayer;     // 图层尺寸（px）
uniform float uRadius;     // 圆角（px）

uniform float3 uOptics;    // 折射深度(px), 饱和度, 亮度
uniform float4 uTint;      // 玻璃自身的色（straight）
uniform float3 uEdge;      // 斜面宽(px), 色散(px), 暗线宽(px)
uniform float3 uLine;      // 上下暗线强度, 两侧暗线强度, 备用
uniform float3 uLight;     // 高光强度, 高光亮带(px), 加光比例
uniform float2 uLightReach;// 尾巴长度(px), 尾巴占比
uniform float4 uGlow;      // 按压光心(px), 强度, 均匀那份占比
uniform float uGlowReach;  // 按压光扩散半径(px)
uniform float uContrast;   // 保字可读性：正 = 背后更暗时加厚 tint，负 = 更亮时加厚

float roundedBoxDistance(float2 p, float2 halfSize, float radius) {
  float2 q = abs(p) - halfSize + radius;
  return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

float2 roundedBoxNormal(float2 p, float2 halfSize, float radius) {
  float2 q = abs(p) - halfSize + radius;
  float2 n = (q.x > 0.0 && q.y > 0.0) ? normalize(q)
      : (q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
  return n * float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
}

float3 straightRgb(float4 c) {
  return c.a > 0.0001 ? c.rgb / c.a : float3(0.0);
}

float4 sampleAt(float2 pos) {
  return content.eval(clamp(pos, float2(0.5), uLayer - float2(0.5)));
}

half4 main(float2 fragCoord) {
  float2 local = fragCoord - uOrigin;
  float2 halfSize = uPane * 0.5;
  float2 centered = local - halfSize;
  float radius = min(uRadius, min(halfSize.x, halfSize.y));
  float sd = roundedBoxDistance(centered, halfSize, radius);
  float coverage = clamp(0.5 - sd, 0.0, 1.0);
  if (coverage <= 0.0) {
    return half4(0.0);
  }

  float inset = max(-sd, 0.0);
  float2 normal = roundedBoxNormal(centered, halfSize, radius);
  float halfMinor = min(halfSize.x, halfSize.y);

  // ---- 折射：圆形斜面剖面，斜面按短边收缩（FlClash 的 bevel 收缩规则） ----
  float bevel = max(min(uEdge.x, halfMinor * 0.5), 0.001);
  float rise = 1.0 - clamp(inset / bevel, 0.0, 1.0);
  float depth = min(uOptics.x, halfMinor) * (1.0 - sqrt(max(1.0 - rise * rise, 0.0)));
  float2 shift = -normal * depth;

  float4 centerSample = sampleAt(fragCoord + shift);
  float behindAlpha = clamp(centerSample.a, 0.0, 1.0);
  float3 color = behindAlpha > 0.001 ? centerSample.rgb / behindAlpha : uTint.rgb;

  // ---- 色散：红/蓝沿 normal.yx 分开，贴边最强 ----
  if (uEdge.y > 0.05) {
    float band = 1.0 - smoothstep(0.0, bevel * 1.6, inset);
    float2 part = normal.yx * 0.5 * uEdge.y * band;
    float4 redSample = sampleAt(fragCoord + shift + part);
    float4 blueSample = sampleAt(fragCoord + shift - part);
    // 采样点落在图层**没画到**的区域（alpha≈0：源不覆盖这里，例如横屏/平板上玻璃钮
    // 落在窄内容列之外的横向留白里）必须退回中心色——先前直接取 straightRgb()，
    // 它返回 0，于是 R/B 被拆成 0、G 还是中心的亮色，提饱和后整枚玻璃被拉成纯绿
    // （实测通透档横屏返回钮整枚 (129,255,129)）。
    float3 redColor = redSample.a > 0.001 ? redSample.rgb / redSample.a : color;
    float3 blueColor = blueSample.a > 0.001 ? blueSample.rgb / blueSample.a : color;
    color = float3(redColor.r, color.g, blueColor.b);
  }

  // ---- 光学：保亮度提饱和 + 亮度 ----
  float luma = dot(color, float3(0.2126, 0.7152, 0.0722));
  color = mix(float3(luma), color, uOptics.y) * uOptics.z;

  // ---- 玻璃自身的色：tint 的 alpha 就是"覆盖多少" ----
  //
  // 保字可读性（FlClash 的 contrast）：先取**整块**背后的平均亮度（5 点，位置与它一致），
  // 与 tint 的亮度比；差得越多 cover 越厚（最多到 1）。于是深色内容滚到按钮下时，
  // 按钮上的字仍然压得住。
  float cover = uTint.a;
  if (uContrast != 0.0) {
    float3 kLuma = float3(0.2126, 0.7152, 0.0722);
    float2 halfPane = uPane * 0.5;
    float4 behind =
        sampleAt(uOrigin + halfPane) +
        sampleAt(uOrigin + halfPane * float2(0.4, 0.6)) +
        sampleAt(uOrigin + halfPane * float2(1.6, 0.6)) +
        sampleAt(uOrigin + halfPane * float2(0.4, 1.4)) +
        sampleAt(uOrigin + halfPane * float2(1.6, 1.4));
    float behindLuma = dot(straightRgb(behind), kLuma);
    float tintLuma = dot(uTint.rgb, kLuma);
    float clash = clamp(
        (sign(uContrast) * (tintLuma - behindLuma) - 0.3) / 0.5,
        0.0,
        1.0
    );
    cover = uTint.a + (1.0 - uTint.a) * clash * abs(uContrast);
  }
  color = mix(color, uTint.rgb, cover);

  // ---- 高光：上下两条弧，normal.y² 权重；screen + 加光两笔 ----
  float rise2 = normal.y * normal.y;
  float rise4 = rise2 * rise2;
  float rise8 = rise4 * rise4;
  float rise16 = rise8 * rise8;
  float facing = 0.5 * rise2 * abs(normal.y) * (1.0 + rise16);
  float lineWidth = uEdge.z;
  float within = max(inset - lineWidth, 0.0);
  float band = clamp(1.0 - within / max(uLight.y, 0.001), 0.0, 1.0);
  float tail = clamp(1.0 - within / max(uLightReach.x, 0.001), 0.0, 1.0);
  float shine = min(uLight.x * facing * mix(band, tail, uLightReach.y), 1.0);
  color = color + (float3(1.0) - (1.0 - uLight.z) * color) * shine;

  // ---- 贴边暗线：两侧重（|normal.x|³）、上下轻 ----
  float line = clamp((lineWidth - inset) / 0.5 + 0.5, 0.0, 1.0);
  float across = abs(normal.x);
  float darken = mix(uLine.x, uLine.y, across * across * across);
  color = color * (1.0 - line * darken);

  // ---- 按压光：指尖处最亮，按 exp(-d²/reach²) 散开；wash 那份摊满整片 ----
  if (uGlow.z > 0.0) {
    float2 toGlow = local - uGlow.xy;
    float reach2 = max(uGlowReach * uGlowReach, 1.0);
    float spot = exp(-dot(toGlow, toGlow) / reach2);
    color = color + uGlow.z * mix(spot, 1.0, uGlow.w);
  }

  float alpha = coverage;
  return half4(color * alpha, alpha);
}
"""
