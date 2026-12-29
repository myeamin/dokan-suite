package com.dokansuite.app.ui.screens.businessaccount

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dokansuite.app.BanglaUtils
import com.dokansuite.app.ui.components.AppCard
import com.dokansuite.app.viewmodel.ChartBarData
import com.dokansuite.app.viewmodel.PeriodComparison

@Composable
fun BusinessChartCard(
    comparison: PeriodComparison,
    chartData: List<ChartBarData>,
    comparisonName: String
) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Comparison banner (hidden if no previous data)
            if (comparison.hasPreviousData) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val icon = when {
                        comparison.isNoChange -> Icons.Default.Remove
                        comparison.isIncrease -> Icons.Default.ArrowUpward
                        else -> Icons.Default.ArrowDownward
                    }
                    val iconTint = when {
                        comparison.isNoChange -> MaterialTheme.colorScheme.onSurfaceVariant
                        comparison.isIncrease -> Color(0xFF2E7D32)
                        else -> Color(0xFFC62828)
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )

                    val text = when {
                        comparison.isNoChange -> "$comparisonName সমান বিক্রি (৳০)"
                        comparison.isIncrease -> {
                            val diffText = BanglaUtils.formatTaka(comparison.diffSales)
                            val pctStr = comparison.percentageText?.let { " ($it)" } ?: ""
                            "$comparisonName $diffText বেশি বিক্রি$pctStr"
                        }
                        else -> {
                            val diffText = BanglaUtils.formatTaka(kotlin.math.abs(comparison.diffSales))
                            val pctStr = comparison.percentageText?.let { " ($it)" } ?: ""
                            "$comparisonName $diffText কম বিক্রি$pctStr"
                        }
                    }

                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Compact Canvas Bar Chart (Shortened height: 65.dp)
            BusinessBarChart(chartData = chartData)
        }
    }
}

