package com.ipvio.stream

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * T-294: the shades over the billboard picture, with the stops of [BillboardLogic]. One class for both ways: they are drawn into the baked
 * bitmap ([BillboardBake]) and, when there is no baked picture (trailer, calm mode, live channel, no picture), live in one draw step.
 */
class BillboardShades(bg: Color, cinema: Boolean, readShade: Boolean, private val dim: Float) {
    /** T-220: reading shade from the left, behind title, meta line and description. */
    private val read: Brush? = if (readShade) sideGradient(*BillboardLogic.READ_SHADE.map { (x, a) -> x to bg.copy(alpha = a) }.toTypedArray()) else null
    private val fade: Brush = verticalBrush(bg, cinema)

    /** [k] scales the two gradients (1 - calm fade; 0 = none), [dimK] the darkening of the search. */
    /** T-320c (bit SHADE_LIVE): only the reading shade, scaled by [k], drawn over a picture that was baked without it. */
    fun drawRead(scope: DrawScope, k: Float) { if (k > 0f) read?.let { scope.drawRect(it, alpha = k) } }

    /** T-524: with [box] the two gradients are drawn only inside it (same coordinates as over the whole window); the darkening is not cut. */
    fun draw(scope: DrawScope, k: Float, dimK: Float = 1f, box: BillboardBakeLogic.Box? = null) {
        if (k > 0f) {
            if (box == null) gradients(scope, k)
            else scope.clipRect(box.left.toFloat(), box.top.toFloat(), box.right.toFloat(), box.bottom.toFloat()) { gradients(this, k) }
        }
        if (dim > 0f && dimK > 0f) scope.drawRect(Color.Black, alpha = dim * dimK)
    }

    private fun gradients(scope: DrawScope, k: Float) {
        read?.let { scope.drawRect(it, alpha = k) }
        scope.drawRect(fade, alpha = k)
    }

    companion object {
        /** The fade from the bottom (stops: [BillboardLogic.verticalFade]); an opacity of 0 is `Color.Transparent`, as before T-294. */
        fun verticalBrush(bg: Color, cinema: Boolean): Brush =
            Brush.verticalGradient(*BillboardLogic.verticalFade(cinema).map { (y, a) -> y to (if (a <= 0f) Color.Transparent else bg.copy(alpha = a)) }.toTypedArray())
    }
}

/** T-318e: the two gradients of the Hero at the top of Home (stops as before; the radial vignette is gone). Drawn into the baked bitmap, or live while there is none. */
class HeroShades(bg: Color) {
    private val left = sideGradient(0f to bg, 0.28f to bg.copy(alpha = .9f), 0.5f to bg.copy(alpha = .45f), 0.72f to Color.Transparent)
    private val vert = Brush.verticalGradient(0f to bg.copy(alpha = .55f), 0.22f to Color.Transparent, 0.62f to Color.Transparent, 0.88f to bg.copy(alpha = .85f), 1f to bg)
    fun draw(scope: DrawScope) { scope.drawRect(left); scope.drawRect(vert) }
}

/**
 * T-294: bakes the billboard picture of a title into one opaque bitmap: theme background, the picture cut like `ContentScale.Crop`
 * (TopEnd, the cinema view Center), reading shade, fade from the bottom and darkening. ARGB_8888 without alpha (RGB565 would show
 * stripes in the gradients). At most [BillboardBakeLogic.MAX_W] x [BillboardBakeLogic.MAX_H]. Four entries stay in an LRU cache; a
 * memory trim empties it ([Mem.trim]).
 */
object BillboardBake {
    private val cache = android.util.LruCache<String, ImageBitmap>(BillboardBakeLogic.CACHE_SIZE)

    /** T-318e: the baked Hero pictures (one per slide), a cache of their own so they do not push out the billboard pictures. */
    private val heroCache = android.util.LruCache<String, ImageBitmap>(HomeFrameLogic.heroCacheSize(false))

    /** T-307d: the cache size follows the device setting (resizing evicts the oldest entries when it shrinks). */
    private fun fit(small: Boolean) {
        val n = BillboardBakeLogic.cacheSize(small)
        if (cache.maxSize() != n) cache.resize(n)
    }

    /** Side of the text of the pictures in the caches: a change of the language makes them again (T-396). */
    private var rtl: Boolean? = null
    private fun checkSide() { val r = SidebarWidthLogic.isRtl(Lang.code()); if (rtl != r) { if (rtl != null) clear(); rtl = r } }

