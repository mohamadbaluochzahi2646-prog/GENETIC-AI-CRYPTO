package com.genetic.aicrypto

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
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
        layout.setPadding(20, 25, 20, 20)
        layout.setBackgroundColor(Color.rgb(12, 18, 35))

        val title = TextView(this)
        title.text = "GENETIC AI CRYPTO"
        title.textSize = 24f
        title.setTextColor(Color.WHITE)
        title.gravity = Gravity.CENTER
        title.setPadding(0, 10, 0, 20)

        refreshButton = Button(this)
        refreshButton.text = "به‌روزرسانی قیمت ارزها"
        refreshButton.setOnClickListener {
            getPrices()
        }

        result = TextView(this)
        result.text = "برای دریافت فهرست ارزها دکمه را بزنید"
        result.textSize = 16f
        result.setTextColor(Color.WHITE)
        result.setPadding(10, 20, 10, 20)

        val scrollView = ScrollView(this)
        scrollView.addView(result)

        layout.addView(title)
        layout.addView(refreshButton)
        layout.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(layout)
    }

    private fun getPrices() {
        refreshButton.isEnabled = false
        result.text = "در حال دریافت فهرست ارزها..."

        Thread {
            try {
                val url = URL(
                    "https://api.binance.com/api/v3/ticker/price"
                )

                val connection =
                    url.openConnection() as HttpURLConnection

                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.requestMethod = "GET"

                val response = connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                connection.disconnect()

                val data = JSONArray(response)
                val coins = mutableListOf<Pair<String, String>>()

                for (i in 0 until data.length()) {
                    val item = data.getJSONObject(i)
                    val symbol = item.getString("symbol")

                    if (symbol.endsWith("USDT")) {
                        val price = item.getString("price")
                        coins.add(Pair(symbol, price))
                    }
                }

                coins.sortBy { it.first }

                val output = StringBuilder()
                output.append("تعداد ارزها: ${coins.size}\n\n")

                for (coin in coins) {
                    val name = coin.first.removeSuffix("USDT")
                    output.append("$name / USDT\n")
                    output.append("${coin.second} USDT\n")
                    output.append("--------------------\n")
                }

                runOnUiThread {
                    result.text = output.toString()
                    refreshButton.isEnabled = true
                }

            } catch (e: Exception) {
                runOnUiThread {
                    result.text = "خطا در دریافت اطلاعات بازار.\nلطفاً دوباره تلاش کنید."
                    refreshButton.isEnabled = true
                }
            }
        }.start()
    }
}
