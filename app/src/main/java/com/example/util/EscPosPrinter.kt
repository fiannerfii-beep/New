package com.example.util

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.UUID

data class PairedPrinter(
    val name: String,
    val address: String
)

object EscPosPrinter {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @Suppress("MissingPermission")
    fun getPairedPrinters(context: Context): Result<List<PairedPrinter>> {
        if (!hasBluetoothPermission(context)) {
            return Result.failure(SecurityException("Izin Bluetooth belum diberikan."))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = manager?.adapter
            ?: return Result.failure(IllegalStateException("Perangkat tidak mendukung Bluetooth."))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Aktifkan Bluetooth terlebih dahulu."))
        }
        val devices = adapter.bondedDevices.orEmpty()
            .map { device: BluetoothDevice ->
                PairedPrinter(
                    name = device.name ?: "Printer Thermal",
                    address = device.address
                )
            }
            .sortedBy { it.name.lowercase() }
        return Result.success(devices)
    }

    suspend fun printReceipt(
        context: Context,
        tx: TransactionEntity,
        settings: StoreSettingsEntity
    ): Result<String> {
        val text = Formatters.formatThermalReceipt(tx, settings)
        return sendRawText(context, settings.printerAddress, text, settings.paperWidthMm)
    }

    suspend fun printTestPage(
        context: Context,
        settings: StoreSettingsEntity
    ): Result<String> {
        val cols = if (settings.paperWidthMm >= 80) 48 else 32
        val eq = "=".repeat(cols)
        val sep = "-".repeat(cols)
        val sample = buildString {
            appendLine(eq)
            appendLine("TEST PRINT ${settings.paperWidthMm}MM")
            appendLine(settings.storeName)
            appendLine(sep)
            appendLine("Printer : ${settings.printerName.ifBlank { "Thermal BT" }}")
            appendLine("Kertas  : ${settings.paperWidthMm}mm ($cols karakter)")
            appendLine("Status  : KONEKSI BERHASIL")
            appendLine(eq)
            appendLine(settings.receiptFooter)
        }
        return sendRawText(context, settings.printerAddress, sample, settings.paperWidthMm)
    }

    @Suppress("MissingPermission")
    private suspend fun sendRawText(
        context: Context,
        printerAddress: String,
        content: String,
        paperWidthMm: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        if (printerAddress.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Pilih printer Bluetooth terlebih dahulu di menu Pengaturan.")
            )
        }
        if (!hasBluetoothPermission(context)) {
            return@withContext Result.failure(
                SecurityException("Izin Bluetooth CONNECT diperlukan untuk mencetak struk.")
            )
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth tidak tersedia di perangkat ini."))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Bluetooth sedang nonaktif. Silakan aktifkan Bluetooth."))
        }

        var socket: BluetoothSocket? = null
        try {
            val device = adapter.getRemoteDevice(printerAddress)
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            try {
                adapter.cancelDiscovery()
            } catch (_: Exception) {
            }
            socket.connect()

            val out = ByteArrayOutputStream()
            // ESC @ — Initialize printer
            out.write(byteArrayOf(0x1B, 0x40))
            // Select Font A (standard)
            out.write(byteArrayOf(0x1B, 0x4D, 0x00))
            // Line spacing normal
            out.write(byteArrayOf(0x1B, 0x32))
            // Content encoded safely
            out.write(content.toByteArray(Charset.forName("UTF-8")))
            // Feed paper lines
            out.write(byteArrayOf(0x0A, 0x0A, 0x0A, 0x0A))
            // Partial cut command for 80mm printers with auto-cutter
            if (paperWidthMm >= 80) {
                out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
            }

            socket.outputStream.apply {
                write(out.toByteArray())
                flush()
            }
            Result.success("Struk berhasil dicetak (${paperWidthMm}mm)")
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Gagal mencetak ke printer: ${e.localizedMessage ?: "periksa koneksi Bluetooth"}")
            )
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }
    }
}
