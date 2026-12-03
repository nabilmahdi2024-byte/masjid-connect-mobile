package com.masjidconnect.app.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.masjidconnect.app.R
import com.masjidconnect.app.data.model.TransactionDto
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Custom grouped bar chart matching CashFlowBarChart from the reference design:
 * green bars (#0B3B2C) for income and amber bars (#F59E0B) for expense over the last 6 months.
 */
class CashFlowBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    data class MonthBucket(val label: String, val income: Double, val expense: Double)

    private var buckets: List<MonthBucket> = defaultEmptyBuckets()

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_grid)
        strokeWidth = dp(1f)
    }
    private val incomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.green_primary)
    }
    private val expensePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.amber_primary)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_muted)
        textSize = sp(10.5f)
        textAlign = Paint.Align.CENTER
    }

    fun setTransactions(transactions: List<TransactionDto>) {
        val cal = Calendar.getInstance()
        val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
        val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val labelFmt = SimpleDateFormat("MMM", idLocale)

        val monthKeys = mutableListOf<Pair<String, String>>()
        cal.add(Calendar.MONTH, -5)
        repeat(6) {
            monthKeys.add(keyFmt.format(cal.time) to labelFmt.format(cal.time))
            cal.add(Calendar.MONTH, 1)
        }

        buckets = monthKeys.map { (ym, label) ->
            val monthTx = transactions.filter { it.transactionDate.startsWith(ym) }
            val inc = monthTx.filter { it.type == "income" }.sumOf { it.amount }
            val exp = monthTx.filter { it.type == "expense" }.sumOf { it.amount }
            MonthBucket(label, inc, exp)
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || buckets.isEmpty()) return

        val topPad = dp(10f)
        val bottomAxisY = h - dp(24f)
        val chartHeight = (bottomAxisY - topPad).coerceAtLeast(dp(40f))

        for (i in 0..3) {
            val y = topPad + (chartHeight * i / 3f)
            canvas.drawLine(0f, y, w, y, gridPaint)
        }

        val maxVal = buckets.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1.0)
        val groupW = w / buckets.size
        val barW = dp(11f)
        val gap = dp(4f)
        val radius = dp(4f)

        buckets.forEachIndexed { idx, b ->
            val cx = idx * groupW + groupW / 2f

            val incH = ((b.income / maxVal) * chartHeight).toFloat().coerceAtLeast(if (b.income > 0) dp(4f) else dp(2f))
            val incLeft = cx - barW - gap / 2f
            canvas.drawRoundRect(
                RectF(incLeft, bottomAxisY - incH, incLeft + barW, bottomAxisY),
                radius,
                radius,
                incomePaint
            )

            val expH = ((b.expense / maxVal) * chartHeight).toFloat().coerceAtLeast(if (b.expense > 0) dp(4f) else dp(2f))
            val expLeft = cx + gap / 2f
            canvas.drawRoundRect(
                RectF(expLeft, bottomAxisY - expH, expLeft + barW, bottomAxisY),
                radius,
                radius,
                expensePaint
            )

            canvas.drawText(b.label, cx, h - dp(6f), labelPaint)
        }
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun sp(v: Float): Float = v * resources.displayMetrics.scaledDensity

    companion object {
        private fun defaultEmptyBuckets(): List<MonthBucket> {
            return listOf("Mei", "Jun", "Jul", "Agu", "Sep", "Okt").map {
                MonthBucket(it, 0.0, 0.0)
            }
        }
    }
}
