package com.example.util

import android.app.PendingIntent
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import com.example.data.model.KitchenTicket
import com.example.data.model.OpenBill
import com.example.data.model.PrinterConfig
import com.example.data.model.PrinterConnectionType
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.Charset
import java.util.UUID

data class UsbPrinterInfo(
    val deviceName: String,
    val displayName: String,
    val vendorId: Int,
    val productId: Int,
    val hasPermission: Boolean
)

/**
 * Unified ESC/POS thermal printer dispatcher supporting:
 * 1) Bluetooth SPP (RFCOMM)
 * 2) LAN / WiFi TCP Socket (port 9100 default)
 * 3) USB OTG Host (UsbManager bulk OUT endpoint)
 *
 * Works for both Cashier Customer Receipts and separate Kitchen Tickets (KOT).
 */
object MultiPrinterManager {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private const val ACTION_USB_PERMISSION = "com.aistudio.kasirkita.USB_PERMISSION"
    private const val LAN_TIMEOUT_MS = 4000
    private const val USB_TIMEOUT_MS = 4000

    fun getConnectedUsbPrinters(context: Context): List<UsbPrinterInfo> {
        val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return emptyList()
        return manager.deviceList.values
            .map { dev ->
                val label = listOfNotNull(
                    dev.manufacturerName?.takeIf { it.isNotBlank() },
                    dev.productName?.takeIf { it.isNotBlank() }
                ).joinToString(" ").ifBlank {
                    "USB Thermal (${dev.vendorId}:${dev.productId})"
                }
                UsbPrinterInfo(
                    deviceName = dev.deviceName,
                    displayName = label,
                    vendorId = dev.vendorId,
                    productId = dev.productId,
                    hasPermission = manager.hasPermission(dev)
                )
            }
            .sortedBy { it.displayName.lowercase() }
    }

    fun requestUsbPermission(context: Context, deviceName: String): Boolean {
        val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return false
        val device = manager.deviceList[deviceName] ?: return false
        if (manager.hasPermission(device)) return true
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val intent = Intent(ACTION_USB_PERMISSION).setPackage(context.packageName)
        val pendingIntent = PendingIntent.getBroadcast(context, 0, intent, flags)
        manager.requestPermission(device, pendingIntent)
        return false
    }

    suspend fun printCustomerReceipt(
        context: Context,
        tx: TransactionEntity,
        settings: StoreSettingsEntity,
        config: PrinterConfig
    ): Result<String> {
        val effectiveSettings = settings.copy(paperWidthMm = config.paperWidthMm)
        val text = Formatters.formatThermalReceipt(tx, effectiveSettings)
        val resolvedConfig = if (config.connectionType == PrinterConnectionType.BLUETOOTH && config.btAddress.isBlank() && settings.printerAddress.isNotBlank()) {
            config.copy(btAddress = settings.printerAddress, name = settings.printerName)
        } else config
        return send(context, resolvedConfig, text, isKitchen = false)
    }

    suspend fun printKitchenTicket(
        context: Context,
        ticket: KitchenTicket,
        settings: StoreSettingsEntity,
        config: PrinterConfig
    ): Result<String> {
        val text = Formatters.formatKitchenTicket(ticket, settings, config.paperWidthMm)
        val resolvedConfig = if (config.connectionType == PrinterConnectionType.BLUETOOTH && config.btAddress.isBlank() && settings.printerAddress.isNotBlank()) {
            config.copy(btAddress = settings.printerAddress, name = settings.printerName)
        } else config
        return send(context, resolvedConfig, text, isKitchen = true)
    }

    suspend fun printPreBill(
        context: Context,
        bill: OpenBill,
        settings: StoreSettingsEntity,
        config: PrinterConfig
    ): Result<String> {
        val text = Formatters.formatOpenBillPreBill(bill, settings, config.paperWidthMm)
        return send(context, config, text, isKitchen = false)
    }