@Composable
fun BusinessBarChart(chartData: List<ChartBarData>) {
    if (chartData.isEmpty()) return

    val maxVal = remember(chartData) {
        val m = chartData.maxOfOrNull { maxOf(it.sales, it.purchases) } ?: 1L
        if (m == 0L) 1L else m
    }

    val density = LocalDensity.current
    val isDark = isSystemInDarkTheme()
    val salesTextColor = if (isDark) Color(0xFF81C784).toArgb() else Color(0xFF2E7D32).toArgb()
    val purTextColor = if (isDark) Color(0xFFFFB74D).toArgb() else Color(0xFFE65100).toArgb()

    val textPaint = remember(density) {
        Paint().apply {
            textSize = density.density * 9.5f // ~9.5sp
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(top = 4.dp, bottom = 2.dp)
        ) {
            val width = size.width
            val height = size.height
            val barCount = chartData.size
            val sectionWidth = width / barCount
            val minBarHeightPx = 6.dp.toPx()
            val topReservedPx = 38.dp.toPx()
            val bottomPadPx = 4.dp.toPx()
            val chartAreaHeight = height - topReservedPx - bottomPadPx

            val baseTextSize = density.density * 9.5f
            val maxLabelWidth = sectionWidth * 0.95f

            chartData.forEachIndexed { idx, bar ->
                val xCenter = sectionWidth * idx + sectionWidth / 2f
                val barGroupWidth = sectionWidth * 0.5f
                val singleBarWidth = barGroupWidth / 2f

                val salesH = if (bar.sales > 0L) maxOf((bar.sales.toFloat() / maxVal) * chartAreaHeight, minBarHeightPx) else 0f
                val purH = if (bar.purchases > 0L) maxOf((bar.purchases.toFloat() / maxVal) * chartAreaHeight, minBarHeightPx) else 0f

                val salesX = xCenter - barGroupWidth / 2f
                val purX = salesX + singleBarWidth

                var salesText = ""
                var salesWidth = 0f
                var salesTextSize = baseTextSize
                if (bar.sales > 0L) {
                    salesText = BanglaUtils.formatTaka(bar.sales)
                    textPaint.textSize = baseTextSize
                    salesWidth = textPaint.measureText(salesText)
                    if (salesWidth > maxLabelWidth) {
                        salesTextSize = baseTextSize * (maxLabelWidth / salesWidth)
                        textPaint.textSize = salesTextSize
                        salesWidth = textPaint.measureText(salesText)
                    }
                }

                var purText = ""
                var purWidth = 0f
                var purTextSize = baseTextSize
                if (bar.purchases > 0L) {
                    purText = BanglaUtils.formatTaka(bar.purchases)
                    textPaint.textSize = baseTextSize
                    purWidth = textPaint.measureText(purText)
                    if (purWidth > maxLabelWidth) {
                        purTextSize = baseTextSize * (maxLabelWidth / purWidth)
                        textPaint.textSize = purTextSize
                        purWidth = textPaint.measureText(purText)
                    }
                }

                val salesBarTop = height - bottomPadPx - salesH
                val purBarTop = height - bottomPadPx - purH

                if (bar.sales > 0L) {
                    drawRect(
                        color = Color(0xFF4CAF50),
                        topLeft = Offset(salesX, salesBarTop),
                        size = Size(singleBarWidth - 2.dp.toPx(), salesH)
                    )
                }
                if (bar.purchases > 0L) {
                    drawRect(
                        color = Color(0xFFFF9800),
                        topLeft = Offset(purX, purBarTop),
                        size = Size(singleBarWidth - 2.dp.toPx(), purH)
                    )
                }

                val hasSales = bar.sales > 0L
                val hasPur = bar.purchases > 0L

                if (hasSales && hasPur) {
                    val salesCenterX = salesX + singleBarWidth / 2f
                    val purCenterX = purX + singleBarWidth / 2f
                    val salesLeft = salesCenterX - salesWidth / 2f
                    val salesRight = salesCenterX + salesWidth / 2f
                    val purLeft = purCenterX - purWidth / 2f
                    val purRight = purCenterX + purWidth / 2f
                    val collide = salesRight > purLeft && purRight > salesLeft

                    if (collide) {
                        val textHeight = maxOf(salesTextSize, purTextSize)
                        val lineSpace = textHeight + 2.dp.toPx()

                        val tallerBarTop = minOf(salesBarTop, purBarTop)
                        val bottomY = tallerBarTop - 3.dp.toPx()
                        val topY = bottomY - lineSpace

                        textPaint.color = purTextColor
                        textPaint.textSize = purTextSize
                        drawContext.canvas.nativeCanvas.drawText(
                            purText,
                            xCenter,
                            topY,
                            textPaint
                        )
                        textPaint.color = salesTextColor
                        textPaint.textSize = salesTextSize
                        drawContext.canvas.nativeCanvas.drawText(
                            salesText,
                            xCenter,
                            bottomY,
                            textPaint
                        )
                    } else {
                        textPaint.color = salesTextColor
                        textPaint.textSize = salesTextSize
                        drawContext.canvas.nativeCanvas.drawText(
                            salesText,
                            salesCenterX,
                            salesBarTop - 3.dp.toPx(),
                            textPaint
                        )
                        textPaint.color = purTextColor
                        textPaint.textSize = purTextSize
                        drawContext.canvas.nativeCanvas.drawText(
                            purText,
                            purCenterX,
                            purBarTop - 3.dp.toPx(),
                            textPaint
                        )
                    }
                } else if (hasSales) {
                    val salesCenterX = salesX + singleBarWidth / 2f
                    textPaint.color = salesTextColor
                    textPaint.textSize = salesTextSize
                    drawContext.canvas.nativeCanvas.drawText(
                        salesText,
                        salesCenterX,
                        salesBarTop - 3.dp.toPx(),
                        textPaint
                    )
                } else if (hasPur) {
                    val purCenterX = purX + singleBarWidth / 2f
                    textPaint.color = purTextColor
                    textPaint.textSize = purTextSize
                    drawContext.canvas.nativeCanvas.drawText(
                        purText,
                        purCenterX,
                        purBarTop - 3.dp.toPx(),
                        textPaint
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            chartData.forEach { bar ->
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
