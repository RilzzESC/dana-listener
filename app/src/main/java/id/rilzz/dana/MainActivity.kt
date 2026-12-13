
package id.rilzz.dana

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.graphics.Color
import android.view.ViewGroup
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("dana_config", MODE_PRIVATE)
    }

    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var serverUrl: EditText
    private lateinit var endpoint: EditText
    private lateinit var apiToken: EditText
    private lateinit var status: TextView

    private val defaultEndpoint = "/api/notifications"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 40, 32, 32)
            setBackgroundColor(Color.WHITE)
        }

        fun addLabel(text: String) {
            layout.addView(TextView(this).apply {
                this.text = text
                textSize = 14f
                setTextColor(Color.DKGRAY)
                setPadding(0, 16, 0, 6)
            })
        }

        fun addInput(hintText: String, value: String): EditText {
            return EditText(this).apply {
                hint = hintText
                setSingleLine(true)
                setText(value)
                layout.addView(this)
            }
        }

        layout.addView(TextView(this).apply {
            text = "DANA LISTENER"
            textSize = 24f
            setTextColor(Color.BLACK)
        })

        addLabel("SERVER BASE URL")

        serverUrl = addInput(
            "https://example.com",
            prefs.getString("server_url", "") ?: ""
        )

        addLabel("API ENDPOINT")

        endpoint = addInput(
            "/api/notifications",
            prefs.getString("endpoint", defaultEndpoint)
                ?: defaultEndpoint
        )

        addLabel("API TOKEN")

        apiToken = addInput(
            "Bearer token value",
            prefs.getString("api_token", "") ?: ""
        )

        val saveButton = Button(this).apply {
            text = "SIMPAN KONFIGURASI"

            setOnClickListener {
                saveConfig()
            }
        }

        layout.addView(saveButton)

        val testButton = Button(this).apply {
            text = "TES KONEKSI SERVER"

            setOnClickListener {
                saveConfig()
                testConnection()
            }
        }

        layout.addView(testButton)

        status = TextView(this).apply {
            text = "Status: Belum diperiksa"
            textSize = 15f
            setTextColor(Color.DKGRAY)
            setPadding(0, 20, 0, 20)
        }

        layout.addView(status)

        layout.addView(Button(this).apply {
            text = "AKTIFKAN NOTIFICATION ACCESS"

            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                )
            }
        })

        setContentView(
            ScrollView(this).apply {
                addView(layout)
            }
        )
    }

    private fun saveConfig() {
        val base = serverUrl.text.toString().trim().trimEnd('/')
        val path = endpoint.text.toString().trim()
        val token = apiToken.text.toString().trim()

        if (!base.startsWith("https://") ||
            base.contains(" ") ||
            path.isBlank() ||
            !path.startsWith("/") ||
            token.isBlank()
        ) {
            Toast.makeText(
                this,
                "Periksa URL HTTPS, endpoint, dan token",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        prefs.edit()
            .putString("server_url", base)
            .putString("endpoint", path)
            .putString("api_token", token)
            .apply()

        Toast.makeText(
            this,
            "Konfigurasi berhasil disimpan",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun testConnection() {
        val base = prefs.getString("server_url", "") ?: ""
        val path = prefs.getString("endpoint", defaultEndpoint)
            ?: defaultEndpoint

        if (base.isBlank()) return

        status.text = "Status: Menghubungkan..."

        executor.execute {
            var connection: HttpURLConnection? = null

            try {
                // Cek server melalui endpoint health pada root server.
                connection = URL("$base/health")
                    .openConnection() as HttpURLConnection

                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                connection.requestMethod = "GET"

                val code = connection.responseCode

                runOnUiThread {
                    status.text =
                        if (code in 200..299) {
                            "Status: Server Online ($code)"
                        } else {
                            "Status: Server merespons ($code)"
                        }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Status: Gagal terhubung - ${e.message}"
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
