package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters

data class FinanceBarRow(
    val id: String,
    val label: String,
    val subLabel: String,
    val netInrMo: Double,
    val savingsInrMo: Double,
    val pppIndiaInrMo: Double,
)

@Composable
fun FinanceComparisonChart(
    rows: List<FinanceBarRow>,
    onRowClick: (String) -> Unit,
) {
    if (rows.isEmpty()) return
    val maxVal = rows.maxOf { maxOf(it.netInrMo, it.pppIndiaInrMo, it.savingsInrMo, 1.0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgElevated)
            .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarLegend(ScientificColors.Cyan, "Net/mo (INR)")
            BarLegend(ScientificColors.Emerald, "Est. Savings/mo")
            BarLegend(ScientificColors.Violet, "PPP India Equiv.")
        }

        rows.take(10).forEach { row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ScientificColors.BgCard)
                    .clickable { onRowClick(row.id) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.label,
                        color = ScientificColors.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = row.subLabel,
                        color = ScientificColors.TextMuted,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                // 3 horizontal bars
                MiniBar("Net", row.netInrMo, maxVal, ScientificColors.Cyan)
                MiniBar("Sav", row.savingsInrMo.coerceAtLeast(0.0), maxVal, ScientificColors.Emerald)
                MiniBar("PPP", row.pppIndiaInrMo, maxVal, ScientificColors.Violet)
            }
        }
    }
}

@Composable
private fun MiniBar(tag: String, value: Double, maxValue: Double, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = tag,
            color = ScientificColors.TextMuted,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(24.dp),
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp),
        ) {
            drawRoundRect(
                color = ScientificColors.Border.copy(alpha = 0.55f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(4f, 4f),
            )
            val frac = (value / maxValue).toFloat().coerceIn(0f, 1f)
            drawRoundRect(
                color = color,
                topLeft = Offset.Zero,
                size = Size(size.width * frac, size.height),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }
        Text(
            text = Formatters.formatInrLakhs(value),
            color = color,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(54.dp),
        )
    }
}

@Composable
private fun BarLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color),
        )
        Text(label, color = ScientificColors.TextSecondary, fontSize = 10.sp)
    }
}
