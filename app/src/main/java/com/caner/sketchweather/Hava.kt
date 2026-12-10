package com.caner.sketchweather

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Saat + konum + hava serisi: her biri ayrı düzen (renk varyantı yok, renkleri kullanıcı seçer).
 * Kural: her öğenin kendi kutusu var. Yazılar kutularına sığacak kadar küçülür, büyütme sınırlıdır;
 * saat, derece, ikon, yazı ve logo boyutları birbirinden bağımsızdır ve birbirine binmez.
 */
object Hava {
    const val KOLON = 0; const val UFUK = 1; const val KOSE = 2; const val CERCEVE = 3; const val IKILI = 4
    const val KARE = 5; const val DIKEY = 6; const val SERIT = 7; const val PANO = 8
    const val AKORDIYON = 9; const val KATLANIR = 10; const val HAP = 11; const val INCE = 12
    const val CER_BEYAZ = 13; const val CER_INCE = 14; const val CER_HAP = 15; const val CER_KARE = 16; const val CER_DIKEY = 17; const val CER_GENIS = 18; const val CER_KART = 19
    const val G_RENKLI = 25; const val G_YAY = 26; const val G_HALKA = 27; const val G_UFUK = 28; const val G_KAPSUL = 29; const val G_SERIT = 30; const val G_KARE = 31
    const val GX_HALKA = 32; const val GX_GUNES = 33; const val GX_SAATLIK = 34; const val GX_FORMA = 35
    const val K_SIRA = 36; const val K_SERIT = 37; const val K_KARE = 38; const val K_UYDU = 39
    const val AT_GENIS = 20; const val AT_KARE = 21; const val AT_SERIT = 22; const val AT_DIKEY = 23; const val AT_BUYUK = 24
    private const val SH_REAL = 22; private const val SH_BOLD = 32; private const val SH_BADGE = 33; private const val SH_GLOSS = 34; private const val SH_LINE = 35
    private fun isAt(f: Int) = f in AT_GENIS..AT_BUYUK

    private val tr = Locale("tr", "TR")
    private val RED = Color.rgb(169, 4, 50); private val YEL = Color.rgb(253, 185, 18)

    private class Th(val bg: Int, val ink: Int, val sub: Int, val hair: Int, val card: Int)
    private val DARK = Th(Color.rgb(18, 18, 20), Color.WHITE, Color.rgb(160, 160, 168), Color.rgb(52, 52, 58), Color.rgb(36, 36, 40))
    private val LIGHT = Th(Color.rgb(250, 248, 244), Color.rgb(26, 22, 26), Color.rgb(118, 112, 116), Color.rgb(226, 222, 218), Color.rgb(238, 234, 228))
    private val WHITE = Th(Color.WHITE, Color.rgb(20, 20, 24), Color.rgb(112, 112, 120), Color.rgb(228, 228, 232), Color.rgb(243, 243, 246))
    private val BORDO = Th(Color.rgb(110, 8, 30), Color.WHITE, Color.rgb(255, 200, 208), Color.rgb(150, 40, 64), Color.rgb(132, 20, 44))

    private class X(val c: Context, val w: Weather?, val cv: Canvas, val sx: Float, val sy: Float, val u: Float, val op: Float, val th: Th,
                    val ink: Int, val sub: Int, val temp: Int, val clockTf: Typeface, val tempTf: Typeface, val textTf: Typeface, val boldTf: Typeface,
                    val fakeBold: Boolean, val shadow: Boolean, val isc: Float, val lines: Boolean, val shape: Int)

