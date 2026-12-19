package com.edilberto.focogate

import android.content.Context

object Prefs {
    const val DEFAULT_URL = "https://www.qconcursos.com/"

    val DEFAULT_BLOCKED = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",   // TikTok
        "com.twitter.android",        // X
        "com.facebook.katana",
        "com.snapchat.android",
        "com.reddit.frontpage",
    )

    private fun sp(c: Context) = c.getSharedPreferences("focogate", Context.MODE_PRIVATE)

    fun blocked(c: Context): Set<String> =
        sp(c).getStringSet("blocked", null)?.toSet() ?: DEFAULT_BLOCKED

    fun setBlocked(c: Context, s: Set<String>) =
        sp(c).edit().putStringSet("blocked", HashSet(s)).apply()

    fun waitMin(c: Context) = sp(c).getInt("waitMin", 10)
    fun setWaitMin(c: Context, v: Int) = sp(c).edit().putInt("waitMin", v).apply()

    fun graceMin(c: Context) = sp(c).getInt("graceMin", 30)
    fun setGraceMin(c: Context, v: Int) = sp(c).edit().putInt("graceMin", v).apply()

    fun url(c: Context) = sp(c).getString("url", DEFAULT_URL) ?: DEFAULT_URL
    fun setUrl(c: Context, v: String) = sp(c).edit().putString("url", v).apply()

    // Até quando as redes ficam liberadas (epoch ms)
    fun unlockedUntil(c: Context) = sp(c).getLong("unlockedUntil", 0L)
    fun setUnlockedUntil(c: Context, v: Long) = sp(c).edit().putLong("unlockedUntil", v).apply()

    // Tempo já cumprido no QConcursos (só conta com a tela do gate visível)
    fun accumulated(c: Context) = sp(c).getLong("accumulated", 0L)
    fun setAccumulated(c: Context, v: Long) = sp(c).edit().putLong("accumulated", v).apply()

    fun lastPause(c: Context) = sp(c).getLong("lastPause", 0L)
    fun setLastPause(c: Context, v: Long) = sp(c).edit().putLong("lastPause", v).apply()
}
