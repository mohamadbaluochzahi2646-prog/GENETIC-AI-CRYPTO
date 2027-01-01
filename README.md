package com.genetic.aicrypto

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class Candle(val open: Double, val high: Double, val low: Double, val close: Double, val volume: Double)

class MainActivity : Activity() {
    private lateinit var symbolSpinner: Spinner
    private lateinit var intervalSpinner: Spinner
    private lateinit var chart: CandleChartView
    private lateinit var status: TextView
    private lateinit var analysis: TextView
    private lateinit var loadButton: Button

    private val symbols = listOf("BTCUSDT", "ETHUSDT", "BNBUSDT", "SOLUSDT", "XRPUSDT", "DOGEUSDT", "ADAUSDT", "TRXUSDT")
    private val intervals = listOf("5m", "15m", "1h", "4h", "1d", "1w")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 15, 30)
        window.navigationBarColor = Color.rgb(9, 15, 30)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 12)
            setBackgroundColor(Color.rgb(9, 15, 30))
        }

        val title = TextView(this).apply {
            text = "GENETIC AI CRYPTO"
            textSize = 23f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 16)
        }
        root.addView(title)

        val selectors = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        symbolSpinner = Spinner(this)
        intervalSpinner = Spinner(this)
        setupSpinner(symbolSpinner, symbols)
        setupSpinner(intervalSpinner, intervals)
        selectors.addView(symbolSpinner, LinearLayout.LayoutParams(0, 52, 1f))
        selectors.addView(intervalSpinner, LinearLayout.LayoutParams(0, 52, 1f))
        root.addView(selectors)

        loadButton = Button(this).apply {
            text = "دریافت نمودار و تحلیل"
            setOnClickListener { loadMarketData() }
        }
        root.addView(loadButton)

        status = TextView(this).apply {
            text = "برای دریافت داده‌های بازار، دکمه را بزنید."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(4, 8, 4, 8)
        }
        root.addView(status)

        chart = CandleChartView(this)
        root.addView(chart, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(240)
        ))

        val heading = TextView(this).apply {
            text = "تحلیل آموزشی بازار"
            textSize = 18f
            setTextColor(Color.rgb(75, 220, 205))
            setPadding(0, 12, 0, 6)
        }
        root.addView(heading)

        analysis = TextView(this).apply {
            text = "پس از دریافت کندل‌ها، شاخص‌های تکنیکال و توضیح وضعیت بازار اینجا نمایش داده می‌شود."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(4, 4, 4, 12)
        }
        val scroll = ScrollView(this)
        scroll.addView(analysis)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun setupSpinner(spinner: Spinner, items: List<String>) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
    }

    private fun loadMarketData() {
        loadButton.isEnabled = false
        status.text = "در حال دریافت کندل‌های بازار..."
        val symbol = symbolSpinner.selectedItem.toString()
        val interval = intervalSpinner.selectedItem.toString()

        Thread {
            try {
                val endpoint = "https://api.binance.com/api/v3/klines?symbol=$symbol&interval=$interval&limit=100"
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 15000
                }
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val json = JSONArray(response)
                val candles = ArrayList<Candle>()
                for (i in 0 until json.length()) {
                    val row = json.getJSONArray(i)
                    candles.add(
                        Candle(
                            row.getString(1).toDouble(),
                            row.getString(2).toDouble(),
                            row.getString(3).toDouble(),
                            row.getString(4).toDouble(),
                            row.getString(5).toDouble()
                        )
                    )
                }
                if (candles.size < 30) throw Exception("داده کافی نیست")
                val report = buildAnalysis(symbol, interval, candles)
                runOnUiThread {
                    chart.setCandles(candles)
                    status.text = "$symbol  |  تایم‌فریم: $interval  |  تعداد کندل: ${candles.size}"
                    analysis.text = report
                    loadButton.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "دریافت اطلاعات ناموفق بود. اتصال اینترنت را بررسی و دوباره تلاش کنید."
                    analysis.text = "جزئیات خطا: ${e.message ?: "نامشخص"}"
                    loadButton.isEnabled = true
                }
            }
        }.start()
    }

    private fun buildAnalysis(symbol: String, interval: String, candles: List<Candle>): String {
        val closes = candles.map { it.close }
        val last = closes.last()
        val ema20 = ema(closes, 20)
        val ema50 = ema(closes, 50)
        val rsi = rsi(closes, 14)
        val macdLine = ema(closes, 12) - ema(closes, 26)
        val signalLine = macdSignal(closes)
        val avgVolume = candles.takeLast(20).map { it.volume }.average()
        val lastVolume = candles.last().volume
        val mean = closes.takeLast(20).average()
        val variance = closes.takeLast(20).map { (it - mean) * (it - mean) }.average()
        val upper = mean + 2.0 * sqrt(variance)
        val lower = mean - 2.0 * sqrt(variance)

        val trend = when {
            ema20 > ema50 && last > ema20 -> "ساختار کوتاه‌مدت در داده‌های فعلی متمایل به صعود است."
            ema20 < ema50 && last < ema20 -> "ساختار کوتاه‌مدت در داده‌های فعلی متمایل به نزول است."
            else -> "روند فعلی ترکیبی یا بدون جهت روشن است."
        }
        val momentum = when {
            rsi >= 70 -> "RSI در محدوده بالاست؛ احتمال کند شدن حرکت یا نوسان بیشتر را در نظر بگیر."
            rsi <= 30 -> "RSI در محدوده پایین است؛ این وضعیت به‌تنهایی نشانه برگشت قیمت نیست."
            else -> "RSI در محدوده میانی قرار دارد."
        }
        val macdText = if (macdLine >= signalLine) "MACD بالاتر از خط سیگنال محاسباتی است." else "MACD پایین‌تر از خط سیگنال محاسباتی است."
        val volumeText = if (lastVolume > avgVolume) "حجم کندل آخر از میانگین ۲۰ کندل بیشتر است." else "حجم کندل آخر از میانگین ۲۰ کندل کمتر یا برابر است."

        return """
            دارایی: $symbol
            تایم‌فریم: $interval
            آخرین قیمت بسته‌شدن: ${format(last)}

            جمع‌بندی شاخص‌ها:
            • EMA 20: ${format(ema20)}
            • EMA 50: ${format(ema50)}
            • RSI 14: ${"%.2f".format(rsi)}
            • MACD: ${format(macdLine)}
            • میانگین حجم ۲۰ کندل: ${format(avgVolume)}

            تفسیر داده‌ها:
            • $trend
            • $momentum
            • $macdText
            • $volumeText

            باند بولینگر ۲۰:
            • باند بالا: ${format(upper)}
            • میانگین: ${format(mean)}
            • باند پایین: ${format(lower)}

            محدودیت مهم:
            این فقط تحلیل تکنیکال اولیه بر اساس کندل‌های دریافتی است؛ خبرها، داده‌های آن‌چین و رویدادهای اقتصادی هنوز به این نسخه متصل نیستند. خروجی پیش‌بینی قطعی یا توصیه خریدوفروش نیست و ممکن است اشتباه کند.
        """.trimIndent()
    }

    private fun ema(values: List<Double>, period: Int): Double {
        val k = 2.0 / (period + 1.0)
        var result = values.take(period).average()
        for (i in period until values.size) result = values[i] * k + result * (1.0 - k)
        return result
    }

    private fun rsi(values: List<Double>, period: Int): Double {
        var gains = 0.0
        var losses = 0.0
        for (i in values.size - period until values.size) {
            val change = values[i] - values[i - 1]
            if (change >= 0) gains += change else losses -= change
        }
        val avgGain = gains / period
        val avgLoss = losses / period
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return 100.0 - (100.0 / (1.0 + rs))
    }

    private fun macdSignal(values: List<Double>): Double {
        val recent = ArrayList<Double>()
        for (end in 26..values.size) {
            val slice = values.subList(0, end)
            recent.add(ema(slice, 12) - ema(slice, 26))
        }
        return ema(recent, min(9, recent.size))
    }

    private fun format(value: Double): String = String.format("%.6f", value)
}