    fun render(c: Context, w: Weather?, wdp: Int, hdp: Int, form: Int): Bitmap {
        val k = 2.5f
        val Wi = (wdp.coerceIn(80, 560) * k).toInt(); val Hi = (hdp.coerceIn(30, 560) * k).toInt()
        val b = Bitmap.createBitmap(Wi, Hi, Bitmap.Config.ARGB_8888)
        val cv = TCanvas(b)
        val W = Wi.toFloat(); val H = Hi.toFloat()
        val (bw, bh) = when (form) {
            KARE, CER_KARE -> 170f to 170f; DIKEY -> 170f to 250f; CER_DIKEY -> 170f to 270f; SERIT, CER_INCE, CER_HAP -> 360f to 90f
            PANO, AT_BUYUK -> 360f to 360f; INCE -> 360f to 60f; CER_GENIS -> 360f to 280f; AT_KARE, G_KARE, K_KARE -> 170f to 170f; AT_SERIT, G_SERIT, K_SERIT -> 360f to 90f; AT_DIKEY -> 170f to 260f; K_UYDU -> 256f to 228f
            else -> 360f to 190f
        }
        val u = min(W / bw, H / bh); val uni = form == K_UYDU
        val sx = if (uni) u else W / bw; val sy = if (uni) u else H / bh
        val op = Style.opacity(c) / 100f
        val th = when (Cfg.int(c, "hvTheme", -1)) { 0 -> DARK; 1 -> WHITE; 2 -> BORDO; else -> when (form) { UFUK, DIKEY, KATLANIR -> BORDO; KOSE, KARE -> LIGHT; CER_BEYAZ, CER_KARE, CER_GENIS, K_SIRA, K_SERIT, K_KARE -> WHITE; else -> DARK } }
        val rad = if (form == CER_HAP || form == G_SERIT) H / 2 else min((if (isAt(form)) 26 else 22) * u, H / 2)
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, W, H), rad, rad, Path.Direction.CW) }
        if (op > .02f && isAt(form)) { cv.save(); cv.clipPath(clip); Decor.atmos(cv, RectF(0f, 0f, W, H), w, (op * 255).toInt()); cv.restore() }
        else if (op > .02f && form != AKORDIYON && form != KATLANIR && !uni) cv.drawPath(clip, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = th.bg; alpha = (op * 255).toInt() })
        Ink.setBg(if (op >= .5f && !isAt(form)) th.bg else null)
        val ink = Ink.get(c, Ink.TEXT) ?: Style.textColor(c) ?: th.ink
        val sub = Ink.get(c, Ink.SUB) ?: if (isAt(form)) Color.argb(200, 255, 255, 255) else th.sub
        val id = Cfg.current(); val pr = WeatherRepo.prefs(c)
        fun has(key: String) = id != null && pr.contains(Cfg.wkey(id, key))
        val at = isAt(form)
        val defClock = when { at -> R.font.f_advent_c; form == KOLON || form == PANO -> R.font.f_outfit_c; form == UFUK -> R.font.f_barlowb_c; else -> R.font.f_outfitb_c }
        val clockTf = if (has("font")) Style.clockTypeface(c, Style.font(c)) else c.resources.getFont(defClock)
        val tempTf = if (has("font")) Style.clockTypeface(c, Style.font(c)) else c.resources.getFont(if (at) R.font.f_advent_c else R.font.f_outfit_c)
        val customText = has("font") || has("textFont")
        val textTf = if (customText) Style.textTypeface(c, Style.font(c)) else c.resources.getFont(if (at) R.font.f_advent_t else R.font.f_outfit_t)
        val boldTf = if (customText || at) textTf else c.resources.getFont(R.font.f_outfitb_c)
        val x = X(c, w, cv, sx, sy, u, op, th, ink, sub, Ink.get(c, Ink.TEMP) ?: ink, clockTf, tempTf, textTf, boldTf, customText,
            op < .45f, Style.iconScale(c), GS.lineStyle(c) != 4,
            when (form) { CER_BEYAZ, CER_KARE, CER_GENIS, CER_INCE, K_SIRA, K_SERIT, K_KARE -> SH_BOLD; CER_HAP -> SH_BADGE; in AT_GENIS..AT_BUYUK, in G_RENKLI..G_KARE, in GX_HALKA..GX_FORMA, K_UYDU -> SH_GLOSS; else -> SH_REAL })
        cv.save(); cv.clipPath(clip)
        if (uni) cv.translate((W - bw * u) / 2, (H - bh * u) / 2)
        when (form) {
            UFUK -> ufuk(x); KOSE -> kose(x); CERCEVE -> cerceve(x); IKILI -> ikili(x); KARE -> kare(x); DIKEY -> dikey(x)
            SERIT -> serit(x); PANO -> pano(x); AKORDIYON -> akordiyon(x); KATLANIR -> katlanir(x); HAP -> hap(x); INCE -> ince(x)
            CER_BEYAZ -> cerceve(x); CER_INCE -> cInce(x, false); CER_HAP -> cInce(x, true); CER_KARE -> cKare(x); CER_DIKEY -> cDikey(x)
            CER_GENIS -> cGenis(x); CER_KART -> cKart(x)
            K_SIRA -> kSira(x); K_SERIT -> kSerit(x); K_KARE -> kKare(x); K_UYDU -> kUydu(x)
            GX_HALKA -> xHalka(x); GX_GUNES -> xGunes(x); GX_SAATLIK -> xSaatlik(x); GX_FORMA -> xForma(x)
            G_RENKLI -> gRenkli(x, false); G_YAY -> gRenkli(x, true); G_HALKA -> gHalka(x); G_UFUK -> gUfuk(x); G_KAPSUL -> gKapsul(x); G_SERIT -> gSerit(x); G_KARE -> gKare(x)
            AT_GENIS -> atGenis(x); AT_KARE -> atKare(x); AT_SERIT -> atSerit(x); AT_DIKEY -> atDikey(x); AT_BUYUK -> atBuyuk(x)
            else -> kolon(x)
        }
        cv.restore()
        return b
    }

    /* ================= yardımcılar (hepsi dp cinsinden) ================= */
    private fun X.px(v: Float) = v * sx
    private fun X.py(v: Float) = v * sy
    private fun al(a: Char) = when (a) { 'c' -> Paint.Align.CENTER; 'r' -> Paint.Align.RIGHT; else -> Paint.Align.LEFT }

    /** Yazı: kutusuna (maxW) sığar; yazı boyutu ayarı en fazla %120 büyütür ki komşusuna taşmasın. */
    private fun t(x: X, s: String, xd: Float, yd: Float, size: Float, col: Int = x.ink, a: Char = 'l', maxW: Float = 0f, bold: Boolean = false) {
        if (s.isEmpty()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (bold) x.boldTf else x.textTf; textSize = size * x.u * min(Combo.textMul, 1.2f); color = col; textAlign = al(a)
            if (bold && x.fakeBold) isFakeBoldText = true
            if (x.shadow) setShadowLayer(textSize * .08f, 0f, textSize * .04f, 0x99000000.toInt())
            Ink.shadowOverride(this)
        }
        if (maxW > 0) { val m = p.measureText(s); val mx = maxW * x.sx; if (m > mx && m > 0) p.textSize *= mx / m }
        x.cv.drawText(s, x.px(xd), x.py(yd), p)
    }
    /** Saat: yatayda maxW, dikeyde baseline'dan topD'ye kadar olan alana sığar. */
    private fun clock(x: X, xd: Float, baseD: Float, size: Float, maxW: Float, topD: Float, a: Char = 'l') {
        val time = SimpleDateFormat("HH:mm", tr).format(Date())
        val col = Ink.get(x.c, Ink.CLOCK) ?: x.ink
        val p = Lock.clockPaintTf(x.c, x.clockTf, size * x.u, col, Combo.Look(0, col, col, col, x.shadow, 0)).apply { textAlign = al(a) }
        val capMax = (baseD - topD) * x.sy / .74f
        if (p.textSize > capMax) p.textSize = capMax
        val m = Ink.measure(x.c, time, p); val mx = maxW * x.sx
        if (m > mx && m > 0) p.textSize *= mx / m
        Ink.time(x.c, x.cv, time, x.px(xd), x.py(baseD), p)
    }
    /** Derece: sadece Derece boyutu ayarıyla büyür; kutusuna (maxW ve topD) sığar. */
    private fun temp(x: X, xd: Float, baseD: Float, size: Float, maxW: Float, topD: Float, a: Char = 'l') {
        val s = x.w?.let { "${it.temp}°" } ?: "--°"
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = x.tempTf; textSize = size * x.u * Ink.tempScale(x.c); color = x.temp; textAlign = al(a)
            if (x.shadow) setShadowLayer(textSize * .05f, 0f, textSize * .03f, 0x99000000.toInt())
            Ink.shadowOverride(this)
        }
        val capMax = (baseD - topD) * x.sy / .74f
        if (p.textSize > capMax) p.textSize = capMax
        val m = p.measureText(s); val mx = maxW * x.sx
        if (m > mx && m > 0) p.textSize *= mx / m
        x.cv.drawText(s, x.px(xd), x.py(baseD), p)
    }
    /** İkon kutusu: büyütme kutunun en fazla %25 dışına taşar. Çizilen genişlik (dp). */
    private fun icon(x: X, code: Int, day: Boolean, cxd: Float, cyd: Float, boxDp: Float, maxDp: Float = boxDp * 1.25f): Float {
        val drawn = min(boxDp * x.isc, maxDp)
        iconAt(x, code, day, cxd, cyd, drawn)
        return drawn
    }
    /** Tam olarak verilen boyutta (dp) çizer. */
    private fun iconAt(x: X, code: Int, day: Boolean, cxd: Float, cyd: Float, sizeDp: Float) =
        Combo.iconRaw(x.c, x.cv, Style.iconPref(x.c, x.shape, 0, code, day), x.px(cxd), x.py(cyd), sizeDp * x.u)
    private fun nowIcon(x: X, cxd: Float, cyd: Float, boxDp: Float, maxDp: Float = boxDp * 1.25f): Float =
        x.w?.let { icon(x, it.code, it.isDay, cxd, cyd, boxDp, maxDp) } ?: boxDp
    /** Derece yazısının dp cinsinden büyük harf yüksekliği (Derece boyutu ayarı dahil). */
    private fun tempCap(x: X, size: Float) = size * Ink.tempScale(x.c) * .74f

    /**
     * Dikey akış: ikon, altında derece, altında ek satırlar. İkon büyüdükçe derece aşağı kayar;
     * yer kalmazsa önce derece küçülür, sonra ek satırlar gizlenir, en son ikon küçülür. Hiçbiri üst üste binmez.
     */
    private fun stack(x: X, cx: Float, top: Float, bottom: Float, box: Float, maxBox: Float, tempSize: Float, colW: Float, lines: List<String>, lineSize: Float = 11.5f, lineGap: Float = 17f) {
        var d = min(box * x.isc, maxBox)
        var ls = lines.filter { it.isNotEmpty() }
        var tc = tempCap(x, tempSize)
        val avail = bottom - top
        fun need() = d + 6f + tc + ls.size * lineGap
        // Önce ek satırlar gizlenir, sonra derece (en az 22dp) küçülür, en son ikon küçülür.
        while (need() > avail && ls.isNotEmpty()) ls = ls.dropLast(1)
        if (need() > avail) tc = max(min(tc, 22f), avail - d - 6f)
        if (need() > avail) d = max(box * .6f, avail - 6f - tc)
        x.w?.let { iconAt(x, it.code, it.isDay, cx, top + d / 2, d) }
        val base = top + d + 6f + tc
        temp(x, cx, base, tc / .74f / Ink.tempScale(x.c) * 1.0001f, colW, base - tc - 1f, 'c')
        ls.forEachIndexed { i, l -> t(x, l, cx, base + lineGap * (i + 1) - 2f, lineSize, x.sub, 'c', colW) }
    }
    /** Yatay akış: ikon solda, derece sağında; ikon büyüdükçe derece sağa kayar ve kalan genişliğe sığar. */
    private fun rowIT(x: X, left: Float, right: Float, cy: Float, box: Float, maxBox: Float, tempSize: Float, base: Float, topD: Float): Float {
        val d = min(box * x.isc, maxBox)
        x.w?.let { iconAt(x, it.code, it.isDay, left + d / 2, cy, d) }
        val tx = left + d + 5f
        temp(x, tx, base, tempSize, right - tx, topD)
        return tx
    }
    /** Logo: boyut ayarı en fazla %125'e kadar büyür. */
    private fun logo(x: X, cxd: Float, cyd: Float, rd: Float) {
        val ls = GS.logoSize(x.c) / 100f
        val drawn = min(rd * ls, rd * 1.25f)
        GS.drawLogo(x.c, x.cv, x.px(cxd), x.py(cyd), drawn * x.u / ls)
    }
    private fun paint(col: Int, x: X) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; alpha = (Color.alpha(col) * max(x.op, .0f)).toInt().coerceAtLeast(if (x.op < .02f) 0 else 1) }
    private fun bar(x: X, x0: Float, y0: Float, x1: Float, y1: Float, col: Int) {
        if (!x.lines) return
        x.cv.drawRect(x.px(x0), x.py(y0), max(x.px(x1), x.px(x0) + 1f), max(x.py(y1), x.py(y0) + 1f), Paint().apply { color = col })
    }
    private fun hair(x: X, x0: Float, y0: Float, x1: Float, y1: Float) =
        x.cv.drawRect(x.px(x0), x.py(y0), max(x.px(x1), x.px(x0) + max(1f, .6f * x.u)), max(x.py(y1), x.py(y0) + max(1f, .6f * x.u)), Paint().apply { color = x.th.hair; alpha = (255 * max(x.op, .35f)).toInt() })
    /** Kutu (karo) rengi ve doluluğu: ana zeminden bağımsız ayarlanır; zemin saydamken kutular dolu kalabilir. */
    val TILE_COLORS = arrayOf("Tasarımın", "Açık gri", "Beyaz", "Koyu", "Bordo", "Sarı", "Siyah")
    private fun tileCol(x: X) = when (Cfg.int(x.c, "tileCol", 0)) {
        1 -> Color.rgb(238, 238, 242); 2 -> Color.WHITE; 3 -> Color.rgb(34, 34, 38); 4 -> Color.rgb(110, 8, 30); 5 -> Color.rgb(255, 230, 150); 6 -> Color.BLACK
        else -> x.th.card }
    private fun tileA(x: X) = Cfg.int(x.c, "tileOp", -1).let { if (it < 0) x.op else it / 100f }
    private fun card(x: X, x0: Float, y0: Float, x1: Float, y1: Float, r: Float, col: Int? = null) {
        val a = tileA(x); if (a < .02f) return
        x.cv.drawRoundRect(RectF(x.px(x0), x.py(y0), x.px(x1), x.py(y1)), r * x.u, r * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col ?: tileCol(x); alpha = (255 * a).toInt() })
    }
    private fun loc(x: X) = if (Combo.show(x.c, "loc")) WeatherRepo.city(x.c) else ""
    private fun date(x: X, f: String) = if (Combo.show(x.c, "date")) SimpleDateFormat(f, tr).format(Date()) else ""
    private fun feels(x: X) = x.w?.feels?.takeIf { Combo.show(x.c, "feels") }
    private fun rain(x: X) = x.w?.rainChance?.takeIf { Combo.show(x.c, "rain") }
    private fun days(x: X): List<Day> = if (Combo.show(x.c, "fc")) x.w?.days?.drop(1)?.take(3) ?: emptyList() else emptyList()
    private fun dn(d: Day) = try { SimpleDateFormat("EEE", tr).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(d.date)!!).take(3) } catch (e: Exception) { "" }
    private fun extras(x: X, short: Boolean, sep: String = "  ·  "): String {
        val o = ArrayList<String>()
        feels(x)?.let { o.add(if (short) "His $it°" else "Hissedilen $it°") }
        rain(x)?.let { o.add("Yağış %$it") }
        return o.joinToString(sep)
    }

    /* ================= tasarımlar ================= */

    /** 1 · Kolon: sol kenarda dikey sarı-kırmızı çizgi; solda konum/saat/tarih, sağda ikon-derece ve 3 gün. */
    private fun kolon(x: X) {
        bar(x, 0f, 0f, 4f, 104f, YEL); bar(x, 0f, 104f, 4f, 190f, RED)
        t(x, loc(x), 22f, 36f, 15f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 158f, bold = true)
        logo(x, 198f, 31f, 12f)
        clock(x, 20f, 108f, 64f, 184f, 50f)
        t(x, date(x, "EEEE, d MMMM"), 22f, 134f, 13f, x.sub, maxW = 184f)
        t(x, extras(x, false), 22f, 160f, 12f, x.sub, maxW = 186f)
        hair(x, 222f, 24f, 222f, 166f)
        val dr = nowIcon(x, 256f, 52f, 46f)
        temp(x, 344f, 66f, 40f, 344f - (256f + dr / 2 + 6f), 30f, 'r')
        days(x).forEachIndexed { i, d ->
            val y = 102f + i * 26f
            t(x, dn(d), 236f, y + 5f, 13f, maxW = 30f, bold = true)
            icon(x, d.code, true, 282f, y, 18f)
            t(x, "${d.max}°/${d.min}°", 344f, y + 5f, 13f, x.sub, 'r', 46f)
        }
    }

    /** 2 · Ufuk: saatin altında asimetrik çizgi; sağda ikon-derece, altta tarih/ek bilgi ve 3 gün sütunu. */
    private fun ufuk(x: X) {
        t(x, loc(x), 20f, 34f, 15f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 268f, bold = true)
        logo(x, 336f, 30f, 13f)
        clock(x, 16f, 112f, 72f, 204f, 48f)
        bar(x, 20f, 123f, 150f, 125f, YEL); bar(x, 154f, 123f, 204f, 125f, RED)
        val dr = nowIcon(x, 262f, 80f, 50f)
        val tx = 262f + dr / 2 + 6f
        temp(x, tx, 96f, 34f, 344f - tx, 62f)
        t(x, date(x, "EEEE, d MMMM"), 20f, 150f, 13f, maxW = 200f)
        t(x, extras(x, false), 20f, 170f, 12f, x.sub, maxW = 200f)
        days(x).forEachIndexed { i, d ->
            val cx = 254f + i * 36f
            t(x, dn(d), cx, 140f, 10.5f, x.sub, 'c', 32f)
            icon(x, d.code, true, cx, 155f, 16f)
            t(x, "${d.max}°", cx, 177f, 12f, a = 'c', maxW = 32f)
        }
    }

    /** 3 · Köşe: sağ üst köşede çapraz sarı-kırmızı bant; büyük saat, sağda ikon-derece, altta 3 gün satırı. */
    private fun kose(x: X) {
        if (x.lines) {
            fun band(a: Float, col: Int) = x.cv.drawPath(Path().apply {
                moveTo(x.px(a), 0f); lineTo(x.px(a + 8f), 0f); lineTo(x.px(360f), x.py(98f - (a - 262f))); lineTo(x.px(360f), x.py(90f - (a - 262f))); close()
            }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
            band(262f, YEL); band(276f, RED)
        }
        t(x, loc(x), 20f, 36f, 15f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 210f, bold = true)
        clock(x, 18f, 116f, 70f, 210f, 50f)
        t(x, date(x, "EEEE, d MMMM"), 20f, 142f, 13f, x.sub, maxW = 210f)
        val dr = nowIcon(x, 258f, 112f, 46f)
        val tx = 258f + dr / 2 + 6f
        temp(x, tx, 126f, 36f, 344f - tx, 96f)
        t(x, extras(x, true, " · "), 344f, 152f, 11f, x.sub, 'r', 110f)
        days(x).forEachIndexed { i, d ->
            val x0 = 20f + i * 84f
            t(x, dn(d), x0, 176f, 12.5f, maxW = 28f, bold = true)
            icon(x, d.code, true, x0 + 40f, 171f, 16f)
            t(x, "${d.max}°", x0 + 52f, 176f, 12.5f, x.sub, maxW = 28f)
        }
        logo(x, 336f, 170f, 11f)
    }

    /** Köşebent: sol üst sarı, sağ alt kırmızı. */
    private fun brackets(x: X, l: Float, t0: Float, r: Float, b: Float, len: Float = 48f, th: Float = 2f) {
        bar(x, l, t0, l + len, t0 + th, YEL); bar(x, l, t0, l + th, t0 + len, YEL)
        bar(x, r - len, b - th, r, b, RED); bar(x, r - th, b - len, r, b, RED)
    }
    /** 4 · Çerçeve: sol üst sarı, sağ alt kırmızı köşebent; solda hava, ortada konum-saat-tarih-logo, sağda 3 gün. */
    private fun cerceve(x: X) {
        brackets(x, 12f, 12f, 348f, 178f)
        cerceveBody(x, true)
    }
    private fun cerceveBody(x: X, hairs: Boolean) {
        stack(x, 62f, 16f, 176f, 46f, 96f, 36f, 92f, listOf(feels(x)?.let { "His $it°" } ?: "", rain(x)?.let { "Yağış %$it" } ?: ""))
        if (hairs) { hair(x, 116f, 40f, 116f, 150f); hair(x, 244f, 40f, 244f, 150f) }
        t(x, loc(x), 180f, 44f, 14f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 112f, bold = true)
        clock(x, 180f, 108f, 54f, 112f, 58f, 'c')
        t(x, date(x, "EEEE, d MMMM"), 180f, 132f, 12f, x.sub, 'c', 112f)
        logo(x, 180f, 160f, 12f)
        days(x).forEachIndexed { i, d ->
            val y = 62f + i * 32f
            t(x, dn(d), 256f, y + 5f, 12.5f, maxW = 28f, bold = true)
            icon(x, d.code, true, 292f, y, 18f, 26f)
            t(x, "${d.max}°", 334f, y + 5f, 12.5f, x.sub, 'r', 30f)
        }
    }

    /** 5 · İkili: üstte konum-saat-tarih, ortada iki renkli çizgi, altta iç kart (hava + 3 gün). */
    private fun ikili(x: X) {
        t(x, loc(x), 20f, 32f, 15f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 268f, bold = true)
        logo(x, 336f, 28f, 12f)
        clock(x, 18f, 88f, 52f, 196f, 44f)
        t(x, date(x, "EEEE, d MMMM"), 344f, 88f, 13f, x.sub, 'r', 124f)
        bar(x, 20f, 100f, 182f, 101.5f, YEL); bar(x, 182f, 100f, 344f, 101.5f, RED)
        card(x, 12f, 110f, 348f, 180f, 14f)
        val dr = nowIcon(x, 42f, 145f, 40f)
        val tx = 42f + dr / 2 + 4f
        temp(x, tx, 158f, 32f, 118f - tx, 128f)
        t(x, feels(x)?.let { "Hissedilen $it°" } ?: "", 124f, 140f, 11.5f, x.sub, maxW = 92f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 124f, if (feels(x) != null) 160f else 140f, 11.5f, x.sub, maxW = 92f)
        days(x).forEachIndexed { i, d ->
            val cx = 244f + i * 38f
            t(x, dn(d), cx, 130f, 10.5f, x.sub, 'c', 34f)
            icon(x, d.code, true, cx, 146f, 16f)
            t(x, "${d.max}°", cx, 170f, 12f, a = 'c', maxW = 34f)
        }
    }

    /** 6 · Kare (2x2): konumun yanında kısa dikey çift çizgi; ortada saat, altta hava. */
    private fun kare(x: X) {
        bar(x, 14f, 18f, 16.5f, 36f, YEL); bar(x, 19f, 18f, 21.5f, 36f, RED)
        t(x, loc(x), 28f, 32f, 13f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 98f, bold = true)
        logo(x, 150f, 26f, 10f)
        clock(x, 85f, 94f, 50f, 146f, 46f, 'c')
        t(x, date(x, "EEEE, d MMMM"), 85f, 114f, 11.5f, x.sub, 'c', 146f)
        val dr = nowIcon(x, 30f, 144f, 30f)
        val tx = 30f + dr / 2 + 4f
        temp(x, tx, 153f, 24f, 104f - tx, 128f)
        t(x, feels(x)?.let { "His $it°" } ?: "", 156f, 140f, 10.5f, x.sub, 'r', 50f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 156f, 156f, 10.5f, x.sub, 'r', 50f)
    }

    /** 7 · Dikey (2x3) */
    private fun dikey(x: X) {
        t(x, loc(x), 14f, 32f, 14f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 112f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 14f, 50f, 11f, x.sub, maxW = 112f)
        logo(x, 148f, 28f, 12f)
        clock(x, 12f, 108f, 56f, 144f, 62f)
        bar(x, 14f, 121f, 100f, 123f, YEL); bar(x, 104f, 121f, 156f, 123f, RED)
        val dr = nowIcon(x, 36f, 152f, 42f)
        val tx = 36f + dr / 2 + 5f
        temp(x, tx, 166f, 34f, 156f - tx, 134f)
        t(x, extras(x, true), 14f, 190f, 11f, x.sub, maxW = 142f)
        days(x).forEachIndexed { i, d ->
            val cx = 33f + i * 52f
            t(x, dn(d), cx, 210f, 10.5f, x.sub, 'c', 46f)
            icon(x, d.code, true, cx, 223f, 16f)
            t(x, "${d.max}°/${d.min}°", cx, 243f, 11f, a = 'c', maxW = 48f)
        }
    }

    /** 8 · Şerit (4x1): logo, konum-tarih, dikey çift çizgi, saat, ikon-derece. */
    private fun serit(x: X) {
        logo(x, 30f, 45f, 13f)
        t(x, loc(x), 52f, 40f, 13f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 84f, bold = true)
        t(x, date(x, "EEE, d MMM"), 52f, 60f, 11f, x.sub, maxW = 84f)
        bar(x, 142f, 22f, 144f, 68f, YEL); bar(x, 147f, 22f, 149f, 68f, RED)
        clock(x, 158f, 62f, 44f, 96f, 22f)
        val dr = nowIcon(x, 274f, 40f, 34f)
        val tx = max(296f, 274f + dr / 2 + 4f)
        temp(x, tx, 54f, 26f, 344f - tx, 30f)
        t(x, rain(x)?.let { "%$it" } ?: (feels(x)?.let { "His $it°" } ?: ""), tx, 72f, 10.5f, x.sub, maxW = 344f - tx)
    }

    /** 9 · Pano (4x4) */
    private fun pano(x: X) {
        t(x, loc(x), 22f, 42f, 18f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 260f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 22f, 64f, 13f, x.sub, maxW = 260f)
        logo(x, 328f, 44f, 16f)
        clock(x, 18f, 162f, 104f, 324f, 82f)
        bar(x, 22f, 182f, 230f, 185f, YEL); bar(x, 236f, 182f, 338f, 185f, RED)
        val dr = nowIcon(x, 58f, 236f, 66f)
        val tx = 58f + dr / 2 + 6f
        temp(x, tx, 258f, 58f, 214f - tx, 202f)
        t(x, feels(x)?.let { "Hissedilen $it°" } ?: "", 338f, 230f, 14f, x.sub, 'r', 120f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 338f, 254f, 14f, x.sub, 'r', 120f)
        days(x).forEachIndexed { i, d ->
            val x0 = 22f + i * 108f; val cx = x0 + 50f
            card(x, x0, 278f, x0 + 100f, 342f, 14f)
            t(x, dn(d), cx, 298f, 13f, a = 'c', maxW = 88f, bold = true)
            icon(x, d.code, true, cx, 314f, 22f)
            t(x, "${d.max}° / ${d.min}°", cx, 336f, 12f, x.sub, 'c', 88f)
        }
    }

    /** 10 · Akordiyon: üç katlı panel, her kat soldan sağa gölgelenir. */
    private fun akordiyon(x: X) {
        if (x.op > .02f) {
            val a = (255 * x.op).toInt()
            val base = x.th.bg
            fun shade(col: Int, f: Float) = Color.argb(a, (Color.red(col) * f).toInt().coerceIn(0, 255), (Color.green(col) * f).toInt().coerceIn(0, 255), (Color.blue(col) * f).toInt().coerceIn(0, 255))
            fun lift(col: Int, add: Int) = Color.rgb((Color.red(col) + add).coerceAtMost(255), (Color.green(col) + add).coerceAtMost(255), (Color.blue(col) + add).coerceAtMost(255))
            for ((x0, x1, top) in listOf(Triple(0f, 172f, 12), Triple(172f, 264f, 22), Triple(264f, 360f, 14))) {
                x.cv.drawRect(x.px(x0), 0f, x.px(x1), x.py(190f), Paint().apply {
                    shader = LinearGradient(x.px(x0), 0f, x.px(x1), 0f, shade(lift(base, top), 1f), shade(base, .9f), Shader.TileMode.CLAMP)
                })
            }
            x.cv.drawRect(x.px(171f), 0f, x.px(172f), x.py(190f), Paint().apply { color = Color.argb((a * .6f).toInt(), 0, 0, 0) })
            x.cv.drawRect(x.px(263f), 0f, x.px(264f), x.py(190f), Paint().apply { color = Color.argb((a * .6f).toInt(), 0, 0, 0) })
        }
        bar(x, 20f, 22f, 60f, 24f, YEL); bar(x, 64f, 22f, 84f, 24f, RED)
        t(x, loc(x), 20f, 50f, 14f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 140f, bold = true)
        clock(x, 18f, 118f, 50f, 142f, 68f)
        t(x, date(x, "EEEE, d MMMM"), 20f, 142f, 12.5f, x.sub, maxW = 140f)
        nowIcon(x, 218f, 52f, 46f)
        temp(x, 218f, 112f, 34f, 80f, 84f, 'c')
        t(x, feels(x)?.let { "His $it°" } ?: "", 218f, 136f, 11f, x.sub, 'c', 82f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 218f, 152f, 11f, x.sub, 'c', 82f)
        logo(x, 218f, 172f, 10f)
        days(x).forEachIndexed { i, d ->
            val y = 44f + i * 48f
            t(x, dn(d), 276f, y, 12f, maxW = 40f, bold = true)
            icon(x, d.code, true, 330f, y - 4f, 20f)
            t(x, "${d.max}° / ${d.min}°", 276f, y + 18f, 11.5f, x.sub, maxW = 74f)
        }
    }

    /** 11 · Katlanır: ortadan katlanmış kart (üst/alt yarı ayrı gölge), katta sarı-kırmızı uçlar, sağ üstte kıvrık köşe. */
    private fun katlanir(x: X) {
        val a = (255 * x.op).toInt()
        val bg = x.th.bg
        fun f(col: Int, k: Float) = Color.argb(a, (Color.red(col) * k).toInt().coerceIn(0, 255), (Color.green(col) * k).toInt().coerceIn(0, 255), (Color.blue(col) * k).toInt().coerceIn(0, 255))
        if (x.op > .02f) {
            x.cv.drawRect(0f, 0f, x.px(360f), x.py(104f), Paint().apply { shader = LinearGradient(0f, 0f, 0f, x.py(104f), f(bg, 1.12f), f(bg, .9f), Shader.TileMode.CLAMP) })
            x.cv.drawRect(0f, x.py(104f), x.px(360f), x.py(190f), Paint().apply { shader = LinearGradient(0f, x.py(104f), 0f, x.py(190f), f(bg, .76f), f(bg, 1f), Shader.TileMode.CLAMP) })
            x.cv.drawRect(0f, x.py(103f), x.px(360f), x.py(104.5f), Paint().apply { color = f(bg, .5f) })
        }
        bar(x, 0f, 101f, 14f, 107f, YEL); bar(x, 346f, 101f, 360f, 107f, RED)
        // kıvrık köşe: köşeyi boşalt, altını sarı göster
        x.cv.drawPath(Path().apply { moveTo(x.px(318f), 0f); lineTo(x.px(360f), 0f); lineTo(x.px(360f), x.py(42f)); close() },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
        x.cv.drawPath(Path().apply { moveTo(x.px(318f), 0f); lineTo(x.px(360f), x.py(42f)); lineTo(x.px(318f), x.py(42f)); close() },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (x.lines) YEL else f(bg, 1.3f) })
        t(x, loc(x), 20f, 34f, 15f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 200f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 20f, 52f, 12f, x.sub, maxW = 200f)
        clock(x, 18f, 94f, 44f, 200f, 60f)
        logo(x, 282f, 62f, 16f)
        val dr = nowIcon(x, 40f, 146f, 40f)
        val tx = 40f + dr / 2 + 4f
        temp(x, tx, 158f, 30f, 118f - tx, 128f)
        t(x, feels(x)?.let { "Hissedilen $it°" } ?: "", 124f, 140f, 11.5f, x.sub, maxW = 94f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 124f, if (feels(x) != null) 160f else 140f, 11.5f, x.sub, maxW = 94f)
        days(x).forEachIndexed { i, d ->
            val cx = 248f + i * 38f
            t(x, dn(d), cx, 130f, 10.5f, x.sub, 'c', 34f)
            icon(x, d.code, true, cx, 146f, 16f)
            t(x, "${d.max}°", cx, 170f, 12f, a = 'c', maxW = 34f)
        }
    }

    /** 12 · Hap: her bilgi kendi hapında; logo sarı-kırmızı halkalı dairede. */
    private fun hap(x: X) {
        card(x, 12f, 12f, 254f, 96f, 42f)
        bar(x, 30f, 36f, 33f, 72f, YEL)
        t(x, loc(x), 44f, 38f, 12.5f, Ink.get(x.c, Ink.LOC) ?: x.sub, maxW = 196f, bold = true)
        clock(x, 42f, 84f, 42f, 200f, 44f)
        if (x.op > .02f) x.cv.drawCircle(x.px(306f), x.py(54f), 42f * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = x.th.card; alpha = (255 * x.op).toInt() })
        if (x.lines) {
            val r = RectF(x.px(306f) - 40f * x.u, x.py(54f) - 40f * x.u, x.px(306f) + 40f * x.u, x.py(54f) + 40f * x.u)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f * x.u }
            x.cv.drawArc(r, 90f, 180f, false, p.apply { color = YEL }); x.cv.drawArc(r, 270f, 180f, false, Paint(p).apply { color = RED })
        }
        logo(x, 306f, 54f, 28f)
        card(x, 12f, 104f, 112f, 140f, 18f)
        val dr = nowIcon(x, 34f, 122f, 26f)
        val tx = 34f + dr / 2 + 4f
        temp(x, tx, 130f, 22f, 106f - tx, 110f)
        card(x, 118f, 104f, 232f, 140f, 18f)
        t(x, date(x, "EEE, d MMM"), 175f, 127f, 12f, a = 'c', maxW = 100f)
        card(x, 238f, 104f, 348f, 140f, 18f)
        t(x, extras(x, true, " · ").replace("Yağış ", ""), 293f, 127f, 12f, x.sub, 'c', 96f)
        days(x).forEachIndexed { i, d ->
            val x0 = 12f + i * 114f
            card(x, x0, 148f, x0 + 108f, 180f, 16f)
            t(x, dn(d), x0 + 14f, 169f, 11.5f, maxW = 28f, bold = true)
            icon(x, d.code, true, x0 + 50f, 164f, 16f)
            t(x, "${d.max}°/${d.min}°", x0 + 96f, 169f, 11f, x.sub, 'r', 38f)
        }
    }

    /** 13 · İnce uzun (4x1 ince): tek satır, altta ince çift renkli çizgi. */
    private fun ince(x: X) {
        logo(x, 24f, 30f, 11f)
        t(x, loc(x), 42f, 27f, 12f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 86f, bold = true)
        t(x, date(x, "EEE, d MMM"), 42f, 44f, 10.5f, x.sub, maxW = 86f)
        clock(x, 142f, 43f, 34f, 90f, 14f)
        val dr = nowIcon(x, 252f, 30f, 28f)
        val tx = max(270f, 252f + dr / 2 + 3f)
        temp(x, tx, 40f, 22f, 306f - tx, 18f)
        t(x, feels(x)?.let { "His $it°" } ?: "", 344f, 27f, 10.5f, x.sub, 'r', 36f)
        t(x, rain(x)?.let { "%$it" } ?: "", 344f, 44f, 10.5f, x.sub, 'r', 36f)
        bar(x, 20f, 55f, 200f, 56.5f, YEL); bar(x, 204f, 55f, 340f, 56.5f, RED)
    }
    /* ================= Çerçeve ailesi ================= */

    /** Çerçeve kart: üç sütun ayrı kartlarda, köşebentler kartların dış köşelerinde. */
    private fun cKart(x: X) {
        card(x, 10f, 10f, 112f, 180f, 16f); card(x, 120f, 10f, 240f, 180f, 16f); card(x, 248f, 10f, 350f, 180f, 16f)
        brackets(x, 4f, 4f, 356f, 186f, 40f)
        cerceveBody(x, false)
    }

    /** Çerçeve ince (4x1) ve Çerçeve hap (4x1, yuvarlak uçlu): ikon-derece | konum-saat-tarih | logo | 3 gün. */
    private fun cInce(x: X, pill: Boolean) {
        if (pill) {
            if (x.lines) {
                val r = 45f - 6f
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f * x.u; strokeCap = Paint.Cap.ROUND }
                x.cv.drawArc(RectF(x.px(6f), x.py(6f), x.px(6f) + 2 * r * x.u, x.py(84f)), 110f, 140f, false, p.apply { color = YEL })
                x.cv.drawArc(RectF(x.px(354f) - 2 * r * x.u, x.py(6f), x.px(354f), x.py(84f)), -70f, 140f, false, Paint(p).apply { color = RED })
            }
        } else brackets(x, 8f, 8f, 352f, 82f, 26f)
        val l0 = if (pill) 30f else 18f
        val tx = rowIT(x, l0, 118f, 42f, 40f, 66f, 30f, 52f, 26f)
        t(x, extras(x, true, " · ").replace("Yağış ", ""), tx, 70f, 10f, x.sub, maxW = 118f - tx)
        if (!pill) hair(x, 120f, 20f, 120f, 70f)
        t(x, loc(x), 178f, 26f, 11.5f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 108f, bold = true)
        clock(x, 178f, 62f, 36f, 108f, 32f, 'c')
        t(x, date(x, "EEE, d MMM"), 178f, 78f, 10f, x.sub, 'c', 108f)
        logo(x, 244f, 45f, 9f)
        val c0 = if (pill) 268f else 272f; val step = if (pill) 28f else 30f
        days(x).forEachIndexed { i, d ->
            val cx = c0 + i * step
            t(x, dn(d), cx, 28f, 10f, x.sub, 'c', step - 2f)
            icon(x, d.code, true, cx, 45f, 16f, 22f)
            t(x, "${d.max}°", cx, 70f, 11.5f, a = 'c', maxW = step - 2f)
        }
    }

    /** Çerçeve kare (2x2) */
    private fun cKare(x: X) {
        brackets(x, 10f, 10f, 160f, 160f, 30f)
        t(x, loc(x), 80f, 32f, 12.5f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 112f, bold = true)
        logo(x, 148f, 26f, 9f)
        clock(x, 85f, 82f, 44f, 140f, 40f, 'c')
        t(x, date(x, "EEEE, d MMMM"), 85f, 100f, 10.5f, x.sub, 'c', 140f)
        hair(x, 22f, 110f, 148f, 110f)
        rowIT(x, 18f, 98f, 134f, 34f, 46f, 26f, 145f, 122f)
        t(x, feels(x)?.let { "His $it°" } ?: "", 148f, 132f, 10.5f, x.sub, 'r', 48f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 148f, 149f, 10.5f, x.sub, 'r', 48f)
    }

    /** Çerçeve dikey (2x3) */
    private fun cDikey(x: X) {
        brackets(x, 10f, 10f, 160f, 260f, 34f)
        t(x, loc(x), 85f, 34f, 13f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 140f, bold = true)
        clock(x, 85f, 90f, 46f, 146f, 44f, 'c')
        t(x, date(x, "EEEE, d MMMM"), 85f, 108f, 11f, x.sub, 'c', 146f)
        val lr = min(10f * GS.logoSize(x.c) / 100f, 12.5f)
        hair(x, 22f, 128f, 85f - lr - 8f, 128f); hair(x, 85f + lr + 8f, 128f, 148f, 128f)
        logo(x, 85f, 128f, 10f)
        stack(x, 85f, 144f, 214f, 40f, 66f, 32f, 140f, listOf(extras(x, true, " · ")), 10.5f, 16f)
        hair(x, 22f, 222f, 148f, 222f)
        days(x).forEachIndexed { i, d ->
            val cx = 33f + i * 44f
            t(x, dn(d), cx, 238f, 10.5f, x.sub, 'c', 44f)
            icon(x, d.code, true, cx - 10f, 251f, 14f, 18f)
            t(x, "${d.max}°", cx + 2f, 256f, 11f, maxW = 22f)
        }
    }

    /** Çerçeve geniş (4x3) */
    private fun cGenis(x: X) {
        brackets(x, 12f, 12f, 348f, 268f, 52f)
        t(x, loc(x), 26f, 42f, 16f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 200f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 334f, 42f, 12.5f, x.sub, 'r', 110f)
        clock(x, 180f, 126f, 80f, 300f, 60f, 'c')
        val lr = min(12f * GS.logoSize(x.c) / 100f, 15f)
        hair(x, 26f, 150f, 180f - lr - 10f, 150f); hair(x, 180f + lr + 10f, 150f, 334f, 150f)
        logo(x, 180f, 150f, 12f)
        rowIT(x, 26f, 210f, 196f, 52f, 72f, 44f, 212f, 172f)
        t(x, feels(x)?.let { "Hissedilen $it°" } ?: "", 334f, 192f, 13f, x.sub, 'r', 118f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 334f, 214f, 13f, x.sub, 'r', 118f)
        days(x).forEachIndexed { i, d ->
            val cx = 70f + i * 110f
            t(x, dn(d), cx - 44f, 250f, 12.5f, maxW = 30f, bold = true)
            icon(x, d.code, true, cx - 2f, 245f, 18f, 24f)
            t(x, "${d.max}°/${d.min}°", cx + 46f, 250f, 12f, x.sub, 'r', 38f)
        }
    }
    /* ================= Atmosfer serisi: büyük parlak ikon, ince yazı, havaya göre sade degrade ================= */

    private fun customIcons(x: X): Boolean {
        val id = Cfg.current() ?: return false; val p = WeatherRepo.prefs(x.c)
        return p.contains(Cfg.wkey(id, "iconShape")) || p.contains(Cfg.wkey(id, "iconStyle"))
    }
    /** Tahmin satırı ikonu: kullanıcı set seçmediyse ince çizgi ikon, ikincil yazı renginde. */
    private fun fcIcon(x: X, code: Int, cxd: Float, cyd: Float, sizeDp: Float) {
        if (customIcons(x)) { iconAt(x, code, true, cxd, cyd, sizeDp); return }
        try {
            val b = android.graphics.BitmapFactory.decodeResource(x.c.resources, Style.iconOf(SH_LINE, 0, code, true)) ?: return
            val sz = sizeDp * x.u; val cx = x.px(cxd); val cy = x.py(cyd)
            x.cv.drawBitmap(b, null, RectF(cx - sz / 2, cy - sz / 2, cx + sz / 2, cy + sz / 2), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = android.graphics.PorterDuffColorFilter(x.sub, PorterDuff.Mode.SRC_IN); alpha = 230 })
        } catch (e: Exception) { }
    }
    private fun cond(x: X) = if (!Combo.show(x.c, "desc")) "" else x.w?.let { WeatherRepo.label(it.code) } ?: ""
    private fun hasLogo(x: X) = GS.logoFile(x.c).exists()
    private fun hairA(x: X, x0: Float, y0: Float, x1: Float, y1: Float) =
        x.cv.drawRect(x.px(x0), x.py(y0), max(x.px(x1), x.px(x0) + max(1f, .6f * x.u)), max(x.py(y1), x.py(y0) + max(1f, .6f * x.u)),
            Paint().apply { color = x.sub; alpha = 70 })
    private fun pinLoc(x: X, s: String, xd: Float, yd: Float, size: Float, a: Char, maxW: Float) {
        if (s.isEmpty()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = x.textTf; textSize = size * x.u * min(Combo.textMul, 1.2f) }
        var tw = min(p.measureText(s), (maxW - size * .9f) * x.sx)
        val pin = size * .62f * x.u
        val left = when (a) { 'c' -> x.px(xd) - (tw + pin * 1.3f) / 2; 'r' -> x.px(xd) - tw - pin * 1.3f; else -> x.px(xd) }
        val pcx = left + pin / 2; val pcy = x.py(yd) - size * .38f * x.u
        val pp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ink.get(x.c, Ink.LOC) ?: x.ink; style = Paint.Style.STROKE; strokeWidth = max(1.2f, size * .09f * x.u) }
        x.cv.drawCircle(pcx, pcy, pin * .42f, pp)
        x.cv.drawCircle(pcx, pcy, pin * .12f, Paint(pp).apply { style = Paint.Style.FILL })
        t(x, s, (left + pin * 1.3f) / x.sx, yd, size, Ink.get(x.c, Ink.LOC) ?: x.ink, 'l', tw / x.sx + 1f)
    }

    /** Atmosfer (4x2): solda büyük ikon ve durum, sağda konum, ince saat, tarih, derece ve ek bilgi. */
    private fun atGenis(x: X) {
        val w = x.w
        val d = min(124f * x.isc, 156f)
        w?.let { iconAt(x, it.code, it.isDay, 84f, 84f, d) }
        t(x, cond(x), 84f, 178f, 12.5f, x.sub, 'c', 150f)
        val logo = hasLogo(x)
        if (logo) logo(x, 334f, 30f, 10f)
        pinLoc(x, loc(x), 176f, 34f, 13f, 'l', if (logo) 140f else 168f)
        clock(x, 174f, 94f, 62f, 172f, 44f)
        t(x, date(x, "EEEE, d MMMM"), 176f, 114f, 12f, x.sub, maxW = 168f)
        hairA(x, 176f, 126f, 344f, 126f)
        val f = feels(x); val r = rain(x)
        val rw = if (f != null || r != null) 76f else 0f
        temp(x, 174f, 172f, 46f, 344f - 174f - rw, 134f)
        if (f != null) t(x, "His $f°", 344f, 154f, 12f, x.sub, 'r', 74f)
        if (r != null) t(x, "Yağış %$r", 344f, if (f != null) 172f else 154f, 12f, x.sub, 'r', 74f)
    }

    /** Atmosfer kare (2x2): üstte konum, saat ve tarih; altta büyük ikon ve derece. */
    private fun atKare(x: X) {
        val w = x.w
        pinLoc(x, loc(x), 16f, 26f, 11.5f, 'l', 138f)
        clock(x, 14f, 70f, 44f, 142f, 34f)
        t(x, date(x, "EEE, d MMM"), 16f, 88f, 11f, x.sub, maxW = 142f)
        val d = min(64f * x.isc, 70f)
        w?.let { iconAt(x, it.code, it.isDay, 12f + d / 2, 164f - d / 2, d) }
        val tx = 12f + d + 4f
        temp(x, 158f, 152f, 40f, 158f - tx, 104f, 'r')
    }

    /** Atmosfer şerit (4x1): büyük ikon, derece | ince saat | konum ve tarih. */
    private fun atSerit(x: X) {
        val w = x.w
        val d = min(70f * x.isc, 84f)
        w?.let { iconAt(x, it.code, it.isDay, 12f + d / 2, 45f, d) }
        val tx = 12f + d + 2f
        temp(x, tx, 60f, 40f, 156f - tx - 4f, 24f)
        hairA(x, 158f, 22f, 158f, 68f)
        clock(x, 168f, 60f, 42f, 104f, 22f)
        t(x, loc(x), 344f, 40f, 12f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'r', 68f)
        t(x, date(x, "EEE, d MMM"), 344f, 58f, 11f, x.sub, 'r', 68f)
    }

    /** Atmosfer dikey (2x3): konum, saat, tarih; ortada büyük ikon; altında derece ve ek bilgi. */
    private fun atDikey(x: X) {
        pinLoc(x, loc(x), 85f, 30f, 12f, 'c', 146f)
        clock(x, 85f, 84f, 52f, 146f, 40f, 'c')
        t(x, date(x, "EEEE, d MMMM"), 85f, 104f, 11.5f, x.sub, 'c', 146f)
        stack(x, 85f, 114f, 250f, 74f, 104f, 42f, 146f, listOf(extras(x, true, " · "), cond(x)), 11f, 16f)
    }

    /** Atmosfer büyük (4x4): referans düzen — başlıkta konum, solda dev ikon, sağda saat ve derece, altta 3 gün. */
    private fun atBuyuk(x: X) {
        val w = x.w
        val logo = hasLogo(x)
        pinLoc(x, loc(x), 180f, 40f, 16f, 'c', if (logo) 250f else 300f)
        if (logo) logo(x, 330f, 36f, 11f)
        hairA(x, 24f, 56f, 336f, 56f)
        val d = min(140f * x.isc, 168f)
        w?.let { iconAt(x, it.code, it.isDay, 100f, 144f, d) }
        t(x, cond(x), 100f, 246f, 13.5f, x.sub, 'c', 160f)
        t(x, date(x, "EEEE, d MMMM"), 196f, 92f, 12.5f, x.sub, maxW = 140f)
        clock(x, 194f, 148f, 58f, 142f, 100f)
        hairA(x, 196f, 164f, 336f, 164f)
        temp(x, 194f, 222f, 58f, 142f, 178f)
        feels(x)?.let { t(x, "Hissedilen $it°", 196f, 246f, 12.5f, x.sub, maxW = 140f) }
        rain(x)?.let { t(x, "Yağış %$it", 196f, if (feels(x) != null) 264f else 246f, 12.5f, x.sub, maxW = 140f) }
        hairA(x, 24f, 282f, 336f, 282f)
        days(x).forEachIndexed { i, dd ->
            val cx = 76f + i * 104f
            t(x, dn(dd), cx, 304f, 13f, x.ink, 'c', 90f)
            fcIcon(x, dd.code, cx, 324f, 22f)
            t(x, "${dd.max}° / ${dd.min}°", cx, 350f, 12f, x.sub, 'c', 90f)
        }
    }
    /* ================= Galatasaray: Çerçeve'den türeyen yuvarlak hatlı seri ================= */
    private fun rl(x: X, x0: Float, y0: Float, x1: Float, y1: Float, col: Int, w: Float = 2.2f) {
        if (!x.lines) return
        x.cv.drawLine(x.px(x0), x.py(y0), x.px(x1), x.py(y1), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; strokeWidth = w * x.u; strokeCap = Paint.Cap.ROUND })
    }
    private fun arcD(x: X, cx: Float, cy: Float, r: Float, a0: Float, sweep: Float, col: Int, w: Float = 2.2f) {
        if (!x.lines) return
        x.cv.drawArc(RectF(x.px(cx) - r * x.u, x.py(cy) - r * x.u, x.px(cx) + r * x.u, x.py(cy) + r * x.u), a0, sweep, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; strokeWidth = w * x.u; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND })
    }
    private fun disc(x: X, cx: Float, cy: Float, r: Float, col: Int? = null) {
        val a = tileA(x); if (a < .02f) return
        x.cv.drawCircle(x.px(cx), x.py(cy), r * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col ?: tileCol(x); alpha = (255 * a).toInt() })
    }
    private fun lineLen(x: X) = min(12f * GS.logoSize(x.c) / 100f, 15f)
    private fun gDays(x: X, x0: Float, x1: Float, y0: Float, step: Float, isz: Float) = days(x).forEachIndexed { i, d ->
        val y = y0 + i * step
        t(x, dn(d), x0, y + 5f, 12.5f, maxW = 28f, bold = true)
        icon(x, d.code, true, (x0 + x1) / 2 + 2f, y, isz, isz * 1.3f)
        t(x, "${d.max}°", x1, y + 5f, 12.5f, x.sub, 'r', 30f)
    }

    /** Renkli ayraç (yay=false): saatin solunda kırmızı, sağında sarı çizgi. Yay köşe (yay=true): kartın köşesini izleyen sarı ve kırmızı yaylar. */
    private fun gRenkli(x: X, yay: Boolean) {
        stack(x, 62f, 18f, 176f, 64f, 96f, 36f, 92f, listOf(feels(x)?.let { "His $it°" } ?: "", rain(x)?.let { "Yağış %$it" } ?: ""))
        if (yay) {
            arcD(x, 30f, 30f, 22f, 180f, 90f, YEL, 2.4f); rl(x, 30f, 8f, 64f, 8f, YEL, 2.4f); rl(x, 8f, 30f, 8f, 64f, YEL, 2.4f)
            arcD(x, 330f, 160f, 22f, 0f, 90f, RED, 2.4f); rl(x, 330f, 182f, 296f, 182f, RED, 2.4f); rl(x, 352f, 160f, 352f, 126f, RED, 2.4f)
            hair(x, 116f, 46f, 116f, 146f); hair(x, 244f, 46f, 244f, 146f)
        } else { rl(x, 116f, 40f, 116f, 150f, RED); rl(x, 244f, 40f, 244f, 150f, YEL) }
        t(x, loc(x), 180f, 44f, 14f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 108f, bold = true)
        clock(x, 180f, 108f, 54f, 108f, 58f, 'c')
        t(x, date(x, "EEEE, d MMMM"), 180f, 132f, 12f, x.sub, 'c', 108f)
        logo(x, 180f, 160f, 12f)
        gDays(x, 256f, 334f, 62f, 32f, 24f)
    }

    /** Halka: ikon yuvarlak zeminde, logo sarı-kırmızı halkada, tarih hap içinde, günler yuvarlak köşeli kutuda. */
    private fun gHalka(x: X) {
        disc(x, 62f, 62f, 44f)
        nowIcon(x, 62f, 62f, 70f, 88f)
        temp(x, 62f, 140f, 36f, 100f, 108f, 'c')
        t(x, extras(x, true, " · ").replace("Yağış ", ""), 62f, 162f, 11f, x.sub, 'c', 104f)
        val lr = lineLen(x) + 4f
        arcD(x, 180f, 34f, lr, 90f, 180f, YEL); arcD(x, 180f, 34f, lr, 270f, 180f, RED)
        logo(x, 180f, 34f, 12f)
        clock(x, 180f, 106f, 50f, 118f, 60f, 'c')
        val ds = date(x, "EEEE, d MMMM")
        if (ds.isNotEmpty()) {
            x.cv.drawRoundRect(RectF(x.px(124f), x.py(120f), x.px(236f), x.py(142f)), 11f * x.u, 11f * x.u,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f * x.u; color = x.sub; alpha = 110 })
            t(x, ds, 180f, 136f, 11f, x.sub, 'c', 100f)
        }
        t(x, loc(x), 180f, 168f, 12.5f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 118f, bold = true)
        if (days(x).isNotEmpty()) {
            card(x, 250f, 18f, 346f, 172f, 18f)
            hair(x, 268f, 72f, 328f, 72f); hair(x, 268f, 116f, 328f, 116f)
            gDays(x, 262f, 336f, 50f, 44f, 26f)
        }
    }

    /** Ufuk çizgisi: üstte büyük saat, altında kırmızı - logo - sarı çizgi, altta hava ve 3 gün. */
    private fun gUfuk(x: X) {
        t(x, loc(x), 24f, 34f, 14f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 190f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 336f, 34f, 12f, x.sub, 'r', 118f)
        clock(x, 180f, 98f, 62f, 220f, 44f, 'c')
        val lr = lineLen(x)
        rl(x, 24f, 116f, 180f - lr - 8f, 116f, RED, 2f); rl(x, 180f + lr + 8f, 116f, 336f, 116f, YEL, 2f)
        logo(x, 180f, 116f, 12f)
        val tx = rowIT(x, 24f, 112f, 154f, 46f, 56f, 32f, 166f, 136f)
        val ex = max(118f, tx + 44f)
        t(x, feels(x)?.let { "His $it°" } ?: "", ex, 148f, 11.5f, x.sub, maxW = 214f - ex)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", ex, 166f, 11.5f, x.sub, maxW = 214f - ex)
        days(x).forEachIndexed { i, d ->
            val cx = 232f + i * 38f
            t(x, dn(d), cx, 140f, 11f, x.sub, 'c', 34f)
            icon(x, d.code, true, cx, 156f, 20f, 24f)
            t(x, "${d.max}°", cx, 177f, 12f, a = 'c', maxW = 34f)
        }
    }

    /** Kapsül: solda yuvarlak köşeli hava karosu, ortada saat ve sarı-kırmızı alt çizgi, sağda gün hapları. */
    private fun gKapsul(x: X) {
        card(x, 14f, 14f, 108f, 176f, 26f)
        stack(x, 61f, 22f, 172f, 58f, 84f, 34f, 86f, listOf(feels(x)?.let { "His $it°" } ?: "", rain(x)?.let { "Yağış %$it" } ?: ""), 11f, 15f)
        t(x, loc(x), 184f, 42f, 13.5f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 124f, bold = true)
        clock(x, 184f, 104f, 54f, 124f, 56f, 'c')
        rl(x, 140f, 118f, 181f, 118f, YEL, 2.4f); rl(x, 187f, 118f, 228f, 118f, RED, 2.4f)
        t(x, date(x, "EEEE, d MMMM"), 184f, 140f, 12f, x.sub, 'c', 124f)
        logo(x, 184f, 164f, 11f)
        days(x).forEachIndexed { i, d ->
            val y0 = 18f + i * 54f
            card(x, 258f, y0, 346f, y0 + 46f, 23f)
            icon(x, d.code, true, 280f, y0 + 23f, 28f, 34f)
            t(x, dn(d), 300f, y0 + 20f, 12f, maxW = 40f, bold = true)
            t(x, "${d.max}° / ${d.min}°", 300f, y0 + 36f, 10.5f, x.sub, maxW = 42f)
        }
    }

    /** Şerit (4x1, yuvarlak uçlu): ikon-derece | kırmızı | konum-saat-tarih | sarı | 3 gün. */
    private fun gSerit(x: X) {
        val tx = rowIT(x, 22f, 114f, 45f, 48f, 66f, 30f, 56f, 30f)
        t(x, rain(x)?.let { "%$it" } ?: "", tx, 72f, 10f, x.sub, maxW = 114f - tx)
        rl(x, 118f, 24f, 118f, 66f, RED); rl(x, 242f, 24f, 242f, 66f, YEL)
        t(x, loc(x), 180f, 26f, 11f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 112f, bold = true)
        clock(x, 180f, 62f, 36f, 112f, 32f, 'c')
        t(x, date(x, "EEE, d MMM"), 180f, 78f, 10f, x.sub, 'c', 112f)
        days(x).forEachIndexed { i, d ->
            val cx = 266f + i * 28f
            t(x, dn(d), cx, 28f, 9.5f, x.sub, 'c', 26f)
            icon(x, d.code, true, cx, 45f, 18f, 22f)
            t(x, "${d.max}°", cx, 70f, 11f, a = 'c', maxW = 26f)
        }
    }

    /** Kare (2x2): saat, altında kırmızı - logo - sarı çizgi, altta hava. */
    private fun gKare(x: X) {
        t(x, loc(x), 85f, 30f, 12f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 140f, bold = true)
        clock(x, 85f, 80f, 46f, 146f, 40f, 'c')
        t(x, date(x, "EEEE, d MMMM"), 85f, 98f, 10.5f, x.sub, 'c', 146f)
        val lr = min(10f * GS.logoSize(x.c) / 100f, 12.5f)
        rl(x, 16f, 114f, 85f - lr - 6f, 114f, RED, 2f); rl(x, 85f + lr + 6f, 114f, 154f, 114f, YEL, 2f)
        logo(x, 85f, 114f, 10f)
        rowIT(x, 18f, 100f, 144f, 40f, 48f, 28f, 154f, 128f)
        t(x, feels(x)?.let { "His $it°" } ?: "", 154f, 140f, 10.5f, x.sub, 'r', 54f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 154f, 156f, 10.5f, x.sub, 'r', 54f)
    }
    /* ================= Yeni fikirler: halka saat, gün yayı, saatlik eğri, forma ================= */
    private fun mixC(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return Color.rgb((Color.red(a) + (Color.red(b) - Color.red(a)) * k).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * k).toInt(), (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).toInt())
    }
    private fun accA(x: X) = if (x.lines) YEL else x.ink
    private fun accB(x: X) = if (x.lines) RED else x.sub
    private fun mins(hm: String?): Int? = hm?.takeIf { it.length >= 5 }?.let { it.substring(0, 2).toIntOrNull()?.times(60)?.plus(it.substring(3, 5).toIntOrNull() ?: 0) }

    /** Halka saat: dakika ilerledikçe dolan sarı→kırmızı halka; içinde konum-saat-tarih, tepesinde logo; sağda hava ve 3 gün. */
    private fun xHalka(x: X) {
        val cx = 92f; val cy = 95f; val r = 72f
        val rect = RectF(x.px(cx) - r * x.u, x.py(cy) - r * x.u, x.px(cx) + r * x.u, x.py(cy) + r * x.u)
        val sw = 6f * x.u
        x.cv.drawOval(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; color = x.th.hair; alpha = (255 * max(x.op, .5f)).toInt() })
        val m = java.util.Calendar.getInstance().get(java.util.Calendar.MINUTE)
        val sweep = max(2f, m / 60f * 360f)
        val n = 60
        for (i in 0 until n) {
            val a0 = -90f + sweep * i / n
            x.cv.drawArc(rect, a0, sweep / n + .8f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = sw; color = mixC(accA(x), accB(x), i / n.toFloat()) })
        }
        logo(x, cx, cy - r, 11f)
        t(x, WeatherRepo.city(x.c).substringBefore(",").takeIf { Combo.show(x.c, "loc") } ?: "", cx, 76f, 11.5f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 100f, bold = true)
        clock(x, cx, 112f, 40f, 104f, 82f, 'c')
        t(x, date(x, "EEE, d MMM"), cx, 130f, 10.5f, x.sub, 'c', 100f)
        val d = min(74f * x.isc, 96f)
        x.w?.let { iconAt(x, it.code, it.isDay, 196f + d / 2, 62f, d) }
        val tx = 196f + d + 4f
        temp(x, 344f, 84f, 46f, 344f - tx, 46f, 'r')
        t(x, extras(x, true, "  ·  "), 344f, 112f, 11.5f, x.sub, 'r', 150f)
        days(x).forEachIndexed { i, dd ->
            val xx = 214f + i * 56f
            t(x, dn(dd), xx, 144f, 11f, x.sub, 'c', 50f)
            icon(x, dd.code, true, xx, 160f, 20f, 24f)
            t(x, "${dd.max}°", xx, 181f, 12f, a = 'c', maxW = 50f)
        }
    }

    /** Gün yayı: güneş, gün doğumu ile batımı arasındaki yayda ilerler (gece ay); üstte konum, saat ve hava. */
    private fun xGunes(x: X) {
        t(x, loc(x), 20f, 34f, 14f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 196f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 340f, 34f, 12f, x.sub, 'r', 120f)
        clock(x, 18f, 96f, 56f, 170f, 46f)
        val d = min(60f * x.isc, 72f)
        x.w?.let { iconAt(x, it.code, it.isDay, 224f + d / 2 - 0f, 70f, d) }
        temp(x, 344f, 86f, 40f, 344f - (224f + d + 4f), 48f, 'r')
        t(x, extras(x, true, " · ").replace("Yağış ", ""), 344f, 106f, 11f, x.sub, 'r', 110f)
        val x0 = 30f; val x1 = 330f; val base = 172f; val peak = 124f
        fun pt(uu: Float) = Pair(x.px(x0 + (x1 - x0) * uu), x.py(base - (base - peak) * kotlin.math.sin(Math.PI * uu).toFloat()))
        hair(x, x0 - 10f, base, x1 + 10f, base)
        val sr = mins(x.w?.sunrise) ?: 7 * 60; val ss = mins(x.w?.sunset) ?: 17 * 60
        val cal = java.util.Calendar.getInstance(); val now = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val day = now in sr..ss
        val prog = if (day) (now - sr) / max(1f, (ss - sr).toFloat()) else {
            val len = 1440 - (ss - sr); val since = if (now > ss) now - ss else now + 1440 - ss; since / max(1f, len.toFloat()) }
        val n = 80
        val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = x.sub; alpha = 120; strokeWidth = 1.4f * x.u; strokeCap = Paint.Cap.ROUND }
        for (i in 0 until n step 2) { val (ax, ay) = pt(i / n.toFloat()); val (bx, by) = pt((i + 1) / n.toFloat()); x.cv.drawLine(ax, ay, bx, by, dash) }
        val k = (prog * n).toInt().coerceIn(0, n)
        for (i in 0 until k) {
            val (ax, ay) = pt(i / n.toFloat()); val (bx, by) = pt((i + 1) / n.toFloat())
            x.cv.drawLine(ax, ay, bx, by, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 2.4f * x.u; strokeCap = Paint.Cap.ROUND
                color = if (day) mixC(accA(x), accB(x), i / n.toFloat()) else Color.argb(200, 190, 200, 230) })
        }
        val (sx, sy) = pt(prog.coerceIn(0f, 1f))
        iconAt(x, if (day) 0 else 0, day, sx / x.sx, sy / x.sy, 26f)
        t(x, x.w?.sunrise ?: "", x0, 186f, 10f, x.sub, 'c', 40f)
        t(x, x.w?.sunset ?: "", x1, 186f, 10f, x.sub, 'c', 40f)
        logo(x, 180f, 160f, 10f)
    }

    /** Saatlik: solda ikon-derece, sağda saat; altta önümüzdeki 12 saatin sarı→kırmızı sıcaklık eğrisi. */
    private fun xSaatlik(x: X) {
        val d = min(66f * x.isc, 84f)
        x.w?.let { iconAt(x, it.code, it.isDay, 20f + d / 2, 52f, d) }
        val tx = 20f + d + 4f
        temp(x, tx, 76f, 42f, 168f - tx - (if (hasLogo(x)) 26f else 0f), 34f)
        if (hasLogo(x)) logo(x, 178f, 44f, 12f)
        clock(x, 344f, 64f, 50f, 150f, 20f, 'r')
        val sub = listOf(loc(x), date(x, "EEE d MMM")).filter { it.isNotEmpty() }.joinToString("  ·  ")
        t(x, sub, 344f, 84f, 11f, x.sub, 'r', 170f)
        hair(x, 18f, 96f, 342f, 96f)
        val hs = x.w?.hours ?: emptyList()
        val pick = listOf(1, 3, 5, 7, 9, 11).mapNotNull { hs.getOrNull(it) }.ifEmpty { hs.take(6) }
        if (pick.isEmpty()) return
        val tmin = pick.minOf { it.temp }; val tmax = pick.maxOf { it.temp }
        val step = 280f / max(1, pick.size - 1)
        val xs = pick.indices.map { 40f + it * step }
        val ys = pick.map { 140f - (it.temp - tmin) / max(1f, (tmax - tmin).toFloat()) * 20f }
        val last = max(1, pick.size - 1).toFloat()
        for (i in 0 until pick.size - 1)
            x.cv.drawLine(x.px(xs[i]), x.py(ys[i]), x.px(xs[i + 1]), x.py(ys[i + 1]), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 2.2f * x.u; strokeCap = Paint.Cap.ROUND; color = mixC(accA(x), accB(x), i / last) })
        pick.forEachIndexed { i, h ->
            x.cv.drawCircle(x.px(xs[i]), x.py(ys[i]), 2.6f * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mixC(accA(x), accB(x), i / last) })
            t(x, "${h.temp}°", xs[i], ys[i] - 7f, 11.5f, a = 'c', maxW = step - 4f)
            iconAt(x, h.code, h.isDay, xs[i], 161f, min(20f * x.isc, 26f))
            t(x, h.time.take(2), xs[i], 184f, 10.5f, x.sub, 'c', step - 4f)
        }
    }

    /** Forma: sağda formadaki gibi çapraz sarı-kırmızı bant ve üstünde logo; solda konum-saat-tarih, ortada ikon-derece. */
    private fun xForma(x: X) {
        if (x.lines) {
            fun band(a: Float, col: Int) = x.cv.drawPath(Path().apply {
                moveTo(x.px(a), 0f); lineTo(x.px(a + 32f), 0f); lineTo(x.px(a + 72f), x.py(190f)); lineTo(x.px(a + 40f), x.py(190f)); close()
            }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
            band(262f, YEL); band(294f, RED)
        }
        logo(x, 314f, 95f, 19f)
        t(x, loc(x), 20f, 36f, 14f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 168f, bold = true)
        clock(x, 18f, 100f, 60f, 164f, 50f)
        t(x, date(x, "EEEE, d MMMM"), 20f, 124f, 12f, x.sub, maxW = 168f)
        t(x, extras(x, false, "  ·  "), 20f, 150f, 11.5f, x.sub, maxW = 168f)
        stack(x, 222f, 26f, 168f, 76f, 84f, 38f, 72f, emptyList())
    }
    /* ================= Kapsül ailesi: kutular zeminden bağımsız ================= */
    /** Kapsül sıra (4x2): üstte büyük saat, sağında logo-konum-tarih; altta dört hap: şimdi + 3 gün. */
    private fun kSira(x: X) {
        clock(x, 18f, 90f, 64f, 186f, 28f)
        logo(x, 336f, 28f, 11f)
        t(x, loc(x), 344f, 60f, 14f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'r', 138f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 344f, 78f, 12f, x.sub, 'r', 138f)
        rl(x, 296f, 88f, 318f, 88f, YEL, 2.4f); rl(x, 322f, 88f, 344f, 88f, RED, 2.4f)
        val w4 = 77f
        val ds = days(x)
        val n = 1 + ds.size
        val gap = 8f; val wd = (360f - 28f - gap * (n - 1)) / n
        for (i in 0 until n) {
            val x0 = 14f + i * (wd + gap); val cx = x0 + wd / 2
            card(x, x0, 104f, x0 + wd, 178f, 22f)
            if (i == 0) {
                t(x, "Şimdi", cx, 121f, 11f, x.sub, 'c', wd - 10f)
                x.w?.let { iconAt(x, it.code, it.isDay, cx - wd * .2f, 145f, min(28f * x.isc, 34f)) }
                temp(x, cx + 4f, 155f, 26f, wd / 2 - 6f, 134f)
                t(x, feels(x)?.let { "His $it°" } ?: (rain(x)?.let { "%$it" } ?: ""), cx, 172f, 10.5f, x.sub, 'c', wd - 10f)
            } else {
                val d = ds[i - 1]
                t(x, dn(d), cx, 121f, 11.5f, a = 'c', maxW = wd - 10f, bold = true)
                icon(x, d.code, true, cx, 144f, 28f, 34f)
                t(x, "${d.max}° / ${d.min}°", cx, 172f, 11f, x.sub, 'c', wd - 10f)
            }
        }
    }

    /** Kapsül şerit (4x1): solda hava kutusu, ortada konum-saat-tarih, sağda 3 günlük kutu. */
    private fun kSerit(x: X) {
        card(x, 10f, 12f, 112f, 78f, 22f)
        val tx = rowIT(x, 16f, 108f, 45f, 42f, 56f, 28f, 56f, 32f)
        t(x, feels(x)?.let { "His $it°" } ?: "", tx, 70f, 9.5f, x.sub, maxW = 108f - tx)
        t(x, loc(x), 180f, 24f, 11f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 120f, bold = true)
        clock(x, 180f, 60f, 38f, 120f, 28f, 'c')
        t(x, date(x, "EEE, d MMM"), 180f, 78f, 10f, x.sub, 'c', 120f)
        val ds = days(x)
        if (ds.isNotEmpty()) {
            card(x, 248f, 12f, 350f, 78f, 22f)
            ds.forEachIndexed { i, d ->
                val cx = 266f + i * 33f
                t(x, dn(d), cx, 30f, 9.5f, x.sub, 'c', 30f)
                icon(x, d.code, true, cx, 46f, 18f, 22f)
                t(x, "${d.max}°", cx, 69f, 11f, a = 'c', maxW = 30f)
            }
        }
    }

    /** Kapsül kare (2x2): üstte konum-saat-tarih, altta hava kutusu. */
    private fun kKare(x: X) {
        logo(x, 150f, 20f, 9f)
        t(x, loc(x), 80f, 28f, 12f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 108f, bold = true)
        clock(x, 85f, 72f, 44f, 146f, 34f, 'c')
        t(x, date(x, "EEEE, d MMMM"), 85f, 90f, 10.5f, x.sub, 'c', 146f)
        card(x, 10f, 100f, 160f, 160f, 22f)
        rowIT(x, 18f, 98f, 130f, 40f, 52f, 28f, 141f, 114f)
        t(x, feels(x)?.let { "His $it°" } ?: "", 150f, 125f, 10.5f, x.sub, 'r', 52f)
        t(x, rain(x)?.let { "Yağış %$it" } ?: "", 150f, 142f, 10.5f, x.sub, 'r', 52f)
    }

    /** Daireler tek gövde: yumuşak birleşimli (metaball) silüet + gölge; renk ve doluluk Kutu ayarlarından. */
    private fun blob(x: X, bw: Float, bh: Float, cs: List<FloatArray>, k: Float) {
        val a = tileA(x); if (a < .02f) return
        val u = x.u; val Wp = (bw * u).toInt(); val Hp = (bh * u).toInt()
        val col = tileCol(x); val cr = Color.red(col); val cg = Color.green(col); val cb = Color.blue(col)
        fun sd(px: Float, py: Float): Float {
            var d = 1e9f
            for (c in cs) { val e = kotlin.math.sqrt((px - c[0]) * (px - c[0]) + (py - c[1]) * (py - c[1])) - c[2]
                d = if (d > 1e8f) e else { val h = (.5f + .5f * (e - d) / k).coerceIn(0f, 1f); e + (d - e) * h - k * h * (1 - h) } }
            return d
        }
        val px = IntArray(Wp * Hp); val sh = 3f
        for (j in 0 until Hp) for (i in 0 until Wp) {
            val dx = (i + .5f) / u; val dy = (j + .5f) / u
            val d = sd(dx, dy)
            val fa = (.5f - d * u).coerceIn(0f, 1f) * a
            val ds = if (d < 10f) sd(dx, dy - sh) else 99f
            val sa = (1f - (ds / 7f).coerceIn(0f, 1f)) * .3f * a
            val oa = fa + sa * (1 - fa)
            if (oa <= .003f) continue
            val m = fa / oa
            px[j * Wp + i] = Color.argb((oa * 255).toInt(), (cr * m).toInt(), (cg * m).toInt(), (cb * m).toInt())
        }
        val bm = Bitmap.createBitmap(px, Wp, Hp, Bitmap.Config.ARGB_8888)
        x.cv.drawBitmap(bm, 0f, 0f, null); bm.recycle()
    }

    /** Uydular (3x2): kadran; halka gün ışığını gösterir, kenara kaynamış 3 gün dairesi ve altta logo madalyonu. */
    private fun kUydu(x: X) {
        val cx = 105f; val cy = 116f; val r = 92f
        val dd = days(x)
        val sats = dd.indices.map { i -> val a = Math.toRadians((-38.0 + 38.0 * i)); floatArrayOf(cx + 110f * kotlin.math.cos(a).toFloat(), cy + 110f * kotlin.math.sin(a).toFloat(), 27f, (-38f + 38f * i)) }
        val med = floatArrayOf(cx, cy + r + 2f, 16f)
        blob(x, 256f, 228f, listOf(floatArrayOf(cx, cy, r), med) + sats, 12f)
        // ölçek çizgileri (alt boşluk hariç)
        val major = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = x.sub; alpha = 150; strokeWidth = 1.2f * x.u; strokeCap = Paint.Cap.ROUND }
        val minor = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = x.th.hair; alpha = 255; strokeWidth = .8f * x.u; strokeCap = Paint.Cap.ROUND }
        for (i in 0 until 60) {
            if (i in 26..34) continue
            val an = Math.toRadians(i * 6.0 - 90); val ca = kotlin.math.cos(an).toFloat(); val sa = kotlin.math.sin(an).toFloat()
            val r0 = r - 8f; val l = if (i % 5 == 0) 6f else 3f
            x.cv.drawLine(x.px(cx + r0 * ca), x.py(cy + r0 * sa), x.px(cx + (r0 - l) * ca), x.py(cy + (r0 - l) * sa), if (i % 5 == 0) major else minor)
        }
        // halka: gün doğumu → batımı ilerlemesi (gece soluk gümüş)
        val rr = r - 3f
        val rect = RectF(x.px(cx) - rr * x.u, x.py(cy) - rr * x.u, x.px(cx) + rr * x.u, x.py(cy) + rr * x.u)
        x.cv.drawArc(rect, 140f, 260f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * x.u; color = x.th.hair; strokeCap = Paint.Cap.ROUND })
        val sr = mins(x.w?.sunrise) ?: 7 * 60; val ss = mins(x.w?.sunset) ?: 17 * 60
        val cal = java.util.Calendar.getInstance(); val now = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val day = now in sr..ss
        val prog = (if (day) (now - sr) / max(1f, (ss - sr).toFloat()) else {
            val len = 1440 - (ss - sr); val since = if (now > ss) now - ss else now + 1440 - ss; since / max(1f, len.toFloat()) }).coerceIn(0f, 1f)
        val n = 50; val sw = 260f * prog
        for (i in 0 until n) x.cv.drawArc(rect, 140f + sw * i / n, sw / n + .6f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2.4f * x.u; strokeCap = Paint.Cap.BUTT
            color = if (day) mixC(accA(x), accB(x), i / n.toFloat()) else Color.argb(190, 190, 200, 230) })
        val ta = Math.toRadians(140.0 + sw)
        x.cv.drawCircle(x.px(cx + rr * kotlin.math.cos(ta).toFloat()), x.py(cy + rr * kotlin.math.sin(ta).toFloat()), 3f * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (day) mixC(accA(x), accB(x), prog) else Color.rgb(220, 226, 240) })
        fun at(deg: Double, rad: Float) = Math.toRadians(deg).let { Pair(cx + rad * kotlin.math.cos(it).toFloat(), cy + rad * kotlin.math.sin(it).toFloat()) }
        at(128.0, 68f).let { (ax, ay) -> t(x, x.w?.sunrise ?: "", ax, ay, 8.5f, x.sub, 'c', 30f) }
        at(52.0, 68f).let { (ax, ay) -> t(x, x.w?.sunset ?: "", ax, ay, 8.5f, x.sub, 'c', 30f) }
        // içerik
        nowIcon(x, cx, cy - r + 14f, 74f, 84f)
        clock(x, cx, cy + 8f, 44f, 150f, cy - 30f, 'c')
        val lc = WeatherRepo.city(x.c).substringBefore(",").takeIf { Combo.show(x.c, "loc") } ?: ""
        t(x, listOf(lc, date(x, "EEE d")).filter { it.isNotEmpty() }.joinToString(" · "), cx, cy + 26f, 10f, Ink.get(x.c, Ink.LOC) ?: x.sub, 'c', 140f)
        temp(x, cx, cy + 60f, 26f, 80f, cy + 34f, 'c')
        t(x, extras(x, true, " · ").replace("Yağış ", ""), cx, cy + 74f, 8.5f, x.sub, 'c', 100f)
        logo(x, med[0], med[1], 10f)
        // günler
        sats.forEachIndexed { i, s ->
            val d = dd[i]; val ccol = mixC(accA(x), accB(x), i / 2f)
            arcD(x, s[0], s[1], s[2] - 3f, s[3] - 55f, 110f, ccol, 1.8f)
            t(x, dn(d), s[0] + 3f, s[1] - 9f, 8f, x.sub, 'c', 30f)
            icon(x, d.code, true, s[0] + 3f, s[1] + 2f, 15f, 18f)
            t(x, "${d.max}°", s[0] + 3f, s[1] + 18f, 9f, a = 'c', maxW = 30f)
        }
    }
}