    suspend fun printTestPage(
        context: Context,
        settings: StoreSettingsEntity,
        config: PrinterConfig,
        roleLabel: String
    ): Result<String> {
        val cols = if (config.paperWidthMm >= 80) 48 else 32
        val eq = "=".repeat(cols)
        val sep = "-".repeat(cols)
        val sample = buildString {
            appendLine(eq)
            appendLine("TEST PRINT ${roleLabel.uppercase()}")
            appendLine(settings.storeName)
            appendLine(sep)
            appendLine("Koneksi : ${config.connectionType.label}")
            appendLine("Target  : ${config.summaryLabel}")
            appendLine("Kertas  : ${config.paperWidthMm}mm ($cols kolom)")
            appendLine("Status  : KONEKSI BERHASIL")
            appendLine(eq)
            appendLine(if (roleLabel.contains("Dapur", ignoreCase = true)) "Siap menerima tiket dapur!" else settings.receiptFooter)
        }
        return send(context, config, sample, isKitchen = roleLabel.contains("Dapur", ignoreCase = true))
    }

    private suspend fun send(
        context: Context,
        config: PrinterConfig,
        content: String,
        isKitchen: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        val payload = buildEscPosPayload(content, config.paperWidthMm, emphasizeHeader = isKitchen)
        when (config.connectionType) {
            PrinterConnectionType.BLUETOOTH -> sendBluetooth(context, config.btAddress, payload, config.paperWidthMm, isKitchen)
            PrinterConnectionType.LAN -> sendLanTcp(config.lanHost, config.lanPort, payload, config.paperWidthMm, isKitchen)
            PrinterConnectionType.USB -> sendUsbOtg(context, config.usbDeviceName, payload, config.paperWidthMm, isKitchen)
        }
    }

    private fun buildEscPosPayload(
        content: String,
        paperWidthMm: Int,
        emphasizeHeader: Boolean
    ): ByteArray {
        val out = ByteArrayOutputStream()
        // ESC @ initialize
        out.write(byteArrayOf(0x1B, 0x40))
        // Font A
        out.write(byteArrayOf(0x1B, 0x4D, 0x00))
        // Normal line spacing
        out.write(byteArrayOf(0x1B, 0x32))
        if (emphasizeHeader) {
            // Optional gentle beep command supported by many kitchen printers (ESC B n t)
            out.write(byteArrayOf(0x1B, 0x42, 0x02, 0x02))
        }
        out.write(content.toByteArray(Charset.forName("UTF-8")))
        out.write(byteArrayOf(0x0A, 0x0A, 0x0A, 0x0A))
        if (paperWidthMm >= 80 || emphasizeHeader) {
            // Partial cut for 80mm / kitchen printers with cutter
            out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        }
        return out.toByteArray()
    }

