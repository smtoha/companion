package com.example.finance

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.CurrencyHelper
import com.example.data.FinanceTransaction
import com.example.data.SavingsGoal
import com.example.data.UserSettings
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {

    fun generateMonthlyReportPdf(
        context: Context,
        monthKey: String,
        settings: UserSettings,
        transactions: List<FinanceTransaction>,
        savingsGoals: List<SavingsGoal>
    ): Result<File> {
        return try {
            val monthTxs = transactions.filter { it.monthKey == monthKey }
            val totalIncome = monthTxs.filter { it.type == "income" }.sumOf { it.amount }
            val totalExpense = monthTxs.filter { it.type == "expense" }.sumOf { it.amount }
            val balance = totalIncome - totalExpense
            val remainingBudget = settings.monthlyBudget - totalExpense
            val categoryTotals = monthTxs
                .filter { it.type == "expense" }
                .groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .entries
                .sortedByDescending { it.value }

            val doc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            var pageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            var page = doc.startPage(pageInfo)
            var canvas = page.canvas

            val navy = Color.parseColor("#0B1220")
            val cardNavy = Color.parseColor("#151F30")
            val gold = Color.parseColor("#C29A45")
            val emerald = Color.parseColor("#1E8E5A")
            val danger = Color.parseColor("#D64545")
            val slateText = Color.parseColor("#475569")
            val darkText = Color.parseColor("#0F172A")
            val borderLight = Color.parseColor("#CBD5E1")

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Header Banner
            fillPaint.color = navy
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 108f, fillPaint)

            textPaint.color = Color.WHITE
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 22f
            canvas.drawText("Companion Financial Report", 36f, 48f, textPaint)

            textPaint.color = gold
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 12f
            canvas.drawText(
                "Month: $monthKey  •  ${settings.displayName}  •  Currency: ${settings.currencyCode}",
                36f,
                72f,
                textPaint
            )
            textPaint.color = Color.parseColor("#A6B3C5")
            textPaint.textSize = 10f
            canvas.drawText("Your Faith. Your Finances. Your Daily Life.", 36f, 92f, textPaint)

            var y = 132f

            // Summary KPI Row
            val kpis = listOf(
                Triple("Total Income", CurrencyHelper.format(totalIncome, settings.currencyCode), emerald),
                Triple("Total Expenses", CurrencyHelper.format(totalExpense, settings.currencyCode), danger),
                Triple("Net Balance", CurrencyHelper.format(balance, settings.currencyCode), cardNavy),
                Triple("Remaining Budget", CurrencyHelper.format(remainingBudget, settings.currencyCode), if (remainingBudget >= 0) emerald else danger)
            )
            val cardW = (pageWidth - 72f - 24f) / 4f
            kpis.forEachIndexed { idx, (label, value, accent) ->
                val left = 36f + idx * (cardW + 8f)
                val rect = RectF(left, y, left + cardW, y + 66f)
                fillPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
                fillPaint.style = Paint.Style.STROKE
                fillPaint.color = borderLight
                fillPaint.strokeWidth = 1f
                canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
                fillPaint.style = Paint.Style.FILL

                textPaint.color = slateText
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textPaint.textSize = 9.5f
                canvas.drawText(label, left + 10f, y + 22f, textPaint)

                textPaint.color = accent
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textSize = 13f
                canvas.drawText(value, left + 10f, y + 46f, textPaint)
            }
            y += 92f

            // Category-wise Analysis
            textPaint.color = darkText
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 14f
            canvas.drawText("Category-Wise Expense Analysis", 36f, y, textPaint)
            y += 18f

            if (categoryTotals.isEmpty()) {
                textPaint.color = slateText
                textPaint.typeface = Typeface.DEFAULT
                textPaint.textSize = 11f
                canvas.drawText("No expenses recorded for $monthKey.", 36f, y + 10f, textPaint)
                y += 30f
            } else {
                for ((cat, amt) in categoryTotals.take(8)) {
                    val pct = if (totalExpense > 0) (amt / totalExpense * 100.0) else 0.0
                    textPaint.color = darkText
                    textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    textPaint.textSize = 11f
                    canvas.drawText(cat, 36f, y + 12f, textPaint)

                    val barX = 160f
                    val barMaxW = 240f
                    fillPaint.color = Color.parseColor("#E2E8F0")
                    canvas.drawRoundRect(RectF(barX, y + 3f, barX + barMaxW, y + 13f), 5f, 5f, fillPaint)
                    fillPaint.color = gold
                    val fillW = (barMaxW * (pct / 100.0).toFloat()).coerceIn(6f, barMaxW)
                    canvas.drawRoundRect(RectF(barX, y + 3f, barX + fillW, y + 13f), 5f, 5f, fillPaint)

                    val amtText = "${CurrencyHelper.format(amt, settings.currencyCode)} (${String.format("%.1f%%", pct)})"
                    textPaint.color = slateText
                    canvas.drawText(amtText, barX + barMaxW + 14f, y + 12f, textPaint)
                    y += 22f
                }
                y += 12f
            }

            // Savings Goals Summary
            if (savingsGoals.isNotEmpty()) {
                textPaint.color = darkText
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textSize = 14f
                canvas.drawText("Savings Goals Progress", 36f, y, textPaint)
                y += 18f

                for (goal in savingsGoals.take(5)) {
                    val pct = if (goal.targetAmount > 0) ((goal.savedAmount / goal.targetAmount) * 100).coerceIn(0.0, 100.0) else 0.0
                    textPaint.color = darkText
                    textPaint.typeface = Typeface.DEFAULT
                    textPaint.textSize = 11f
                    canvas.drawText(
                        "${goal.title}: ${CurrencyHelper.format(goal.savedAmount, settings.currencyCode)} / ${CurrencyHelper.format(goal.targetAmount, settings.currencyCode)} (${String.format("%.0f%%", pct)})",
                        36f,
                        y + 10f,
                        textPaint
                    )
                    y += 20f
                }
                y += 12f
            }

            // Transaction History Table
            textPaint.color = darkText
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 14f
            canvas.drawText("Transaction History (${monthTxs.size})", 36f, y, textPaint)
            y += 16f

            fun drawTableHeader() {
                fillPaint.color = Color.parseColor("#EBF0F7")
                canvas.drawRect(36f, y, pageWidth - 36f, y + 22f, fillPaint)
                textPaint.color = darkText
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textSize = 10f
                canvas.drawText("Date", 42f, y + 15f, textPaint)
                canvas.drawText("Title", 118f, y + 15f, textPaint)
                canvas.drawText("Category", 285f, y + 15f, textPaint)
                canvas.drawText("Method", 380f, y + 15f, textPaint)
                canvas.drawText("Amount", 465f, y + 15f, textPaint)
                y += 26f
            }

            drawTableHeader()

            for (tx in monthTxs) {
                if (y > pageHeight - 54f) {
                    doc.finishPage(page)
                    pageNum += 1
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                    page = doc.startPage(pageInfo)
                    canvas = page.canvas
                    y = 44f
                    drawTableHeader()
                }
                textPaint.typeface = Typeface.DEFAULT
                textPaint.textSize = 10f
                textPaint.color = slateText
                canvas.drawText(tx.dateKey, 42f, y + 12f, textPaint)
                textPaint.color = darkText
                canvas.drawText(tx.title.take(26), 118f, y + 12f, textPaint)
                textPaint.color = slateText
                canvas.drawText(tx.category.take(15), 285f, y + 12f, textPaint)
                canvas.drawText(tx.paymentMethod.take(12), 380f, y + 12f, textPaint)
                textPaint.color = if (tx.type == "income") emerald else danger
                val prefix = if (tx.type == "income") "+" else "-"
                canvas.drawText(
                    "$prefix${CurrencyHelper.format(tx.amount, settings.currencyCode)}",
                    465f,
                    y + 12f,
                    textPaint
                )
                y += 20f
            }

            doc.finishPage(page)

            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val outFile = File(reportsDir, "Companion_Finance_Report_$monthKey.pdf")
            FileOutputStream(outFile).use { fos ->
                doc.writeTo(fos)
            }
            doc.close()
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sharePdfFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Companion Monthly Financial Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Financial Report PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
