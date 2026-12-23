package com.caner.sketchweather

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/** Origami hava widget'ları: katlanmış kağıt zemin ve origami ikonlar. */
object Origami {
    const val CARD = 0; const val STRIP = 1; const val SQUARE = 2; const val DIAG = 3
    val PAPER_NAMES = arrayOf("Koyu kağıt", "Krem kağıt", "Havaya göre", "Şeffaf", "Defter kağıdı", "Yırtık karton", "Ataçlı kağıt", "Bantlı not", "Kareli defter")
    const val ICON_SET = 15
    private val tr = Locale("tr", "TR")

    fun paper(c: Context) = Cfg.int(c, "paperColor", 0).coerceIn(0, PAPER_NAMES.size - 1)

    private fun lum(col: Int) = (.299 * Color.red(col) + .587 * Color.green(col) + .114 * Color.blue(col)) / 255.0

    private fun icon(c: Context, code: Int, day: Boolean): Int {
        val id = Cfg.current()
        val p = WeatherRepo.prefs(c)
        return if (tone(c, null).paperKind == Paper.CLIP) Style.iconPref(c, 47, 0, code, day) else Style.iconPref(c, 0, 1, code, day)
    }

    private class Tone(val bg: Int?, val ink: Int, val sub: Int, val shadow: Boolean, val ruled: Boolean = false, val paperKind: Int = 0)

    private fun tone(c: Context, w: Weather?): Tone {
        val op = Style.opacity(c) / 100f
        fun a(col: Int) = Color.argb((255 * op).toInt(), Color.red(col), Color.green(col), Color.blue(col))
        val light = paper(c) == 1 || paper(c) >= 4
        Ink.setBg(when (paper(c)) {
            0 -> Color.rgb(43, 49, 60); 1 -> Color.rgb(239, 230, 214); 4 -> Color.rgb(251, 250, 244); 5 -> Color.rgb(196, 158, 108)
            6, 8 -> Color.rgb(250, 249, 245); 7 -> Color.rgb(253, 240, 178); 2 -> WeatherRepo.conditionColor(w).first; else -> null
        })
        // açık kağıtta açık renkli yazı seçiliyse okunmaz: koyu yazıya geç
        val tc = Style.textColor(c)?.let { if (light && lum(it) > .6) null else it }
        fun subOf(def: Int) = Ink.get(c, Ink.SUB) ?: tc?.let { Color.argb(200, Color.red(it), Color.green(it), Color.blue(it)) } ?: def
        return when (paper(c)) {
            1 -> Tone(a(Color.rgb(239, 230, 214)), tc ?: Color.rgb(42, 38, 34), subOf(Color.rgb(107, 98, 88)), false)
            4 -> Tone(a(Color.rgb(251, 250, 244)), tc ?: Color.rgb(30, 42, 74), subOf(Color.rgb(96, 104, 124)), false, true)
            2 -> {
                val (cc, _) = WeatherRepo.conditionColor(w)
                val dk = Color.rgb((Color.red(cc) * .72f).toInt(), (Color.green(cc) * .72f).toInt(), (Color.blue(cc) * .72f).toInt())
                Tone(a(dk), tc ?: Color.WHITE, subOf(Color.rgb(220, 226, 236)), false)
            }
            3 -> Tone(null, tc ?: Color.WHITE, subOf(Color.rgb(226, 230, 238)), true)
            5, 6, 7 -> { val (i1, i2) = Paper.ink(paper(c)); Tone(null, tc ?: i1, subOf(i2), false, false, paper(c)) }
            8 -> Tone(null, tc ?: Color.rgb(30, 34, 52), subOf(Color.rgb(84, 92, 116)), false, false, Paper.CLIP)
            else -> Tone(a(Color.rgb(43, 49, 60)), tc ?: Color.WHITE, subOf(Color.rgb(201, 208, 219)), false)
        }
    }

