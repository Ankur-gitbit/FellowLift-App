package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun GanttChartCanvas(
    programs: List<FundingProgram>,
    referenceDateIso: String,
    monthsWindow: Int,
    onSelectProgram: (FundingProgram) -> Unit,
) {
    val refDate = try {
        LocalDate.parse(referenceDateIso)
    } catch (_: Exception) {
        LocalDate.of(2026, 12, 21)
    }
    val startWindow = refDate.minusDays(20)
    val endWindow = startWindow.plusMonths(monthsWindow.toLong())
    val totalDays = ChronoUnit.DAYS.between(startWindow, endWindow).coerceAtLeast(30)

    val chartScroll = rememberScrollState()
    val chartWidthDp = (monthsWindow * 74).coerceAtLeast(620).dp
    val labelColWidth = 152.dp
    val rowHeight = 48.dp

    if (programs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(ScientificColors.BgCard)
                .border(1.dp, ScientificColors.Border, RoundedCornerShape(10.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "No funding programs match the current timeline filter.",
                color = ScientificColors.TextSecondary,
                fontSize = 12.sp,
            )
        }
        return
    }

    // Build month ticks starting on the 1st of startWindow's month so header aligns with gridlines!
    val monthTicks = buildList {
        var cur = startWindow.withDayOfMonth(1).plusMonths(1)
        while (!cur.isAfter(endWindow)) {
            add(cur)
            cur = cur.plusMonths(1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ScientificColors.BgElevated)
            .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp)),
    ) {
        // Legend strip (horizontally scrollable so nothing clips)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScientificColors.BgHeader)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GanttLegendItem(ScientificColors.Emerald, "Open→Deadline")
            GanttLegendItem(ScientificColors.Coral, "≤45d Urgent")
            GanttLegendItem(ScientificColors.Cyan, "Upcoming")
            GanttLegendItem(ScientificColors.Violet, "Review→Start")
            GanttLegendItem(ScientificColors.Amber, "EoI / Today")
        }

        // Scrollable header + bars with sticky left label column
        Row(modifier = Modifier.fillMaxWidth()) {
            // Sticky left program column
            Column(modifier = Modifier.width(labelColWidth)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .background(ScientificColors.BgCard)
                        .border(0.5.dp, ScientificColors.Border)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        "Program (Tap bar)",
                        color = ScientificColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                programs.forEach { p ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                            .border(0.5.dp, ScientificColors.Border.copy(alpha = 0.6f))
                            .clickable { onSelectProgram(p) }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = p.name,
                                color = ScientificColors.TextPrimary,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${p.deadlineDate ?: "Rolling"} • ${Formatters.countdownBadge(p.daysToDeadline)}",
                                color = when {
                                    p.daysToDeadline != null && p.daysToDeadline in 0..45 -> ScientificColors.Coral
                                    p.status == "Open Now" -> ScientificColors.Emerald
                                    else -> ScientificColors.TextMuted
                                },
                                fontSize = 9.sp,
                                lineHeight = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Horizontally scrollable timeline grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(chartScroll),
            ) {
                // Top month labels axis aligned to exact day offsets + TODAY pill
                Box(
                    modifier = Modifier
                        .width(chartWidthDp)
                        .height(34.dp)
                        .background(ScientificColors.BgCard),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(34.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        var cursor = startWindow
                        monthTicks.forEach { tick ->
                            val daysInSeg = ChronoUnit.DAYS.between(cursor, tick).coerceAtLeast(1)
                            val frac = daysInSeg.toFloat() / totalDays.toFloat()
                            Box(
                                modifier = Modifier
                                    .width(chartWidthDp * frac)
                                    .height(34.dp)
                                    .border(0.5.dp, ScientificColors.BorderBright.copy(alpha = 0.5f))
                                    .padding(horizontal = 3.dp),
                                contentAlignment = Alignment.BottomStart,
                            ) {
                                Text(
                                    text = Formatters.formatMonthYear(tick),
                                    color = ScientificColors.TextSecondary,
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                            cursor = tick
                        }
                    }
                    Text(
                        "▼ TODAY ${refDate.toString().substring(5)}",
                        color = ScientificColors.Amber,
                        fontSize = 7.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                    )
                }

                // Month labels overlaid neatly via Row
                // (Draw inline using positioned boxes above rows? Better: keep clean Row axis!)
                Box(modifier = Modifier.width(chartWidthDp)) {
                    // Background grid + Gantt bars
                    Column(modifier = Modifier.fillMaxWidth()) {
                        programs.forEach { p ->
                            val isUrgent = p.daysToDeadline != null && p.daysToDeadline in 0..45
                            val appColor = when {
                                isUrgent -> ScientificColors.Coral
                                p.status == "Open Now" -> ScientificColors.Emerald
                                p.status == "Rolling" -> ScientificColors.Sky
                                p.status == "Closed (Next Cycle)" -> ScientificColors.TextMuted
                                else -> ScientificColors.Cyan
                            }

                            Canvas(
                                modifier = Modifier
                                    .width(chartWidthDp)
                                    .height(rowHeight)
                                    .clickable { onSelectProgram(p) },
                            ) {
                                val pxPerDay = size.width / totalDays.toFloat()

                                // Row bottom divider
                                drawLine(
                                    color = ScientificColors.Border.copy(alpha = 0.5f),
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 1f,
                                )

                                // Month grid lines
                                monthTicks.forEach { tick ->
                                    val x = ChronoUnit.DAYS.between(startWindow, tick).toFloat() * pxPerDay
                                    drawLine(
                                        color = ScientificColors.Border.copy(alpha = 0.45f),
                                        start = Offset(x, 0f),
                                        end = Offset(x, size.height),
                                        strokeWidth = 1f,
                                    )
                                }

                                fun dayX(iso: String?): Float? {
                                    if (iso.isNullOrBlank()) return null
                                    return try {
                                        val d = LocalDate.parse(iso)
                                        ChronoUnit.DAYS.between(startWindow, d).toFloat() * pxPerDay
                                    } catch (_: Exception) {
                                        null
                                    }
                                }

                                val openX = dayX(p.openDate)
                                val eoiX = dayX(p.eoiDate)
                                val dlX = dayX(p.deadlineDate)
                                val resX = dayX(p.resultDate)
                                val startX = dayX(p.startDate)

                                val barY = size.height * 0.28f
                                val barH = size.height * 0.44f

                                // Phase 1: Application Window (Open -> Deadline)
                                if (openX != null && dlX != null) {
                                    val x0 = openX.coerceIn(0f, size.width)
                                    val x1 = dlX.coerceIn(0f, size.width)
                                    if (x1 > x0) {
                                        drawRoundRect(
                                            color = appColor.copy(alpha = 0.85f),
                                            topLeft = Offset(x0, barY),
                                            size = Size((x1 - x0).coerceAtLeast(6f), barH),
                                            cornerRadius = CornerRadius(6f, 6f),
                                        )
                                    }
                                }

                                // Phase 2: Review -> Result / Start Window
                                val reviewEnd = startX ?: resX
                                if (dlX != null && reviewEnd != null) {
                                    val x0 = dlX.coerceIn(0f, size.width)
                                    val x1 = reviewEnd.coerceIn(0f, size.width)
                                    if (x1 > x0) {
                                        drawRoundRect(
                                            color = ScientificColors.Violet.copy(alpha = 0.38f),
                                            topLeft = Offset(x0, barY + barH * 0.16f),
                                            size = Size((x1 - x0).coerceAtLeast(4f), barH * 0.68f),
                                            cornerRadius = CornerRadius(5f, 5f),
                                        )
                                    }
                                }

                                // EoI / Internal Deadline amber diamond/dot
                                if (eoiX != null && eoiX in 0f..size.width) {
                                    drawCircle(
                                        color = ScientificColors.Amber,
                                        radius = 6f,
                                        center = Offset(eoiX, size.height / 2f),
                                    )
                                }

                                // Hard Submission Deadline marker (crisp white/coral ring)
                                if (dlX != null && dlX in 0f..size.width) {
                                    drawCircle(
                                        color = if (isUrgent) ScientificColors.Coral else Color.White,
                                        radius = 7.5f,
                                        center = Offset(dlX, size.height / 2f),
                                    )
                                    drawCircle(
                                        color = ScientificColors.BgObsidian,
                                        radius = 3f,
                                        center = Offset(dlX, size.height / 2f),
                                    )
                                }

                                // Result marker (emerald dot)
                                if (resX != null && resX in 0f..size.width) {
                                    drawCircle(
                                        color = ScientificColors.Emerald,
                                        radius = 5f,
                                        center = Offset(resX, size.height / 2f),
                                    )
                                }

                                // Today dashed reference line
                                val todayX = ChronoUnit.DAYS.between(startWindow, refDate).toFloat() * pxPerDay
                                drawLine(
                                    color = ScientificColors.Amber.copy(alpha = 0.9f),
                                    start = Offset(todayX, 0f),
                                    end = Offset(todayX, size.height),
                                    strokeWidth = 2f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GanttLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, color = ScientificColors.TextSecondary, fontSize = 9.5.sp, maxLines = 1)
    }
}
