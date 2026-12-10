package com.example.ftdi

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class FtdiDeviceDescriptor(
    val device: UsbDevice,
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val chipName: String,
    val manufacturerName: String,
    val productName: String,
    val serialNumber: String?,
    val hasPermission: Boolean
)

enum class FtdiConnectionState {
    DISCONNECTED,
    PERMISSION_REQUIRED,
    CONNECTING,
    CONNECTED
}

/**
 * Native Android UsbHost FTDI USB-to-Serial Driver.
 * Supports FT232R (0x6001), FT2232 (0x6010), FT4232 (0x6011), FT232H (0x6014), FT230X/FT231X (0x6015).
 * Includes K-Line specific controls: custom baud rates (10400, 15625), 1-2ms latency timer,
 * DTR/RTS modem lines, and timed Break / 5-Baud init signaling.
 */
class FtdiUsbDriver(private val context: Context) {

    companion object {
        const val ACTION_USB_PERMISSION = "com.aistudio.ydtscanner.USB_PERMISSION"
        const val FTDI_VENDOR_ID = 0x0403

        private val SUPPORTED_PIDS = mapOf(
            0x6001 to "FT232R / FT232BM",
            0x6010 to "FT2232C / FT2232H",
            0x6011 to "FT4232H",
            0x6014 to "FT232H",
            0x6015 to "FT230X / FT231X"
        )

        // FTDI SIO Control Request codes
        private const val SIO_RESET_REQUEST = 0x00
        private const val SIO_MODEM_CTRL_REQUEST = 0x01
        private const val SIO_SET_FLOW_CTRL_REQUEST = 0x02
        private const val SIO_SET_BAUD_RATE_REQUEST = 0x03
        private const val SIO_SET_DATA_REQUEST = 0x04
        private const val SIO_SET_LATENCY_TIMER_REQUEST = 0x09

        private const val SIO_RESET_SIO = 0x0000
        private const val SIO_RESET_PURGE_RX = 0x0001
        private const val SIO_RESET_PURGE_TX = 0x0002

        private const val USB_TYPE_VENDOR_OUT =
            UsbConstants.USB_TYPE_VENDOR or UsbConstants.USB_DIR_OUT

        private const val MODEM_CTRL_DTR_ENABLE = 0x0101
        private const val MODEM_CTRL_DTR_DISABLE = 0x0100
        private const val MODEM_CTRL_RTS_ENABLE = 0x0202
        private const val MODEM_CTRL_RTS_DISABLE = 0x0200
    }

    private val usbManager: UsbManager =
        context.getSystemService(Context.USB_SERVICE) as UsbManager

    private var connection: UsbDeviceConnection? = null
    private var usbInterface: UsbInterface? = null
    private var readEndpoint: UsbEndpoint? = null
    private var writeEndpoint: UsbEndpoint? = null
    private var activeDevice: UsbDevice? = null

    private val _detectedDevices = MutableStateFlow<List<FtdiDeviceDescriptor>>(emptyList())
    val detectedDevices: StateFlow<List<FtdiDeviceDescriptor>> = _detectedDevices.asStateFlow()

    private val _connectionState = MutableStateFlow(FtdiConnectionState.DISCONNECTED)
    val connectionState: StateFlow<FtdiConnectionState> = _connectionState.asStateFlow()

    private val _connectedChipLabel = MutableStateFlow<String?>(null)
    val connectedChipLabel: StateFlow<String?> = _connectedChipLabel.asStateFlow()

    private val _dtrEnabled = MutableStateFlow(true)
    val dtrEnabled: StateFlow<Boolean> = _dtrEnabled.asStateFlow()

    private val _rtsEnabled = MutableStateFlow(false)
    val rtsEnabled: StateFlow<Boolean> = _rtsEnabled.asStateFlow()

    private var currentBaudRate: Int = 10400
    private var receiverRegistered = false

