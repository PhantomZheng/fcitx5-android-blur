/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme.glass

import android.graphics.Color
import androidx.annotation.ColorInt
import org.fcitx.fcitx5.android.data.theme.Theme

/**
 * 只描述「这个主题下玻璃是什么颜色」，不携带任何强度参数。
 *
 * 强度由 [GlassSpec] 提供，两者相乘得到最终像素，这样换主题时只需重建 [GlassStyle]，
 * 而不必重建无状态的 renderer。
 */
data class GlassStyle(
    /** 基色，不含 alpha */
    @ColorInt val tintColor: Int,
    /** 高光色，不含 alpha */
    @ColorInt val highlightColor: Int,
    /** 内阴影色，不含 alpha */
    @ColorInt val shadowColor: Int,
    /** 保证文字可读的底色下限，0..1 */
    val minScrimAlpha: Float,
    val isDark: Boolean
) {
    companion object {
        fun of(theme: Theme, variant: GlassVariant): GlassStyle {
            val tint = when (variant) {
                GlassVariant.Normal -> theme.keyBackgroundColor
                GlassVariant.Alternative -> theme.altKeyBackgroundColor
                GlassVariant.Accent -> theme.accentKeyBackgroundColor
            }
            return GlassStyle(
                tintColor = tint,
                highlightColor = Color.WHITE,
                shadowColor = Color.BLACK,
                // 读不到键盘下方应用的实际亮度，只能按主题的明暗给一个保守下限
                minScrimAlpha = if (theme.isDark) 0.45f else 0.58f,
                isDark = theme.isDark
            )
        }
    }
}
