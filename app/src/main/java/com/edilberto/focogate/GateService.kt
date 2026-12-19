package com.edilberto.focogate

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class GateService : AccessibilityService() {

    private var lastLaunch = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg !in Prefs.blocked(this)) return

        val now = System.currentTimeMillis()
        if (now < Prefs.unlockedUntil(this)) return   // ainda liberado
        if (now - lastLaunch < 1500) return           // evita disparo duplicado
        lastLaunch = now

        val i = Intent(this, GateActivity::class.java)
            .putExtra(GateActivity.EXTRA_TARGET, pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(i)
    }

    override fun onInterrupt() {}
}
