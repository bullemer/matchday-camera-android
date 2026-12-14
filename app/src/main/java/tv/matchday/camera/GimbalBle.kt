package tv.matchday.camera

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.bluetooth.BluetoothStatusCodes
import java.util.UUID

/**
 * Minimal BLE client for the XbotGo Chameleon. All permission checks happen in MainActivity
 * before any method here is called.
 */
@SuppressLint("MissingPermission")
class GimbalBle(private val ctx: Context, private val listener: Listener) {

    interface Listener {
        fun onState(state: State, detail: String = "")
        fun onPacket(p: Protocol.Packet)
    }

    enum class State { IDLE, SCANNING, CONNECTING, READY, DISCONNECTED }

    companion object {
        val SERVICE: UUID = UUID.fromString("0000ae30-0000-1000-8000-00805f9b34fb")
        val WRITE: UUID = UUID.fromString("0000ae01-0000-1000-8000-00805f9b34fb")
        val NOTIFY: UUID = UUID.fromString("0000ae02-0000-1000-8000-00805f9b34fb")
        val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        const val NAME_PREFIX = "XbotGo"
        const val SCAN_TIMEOUT_MS = 15_000L
        /** After the first Chameleon is seen: time for a second one to show up before choosing. */
        const val CHOOSE_AFTER_MS = 3_000L
    }

    private val main = Handler(Looper.getMainLooper())
    private val adapter = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private var gatt: BluetoothGatt? = null
    private var writeChar: BluetoothGattCharacteristic? = null
    private var writes = GimbalWrites()
    private var reconnectAfterClose = false
    private val retryWrite = Runnable { pump() }
    private val parser = Protocol.Parser()
    private val identity = ctx.getSharedPreferences("camera_identity", Context.MODE_PRIVATE)
    val mountId: String? get() = identity.getString("chameleon", null)
    private var chooser: android.app.AlertDialog? = null
    private val candidates = linkedMapOf<String, Pair<String, BluetoothDevice>>()
    private var choices: android.widget.ArrayAdapter<String>? = null
    private var scanning = false

    fun forgetMount(): Boolean {
        if (scanning || gatt != null || writes.closing) return false
        identity.edit().remove("chameleon").apply()
        return true
    }

    /** No gimbal showed up in time. Not while the operator is still choosing one. */
    private val scanTimeout = Runnable {
        // A Chameleon seen at the last moment is about to be taken or offered: leave that to decide.
        if (scanning && chooser == null && (mountId != null || candidates.isEmpty())) {
            stopScan()
            listener.onState(State.DISCONNECTED, "gimbal not found (is the XbotGo app closed?)" +
                if (mountId != null) " · hold Connect to forget the saved mount" else "")
        }
    }

    /**
     * No mount remembered yet: a moment after the first Chameleon was seen, take it when it is
     * the only one (also when the Control Center asked for the connection and nobody holds the
     * phone); ask only when there are several.
     */
    private val decide = Runnable {
        if (!scanning || mountId != null || chooser != null) return@Runnable
        val only = candidates.entries.singleOrNull()
        if (only != null) {
            identity.edit().putString("chameleon", only.key).apply()
            select(only.value.first, only.value.second)
        } else if (candidates.size > 1) chooseMount()
    }

    private fun chooseMount() {
        if ((ctx as? android.app.Activity)?.let { it.isFinishing || it.isDestroyed } == true) {
            cancelChoice()
            return
        }
        val list = android.widget.ArrayAdapter<String>(ctx, android.R.layout.simple_list_item_1)
        candidates.forEach { (id, entry) -> list.add("${entry.first} · ${id.take(8)}") }
        choices = list
        chooser = android.app.AlertDialog.Builder(ctx)
            .setTitle("Several Chameleons found · choose one")
            .setAdapter(list) { _, index ->
                if (scanning) {
                    val entry = candidates.entries.elementAt(index)
                    val (name, device) = entry.value
                    identity.edit().putString("chameleon", entry.key).apply()
                    select(name, device)
                }
            }
            .setNegativeButton("Cancel") { _, _ -> cancelChoice() }
            .setOnCancelListener { cancelChoice() }
            .show()
    }

    private fun cancelChoice() {
        stopScan()
        listener.onState(State.DISCONNECTED, "selection cancelled")
    }

    private fun select(name: String, device: BluetoothDevice) {
        stopScan()
        deviceName = name
        connectTo(device)
    }

    var deviceName: String = ""
        private set

    val isReady get() = writeChar != null && !writes.closing

    fun connect() {
        if (adapter == null || !adapter.isEnabled) {
            listener.onState(State.DISCONNECTED, "Bluetooth is off")
            return
        }
        if (writes.closing) {
            reconnectAfterClose = true
            return
        }
        closeNow()
        listener.onState(State.SCANNING, "searching $NAME_PREFIX…")
        scanning = true
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        adapter.bluetoothLeScanner?.startScan(null, settings, scanCb)
        main.removeCallbacks(scanTimeout)   // one from an earlier, cancelled search must not end this one
        main.postDelayed(scanTimeout, SCAN_TIMEOUT_MS)
    }

    private fun stopScan() {
        if (scanning) {
            scanning = false
            main.removeCallbacks(scanTimeout)
            main.removeCallbacks(decide)
            chooser?.dismiss()
            chooser = null
            candidates.clear()
            choices = null
            adapter?.bluetoothLeScanner?.stopScan(scanCb)
        }
    }