    fun peek(key: String): ImageBitmap? { checkSide(); return cache.get(key) }

    fun peekHero(key: String): ImageBitmap? { checkSide(); return heroCache.get(key) }

    fun clear() { cache.evictAll(); heroCache.evictAll() }

    /** T-307a: number and bytes of the baked pictures in the cache (Diagnostics line "Memory after Home"). */
    fun count(): Int = cache.size() + heroCache.size()
    fun bytes(): Long = (cache.snapshot().values + heroCache.snapshot().values).sumOf { it.asAndroidBitmap().allocationByteCount.toLong() }

    /** The baked picture for [url], from the cache or made now (decoding by Coil, drawing on the default dispatcher); null if the picture cannot be loaded or made. */
    suspend fun bake(ctx: Context, url: String, key: String, windowW: Int, windowH: Int, cinema: Boolean, readShade: Boolean, dim: Float, bg: Color, half: Boolean = false): ImageBitmap? {
        cache.get(key)?.let { return it }
        val small = DevicePerf.profile.smallImages   // T-307d
        fit(small)
        val src = source(ctx, url, small, half) ?: return null
        // T-579: no memory for the picture: none is shown (as when it cannot be loaded), instead of the end of the app
        val out = withContext(Dispatchers.Default) {
            BillboardBakeLogic.orNone(::clear) { bbTrace("bb.bake") { render(src, windowW, windowH, cinema, readShade, dim, bg, small, half) } }
        } ?: return null
        cache.put(key, out)
        return out
    }

    /** The picture of [url] as a software bitmap (only a source for a bake; Coil's memory cache is not used). */
    private suspend fun source(ctx: Context, url: String, small: Boolean, half: Boolean = false): Bitmap? {
        val app = ctx.applicationContext
        val req = ImageRequest.Builder(app).data(url)
            .size(BillboardBakeLogic.srcMaxW(small, half), BillboardBakeLogic.srcMaxH(small, half))
            .allowHardware(false).allowRgb565(false).bitmapConfig(Bitmap.Config.ARGB_8888)
            .memoryCachePolicy(CachePolicy.DISABLED)   // the bitmap is only a source for the bake; the baked one is cached here
            .build()
        return ((Coil.imageLoader(app).execute(req) as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
    }

    /**
     * T-318e: the baked Hero picture for [url]: theme background, the picture cut like `ContentScale.Crop` (TopEnd), the Hero's two gradients
     * (left and bottom into the background; the radial vignette is left out). One opaque bitmap of the Hero's size ([BillboardBakeLogic.bakeSize]).
     */
    suspend fun bakeHero(ctx: Context, url: String, key: String, w: Int, h: Int, bg: Color): ImageBitmap? {
        heroCache.get(key)?.let { return it }
        val small = DevicePerf.profile.smallImages
        val n = HomeFrameLogic.heroCacheSize(small)
        if (heroCache.maxSize() != n) heroCache.resize(n)
        val src = source(ctx, url, small) ?: return null
        val out = withContext(Dispatchers.Default) {
            BillboardBakeLogic.orNone(::clear) { bbTrace("bb.bakeHero") {
                val size = BillboardBakeLogic.bakeSize(w, h, src.width, small)
                val crop = BillboardBakeLogic.cropRect(src.width, src.height, size.w, size.h, if (SidebarWidthLogic.isRtl(Lang.code())) 0f else 1f, 0f)
                val img = ImageBitmap(size.w, size.h, ImageBitmapConfig.Argb8888, hasAlpha = false)
                CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(img), Size(size.w.toFloat(), size.h.toFloat())) {
                    drawRect(bg)
                    drawImage(src.asImageBitmap(), IntOffset(crop.left, crop.top), IntSize(crop.w, crop.h), IntOffset.Zero, IntSize(size.w, size.h), filterQuality = FilterQuality.Low)
                    HeroShades(bg).draw(this)
                }
                finish(img)
            } }
        } ?: return null
        heroCache.put(key, out)
        return out
    }

    /**
     * T-318e: a hardware copy of the baked bitmap (API 26 and newer), made on the bake thread, so the render thread does not upload the
     * texture on the first frame it is drawn. The copy lives outside the Java heap; the software bitmap is freed. On any failure the
     * software bitmap stays (the old way).
     */
    private fun finish(img: ImageBitmap): ImageBitmap {
        val sw = img.asAndroidBitmap()
        if (HomeFrameLogic.hardwareCopy(android.os.Build.VERSION.SDK_INT, !BbSwitch.off(BillboardPerfLogic.NO_HW_BITMAP))) {
            val hw = runCatching { sw.copy(Bitmap.Config.HARDWARE, false) }.getOrNull()
            if (hw != null) { sw.recycle(); return hw.asImageBitmap() }
        }
        sw.prepareToDraw()
        return img
    }

    private fun render(src: Bitmap, windowW: Int, windowH: Int, cinema: Boolean, readShade: Boolean, dim: Float, bg: Color, small: Boolean, half: Boolean = false): ImageBitmap {
        val size = BillboardBakeLogic.bakeSize(windowW, windowH, src.width, small, half)
        val crop = BillboardBakeLogic.cropRect(src.width, src.height, size.w, size.h, if (cinema) 0.5f else if (SidebarWidthLogic.isRtl(Lang.code())) 0f else 1f, if (cinema) 0.5f else 0f)
        val out = ImageBitmap(size.w, size.h, ImageBitmapConfig.Argb8888, hasAlpha = false)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(out), Size(size.w.toFloat(), size.h.toFloat())) {
            drawRect(bg)
            drawImage(src.asImageBitmap(), IntOffset(crop.left, crop.top), IntSize(crop.w, crop.h), IntOffset.Zero, IntSize(size.w, size.h), filterQuality = FilterQuality.Low)
            BillboardShades(bg, cinema, readShade, dim).draw(this, 1f)
        }
        return finish(out)
    }
}

