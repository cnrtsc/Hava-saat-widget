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
import android.graphics.BlurMaskFilter
import android.graphics.RadialGradient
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
    const val K_GOK = 40; const val K_GOK_S = 41; const val K_GOK_K = 42; const val K_BEN_A = 43; const val K_BEN_B = 44; const val K_BEN_T = 45; const val K_BEN_H = 46
    const val N_BIG = 47; const val N_SAAT2 = 48; const val N_GUN3 = 49; const val N_SAAT = 50; const val N_DERECE = 51; const val N_YAGIS = 52; const val N_YARIN = 53; const val N_RUZGAR = 54
    private const val SH_METEO = 38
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
            PANO, AT_BUYUK -> 360f to 360f; INCE -> 360f to 60f; CER_GENIS -> 360f to 280f; AT_KARE, G_KARE, K_KARE -> 170f to 170f; AT_SERIT, G_SERIT, K_SERIT -> 360f to 90f; AT_DIKEY -> 170f to 260f; K_UYDU -> 256f to 228f; N_BIG -> 360f to 190f; N_SAAT2, N_GUN3 -> 180f to 90f; in N_SAAT..N_RUZGAR -> 90f to 90f; K_GOK_S -> 360f to 90f; K_GOK_K -> 170f to 170f; K_BEN_T -> 360f to 280f
            else -> 360f to 190f
        }
        val u = min(W / bw, H / bh); val uni = form == K_UYDU || form in N_BIG..N_RUZGAR
        val sx = if (uni) u else W / bw; val sy = if (uni) u else H / bh
        val op = Style.opacity(c) / 100f
        val th = when (Cfg.int(c, "hvTheme", -1)) { 0 -> DARK; 1 -> WHITE; 2 -> BORDO; else -> when (form) { UFUK, DIKEY, KATLANIR -> BORDO; KOSE, KARE -> LIGHT; CER_BEYAZ, CER_KARE, CER_GENIS, K_SIRA, K_SERIT, K_KARE -> WHITE; else -> DARK } }
        val rad = if (form == CER_HAP || form == G_SERIT) H / 2 else min((if (isAt(form)) 26 else 22) * u, H / 2)
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, W, H), rad, rad, Path.Direction.CW) }
        if (op > .02f && isAt(form)) { cv.save(); cv.clipPath(clip); Decor.atmos(cv, RectF(0f, 0f, W, H), w, (op * 255).toInt()); cv.restore() }
        else if (op > .02f && form != AKORDIYON && form != KATLANIR && !uni && form !in K_GOK..K_BEN_H && form !in N_BIG..N_RUZGAR) cv.drawPath(clip, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = th.bg; alpha = (op * 255).toInt() })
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
            op < .45f || form in K_GOK..K_GOK_K, Style.iconScale(c), GS.lineStyle(c) != 4,
            when (form) { CER_BEYAZ, CER_KARE, CER_GENIS, CER_INCE, K_SIRA, K_SERIT, K_KARE -> SH_BOLD; CER_HAP -> SH_BADGE; in AT_GENIS..AT_BUYUK, in G_RENKLI..G_KARE, in GX_HALKA..GX_FORMA, K_UYDU -> SH_GLOSS; in K_GOK..K_BEN_H -> SH_METEO; in N_BIG..N_RUZGAR -> 45; else -> SH_REAL })
        cv.save(); cv.clipPath(clip)
        if (uni) cv.translate((W - bw * u) / 2, (H - bh * u) / 2)
        when (form) {
            UFUK -> ufuk(x); KOSE -> kose(x); CERCEVE -> cerceve(x); IKILI -> ikili(x); KARE -> kare(x); DIKEY -> dikey(x)
            SERIT -> serit(x); PANO -> pano(x); AKORDIYON -> akordiyon(x); KATLANIR -> katlanir(x); HAP -> hap(x); INCE -> ince(x)
            CER_BEYAZ -> cerceve(x); CER_INCE -> cInce(x, false); CER_HAP -> cInce(x, true); CER_KARE -> cKare(x); CER_DIKEY -> cDikey(x)
            CER_GENIS -> cGenis(x); CER_KART -> cKart(x)
            K_SIRA -> kSira(x); K_SERIT -> kSerit(x); K_KARE -> kKare(x); K_UYDU -> kUydu(x)
            K_GOK -> gok(x, 0); K_GOK_S -> gok(x, 1); K_GOK_K -> gok(x, 2); K_BEN_A -> bento(x, 0); K_BEN_B -> bentoB(x); K_BEN_T -> bento(x, 1); K_BEN_H -> bentoH(x)
            in N_BIG..N_RUZGAR -> noteW(x, form)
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
        if (!Combo.show(x.c, "logo")) return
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
    /** Aynı çizimi farklı yazı renkleriyle sürdürmek için kopya. */
    private fun X.inked(ink: Int, sub: Int, shadow: Boolean = this.shadow) = X(c, w, cv, sx, sy, u, op, th, ink, sub, ink, clockTf, tempTf, textTf, boldTf, fakeBold, shadow, isc, lines, shape)
    /** Günün havasına göre kutu rengi. */
    private fun dayTint(code: Int) = when (wKind(code)) { 0 -> if (code == 0) Color.rgb(96, 158, 226) else Color.rgb(112, 160, 214); 1 -> if (code == 3) Color.rgb(128, 138, 154) else Color.rgb(120, 156, 200)
        2 -> Color.rgb(146, 152, 162); 3 -> Color.rgb(92, 110, 138); 4 -> Color.rgb(160, 176, 200); else -> Color.rgb(72, 78, 98) }
    /** Sol kutudaki iki satır: seçilebilir. */
    private fun sideLines(x: X): List<String> { val w = x.w
        return when (Cfg.int(x.c, "kapInfo", 0)) {
            1 -> listOf(w?.wind?.let { "Rüzgar $it km/s" } ?: "", w?.humidity?.let { "Nem %$it" } ?: "")
            2 -> listOf(w?.uv?.let { "UV $it" } ?: "", w?.aqi?.let { "Hava kal. $it" } ?: "")
            3 -> listOf(w?.sunrise?.let { "Doğuş $it" } ?: "", w?.sunset?.let { "Batış $it" } ?: "")
            4 -> listOf(condG(x).substringBefore(" ·"), feels(x)?.let { "His $it°" } ?: "")
            else -> listOf(feels(x)?.let { "His $it°" } ?: "", rain(x)?.let { "Yağış %$it" } ?: "") } }
    private fun gKapsul(x: X) {
        val sky = Cfg.int(x.c, "kapSky", 0) == 1
        val wx = if (sky) x.inked(Color.WHITE, Color.argb(230, 236, 240, 248), true) else x
        if (sky) scene(x, 14f, 14f, 108f, 176f, 176f, false, max(tileA(x), .85f), 26f) else card(x, 14f, 14f, 108f, 176f, 26f)
        stack(wx, 61f, 22f, 172f, 58f, 84f, 34f, 86f, sideLines(x), 11f, 15f)
        t(x, loc(x), 184f, 42f, 13.5f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'c', 124f, bold = true)
        clock(x, 184f, 104f, 54f, 124f, 56f, 'c')
        when (Cfg.int(x.c, "kapLine", 0)) {
            0 -> if (Cfg.int(x.c, "gsStyle", 0) == 0) { rl(x, 140f, 118f, 181f, 118f, YEL, 2.4f); rl(x, 187f, 118f, 228f, 118f, RED, 2.4f) } else gsLine(x, 0, floatArrayOf(140f, 118f, 228f))
            1 -> gsLine(x, 0, floatArrayOf(140f, 118f, 228f))
            2 -> { rl(x, 120f, 30f, 120f, 160f, YEL, 2.2f); rl(x, 248f, 30f, 248f, 160f, RED, 2.2f) }
        }
        t(x, date(x, "EEEE, d MMMM"), 184f, 140f, 12f, x.sub, 'c', 124f)
        logo(x, 184f, 164f, 11f)
        val tint = Cfg.int(x.c, "kapDays", 0) == 1
        val dx = if (tint) x.inked(Color.WHITE, Color.argb(225, 236, 240, 248), true) else x
        days(x).forEachIndexed { i, d ->
            val y0 = 18f + i * 54f
            card(x, 258f, y0, 346f, y0 + 46f, 23f, if (tint) dayTint(d.code) else null)
            icon(x, d.code, true, 280f, y0 + 23f, 28f, 34f)
            t(dx, dn(d), 300f, y0 + 20f, 12f, dx.ink, maxW = 40f, bold = true)
            t(dx, "${d.max}° / ${d.min}°", 300f, y0 + 36f, 10.5f, dx.sub, maxW = 42f)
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

    /* ================= Gökyüzü penceresi: zemin o anın göğü ================= */
    private fun nowMin(): Int { val c = java.util.Calendar.getInstance(); return c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE) }
    /** 0 açık, 1 bulutlu, 2 sis, 3 yağmur, 4 kar, 5 fırtına */
    private fun wKind(code: Int) = when (code) { 0, 1 -> 0; 2, 3 -> 1; 45, 48 -> 2; in 51..67, in 80..82 -> 3; in 71..77, 85, 86 -> 4; in 95..99 -> 5; else -> 0 }
    private fun grayAmt(code: Int) = when (code) { 0 -> 0f; 1 -> .08f; 2 -> .18f; 3 -> .45f; 45, 48 -> .55f; in 95..99 -> .7f; else -> if (wKind(code) == 4) .4f else if (wKind(code) == 3) .55f else 0f }
    private class SkyC(val top: Int, val mid: Int, val bot: Int, val day: Boolean, val prog: Float, val night: Float, val kind: Int, val gray: Float)
    private fun skyNow(x: X): SkyC {
        val sr = mins(x.w?.sunrise) ?: 7 * 60; val ss = mins(x.w?.sunset) ?: 17 * 60; val n = nowMin(); val noon = (sr + ss) / 2
        val NT = intArrayOf(Color.rgb(14, 18, 32), Color.rgb(26, 32, 52), Color.rgb(44, 48, 70))
        val keys = listOf(
            sr - 80 to NT,
            sr to intArrayOf(Color.rgb(60, 70, 104), Color.rgb(128, 120, 140), Color.rgb(206, 164, 138)),
            sr + 80 to intArrayOf(Color.rgb(78, 118, 170), Color.rgb(128, 162, 198), Color.rgb(182, 202, 220)),
            noon to intArrayOf(Color.rgb(70, 116, 170), Color.rgb(118, 158, 198), Color.rgb(170, 196, 218)),
            ss - 80 to intArrayOf(Color.rgb(76, 114, 164), Color.rgb(132, 158, 190), Color.rgb(198, 192, 180)),
            ss to intArrayOf(Color.rgb(54, 62, 96), Color.rgb(130, 110, 120), Color.rgb(214, 154, 112)),
            ss + 40 to intArrayOf(Color.rgb(30, 34, 58), Color.rgb(62, 60, 84), Color.rgb(110, 90, 100)),
            ss + 100 to NT)
        var col = NT
        if (n >= keys.first().first && n <= keys.last().first) for (i in 0 until keys.size - 1) {
            val (m0, c0) = keys[i]; val (m1, c1) = keys[i + 1]
            if (n in m0..m1) { val t = (n - m0) / max(1f, (m1 - m0).toFloat()); col = IntArray(3) { mixC(c0[it], c1[it], t) }; break }
        }
        val code = x.w?.code ?: 0; val g = grayAmt(code); val dayNow = n in sr..ss
        fun gr(c: Int): Int { val l = (Color.red(c) * .3f + Color.green(c) * .59f + Color.blue(c) * .11f).toInt(); val t = mixC(c, Color.rgb(l, l, min(255, l + 10)), g); return if (code in 95..99) mixC(t, Color.BLACK, .25f) else if (wKind(code) == 3 && dayNow) mixC(t, Color.rgb(40, 46, 58), .12f) else t }
        val day = n in sr..ss
        val prog = if (day) (n - sr) / max(1f, (ss - sr).toFloat()) else { val len = 1440 - (ss - sr); val since = if (n > ss) n - ss else n + 1440 - ss; since / max(1f, len.toFloat()) }
        val night = when { n < sr - 80 || n > ss + 100 -> 1f; n < sr -> (sr - n) / 80f; n > ss + 30 -> (n - ss - 30) / 70f; else -> 0f }.coerceIn(0f, 1f)
        return SkyC(gr(col[0]), gr(col[1]), gr(col[2]), day, prog.coerceIn(0f, 1f), night, wKind(code), g)
    }
    private fun moonPhase(): Float { val ref = 947182440000L; val d = (System.currentTimeMillis() - ref) / 86400000.0; return (((d / 29.530588) % 1.0 + 1.0) % 1.0).toFloat() }
    private fun moonName(p: Float) = when { p < .03f || p > .97f -> "Yeni ay"; p < .22f -> "Hilal"; p < .28f -> "İlk dördün"; p < .47f -> "Şişkin ay"; p < .53f -> "Dolunay"; p < .72f -> "Şişkin ay"; p < .78f -> "Son dördün"; else -> "Hilal" }
    /** Göğü verilen alana çizer. full: güneş/ay, yıldız, ufuk ve yağış da çizilir. */
    private fun scene(x: X, x0: Float, y0: Float, x1: Float, y1: Float, hz: Float, full: Boolean, alpha: Float, r: Float = 0f) {
        if (alpha < .02f) return
        val sk = skyNow(x); val cv = x.cv; val A = (255 * alpha).toInt()
        val rect = RectF(x.px(x0), x.py(y0), x.px(x1), x.py(y1))
        cv.save()
        if (r > 0) cv.clipPath(Path().apply { addRoundRect(rect, r * x.u, r * x.u, Path.Direction.CW) })
        cv.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, rect.top, 0f, rect.bottom, intArrayOf(sk.top, sk.mid, sk.bot), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP); this.alpha = A })
        val rnd = java.util.Random(7)
        val clear = (1f - sk.gray * 1.6f).coerceIn(0f, 1f)
        val wc0 = x.w?.code ?: 0; val cov0 = when { wc0 == 1 -> .46f; wc0 == 2 -> .62f; sk.gray >= .3f -> 1.1f; else -> 0f }
        if (full && sk.night > 0f && sk.kind < 2 && sk.gray < .3f) for (i in 0 until (60 * max(0f, 1f - cov0 * 1.8f)).toInt()) {
            val sx = x0 + rnd.nextFloat() * (x1 - x0); val sy = y0 + rnd.nextFloat() * (hz - y0) * .8f; val rr = .4f + rnd.nextFloat() * .8f
            cv.drawCircle(x.px(sx), x.py(sy), rr * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; this.alpha = ((80 + rnd.nextInt(150)) * sk.night * clear * alpha).toInt() })
        }
        // güneş / ay
        val arcTop = y0 + (hz - y0) * .22f
        val bx = x0 + (x1 - x0) * (.08f + .84f * sk.prog); val by = hz - kotlin.math.sin(Math.PI * sk.prog).toFloat() * (hz - arcTop)
        val vis = (.25f + .75f * clear) * alpha
        if (true) { /* güneş ve ay arka planda çizilmez (yazıları karıştırıyordu) */ } else if (sk.day) {
            val gr = 42f * x.u
            cv.drawCircle(x.px(bx), x.py(by), gr, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x.px(bx), x.py(by), gr, Color.argb((95 * vis).toInt(), 250, 226, 190), Color.argb(0, 250, 226, 190), Shader.TileMode.CLAMP) })
            cv.drawCircle(x.px(bx), x.py(by), (if (full) 12f else 9f) * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 238, 206); this.alpha = (240 * vis).toInt() })
        } else if (full || sk.night > .5f) {
            val mr = (if (full) 11f else 8f) * x.u; val mx = x.px(bx); val my = x.py(by)
            cv.drawCircle(mx, my, mr * 2.6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(mx, my, mr * 2.6f, Color.argb((70 * vis).toInt(), 200, 210, 255), Color.argb(0, 200, 210, 255), Shader.TileMode.CLAMP) })
            val p = moonPhase(); val k = ((1 - kotlin.math.cos(2 * Math.PI * p)) / 2).toFloat()
            val lay = cv.saveLayer(mx - mr - 2, my - mr - 2, mx + mr + 2, my + mr + 2, null)
            cv.drawCircle(mx, my, mr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(240, 236, 220); this.alpha = (255 * vis).toInt() })
            val off = 2 * mr * k * (if (p < .5f) -1f else 1f)
            if (k < .98f) cv.drawCircle(mx + off, my, mr * 1.02f, Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT); color = Color.argb(225, 0, 0, 0) })
            cv.restoreToCount(lay)
        }
        // bulutlar: parçalıda yumuşak tek tek bulutlar, kapalıda tüm göğü saran örtü
        val wc = x.w?.code ?: 0
        val cov = when { wc == 1 -> .46f; wc == 2 -> .62f; sk.gray >= .3f -> 1.1f; else -> 0f }
        if (cov > 0f) cloudTex(x, x0, y0, x1, if (full) hz else y1, sk, alpha, cov, if (cov < .7f) 3.4f else 3.0f)
        if (full) horizon(x, x0, x1, y1, hz, sk, alpha)
        // yağış ve sis
        when (sk.kind) {
            3, 5 -> {
                val n = ((x1 - x0) * (y1 - y0) / 300).toInt()
                for (i in 0 until n) { val sx = x0 + rnd.nextFloat() * (x1 - x0 + 10); val sy = y0 + rnd.nextFloat() * ((if (full) hz else y1) - y0 - 8f); val l = 10f + rnd.nextFloat() * 8f
                    val dayR = sk.night < .5f; val light = rnd.nextFloat() < .5f
                    cv.drawLine(x.px(sx), x.py(sy), x.px(sx - .18f * l), x.py(sy + l), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        if (dayR) { color = if (light) Color.rgb(236, 240, 246) else Color.rgb(96, 108, 126); this.alpha = ((70 + rnd.nextInt(if (light) 70 else 60)) * alpha).toInt(); strokeWidth = .7f * x.u }
                        else { color = Color.rgb(210, 218, 230); this.alpha = ((40 + rnd.nextInt(50)) * alpha).toInt(); strokeWidth = .6f * x.u } }) }
                if (full) cv.drawRect(rect.left, x.py(hz - 28f), rect.right, x.py(hz + 2f), Paint().apply { color = Color.rgb(200, 206, 214); this.alpha = (50 * alpha).toInt(); maskFilter = BlurMaskFilter(10f * x.u, BlurMaskFilter.Blur.NORMAL) }) }
            4 -> {
                val yb = if (full) hz + 4f else y1; val area = (x1 - x0) * (yb - y0)
                val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                for (i in 0 until (area / 420).toInt()) { fp.alpha = ((170 + rnd.nextInt(60)) * alpha).toInt()
                    cv.drawCircle(x.px(x0 + rnd.nextFloat() * (x1 - x0)), x.py(y0 + rnd.nextFloat() * (yb - y0)), (.8f + rnd.nextFloat() * .5f) * x.u, fp) }
                val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; this.alpha = (215 * alpha).toInt(); maskFilter = BlurMaskFilter(.6f * x.u, BlurMaskFilter.Blur.NORMAL) }
                for (i in 0 until (area / 1700).toInt()) cv.drawCircle(x.px(x0 + rnd.nextFloat() * (x1 - x0)), x.py(y0 + rnd.nextFloat() * (yb - y0)), (1.5f + rnd.nextFloat() * .7f) * x.u, mp)
                val np = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; this.alpha = (165 * alpha).toInt(); maskFilter = BlurMaskFilter(1.6f * x.u, BlurMaskFilter.Blur.NORMAL) }
                for (i in 0 until max(3, (area / 7000).toInt())) cv.drawCircle(x.px(x0 + rnd.nextFloat() * (x1 - x0)), x.py(y0 + rnd.nextFloat() * (yb - y0)), (2.6f + rnd.nextFloat() * 1.4f) * x.u, np) }
            2 -> for (i in 0 until 4) { val yy = y0 + ((if (full) hz else y1) - y0) * (.25f + i * .17f)
                cv.drawRect(rect.left, x.py(yy), rect.right, x.py(yy + 12f), Paint().apply { color = Color.WHITE; this.alpha = (45 * alpha).toInt(); maskFilter = BlurMaskFilter(6f * x.u, BlurMaskFilter.Blur.NORMAL) }) }
        }
        cv.restore()
    }
    private fun horizon(x: X, x0: Float, x1: Float, y1: Float, hz: Float, sk: SkyC, alpha: Float) {
        val mode = Cfg.int(x.c, "gokUfuk", 6); if (mode == 3) return
        if (mode == 6) { town(x, x0, x1, y1, hz, sk, alpha); return }
        if (mode == 5) { istYeni(x, x0, x1, y1, hz, sk, alpha); return }
        if (mode >= 4) { landmarks(x, x0, x1, y1, hz, sk, alpha, false); return }
        val col = mixC(sk.bot, Color.rgb(8, 8, 16), .8f); val cv = x.cv
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; this.alpha = (255 * alpha).toInt() }
        when (mode) {
            0 -> { val path = Path(); path.moveTo(x.px(x0), x.py(y1)); var xx = x0
                while (xx <= x1 + 4) { path.lineTo(x.px(xx), x.py(hz - 6f * kotlin.math.sin(xx / 40f) - 4f * kotlin.math.sin(xx / 17f))); xx += 3f }
                path.lineTo(x.px(x1), x.py(y1)); path.close(); cv.drawPath(path, p) }
            1 -> { val rnd = java.util.Random(4); var xx = x0; val path = Path(); path.moveTo(x.px(x0), x.py(y1))
                val lights = ArrayList<FloatArray>()
                while (xx < x1) { val w = floatArrayOf(8f, 12f, 16f, 22f)[rnd.nextInt(4)]; val h = floatArrayOf(5f, 8f, 11f, 14f, 18f)[rnd.nextInt(5)] * (hz / 150f).coerceIn(.5f, 1f)
                    path.lineTo(x.px(xx), x.py(hz - h)); path.lineTo(x.px(xx + w), x.py(hz - h)); repeat(2) { lights.add(floatArrayOf(xx + 2 + rnd.nextFloat() * (w - 4), hz - h + 3 + rnd.nextFloat() * (h - 4))) }; xx += w }
                path.lineTo(x.px(x1), x.py(y1)); path.close(); cv.drawPath(path, p)
                val sc = (hz / 150f).coerceIn(.5f, 1f)
                for ((cx, r) in listOf((x0 + (x1 - x0) * .27f) to 13f * sc, (x0 + (x1 - x0) * .7f) to 10f * sc)) {
                    val top = hz - 16f * sc
                    cv.drawArc(RectF(x.px(cx - r), x.py(top - r), x.px(cx + r), x.py(top + r)), 180f, 180f, true, p); cv.drawRect(x.px(cx - r), x.py(top), x.px(cx + r), x.py(hz), p)
                    for (m in floatArrayOf(-r - 6f * sc, r + 6f * sc)) { cv.drawRect(x.px(cx + m - 1.5f), x.py(hz - 36f * sc), x.px(cx + m + 1.5f), x.py(hz), p)
                        cv.drawPath(Path().apply { moveTo(x.px(cx + m - 1.5f), x.py(hz - 36f * sc)); lineTo(x.px(cx + m + 1.5f), x.py(hz - 36f * sc)); lineTo(x.px(cx + m), x.py(hz - 43f * sc)); close() }, p) } }
                if (sk.night > .2f) { val lp = Paint().apply { color = Color.rgb(255, 200, 120); this.alpha = (170 * sk.night * alpha).toInt() }
                    lights.forEachIndexed { i, l -> if (i % 3 != 0) cv.drawRect(x.px(l[0]), x.py(l[1]), x.px(l[0] + 1.4f), x.py(l[1] + 1.8f), lp) } } }
            2 -> { cv.drawRect(x.px(x0), x.py(hz), x.px(x1), x.py(y1), Paint().apply { shader = LinearGradient(0f, x.py(hz), 0f, x.py(y1), mixC(sk.bot, Color.rgb(20, 40, 70), .55f), mixC(sk.top, Color.rgb(10, 20, 40), .6f), Shader.TileMode.CLAMP); this.alpha = (255 * alpha).toInt() })
                cv.drawLine(x.px(x0), x.py(hz), x.px(x1), x.py(hz), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mixC(sk.bot, Color.WHITE, .4f); strokeWidth = .8f * x.u; this.alpha = (200 * alpha).toInt() })
                if (sk.day) { val bx = x0 + (x1 - x0) * (.08f + .84f * sk.prog)
                    cv.drawOval(RectF(x.px(bx - 10f), x.py(hz + 2f), x.px(bx + 10f), x.py(y1 - 4f)), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 214, 150); this.alpha = (70 * alpha).toInt(); maskFilter = BlurMaskFilter(5f * x.u, BlurMaskFilter.Blur.NORMAL) }) } }
        }
    }
    private fun isPrec(code: Int) = wKind(code) >= 3
    private fun precName(code: Int) = when (wKind(code)) { 4 -> "Kar"; 5 -> "Fırtına"; else -> "Yağmur" }
    /** Yaklaşan yağış uyarısı; yoksa gün batımı/doğumuna kalan süre. */
    private fun note(x: X): String {
        val w = x.w ?: return ""; val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val hs = w.hours
        if (hs.size > h) {
            if (isPrec(w.code)) { for (i in h + 1 until min(hs.size, h + 12)) if (!isPrec(hs[i].code)) return "${precName(w.code)} ${hs[i].time} civarı diniyor" }
            else for (i in h + 1 until min(hs.size, h + 12)) if (isPrec(hs[i].code)) return "${precName(hs[i].code)} ${hs[i].time}'de başlıyor"
        }
        val sr = mins(w.sunrise) ?: return ""; val ss = mins(w.sunset) ?: return ""; val n = nowMin()
        val (lab, d) = if (n in sr..ss) "Gün batımına" to ss - n else "Gün doğumuna" to (if (n < sr) sr - n else sr + 1440 - n)
        return if (d >= 60) "$lab ${d / 60} sa ${d % 60} dk" else "$lab $d dk"
    }
    private fun condG(x: X): String { val w = x.w ?: return ""; val l = WeatherRepo.label(w.code)
        return if (!w.isDay && wKind(w.code) <= 1) "$l · ${moonName(moonPhase())}" else l }
    private fun pill(x: X, s: String, x0: Float, y0: Float, maxW: Float) {
        if (s.isEmpty()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = x.textTf; textSize = 9.5f * x.u }
        val w = min(p.measureText(s) / x.u + 20f, maxW)
        x.cv.drawRoundRect(RectF(x.px(x0), x.py(y0), x.px(x0 + w), x.py(y0 + 18f)), 9f * x.u, 9f * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 10, 14, 24) })
        t(x, s, x0 + 10f, y0 + 12.5f, 9.5f, Color.WHITE, 'l', maxW - 20f)
    }
    private fun gok(x: X, v: Int) {
        val lc = WeatherRepo.city(x.c).takeIf { Combo.show(x.c, "loc") } ?: ""
        val ld = listOf(lc, date(x, "EEEE d MMMM")).filter { it.isNotEmpty() }.joinToString(" · ")
        val locC = Ink.get(x.c, Ink.LOC) ?: x.ink
        when (v) {
            0 -> gokGenis(x)
            1 -> { scene(x, 0f, 0f, 360f, 90f, 78f, true, max(x.op, .02f))
                clock(x, 16f, 56f, 46f, 150f, 8f); t(x, ld, 18f, 74f, 10f, locC, maxW = 150f)
                logo(x, 190f, 42f, 10f)
                temp(x, 342f, 42f, 34f, 120f, 10f, 'r'); t(x, condG(x), 342f, 58f, 10f, x.ink, 'r', 136f); t(x, note(x), 342f, 72f, 9f, x.sub, 'r', 136f) }
            else -> { scene(x, 0f, 0f, 170f, 170f, 142f, true, max(x.op, .02f))
                clock(x, 14f, 58f, 46f, 142f, 12f); t(x, ld, 16f, 76f, 10f, locC, maxW = 140f)
                temp(x, 16f, 124f, 36f, 70f, 88f); t(x, condG(x), 16f, 140f, 10f, x.ink, maxW = 120f); t(x, extras(x, true, " · ").replace("Yağış ", ""), 16f, 154f, 9f, x.sub, maxW = 120f)
                logo(x, 150f, 126f, 10f) }
        }
    }

    /* ================= Bento pano ================= */
    private fun info(x: X): List<Pair<String, String>> { val w = x.w
        return when (Cfg.int(x.c, "bentoInfo", 0)) {
            1 -> listOf((w?.wind?.let { "$it km/s" } ?: "--") to "Rüzgar", (w?.humidity?.let { "%$it" } ?: "--") to "Nem")
            2 -> listOf((w?.uv?.toString() ?: "--") to "UV indeksi", (w?.aqi?.toString() ?: "--") to "Hava kalitesi")
            3 -> emptyList()
            else -> listOf((w?.sunrise ?: "--") to "Gün doğumu", (w?.sunset ?: "--") to "Gün batımı") } }
    private fun gbar(x: X, x0: Float, x1: Float, y: Float) { if (x.lines) gsSeg(x, x0, y, x1, 2.4f) }
    /** v=0: 4x2, v=1: 4x3 (altta saatlik ve bilgi kutusu). */
    private fun bento(x: X, v: Int) {
        card(x, 0f, 0f, 360f, 92f, 20f)
        clock(x, 14f, 76f, 62f, 200f, 14f); gbar(x, 16f, 70f, 84f)
        t(x, loc(x).substringBefore(","), 346f, 30f, 12f, Ink.get(x.c, Ink.LOC) ?: x.ink, 'r', 130f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 346f, 48f, 11f, x.sub, 'r', 130f)
        val inf = info(x)
        if (v == 0) { if (inf.isEmpty()) logo(x, 330f, 72f, 12f) else inf.forEachIndexed { i, (a, b) -> t(x, "$b $a", 346f, 70f + i * 14f, 10f, x.sub, 'r', 130f) } }
        else if (inf.isNotEmpty()) t(x, "${inf[0].second} ${inf[0].first}", 346f, 76f, 10f, x.sub, 'r', 130f)
        if (Cfg.int(x.c, "bentoSky", 0) == 0) scene(x, 0f, 98f, 150f, 190f, 190f, false, tileA(x), 20f) else card(x, 0f, 98f, 150f, 190f, 20f)
        nowIcon(x, 114f, 124f, 50f, 58f)
        temp(x, 14f, 140f, 36f, 80f, 104f); t(x, condG(x), 14f, 158f, 10f, x.ink, maxW = 92f); t(x, extras(x, true, " · ").replace("Yağış ", ""), 14f, 174f, 9.5f, x.sub, maxW = 128f)
        days(x).forEachIndexed { i, d -> val x0 = 156f + i * 68f; card(x, x0, 98f, x0 + 62f, 190f, 18f)
            t(x, dn(d), x0 + 31f, 118f, 10.5f, x.sub, 'c', 56f); icon(x, d.code, true, x0 + 31f, 142f, 30f, 34f); t(x, "${d.max}°/${d.min}°", x0 + 31f, 176f, 10.5f, x.ink, 'c', 58f) }
        if (v == 1) {
            card(x, 0f, 196f, 250f, 280f, 20f)
            val w = x.w; val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            if (w != null) for (j in 0 until 5) { val hr = w.hours.getOrNull(h + 1 + j * 2) ?: break; val xx = 25f + j * 50f
                t(x, hr.time.take(2), xx, 216f, 10f, x.sub, 'c', 40f); icon(x, hr.code, hr.isDay, xx, 238f, 24f, 28f); t(x, "${hr.temp}°", xx, 268f, 11f, x.ink, 'c', 40f) }
            card(x, 256f, 196f, 360f, 280f, 20f)
            if (inf.size < 2) logo(x, 308f, 238f, 22f) else { logo(x, 308f, 224f, 14f); t(x, "${inf[1].second} ${inf[1].first}", 308f, 264f, 9f, x.sub, 'c', 94f) }
        }
    }
    private fun bentoB(x: X) {
        val gs = Cfg.int(x.c, "bentoAcc", 0) == 0
        card(x, 0f, 0f, 218f, 190f, 22f)
        t(x, loc(x).substringBefore(","), 18f, 30f, 12.5f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 190f, bold = true); t(x, date(x, "EEEE, d MMMM"), 18f, 48f, 11f, x.sub, maxW = 190f)
        clock(x, 14f, 118f, 66f, 192f, 60f); gbar(x, 18f, 80f, 132f)
        days(x).forEachIndexed { i, d -> val xx = 16f + i * 68f
            t(x, dn(d), xx, 176f, 10.5f, x.sub, maxW = 30f); icon(x, d.code, true, xx + 33f, 171f, 17f, 20f); t(x, "${d.max}°", xx + 43f, 176f, 10.5f, x.ink, maxW = 24f) }
        card(x, 224f, 0f, 360f, 124f, 22f, if (gs) Color.rgb(110, 8, 30) else null)
        val sub2 = if (gs) Color.rgb(255, 205, 212) else x.sub
        nowIcon(x, 292f, 42f, 62f, 70f); temp(x, 238f, 108f, 34f, 60f, 76f)
        t(x, feels(x)?.let { "His $it°" } ?: "", 348f, 96f, 10f, sub2, 'r', 56f); t(x, rain(x)?.let { "%$it" } ?: "", 348f, 110f, 10f, sub2, 'r', 56f)
        card(x, 224f, 130f, 290f, 190f, 20f, if (gs) YEL else null); logo(x, 257f, 160f, 16f)
        card(x, 296f, 130f, 360f, 190f, 20f)
        val inf = info(x).ifEmpty { listOf((x.w?.sunset ?: "--") to "Gün batımı", (x.w?.wind?.let { "$it km/s" } ?: "--") to "Rüzgar") }
        t(x, inf[0].first, 328f, 152f, 11f, x.ink, 'c', 58f); t(x, inf[0].second.lowercase(tr), 328f, 165f, 8.5f, x.sub, 'c', 58f)
        t(x, "${inf[1].second.lowercase(tr)} ${inf[1].first}", 328f, 181f, 8.5f, x.sub, 'c', 58f)
    }

    /** Şehir silüeti: Ankara (Kale, Anıtkabir, Kocatepe, Kızılay, Atakule) ya da İstanbul. Uzak katman puslu, yakın katman net. */
    private fun landmarks(x: X, x0: Float, x1: Float, y1: Float, hz: Float, sk: SkyC, alpha: Float, ist: Boolean) {
        val cv = x.cv; val sx = (x1 - x0) / 360f; val sy = min(1f, max(.6f, sx))
        fun X(v: Float) = x.px(x0 + v * sx)
        fun Y(v: Float) = x.py(hz + v * sy)
        val A = (255 * alpha).toInt()
        val near = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mixC(sk.bot, Color.rgb(8, 8, 16), .86f); this.alpha = A }
        val far = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mixC(mixC(sk.bot, sk.mid, .5f), Color.rgb(10, 10, 20), .5f); this.alpha = A }
        fun R(p: Paint, a: Float, b: Float, c: Float, d: Float) = cv.drawRect(X(a), Y(b), X(c), Y(d), p)
        fun poly(p: Paint, vararg v: Float) { val pa = Path(); pa.moveTo(X(v[0]), Y(v[1])); var i = 2; while (i < v.size) { pa.lineTo(X(v[i]), Y(v[i + 1])); i += 2 }; pa.close(); cv.drawPath(pa, p) }
        fun dome(p: Paint, cx: Float, base: Float, r: Float, hr: Float) { cv.drawArc(RectF(X(cx - r), Y(base - hr), X(cx + r), Y(base + hr)), 180f, 180f, true, p); R(p, cx - .4f, base - hr - 3f, cx + .4f, base - hr) }
        fun minaret(p: Paint, mx: Float, base: Float, h: Float, w: Float) {
            R(p, mx - w / 2, base - h, mx + w / 2, base); for (k in floatArrayOf(.55f, .78f)) R(p, mx - w * .9f, base - h * k - .7f, mx + w * .9f, base - h * k)
            poly(p, mx - w / 2, base - h, mx + w / 2, base - h, mx, base - h * 1.2f) }
        // uzak katman: tepeler ve bloklar
        val hp = Path(); hp.moveTo(X(0f), Y(0f)); var v = 0f
        while (v <= 360f) { hp.lineTo(X(v), Y(-14f - 6f * kotlin.math.sin(v / 45f + 2f) - 3f * kotlin.math.sin(v / 15f))); v += 3f }
        hp.lineTo(X(360f), Y(0f)); hp.close(); cv.drawPath(hp, far)
        val r1 = java.util.Random(1); v = 0f
        while (v < 360f) { val w = floatArrayOf(4f, 6f, 8f)[r1.nextInt(3)]; val h = floatArrayOf(6f, 9f, 12f, 15f)[r1.nextInt(4)]; R(far, v, -8f - h, v + w - .6f, 0f); v += w + floatArrayOf(0f, 1f, 3f)[r1.nextInt(3)] }
        if (ist) { // köprü ve Çamlıca
            R(far, 190f, -6f, 284f, -5f); for (tx in floatArrayOf(212f, 262f)) { R(far, tx - 1f, -26f, tx + 1f, -2f); R(far, tx - 2.2f, -26f, tx + 2.2f, -24.5f) }
            val cp = Paint(far).apply { style = Paint.Style.STROKE; strokeWidth = .5f * x.u }; val cb = Path(); cb.moveTo(X(190f), Y(-6f)); cb.lineTo(X(212f), Y(-26f)); cb.quadTo(X(237f), Y(-8f), X(262f), Y(-26f)); cb.lineTo(X(284f), Y(-6f)); cv.drawPath(cb, cp)
            poly(far, 298.4f, -9f, 301.6f, -9f, 300.8f, -34f, 299.2f, -34f); R(far, 297.4f, -30f, 302.6f, -27f) }
        // pus
        cv.drawRect(X(0f), Y(-30f), X(360f), Y(2f), Paint().apply { color = mixC(sk.bot, Color.WHITE, .1f); this.alpha = (80 * alpha).toInt(); maskFilter = BlurMaskFilter(10f * x.u, BlurMaskFilter.Blur.NORMAL) })
        // yakın katman: kent dokusu
        val r3 = java.util.Random(3); v = 0f
        while (v < 360f) { val w = floatArrayOf(5f, 7f, 9f, 11f)[r3.nextInt(4)]; val h = floatArrayOf(4f, 6f, 8f, 10f, 12f)[r3.nextInt(5)]; R(near, v, -h, v + w + .3f, 0f); v += w }
        val towers = if (ist) emptyList() else listOf(floatArrayOf(206f, 7f, 30f), floatArrayOf(214f, 6f, 38f), floatArrayOf(221f, 8f, 26f), floatArrayOf(231f, 5f, 44f), floatArrayOf(238f, 7f, 32f), floatArrayOf(247f, 6f, 22f))
        if (!ist) {
            // Ankara Kalesi
            val kp = Path(); kp.moveTo(X(0f), Y(0f)); v = 0f; while (v <= 90f) { kp.lineTo(X(v), Y(-14f * kotlin.math.exp(-((v - 40f) / 30f).let { it * it }) - 2f)); v += 2f }; kp.lineTo(X(90f), Y(0f)); kp.close(); cv.drawPath(kp, near)
            R(near, 20f, -22f, 62f, -12f); v = 20f; while (v < 62f) { R(near, v, -24f, v + 2f, -22f); v += 4f }
            for ((tx, th) in listOf(22f to 30f, 40f to 34f, 58f to 29f)) { R(near, tx - 3f, -th, tx + 3f, -12f); for (k in floatArrayOf(0f, 2.5f, 5f)) R(near, tx - 3f + k, -th - 2f, tx - 2f + k, -th) }
            R(near, 39.7f, -50f, 40.3f, -34f); poly(Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(200, 30, 45); this.alpha = A }, 40.3f, -50f, 49f, -47f, 40.3f, -44f)
            // Anıtkabir
            val ap = Path(); ap.moveTo(X(84f), Y(0f)); v = 84f; while (v <= 136f) { ap.lineTo(X(v), Y(-6f * kotlin.math.exp(-((v - 110f) / 22f).let { it * it }))); v += 2f }; ap.lineTo(X(136f), Y(0f)); ap.close(); cv.drawPath(ap, near)
            R(near, 96f, -9f, 124f, -7f); R(near, 97f, -18f, 123f, -16f); R(near, 96f, -20f, 124f, -18f); v = 98f; while (v < 123f) { R(near, v, -16f, v + .9f, -9f); v += 2f }
            // Kocatepe
            val kx = 170f; R(near, kx - 16f, -10f, kx + 16f, 0f); for (o in floatArrayOf(-9f, 9f)) dome(near, kx + o, -10f, 5f, 3.5f)
            R(near, kx - 10f, -15f, kx + 10f, -10f); dome(near, kx, -15f, 12f, 11f); for (o in floatArrayOf(-21f, -18f, 18f, 21f)) minaret(near, kx + o, 0f, 44f, 1.5f)
            for (t in towers) R(near, t[0], -t[2], t[0] + t[1], 0f)
            // Atakule
            val ax = 306f; poly(near, ax - 3.4f, 0f, ax - 1.6f, -36f, ax + 1.6f, -36f, ax + 3.4f, 0f)
            cv.drawOval(RectF(X(ax - 6.5f), Y(-46f), X(ax + 6.5f), Y(-34f)), near); R(near, ax - 7.5f, -41f, ax + 7.5f, -39.5f); R(near, ax - .4f, -54f, ax + .4f, -45f)
        } else {
            fun mosque(cx: Float, base: Float, s: Float, mins: Int) {
                R(near, cx - 20 * s, base - 8 * s, cx + 20 * s, base); for (o in floatArrayOf(-11f, 11f)) dome(near, cx + o * s, base - 8 * s, 6 * s, 4 * s)
                R(near, cx - 10 * s, base - 13 * s, cx + 10 * s, base - 8 * s); dome(near, cx, base - 13 * s, 10 * s, 9 * s)
                val xs = if (mins == 4) floatArrayOf(-26f, -21f, 21f, 26f) else floatArrayOf(-28f, -23f, -18f, 18f, 23f, 28f)
                for (o in xs) minaret(near, cx + o * s, base, (if (kotlin.math.abs(o) < 23) 34f else 28f) * s, 1.6f * s) }
            mosque(62f, -2f, .95f, 4); mosque(150f, 0f, .72f, 6)
            val gx = 118f; val gb = -7f; poly(near, gx - 5f, gb, gx - 4f, gb - 20f, gx + 4f, gb - 20f, gx + 5f, gb); R(near, gx - 5.2f, gb - 23f, gx + 5.2f, gb - 20f); R(near, gx - 4.2f, gb - 26f, gx + 4.2f, gb - 23f); poly(near, gx - 5f, gb - 26f, gx + 5f, gb - 26f, gx, gb - 40f)
            poly(near, gx - 8f, 0f, gx - 4f, gb, gx + 4f, gb, gx + 9f, 0f)
            val kx = 236f; R(near, kx - 2f, -8f, kx + 2f, 0f); poly(near, kx - 2.6f, -8f, kx + 2.6f, -8f, kx, -14f); R(near, kx + 2f, -3f, kx + 6f, 0f)
        }
        // gece ışıkları
        if (sk.night > .15f) {
            val lp = Paint().apply { color = Color.rgb(255, 196, 110); this.alpha = (200 * sk.night * alpha).toInt() }; val r9 = java.util.Random(9)
            repeat(200) { val lx = r9.nextFloat() * 360f; val ly = -1f - r9.nextFloat() * 9f; R(lp, lx, ly, lx + .9f, ly + 1f) }
            val wp = Paint().apply { color = Color.rgb(255, 220, 150); this.alpha = (190 * sk.night * alpha).toInt() }
            for (t in towers) { var yy = -t[2] + 2f; while (yy < -2f) { var xx = t[0] + 1f; while (xx < t[0] + t[1] - 1f) { if (r9.nextFloat() < .55f) R(wp, xx, yy, xx + .8f, yy + 1f); xx += 2f }; yy += 3f } }
            if (!ist) { R(wp, 300f, -41.5f, 312f, -39f); cv.drawCircle(X(306f), Y(-54f), .9f * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 60, 60); this.alpha = (255 * sk.night * alpha).toInt() }) }
        }
        // zemin
        cv.drawRect(X(0f), Y(0f), X(360f), x.py(y1), near)
    }

    private fun hashN(ix: Int, iy: Int, seed: Int): Float { var h = ix * 374761393 + iy * 668265263 + seed * 982451653; h = (h xor (h ushr 13)) * 1274126177; return ((h xor (h ushr 16)) and 0xffff) / 65535f }
    private fun vnoise(px: Float, py: Float, seed: Int): Float {
        val ix = kotlin.math.floor(px).toInt(); val iy = kotlin.math.floor(py).toInt(); val fx = px - ix; val fy = py - iy
        val ux = fx * fx * (3 - 2 * fx); val uy = fy * fy * (3 - 2 * fy)
        val a = hashN(ix, iy, seed); val b = hashN(ix + 1, iy, seed); val c = hashN(ix, iy + 1, seed); val d = hashN(ix + 1, iy + 1, seed)
        return a + (b - a) * ux + (c - a) * uy + (a - b - c + d) * ux * uy
    }
    /** Doğal bulut dokusu: fbm gürültü, saate göre ışık (gündüz beyaz, gün batımında sıcak, gece soluk). */
    private fun cloudTex(x: X, x0: Float, y0: Float, x1: Float, yb: Float, sk: SkyC, alpha: Float, cover: Float, sharp: Float) {
        val w = max(8, ((x1 - x0) * x.u / 4f).toInt()); val h = max(4, ((yb - y0) * x.u / 4f).toInt())
        val cal = java.util.Calendar.getInstance(); val seed = cal.get(java.util.Calendar.DAY_OF_YEAR) * 31 + cal.get(java.util.Calendar.YEAR)
        val drift = (System.currentTimeMillis() / 60000L % 100000L) * .004f
        val heavy = cover >= .7f
        val dLit = if (heavy) Color.rgb(214, 220, 230) else Color.rgb(250, 251, 253); val dShade = if (heavy) Color.rgb(92, 100, 116) else Color.rgb(150, 160, 178)
        val lit = mixC(dLit, Color.rgb(112, 118, 140), sk.night); val shade = mixC(dShade, Color.rgb(30, 34, 48), sk.night)
        val px = IntArray(w * h); val scale = 3.2f / w; val asp = (yb - y0) / (x1 - x0)
        for (j in 0 until h) { val fy = j / h.toFloat(); val fade = ((1f - fy) / .3f).coerceIn(0f, 1f)
            for (i in 0 until w) {
                var n = 0f; var amp = .5f; var f = 1f; var sum = 0f
                for (o in 0 until 5) { n += amp * vnoise((i * scale + drift) * f * 2.2f, (j * scale * 1.6f) * f * 2.2f / max(.3f, asp * 2f) , seed + o * 17); sum += amp; amp *= .5f; f *= 2f }
                n /= sum
                val m = ((n - (1f - cover)) * sharp).coerceIn(0f, 1f) * fade * .95f
                if (m <= .01f) continue
                val bri = ((n - .38f) * 2.4f).coerceIn(0f, 1f) * (1f - fy * .25f)
                val col = mixC(shade, lit, bri)
                px[j * w + i] = Color.argb((m * 255 * alpha).toInt(), Color.red(col), Color.green(col), Color.blue(col))
            } }
        val bm = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
        x.cv.drawBitmap(bm, null, RectF(x.px(x0), x.py(y0), x.px(x1), x.py(yb)), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)); bm.recycle()
    }
    private fun softClouds(x: X, x0: Float, y0: Float, x1: Float, hz: Float, alpha: Float, n: Int) {
        val sk = skyNow(x); val sc = max(.5f, (x1 - x0) / 360f); val h = hz - y0
        val lt = mixC(sk.mid, Color.WHITE, .72f); val dk = mixC(sk.mid, Color.rgb(150, 160, 182), .35f)
        val spots = listOf(floatArrayOf(250f / 360f, 96f / 140f, .9f), floatArrayOf(110f / 360f, 108f / 140f, .8f), floatArrayOf(320f / 360f, 70f / 140f, .6f), floatArrayOf(40f / 360f, 84f / 140f, .5f))
        val blur = BlurMaskFilter(6f * x.u, BlurMaskFilter.Blur.NORMAL)
        for (sp in spots.take(n)) {
            val cx = x0 + (x1 - x0) * sp[0]; val cy = y0 + h * sp[1]; val s = sp[2] * sc; val r = java.util.Random((cx * 10).toLong())
            repeat(4) {
                val ox = (r.nextFloat() * 1.2f - .6f) * 50f * s; val w = (40f + r.nextFloat() * 30f) * s; val hh = (8f + r.nextFloat() * 6f) * s
                x.cv.drawOval(RectF(x.px(cx + ox - w / 2), x.py(cy + 3f * s - hh / 2), x.px(cx + ox + w / 2), x.py(cy + 3f * s + hh / 2)), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dk; this.alpha = (45 * alpha).toInt(); maskFilter = blur })
                x.cv.drawOval(RectF(x.px(cx + ox - w / 2), x.py(cy - hh / 2), x.px(cx + ox + w / 2), x.py(cy + hh / 2)), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lt; this.alpha = (175 * alpha).toInt(); maskFilter = blur })
            }
        }
    }
    private fun overcast(x: X, x0: Float, y0: Float, x1: Float, hz: Float, sk: SkyC, alpha: Float) {
        val r = java.util.Random(21); val w = x1 - x0; val h = hz - y0; val sc = max(.5f, w / 360f)
        val light = mixC(sk.mid, Color.WHITE, .22f); val dark = mixC(sk.top, Color.rgb(56, 62, 76), .45f)
        for (i in 0 until 14) {
            val cx = x0 - 30 + r.nextFloat() * (w + 60); val cy = y0 - 10 + r.nextFloat() * h * .85f; val rr = (40f + r.nextFloat() * 40f) * sc
            x.cv.drawOval(RectF(x.px(cx - rr * 1.5f), x.py(cy - rr * .55f), x.px(cx + rr * 1.5f), x.py(cy + rr * .55f)), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (i % 2 == 0) light else dark; this.alpha = ((if (i % 2 == 0) 150 else 110) * alpha).toInt(); maskFilter = BlurMaskFilter(22f * sc * x.u, BlurMaskFilter.Blur.NORMAL) })
        }
    }
    /** Sade kasaba: iki kat tepe, dağınık 6 bina, 2 ev, ağaçlar. */
    private fun town(x: X, x0: Float, x1: Float, y1: Float, hz: Float, sk: SkyC, alpha: Float) {
        val cv = x.cv; val sx = (x1 - x0) / 360f; val sy = min(1f, max(.6f, sx))
        fun X(v: Float) = x.px(x0 + v * sx)
        fun Y(v: Float) = x.py(hz + v * sy)
        val A = (255 * alpha).toInt()
        val near = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mixC(sk.bot, Color.rgb(8, 8, 16), .84f); this.alpha = A }
        val far = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mixC(mixC(sk.bot, sk.mid, .5f), Color.rgb(10, 10, 20), .35f); this.alpha = A }
        val mid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mixC(far.color, near.color, .5f); this.alpha = A }
        fun R(p: Paint, a: Float, b: Float, c: Float, d: Float) = cv.drawRect(X(a), Y(b), X(c), Y(d), p)
        fun hill(p: Paint, f: (Float) -> Float) { val pa = Path(); pa.moveTo(X(0f), Y(0f)); var v = 0f; while (v <= 360f) { pa.lineTo(X(v), Y(f(v))); v += 3f }; pa.lineTo(X(360f), Y(0f)); pa.close(); cv.drawPath(pa, p) }
        hill(far) { -18f - 9f * kotlin.math.sin(it / 60f + .5f) - 4f * kotlin.math.sin(it / 23f) }
        cv.drawRect(X(0f), Y(-34f), X(360f), Y(0f), Paint().apply { color = mixC(sk.bot, Color.WHITE, .12f); this.alpha = (80 * alpha).toInt(); maskFilter = BlurMaskFilter(10f * x.u, BlurMaskFilter.Blur.NORMAL) })
        val midF: (Float) -> Float = { -5f - 8f * kotlin.math.exp(-((it - 70f) / 55f).let { q -> q * q }) - 6f * kotlin.math.exp(-((it - 290f) / 45f).let { q -> q * q }) - 2f * kotlin.math.sin(it / 29f) }
        val snowy = sk.kind == 4
        if (snowy) mid.color = mixC(mid.color, Color.rgb(222, 228, 238), if (sk.night > .5f) .35f else .55f).let { c -> c }
        mid.alpha = A
        hill(mid, midF)
        val sn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(236, 240, 248); this.alpha = A }
        val bl = listOf(floatArrayOf(28f, 11f, 22f), floatArrayOf(96f, 9f, 14f), floatArrayOf(150f, 14f, 38f), floatArrayOf(166f, 10f, 26f), floatArrayOf(246f, 12f, 30f), floatArrayOf(318f, 9f, 18f))
        for (b in bl) R(near, b[0], -b[2], b[0] + b[1], 0f)
        R(near, 156.6f, -47f, 157.4f, -38f)
        for (hx in floatArrayOf(60f, 212f)) { R(near, hx, -7f, hx + 11f, 0f); val pa = Path(); pa.moveTo(X(hx - 1.5f), Y(-7f)); pa.lineTo(X(hx + 12.5f), Y(-7f)); pa.lineTo(X(hx + 5.5f), Y(-12.5f)); pa.close(); cv.drawPath(pa, near) }
        for ((tx, r) in listOf(46f to 5f, 124f to 4f, 230f to 4.5f, 302f to 3.5f)) { cv.drawOval(RectF(X(tx - r), Y(-4f - 2 * r), X(tx + r), Y(-4f)), near); R(near, tx - .5f, -5f, tx + .5f, 0f) }
        for (px in floatArrayOf(186f, 340f)) { val pa = Path(); pa.moveTo(X(px - 5f), Y(-2f)); pa.lineTo(X(px + 5f), Y(-2f)); pa.lineTo(X(px), Y(-18f)); pa.close(); cv.drawPath(pa, near); R(near, px - .5f, -3f, px + .5f, 0f) }
        R(near, 0f, -1f, 360f, 0f)
        if (snowy) {
            for (b in bl) R(sn, b[0] - .4f, -b[2] - 1.8f, b[0] + b[1] + .4f, -b[2] + .2f)
            for (hx in floatArrayOf(60f, 212f)) { val pa = Path(); pa.moveTo(X(hx - 1.5f), Y(-7f)); pa.lineTo(X(hx + 5.5f), Y(-12.9f)); pa.lineTo(X(hx + 12.5f), Y(-7f)); pa.lineTo(X(hx + 10f), Y(-8.2f)); pa.lineTo(X(hx + 5.5f), Y(-11f)); pa.lineTo(X(hx + 1f), Y(-8.2f)); pa.close(); cv.drawPath(pa, sn) }
            for ((tx, r) in listOf(46f to 5f, 124f to 4f, 230f to 4.5f, 302f to 3.5f)) cv.drawArc(RectF(X(tx - r * .95f), Y(-4f - 2 * r - .4f), X(tx + r * .95f), Y(-4f - r * .7f)), 180f, 180f, true, sn)
            for (px in floatArrayOf(186f, 340f)) { val pa = Path(); pa.moveTo(X(px - 2.4f), Y(-11f)); pa.lineTo(X(px + 2.4f), Y(-11f)); pa.lineTo(X(px), Y(-18.6f)); pa.close(); cv.drawPath(pa, sn) }
        }
        if (sk.night > .15f || (x.w?.code ?: 0) >= 51) {
            val la = max(sk.night, .5f); val r9 = java.util.Random(3)
            val wp = Paint().apply { color = Color.rgb(255, 210, 140); this.alpha = (220 * la * alpha).toInt() }
            for (b in bl) { var yy = -b[2] + 3f; while (yy < -3f) { var xx = b[0] + 2f; while (xx < b[0] + b[1] - 2f) { if (r9.nextFloat() < .5f) R(wp, xx, yy, xx + 1.2f, yy + 1.5f); xx += 3f }; yy += 4f } }
            for (hx in floatArrayOf(60f, 212f)) R(wp, hx + 4f, -5f, hx + 7f, -2f)
        }
        cv.drawRect(X(0f), Y(0f), X(360f), x.py(y1), near)
    }

    /** Gökyüzü penceresi 4x2: konum üstte; saat ve yanında ortalı gün/tarih; ikon | derece; bilgi hapı; silüet; çizgi seçilebilir; altta 3 gün. */
    private fun gokGenis(x: X) {
        scene(x, 0f, 0f, 360f, 190f, 140f, true, max(x.op, .02f))
        val div = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 255, 255, 255); strokeWidth = .8f * x.u }
        val lc = WeatherRepo.city(x.c).takeIf { Combo.show(x.c, "loc") && it.isNotBlank() }
        if (lc != null) { x.cv.drawCircle(x.px(19.5f), x.py(17.5f), 2.4f * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f * x.u; color = Ink.get(x.c, Ink.LOC) ?: x.ink })
            t(x, lc, 26f, 21f, 11f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 200f) }
        clock(x, 14f, 74f, 50f, 112f, 34f)
        x.cv.drawLine(x.px(134f), x.py(38f), x.px(134f), x.py(72f), div)
        t(x, date(x, "EEEE"), 144f, 53f, 14f, x.ink, maxW = 84f, bold = true)
        t(x, date(x, "d MMMM"), 144f, 70f, 12.5f, x.sub, maxW = 84f)
        nowIcon(x, 254f, 44f, 44f, 52f)
        x.cv.drawLine(x.px(284f), x.py(26f), x.px(284f), x.py(70f), div)
        temp(x, 292f, 54f, 34f, 64f, 22f)
        t(x, condG(x).substringBefore(" ·"), 292f, 68f, 9.5f, x.ink, maxW = 64f); t(x, feels(x)?.let { "His $it°" } ?: "", 292f, 80f, 9f, x.sub, maxW = 64f)
        pill(x, note(x), 16f, 88f, 230f)
        gsLine(x, Cfg.int(x.c, "gokLine", 0), floatArrayOf(0f, 141f, 360f), floatArrayOf(16f, 80f, 112f), floatArrayOf(24f, 186f, 336f))
        days(x).forEachIndexed { i, d -> val xx = 20f + i * 100f
            x.cv.drawCircle(x.px(xx + 10f), x.py(162f), 18f * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x.px(xx + 10f), x.py(162f), 18f * x.u, Color.argb(46, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP) })
            icon(x, d.code, true, xx + 10f, 161f, 32f, 36f)
            t(x, dn(d), xx + 32f, 160f, 11f, x.ink, maxW = 60f, bold = true); t(x, "${d.max}° / ${d.min}°", xx + 32f, 174f, 10.5f, x.sub, maxW = 60f)
            if (i > 0) x.cv.drawLine(x.px(xx - 8f), x.py(150f), x.px(xx - 8f), x.py(172f), div) }
        cornerInfo(x)
    }
    /** Günlerin sağındaki köşe: 0 yağış, 1 rüzgar·nem, 2 doğuş·batış, 3 UV·hava kalitesi, 4 logo. */
    private fun cornerInfo(x: X) {
        val w = x.w
        val (a, b) = when (Cfg.int(x.c, "gokCorner", 0)) {
            1 -> (w?.wind?.let { "$it km/s" } ?: "--") to (w?.humidity?.let { "nem %$it" } ?: "")
            2 -> (w?.sunrise?.let { "↑ $it" } ?: "--") to (w?.sunset?.let { "↓ $it" } ?: "")
            3 -> (w?.uv?.let { "UV $it" } ?: "UV --") to (w?.aqi?.let { "HK $it" } ?: "")
            4 -> { logo(x, 334f, 160f, 11f); return }
            else -> (rain(x)?.let { "%$it" } ?: "--") to "yağış"
        }
        t(x, a, 346f, 160f, 11f, x.ink, 'r', 56f, bold = true)
        t(x, b, 346f, 174f, 9.5f, x.sub, 'r', 56f)
    }
    /** Sarı-kırmızı çizgi: pos 0/1/2 → verilen konumlardan biri (x0, y, x1), 3 → yok. */
    private fun gsLine(x: X, pos: Int, vararg spots: FloatArray) {
        if (!x.lines || pos !in spots.indices) return
        val (a, y, b) = spots[pos].let { Triple(it[0], it[1], it[2]) }
        gsSeg(x, a, y, b, if (b - a > 200) 1.6f else 2.4f)
    }
    /** Yatay sarı-kırmızı çizgi; biçim: 0 degrade, 1 yan yana, 2 alt alta, 3 kesikli. */
    private fun gsSeg(x: X, a: Float, y: Float, b: Float, wd: Float) {
        val A = accA(x); val B = accB(x)
        fun p(c: Int, w: Float, cap: Paint.Cap = Paint.Cap.ROUND) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; strokeWidth = w * x.u; strokeCap = cap }
        when (Cfg.int(x.c, "gsStyle", 0)) {
            1 -> { val m = (a + b) / 2; x.cv.drawLine(x.px(a), x.py(y), x.px(m - 2f), x.py(y), p(A, wd)); x.cv.drawLine(x.px(m + 2f), x.py(y), x.px(b), x.py(y), p(B, wd)) }
            2 -> { val w2 = max(1f, wd * .7f); x.cv.drawLine(x.px(a), x.py(y - w2 * .75f), x.px(b), x.py(y - w2 * .75f), p(A, w2)); x.cv.drawLine(x.px(a), x.py(y + w2 * .75f), x.px(b), x.py(y + w2 * .75f), p(B, w2)) }
            3 -> { var xx = a; var k = 0; val dash = 8f; while (xx < b) { val e = min(b, xx + dash); x.cv.drawLine(x.px(xx), x.py(y), x.px(e), x.py(y), p(if (k % 2 == 0) A else B, wd, Paint.Cap.BUTT)); xx = e + 3f; k++ } }
            else -> x.cv.drawLine(x.px(a), x.py(y), x.px(b), x.py(y), p(A, wd).apply { shader = LinearGradient(x.px(a), 0f, x.px(b), 0f, A, B, Shader.TileMode.CLAMP) })
        }
    }
    /** Seçilebilir alt yazı. */
    private fun infoLine(x: X): String { val w = x.w
        return when (Cfg.int(x.c, "bentoNote", 0)) {
            1 -> rain(x)?.let { "Yağış ihtimali %$it" }?.let { r -> note(x).takeIf { it.startsWith("Yağmur") || it.startsWith("Kar") || it.startsWith("Fırtına") } ?: r } ?: ""
            2 -> listOfNotNull(w?.wind?.let { "Rüzgar $it km/s" }, w?.humidity?.let { "Nem %$it" }).joinToString(" · ")
            3 -> listOfNotNull(w?.uv?.let { "UV $it" }, w?.aqi?.let { "Hava kalitesi $it" }).joinToString(" · ")
            4 -> listOfNotNull(w?.sunrise?.let { "Doğuş $it" }, w?.sunset?.let { "Batış $it" }).joinToString(" · ")
            5 -> ""
            else -> note(x) } }
    /** Bento yüzen gök: koyu kart, sağ üst köşeden taşan gök kutusu. */
    private fun bentoH(x: X) {
        card(x, 0f, 18f, 342f, 190f, 22f)
        val a = tileA(x)
        x.cv.drawRoundRect(RectF(x.px(214f), x.py(4f), x.px(360f), x.py(108f)), 20f * x.u, 20f * x.u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; this.alpha = (130 * a).toInt(); maskFilter = BlurMaskFilter(7f * x.u, BlurMaskFilter.Blur.NORMAL) })
        if (Cfg.int(x.c, "bentoSky", 0) == 0) scene(x, 214f, 0f, 360f, 104f, 104f, false, max(a, .9f), 20f) else card(x, 214f, 0f, 360f, 104f, 20f, Color.rgb(36, 36, 42))
        nowIcon(x, 326f, 30f, 42f, 50f)
        temp(x, 228f, 50f, 32f, 70f, 16f); t(x, condG(x).substringBefore(" ·"), 228f, 70f, 10.5f, Color.WHITE, maxW = 120f)
        t(x, extras(x, true, " · ").replace("Yağış ", ""), 228f, 86f, 9.5f, Color.argb(225, 235, 238, 245), maxW = 120f)
        t(x, loc(x).substringBefore(","), 16f, 50f, 12.5f, Ink.get(x.c, Ink.LOC) ?: x.ink, maxW = 190f, bold = true)
        t(x, date(x, "EEEE, d MMMM"), 16f, 66f, 10.5f, x.sub, maxW = 190f)
        clock(x, 12f, 128f, 62f, 196f, 76f)
        days(x).forEachIndexed { i, d -> val xx = 222f + i * 40f
            t(x, dn(d), xx, 128f, 9.5f, x.sub, 'c', 36f); icon(x, d.code, true, xx, 148f, 22f, 26f); t(x, "${d.max}°", xx, 174f, 10f, x.ink, 'c', 36f) }
        logo(x, 150f, 168f, 11f)
        t(x, infoLine(x), 16f, 176f, 9f, x.sub, maxW = 118f)
        gsLine(x, Cfg.int(x.c, "gsLinePos", 0), floatArrayOf(16f, 140f, 76f), floatArrayOf(24f, 186f, 318f), floatArrayOf(232f, 103f, 342f))
    }

    private var silDay: Bitmap? = null; private var silNight: Bitmap? = null; private var silSnow: Bitmap? = null
    private fun resBm(c: android.content.Context, id: Int): Bitmap = android.graphics.BitmapFactory.decodeResource(c.resources, id, android.graphics.BitmapFactory.Options().apply { inScaled = false })
    /** İstanbul: Boğaz Köprüsü, cami, Galata, RAMS Park — kullanıcının görselinden sabit silüet; gündüz ışıksız, gece ışıklı; logo ve RAMS PARK yazısı net çizilir. */
    private fun istYeni(x: X, x0: Float, x1: Float, y1: Float, hz: Float, sk: SkyC, alpha: Float) {
        val cv = x.cv; val sx = (x1 - x0) / 360f; val sy = min(1f, max(.6f, sx))
        fun X(v: Float) = x.px(x0 + v * sx)
        fun Y(v: Float) = x.py(hz + v * sy)
        val A = (255 * alpha).toInt(); val night = sk.night > .5f
        cv.drawRect(X(0f), Y(0f), X(360f), x.py(y1), Paint().apply { color = Color.rgb(16, 19, 27); this.alpha = A })
        val bm = if (night) (silNight ?: resBm(x.c, R.drawable.sil_ist).also { silNight = it }) else (silDay ?: resBm(x.c, R.drawable.sil_ist_day).also { silDay = it })
        val dst = RectF(X(0f), Y(-44.33f), X(360f), Y(2f)); val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { this.alpha = A }
        cv.drawBitmap(bm, null, dst, p)
        if (sk.kind == 4) cv.drawBitmap(silSnow ?: resBm(x.c, R.drawable.sil_ist_snow).also { silSnow = it }, null, dst, p)
        logo(x, x0 + 291.6f * sx, hz - 18.7f * sy, 11f * min(1f, sx))
        t(x, "RAMS PARK", x0 + 293f * sx, hz - 1.2f * sy, 7.6f * min(1f, max(.75f, sx)), Color.WHITE, 'c', 70f, bold = true)
    }


    /* ================= Not kağıtları: defter, kareli, fiş kartı, yırtık sayfa; bant / ataç / raptiye ================= */
    private fun qpx(x: X, v: Float) = v * x.sx
    private fun qpy(x: X, v: Float) = v * x.sy
    private val noteBm = HashMap<Int, Bitmap>()
    private fun nbm(c: android.content.Context, id: Int) = noteBm.getOrPut(id) { resBm(c, id) }
    private val tfCache = HashMap<Int, Typeface>()
    private fun ntf(c: android.content.Context, id: Int) = tfCache.getOrPut(id) { try { c.resources.getFont(id) } catch (e: Exception) { Typeface.DEFAULT } }
    private fun nt(x: X, s: String, xd: Float, yd: Float, size: Float, col: Int, a: Char = 'l', hand: Boolean = false, maxW: Float = 0f) {
        if (s.isEmpty()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = ntf(x.c, if (hand) R.font.f_hand_c else R.font.f_patrick_c); textSize = size * x.u; color = col; textAlign = al(a) }
        if (maxW > 0) { val m = p.measureText(s); val mx = maxW * x.u; if (m > mx) p.textSize *= mx / m }
        x.cv.drawText(s, qpx(x, xd), qpy(x, yd), p)
    }
    private val NOTE_CLS = mapOf("W_NotBuyuk" to N_BIG, "W_NotSaat2" to N_SAAT2, "W_NotGun3" to N_GUN3, "W_NotSaat" to N_SAAT, "W_NotDerece" to N_DERECE, "W_NotYagis" to N_YAGIS, "W_NotYarin" to N_YARIN, "W_NotRuzgar" to N_RUZGAR)
    private fun paperDef(f: Int) = when (f) { N_DERECE, N_GUN3 -> 1; N_YAGIS, N_RUZGAR -> 2; N_YARIN -> 3; else -> 0 }
    private fun attDef(f: Int) = when (f) { N_SAAT, N_RUZGAR -> 1; N_YAGIS -> 2; N_GUN3 -> 3; else -> 0 }
    fun notePaperDef(cn: String) = paperDef(NOTE_CLS[cn] ?: N_BIG)
    fun noteAttDef(cn: String) = attDef(NOTE_CLS[cn] ?: N_BIG)
    private fun noteW(x: X, form: Int) {
        val c = x.c
        val (bw, bh) = when (form) { N_BIG -> 360f to 190f; N_SAAT2, N_GUN3 -> 180f to 90f; else -> 90f to 90f }
        val paper = Cfg.int(c, "notePaper", paperDef(form)); val att = Cfg.int(c, "noteAtt", attDef(form))
        val tilt = if (Cfg.int(c, "noteTilt", 0) == 1) 0f else when (form) { N_BIG -> -1f; N_SAAT2 -> -1f; N_GUN3 -> 1f; N_SAAT -> -2f; N_DERECE -> 2f; N_YAGIS -> -1.5f; N_YARIN -> 2.5f; else -> 1.5f }
        val sz = when (form) { N_BIG -> "b"; N_SAAT2, N_GUN3 -> "w"; else -> "s" }
        val pid = when ("${arrayOf("defter", "kareli", "fis", "yirtik")[paper.coerceIn(0, 3)]}_$sz") {
            "defter_s" -> R.drawable.np_defter_s; "defter_w" -> R.drawable.np_defter_w; "defter_b" -> R.drawable.np_defter_b
            "kareli_s" -> R.drawable.np_kareli_s; "kareli_w" -> R.drawable.np_kareli_w; "kareli_b" -> R.drawable.np_kareli_b
            "fis_s" -> R.drawable.np_fis_s; "fis_w" -> R.drawable.np_fis_w; "fis_b" -> R.drawable.np_fis_b
            "yirtik_s" -> R.drawable.np_yirtik_s; "yirtik_w" -> R.drawable.np_yirtik_w; else -> R.drawable.np_yirtik_b }
        val px0 = 5f; val py0 = 9f; val pw = bw - 10f; val ph = bh - 15f
        val ink = if (paper == 1) Color.rgb(40, 38, 46) else Color.rgb(34, 58, 128); val sub = if (paper == 1) Color.rgb(96, 92, 104) else Color.rgb(84, 100, 150)
        val cv = x.cv; val rect = RectF(qpx(x, px0), qpy(x, py0), qpx(x, px0 + pw), qpy(x, py0 + ph))
        cv.save(); cv.rotate(tilt, rect.centerX(), rect.centerY())
        // gölge: geniş yumuşak + ince temas
        cv.drawRect(RectF(rect.left + 1.5f * x.u, rect.top + 5f * x.u, rect.right + 1f * x.u, rect.bottom + 5f * x.u), Paint().apply { color = Color.BLACK; alpha = 95; maskFilter = BlurMaskFilter(8f * x.u, BlurMaskFilter.Blur.NORMAL) })
        cv.drawRect(RectF(rect.left, rect.top + 1f * x.u, rect.right, rect.bottom + 1f * x.u), Paint().apply { color = Color.BLACK; alpha = 70; maskFilter = BlurMaskFilter(1.3f * x.u, BlurMaskFilter.Blur.NORMAL) })
        cv.drawBitmap(nbm(c, pid), null, rect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        // içerik (kağıt koordinatları: X = px0 + .., Y = py0 + ..)
        fun qx(v: Float) = px0 + v
        fun qy(v: Float) = py0 + v
        val lm = if (paper == 0 || paper == 3) 30f else 12f      // defter kenar çizgisi
        val lc = WeatherRepo.city(c).takeIf { Combo.show(c, "loc") } ?: ""
        val tm = java.text.SimpleDateFormat(if (android.text.format.DateFormat.is24HourFormat(c)) "HH:mm" else "h:mm", tr).format(java.util.Date())
        val w = x.w
        when (form) {
            N_BIG -> {
                nt(x, lc, qx(lm + 2f), qy(24f), 12f, sub, maxW = 150f)
                nt(x, tm, qx(lm), qy(86f), 56f, ink, hand = true, maxW = 160f)
                nt(x, date(x, "EEEE"), qx(196f), qy(54f), 17f, ink, maxW = 90f); nt(x, date(x, "d MMMM"), qx(196f), qy(74f), 14f, sub, maxW = 90f)
                nowIcon(x, qx(312f), qy(42f), 50f, 58f)
                nt(x, w?.let { "${it.temp}°" } ?: "--", qx(312f), qy(102f), 28f, ink, 'c', hand = true); nt(x, condG(x).substringBefore(" ·"), qx(312f), qy(116f), 11f, sub, 'c', maxW = 70f)
                x.cv.drawLine(qpx(x, qx(lm)), qpy(x, qy(124f)), qpx(x, qx(pw - 12f)), qpy(x, qy(123f)), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sub; alpha = 110; strokeWidth = .8f * x.u })
                days(x).forEachIndexed { i, d -> val xx = qx(lm + 6f + i * ((pw - lm - 20f) / 3f))
                    icon(x, d.code, true, xx + 14f, qy(146f), 28f, 32f); nt(x, dn(d), xx + 32f, qy(144f), 13f, ink); nt(x, "${d.max}° / ${d.min}°", xx + 32f, qy(159f), 11f, sub) }
            }
            N_SAAT2 -> { nt(x, tm, qx(lm), qy(50f), 34f, ink, hand = true, maxW = 90f); nt(x, date(x, "EEEE"), qx(pw - 8f), qy(32f), 12f, ink, 'r', maxW = 52f); nt(x, date(x, "d MMMM"), qx(pw - 8f), qy(50f), 11f, sub, 'r', maxW = 52f) }
            N_GUN3 -> days(x).forEachIndexed { i, d -> val cx = qx(lm + (pw - lm - 8f) * (i + .5f) / 3f)
                nt(x, dn(d), cx, qy(17f), 11f, ink, 'c'); icon(x, d.code, true, cx, qy(37f), 24f, 28f); nt(x, "${d.max}°/${d.min}°", cx, qy(66f), 10f, sub, 'c') }
            else -> {
                val cx = qx(if (paper == 0 || paper == 3) 50f else 40f)
                when (form) {
                    N_SAAT -> { nt(x, tm.substringBefore(":"), cx, qy(33f), 26f, ink, 'c', true); nt(x, tm.substringAfter(":"), cx, qy(62f), 26f, ink, 'c', true) }
                    N_DERECE -> { nowIcon(x, cx, qy(24f), 30f, 34f); nt(x, w?.let { "${it.temp}°" } ?: "--", cx, qy(65f), 22f, ink, 'c', true) }
                    N_YAGIS -> { nt(x, "yağış", cx, qy(14f), 9.5f, sub, 'c'); nowIcon(x, cx, qy(35f), 24f, 28f); nt(x, rain(x)?.let { "%$it" } ?: "--", cx, qy(66f), 17f, ink, 'c', true) }
                    N_YARIN -> { val d = w?.days?.getOrNull(1); nt(x, "yarın", cx, qy(20f), 11f, ink, 'c'); if (d != null) { icon(x, d.code, true, cx, qy(37f), 24f, 28f); nt(x, "${d.max}° / ${d.min}°", cx, qy(66f), 11f, ink, 'c') } }
                    else -> { nt(x, "rüzgar · nem", cx, qy(14f), 9f, sub, 'c', maxW = 62f); nt(x, w?.wind?.let { "$it km/s" } ?: "--", cx, qy(42f), 14f, ink, 'c'); nt(x, w?.humidity?.let { "nem %$it" } ?: "", cx, qy(62f), 12f, ink, 'c') }
                }
            }
        }
        // tutturan
        val ap = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        fun put(id: Int, cxd: Float, cyd: Float, wd: Float, rot: Float = 0f) { val b = nbm(c, id); val hd = wd * b.height / b.width
            cv.save(); cv.rotate(rot, qpx(x, cxd), qpy(x, cyd)); cv.drawBitmap(b, null, RectF(qpx(x, cxd - wd / 2), qpy(x, cyd - hd / 2), qpx(x, cxd + wd / 2), qpy(x, cyd + hd / 2)), ap); cv.restore() }
        when (att) {
            0 -> put(R.drawable.na_tape, px0 + pw / 2, py0 + 1f, min(46f, pw * .4f), -3f)
            1 -> put(R.drawable.na_clip, px0 + pw * .78f, py0 + 7f, 11f)
            2 -> put(R.drawable.na_pin, px0 + pw / 2, py0 + 3f, 16f)
            3 -> { put(R.drawable.na_tape_s, px0 + 6f, py0 + 3f, 26f, -38f); put(R.drawable.na_tape_s, px0 + pw - 6f, py0 + 3f, 26f, 38f) }
        }
        cv.restore()
    }
}
