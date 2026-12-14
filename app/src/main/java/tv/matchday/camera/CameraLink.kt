package tv.matchday.camera

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Status + remote zoom link to broadcast-control (Matchday Control Center).
 *
 * While streaming over SRT the app POSTs battery, charging, temperature, thermal status and
 * zoom to http://<laptop>:5000/api/camera-report/<cam>. Long poll: the server holds the
 * request up to ~28 s and answers at once when the operator presses a zoom button or the
 * camera's tally changes (live / selected / secondary / returning / ""), so there is about
 * one request every 30 s while nothing happens.
 */
class CameraLink(
    private val ctx: Context,
    private val host: String,
    private val camera: String,
    private val cameraPassword: String,
    /** Runs on the main thread: zoom, zoom range, mode, remote zoom allowed. */
    private val snapshot: () -> Snapshot,
    /** Runs on the main thread when the operator asked for a zoom. */
    private val onZoom: (Float) -> Unit,
    /** One dashboard reply on the main thread. Null tally means contact is unconfirmed. */
    private val onDashboard: (String?, RemoteConfig?) -> Unit,
    private val onAction: (String) -> String?,
    /** Runs on the main thread once the server has taken settings changed in the app. */
    private val onSettingsDelivered: (String) -> Unit = {},
) {
    /** settings: JSON of mode/resolution/bitrate/latency changed in the app, or null (nothing new). */
    data class Snapshot(val zoom: Float?, val zoomMin: Float?, val zoomMax: Float?, val mode: String, val remoteZoom: Boolean,
                        val settings: String? = null, val control: ControlState? = null, val mountId: String? = null)

    data class ControlState(val stream: String, val gimbal: String, val tracking: Boolean, val gimbalError: String?)

    private val installationId = installationId(ctx)
    private val session = java.util.UUID.randomUUID().toString()
    // Both fields are written and reported on the main thread.
    private var lastAction = ""
    private var actionError: String? = null

    private val main = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    private var thread: Thread? = null
    @Volatile private var connection: HttpURLConnection? = null
    private var knownSeq: Int? = null   // null until the first answer: old requests are not applied
    private var knownTally: String? = null
    private var knownConfigKey: String? = null
    private var legacyStandby = false

    @Volatile var lastError: String? = null
        private set

    fun start() {
        if (thread != null) return  // each target gets its own single-use link
        running = true
        thread = Thread({ loop() }, "camera-link").also { it.isDaemon = true; it.start() }
    }

    fun stop() {
        running = false
        thread?.interrupt()
        // Closing an Android socket can block. Invalidate callbacks immediately and
        // perform the network teardown off the activity thread.
        connection?.let { conn -> Thread({ conn.disconnect() }, "camera-link-close").start() }
    }

    private fun loop() {
        while (running) {
            try {
                val body = report()
                val sentAt = android.os.SystemClock.elapsedRealtime()
                val answer = post(body)
                lastError = null
                // Older dashboards only supported active streams. Preserve that behavior
                // during a rolling upgrade, including the first config after Start.
                val idleOnOldServer = body.optString("stream") == "stopped" && !answer.optBoolean("supports_actions")
                val delivered = body.optJSONObject("settings")?.toString()
                val seq = answer.optInt("zoom_seq", 0)
                val zoom = if (knownSeq != null && seq != knownSeq && !answer.isNull("zoom"))
                    answer.optDouble("zoom").toFloat() else null
                knownSeq = seq
                val key = answer.optString("config_key", "")
                val config = if (!idleOnOldServer && key.isNotEmpty() && (key != knownConfigKey || legacyStandby))
                    answer.optJSONObject("config")?.let(RemoteConfig::parse) else null
                if (config != null || idleOnOldServer) knownConfigKey = key
                val tally = answer.optString("tally").takeIf { answer.has("tally") && !answer.isNull("tally") }
                val changed = tally != knownTally || config != null || (legacyStandby && !idleOnOldServer)
                legacyStandby = idleOnOldServer
                knownTally = tally
                main.post {
                    if (!running) return@post
                    // A long poll can complete after the operator switches mounts.
                    if (body.optString("mount_id") != snapshot().mountId.orEmpty()) return@post
                    delivered?.let(onSettingsDelivered)
                    if (zoom != null && !idleOnOldServer) onZoom(zoom)
                    if (changed && !idleOnOldServer) onDashboard(tally, config)
                    val action = answer.optJSONObject("action")
                    val id = action?.optString("id").orEmpty()
                    if (running && id.isNotEmpty() && id != lastAction) {
                        lastAction = id
                        val age = android.os.SystemClock.elapsedRealtime() - sentAt
                        actionError = if (age >= action!!.optLong("valid_ms", 0)) "Command expired before delivery"
                        else try {
                            onAction(action.optString("name"))
                        } catch (e: Exception) {
                            Log.w(TAG, "Dashboard command failed", e)
                            "Phone could not execute the command"
                        }
                    }
                }
            } catch (e: InterruptedException) {
                return
            } catch (e: Exception) {
                if (!running) return
                lastError = e.message ?: e.javaClass.simpleName
                Log.w(TAG, "report to $host failed: $lastError")
                // No contact: the tally is unknown, do not keep showing ON AIR.
                if (knownTally != null) {
                    knownTally = null
                    main.post { if (running) onDashboard(null, null) }
                }
                try { Thread.sleep(RETRY_MS) } catch (ie: InterruptedException) { return }
            }
        }
    }

    private fun post(body: JSONObject): JSONObject {
        val h = if (host.contains(':') && !host.startsWith("[")) "[$host]" else host
        val conn = URL("http://$h:$PORT/api/camera-report/$camera").openConnection() as HttpURLConnection
        connection = conn
        try {
            if (!running) throw InterruptedException()
            conn.requestMethod = "POST"
            conn.connectTimeout = 5000
            conn.readTimeout = 40_000          // server holds up to ~28 s
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            if (cameraPassword.isNotEmpty()) conn.setRequestProperty("X-Camera-Password", cameraPassword)
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IllegalStateException("HTTP $code ${text.take(120)}")
            return JSONObject(text)
        } finally {
            connection = null
            conn.disconnect()
        }
    }

    private fun report(): JSONObject {
        val o = JSONObject()
        // Battery level, charging and temperature from the sticky battery broadcast.
        val battery = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (battery != null) {
            val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0 && scale > 0) o.put("battery", level * 100.0 / scale)
            val status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            o.put("charging", status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL)
            val temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            if (temp != Int.MIN_VALUE) o.put("temp_c", temp / 10.0)
        }
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (Build.VERSION.SDK_INT >= 29) o.put("thermal", THERMAL.getOrElse(pm.currentThermalStatus) { "none" })
        if (Build.VERSION.SDK_INT >= 30) {
            val headroom = pm.getThermalHeadroom(10)
            if (headroom.isFinite() && headroom in 0f..10f) o.put("headroom", headroom.toDouble())
        }
        // Camera values live on the main thread.
        var snap: Snapshot? = null
        val latch = CountDownLatch(1)
        main.post {
            try {
                if (running) {
                    snap = snapshot()
                    snap?.control?.let {
                        o.put("control_session", session).put("stream", it.stream)
                            .put("gimbal", it.gimbal).put("tracking", it.tracking).put("gimbal_error", it.gimbalError)
                        o.put("action_ack", lastAction).put("action_error", actionError)
                    }
                }
            } finally { latch.countDown() }
        }
        if (!latch.await(2, TimeUnit.SECONDS)) throw IllegalStateException("Camera state unavailable")
        snap?.let { s ->
            s.zoom?.let { o.put("zoom", it.toDouble()) }
            s.zoomMin?.let { o.put("zoom_min", it.toDouble()) }
            s.zoomMax?.let { o.put("zoom_max", it.toDouble()) }
            o.put("mode", s.mode)
            s.mountId?.let { o.put("mount_id", it) }
            o.put("remote_zoom", s.remoteZoom)
            s.settings?.let { o.put("settings", JSONObject(it)) }
        }
        o.put("installation_id", installationId)
        o.put("app", "matchday-camera " + appVersion())
        // Long poll only once we know the current request number (first call answers at once).
        knownSeq?.let { o.put("wait", !legacyStandby || o.optString("stream") == "stopped"); o.put("zoom_seq", it) }
        knownTally?.let { o.put("tally", it) }
        knownConfigKey?.let { o.put("config_key", it) }
        return o
    }

    private fun appVersion(): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
    } catch (e: Exception) { "?" }

    companion object {
        fun installationId(ctx: Context): String = ctx.getSharedPreferences("camera_identity", Context.MODE_PRIVATE).run {
            getString("installation", null) ?: java.util.UUID.randomUUID().toString().also {
                edit().putString("installation", it).apply()
            }
        }
        const val TAG = "CameraLink"
        const val PORT = 5000
        const val RETRY_MS = 10_000L
        private val THERMAL = listOf("none", "light", "moderate", "severe", "critical", "emergency", "shutdown")
    }
}

/** Camera settings the dashboard (Cams tab) asks of this phone. */
data class RemoteConfig(val mode: CamMode, val width: Int, val height: Int, val kbps: Int, val fps: Int, val latencyMs: Int) {
    companion object {
        fun parse(o: JSONObject): RemoteConfig? = try {
            RemoteConfig(
                mode = CamMode.byKey(o.getString("mode")),
                width = o.getInt("width"), height = o.getInt("height"),
                kbps = o.getInt("kbps"), fps = o.optInt("fps", Picture.DEFAULT_FPS),
                latencyMs = o.getInt("latency_ms"),
            ).takeIf { it.width > 0 && it.height > 0 && it.kbps > 0 }
        } catch (e: Exception) {
            Log.w(CameraLink.TAG, "bad config $o", e)
            null
        }
    }
}

/** Only these server states explicitly confirm that the camera can be interrupted. */
internal fun dashboardRestartAllowed(tally: String?) = tally == "" || tally == "selected"
