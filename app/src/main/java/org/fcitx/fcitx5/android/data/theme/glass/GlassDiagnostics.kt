/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme.glass

import android.os.Build
import android.provider.Settings
import android.view.Window
import android.view.WindowManager
import org.fcitx.fcitx5.android.utils.appContext
import timber.log.Timber

/**
 * 玻璃效果诊断。
 *
 * 「真模糊」能不能用，取决于几个无法在代码里直接判断的外部条件
 * （系统版本、省电模式、OEM 开关、窗口主题）。这个对象把相关状态一次性打出来，
 * 避免将来排查时靠猜。
 */
object GlassDiagnostics {

    const val TAG = "GlassDiag"

    /**
     * 打印 IME 窗口与跨窗口模糊相关的状态。
     *
     * 在输入视图创建后调用，此时窗口已经 attach。
     */
    fun log(window: Window?) {
        if (window == null) {
            Timber.tag(TAG).i("window is null")
            return
        }
        val attrs = window.attributes
        val blurBehind = attrs.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0
        val disableWindowBlurs = runCatching {
            Settings.Global.getInt(appContext.contentResolver, "disable_window_blurs", 0)
        }.getOrDefault(-1)
        Timber.tag(TAG).i(
            "sdk=%d blurBehindFlag=%s blurBehindRadius=%d disableWindowBlurs=%d",
            Build.VERSION.SDK_INT,
            blurBehind,
            attrs.blurBehindRadius,
            disableWindowBlurs
        )
    }
}
