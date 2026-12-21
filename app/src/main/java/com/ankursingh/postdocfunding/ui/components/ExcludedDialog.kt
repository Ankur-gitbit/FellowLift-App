package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.AppMeta
import com.ankursingh.postdocfunding.data.ExcludedCountry
import com.ankursingh.postdocfunding.data.HouseholdMode
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

@Composable
fun ExcludedCountriesDialog(
    excluded: List<ExcludedCountry>,
    meta: AppMeta,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Scope, Excluded Countries & Methodology",
                color = ScientificColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Countries without a strong combined ecosystem & accessible postdoc funding in DNA nanotechnology, mechanobiology, cell/cancer biology, tissue regeneration, biophysics, and advanced microscopy (confocal, super-res, SEM/TEM/Cryo-TEM, BioAFM) were excluded or placed on watchlist:",
                color = ScientificColors.TextSecondary,
                fontSize = 11.5.sp,
            )

            var exSearch by remember { mutableStateOf("") }
            var exSort by remember { mutableStateOf("Default") }
            if (excluded.size > 5) {
                OutlinedTextField(
                    value = exSearch,
                    onValueChange = { exSearch = it },
                    placeholder = { Text("Filter excluded/watchlist countries…", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Default", "A–Z", "Z–A").forEach { s ->
                        FilterChip(selected = exSort == s, onClick = { exSort = s }, label = { Text(s, fontSize = 9.5.sp) })
                    }
                }
            }
            val shownExcluded = remember(excluded, exSearch, exSort) {
                val q = exSearch.trim().lowercase()
                val fil = excluded.filter { q.isEmpty() || "${it.country} ${it.reason}".lowercase().contains(q) }
                when (exSort) {
                    "A–Z" -> fil.sortedBy { it.country.lowercase() }
                    "Z–A" -> fil.sortedByDescending { it.country.lowercase() }
                    else -> fil
                }
            }
            shownExcluded.forEach { ex ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ScientificColors.BgCard)
                        .border(0.5.dp, ScientificColors.Border, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                ) {
                    Text(ex.country, color = ScientificColors.Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(ex.reason, color = ScientificColors.TextSecondary, fontSize = 11.sp)
                }
            }

            HorizontalDivider(color = ScientificColors.Border)
            Text("PPP Formula", color = ScientificColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(meta.pppFormula, color = ScientificColors.TextPrimary, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(2.dp))
            Text("Sources (${meta.dataVersion})", color = ScientificColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            meta.sources.forEach { src ->
                Text("• $src", color = ScientificColors.TextMuted, fontSize = 10.sp)
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
            ) {
                Text("Got It", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AssumptionsDialog(
    householdMode: HouseholdMode,
    baseFx: Map<String, Double>,
    fxOverrides: Map<String, Double>,
    onChangeHousehold: (HouseholdMode) -> Unit,
    onSetFxOverride: (String, Double?) -> Unit,
    onResetFx: () -> Unit,
    onDismiss: () -> Unit,
) {
    val editableCurrencies = listOf("USD", "EUR", "GBP", "CHF", "SGD", "DKK", "SEK", "JPY", "CAD", "AUD", "NOK", "ILS", "HKD")
    var draftMap by remember(fxOverrides) {
        mutableStateOf(
            editableCurrencies.associateWith { cur ->
                val v = fxOverrides[cur] ?: baseFx[cur] ?: 1.0
                "%.2f".format(v)
            },
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("FX, Household & Living Cost", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onResetFx) {
                    Text("Reset FX", color = ScientificColors.Coral, fontSize = 11.5.sp)
                }
            }

            Text("HOUSEHOLD MODE (adjusts rent + family allowance)", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HouseholdMode.entries.forEach { mode ->
                    FilterChip(
                        selected = householdMode == mode,
                        onClick = { onChangeHousehold(mode) },
                        label = { Text(mode.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
            }
            Text(
                "With Partner multiplies est. living cost by 1.38× and adds published MSCA/EMBO/HFSP/AvH/JCC/Azrieli family allowances where applicable.",
                color = ScientificColors.TextMuted,
                fontSize = 10.sp,
            )

            HorizontalDivider(color = ScientificColors.Border)
            Text("CUSTOM INR EXCHANGE RATES (1 Unit → ₹)", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            editableCurrencies.forEach { cur ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "$cur (def ₹${"%.2f".format(baseFx[cur] ?: 1.0)})",
                        color = ScientificColors.TextSecondary,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = draftMap[cur] ?: "",
                        onValueChange = { txt ->
                            draftMap = draftMap.toMutableMap().apply { put(cur, txt) }
                            val parsed = txt.toDoubleOrNull()
                            if (parsed != null && parsed > 0) {
                                onSetFxOverride(cur, parsed)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(105.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Close")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
