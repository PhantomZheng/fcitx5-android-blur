/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme.glass

import android.graphics.drawable.Drawable
import android.view.Window

/**
 * 键盘内的玻璃材质。
 *
 * 实现必须是无状态的，[keyBackground] 与 [panelBackground] 每次返回新的 [Drawable]。
 */
interface GlassRenderer {
    val mode: GlassMode

    /**
     * 按键背景。
     *
     * 返回的 [Drawable] 必须是 stateful 的：pressed 时高光增强、底色加深。
     * `KeyView` 中的 `appearanceView` 已经设置了 `isDuplicateParentStateEnabled = true`，
     * View 的 `drawableStateChanged()` 会自动把 pressed 状态下发给背景，无需额外代码。
     */
    fun keyBackground(spec: GlassSpec, style: GlassStyle, shape: KeyShape): Drawable

    /**
     * 键盘面板背景。
     *
     * [backdrop] 是主题自带的背景图（可能为 null），玻璃层叠在它上面。
     * [radius] 跟随主题的 keyRadius，保证面板与按键的圆角语言一致。
     */
    fun panelBackground(
        spec: GlassSpec,
        style: GlassStyle,
        backdrop: Drawable?,
        radius: Float = 0f
    ): Drawable
}

/**
 * 需要挂在 IME 窗口上的效果。静态磨砂不需要它，真模糊才需要。
 *
 * 用「可选能力」的模式：[GlassRendererFactory] 返回的对象如果同时是 [WindowGlassEffect]，
 * 由 `FcitxInputMethodService` 负责挂载。
 */
interface WindowGlassEffect {
    fun attach(window: Window)
    fun detach(window: Window)
}

object GlassRendererFactory {

    fun create(spec: GlassSpec): GlassRenderer = when (spec.mode) {
        // 尚未实现的模式先回落到静态磨砂，保证开关打开后一定有可见效果
        GlassMode.StaticFrosted,
        GlassMode.WindowBlur,
        GlassMode.RuntimeShader -> StaticFrostedRenderer
    }
}
