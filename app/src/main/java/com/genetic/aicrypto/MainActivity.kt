package com.genetic.aicrypto

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {

    private lateinit var result: TextView
    private lateinit var refreshButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(24, 30, 24, 30)
        layout.setBackgroundColor(Color.rgb(12, 18, 35))

        val title = TextView(this)
        title.text = "GENETIC AI CRYPTO"
        title.textSize = 25f
        title.setTextColor(Color.WHITE)
        title.gravity = Gravity.CENTER

        result = TextView(this)
        result.text = "برای دریافت قیمت‌ها دکمه زیر را بزنید"
        result.textSize = 18f
        result.setTextColor(Color.WHITE)
        result.gravity = Gravity.CENTER
        result.setPadding(10, 40, 10, 40)

        refreshButton = Button(this)
        refreshButton.text = "دریافت قیمت ارزها"
        refreshButton.setOnClickListener {
            getPrices()
        }

        layout.addView(title)
        layout.addView(result)
        layout.addView(refreshButton)

        setContentView(layout)
    }

    private fun getPrices() {
        result.text = "در حال دریافت قیمت‌ها..."
        refreshButton.isEnabled = false

        Thread {
            try {
                val url = URL(
                    "https://api.binance.com/api/v3/ticker/price?symbols=%5B%22BTCUSDT%22%2C%22ETHUSDT%22%2C%22SOLUSDT%22%5D"
                )

                val connection = url.openConnection() as HttpURLConnection
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.requestMethod = "GET"

                val response = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                connection.disconnect()

                val data = JSONArray(response)

                val names = mapOf(
                    "BTCUSDT" to "بیت‌کوین",
                    "ETHUSDT" to "اتریوم",
                    "SOLUSDT" to "سولانا"
                )

                val output = StringBuilder()
                output.append("قیمت ارزهای دیجیتال\n\n")

                for (i in 0 until data.length()) {
                    val item = data.getJSONObject(i)
                    val symbol = item.getString("symbol")
                    val price = item.getString("price")

                    output.append(
                        "${names[symbol] ?: symbol}\n"
                    )
                    output.append("$price USDT\n\n")
                }

                runOnUiThread {
                    result.text = output.toString()
                    refreshButton.isEnabled = true
                }

            } catch (e: Exception) {
                runOnUiThread {
                    result.text =
                        "دریافت قیمت ناموفق بود.\nاتصال اینترنت یا دسترسی سرویس را بررسی کنید."
                    refreshButton.isEnabled = true
                }
            }
        }.start()
    }
}
