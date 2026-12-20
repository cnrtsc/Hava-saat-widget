package com.caner.sketchweather

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Kullanıcının beğenmeyip gizlediği tasarımlar, ikon setleri ve yazı tipleri. */
object Hide {
    const val DESIGN = "designs"; const val ICON = "icons"; const val FONT = "fonts"
    private fun key(kind: String) = "hide_$kind"
    fun all(c: Context, kind: String): Set<String> = WeatherRepo.prefs(c).getStringSet(key(kind), emptySet()) ?: emptySet()
    fun has(c: Context, kind: String, k: String) = all(c, kind).contains(k)
    fun toggle(c: Context, kind: String, k: String) {
        val s = all(c, kind).toMutableSet(); if (!s.add(k)) s.remove(k)
        WeatherRepo.prefs(c).edit().putStringSet(key(kind), s).apply()
        if (kind == DESIGN) syncComponents(c)
    }
    fun showHidden(c: Context) = WeatherRepo.prefs(c).getBoolean("hide_show", false)
    fun setShowHidden(c: Context, v: Boolean) = WeatherRepo.prefs(c).edit().putBoolean("hide_show", v).apply()

    fun designKey(e: Entry) = e.cls.simpleName

    /** Kalıcı silme: listede, gizlenenlerde ve telefonun widget listesinde hiç görünmez (ekranda kullanılan widget çalışmaya devam eder). */
    private const val DEL = "hide_deleted"
    fun deleted(c: Context): Set<String> = WeatherRepo.prefs(c).getStringSet(DEL, emptySet()) ?: emptySet()
    fun isDeleted(c: Context, e: Entry) = deleted(c).contains(designKey(e))
    fun delete(c: Context, e: Entry) {
        WeatherRepo.prefs(c).edit().putStringSet(DEL, deleted(c) + designKey(e)).apply(); syncComponents(c)
    }
    fun restoreDeleted(c: Context) { WeatherRepo.prefs(c).edit().remove(DEL).apply(); syncComponents(c) }

    /** Listede görünmeye devam edecek seçkin tasarımlar; geri kalanı bir kez gizlenir (silinmez, "göster" ile açılır). */
    private val KEEP = setOf("W_AtGenis", "W_AtKare", "W_AtSerit", "W_AtBuyuk",
        "W_HvCerceve", "W_Origamikart", "W_RefPd", "W_RefGd", "W_RefBd", "W_TahtaWs", "W_TahtaSs",
        "W_GsRenkli", "W_GsYay", "W_GsHalka", "W_GsUfuk", "W_GsKapsul", "W_GsSerit", "W_GsKare", "W_GxHalka", "W_GxGunes", "W_GxSaatlik", "W_GxForma", "W_KSira", "W_KSerit", "W_KKare", "W_KUydu", "W_KGok", "W_KGokSerit", "W_KGokKare", "W_KBentoA", "W_NotBuyuk", "W_NotSaat2", "W_NotGun3", "W_NotSaat", "W_NotDerece", "W_NotYagis", "W_NotYarin", "W_NotRuzgar", "W_KBentoB", "W_KBentoT", "W_KBentoH")
    /** Başka bir tasarımın sadece zemin/renk farkı olan kopyaları: listede hiç gösterilmez (zemin ayarından seçilir). */
    private val DUP = setOf("W_TahtaWg", "W_TahtaWk", "W_TahtaSg", "W_RefPl", "W_RefPb", "W_RefGl", "W_RefGb", "W_RefBl", "W_RefBb", "W_HvCbeyaz", "W_HvCkart")
    fun isDup(e: Entry) = designKey(e) in DUP
    fun curate(c: Context) {
        val p = WeatherRepo.prefs(c)
        if (p.getInt("curated", 0) >= 35) return
        val s = all(c, DESIGN).toMutableSet()
        for (e in Registry.ALL) if (designKey(e) !in KEEP) s.add(designKey(e))
        p.edit().putStringSet(key(DESIGN), s).putInt("curated", 35).apply()
        try { syncComponents(c) } catch (x: Exception) { }
    }

    /**
     * Gizlenen tasarımları ana ekranın widget listesinden de kaldırır.
     * Ekranda kullanılan bir widget'ın bileşeni kapatılmaz (yoksa ekrandaki widget silinirdi).
     */
    fun syncComponents(c: Context) {
        val pm = c.packageManager; val mgr = AppWidgetManager.getInstance(c)
        val hidden = all(c, DESIGN) + deleted(c)
        for (e in Registry.ALL) {
            val cn = ComponentName(c, e.cls)
            val inUse = try { mgr.getAppWidgetIds(cn).isNotEmpty() } catch (x: Exception) { true }
            val want = if ((hidden.contains(designKey(e)) || isDup(e)) && !inUse) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            try { if (pm.getComponentEnabledSetting(cn) != want) pm.setComponentEnabledSetting(cn, want, PackageManager.DONT_KILL_APP) } catch (x: Exception) { }
        }
    }
}
