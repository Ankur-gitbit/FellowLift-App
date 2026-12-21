package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import kotlinx.coroutines.launch

/**
 * Interactive Horizontal Scroll Wheel / Scrubber Bar synced bi-directionally to a ScrollState.
 * Drag the thumb wheel smoothly left/right (or tap ◀ / ▶ arrows) to reveal hidden horizontal columns
 * inside tables, datasheets, and comparative matrices!
 */
@Composable
fun HorizontalScrollWheelBar(
    scrollState: ScrollState,
    label: String = "Scroll",
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val maxVal = scrollState.maxValue
    val curVal = scrollState.value.coerceIn(0, maxVal.coerceAtLeast(0))
    val fraction = if (maxVal > 0) curVal.toFloat() / maxVal.toFloat() else 0f
    val pct = if (maxVal > 0) (fraction * 100f).toInt() else 100
    val stepPx = (maxVal / 5).coerceAtLeast(180)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(ScientificColors.BgCard)
            .border(0.75.dp, ScientificColors.Border, RoundedCornerShape(9.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            onClick = { scope.launch { scrollState.animateScrollTo((curVal - stepPx).coerceAtLeast(0)) } },
            enabled = curVal > 0,
            modifier = Modifier.size(28.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Scroll left",
                tint = if (curVal > 0) ScientificColors.Cyan else ScientificColors.TextMuted,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            "$label:",
            color = ScientificColors.TextMuted,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
        )
        Slider(
            value = fraction.coerceIn(0f, 1f),
            onValueChange = { f ->
                if (maxVal > 0) {
                    scope.launch { scrollState.scrollTo((f * maxVal).toInt().coerceIn(0, maxVal)) }
                }
            },
            enabled = maxVal > 0,
            colors = SliderDefaults.colors(
                thumbColor = ScientificColors.Cyan,
                activeTrackColor = ScientificColors.Cyan,
                inactiveTrackColor = ScientificColors.BgHeader,
            ),
            modifier = Modifier.weight(1f).height(24.dp),
        )
        Text(
            "$pct%",
            color = ScientificColors.Cyan,
            fontSize = 8.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        )
        IconButton(
            onClick = { scope.launch { scrollState.animateScrollTo((curVal + stepPx).coerceAtMost(maxVal)) } },
            enabled = maxVal > 0 && curVal < maxVal,
            modifier = Modifier.size(28.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Scroll right",
                tint = if (maxVal > 0 && curVal < maxVal) ScientificColors.Cyan else ScientificColors.TextMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
