package com.edilberto.focogate

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

class GateActivity : Activity() {

    companion object {
        const val EXTRA_TARGET = "target"
        private const val RESET_GAP_MS = 60L * 60 * 1000 // 1h longe do gate zera o progresso
    }

    private lateinit var web: WebView
    private lateinit var timerText: TextView
    private lateinit var progress: ProgressBar
    private lateinit var unlockBtn: Button

    private var target: String? = null
    private var resumedAt = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            update()
            handler.postDelayed(this, 500)
        }
    }

    private fun waitMs() = Prefs.waitMin(this) * 60_000L

    private fun elapsed(): Long {
        val live = if (resumedAt > 0) System.currentTimeMillis() - resumedAt else 0L
        return Prefs.accumulated(this) + live
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        target = intent.getStringExtra(EXTRA_TARGET)

        val last = Prefs.lastPause(this)
        if (last > 0 && System.currentTimeMillis() - last > RESET_GAP_MS) {
            Prefs.setAccumulated(this, 0L)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(36), dp(16), dp(8))
            setBackgroundColor(Color.parseColor("#0D47A1"))
        }
        timerText = TextView(this).apply {
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
        }
        unlockBtn = Button(this).apply {
            isEnabled = false
            setOnClickListener { unlock() }
        }
        top.addView(timerText)
        top.addView(progress, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(12)))
        top.addView(unlockBtn)

        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            loadUrl(Prefs.url(this@GateActivity))
        }

        root.addView(top, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        update()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        target = intent.getStringExtra(EXTRA_TARGET)
        update()
    }

    override fun onResume() {
        super.onResume()
        resumedAt = System.currentTimeMillis()
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
        val now = System.currentTimeMillis()
        if (resumedAt > 0) {
            Prefs.setAccumulated(this, Prefs.accumulated(this) + (now - resumedAt))
            resumedAt = 0
        }
        Prefs.setLastPause(this, now)
    }

    private fun update() {
        val total = waitMs()
        val remaining = (total - elapsed()).coerceAtLeast(0L)
        val sec = (remaining + 999) / 1000
        timerText.text = if (remaining > 0) "Faltam %02d:%02d".format(sec / 60, sec % 60) else "Tempo cumprido"
        progress.progress = if (total > 0) ((total - remaining) * 1000 / total).toInt() else 1000

        val done = remaining <= 0
        unlockBtn.isEnabled = done
        unlockBtn.text = when {
            !done -> "Aguarde…"
            target == null -> "Fechar"
            else -> "Liberar por ${Prefs.graceMin(this)} min"
        }
    }

    private fun unlock() {
        val t = target
        if (t != null) {
            Prefs.setUnlockedUntil(this, System.currentTimeMillis() + Prefs.graceMin(this) * 60_000L)
            val launch = packageManager.getLaunchIntentForPackage(t)
            if (launch != null) startActivity(launch)
        }
        Prefs.setAccumulated(this, 0L)
        resumedAt = System.currentTimeMillis() // evita somar de novo no onPause
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else moveTaskToBack(true)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
