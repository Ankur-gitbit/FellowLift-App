package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.ankursingh.postdocfunding.data.FxHistoryEntry
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters

@Composable
fun CurrencyToolsDialog(
    effectiveFxToInr: Map<String, Double>,
    secondaryCurrency: String,
    fxHistory: List<FxHistoryEntry>,
    isFetchingFx: Boolean,
    fxStatusMsg: String?,
    onChangeSecondaryCurrency: (String) -> Unit,
    onFetchLiveFx: () -> Unit,
    onDismiss: () -> Unit,
) {
    val currencies = listOf("INR", "USD", "EUR", "GBP", "CHF", "SGD", "CAD", "AUD", "JPY", "DKK", "SEK", "NOK", "ILS", "HKD")
    var tab by remember { mutableStateOf(0) } // 0 = Converter, 1 = Savings Calc, 2 = Quick Math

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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Currency & Calculator",
                    color = ScientificColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onFetchLiveFx,
                    enabled = !isFetchingFx,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                ) {
                    if (isFetchingFx) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ScientificColors.BgObsidian)
                    else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Live FX", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
            if (fxStatusMsg != null) {
                Text(fxStatusMsg, color = ScientificColors.Emerald, fontSize = 10.5.sp)
            }

            // Secondary Currency of Choice (dual-denomination across whole app!)
            Text("SECONDARY CURRENCY OF CHOICE (APP-WIDE)", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                currencies.forEach { cur ->
                    FilterChip(
                        selected = secondaryCurrency == cur,
                        onClick = { onChangeSecondaryCurrency(cur) },
                        label = { Text(cur, fontSize = 10.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.EmeraldDim,
                            selectedLabelColor = ScientificColors.Emerald,
                        ),
                    )
                }
            }

            // Tool Tabs
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Converter", "Stipend Calc", "Quick Math").forEachIndexed { i, lbl ->
                    FilterChip(
                        selected = tab == i,
                        onClick = { tab = i },
                        label = { Text(lbl, fontSize = 10.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }

            when (tab) {
                0 -> {
                    var amountTxt by remember { mutableStateOf("5000") }
                    var fromCur by remember { mutableStateOf("EUR") }
                    var toCur by remember { mutableStateOf(secondaryCurrency) }
                    val amount = amountTxt.toDoubleOrNull() ?: 0.0
                    val fromInr = amount * (effectiveFxToInr[fromCur] ?: 1.0)
                    val converted = fromInr / (effectiveFxToInr[toCur] ?: 1.0)

                    OutlinedTextField(
                        value = amountTxt,
                        onValueChange = { amountTxt = it },
                        label = { Text("Amount ($fromCur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("From", color = ScientificColors.TextMuted, fontSize = 10.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        currencies.forEach { c -> FilterChip(selected = fromCur == c, onClick = { fromCur = c }, label = { Text(c, fontSize = 9.5.sp) }) }
                    }
                    Text("To", color = ScientificColors.TextMuted, fontSize = 10.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        currencies.forEach { c -> FilterChip(selected = toCur == c, onClick = { toCur = c }, label = { Text(c, fontSize = 9.5.sp) }) }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ScientificColors.BgCard)
                            .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            "${Formatters.formatLocal(Formatters.currencySymbolFor(fromCur), amount)}  =",
                            color = ScientificColors.TextSecondary,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            Formatters.formatLocal(Formatters.currencySymbolFor(toCur), converted),
                            color = ScientificColors.Cyan,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            "In INR: ${Formatters.formatInrLakhs(fromInr)}",
                            color = ScientificColors.Emerald,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }

                    // FX Tracker History
                    if (fxHistory.isNotEmpty()) {
                        HorizontalDivider(color = ScientificColors.Border)
                        Text("FX RATE TRACKER HISTORY", color = ScientificColors.Amber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        fxHistory.take(4).forEach { h ->
                            val usd = h.ratesToInr["USD"] ?: 0.0
                            val eur = h.ratesToInr["EUR"] ?: 0.0
                            val chf = h.ratesToInr["CHF"] ?: 0.0
                            Text(
                                "${h.timestamp} • USD ₹${"%.2f".format(usd)} | EUR ₹${"%.2f".format(eur)} | CHF ₹${"%.2f".format(chf)}",
                                color = ScientificColors.TextSecondary,
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }

                1 -> {
                    var grossAnnual by remember { mutableStateOf("75000") }
                    var taxPct by remember { mutableStateOf("24") }
                    var livingMo by remember { mutableStateOf("1800") }
                    var calcCur by remember { mutableStateOf("EUR") }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        currencies.take(8).forEach { c -> FilterChip(selected = calcCur == c, onClick = { calcCur = c }, label = { Text(c, fontSize = 9.5.sp) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = grossAnnual, onValueChange = { grossAnnual = it }, label = { Text("Gross/yr ($calcCur)", fontSize = 10.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = taxPct, onValueChange = { taxPct = it }, label = { Text("Tax %", fontSize = 10.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.55f))
                    }
                    OutlinedTextField(value = livingMo, onValueChange = { livingMo = it }, label = { Text("Monthly Living Cost ($calcCur)", fontSize = 10.sp) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())

                    val g = grossAnnual.toDoubleOrNull() ?: 0.0
                    val t = (taxPct.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 75.0)
                    val liv = livingMo.toDoubleOrNull() ?: 0.0
                    val netMo = (g / 12.0) * (1.0 - t / 100.0)
                    val savMo = netMo - liv
                    val fxInr = effectiveFxToInr[calcCur] ?: 1.0
                    val sym = Formatters.currencySymbolFor(calcCur)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ScientificColors.BgCard)
                            .border(1.dp, ScientificColors.Emerald.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CalcLine("Net/mo ($calcCur)", Formatters.formatLocal(sym, netMo), ScientificColors.Cyan)
                        CalcLine("Net/mo ($secondaryCurrency)", Formatters.formatInChosenCurrency(netMo * fxInr, secondaryCurrency, effectiveFxToInr), ScientificColors.Cyan)
                        CalcLine("Savings/mo ($calcCur)", Formatters.formatLocal(sym, savMo), if (savMo >= 0) ScientificColors.Emerald else ScientificColors.Coral)
                        CalcLine("Savings/yr ($secondaryCurrency)", Formatters.formatInChosenCurrency(savMo * 12.0 * fxInr, secondaryCurrency, effectiveFxToInr), ScientificColors.Violet)
                    }
                }

                2 -> {
                    var aTxt by remember { mutableStateOf("6350") }
                    var bTxt by remember { mutableStateOf("1.15") }
                    var op by remember { mutableStateOf("×") }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = aTxt, onValueChange = { aTxt = it }, label = { Text("A") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bTxt, onValueChange = { bTxt = it }, label = { Text("B") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("+", "−", "×", "÷", "% of").forEach { o ->
                            FilterChip(selected = op == o, onClick = { op = o }, label = { Text(o, fontSize = 11.sp) })
                        }
                    }
                    val a = aTxt.toDoubleOrNull() ?: 0.0
                    val b = bTxt.toDoubleOrNull() ?: 0.0
                    val res = when (op) {
                        "+" -> a + b
                        "−" -> a - b
                        "×" -> a * b
                        "÷" -> if (b != 0.0) a / b else 0.0
                        else -> (a * b) / 100.0
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ScientificColors.BgCard)
                            .padding(12.dp),
                    ) {
                        Text("$a $op $b =", color = ScientificColors.TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Text("%.4f".format(res).trimEnd('0').trimEnd('.'), color = ScientificColors.Amber, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun CalcLine(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = ScientificColors.TextSecondary, fontSize = 11.5.sp)
        Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}
