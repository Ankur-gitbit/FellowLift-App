package com.ankursingh.postdocfunding.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ankursingh.postdocfunding.data.CoupleMatchPair
import com.ankursingh.postdocfunding.data.LabGeoCoordinates
import com.ankursingh.postdocfunding.data.ResearchLab
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import kotlin.math.hypot

/**
 * Interactive offline World Lab Map (zero API keys, works on phone/tablet/foldable).
 * Supports pinch/button zoom, drag pan, tapping pins, nearby-lab distance (Haversine km),
 * Couple Co-Location link arcs, and 1-tap launch in device Maps app (`geo:` intent).
 */
@Composable
fun LabMapDialog(
    labs: List<ResearchLab>,
    highlightCouplePair: CoupleMatchPair? = null,
    initialFocusCountry: String = "ALL",
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var zoom by remember { mutableFloatStateOf(1.1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var regionFilter by remember { mutableStateOf(if (initialFocusCountry == "ALL") "World" else "Europe") }
    var selectedLab by remember { mutableStateOf(highlightCouplePair?.labA ?: labs.firstOrNull()) }

    val filteredLabs = remember(labs, regionFilter) {
        when (regionFilter) {
            "Europe" -> labs.filter { it.countryCode in setOf("DEU", "GBR", "CHE", "FRA", "SWE", "DNK", "NLD", "ESP", "BEL", "NOR", "ITA") }
            "North America" -> labs.filter { it.countryCode in setOf("USA", "CAN") }
            "Asia-Pacific" -> labs.filter { it.countryCode in setOf("SGP", "JPN", "AUS", "HKG", "IND", "ISR") }
            else -> labs
        }
    }

    val nearbyLabs = remember(selectedLab, labs) {
        val s = selectedLab ?: return@remember emptyList()
        val p = LabGeoCoordinates.forLab(s)
        labs.filter { it.id != s.id }
            .map { it to LabGeoCoordinates.haversineKm(p, LabGeoCoordinates.forLab(it)) }
            .sortedBy { it.second }
            .take(4)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.92f)
                .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = ScientificColors.BgObsidian,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ScientificColors.BgElevated)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Map, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Global Research Lab Map", color = ScientificColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (highlightCouplePair != null) "Couple Link: ${highlightCouplePair.labA.city} ↔ ${highlightCouplePair.labB.city} (${"%.1f".format(highlightCouplePair.distanceKm)} km)"
                                else "${filteredLabs.size} labs plotted offline • Pinch to zoom • Tap pins",
                                color = ScientificColors.Cyan,
                                fontSize = 9.5.sp,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                    }
                }

                // Region Filter + Zoom Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("World" to 1.0f, "Europe" to 2.8f, "North America" to 2.3f, "Asia-Pacific" to 2.2f).forEach { (label, targetZoom) ->
                        FilterChip(
                            selected = regionFilter == label,
                            onClick = {
                                regionFilter = label
                                zoom = targetZoom
                                panX = when (label) {
                                    "Europe" -> -40f
                                    "North America" -> 280f
                                    "Asia-Pacific" -> -310f
                                    else -> 0f
                                }
                                panY = when (label) {
                                    "Europe" -> 120f
                                    "North America" -> 90f
                                    "Asia-Pacific" -> 20f
                                    else -> 0f
                                }
                            },
                            label = { Text(label, fontSize = 9.5.sp) },
                        )
                    }
                    IconButton(onClick = { zoom = (zoom + 0.5f).coerceAtMost(5.0f) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { zoom = (zoom - 0.5f).coerceAtLeast(1.0f) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { zoom = 1.1f; panX = 0f; panY = 0f }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "Reset view", tint = ScientificColors.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }

                // Interactive Map Canvas
                var lastSizeW by remember { mutableFloatStateOf(1f) }
                var lastSizeH by remember { mutableFloatStateOf(1f) }

                fun project(lat: Double, lon: Double, w: Float, h: Float): Offset {
                    val nx = ((lon + 180.0) / 360.0).toFloat()
                    val ny = ((80.0 - lat.coerceIn(-55.0, 80.0)) / 135.0).toFloat()
                    val cx = w / 2f
                    val cy = h / 2f
                    return Offset(
                        x = cx + (nx * w - cx) * zoom + panX,
                        y = cy + (ny * h - cy) * zoom + panY,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF061325))
                        .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(1.0f, 5.5f)
                                panX += pan.x
                                panY += pan.y
                            }
                        }
                        .pointerInput(filteredLabs, zoom, panX, panY) {
                            detectTapGestures { tap ->
                                val hit = filteredLabs.minByOrNull { lab ->
                                    val pt = LabGeoCoordinates.forLab(lab)
                                    val p = project(pt.lat, pt.lon, lastSizeW, lastSizeH)
                                    hypot((p.x - tap.x).toDouble(), (p.y - tap.y).toDouble())
                                }
                                if (hit != null) {
                                    val pt = LabGeoCoordinates.forLab(hit)
                                    val p = project(pt.lat, pt.lon, lastSizeW, lastSizeH)
                                    if (hypot((p.x - tap.x).toDouble(), (p.y - tap.y).toDouble()) <= 36.0) {
                                        selectedLab = hit
                                    }
                                }
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        lastSizeW = size.width
                        lastSizeH = size.height

                        // Graticule grid
                        for (lon in -150..180 step 30) {
                            val p1 = project(75.0, lon.toDouble(), size.width, size.height)
                            val p2 = project(-50.0, lon.toDouble(), size.width, size.height)
                            drawLine(Color(0xFF142742), p1, p2, strokeWidth = 1f)
                        }
                        for (lat in -40..70 step 20) {
                            val p1 = project(lat.toDouble(), -180.0, size.width, size.height)
                            val p2 = project(lat.toDouble(), 180.0, size.width, size.height)
                            drawLine(Color(0xFF142742), p1, p2, strokeWidth = 1f)
                        }

                        // Stylized continent polygons for clear global orientation
                        fun drawPoly(pts: List<Pair<Double, Double>>) {
                            if (pts.isEmpty()) return
                            val path = Path()
                            pts.forEachIndexed { idx, (lat, lon) ->
                                val o = project(lat, lon, size.width, size.height)
                                if (idx == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
                            }
                            path.close()
                            drawPath(path, Color(0xFF152A44))
                            drawPath(path, Color(0xFF284B73), style = Stroke(width = 1.2f))
                        }

                        // North America
                        drawPoly(listOf(70.0 to -160.0, 70.0 to -60.0, 50.0 to -55.0, 25.0 to -80.0, 15.0 to -90.0, 25.0 to -110.0, 48.0 to -125.0, 60.0 to -145.0))
                        // South America
                        drawPoly(listOf(10.0 to -75.0, 5.0 to -50.0, -22.0 to -42.0, -52.0 to -68.0, -40.0 to -74.0, -10.0 to -80.0))
                        // Europe
                        drawPoly(listOf(70.0 to 10.0, 68.0 to 38.0, 45.0 to 40.0, 36.0 to 25.0, 36.0 to -9.0, 50.0 to -6.0, 58.0 to -5.0, 64.0 to 5.0))
                        // Africa
                        drawPoly(listOf(35.0 to -8.0, 32.0 to 32.0, 12.0 to 48.0, -34.0 to 20.0, -15.0 to 12.0, 5.0 to -10.0))
                        // Asia
                        drawPoly(listOf(70.0 to 40.0, 72.0 to 145.0, 55.0 to 160.0, 35.0 to 140.0, 20.0 to 120.0, 2.0 to 104.0, 8.0 to 77.0, 25.0 to 55.0, 38.0 to 35.0))
                        // Australia
                        drawPoly(listOf(-12.0 to 130.0, -15.0 to 145.0, -37.0 to 150.0, -35.0 to 116.0, -20.0 to 118.0))

                        // Couple Co-Location link line
                        if (highlightCouplePair != null) {
                            val ptA = LabGeoCoordinates.forLab(highlightCouplePair.labA)
                            val ptB = LabGeoCoordinates.forLab(highlightCouplePair.labB)
                            val oA = project(ptA.lat, ptA.lon, size.width, size.height)
                            val oB = project(ptB.lat, ptB.lon, size.width, size.height)
                            drawLine(Color(0xFFF472B6), oA, oB, strokeWidth = 5f)
                        }

                        // Plot Lab Pins
                        filteredLabs.forEach { lab ->
                            val pt = LabGeoCoordinates.forLab(lab)
                            val pos = project(pt.lat, pt.lon, size.width, size.height)
                            val isSel = selectedLab?.id == lab.id
                            val isCouple = highlightCouplePair != null && (lab.id == highlightCouplePair.labA.id || lab.id == highlightCouplePair.labB.id)
                            val pinColor = when {
                                isCouple -> Color(0xFFF472B6)
                                isSel -> ScientificColors.Amber
                                lab.openStatus.contains("Open", true) -> ScientificColors.Emerald
                                else -> ScientificColors.Cyan
                            }
                            if (isSel || isCouple) {
                                drawCircle(pinColor.copy(alpha = 0.25f), radius = 16.dp.toPx(), center = pos)
                            }
                            drawCircle(pinColor, radius = if (isSel || isCouple) 7.dp.toPx() else 5.dp.toPx(), center = pos)
                            drawCircle(Color.White, radius = 1.8.dp.toPx(), center = pos)
                        }
                    }

                    // Legend overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC0B1930))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("● Open", color = ScientificColors.Emerald, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        Text("● Inquiry", color = ScientificColors.Cyan, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        Text("● Selected", color = ScientificColors.Amber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        if (highlightCouplePair != null) Text("● Couple", color = Color(0xFFF472B6), fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Selected Lab Detail Card + Nearby Labs
                val lab = selectedLab
                if (lab != null) {
                    val pt = LabGeoCoordinates.forLab(lab)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ScientificColors.BgCard)
                            .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(12.dp))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lab.name, color = ScientificColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("${lab.piName} • ${lab.institution} (${lab.city})", color = ScientificColors.Cyan, fontSize = 10.sp)
                                Text(
                                    "GPS: ${"%.2f".format(pt.lat)}, ${"%.2f".format(pt.lon)} • ${lab.openStatus}",
                                    color = ScientificColors.TextMuted,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            Button(
                                onClick = {
                                    val uri = Uri.parse("geo:${pt.lat},${pt.lon}?q=${pt.lat},${pt.lon}(${Uri.encode(lab.institution)})")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                                modifier = Modifier.height(32.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Maps", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (nearbyLabs.isNotEmpty()) {
                            Text("NEAREST LABS (Haversine km):", color = ScientificColors.Amber, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                nearbyLabs.forEach { (nb, km) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ScientificColors.BgElevated)
                                            .border(0.5.dp, ScientificColors.Border, RoundedCornerShape(6.dp))
                                            .clickable { selectedLab = nb }
                                            .padding(horizontal = 7.dp, vertical = 4.dp),
                                    ) {
                                        Text("${nb.city} (${"%.0f".format(km)} km)", color = ScientificColors.TextPrimary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
