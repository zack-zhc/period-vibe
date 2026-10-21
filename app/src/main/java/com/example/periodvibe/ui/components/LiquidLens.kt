package com.example.periodvibe.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

// ============================================================================
// 液态透镜（AGSL 运行时着色器）：参考 FlClash 的液态玻璃片 shader
// （FlClash-main/shaders/liquid_glass.frag）重写，用作底栏那枚"抬起来的透镜"。
//
// 与 haze 的分工：haze 的玻璃折的是**页面**（它的采样源是 Source），所以栏内那枚
// 小透镜用 haze 做不出来（它会读到页面而不是栏体）。这里换成
// `RenderEffect.createRuntimeShaderEffect(shader, "content")` —— 这个 uniform 的
// `content` 就是**宿主节点自己的像素**，于是透镜折的正是这条栏（含玻璃材质与透镜底色），
// 与 FlClash 的 `_GlassLens`（"bends only the bar"）同一个语义。
//
// 从 FlClash 那份 480 行 shader 里取其骨干，按本应用的需要裁到 ~1/5：
// - **胶囊 SDF + 法线**（原样搬 `roundedBoxDistance` / `roundedBoxNormal`）；
// - **凸起透镜的折射剖面**：位移沿法线向外，在"一个斜面宽"处最深、到中心收平
//   （对应它的 lens 档 `refraction: -4.3, bevel: 5.5`）；
// - **色散**：红蓝沿法线镜像方向分开，贴边最明显（`dispersion: 6.5`）；
// - **边缘光**：只亮上下两条弧（`smoothstep(0.65, 0.95, |normal.y|)`，`rim: 0.6`）；
// - **发丝线 + 两端压暗**：贴边一道暗线（`hairline: 0.42`、`endShade: 0.045`）；
// - **保亮度的饱和度 / 亮度**（`uOptics.y/z`）。
//
// **省掉了什么、为什么**：FlClash 的 64 抽样 Vogel 霜化盘、超椭圆角（Impeller 的
// rounded superellipse 拟合表）、64 段 rim 光带、对比度自适应 tint —— 霜化由 haze
// 的模糊承担（本 shader 的输入已经是糊好的玻璃），角形这里是正圆角（栏体是胶囊）。
//
// 单位：**全部 px**。调用方要把 dp 乘上 density 再传（FlClash 那边 shader 整个在 dp
// 空间里跑，因为它同时做了采样映射；这里输入就是本地像素，直接用像素最省事）。
//
// 平台门槛：`RuntimeShader` 要 API 33（minSdk 31），`RenderEffect` 要 API 31。
// [rememberLiquidLens] 在不支持时返回 null，调用方落回自绘近似（见底栏的降级路径）。
// ============================================================================

/** AGSL 源（SkSL 方言；入口必须是 `half4 main(float2)`） */
private const val AGSL_LIQUID_LENS = """
uniform shader content;
uniform float2 uSize;
uniform float4 uLens;      // 透镜胶囊 left, top, right, bottom（px）
uniform float uLift;       // 抬起量 0..1：0 = 原样透传（未按下时零成本）
uniform float3 uOptics;    // x=折射深度（负 = 凸起）, y=饱和度, z=亮度
uniform float3 uRim;       // x=边缘光强度, y=边缘光带宽(px), z=发丝线强度
uniform float uBevel;      // 斜面宽(px)
uniform float uDispersion; // 色散分离量(px)
uniform float uEndShade;   // 两端（透镜圆头处）压暗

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

half4 main(float2 coord) {
  float4 original = float4(content.eval(coord));
  if (uLift <= 0.001) {
    return half4(original);
  }

  float2 center = (uLens.xy + uLens.zw) * 0.5;
  float2 halfSize = (uLens.zw - uLens.xy) * 0.5;
  float radius = min(halfSize.x, halfSize.y);
  float2 p = coord - center;
  float sd = roundedBoxDistance(p, halfSize, radius);
  // 透镜内外的一像素羽化：sd < 0 在透镜里
  float inside = 1.0 - smoothstep(-0.5, 0.5, sd);
  if (inside <= 0.001) {
    return half4(original);
  }

  float inset = max(-sd, 0.0);
  float2 normal = roundedBoxNormal(p, halfSize, radius);
  float bevel = max(uBevel, 0.001);

  // 折射：FlClash 里"凸起透镜"与"凸透镜"是两个不同的剖面，按 uOptics.x 的正负分档——
  // 负（栏体那层）= 向外折，一个斜面宽处最深、到中心收平；
  // 正（放大内容那层）= 从边上最深、一个斜面宽处收平（圆形斜面剖面）。
  float2 shift;
  if (uOptics.x < 0.0) {
    float window = smoothstep(0.0, bevel, inset) *
        (1.0 - smoothstep(bevel, max(radius, bevel + 0.001), inset));
    shift = normal * (-uOptics.x) * window;
  } else {
    float rise = 1.0 - clamp(inset / bevel, 0.0, 1.0);
    float depth = min(uOptics.x, radius) * (1.0 - sqrt(max(1.0 - rise * rise, 0.0)));
    shift = -normal * depth;
  }

  // 色散：红蓝沿法线的镜像方向分开，越过斜面就收敛
  float2 part = normal.yx * 0.5 * uDispersion *
      (1.0 - smoothstep(bevel, bevel * 3.0, inset));

  float2 sampleAt = clamp(coord + shift, float2(0.5), uSize - float2(0.5));
  float4 base = float4(content.eval(sampleAt));
  float alpha = max(base.a, 0.001);
  float3 color = base.rgb / alpha;
  if (uDispersion > 0.01) {
    float2 at = clamp(coord + shift + part, float2(0.5), uSize - float2(0.5));
    float2 bt = clamp(coord + shift - part, float2(0.5), uSize - float2(0.5));
    float4 red = float4(content.eval(at));
    float4 blue = float4(content.eval(bt));
    color = float3(red.r / max(red.a, 0.001), color.g, blue.b / max(blue.a, 0.001));
    alpha = max(alpha, max(red.a, blue.a));
  }

  // 光学：保留亮度的饱和度 + 亮度（透镜那档 saturation 1 / brightness 1，深色档提亮）
  float luma = dot(color, float3(0.2126, 0.7152, 0.0722));
  color = mix(float3(luma), color, uOptics.y) * uOptics.z;
  // 两端压暗：透镜的两个圆头读作更厚
  color *= 1.0 - uEndShade * abs(normal.x) * exp(-inset / 3.0);
  // 边缘光：只有上下两条弧被光斜照（FlClash 的 facing 项）
  float facing = smoothstep(0.65, 0.95, abs(normal.y));
  float band = clamp(1.0 - max(inset - 1.0, 0.0) / max(uRim.y, 0.001), 0.0, 1.0);
  color = mix(color, float3(1.0), min(uRim.x * facing * band, 1.0));
  // 发丝线：贴边一道暗线，把透镜的边收住
  color *= 1.0 - uRim.z * clamp(1.0 - inset / 1.2, 0.0, 1.0);

  float4 lensed = float4(color * alpha, alpha);
  return half4(mix(original, lensed, inside * uLift));
}
"""