    private val scanCb = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val name = result.scanRecord?.deviceName ?: result.device.name ?: return
            if (!name.startsWith(NAME_PREFIX) || !scanning) return
            val id = MountIdentity.id(result.device.address)
            val bound = mountId
            if (bound != null) {
                if (MountIdentity.matches(bound, id)) select(name, result.device)
                return
            }
            if (id !in candidates) {
                if (candidates.isEmpty()) main.postDelayed(decide, CHOOSE_AFTER_MS)
                candidates[id] = name to result.device
                choices?.add("$name · ${id.take(8)}")
            }
        }

        override fun onScanFailed(errorCode: Int) {
            stopScan()
            listener.onState(State.DISCONNECTED, "scan failed ($errorCode)")
        }
    }

    private fun connectTo(device: BluetoothDevice) {
        listener.onState(State.CONNECTING, deviceName)
        gatt = device.connectGatt(ctx, false, gattCb, BluetoothDevice.TRANSPORT_LE)
    }

    fun disconnect() {
        reconnectAfterClose = false
        if (writes.closing) return
        if (writeChar == null) {
            closeNow()
            return
        }
        writes.stopAfterCurrent()
        main.postDelayed({ finishDisconnect() }, 1200)
        pump()
    }

    private fun finishDisconnect() {
        val reconnect = reconnectAfterClose
        closeNow()
        if (reconnect) connect()
    }

    private fun closeNow() {
        stopScan()
        main.removeCallbacksAndMessages(null)
        writes = GimbalWrites()
        retryPending = false
        writeChar = null
        gatt?.let { it.disconnect(); it.close() }
        gatt = null
        reconnectAfterClose = false
    }

    /** Called by the activity and its main-thread handlers. */
    fun send(frame: ByteArray) {
        if (!isReady) return
        writes.add(frame)
        if (!retryPending) pump()
    }

    private var retryPending = false

    private fun pump() {
        val g = gatt ?: return
        val c = writeChar ?: return
        retryPending = false
        when (writes.pump { frame ->
            if (Build.VERSION.SDK_INT >= 33) {
                when (g.writeCharacteristic(c, frame, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)) {
                    BluetoothStatusCodes.SUCCESS -> GimbalWrites.Result.ACCEPTED
                    BluetoothStatusCodes.ERROR_GATT_WRITE_REQUEST_BUSY -> GimbalWrites.Result.BUSY
                    else -> GimbalWrites.Result.FAILED
                }
            } else {
                @Suppress("DEPRECATION")
                c.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                @Suppress("DEPRECATION")
                c.value = frame
                @Suppress("DEPRECATION")
                if (g.writeCharacteristic(c)) GimbalWrites.Result.ACCEPTED else GimbalWrites.Result.BUSY
            }
        }) {
            GimbalWrites.Action.WAIT -> Unit
            GimbalWrites.Action.CLOSE -> finishDisconnect()
            GimbalWrites.Action.RETRY -> {
                retryPending = true
                main.removeCallbacks(retryWrite)
                main.postDelayed(retryWrite, 30)
            }
            GimbalWrites.Action.FAILED -> writeFailed()
        }
    }

    private fun writeFailed() {
        listener.onState(State.DISCONNECTED, "Bluetooth write failed")
        finishDisconnect()
    }

    private val gattCb = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            main.post {
                if (g !== gatt) return@post
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    g.requestMtu(247)
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    listener.onState(State.DISCONNECTED, "disconnected (status $status)")
                    finishDisconnect()
                }
            }
        }

        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
            main.post { if (g === gatt) g.discoverServices() }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            main.post {
                if (g !== gatt) return@post
                val svc = g.getService(SERVICE)
                val w = svc?.getCharacteristic(WRITE)
                val n = svc?.getCharacteristic(NOTIFY)
                if (w == null || n == null) {
                    listener.onState(State.DISCONNECTED, "AE30 service not found — not a Chameleon?")
                    disconnect()
                    return@post
                }
                pendingWrite = w
                g.setCharacteristicNotification(n, true)
                val d = n.getDescriptor(CCCD)
                if (d != null) {
                    if (Build.VERSION.SDK_INT >= 33) {
                        g.writeDescriptor(d, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        d.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        g.writeDescriptor(d)
                    }
                } else {
                    becomeReady(w)
                }
            }
        }

        private var pendingWrite: BluetoothGattCharacteristic? = null

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            main.post { if (g === gatt) pendingWrite?.let { becomeReady(it) } }
        }

        private fun becomeReady(w: BluetoothGattCharacteristic) {
            writeChar = w
            listener.onState(State.READY, deviceName)
        }

        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            main.post {
                if (g !== gatt) return@post
                if (writes.completed(status == BluetoothGatt.GATT_SUCCESS) == GimbalWrites.Action.FAILED) writeFailed()
                else pump()
            }
        }

        @Deprecated("pre-33 callback")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            handle(g, c.value ?: return)
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
            handle(g, value)
        }

        private fun handle(g: BluetoothGatt, value: ByteArray) {
            val copy = value.copyOf()
            main.post { if (g === gatt && isReady) parser.feed(copy).forEach { listener.onPacket(it) } }
        }
    }
}
