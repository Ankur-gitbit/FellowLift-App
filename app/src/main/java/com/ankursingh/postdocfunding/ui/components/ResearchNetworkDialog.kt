package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ankursingh.postdocfunding.data.FundingProgram
import com.ankursingh.postdocfunding.data.ResearchLab
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class NetNodeType(val label: String, val color: Color) {
    DOMAIN("Theme / Domain", ScientificColors.Violet),
    LAB("Lab / Professor", ScientificColors.Cyan),
    FELLOWSHIP("Fellowship", ScientificColors.Emerald),
    INSTITUTE("Institute / Hub", ScientificColors.Amber),
}

private data class NetNode(
    val id: String,
    val label: String,
    val subtitle: String,
    val type: NetNodeType,
    val normX: Float, // -1..1
    val normY: Float, // -1..1
)

/**
 * ResearchRabbit-style interactive visual network tree linking:
 * Domains/Themes ↔ Labs/Professors ↔ Institutes ↔ Fellowships.
 * Tap any node to highlight its direct research neighborhood and inspect details!
 */
@Composable
fun ResearchNetworkDialog(
    labs: List<ResearchLab>,
    programs: List<FundingProgram>,
    onDismiss: () -> Unit,
) {
    var filterType by remember { mutableStateOf("All") }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    val graph = remember(labs, programs) {
        val nodes = mutableListOf<NetNode>()
        val edges = mutableListOf<Pair<String, String>>()

        // Ring 0 (inner): Top 8 research domains / themes
        val topDomains = (labs.flatMap { it.domains } + programs.flatMap { it.domainTags })
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key }
        topDomains.forEachIndexed { idx, dom ->
            val ang = (2.0 * PI * idx) / topDomains.size.coerceAtLeast(1)
            nodes.add(NetNode("dom_$dom", dom, "Research Theme", NetNodeType.DOMAIN, (0.28 * cos(ang)).toFloat(), (0.28 * sin(ang)).toFloat()))
        }

        // Ring 1 (middle): Top 16 labs / professors
        val shownLabs = labs.take(16)
        shownLabs.forEachIndexed { idx, lab ->
            val ang = (2.0 * PI * idx) / shownLabs.size.coerceAtLeast(1) + 0.15
            nodes.add(NetNode("lab_${lab.id}", lab.piName.take(20), "${lab.institution} • ${lab.city}", NetNodeType.LAB, (0.62 * cos(ang)).toFloat(), (0.62 * sin(ang)).toFloat()))
            lab.domains.filter { it in topDomains }.forEach { dom ->
                edges.add("dom_$dom" to "lab_${lab.id}")
            }
        }

        // Ring 2 (outer): Top 12 fellowships + top 6 institute hubs
        val shownProgs = programs.sortedByDescending { it.fitScore }.take(12)
        shownProgs.forEachIndexed { idx, p ->
            val ang = (2.0 * PI * idx) / shownProgs.size.coerceAtLeast(1)
            nodes.add(NetNode("prog_${p.id}", p.name.take(20), "${p.countryName} • Fit ${p.fitScore}%", NetNodeType.FELLOWSHIP, (0.90 * cos(ang)).toFloat(), (0.90 * sin(ang)).toFloat()))
            p.domainTags.filter { it in topDomains }.take(2).forEach { dom ->
                edges.add("dom_$dom" to "prog_${p.id}")
            }
            shownLabs.firstOrNull { it.countryCode == p.countryCode }?.let { lab ->
                edges.add("lab_${lab.id}" to "prog_${p.id}")
            }
        }

        nodes to edges
    }

    val allNodes = graph.first
    val allEdges = graph.second
    var selectedNode by remember(allNodes) { mutableStateOf(allNodes.firstOrNull()) }

    val connectedIds = remember(selectedNode, allEdges) {
        val id = selectedNode?.id ?: return@remember emptySet<String>()
        buildSet {
            add(id)
            allEdges.forEach { (a, b) ->
                if (a == id) add(b)
                if (b == id) add(a)
            }
        }
    }

    val visibleNodes = remember(allNodes, filterType) {
        when (filterType) {
            "Domains" -> allNodes.filter { it.type == NetNodeType.DOMAIN }
            "Labs" -> allNodes.filter { it.type == NetNodeType.LAB }
            "Fellowships" -> allNodes.filter { it.type == NetNodeType.FELLOWSHIP }
            else -> allNodes
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxHeight(0.92f)
                .border(1.dp, ScientificColors.Violet.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = ScientificColors.BgObsidian,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ScientificColors.BgElevated)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Hub, contentDescription = null, tint = ScientificColors.Violet, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Research Network Tree", color = ScientificColors.TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text("ResearchRabbit-style map • ${allNodes.size} nodes • ${allEdges.size} links • Tap any node!", color = ScientificColors.Violet, fontSize = 9.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                    }
                }

                // Filter & Zoom Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("All", "Domains", "Labs", "Fellowships").forEach { f ->
                        FilterChip(selected = filterType == f, onClick = { filterType = f }, label = { Text(f, fontSize = 9.5.sp) })
                    }
                    IconButton(onClick = { zoom = (zoom + 0.35f).coerceAtMost(3.5f) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { zoom = (zoom - 0.35f).coerceAtLeast(0.75f) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = ScientificColors.Cyan, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { zoom = 1.0f; panX = 0f; panY = 0f }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.RestartAlt, contentDescription = "Reset", tint = ScientificColors.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }

                var wPx by remember { mutableFloatStateOf(1f) }
                var hPx by remember { mutableFloatStateOf(1f) }
                fun posOf(n: NetNode): Offset {
                    val cx = wPx / 2f
                    val cy = hPx / 2f
                    val rad = (minOf(wPx, hPx) * 0.44f) * zoom
                    return Offset(cx + n.normX * rad + panX, cy + n.normY * rad + panY)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF070C18))
                        .border(1.dp, ScientificColors.Border, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(0.75f, 3.5f)
                                panX += pan.x
                                panY += pan.y
                            }
                        }
                        .pointerInput(visibleNodes, zoom, panX, panY) {
                            detectTapGestures { tap ->
                                val hit = visibleNodes.minByOrNull { n ->
                                    val p = posOf(n)
                                    hypot((p.x - tap.x).toDouble(), (p.y - tap.y).toDouble())
                                }
                                if (hit != null) {
                                    val p = posOf(hit)
                                    if (hypot((p.x - tap.x).toDouble(), (p.y - tap.y).toDouble()) <= 44.0) {
                                        selectedNode = hit
                                    }
                                }
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        wPx = size.width
                        hPx = size.height
                        val nodeMap = visibleNodes.associateBy { it.id }

                        // Concentric subtle rings
                        val cx = size.width / 2f + panX
                        val cy = size.height / 2f + panY
                        val baseR = minOf(size.width, size.height) * 0.44f * zoom
                        listOf(0.28f, 0.62f, 0.90f).forEach { frac ->
                            drawCircle(Color(0xFF1A2540), radius = baseR * frac, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f))
                        }

                        // Edges
                        allEdges.forEach { (aId, bId) ->
                            val a = nodeMap[aId] ?: return@forEach
                            val b = nodeMap[bId] ?: return@forEach
                            val active = selectedNode != null && (aId == selectedNode?.id || bId == selectedNode?.id)
                            drawLine(
                                color = if (active) ScientificColors.Cyan.copy(alpha = 0.85f) else Color(0xFF22314F).copy(alpha = 0.45f),
                                start = posOf(a),
                                end = posOf(b),
                                strokeWidth = if (active) 2.5f else 1f,
                            )
                        }

                        // Nodes
                        visibleNodes.forEach { n ->
                            val p = posOf(n)
                            val isSel = n.id == selectedNode?.id
                            val isRel = n.id in connectedIds
                            val r = when {
                                isSel -> 13.dp.toPx()
                                n.type == NetNodeType.DOMAIN -> 10.dp.toPx()
                                else -> 7.5.dp.toPx()
                            }
                            val alpha = if (selectedNode == null || isRel) 1f else 0.25f
                            if (isSel) {
                                drawCircle(n.type.color.copy(alpha = 0.30f), radius = r * 1.65f, center = p)
                            }
                            drawCircle(n.type.color.copy(alpha = alpha), radius = r, center = p)
                            drawCircle(Color.White.copy(alpha = alpha * 0.9f), radius = r * 0.32f, center = p)
                        }
                    }

                    // Legend strip
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC0B1930))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NetNodeType.entries.filter { it != NetNodeType.INSTITUTE }.forEach { t ->
                            Text("● ${t.label}", color = t.color, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Selected Node & Connected Neighborhood Card
                val cur = selectedNode
                if (cur != null) {
                    val neighbors = remember(cur, allNodes, allEdges) {
                        val ids = allEdges.mapNotNull { (a, b) -> if (a == cur.id) b else if (b == cur.id) a else null }.toSet()
                        allNodes.filter { it.id in ids }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ScientificColors.BgCard)
                            .border(1.dp, cur.type.color.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text("${cur.type.label} • ${cur.label}", color = cur.type.color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(cur.subtitle, color = ScientificColors.TextSecondary, fontSize = 10.sp)
                        if (neighbors.isNotEmpty()) {
                            Text("CONNECTED (${neighbors.size}):", color = ScientificColors.TextMuted, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                neighbors.forEach { nb ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { selectedNode = nb },
                                        label = { Text(nb.label, color = nb.type.color, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