/**
 * 一枚液态透镜：持有一个 AGSL 程序与它的 RenderEffect，uniform 每次绘制前重设。
 *
 * 同一份 [AGSL_LIQUID_LENS] 用两处、只是 uniform 不同：
 * - **栏体那层**（玻璃材质）：凸起清透镜（`refraction` 取负），折出栏体的内容；
 * - **放大内容那层**：凸透镜（`refraction` 取正，FlClash 的 `lensContent` 档），
 *   把已经放大过的内容再在边缘掰一下，读作"透过一枚厚玻璃看它"。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class LiquidLens internal constructor(private val shader: RuntimeShader) {

    /** 给 `Modifier.graphicsLayer { renderEffect = ... }` 用 */
    val effect: ComposeRenderEffect = RenderEffect
        .createRuntimeShaderEffect(shader, "content")
        .asComposeRenderEffect()

    /** 宿主节点的尺寸（px）：用来把取样点夹在层内 */
    fun size(width: Float, height: Float) {
        shader.setFloatUniform("uSize", width, height)
    }

    /** 透镜胶囊（px） */
    fun lens(left: Float, top: Float, right: Float, bottom: Float) {
        shader.setFloatUniform("uLens", left, top, right, bottom)
    }

    /** 抬起量 0..1；0 时 shader 原样透传 */
    fun lift(value: Float) {
        shader.setFloatUniform("uLift", value)
    }

    /**
     * @param depth 折射深度（px）：**负 = 凸起透镜**（折栏体），**正 = 凸透镜**（折放大内容）
     * @param saturation 饱和度（1 = 不变）
     * @param brightness 亮度（1 = 不变）
     */
    fun optics(depth: Float, saturation: Float, brightness: Float) {
        shader.setFloatUniform("uOptics", depth, saturation, brightness)
    }

    /** @param width 边缘光带宽（px） */
    fun rim(strength: Float, width: Float, hairline: Float) {
        shader.setFloatUniform("uRim", strength, width, hairline)
    }

    fun bevel(px: Float) {
        shader.setFloatUniform("uBevel", px)
    }

    fun dispersion(px: Float) {
        shader.setFloatUniform("uDispersion", px)
    }

    fun endShade(value: Float) {
        shader.setFloatUniform("uEndShade", value)
    }
}

/**
 * 底栏那枚液态透镜要不要走 AGSL（开发者选项里的 A/B 开关）。
 *
 * 注入点在 MainActivity（按设置值提供），消费点是底栏——关掉时底栏把两枚透镜 shader 都置空，
 * 落回自绘近似。默认开。
 */
val LocalLiquidLensEnabled = staticCompositionLocalOf { true }

/**
 * 取一枚液态透镜；[enabled] 关掉、或平台不支持（API < 33）、或 AGSL 编译失败时返回 null。
 *
 * 与 FlClash 的 `_GlassProgram` 同一个策略：**失败就记住、不再重试**——
 * 一次编译失败的程序会一直失败，而每次尝试都在 UI 线程上同步编译。
 */
@Composable
fun rememberLiquidLens(enabled: Boolean = true): LiquidLens? {
    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    return remember(enabled, supported) {
        when {
            !enabled -> null // 开发者选项里关掉了：静默退出（这是用户的选择，不是降级）
            !supported -> {
                Log.i(TAG, "API < 33，液态透镜落回自绘近似")
                null
            }
            else -> runCatching { createLiquidLens() }.onFailure {
                // 静默降级会让"透镜没生效"变得不可查：这里留一条
                Log.w(TAG, "AGSL 编译失败，液态透镜落回自绘近似", it)
            }.getOrNull()
        }
    }
}

private const val TAG = "LiquidLens"

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidLens(): LiquidLens = LiquidLens(RuntimeShader(AGSL_LIQUID_LENS))
