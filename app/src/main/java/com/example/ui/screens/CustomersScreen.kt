package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomerEntity
import com.example.data.model.MemberTier
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.TierGold
import com.example.ui.theme.TierPlatinum
import com.example.ui.theme.TierSilver
import com.example.ui.theme.WhatsAppGreen
import com.example.util.Formatters

@Composable
fun CustomersScreen(
    customers: List<CustomerEntity>,
    onSaveCustomer: (
        existingId: String,
        name: String,
        phone: String,
        tier: MemberTier,
        discountPercent: Double,
        notes: String,
        points: Int,
        totalSpent: Double
    ) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomerEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "🤝 Pelanggan & Member",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${customers.size} member terdaftar • Diskon loyalitas otomatis ✨",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (customers.isEmpty()) {
                EmptyStateIllustrated(
                    drawableRes = R.drawable.img_empty_cart,
                    title = "Belum Ada Member",
                    subtitle = "Tambahkan pelanggan tetap beserta tier Silver/Gold/Platinum agar diskon & poin diterapkan otomatis di kasir.",
                    action = {
                        Button(onClick = { editing = null; showDialog = true }) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tambah Member")
                        }
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(customers, key = { it.id }) { cust ->
                        val tier = MemberTier.safeValueOf(cust.tier)
                        val tierColor = when (tier) {
                            MemberTier.SILVER -> TierSilver
                            MemberTier.GOLD -> TierGold
                            MemberTier.PLATINUM -> TierPlatinum
                            MemberTier.REGULER -> EmeraldPrimary
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(tierColor.copy(alpha = 0.14f))
                                    ) {
                                        Text(
                                            text = cust.name.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = tierColor
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(cust.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            val tierEmoji = when (tier) {
                                                MemberTier.PLATINUM -> "💎"
                                                MemberTier.GOLD -> "🥇"
                                                MemberTier.SILVER -> "🥈"
                                                MemberTier.REGULER -> "👤"
                                            }
                                            Surface(color = tierColor.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    text = "$tierEmoji ${tier.label}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tierColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${cust.phone.ifBlank { "Tanpa nomor WA" }} • ${cust.points} poin",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Disc ${Formatters.percent(cust.discountPercent)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Total Belanja: ${Formatters.rupiah(cust.totalSpent)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row {
                                        if (cust.phone.isNotBlank()) {
                                            IconButton(
                                                onClick = {
                                                    val wa = Formatters.normalizeIndonesianPhone(cust.phone)
                                                    try {
                                                        context.startActivity(
                                                            Intent(
                                                                Intent.ACTION_VIEW,
                                                                Uri.parse("https://api.whatsapp.com/send?phone=$wa")
                                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        )
                                                    } catch (_: Exception) {
                                                        onNotify("Tidak dapat membuka WhatsApp.")
                                                    }
                                                }
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Hubungi WA", tint = WhatsAppGreen)
                                            }
                                        }
                                        IconButton(onClick = { editing = cust; showDialog = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Member")
                                        }
                                        IconButton(onClick = { onDeleteCustomer(cust.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus Member", tint = ErrorRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editing = null
                showDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_customer_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Tambah Member")
        }
    }

    if (showDialog) {
        CustomerFormDialog(
            initial = editing,
            onSave = { name, phone, tier, disc, notes ->
                onSaveCustomer(
                    editing?.id.orEmpty(),
                    name, phone, tier, disc, notes,
                    editing?.points ?: 0,
                    editing?.totalSpent ?: 0.0
                )
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun CustomerFormDialog(
    initial: CustomerEntity?,
    onSave: (String, String, MemberTier, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var tier by remember { mutableStateOf(MemberTier.safeValueOf(initial?.tier ?: MemberTier.SILVER.name)) }
    var discountText by remember {
        mutableStateOf(
            initial?.discountPercent?.toString() ?: MemberTier.SILVER.defaultDiscount.toString()
        )
    }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Member" else "Edit Member") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap *") }, singleLine = true)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                    label = { Text("Nomor WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                Text("Tier Membership", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MemberTier.entries.forEach { t ->
                        FilterChip(
                            selected = tier == t,
                            onClick = {
                                tier = t
                                discountText = t.defaultDiscount.toString()
                            },
                            label = { Text(t.label.take(4)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Diskon Otomatis (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, phone, tier, discountText.toDoubleOrNull() ?: 0.0, notes)
                },
                enabled = name.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