/**
 * T-294: the baked pictures on screen. [cur] is the picture of the shown title (null: none, e.g. a live channel); while a title changes,
 * [prev] is the one before and [t] runs from 0 to 1 (same length and curve as the `Crossfade` before). The old picture stays until the new
 * one is baked: [show] is called only with a finished bitmap.
 *
 * T-579: a fade runs in a job of the deck, not in the effect that asked for it. The next title cancels that effect, and the half-done mix
 * of two pictures stayed until its own picture was baked. The job ends with the page ([RememberObserver]), so use it with `remember`.
 */
@Stable
class BakedDeck : RememberObserver {
    var cur by mutableStateOf<ImageBitmap?>(null)
        private set
    var prev by mutableStateOf<ImageBitmap?>(null)
        private set
    val t = Animatable(1f)

    private val job = SupervisorJob()
    private var fade: Job? = null
    /** The picture asked for last: [cur], or about to be. */
    private var wanted: ImageBitmap? = null

    /** Shows [img] and returns at once; the fade goes on by itself. The picture shown already changes nothing. */
    suspend fun show(img: ImageBitmap?, fadeMs: Int) {
        if (img === wanted) return
        wanted = img
        val before = fade
        // the frame clock and the thread of the caller, but not its life
        fade = CoroutineScope(currentCoroutineContext().minusKey(Job) + job).launch(start = CoroutineStart.UNDISPATCHED) {
            before?.cancelAndJoin()   // from here to the first step of the fade nothing waits, so no frame shows a wrong mix
            prev = cur
            cur = img
            if (fadeMs > 0 && prev != null) {
                t.snapTo(0f)
                t.animateTo(1f, tween(fadeMs))
            } else t.snapTo(1f)
            prev = null
        }
    }

    override fun onRemembered() = Unit
    override fun onForgotten() = job.cancel()
    override fun onAbandoned() = job.cancel()
}

/**
 * T-296: lets the root background know that the billboard paints a rect opaque. [BakedBackdrop] sets [covers] while it is composed; the root
 * background asks it in its draw step. The answer reads Compose states (fade, hole, pictures), so it is right for the frame being drawn.
 *
 * T-470: [covers] itself is a Compose state too. The root keeps what it last drew until a state it read changes, and the window has no
 * background of its own: with a plain field, a billboard that left a page inside its own layer (`screenEnter`) never made the root
 * fill again, so old pages stayed on the screen under the next ones.
 */
object BillboardCover {
    var covers by mutableStateOf<((androidx.compose.ui.geometry.Rect) -> Boolean)?>(null)
}
