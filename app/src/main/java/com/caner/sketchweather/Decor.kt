package com.caner.sketchweather

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.min

/** Her widget'a uygulanabilen ortak görünüm katmanı: ek zemin, köşe, çerçeve. */
object Decor {
    val BG_NAMES = arrayOf("Tasarımın kendi zemini", "Düz renk", "Degrade", "Havaya göre (detaylı)", "Gökyüzü resmi", "Kağıt dokusu", "Doku", "Hazır degrade", "Havaya göre (sade)")
    val TEX_NAMES = arrayOf("Kara tahta", "Yeşil tahta", "Beton", "Kraft kağıt", "Ahşap", "Beyaz mermer", "Siyah mermer", "Keten", "Karbon", "Deri",
        "Yağlı boya koyu", "Yağlı boya açık", "Yağlı boya bordo", "Duman koyu", "Duman açık", "Duman bordo")
    private val TEX = intArrayOf(R.drawable.bg_slate, R.drawable.bg_green, R.drawable.bg_concrete, R.drawable.bg_kraft, R.drawable.bg_wood,
        R.drawable.bg_marble, R.drawable.bg_marble_k, R.drawable.bg_linen, R.drawable.bg_carbon, R.drawable.bg_leather,
        R.drawable.tex_paint_dark, R.drawable.tex_paint_light, R.drawable.tex_paint_bordo, R.drawable.tex_smoke_dark, R.drawable.tex_smoke_light, R.drawable.tex_smoke_bordo)
    /** Açık dokular: yazılar koyu olmalı. */
    val TEX_LIGHT = setOf(2, 3, 5, 7, 11, 14)
    val TONE_NAMES = arrayOf("Doğal", "Koyulaştır", "Açıklaştır", "Renk tonu")
    fun tex(c: Context) = Cfg.int(c, "ubgTex", 0).coerceIn(0, TEX.size - 1)
    fun tone(c: Context) = Cfg.int(c, "ubgTone", 0).coerceIn(0, TONE_NAMES.size - 1)
    fun texRes(i: Int) = TEX[i.coerceIn(0, TEX.size - 1)]
    /** Hazır degradeler: (adı, üst-sol, alt-sağ, ışıma rengi). */
    private class G(val name: String, val a: Int, val b: Int, val glow: Int)
    private val GRADS = arrayOf(
        G("Gece", 0xFF141E30.toInt(), 0xFF243B55.toInt(), 0x334A6FA5), G("Okyanus", 0xFF0F2027.toInt(), 0xFF2C5364.toInt(), 0x3346A6B8),
        G("Gece yarısı", 0xFF0F0C29.toInt(), 0xFF302B63.toInt(), 0x33806CD8), G("Kömür", 0xFF0E0E10.toInt(), 0xFF1F1F25.toInt(), 0x22FFFFFF),
        G("Grafit", 0xFF232526.toInt(), 0xFF414345.toInt(), 0x22FFFFFF), G("Gökyüzü", 0xFF2F80ED.toInt(), 0xFF56CCF2.toInt(), 0x44FFFFFF),
        G("Gün batımı", 0xFFEE6E5A.toInt(), 0xFFF7B267.toInt(), 0x55FFE2A8), G("Mercan", 0xFFFF6A88.toInt(), 0xFFFF9A8B.toInt(), 0x44FFE0D0),
        G("Lavanta", 0xFF8E7CC3.toInt(), 0xFFE5B8D9.toInt(), 0x44FFFFFF), G("Orman", 0xFF134E5E.toInt(), 0xFF5E9E6E.toInt(), 0x33C8F0B0),
        G("Zümrüt", 0xFF0B3D2E.toInt(), 0xFF1F7A5A.toInt(), 0x3378E0B0), G("Bordo-altın", 0xFF4A0818.toInt(), 0xFF8E1430.toInt(), 0x44FDB912),
        G("Buz", 0xFFDCE7F7.toInt(), 0xFFB9CBE6.toInt(), 0x66FFFFFF), G("Kum", 0xFFF3E7D3.toInt(), 0xFFD9C3A5.toInt(), 0x66FFFFFF),
        G("Şampanya", 0xFFF7EFE3.toInt(), 0xFFE6D2B0.toInt(), 0x66FFFFFF), G("Şafak", 0xFFFFDDE1.toInt(), 0xFFEE9CA7.toInt(), 0x66FFFFFF))
    val GRAD_NAMES = GRADS.map { it.name }.toTypedArray()
    /** Açık degradeler (yazılar koyu seçilmeli). */
    val GRAD_LIGHT = setOf(12, 13, 14, 15)
    fun grad(c: Context) = Cfg.int(c, "ubgGrad", 0).coerceIn(0, GRADS.size - 1)
    fun drawGrad(cv: Canvas, r: RectF, i: Int) {
        val g = GRADS[i.coerceIn(0, GRADS.size - 1)]
        cv.drawRect(r, Paint().apply { shader = LinearGradient(r.left, r.top, r.right, r.bottom, g.a, g.b, Shader.TileMode.CLAMP) })
        val s = maxOf(r.width(), r.height())
        cv.drawRect(r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(r.left + r.width() * .22f, r.top + r.height() * .1f, s * .7f, g.glow, g.glow and 0x00FFFFFF, Shader.TileMode.CLAMP)
        })
    }
    /** Havaya göre sade degrade (süssüz): her hava durumu ve gece/gündüz kendi renginde. */
    fun atmos(cv: Canvas, r: RectF, w: Weather?, alpha: Int = 255) {
        val idx = if (w != null) WeatherRepo.iconIndex(w.code, w.isDay) else 2
        val (top, bot, glow) = when (idx) {
            0 -> Triple(0xFF2D7FD3.toInt(), 0xFF7DBDF0.toInt(), 0x66FFE9A8)
            1 -> Triple(0xFF0B1026.toInt(), 0xFF2B3A6B.toInt(), 0x33B8C8FF)
            2 -> Triple(0xFF4C8ACB.toInt(), 0xFF9DC2E6.toInt(), 0x44FFF0C8)
            3 -> Triple(0xFF151D38.toInt(), 0xFF3A4A72.toInt(), 0x33B8C8FF)
            4 -> Triple(0xFF5E6E84.toInt(), 0xFF97A4B5.toInt(), 0x33FFFFFF)
            5 -> Triple(0xFF707B88.toInt(), 0xFFAAB3BD.toInt(), 0x33FFFFFF)
            6, 7 -> Triple(0xFF34465F.toInt(), 0xFF637B98.toInt(), 0x2299C4FF)
            8 -> Triple(0xFF61789A.toInt(), 0xFF9EB2CC.toInt(), 0x44FFFFFF)
            else -> Triple(0xFF26213C.toInt(), 0xFF4B4369.toInt(), 0x33C8A8FF)
        }
        val lay = if (alpha < 255) cv.saveLayerAlpha(r, alpha) else -1
        cv.drawRect(r, Paint().apply { shader = LinearGradient(r.left, r.top, r.right * .4f + r.left * .6f, r.bottom, top, bot, Shader.TileMode.CLAMP) })
        val s = maxOf(r.width(), r.height())
        cv.drawRect(r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(r.left + r.width() * .2f, r.top + r.height() * .15f, s * .6f, glow, glow and 0x00FFFFFF, Shader.TileMode.CLAMP)
        })
        if (lay >= 0) cv.restoreToCount(lay)
    }

    val SWATCH_NAMES = arrayOf("Gece", "Lacivert", "Mor", "Orman", "Kahve", "Bordo", "Grafit", "Siyah")
    private val SWATCH = intArrayOf(0xFF1E222B.toInt(), 0xFF22345A.toInt(), 0xFF3A2C5C.toInt(), 0xFF1D4038.toInt(),
        0xFF4A3426.toInt(), 0xFF5A1F2E.toInt(), 0xFF3A3F48.toInt(), 0xFF000000.toInt())
    val RADIUS_NAMES = arrayOf("Keskin", "Yumuşak", "Yuvarlak", "Ekstra yuvarlak")
    private val RADIUS = floatArrayOf(6f, 16f, 26f, 44f)
    val FRAME_NAMES = arrayOf("Yok", "İnce", "Kalın")
    val FRAME_COLOR_NAMES = arrayOf("Beyaz", "Siyah", "Vurgu rengi", "Altın")

    fun mode(c: Context) = Cfg.int(c, "ubg", 0).coerceIn(0, BG_NAMES.size - 1)
    fun swatch(c: Context) = Cfg.int(c, "ubgColor", 0).coerceIn(0, SWATCH.size - 1)
    fun op(c: Context) = Cfg.int(c, "ubgOp", 85).coerceIn(0, 100)
    fun radius(c: Context) = Cfg.int(c, "ubgRad", 2).coerceIn(0, RADIUS.size - 1)
    fun frame(c: Context) = Cfg.int(c, "ubgFrame", 0).coerceIn(0, FRAME_NAMES.size - 1)
    fun frameColor(c: Context) = Cfg.int(c, "ubgFrameCol", 0).coerceIn(0, FRAME_COLOR_NAMES.size - 1)
    val SHAPE_NAMES = arrayOf("Dikdörtgen", "Kurabiye", "Çiçek", "Kemer", "Hap", "Kesik köşe", "Damla", "Bilet")
    fun shape(c: Context) = Cfg.int(c, "ubgShape", 0).coerceIn(0, SHAPE_NAMES.size - 1)
    fun active(c: Context) = mode(c) > 0 || frame(c) > 0 || shape(c) > 0

    /** Widget silüeti (Material 3 Expressive esinli şekiller). */
    fun shapePath(kind: Int, r: RectF, rad: Float): Path {
        val m = min(r.width(), r.height())
        return when (kind) {
            1, 2 -> {
                val base = Path().apply { val rr = m * (if (kind == 1) .22f else .3f); addRoundRect(r, rr, rr, Path.Direction.CW) }
                val pm = android.graphics.PathMeasure(base, true); val len = pm.length
                val n = maxOf(8, (len / (m * (if (kind == 1) .2f else .42f))).toInt())
                val amp = m * (if (kind == 1) .028f else .055f)
                val out = Path(); val pos = FloatArray(2); val tan = FloatArray(2)
                val steps = n * 16
                for (i in 0..steps) {
                    val d = len * i / steps; pm.getPosTan(d, pos, tan)
                    val off = amp * (1 - kotlin.math.cos(2 * Math.PI * n * i / steps).toFloat()) / 2
                    // saat yönündeki yolda içeri bakan normal: (-tan.y, tan.x)
                    val nx = pos[0] - tan[1] * off; val ny = pos[1] + tan[0] * off
                    if (i == 0) out.moveTo(nx, ny) else out.lineTo(nx, ny)
                }
                out.close(); out
            }
            3 -> Path().apply { val big = min(m / 2, r.width() / 2); val sm = m * .1f
                addRoundRect(r, floatArrayOf(big, big, big, big, sm, sm, sm, sm), Path.Direction.CW) }
            4 -> Path().apply { addRoundRect(r, m / 2, m / 2, Path.Direction.CW) }
            5 -> { val ch = m * .22f
                val p = Path().apply { moveTo(r.left + ch, r.top); lineTo(r.right - ch, r.top); lineTo(r.right, r.top + ch); lineTo(r.right, r.bottom - ch)
                    lineTo(r.right - ch, r.bottom); lineTo(r.left + ch, r.bottom); lineTo(r.left, r.bottom - ch); lineTo(r.left, r.top + ch); close() }
                val o = Path(); Paint().apply { pathEffect = android.graphics.CornerPathEffect(m * .08f) }.getFillPath(p, o); o }
            6 -> Path().apply { val big = m * .42f; val sm = m * .06f
                addRoundRect(r, floatArrayOf(big, big, big, big, sm, sm, big, big), Path.Direction.CW) }
            7 -> { val p = Path().apply { addRoundRect(r, m * .12f, m * .12f, Path.Direction.CW) }
                val nr = m * .09f
                p.op(Path().apply { addCircle(r.left, r.centerY(), nr, Path.Direction.CW); addCircle(r.right, r.centerY(), nr, Path.Direction.CW) }, Path.Op.DIFFERENCE); p }
            else -> Path().apply { addRoundRect(r, rad, rad, Path.Direction.CW) }
        }
    }

    /** Kaynak görselin arkasına zemin, önüne çerçeve ekler. */
    fun decorate(c: Context, w: Weather?, src: Bitmap): Bitmap {
        if (!active(c)) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val k = 2.5f
        val r = RectF(3 * k, 3 * k, src.width - 3 * k, src.height - 3 * k)
        val rad = min(RADIUS[radius(c)] * k, min(r.width(), r.height()) / 2)
        val clip = shapePath(shape(c), r, rad)
        if (mode(c) > 0) {
            val layer = cv.saveLayerAlpha(0f, 0f, out.width.toFloat(), out.height.toFloat(), (op(c) * 2.55f).toInt())
            cv.save(); cv.clipPath(clip)
            drawBg(c, cv, r, w)
            cv.restore()
            cv.restoreToCount(layer)
        }
        cv.drawBitmap(src, 0f, 0f, null)
        if (shape(c) > 0) {
            val mask = Bitmap.createBitmap(out.width, out.height, Bitmap.Config.ALPHA_8)
            Canvas(mask).drawPath(clip, Paint(Paint.ANTI_ALIAS_FLAG))
            cv.drawBitmap(mask, 0f, 0f, Paint().apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN) })
            mask.recycle()
        }
        if (frame(c) > 0) {
            val col = when (frameColor(c)) { 1 -> Color.BLACK; 2 -> Palette.get(c).accentLight; 3 -> 0xFFE3B65A.toInt(); else -> Color.WHITE }
            cv.drawPath(clip, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = if (frame(c) == 1) 1.2f * k else 3f * k
                color = col; alpha = if (frame(c) == 1) 140 else 220
            })
        }
        return out
    }

    /** Sadece zemin (yazı olmayan klasik düzenlerin arka planı için). */
    fun backgroundOnly(c: Context, w: Weather?, wdp: Int, hdp: Int): Bitmap {
        val k = 2.5f
        val b = Bitmap.createBitmap((wdp.coerceIn(60, 560) * k).toInt(), (hdp.coerceIn(40, 420) * k).toInt(), Bitmap.Config.ARGB_8888)
        return decorate(c, w, b)
    }

    private fun drawBg(c: Context, cv: Canvas, r: RectF, w: Weather?) {
        val base = SWATCH[swatch(c)]
        when (mode(c)) {
            1 -> cv.drawRect(r, Paint().apply { color = base })
            2 -> {
                val acc = Palette.get(c).accent
                cv.drawRect(r, Paint().apply { shader = LinearGradient(r.left, r.top, r.right, r.bottom, base, Color.argb(255, (Color.red(acc) * .7f).toInt(), (Color.green(acc) * .7f).toInt(), (Color.blue(acc) * .7f).toInt()), Shader.TileMode.CLAMP) })
            }
            3 -> weather(cv, r, w)
            4 -> sky(c, cv, r, w)
            6 -> texture(c, cv, r)
            7 -> drawGrad(cv, r, grad(c))
            8 -> atmos(cv, r, w)
            else -> {
                cv.drawRect(r, Paint().apply { color = base })
                Origami.meshOn(cv, r, 31, 5, 1.2f)
            }
        }
    }

    private var texCache: Pair<Int, Bitmap>? = null
    private fun texture(c: Context, cv: Canvas, r: RectF) {
        val id = TEX[tex(c)]
        val b = texCache?.takeIf { it.first == id }?.second ?: try {
            BitmapFactory.decodeResource(c.resources, id, BitmapFactory.Options().apply { inScaled = false }).also { texCache = id to it }
        } catch (e: Exception) { null } ?: return
        val sc = maxOf(r.width() / b.width, r.height() / b.height)
        val dw = b.width * sc; val dh = b.height * sc
        cv.drawBitmap(b, null, RectF(r.centerX() - dw / 2, r.centerY() - dh / 2, r.centerX() + dw / 2, r.centerY() + dh / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        when (tone(c)) {
            1 -> cv.drawRect(r, Paint().apply { color = 0x66000000 })
            2 -> cv.drawRect(r, Paint().apply { color = 0x66FFFFFF })
            3 -> cv.drawRect(r, Paint().apply { color = SWATCH[swatch(c)]; alpha = 120 })
        }
    }

    private fun rnd(seed: Int): () -> Float { var x = seed.toLong(); return { x = (x * 16807) % 2147483647; x / 2147483647f } }

    /** Havaya göre detaylı zemin: degrade gökyüzü + duruma özel öğeler. */
    private fun weather(cv: Canvas, r: RectF, w: Weather?) {
        val idx = if (w != null) WeatherRepo.iconIndex(w.code, w.isDay) else 4
        val (top, bot) = when (idx) {
            0 -> Pair(0xFF2E7BD6.toInt(), 0xFFF2A65A.toInt())
            1 -> Pair(0xFF0B1230.toInt(), 0xFF283B78.toInt())
            2 -> Pair(0xFF3C86DA.toInt(), 0xFF8EC2F0.toInt())
            3 -> Pair(0xFF111A3D.toInt(), 0xFF34477E.toInt())
            4 -> Pair(0xFF4B5868.toInt(), 0xFF7F8B9C.toInt())
            5 -> Pair(0xFF5F6975.toInt(), 0xFF98A2AE.toInt())
            6, 7 -> Pair(0xFF1E2C47.toInt(), 0xFF4B6385.toInt())
            8 -> Pair(0xFF5A7392.toInt(), 0xFF9DB4CF.toInt())
            else -> Pair(0xFF1B1430.toInt(), 0xFF4A3970.toInt())
        }
        cv.drawRect(r, Paint().apply { shader = LinearGradient(0f, r.top, 0f, r.bottom, top, bot, Shader.TileMode.CLAMP) })
        val s = min(r.width(), r.height())
        val rn = rnd(idx * 101 + 7)
        val soft = Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(s * .08f, BlurMaskFilter.Blur.NORMAL) }
        fun cloud(cx: Float, cy: Float, sz: Float, a: Int) {
            soft.color = Color.argb(a, 255, 255, 255)
            cv.drawOval(RectF(cx - sz, cy - sz * .35f, cx + sz, cy + sz * .35f), soft)
            cv.drawCircle(cx - sz * .3f, cy - sz * .25f, sz * .38f, soft)
            cv.drawCircle(cx + sz * .25f, cy - sz * .32f, sz * .45f, soft)
        }
        fun stars(n: Int) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            repeat(n) {
                p.color = Color.WHITE; p.alpha = (90 + rn() * 165).toInt()
                cv.drawCircle(r.left + rn() * r.width(), r.top + rn() * r.height() * .7f, s * (.004f + rn() * .007f), p)
            }
        }
        when (idx) {
            0 -> {
                cv.drawCircle(r.right - s * .18f, r.top + s * .2f, s * .55f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(r.right - s * .18f, r.top + s * .2f, s * .55f, intArrayOf(0xCCFFF1C0.toInt(), 0x66FFC870, 0x00FFC870), floatArrayOf(0f, .35f, 1f), Shader.TileMode.CLAMP)
                })
                cv.drawCircle(r.right - s * .18f, r.top + s * .2f, s * .08f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF4D6.toInt() })
            }
            1 -> { stars(70); cv.drawCircle(r.right - s * .2f, r.top + s * .2f, s * .3f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(r.right - s * .2f, r.top + s * .2f, s * .3f, 0x55B8C8FF, 0x00B8C8FF, Shader.TileMode.CLAMP) })
                   cv.drawCircle(r.right - s * .2f, r.top + s * .2f, s * .055f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF4EBCF.toInt() }) }
            2 -> { cv.drawCircle(r.right - s * .15f, r.top + s * .18f, s * .4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(r.right - s * .15f, r.top + s * .18f, s * .4f, 0x99FFE9B0.toInt(), 0x00FFE9B0, Shader.TileMode.CLAMP) })
                   cloud(r.left + r.width() * .3f, r.bottom - s * .2f, s * .45f, 150); cloud(r.right - r.width() * .25f, r.bottom - s * .12f, s * .5f, 170) }
            3 -> { stars(40); cloud(r.left + r.width() * .35f, r.bottom - s * .18f, s * .45f, 80); cloud(r.right - r.width() * .2f, r.bottom - s * .1f, s * .5f, 90) }
            4 -> for (i in 0 until 4) cloud(r.left + r.width() * (.15f + i * .25f), r.top + s * (.25f + (i % 2) * .4f), s * .5f, 70)
            5 -> {
                val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(s * .06f, BlurMaskFilter.Blur.NORMAL); color = 0x55FFFFFF }
                for (i in 0 until 5) cv.drawRect(r.left - 20, r.top + r.height() * (.15f + i * .18f), r.right + 20, r.top + r.height() * (.2f + i * .18f), band)
            }
            6, 7 -> {
                cloud(r.left + r.width() * .3f, r.top + s * .1f, s * .6f, 60); cloud(r.right - r.width() * .3f, r.top + s * .05f, s * .6f, 50)
                val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = s * .006f; strokeCap = Paint.Cap.ROUND }
                repeat(if (idx == 6) 40 else 90) {
                    val x = r.left + rn() * r.width(); val y = r.top + rn() * r.height(); val l = s * (.04f + rn() * .06f)
                    rp.color = Color.argb((60 + rn() * 80).toInt(), 200, 220, 255)
                    cv.drawLine(x, y, x - l * .3f, y + l, rp)
                }
            }
            8 -> { val p = Paint(Paint.ANTI_ALIAS_FLAG); repeat(80) { p.color = Color.WHITE; p.alpha = (120 + rn() * 130).toInt()
                    cv.drawCircle(r.left + rn() * r.width(), r.top + rn() * r.height(), s * (.006f + rn() * .012f), p) } }
            else -> {
                cloud(r.left + r.width() * .4f, r.top + s * .1f, s * .7f, 45)
                val bolt = Path().apply {
                    val bx = r.left + r.width() * .72f; val by = r.top + r.height() * .15f; val u = s * .3f
                    moveTo(bx, by); lineTo(bx - u * .35f, by + u * .55f); lineTo(bx - u * .05f, by + u * .55f)
                    lineTo(bx - u * .3f, by + u * 1.1f); lineTo(bx + u * .25f, by + u * .4f); lineTo(bx - u * .02f, by + u * .4f); close()
                }
                cv.drawPath(bolt, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x40FFD86A; maskFilter = BlurMaskFilter(s * .02f, BlurMaskFilter.Blur.NORMAL) })
            }
        }
    }

    private val SKY = intArrayOf(R.drawable.sky_sun, R.drawable.sky_moon, R.drawable.sky_partly, R.drawable.sky_partly_night,
        R.drawable.sky_cloud, R.drawable.sky_fog, R.drawable.sky_rain, R.drawable.sky_rain, R.drawable.sky_snow, R.drawable.sky_storm)

    private fun sky(c: Context, cv: Canvas, r: RectF, w: Weather?) {
        val idx = if (w != null) WeatherRepo.iconIndex(w.code, w.isDay) else 2
        try {
            val b = BitmapFactory.decodeResource(c.resources, SKY[idx])
            val sc = maxOf(r.width() / b.width, r.height() / b.height)
            val dw = b.width * sc; val dh = b.height * sc
            cv.drawBitmap(b, null, RectF(r.centerX() - dw / 2, r.centerY() - dh / 2, r.centerX() + dw / 2, r.centerY() + dh / 2), Paint(Paint.FILTER_BITMAP_FLAG))
            cv.drawRect(r, Paint().apply { color = 0x40000000 })
        } catch (e: Exception) { weather(cv, r, w) }
    }
}