    /** Düşük poligonlu kat dokusu: sol üstten ışık alan açık/koyu üçgenler. */
    private fun mesh(cv: Canvas, r: RectF, seed: Int, n: Int, k: Float) {
        var x = seed.toLong().coerceAtLeast(1)
        fun rnd(): Float { x = (x * 16807) % 2147483647; return x / 2147483647f }
        val nx = maxOf(2, (n * r.width() / r.height()).toInt())
        val pts = Array((n + 1) * (nx + 1)) { FloatArray(2) }
        for (j in 0..n) for (i in 0..nx) {
            val edge = i == 0 || j == 0 || i == nx || j == n
            pts[j * (nx + 1) + i][0] = r.left + i * r.width() / nx + if (edge) 0f else (rnd() - .5f) * r.width() / nx * .7f
            pts[j * (nx + 1) + i][1] = r.top + j * r.height() / n + if (edge) 0f else (rnd() - .5f) * r.height() / n * .7f
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        for (j in 0 until n) for (i in 0 until nx) {
            val a = pts[j * (nx + 1) + i]; val b = pts[j * (nx + 1) + i + 1]; val cc = pts[(j + 1) * (nx + 1) + i]; val d = pts[(j + 1) * (nx + 1) + i + 1]
            val tris = if (rnd() > .5f) listOf(arrayOf(a, b, d), arrayOf(a, d, cc)) else listOf(arrayOf(a, b, cc), arrayOf(b, d, cc))
            for (t in tris) {
                val cx = (t[0][0] + t[1][0] + t[2][0]) / 3; val cy = (t[0][1] + t[1][1] + t[2][1]) / 3
                val v = ((1 - (cx - r.left) / r.width()) * .4f + (1 - (cy - r.top) / r.height()) * .6f - .5f) * .3f * k + (rnd() - .5f) * .2f * k
                p.color = if (v > 0) Color.WHITE else Color.BLACK
                p.alpha = (min(.38f, abs(v)) * 255).toInt()
                path.reset(); path.moveTo(t[0][0], t[0][1]); path.lineTo(t[1][0], t[1][1]); path.lineTo(t[2][0], t[2][1]); path.close()
                cv.drawPath(path, p)
            }
        }
    }

    /** Defter kağıdı: mavi yatay çizgiler ve kırmızı kenar boşluğu çizgisi. */
    private fun ruled(cv: Canvas, r: RectF, a: Float) {
        val step = maxOf(18f, r.height() / 7f)
        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(122, 160, 214); alpha = (150 * a).toInt(); strokeWidth = 2f }
        var y = r.top + step * 1.2f
        while (y < r.bottom) { cv.drawLine(r.left, y, r.right, y, lp); y += step }
        cv.drawLine(r.left + r.width() * .08f, r.top, r.left + r.width() * .08f, r.bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 104, 104); alpha = (170 * a).toInt(); strokeWidth = 2.5f })
    }

    fun meshOn(cv: Canvas, r: RectF, seed: Int, n: Int, k: Float) = mesh(cv, r, seed, n, k)

    private fun card(cv: Canvas, r: RectF, rad: Float, t: Tone, seed: Int) {
        val bg = t.bg ?: return
        val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg; setShadowLayer(rad * .3f, 0f, rad * .15f, 0x80000000.toInt()) }
        cv.drawRoundRect(r, rad, rad, sh)
        val clip = Path().apply { addRoundRect(r, rad, rad, Path.Direction.CW) }
        cv.save(); cv.clipPath(clip)
        if (t.ruled) ruled(cv, r, Color.alpha(bg) / 255f)
        mesh(cv, r, seed, 6, (if (t.ruled) 1.2f else 1.8f) * Color.alpha(bg) / 255f)
        // ana kat: köşegen boyunca açık ve koyu iki yüz + kat izi
        val a = Color.alpha(bg) / 255f
        val tri1 = Path().apply { moveTo(r.left, r.top); lineTo(r.right, r.top); lineTo(r.left, r.bottom); close() }
        val tri2 = Path().apply { moveTo(r.right, r.top); lineTo(r.right, r.bottom); lineTo(r.left, r.bottom); close() }
        cv.drawPath(tri1, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = (30 * a).toInt() })
        cv.drawPath(tri2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; alpha = (40 * a).toInt() })
        cv.drawLine(r.right, r.top, r.left, r.bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; alpha = (70 * a).toInt(); strokeWidth = 2.5f })
        cv.drawLine(r.right - 2f, r.top + 2f, r.left + 2f, r.bottom - 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = (45 * a).toInt(); strokeWidth = 1.5f })
        // ikinci, daha yumuşak kat
        cv.drawLine(r.left, r.top + r.height() * .35f, r.right, r.top + r.height() * .55f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; alpha = (35 * a).toInt(); strokeWidth = 2f })
        cv.restore()
    }

    private fun txt(tf: android.graphics.Typeface, size: Float, col: Int, t: Tone, al: Paint.Align = Paint.Align.LEFT) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = size * Combo.textMul; color = col; textAlign = al
            if (t.shadow) setShadowLayer(size * .08f, 0f, size * .04f, 0x99000000.toInt())
            Ink.shadowOverride(this)
        }

    private fun pin(c: Context, cv: Canvas, x: Float, base: Float, s: Float): Float {
        try {
            val d = c.getDrawable(R.drawable.pin)!!.mutate(); d.setTint(0xFFFFB03C.toInt())
            d.setBounds(x.toInt(), (base - s * .95f).toInt(), (x + s).toInt(), (base + s * .05f).toInt()); d.draw(cv)
        } catch (e: Exception) { }
        return x + s * 1.15f
    }

    /** Gerçek kağıt fotoğrafı üzerinde referans düzen: ikon | derece·durum·Y/D·hissedilen | konum·saat·tarih, altta 3 gün. */
    private fun noteCard(c: Context, cv: Canvas, w: Weather?, pr: RectF, t: Tone, tf: android.graphics.Typeface, cf: android.graphics.Typeface, now: Date, city: String, temp: String, desc: String, ic: Int) {
        val PW = pr.width(); val PH = pr.height()
        val kareli = paper(c) == 8
        val bl = .01f; val bw = if (kareli) .985f else .98f; val bt = if (kareli) .102f else .178f; val bh = if (kareli) .885f else .787f
        fun X(rx: Float) = pr.left + PW * (bl + (rx - 125f) / 1405f * bw)
        fun Y(ry: Float) = pr.top + PH * (bt + (ry - 225f) / 575f * bh)
        fun F(px: Float) = PH * bh * px / 575f
        // kurşun kalemle çizilmiş gibi: hafif titrek, iki geçişli, grafit tonunda çizgi
        val gr = Color.rgb((Color.red(t.ink) + 70) / 2, (Color.green(t.ink) + 70) / 2, (Color.blue(t.ink) + 78) / 2)
        fun pencil(x0: Float, y0: Float, x1: Float, y1: Float) {
            val rnd = java.util.Random((x0 * 31 + y0 * 7 + x1).toLong())
            val len = kotlin.math.hypot(x1 - x0, y1 - y0); val n = (len / F(16f)).toInt().coerceAtLeast(2)
            val nx = -(y1 - y0) / len; val ny = (x1 - x0) / len
            for (pass in 0..1) {
                val p = Path(); var off = 0f
                for (i in 0..n) {
                    val k = i / n.toFloat(); off = off * .6f + (rnd.nextFloat() - .5f) * F(2.2f)
                    val o = off + if (pass == 1) F(1.4f) else 0f
                    val px = x0 + (x1 - x0) * k + nx * o; val py = y0 + (y1 - y0) * k + ny * o
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                cv.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = gr; alpha = if (pass == 0) 175 else 70
                    strokeWidth = F(if (pass == 0) 2.6f else 1.6f); strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND })
            }
        }
        pencil(X(828f), Y(385f), X(831f), Y(602f))
        pencil(X(245f), Y(636f), X(1480f), Y(631f))
        pencil(X(655f), Y(680f), X(656f), Y(738f)); pencil(X(1072f), Y(680f), X(1071f), Y(738f))
        fun fit(p: Paint, s: String, maxW: Float): Paint { val m = p.measureText(s); if (m > maxW) p.textSize *= maxW / m; return p }
        // sol blok (orta çizgiye kadar): büyük ikon + yanında derece ortalı, altında durum ve diğer bilgiler ortalı
        val L0 = X(270f); val L1 = X(795f); val LC = (L0 + L1) / 2
        val tInk = Ink.get(c, Ink.TEMP) ?: t.ink
        val isz = F(250f); val gap = F(18f)
        val tpaint = fit(txt(cf, F(150f) * Ink.tempScale(c), tInk, t), temp, L1 - L0 - isz - gap)
        val gx = LC - (isz + gap + tpaint.measureText(temp)) / 2
        Combo.icon(c, cv, ic, gx + isz / 2, Y(395f), isz)
        cv.drawText(temp, gx + isz + gap, Y(450f), tpaint)
        cv.drawText(desc, LC, Y(540f), fit(txt(tf, F(52f), t.ink, t, Paint.Align.CENTER), desc, L1 - L0))
        val info = listOfNotNull(w?.days?.firstOrNull()?.let { "Y ${it.max}°  D ${it.min}°" }, w?.feels?.let { "Hissedilen $it°" }).joinToString("   ")
        if (info.isNotEmpty()) cv.drawText(info, LC, Y(600f), fit(txt(tf, F(44f), t.sub, t, Paint.Align.CENTER), info, L1 - L0))
        val right = X(1455f)
        val cp = txt(tf, F(54f), Ink.get(c, Ink.LOC) ?: t.ink, t, Paint.Align.RIGHT)
        val cw = cp.measureText(city).coerceAtMost(right - X(915f))
        if (cp.measureText(city) > cw) cp.textSize *= cw / cp.measureText(city)
        pin(c, cv, right - cw - F(48f), Y(355f), F(44f))
        cv.drawText(city, right, Y(355f), cp)
        Ink.time(c, cv, SimpleDateFormat("HH:mm", tr).format(now), X(1452f), Y(515f), Lock.clockPaint(c, F(190f), t.ink, Combo.Look(0, t.ink, t.sub, t.ink, t.shadow, 0)).apply { textAlign = Paint.Align.RIGHT; val tw = measureText(SimpleDateFormat("HH:mm", tr).format(now)); val mx = X(1452f) - X(865f); if (tw > mx) textSize *= mx / tw })
        cv.drawText(SimpleDateFormat("EEEE, d MMMM", tr).format(now), X(1445f), Y(590f), txt(tf, F(52f), t.ink, t, Paint.Align.RIGHT))
        for (i in 0 until 3) {
            val d = w?.days?.getOrNull(i + 1) ?: continue
            val bx = floatArrayOf(305f, 680f, 1095f)[i]
            val name = LocalDate.parse(d.date).dayOfWeek.getDisplayName(TextStyle.SHORT, tr)
            val tt = "${d.max}° ${d.min}°"
            val np = txt(tf, F(52f), t.ink, t).apply { isFakeBoldText = true }; val tp = txt(tf, F(50f), t.ink, t)
            val isz = F(100f); val gap = F(14f); val cellW = X(if (i == 0) 632f else bx + 360f) - X(bx)
            val need = np.measureText(name) + gap + isz + gap + tp.measureText(tt)
            if (need > cellW) { val k = cellW / need; np.textSize *= k; tp.textSize *= k }
            val k2 = min(1f, cellW / need)
            var x = X(bx)
            cv.drawText(name, x, Y(725f), np); x += np.measureText(name) + gap * k2
            Combo.iconRaw(c, cv, Cfg.int(c, "iconShape2", -1).let { s2 -> if (s2 >= 0) Style.iconOf(s2, 0, d.code, true) else icon(c, d.code, true) }, x + isz * k2 / 2, Y(708f), isz * k2); x += isz * k2 + gap * k2
            cv.drawText(tt, x, Y(725f), tp)
        }
    }

    fun render(c: Context, w: Weather?, wdp: Int, hdp: Int, kind: Int): Bitmap {
        val k = 2.5f
        val W = (wdp.coerceIn(80, 560) * k).toInt()
        val H = (hdp.coerceIn(40, 400) * k).toInt()
        val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val cv = TCanvas(b)
        val Wf = W.toFloat(); val Hf = H.toFloat()
        val t = tone(c, w)
        // elle yapılmış kağıtlar: tüm alanı kaplayan parça, üstüne yazılar
        if (t.paperKind > 0) {
            val r = when (kind) {
                SQUARE, DIAG -> { val s = min(Wf, Hf); RectF((Wf - s) / 2 + 6f, (Hf - s) / 2 + 6f, (Wf + s) / 2 - 6f, (Hf + s) / 2 - 6f) }
                else -> RectF(6f, 6f, Wf - 6f, Hf - 6f)
            }
            if (t.paperKind == Paper.CLIP && kind == CARD) Paper.real(c, cv, RectF(4f, 2f, Wf - 8f, Hf - 10f), Style.opacity(c) / 100f, paper(c) == 8)
            else Paper.draw(t.paperKind, cv, r, 23 + kind, Style.opacity(c) / 100f)
        }
        val font = Style.font(c)
        val tf = Style.textTypeface(c, font)
        val cf = Style.clockTypeface(c, font)
        val now = Date()
        val city = WeatherRepo.city(c)
        val temp = if (w != null) "${w.temp}°" else "--°"
        val desc = if (w != null) WeatherRepo.label(w.code) else "Yükleniyor…"
        val ic = if (w != null) icon(c, w.code, w.isDay) else R.drawable.i_a02_cloud
        val pad = 8f
        if (kind == CARD && t.paperKind == Paper.CLIP) { noteCard(c, cv, w, RectF(4f, 2f, Wf - 8f, Hf - 10f), t, tf, cf, now, city, temp, desc, ic); return b }
        when (kind) {
            CARD -> {
                card(cv, RectF(pad, pad, Wf - pad, Hf - pad), Hf * .15f, t, 41)
                Combo.icon(c, cv, ic, Hf * .36f, Hf * .36f, Hf * .62f)
                cv.drawText(temp, Hf * .72f, Hf * .42f, txt(cf, Hf * .28f * Ink.tempScale(c), Ink.get(c, Ink.TEMP) ?: t.ink, t))
                cv.drawText(desc, Hf * .73f, Hf * .54f, txt(tf, Hf * .075f, t.ink, t))
                w?.days?.firstOrNull()?.let { cv.drawText("Y ${it.max}°  D ${it.min}°", Hf * .73f, Hf * .64f, txt(tf, Hf * .065f, t.sub, t)) }
                val right = Wf - Hf * .12f
                val cp = txt(tf, Hf * .08f, Ink.get(c, Ink.LOC) ?: t.ink, t, Paint.Align.RIGHT).apply { isFakeBoldText = true }
                val cw = cp.measureText(city)
                pin(c, cv, right - cw - Hf * .1f, Hf * .2f, Hf * .085f)
                cv.drawText(city, right, Hf * .2f, cp)
                Ink.time(c, cv, SimpleDateFormat("HH:mm", tr).format(now), right, Hf * .42f, Lock.clockPaint(c, Hf * .18f, t.ink, Combo.Look(0, t.ink, t.sub, t.ink, t.shadow, 0)).apply { textAlign = Paint.Align.RIGHT })
                cv.drawText(SimpleDateFormat("EEEE, d MMMM", tr).format(now), right, Hf * .52f, txt(tf, Hf * .062f, t.sub, t, Paint.Align.RIGHT))
                cv.drawLine(Hf * .12f, Hf * .71f, Wf - Hf * .12f, Hf * .71f, Paint().apply { color = t.ink; alpha = 30; strokeWidth = 2f })
                for (i in 0 until 3) {
                    val d = w?.days?.getOrNull(i + 1) ?: continue
                    val cx = Hf * .14f + i * (Wf - Hf * .28f) / 3
                    val y = Hf * .87f
                    val name = LocalDate.parse(d.date).dayOfWeek.getDisplayName(TextStyle.SHORT, tr)
                    val np = txt(tf, Hf * .068f, t.ink, t).apply { isFakeBoldText = true }
                    cv.drawText(name, cx, y, np)
                    val ix = cx + np.measureText(name) + Hf * .1f
                    Combo.icon(c, cv, icon(c, d.code, true), ix, y - Hf * .025f, Hf * .17f)
                    cv.drawText("${d.max}° ${d.min}°", ix + Hf * .1f, y, txt(tf, Hf * .064f, t.sub, t))
                }
            }
            STRIP -> {
                val third = (Wf - 2 * pad) / 3
                val y0 = Hf * .12f; val y1 = Hf * .02f; val y2 = Hf * .98f; val y3 = Hf * .88f
                if (t.bg != null) {
                    val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { setShadowLayer(Hf * .08f, 0f, Hf * .05f, 0x80000000.toInt()) }
                    val base = t.bg
                    val dark = Color.argb(Color.alpha(base), (Color.red(base) * .78f).toInt(), (Color.green(base) * .78f).toInt(), (Color.blue(base) * .78f).toInt())
                    val panels = listOf(
                        floatArrayOf(pad, y0, pad + third, y1, pad + third, y2, pad, y3),
                        floatArrayOf(pad + third, y1, pad + 2 * third, y0, pad + 2 * third, y3, pad + third, y2),
                        floatArrayOf(pad + 2 * third, y0, Wf - pad, y1, Wf - pad, y2, pad + 2 * third, y3))
                    panels.forEachIndexed { i, q ->
                        val path = Path().apply { moveTo(q[0], q[1]); lineTo(q[2], q[3]); lineTo(q[4], q[5]); lineTo(q[6], q[7]); close() }
                        sh.color = if (i == 1) dark else base
                        cv.drawPath(path, sh)
                        cv.save(); cv.clipPath(path)
                        if (t.ruled) ruled(cv, RectF(q[0], 0f, q[2], Hf), 1f)
                        mesh(cv, RectF(q[0], 0f, q[2], Hf), 77 + i, 3, 1.5f)
                        // panel içinde kata doğru koyulaşan gölge: katlanmanın derinliği
                        val g = if (i == 1) android.graphics.LinearGradient(q[0], 0f, q[2], 0f, 0x38000000, 0x00000000, android.graphics.Shader.TileMode.CLAMP)
                                else android.graphics.LinearGradient(q[0], 0f, q[2], 0f, 0x22FFFFFF, 0x30000000, android.graphics.Shader.TileMode.CLAMP)
                        cv.drawPath(path, Paint().apply { shader = g }); cv.restore()
                    }
                    val fold = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f }
                    fold.color = 0x30FFFFFF; cv.drawLine(pad + third, y1, pad + third, y2, fold)
                    fold.color = 0x55000000; cv.drawLine(pad + 2 * third, y0, pad + 2 * third, y3, fold)
                }
                // her panelin eğimi: yazılar kağıdın katına göre açılı durur
                val slope = (y1 - y0) / third
                val deg = Math.toDegrees(kotlin.math.atan(slope.toDouble())).toFloat() * .3f  // hafif eğim
                val look = Combo.Look(0, t.ink, t.sub, t.ink, t.shadow, 0)
                // 1. panel: konum (yükselen kat)
                cv.save(); cv.rotate(deg, pad + third / 2, Hf / 2)
                val cp = txt(tf, Hf * .18f, Ink.get(c, Ink.LOC) ?: t.ink, t).apply { isFakeBoldText = true }
                val c2 = WeatherRepo.city2(c)
                val blockW = Hf * .2f + cp.measureText(city)
                val x0 = pad + (third - blockW) / 2
                val x1 = pin(c, cv, x0, Hf * (if (c2.isNotEmpty()) .47f else .58f), Hf * .19f)
                cv.drawText(city, x1, Hf * (if (c2.isNotEmpty()) .47f else .58f), cp)
                if (c2.isNotEmpty()) cv.drawText(c2, pad + third / 2, Hf * .7f, txt(tf, Hf * .13f, t.sub, t, Paint.Align.CENTER))
                cv.restore()
                // 2. panel: saat (alçalan kat, ortada)
                cv.save(); cv.rotate(-deg, Wf / 2, Hf / 2)
                Ink.time(c, cv, SimpleDateFormat("HH:mm", tr).format(now), Wf / 2, Hf * .58f, Lock.clockPaint(c, Hf * .38f, t.ink, look))
                cv.drawText(SimpleDateFormat("EEE, d MMM", tr).format(now), Wf / 2, Hf * .78f, txt(tf, Hf * .12f, t.sub, t, Paint.Align.CENTER))
                cv.restore()
                // 3. panel: hava (yükselen kat)
                cv.save(); cv.rotate(deg, pad + 2.5f * third, Hf / 2)
                val tp = txt(cf, Hf * .3f * Ink.tempScale(c), Ink.get(c, Ink.TEMP) ?: t.ink, t)
                val iw = Hf * .7f
                val gx = pad + 2 * third + (third - iw - tp.measureText(temp)) / 2
                Combo.icon(c, cv, ic, gx + iw / 2, Hf / 2, iw)
                cv.drawText(temp, gx + iw, Hf * .6f, tp)
                cv.restore()
            }
            SQUARE -> {
                val s = min(Wf, Hf)
                val ox = (Wf - s) / 2; val oy = (Hf - s) / 2
                card(cv, RectF(ox + pad, oy + pad, ox + s - pad, oy + s - pad), s * .16f, t, 9)
                val cp = txt(tf, s * .075f, Ink.get(c, Ink.LOC) ?: t.ink, t, Paint.Align.LEFT).apply { isFakeBoldText = true }
                val cw = cp.measureText(city) + s * .09f
                val x1 = pin(c, cv, ox + (s - cw) / 2, oy + s * .17f, s * .075f)
                cv.drawText(city, x1, oy + s * .17f, cp)
                Combo.icon(c, cv, ic, ox + s / 2, oy + s * .46f, s * .54f)
                cv.drawText(temp, ox + s / 2, oy + s * .83f, txt(cf, s * .18f * Ink.tempScale(c), Ink.get(c, Ink.TEMP) ?: t.ink, t, Paint.Align.CENTER))
                cv.drawText(desc, ox + s / 2, oy + s * .93f, txt(tf, s * .062f, t.sub, t, Paint.Align.CENTER))
            }
            else -> {
                val s = min(Wf, Hf)
                val ox = (Wf - s) / 2; val oy = (Hf - s) / 2
                if (t.bg != null) {
                    val r = RectF(ox + pad, oy + pad, ox + s - pad, oy + s - pad)
                    val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.bg; setShadowLayer(s * .04f, 0f, s * .02f, 0x80000000.toInt()) }
                    cv.drawRect(r, sh)
                    if (t.ruled) { cv.save(); cv.clipRect(r); ruled(cv, r, 1f); cv.restore() }
                    val tri = Path().apply { moveTo(r.left, r.top); lineTo(r.right, r.top); lineTo(r.left, r.bottom); close() }
                    cv.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; alpha = 14 })
                    cv.drawLine(r.right, r.top, r.left, r.bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; alpha = 64; strokeWidth = 2f })
                }
                Combo.icon(c, cv, ic, ox + s * .3f, oy + s * .3f, s * .52f)
                val right = ox + s * .92f
                cv.drawText(temp, right, oy + s * .67f, txt(cf, s * .22f * Ink.tempScale(c), Ink.get(c, Ink.TEMP) ?: t.ink, t, Paint.Align.RIGHT))
                val cp = txt(tf, s * .07f, Ink.get(c, Ink.LOC) ?: t.ink, t, Paint.Align.RIGHT).apply { isFakeBoldText = true }
                pin(c, cv, right - cp.measureText(city) - s * .085f, oy + s * .8f, s * .07f)
                cv.drawText(city, right, oy + s * .8f, cp)
                w?.days?.firstOrNull()?.let { cv.drawText("Y ${it.max}°  D ${it.min}°", right, oy + s * .9f, txt(tf, s * .058f, t.sub, t, Paint.Align.RIGHT)) }
            }
        }
        return b
    }
}
