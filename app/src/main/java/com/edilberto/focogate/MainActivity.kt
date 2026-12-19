package com.edilberto.focogate

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var waitEdit: EditText
    private lateinit var graceEdit: EditText
    private lateinit var urlEdit: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(40), dp(16), dp(24))
        }

        col.addView(TextView(this).apply { text = "FocoGate"; textSize = 26f; setTextColor(Color.BLACK) })
        status = TextView(this).apply { textSize = 15f; setPadding(0, dp(8), 0, dp(8)) }
        col.addView(status)

        col.addView(btn("1. Ativar serviço de acessibilidade") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        col.addView(btn("2. Permitir exibir sobre outros apps") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        col.addView(btn("3. Bateria: marcar como sem restrições") {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        })
        col.addView(btn("Informações do app (configurações restritas)") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })

        waitEdit = numberField("Minutos no QConcursos", Prefs.waitMin(this))
        graceEdit = numberField("Minutos liberados depois", Prefs.graceMin(this))
        urlEdit = EditText(this).apply {
            hint = "Link do QConcursos"
            setText(Prefs.url(this@MainActivity))
            inputType = InputType.TYPE_TEXT_VARIATION_URI
        }
        col.addView(label("Tempo de espera (min)")); col.addView(waitEdit)
        col.addView(label("Tempo liberado após cumprir (min)")); col.addView(graceEdit)
        col.addView(label("Link aberto no gate")); col.addView(urlEdit)

        col.addView(btn("Testar o gate agora") {
            saveFields()
            startActivity(Intent(this, GateActivity::class.java))
        })

        col.addView(label("Apps que ativam o gate"))
        val blocked = Prefs.blocked(this).toMutableSet()
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
        for ((pkg, name) in apps) {
            col.addView(CheckBox(this).apply {
                text = name
                isChecked = pkg in blocked
                setOnCheckedChangeListener { _, on ->
                    if (on) blocked.add(pkg) else blocked.remove(pkg)
                    Prefs.setBlocked(this@MainActivity, blocked)
                }
            })
        }

        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() {
        super.onResume()
        val on = isServiceEnabled()
        status.text = if (on) "Serviço ATIVO ✔" else "Serviço desativado — siga os passos abaixo"
        status.setTextColor(if (on) Color.parseColor("#2E7D32") else Color.parseColor("#C62828"))
    }

    override fun onPause() {
        super.onPause()
        saveFields()
    }

    private fun saveFields() {
        Prefs.setWaitMin(this, waitEdit.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 10)
        Prefs.setGraceMin(this, graceEdit.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 30)
        val u = urlEdit.text.toString().trim()
        Prefs.setUrl(this, if (u.startsWith("http")) u else Prefs.DEFAULT_URL)
    }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = ComponentName(this, GateService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }

    private fun btn(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun label(t: String) = TextView(this).apply {
        text = t; textSize = 14f; setPadding(0, dp(12), 0, 0)
    }

    private fun numberField(h: String, v: Int) = EditText(this).apply {
        hint = h
        setText(v.toString())
        inputType = InputType.TYPE_CLASS_NUMBER
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