class CandleChartView(context: android.content.Context) : View(context) {
    private val candles = ArrayList<Candle>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun setCandles(data: List<Candle>) {
        candles.clear()
        candles.addAll(data)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(14, 23, 42))
        if (candles.isEmpty()) {
            paint.color = Color.LTGRAY
            paint.textSize = 14f
            canvas.drawText("نمودار پس از دریافت داده نمایش داده می‌شود", 18f, height / 2f, paint)
            return
        }

        val left = 12f
        val right = width - 12f
        val top = 18f
        val bottom = height - 18f
        val visible = candles.takeLast(60)
        val minPrice = visible.minOf { it.low }
        val maxPrice = visible.maxOf { it.high }
        val range = max(maxPrice - minPrice, 0.0000001)
        val candleWidth = (right - left) / visible.size
        val scaleY = (bottom - top) / range

        paint.strokeWidth = 1f
        paint.color = Color.rgb(55, 70, 95)
        for (i in 0..4) {
            val y = top + (bottom - top) * i / 4f
            canvas.drawLine(left, y, right, y, paint)
        }

        visible.forEachIndexed { index, candle ->
            val x = left + index * candleWidth + candleWidth / 2f
            val yHigh = bottom - ((candle.high - minPrice) * scaleY).toFloat()
            val yLow = bottom - ((candle.low - minPrice) * scaleY).toFloat()
            val yOpen = bottom - ((candle.open - minPrice) * scaleY).toFloat()
            val yClose = bottom - ((candle.close - minPrice) * scaleY).toFloat()
            val up = candle.close >= candle.open
            paint.color = if (up) Color.rgb(25, 205, 145) else Color.rgb(245, 85, 100)
            paint.strokeWidth = 2f
            canvas.drawLine(x, yHigh, x, yLow, paint)
            val half = max(2f, candleWidth * 0.32f)
            canvas.drawRect(x - half, min(yOpen, yClose), x + half, max(yOpen, yClose).coerceAtLeast(min(yOpen, yClose) + 2f), paint)
        }
    }
}
