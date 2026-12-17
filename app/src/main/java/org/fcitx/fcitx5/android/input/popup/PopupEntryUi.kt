/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.popup

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.ViewOutlineProvider
import android.widget.TextView
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.data.theme.glass.GlassRendererFactory
import org.fcitx.fcitx5.android.data.theme.glass.GlassSpec
import org.fcitx.fcitx5.android.data.theme.glass.GlassStyle
import org.fcitx.fcitx5.android.data.theme.glass.GlassVariant
import org.fcitx.fcitx5.android.input.AutoScaleTextView
import splitties.dimensions.dp
import splitties.views.dsl.constraintlayout.centerHorizontally
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.topOfParent
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.view
import splitties.views.gravityCenter

class PopupEntryUi(override val ctx: Context, theme: Theme, keyHeight: Int, radius: Float) : Ui {

    var lastShowTime = -1L

    private val glass = GlassSpec.fromPrefs(ThemeManager.prefs)

    val textView = view(::AutoScaleTextView) {
        textSize = 23f
        gravity = gravityCenter
        setTextColor(theme.popupTextColor)
    }

    override val root = constraintLayout {
        background = if (glass.enabled) {
            GlassRendererFactory.create(glass).panelBackground(
                glass,
                GlassStyle.of(theme, GlassVariant.Normal),
                backdrop = null,
                radius = radius
            )
        } else {
            GradientDrawable().apply {
                cornerRadius = radius
                setColor(theme.popupBackgroundColor)
            }
        }
        outlineProvider = ViewOutlineProvider.BACKGROUND
        elevation = dp(2f)
        add(textView, lParams(matchParent, keyHeight) {
            topOfParent()
            centerHorizontally()
        })
    }

    fun setText(text: String) {
        textView.text = text
    }
}
