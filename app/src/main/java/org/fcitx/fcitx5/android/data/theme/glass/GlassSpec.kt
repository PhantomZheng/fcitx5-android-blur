/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme.glass

import org.fcitx.fcitx5.android.data.theme.ThemePrefs

/**
 * 玻璃材质的实现模式。
 *
 * [WindowBlur] 与 [RuntimeShader] 是为后续改版预留的插槽，当前仅实现 [StaticFrosted]。
 */
enum class GlassMode {
    /** 静态磨砂：纯自绘，不依赖窗口模糊，全版本可用。 */
    StaticFrosted,

    /** 跨窗口模糊：依赖 Android 12+ 的 `Window.setBackgroundBlurRadius()`。 */
    WindowBlur,

    /** AGSL 着色器：依赖 Android 13+ 的 `RuntimeShader`。 */
    RuntimeShader
}

/**
 * 按键变体。
 *
 * 不复用 `KeyDef.Appearance.Variant`，避免 glass 模块反向依赖 input 层。
 */
enum class GlassVariant { Normal, Alternative, Accent }

/**
 * 用户设置的参数快照。
 *
 * 在键盘构建时解析一次，绘制阶段不再读取 SharedPreferences。
 */
data class GlassSpec(
    val enabled: Boolean = false,
    val mode: GlassMode = GlassMode.StaticFrosted,
    /** 模糊半径（px）。静态磨砂下映射为高光与内阴影的柔和程度。 */
    val blurRadius: Int = DEFAULT_BLUR_RADIUS,
    /** 玻璃透明度，0..1 */
    val opacity: Float = DEFAULT_OPACITY,
    /** 高光强度，0..1 */
    val highlight: Float = DEFAULT_HIGHLIGHT
) {
    companion object {
        const val DEFAULT_BLUR_RADIUS = 12
        const val DEFAULT_OPACITY = 0.18f
        const val DEFAULT_HIGHLIGHT = 0.60f

        fun fromPrefs(prefs: ThemePrefs): GlassSpec = GlassSpec(
            enabled = prefs.staticFrosted.getValue(),
            mode = GlassMode.StaticFrosted,
            blurRadius = prefs.glassBlurRadius.getValue(),
            opacity = prefs.glassOpacity.getValue() / 100f,
            highlight = prefs.glassHighlightIntensity.getValue() / 100f
        )
    }
}