    private var onPermissionResultCallback: ((UsbDevice, Boolean) -> Unit)? = null

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_PERMISSION -> {
                    val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    refreshDevices()
                    if (device != null) {
                        onPermissionResultCallback?.invoke(device, granted)
                    }
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    refreshDevices()
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    if (device != null && device.deviceName == activeDevice?.deviceName) {
                        close()
                    }
                    refreshDevices()
                }
            }
        }
    }

    fun registerReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(usbReceiver, filter)
        }
        receiverRegistered = true
        refreshDevices()
    }

    fun unregisterReceiver() {
        if (!receiverRegistered) return
        try {
            context.unregisterReceiver(usbReceiver)
        } catch (_: IllegalArgumentException) {
        }
        receiverRegistered = false
    }

    fun refreshDevices(): List<FtdiDeviceDescriptor> {
        val list = usbManager.deviceList.values
            .filter { it.vendorId == FTDI_VENDOR_ID }
            .map { dev ->
                val chipName = SUPPORTED_PIDS[dev.productId]
                    ?: "FTDI Compatible (0x${dev.productId.toString(16).uppercase()})"
                FtdiDeviceDescriptor(
                    device = dev,
                    deviceName = dev.deviceName,
                    vendorId = dev.vendorId,
                    productId = dev.productId,
                    chipName = chipName,
                    manufacturerName = dev.manufacturerName ?: "FTDI",
                    productName = dev.productName ?: chipName,
                    serialNumber = runCatching { dev.serialNumber }.getOrNull(),
                    hasPermission = usbManager.hasPermission(dev)
                )
            }
        _detectedDevices.value = list
        return list
    }

    fun requestPermission(device: UsbDevice, onResult: (UsbDevice, Boolean) -> Unit) {
        if (usbManager.hasPermission(device)) {
            onResult(device, true)
            return
        }
        _connectionState.value = FtdiConnectionState.PERMISSION_REQUIRED
        onPermissionResultCallback = onResult
        val intent = Intent(ACTION_USB_PERMISSION).apply {
            setPackage(context.packageName)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getBroadcast(context, 0, intent, flags)
        usbManager.requestPermission(device, pendingIntent)
    }

    suspend fun open(device: UsbDevice, baudRate: Int = 10400): Result<String> = withContext(Dispatchers.IO) {
        try {
            close()
            _connectionState.value = FtdiConnectionState.CONNECTING

            if (!usbManager.hasPermission(device)) {
                _connectionState.value = FtdiConnectionState.PERMISSION_REQUIRED
                return@withContext Result.failure(IllegalStateException("USB permission not granted"))
            }

            if (device.interfaceCount <= 0) {
                _connectionState.value = FtdiConnectionState.DISCONNECTED
                return@withContext Result.failure(IllegalStateException("No USB interfaces available"))
            }

            val iface = device.getInterface(0)
            var inEp: UsbEndpoint? = null
            var outEp: UsbEndpoint? = null

            for (i in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(i)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.direction == UsbConstants.USB_DIR_IN) inEp = ep
                    else if (ep.direction == UsbConstants.USB_DIR_OUT) outEp = ep
                }
            }

            if (inEp == null || outEp == null) {
                _connectionState.value = FtdiConnectionState.DISCONNECTED
                return@withContext Result.failure(IllegalStateException("Bulk endpoints not found"))
            }

            val conn = usbManager.openDevice(device)
                ?: run {
                    _connectionState.value = FtdiConnectionState.DISCONNECTED
                    return@withContext Result.failure(IllegalStateException("Failed to open USB device"))
                }

            if (!conn.claimInterface(iface, true)) {
                conn.close()
                _connectionState.value = FtdiConnectionState.DISCONNECTED
                return@withContext Result.failure(IllegalStateException("Failed to claim USB interface"))
            }

            connection = conn
            usbInterface = iface
            readEndpoint = inEp
            writeEndpoint = outEp
            activeDevice = device

            // Reset FTDI SIO, disable flow control, set 2ms latency, set 8N1 & baudrate
            controlTransfer(SIO_RESET_REQUEST, SIO_RESET_SIO, 0)
            controlTransfer(SIO_SET_FLOW_CTRL_REQUEST, 0, 0)
            controlTransfer(SIO_SET_LATENCY_TIMER_REQUEST, 2, 0)
            setDataFormat(breakOn = false)
            setBaudRate(baudRate)
            setDtrRts(dtr = true, rts = false)
            purgeBuffers()

            val chipLabel = SUPPORTED_PIDS[device.productId] ?: "FTDI Serial"
            _connectedChipLabel.value = "$chipLabel (${device.deviceName})"
            _connectionState.value = FtdiConnectionState.CONNECTED
            Result.success(chipLabel)
        } catch (e: Exception) {
            close()
            Result.failure(e)
        }
    }

    fun setBaudRate(baudRate: Int) {
        currentBaudRate = baudRate
        val conn = connection ?: return
        // FTDI 48MHz base clock fractional divisor calculation (supports 10400, 15625, 9600, etc.)
        val baseClock = 48_000_000L
        val divisor16 = (baseClock * 2) / (16L * baudRate)
        val rounded = (divisor16 + 1) / 2
        val intPart = (rounded shr 3).toInt()
        val fracCode = when ((rounded and 0x07).toInt()) {
            0 -> 0
            1 -> 3
            2 -> 2
            3 -> 4
            4 -> 1
            5 -> 5
            6 -> 6
            7 -> 7
            else -> 0
        }
        val value = (intPart and 0x3FFF) or ((fracCode and 0x03) shl 14)
        val index = ((fracCode shr 2) and 0x01)
        conn.controlTransfer(USB_TYPE_VENDOR_OUT, SIO_SET_BAUD_RATE_REQUEST, value, index, null, 0, 500)
    }

    private fun setDataFormat(breakOn: Boolean) {
        // 8 data bits (0x08), no parity (0x00), 1 stop bit (0x00), optional BREAK (0x4000)
        val value = 0x0008 or (if (breakOn) 0x4000 else 0x0000)
        controlTransfer(SIO_SET_DATA_REQUEST, value, 0)
    }

    fun setDtrRts(dtr: Boolean, rts: Boolean) {
        _dtrEnabled.value = dtr
        _rtsEnabled.value = rts
        controlTransfer(SIO_MODEM_CTRL_REQUEST, if (dtr) MODEM_CTRL_DTR_ENABLE else MODEM_CTRL_DTR_DISABLE, 0)
        controlTransfer(SIO_MODEM_CTRL_REQUEST, if (rts) MODEM_CTRL_RTS_ENABLE else MODEM_CTRL_RTS_DISABLE, 0)
    }

    fun purgeBuffers() {
        controlTransfer(SIO_RESET_REQUEST, SIO_RESET_PURGE_RX, 0)
        controlTransfer(SIO_RESET_REQUEST, SIO_RESET_PURGE_TX, 0)
    }

    /**
     * Performs KWP2000 Fast-Init wakeup pulse (25ms K-Line LOW, 25ms HIGH) using FTDI Break signal.
     */
    suspend fun performKLineFastInit() = withContext(Dispatchers.IO) {
        if (connection == null) return@withContext
        purgeBuffers()
        setDataFormat(breakOn = true)
        delay(25L)
        setDataFormat(breakOn = false)
        delay(25L)
    }

    /**
     * Performs ISO 9141 / Yamaha 5-Baud Init (0x33 at 200ms/bit).
     */
    suspend fun performKLineFiveBaudInit(address: Int = 0x33) = withContext(Dispatchers.IO) {
        if (connection == null) return@withContext
        purgeBuffers()
        // Start bit (LOW 200ms)
        setDataFormat(breakOn = true)
        delay(200L)
        // 8 data bits LSB first
        for (bit in 0 until 8) {
            val isOne = ((address shr bit) and 0x01) == 1
            setDataFormat(breakOn = !isOne)
            delay(200L)
        }
        // Stop bit (HIGH 200ms)
        setDataFormat(breakOn = false)
        delay(200L)
    }

    suspend fun writeBytes(data: ByteArray, timeoutMs: Int = 300): Int = withContext(Dispatchers.IO) {
        val conn = connection ?: return@withContext -1
        val ep = writeEndpoint ?: return@withContext -1
        conn.bulkTransfer(ep, data, data.size, timeoutMs)
    }

    /**
     * Reads raw bytes from FTDI, automatically stripping the 2-byte FTDI status header
     * from each USB packet (every 64 bytes or maxPacketSize).
     */
    suspend fun readBytes(timeoutMs: Int = 180, maxWaitMs: Int = 250): ByteArray = withContext(Dispatchers.IO) {
        val conn = connection ?: return@withContext ByteArray(0)
        val ep = readEndpoint ?: return@withContext ByteArray(0)
        val packetSize = ep.maxPacketSize.coerceAtLeast(64)
        val rawBuf = ByteArray(packetSize * 4)
        val result = ArrayList<Byte>(128)

        val startTime = System.currentTimeMillis()
        while (System.currentTimeMillis() - startTime < maxWaitMs) {
            val readLen = conn.bulkTransfer(ep, rawBuf, rawBuf.size, timeoutMs)
            if (readLen > 2) {
                var offset = 0
                while (offset < readLen) {
                    val chunkEnd = minOf(offset + packetSize, readLen)
                    if (chunkEnd - offset > 2) {
                        for (i in (offset + 2) until chunkEnd) {
                            result.add(rawBuf[i])
                        }
                    }
                    offset += packetSize
                }
                if (result.isNotEmpty()) break
            } else if (readLen < 0) {
                break
            }
            delay(10L)
        }
        result.toByteArray()
    }

    /**
     * Sends a K-Line request frame, strips the single-wire K-Line TX echo, and returns ECU payload bytes.
     */
    suspend fun transactKLine(txFrame: ByteArray, responseTimeoutMs: Int = 220): ByteArray {
        purgeBuffers()
        val written = writeBytes(txFrame, timeoutMs = 250)
        if (written <= 0) return ByteArray(0)
        val rxAll = readBytes(timeoutMs = 140, maxWaitMs = responseTimeoutMs)
        if (rxAll.size <= txFrame.size) {
            // Either echo-only or partial
            return if (rxAll.size >= txFrame.size && rxAll.take(txFrame.size) == txFrame.toList()) {
                ByteArray(0)
            } else {
                rxAll
            }
        }
        // Strip single-wire echo prefix if present
        val hasEcho = txFrame.indices.all { rxAll[it] == txFrame[it] }
        return if (hasEcho) {
            rxAll.copyOfRange(txFrame.size, rxAll.size)
        } else {
            rxAll
        }
    }

    fun close() {
        try {
            usbInterface?.let { iface ->
                connection?.releaseInterface(iface)
            }
            connection?.close()
        } catch (_: Exception) {
        } finally {
            connection = null
            usbInterface = null
            readEndpoint = null
            writeEndpoint = null
            activeDevice = null
            _connectedChipLabel.value = null
            _connectionState.value = FtdiConnectionState.DISCONNECTED
        }
    }

    private fun controlTransfer(request: Int, value: Int, index: Int): Int {
        val conn = connection ?: return -1
        return conn.controlTransfer(USB_TYPE_VENDOR_OUT, request, value, index, null, 0, 400)
    }
}
