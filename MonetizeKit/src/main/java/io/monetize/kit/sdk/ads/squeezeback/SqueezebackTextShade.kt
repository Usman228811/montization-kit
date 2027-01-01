package io.monetize.kit.sdk.ads.squeezeback

import android.app.Activity
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape
import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView

// 65% black: a bit lighter than the SDK's own shade (80%), white text stays readable even on white media
private const val SHADE_COLOR = 0xA6000000.toInt()
private const val FADE_DP = 24f

private class TextShadeDrawable(val cardTop: Int, fadePx: Float) : ShapeDrawable(RectShape()) {
    init {
        shaderFactory = object : ShaderFactory() {
            // Clear above the text, full shade from the top of the text down
            override fun resize(width: Int, height: Int): Shader {
                val h = height.coerceAtLeast(1).toFloat()
                val full = (cardTop / h).coerceIn(0f, 1f)
                val start = ((cardTop - fadePx) / h).coerceIn(0f, full)
                return LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(0, 0, SHADE_COLOR, SHADE_COLOR),
                    floatArrayOf(0f, start, full, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        }
    }
}

/**
 * The SDK (1.7.0) always draws the squeezeback title and description in white over the blurred ad media, but only
 * darkens that media when the ad has a main image. Without one (e.g. video ads), white media makes the text invisible.
 * This adds the missing shade behind the text.
 *
 * The SDK has no API for this, so its views are looked up. If a future SDK lays them out differently nothing is changed.
 */
internal fun addSqueezebackTextShade(activity: Activity, tag: String) {
    try {
        // The SDK inserts the ad as the first child, below the shrunk app content
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        if (content.childCount < 2) return
        val adView = (content.getChildAt(0) as? ViewGroup)?.children?.filterIsInstance<NativeAdView>()?.firstOrNull()
        // mediaLayer = [MediaView, shade view]
        val mediaLayer = adView?.mediaView?.parent as? ViewGroup
        val shadeView = mediaLayer?.takeIf { it.childCount == 2 }?.getChildAt(1)?.takeIf { it.javaClass == View::class.java }
        // The text card sits next to the media layer
        val card = (adView?.headlineView ?: adView?.bodyView ?: adView?.iconView)?.let { asset ->
            generateSequence(asset) { it.parent as? View }.firstOrNull { it.parent === mediaLayer?.parent }
        }
        if (shadeView == null || card == null) {
            Log.d(tag, "text shade skipped: ad views not found")
            return
        }

        fun update() {
            val current = shadeView.background
            // Any other background is the SDK's own shade: keep it
            if (current != null && current !is TextShadeDrawable) return
            if (card.height <= 0 || (current as? TextShadeDrawable)?.cardTop == card.top) return
            shadeView.background = TextShadeDrawable(card.top, FADE_DP * activity.resources.displayMetrics.density)
            Log.d(tag, "text shade added (the SDK drew none)")
        }

        // Posted: the SDK sets its own shade during layout, so check after it
        card.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> card.post { update() } }
        card.post { update() }
    } catch (e: Exception) {
        Log.d(tag, "text shade skipped: ${e.message}")
    }
}