    @Suppress("MissingPermission")
    private fun sendBluetooth(
        context: Context,
        address: String,
        payload: ByteArray,
        paperWidthMm: Int,
        isKitchen: Boolean
    ): Result<String> {
        if (address.isBlank()) {
            return Result.failure(IllegalStateException("Pilih printer Bluetooth terlebih dahulu di Pengaturan Printer."))
        }
        if (!EscPosPrinter.hasBluetoothPermission(context)) {
            return Result.failure(SecurityException("Izin Bluetooth CONNECT belum diberikan."))
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter
            ?: return Result.failure(IllegalStateException("Bluetooth tidak tersedia pada perangkat ini."))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Aktifkan Bluetooth terlebih dahulu."))
        }
        var socket: BluetoothSocket? = null
        return try {
            val device = adapter.getRemoteDevice(address)
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            try { adapter.cancelDiscovery() } catch (_: Exception) {}
            socket.connect()
            socket.outputStream.apply {
                write(payload)
                flush()
            }
            val label = if (isKitchen) "Tiket dapur" else "Struk"
            Result.success("$label berhasil dicetak via Bluetooth (${paperWidthMm}mm)")
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal cetak Bluetooth: ${e.localizedMessage ?: "periksa koneksi"}"))
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    private fun sendLanTcp(
        rawHost: String,
        port: Int,
        payload: ByteArray,
        paperWidthMm: Int,
        isKitchen: Boolean
    ): Result<String> {
        val host = rawHost.trim()
        if (host.isBlank()) {
            return Result.failure(IllegalStateException("Alamat IP printer LAN / WiFi belum diisi."))
        }
        if (port !in 1..65535) {
            return Result.failure(IllegalStateException("Port printer LAN harus antara 1 - 65535 (standar 9100)."))
        }
        var socket: Socket? = null
        return try {
            socket = Socket()
            socket.connect(InetSocketAddress(host, port), LAN_TIMEOUT_MS)
            socket.soTimeout = LAN_TIMEOUT_MS
            socket.getOutputStream().apply {
                write(payload)
                flush()
            }
            val label = if (isKitchen) "Tiket dapur" else "Struk"
            Result.success("$label berhasil dikirim ke LAN $host:$port (${paperWidthMm}mm)")
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Gagal konek ke printer LAN $host:$port (${e.localizedMessage ?: "timeout"}). Pastikan 1 jaringan WiFi.")
            )
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    private fun sendUsbOtg(
        context: Context,
        deviceName: String,
        payload: ByteArray,
        paperWidthMm: Int,
        isKitchen: Boolean
    ): Result<String> {
        if (deviceName.isBlank()) {
            return Result.failure(IllegalStateException("Pilih perangkat printer USB OTG terlebih dahulu di Pengaturan Printer."))
        }
        val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
            ?: return Result.failure(IllegalStateException("Perangkat tidak mendukung USB Host / OTG."))
        val device: UsbDevice = manager.deviceList[deviceName]
            ?: return Result.failure(IllegalStateException("Printer USB tidak terdeteksi. Periksa kabel OTG."))
        if (!manager.hasPermission(device)) {
            requestUsbPermission(context, deviceName)
            return Result.failure(IllegalStateException("Izin USB diminta. Setujui dialog izin lalu coba cetak lagi."))
        }

        // Locate bulk OUT endpoint (prefer printer class interface)
        var targetInterface: UsbInterface? = null
        var targetEndpoint: UsbEndpoint? = null
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            for (j in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(j)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK && ep.direction == UsbConstants.USB_DIR_OUT) {
                    if (intf.interfaceClass == UsbConstants.USB_CLASS_PRINTER || targetEndpoint == null) {
                        targetInterface = intf
                        targetEndpoint = ep
                    }
                }
            }
        }
        if (targetInterface == null || targetEndpoint == null) {
            return Result.failure(IllegalStateException("Endpoint cetak bulk OUT tidak ditemukan pada perangkat USB ini."))
        }

        val connection = manager.openDevice(device)
            ?: return Result.failure(IllegalStateException("Gagal membuka koneksi USB printer."))
        return try {
            if (!connection.claimInterface(targetInterface, true)) {
                return Result.failure(IllegalStateException("Gagal mengklaim antarmuka printer USB."))
            }
            var offset = 0
            val chunkSize = 16384
            while (offset < payload.size) {
                val len = minOf(chunkSize, payload.size - offset)
                val chunk = payload.copyOfRange(offset, offset + len)
                val transferred = connection.bulkTransfer(targetEndpoint, chunk, chunk.size, USB_TIMEOUT_MS)
                if (transferred < 0) {
                    return Result.failure(IllegalStateException("Transfer data USB gagal di tengah pencetakan."))
                }
                offset += len
            }
            val label = if (isKitchen) "Tiket dapur" else "Struk"
            Result.success("$label berhasil dicetak via USB OTG (${paperWidthMm}mm)")
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Gagal cetak USB: ${e.localizedMessage ?: "periksa kabel OTG"}"))
        } finally {
            try { connection.releaseInterface(targetInterface) } catch (_: Exception) {}
            try { connection.close() } catch (_: Exception) {}
        }
    }
}
