package ru.rozit.dpimask

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Bundle
import android.view.View
import android.webkit.*
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("dpimask", MODE_PRIVATE)
        if (prefs.getString("pass", "").isNullOrEmpty()) showLogin() else showWeb()
    }

    private fun showLogin() {
        val pad = (resources.displayMetrics.density * 24).toInt()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(0xFF070B16.toInt())
        }
        fun field(hint: String, value: String, pwd: Boolean = false): EditText {
            val e = EditText(this)
            e.hint = hint
            e.setText(value)
            e.setTextColor(0xFFE9EEF7.toInt())
            e.setHintTextColor(0xFF5D6B84.toInt())
            if (pwd) e.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            box.addView(e)
            return e
        }
        val title = TextView(this).apply {
            text = "DPIMask · Подключение к панели"
            textSize = 20f
            setTextColor(0xFF4F8CFF.toInt())
            setPadding(0, 0, 0, pad / 2)
        }
        box.addView(title)
        val url = field("URL панели", prefs.getString("url", "https://fig.rozit.pro:8088")!!)
        val user = field("Пользователь", prefs.getString("user", "admin")!!)
        val pass = field("Пароль", "", true)
        val btn = Button(this).apply {
            text = "Подключиться"
            setBackgroundColor(0xFF4F8CFF.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setOnClickListener {
                prefs.edit()
                    .putString("url", url.text.toString().trim().trimEnd('/'))
                    .putString("user", user.text.toString().trim())
                    .putString("pass", pass.text.toString())
                    .apply()
                showWeb()
            }
        }
        box.addView(btn)
        setContentView(box)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun showWeb() {
        web = WebView(this)
        web.setBackgroundColor(0xFF070B16.toInt())
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = false
        web.webViewClient = object : WebViewClient() {
            override fun onReceivedHttpAuthRequest(view: WebView, handler: HttpAuthHandler, host: String, realm: String) {
                handler.proceed(prefs.getString("user", "admin"), prefs.getString("pass", ""))
            }
            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Ошибка TLS")
                    .setMessage("Сертификат панели не прошёл проверку (${error.primaryError}). Проверьте URL.")
                    .setPositiveButton("Назад") { _, _ -> showLogin() }
                    .show()
            }
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                if (url.contains("auth=failed")) showLogin()
            }
        }
        setContentView(web)
        web.loadUrl(prefs.getString("url", "https://fig.rozit.pro:8088")!!)
    }

    override fun onBackPressed() {
        if (this::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
