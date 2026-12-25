package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ShiftEntity
import com.example.data.model.ShiftStatus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AppFont
import com.example.ui.theme.AppTheme
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalAppTheme
import com.example.ui.theme.fontFamilyFor
import com.example.util.Formatters
import com.example.viewmodel.LiveShiftSnapshot
import kotlin.math.abs

@Composable
fun ShiftStatusBannerCard(
    snapshot: LiveShiftSnapshot?,
    onOpenShiftClick: () -> Unit,
    onCloseShiftClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTheme = LocalAppTheme.current
    if (snapshot == null) {
        Surface(
            color = AmberContainer.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.medium,
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🔒 Shift Kasir Belum Dibuka",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AmberOnContainer
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Buka shift untuk melacak modal awal & uang laci vs sistem.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberOnContainer.copy(alpha = 0.85f)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = onOpenShiftClick,
                    modifier = Modifier.testTag("open_shift_button")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buka Shift")
                }
            }
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, activeTheme.primary.copy(alpha = 0.25f)),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "🟢 Shift Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldOnContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = snapshot.shift.cashierName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Dibuka ${Formatters.formatTime(snapshot.shift.openedAtMillis)} • ${snapshot.txCount} transaksi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onCloseShiftClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("close_shift_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tutup Shift")
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ShiftMiniStat(
                        label = "💰 Modal Awal",
                        value = Formatters.rupiahCompact(snapshot.shift.openingCash),
                        modifier = Modifier.weight(1f)
                    )
                    ShiftMiniStat(
                        label = "💵 Tunai Masuk",
                        value = Formatters.rupiahCompact(snapshot.cashSales),
                        modifier = Modifier.weight(1f)
                    )
                    ShiftMiniStat(
                        label = "🏦 Uang Sistem",
                        value = Formatters.rupiahCompact(snapshot.expectedCash),
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (snapshot.drawerExpenses > 0 || snapshot.nonCashSales > 0) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "📱 Non-Tunai: ${Formatters.rupiah(snapshot.nonCashSales)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (snapshot.drawerExpenses > 0) {
                            Text(
                                text = "💸 Keluar Laci: -${Formatters.rupiah(snapshot.drawerExpenses)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShiftMiniStat(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ShiftHistoryCard(shift: ShiftEntity) {
    val isOpen = ShiftStatus.safeValueOf(shift.status) == ShiftStatus.OPEN
    val varianceColor = when {
        isOpen -> MaterialTheme.colorScheme.primary
        shift.variance == 0.0 -> EmeraldOnContainer
        shift.variance > 0.0 -> EmeraldOnContainer
        else -> ErrorRed
    }
    val varianceBadgeBg = when {
        isOpen -> MaterialTheme.colorScheme.primaryContainer
        shift.variance == 0.0 -> EmeraldContainer
        shift.variance > 0.0 -> EmeraldContainer
        else -> ErrorContainer
    }
    val varianceLabel = when {
        isOpen -> "🟢 Aktif"
        shift.variance == 0.0 -> "✅ Klop"
        shift.variance > 0.0 -> "🟢 +${Formatters.rupiahCompact(shift.variance)}"
        else -> "🔴 -${Formatters.rupiahCompact(abs(shift.variance))}"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "👤 ${shift.cashierName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val timeRange = if (shift.closedAtMillis > 0L) {
                        "${Formatters.formatDateTime(shift.openedAtMillis)} → ${Formatters.formatTime(shift.closedAtMillis)}"
                    } else {
                        "Buka sejak ${Formatters.formatDateTime(shift.openedAtMillis)}"
                    }
                    Text(
                        text = "$timeRange • ${shift.txCount} trx",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(color = varianceBadgeBg, shape = RoundedCornerShape(50.dp)) {
                    Text(
                        text = varianceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = varianceColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (!isOpen) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Modal Awal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.rupiah(shift.openingCash), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Sistem", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.rupiah(shift.expectedCash), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Uang Laci", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.rupiah(shift.actualCash), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = varianceColor)
                    }
                }
            }

            if (shift.notes.isNotBlank()) {
                Text(
                    text = "📝 ${shift.notes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenShiftDialog(
    defaultCashier: String = "Kasir Utama",
    onConfirm: (cashierName: String, openingCash: Double, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var cashierName by remember { mutableStateOf(defaultCashier) }
    var openingCashText by remember { mutableStateOf("200000") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🟢 Buka Shift Kasir") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Catat nama kasir dan uang modal awal di laci sebelum mulai transaksi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = cashierName,
                    onValueChange = { cashierName = it },
                    label = { Text("Nama Kasir *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shift_cashier_input")
                )
                OutlinedTextField(
                    value = openingCashText,
                    onValueChange = { openingCashText = it.filter { c -> c.isDigit() } },
                    label = { Text("Modal Awal Laci (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shift_opening_cash_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(100000L, 200000L, 300000L, 500000L).forEach { amt ->
                        OutlinedButton(onClick = { openingCashText = amt.toString() }) {
                            Text(Formatters.rupiahCompact(amt.toDouble()))
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Shift (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        cashierName.trim(),
                        openingCashText.toDoubleOrNull() ?: 0.0,
                        notes.trim()
                    )
                },
                enabled = cashierName.isNotBlank(),
                modifier = Modifier.testTag("confirm_open_shift_button")
            ) {
                Text("Buka Shift")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun CloseShiftDialog(
    snapshot: LiveShiftSnapshot,
    onConfirm: (actualCash: Double, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var actualCashText by remember { mutableStateOf(snapshot.expectedCash.toLong().toString()) }
    var notes by remember { mutableStateOf("") }
    val actualCash = actualCashText.toDoubleOrNull() ?: 0.0
    val variance = actualCash - snapshot.expectedCash

    val varianceBg = when {
        variance == 0.0 -> EmeraldContainer
        variance > 0.0 -> EmeraldContainer
        else -> ErrorContainer
    }
    val varianceFg = when {
        variance == 0.0 -> EmeraldOnContainer
        variance > 0.0 -> EmeraldOnContainer
        else -> ErrorRed
    }
    val varianceText = when {
        variance == 0.0 -> "✅ Uang Laci Klop / Sesuai Sistem!"
        variance > 0.0 -> "🟢 Lebih ${Formatters.rupiah(variance)}"
        else -> "🔴 Kurang ${Formatters.rupiah(abs(variance))}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🔒 Tutup Shift & Hitung Laci") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        CompareRow("Kasir", snapshot.shift.cashierName)
                        CompareRow("Modal Awal Laci", Formatters.rupiah(snapshot.shift.openingCash))
                        CompareRow("Penjualan Tunai (${snapshot.txCount} trx)", "+${Formatters.rupiah(snapshot.cashSales)}")
                        CompareRow("Pengeluaran dari Laci", "-${Formatters.rupiah(snapshot.drawerExpenses)}", valueColor = ErrorRed)
                        CompareRow("Penjualan Non-Tunai", Formatters.rupiah(snapshot.nonCashSales))
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        CompareRow(
                            "Uang Sistem di Laci",
                            Formatters.rupiah(snapshot.expectedCash),
                            bold = true,
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = actualCashText,
                    onValueChange = { actualCashText = it.filter { c -> c.isDigit() } },
                    label = { Text("Uang Fisik Aktual di Laci (Rp) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("shift_actual_cash_input")
                )

                Surface(
                    color = varianceBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Selisih: $varianceText",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = varianceFg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan Penutupan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(actualCash, notes.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("confirm_close_shift_button")
            ) {
                Text("Tutup Shift Sekarang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun CompareRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeFontQuickSheet(
    currentTheme: AppTheme,
    currentFont: AppFont,
    onSelectTheme: (AppTheme) -> Unit,
    onSelectFont: (AppFont) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "🎨 Pilih Tema & Gaya Font",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            ThemeAndFontSelectorContent(
                currentTheme = currentTheme,
                currentFont = currentFont,
                onSelectTheme = onSelectTheme,
                onSelectFont = onSelectFont
            )

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Selesai ✨")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun ThemeAndFontSelectorContent(
    currentTheme: AppTheme,
    currentFont: AppFont,
    onSelectTheme: (AppTheme) -> Unit,
    onSelectFont: (AppFont) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Tema Warna",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AppTheme.entries.forEach { theme ->
                val selected = theme == currentTheme
                Surface(
                    onClick = { onSelectTheme(theme) },
                    color = if (selected) theme.container else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    border = if (selected) BorderStroke(2.dp, theme.primary) else null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_option_${theme.key.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(theme.primary)
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = theme.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(theme.emoji)
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = theme.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) theme.onContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Text(
            text = "Gaya Font",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppFont.entries.chunked(2).forEach { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pair.forEach { font ->
                        val selected = font == currentFont
                        val family = fontFamilyFor(font)
                        Surface(
                            onClick = { onSelectFont(font) },
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("font_option_${font.key.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${font.emoji} ${font.label}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = family),
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = font.previewText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = family),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
