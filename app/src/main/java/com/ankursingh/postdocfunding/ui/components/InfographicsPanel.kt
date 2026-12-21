package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.Country
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import kotlin.math.max

/**
 * Engaging visual infographics turning dense funding data into intuitive charts:
 * 1. Top Countries Net Income vs Living Cost vs Savings stacked bars
 * 2. PPP Purchasing Power Ring Gauges (vs India 1.00×)
 * 3. Tax % vs Fit Score Sweet-Spot Bubble Plot
 * 4. Deadline Urgency Distribution Bar (≤30d / 31–60d / 61–90d / 90d+ / Rolling)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InfographicsPanel(
    countries: List<Country>,
    programs: List<FundingProgram>,
) {
    val intl = countries.filter { it.code != "IND" }
    val topSavings = intl.sortedByDescending { it.stats.avgSavingsMonthlyInr }.take(6)
    val maxNet = topSavings.maxOfOrNull { it.stats.avgNetMonthlyInr }?.coerceAtLeast(1.0) ?: 1.0

    val u30 = programs.count { it.daysToDeadline != null && it.daysToDeadline in 0..30 }
    val u60 = programs.count { it.daysToDeadline != null && it.daysToDeadline in 31..60 }
    val u90 = programs.count { it.daysToDeadline != null && it.daysToDeadline in 61..90 }
    val uLater = programs.count { it.daysToDeadline != null && it.daysToDeadline > 90 }
    val uRolling = programs.count { it.daysToDeadline == null }
    val uTotal = max(1, u30 + u60 + u90 + uLater + uRolling)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Stacked Income vs Living Cost vs Savings Infographic
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ScientificColors.BgElevated)
                .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("💰 Monthly Net Take-Home vs Living & Savings (INR/mo)", color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LegendDot(ScientificColors.Amber, "Living Cost")
                LegendDot(ScientificColors.Emerald, "Est. Savings")
            }
            topSavings.forEach { c ->
                val net = c.stats.avgNetMonthlyInr.coerceAtLeast(0.0)
                val sav = c.stats.avgSavingsMonthlyInr.coerceAtLeast(0.0)
                val liv = (net - sav).coerceAtLeast(0.0)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("${c.flag} ${c.shortName}", color = ScientificColors.TextSecondary, fontSize = 9.5.sp, modifier = Modifier.width(74.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Canvas(modifier = Modifier.weight(1f).height(14.dp)) {
                        val barW = size.width * (net / maxNet).toFloat().coerceIn(0.05f, 1f)
                        val livW = if (net > 0) barW * (liv / net).toFloat() else 0f
                        drawRoundRect(ScientificColors.BgHeader, cornerRadius = CornerRadius(6f, 6f))
                        if (livW > 0f) {
                            drawRoundRect(ScientificColors.Amber.copy(alpha = 0.8f), size = Size(livW, size.height), cornerRadius = CornerRadius(6f, 6f))
                        }
                        if (barW > livW) {
                            drawRoundRect(
                                ScientificColors.Emerald,
                                topLeft = Offset(livW, 0f),
                                size = Size(barW - livW, size.height),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                    }
                    Text(
                        "₹${"%.1f".format(net / 100_000.0)}L",
                        color = ScientificColors.Cyan,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(44.dp).padding(start = 5.dp),
                    )
                }
            }
        }

        // 2. PPP Purchasing Power Ring Gauges
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ScientificColors.BgElevated)
                .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("⚖️ Purchasing Power Rings (PPP-Equiv India ₹/mo)", color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            val topPpp = intl.sortedByDescending { it.stats.avgPppEquivIndiaInrMo }.take(4)
            val maxPpp = topPpp.maxOfOrNull { it.stats.avgPppEquivIndiaInrMo }?.coerceAtLeast(1.0) ?: 1.0
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                topPpp.forEach { c ->
                    val frac = (c.stats.avgPppEquivIndiaInrMo / maxPpp).toFloat().coerceIn(0.1f, 1f)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp)) {
                            Canvas(modifier = Modifier.size(52.dp)) {
                                drawArc(ScientificColors.BgHeader, -90f, 360f, false, style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                                drawArc(ScientificColors.Violet, -90f, 360f * frac, false, style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                            }
                            Text(c.flag, fontSize = 17.sp)
                        }
                        Text(c.shortName, color = ScientificColors.TextSecondary, fontSize = 8.5.sp, maxLines = 1)
                        Text("₹${"%.1f".format(c.stats.avgPppEquivIndiaInrMo / 100_000.0)}L", color = ScientificColors.Violet, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Tax % vs Ecosystem Sweet-Spot Bubble Plot
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ScientificColors.BgElevated)
                .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("🎯 Sweet-Spot Map: Lower Tax (Left) × Stronger Ecosystem (Up)", color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                val padX = 16.dp.toPx()
                val padY = 12.dp.toPx()
                val w = size.width - padX * 2
                val h = size.height - padY * 2
                // Sweet-spot quadrant tint (top-left)
                drawRect(
                    color = ScientificColors.Emerald.copy(alpha = 0.08f),
                    topLeft = Offset(padX, padY),
                    size = Size(w * 0.45f, h * 0.55f),
                )
                drawLine(ScientificColors.Border, Offset(padX, size.height - padY), Offset(size.width - padX, size.height - padY), 1f)
                drawLine(ScientificColors.Border, Offset(padX, padY), Offset(padX, size.height - padY), 1f)

                intl.forEach { c ->
                    val x = padX + ((c.typicalPostdocTaxPct.coerceIn(0.0, 45.0) / 45.0).toFloat() * w)
                    val y = size.height - padY - (((c.ecosystemScore.coerceIn(60, 100) - 60) / 40.0f) * h)
                    val radius = (5.dp.toPx() + (c.stats.eligiblePrograms.coerceAtMost(8) * 1.1.dp.toPx()))
                    val color = when {
                        c.typicalPostdocTaxPct <= 20.0 -> ScientificColors.Emerald
                        c.typicalPostdocTaxPct <= 30.0 -> ScientificColors.Cyan
                        else -> ScientificColors.Amber
                    }
                    drawCircle(color.copy(alpha = 0.65f), radius = radius, center = Offset(x, y))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0% Tax (Sweet Spot)", color = ScientificColors.Emerald, fontSize = 8.5.sp)
                Text("Bubble size = Eligible programs", color = ScientificColors.TextMuted, fontSize = 8.5.sp)
                Text("45% Tax", color = ScientificColors.Amber, fontSize = 8.5.sp)
            }
        }

        // 4. Deadline Urgency Breakdown Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ScientificColors.BgElevated)
                .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("⏳ Deadline Urgency Distribution (${programs.size} Calls)", color = ScientificColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp))) {
                if (u30 > 0) Box(modifier = Modifier.weight(u30.toFloat() / uTotal).height(16.dp).background(ScientificColors.Coral))
                if (u60 > 0) Box(modifier = Modifier.weight(u60.toFloat() / uTotal).height(16.dp).background(ScientificColors.Amber))
                if (u90 > 0) Box(modifier = Modifier.weight(u90.toFloat() / uTotal).height(16.dp).background(ScientificColors.Cyan))
                if (uLater > 0) Box(modifier = Modifier.weight(uLater.toFloat() / uTotal).height(16.dp).background(ScientificColors.Emerald))
                if (uRolling > 0) Box(modifier = Modifier.weight(uRolling.toFloat() / uTotal).height(16.dp).background(ScientificColors.Violet))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                LegendDot(ScientificColors.Coral, "≤30d ($u30)")
                LegendDot(ScientificColors.Amber, "31–60d ($u60)")
                LegendDot(ScientificColors.Cyan, "61–90d ($u90)")
                LegendDot(ScientificColors.Emerald, "90d+ ($uLater)")
                LegendDot(ScientificColors.Violet, "Rolling ($uRolling)")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, color = ScientificColors.TextSecondary, fontSize = 8.5.sp)
    }
}
