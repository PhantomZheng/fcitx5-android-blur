/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.data.theme.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import org.fcitx.fcitx5.android.utils.appContext
import java.util.Random
import kotlin.math.min

/**
 * 静态磨砂。
 *
 * 没有真实的背景模糊，靠「底色 + 纵向受光 + 边缘光 + 内阴影 + 噪点」五层叠加
 * 营造磨砂质感。所有绘制对象都在构造期创建，`draw()` 中不分配内存。
 */
object StaticFrostedRenderer : GlassRenderer {

    override val mode: GlassMode = GlassMode.StaticFrosted

    override fun keyBackground(
        spec: GlassSpec,
        style: GlassStyle,
        shape: KeyShape
    ): Drawable {
        // 透明度滑条只在可读性下限之上生效
        val alpha = style.minScrimAlpha + (1f - style.minScrimAlpha) * spec.opacity
        return FrostedDrawable(
            spec = spec,
            style = style,
            shape = shape,
            baseAlpha = alpha,
            backdrop = null,
            pressedAware = true
        )
    }

    override fun panelBackground(
        spec: GlassSpec,
        style: GlassStyle,
        backdrop: Drawable?,
        radius: Float
    ): Drawable {
        // 没有背景图时面板要接近不透明：静态磨砂没有模糊，
        // 太透会直接看清下层的应用内容，文字就糊了
        val alpha = if (backdrop == null) {
            0.92f + 0.08f * (1f - spec.opacity)
        } else {
            0.30f + 0.30f * (1f - spec.opacity)
        }
        return FrostedDrawable(
            spec = spec,
            style = style,
            shape = KeyShape(radius = radius),
            baseAlpha = alpha,
            backdrop = backdrop,
            pressedAware = false
        )
    }
}

private class FrostedDrawable(
    private val spec: GlassSpec,
    private val style: GlassStyle,
    private val shape: KeyShape,
    private val baseAlpha: Float,
    private val backdrop: Drawable?,
    private val pressedAware: Boolean
) : Drawable() {

    private val density = appContext.resources.displayMetrics.density

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val path = Path()
    private val rect = RectF()
    private val backdropRect = Rect()

    private var gradient: Shader? = null
    private var rim: Shader? = null
    private var innerShadow: Shader? = null
    private var noise: Shader? = null

    private var alphaScale = 1f

    init {
        rebuild()
    }

    override fun onBoundsChange(bounds: Rect) {
        rebuild()
    }

    /**
     * 提供 outline，配合 `clipToOutline = true` 裁剪内容。
     *
     * 注意：`View.setClipToOutline` 只支持矩形、圆角矩形和椭圆，
     * 所以这里按 [KeyShape.Form] 分别调用对应 API，而不是统一用 `setPath`。
     */
    override fun getOutline(outline: Outline) {
        if (rect.isEmpty) return
        when (shape.form) {
            KeyShape.Form.Oval -> outline.setOval(rect)
            KeyShape.Form.Capsule ->
                outline.setRoundRect(rect, min(rect.width(), rect.height()) / 2f)
            KeyShape.Form.RoundedRect -> outline.setRoundRect(rect, shape.radius)
        }
    }

    private fun dp(value: Float) = value * density

    private fun rebuild() {
        val b = bounds
        val left = b.left + shape.hInset
        val top = b.top + shape.vInset
        val right = b.right - shape.hInset
        val bottom = b.bottom - shape.vInset
        rect.set(left, top, right, bottom)

        path.reset()
        when (shape.form) {
            KeyShape.Form.RoundedRect ->
                path.addRoundRect(rect, shape.radius, shape.radius, Path.Direction.CW)
            KeyShape.Form.Oval ->
                path.addOval(rect, Path.Direction.CW)
            KeyShape.Form.Capsule -> {
                val r = min(rect.width(), rect.height()) / 2f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
        }

        val highlightAlpha = (spec.highlight * 255).toInt()
        gradient = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            intArrayOf(
                style.highlightColor.withAlpha((highlightAlpha * 0.30f).toInt()),
                Color.TRANSPARENT,
                style.shadowColor.withAlpha(46)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        rim = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(
                style.highlightColor.withAlpha((highlightAlpha * 0.55f).toInt()),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        // blurRadius 在静态模式下映射为内阴影的高度，让滑条有可见反馈
        val shadowHeight = dp(3f) + spec.blurRadius * 0.6f * density
        innerShadow = LinearGradient(
            rect.left, rect.bottom - shadowHeight, rect.left, rect.bottom,
            intArrayOf(Color.TRANSPARENT, style.shadowColor.withAlpha(40)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        noise = BitmapShader(NOISE, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
            setLocalMatrix(Matrix().apply { setScale(density, density) })
        }
    }

    override fun draw(canvas: Canvas) {
        if (rect.isEmpty) return
        val pressed = pressedAware && state.contains(android.R.attr.state_pressed)
        val scrim = (baseAlpha * if (pressed) 1.12f else 1f).coerceIn(0f, 1f)

        val checkpoint = canvas.save()
        canvas.clipPath(path)

        backdrop?.let {
            rect.round(backdropRect)
            it.bounds = backdropRect
            it.draw(canvas)
        }

        // 1. 底色
        paint.style = Paint.Style.FILL
        paint.colorFilter = null
        paint.shader = null
        paint.color = style.tintColor
        paint.alpha = (scrim * alphaScale * 255f).toInt()
        canvas.drawRect(rect, paint)

        // 2. 纵向受光
        paint.shader = gradient
        paint.alpha = (alphaScale * 255f).toInt()
        canvas.drawRect(rect, paint)

        // 3. 噪点
        paint.shader = noise
        paint.alpha = ((if (style.isDark) 10 else 14) * alphaScale).toInt()
        canvas.drawRect(rect, paint)

        // 4. 内阴影
        paint.shader = innerShadow
        paint.alpha = (alphaScale * 255f).toInt()
        canvas.drawRect(rect, paint)

        canvas.restoreToCount(checkpoint)

        // 5. 边缘光，画在 clip 之外才能贴住轮廓
        paint.shader = rim
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1f)
        paint.alpha = (alphaScale * 255f).toInt()
        canvas.drawPath(path, paint)

        paint.style = Paint.Style.FILL
        paint.shader = null
    }

    override fun setAlpha(alpha: Int) {
        alphaScale = alpha / 255f
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun isStateful(): Boolean = pressedAware

    override fun onStateChange(state: IntArray): Boolean {
        if (pressedAware) invalidateSelf()
        return pressedAware
    }

    private fun Int.withAlpha(alpha: Int): Int =
        (this and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    companion object {
        /** 64x64 的噪点图，全局共享一份，按 density 缩放保证颗粒大小一致。 */
        private val NOISE: Bitmap by lazy {
            val size = 64
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(size * size)
            val random = Random(0)
            for (i in pixels.indices) {
                val v = random.nextInt(256)
                pixels[i] = Color.argb(255, v, v, v)
            }
            bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
            bitmap
        }
    }
}
