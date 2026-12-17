/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme.glass

/**
 * 几何形状。
 *
 * inset 交给 Drawable 自己处理，而不是让调用方再套一层 [android.graphics.drawable.InsetDrawable]，
 * 因为玻璃的边缘光与内阴影必须画在 inset 之后的边界上。
 */
data class KeyShape(
    val radius: Float,
    val form: Form = Form.RoundedRect,
    val hInset: Int = 0,
    val vInset: Int = 0
) {
    enum class Form { RoundedRect, Oval, Capsule }
}
