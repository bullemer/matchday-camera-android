package tv.matchday.camera

import android.content.Context
import android.os.Build
import android.view.View
import android.widget.TextView
import com.pedro.encoder.input.sources.video.Camera2Source

/**
 * The link to Matchday Control Center (broadcast-control) on the phone camera / Chameleon
 * screen: tally, settings from the dashboard's Cams tab and back, remote zoom and the
 * dashboard's gimbal and stream commands. Part of [MainActivity].
 */
internal class DashboardSync(private val a: MainActivity) {
    private val prefs get() = a.prefs
    private val role get() = a.role
    private val stream get() = a.stream
    private val streamer get() = a.streamer
    private val chameleon get() = a.chameleon
    private val followDashboard get() = a.followDashboard
    private fun toast(msg: String) = a.toast(msg)

    private var link: CameraLink? = null
    private var linkedTarget: StreamTarget.Srt? = null
    var tally: String? = null
        private set
    /** Dashboard settings waiting until this camera is off air (a restart would show as a hiccup). */
    private var pendingConfig: RemoteConfig? = null
    /** A dashboard config this phone could not apply (e.g. resolution not supported): not retried. */
    private var failedConfig: RemoteConfig? = null
    private lateinit var tallyFrame: View
    private lateinit var tallyBadge: TextView

    fun bind() {
        tallyFrame = a.findViewById(R.id.tallyFrame)
        tallyBadge = a.findViewById(R.id.tallyBadge)
    }

    /** "Follow the dashboard" switched off: settings waiting from it are dropped. */
    fun dropPending() { pendingConfig = null }

    private fun controlEnabled() = role == CamMode.GIMBAL && followDashboard.isChecked && a.sendTo.useSrt &&
        a.hasAll() && (streamer.wantStream || a.foreground)

    private fun linkTarget(): StreamTarget.Srt? = when {
        streamer.wantStream -> StreamTarget.parseSrt(streamer.currentTarget)
        controlEnabled() -> a.sendTo.savedModeTarget()
        else -> null
    }

    fun refreshLink(force: Boolean = false) {
        val t = linkTarget()
        if (!force && t == linkedTarget) return
        linkedTarget = t
        link?.stop()
        link = null
        pendingConfig = null
        if (tally != null) showTally(null)
        if (t == null) return
        link = CameraLink(a, t.host, t.camera, t.cameraPassword,
            snapshot = {
                val cam = (stream?.videoSource as? Camera2Source)?.takeIf { it.isRunning() }
                val range = try { cam?.getZoomRange() } catch (e: Exception) { null }
                // While gliding report where the zoom is going, not where it happens to be.
                val z = cam?.let { (a.zoom.goal ?: it.getZoom()).let { g -> if (range != null) g.coerceIn(range.lower, range.upper) else g } }
                CameraLink.Snapshot(z, range?.lower, range?.upper, role.key, a.camera.remoteZoomAllowed(), changedSettings(),
                    if (controlEnabled()) controlState() else null,
                    if (role == CamMode.GIMBAL) chameleon.gimbal.mountId else null)
            },
            onAction = { action ->
                if (controlEnabled() && linkTarget() == t) runDashboardAction(action)
                else "Dashboard control is unavailable on this phone"
            },
            onSettingsDelivered = { sent -> prefs.edit().putString("syncedSettings", sent).apply() },
            onZoom = { z -> a.camera.applyRemoteZoom(z) },
            onDashboard = { currentTally, config ->
                if (currentTally != tally) showTally(currentTally)
                if (followDashboard.isChecked) {
                    if (config != null) pendingConfig = config
                    applyPendingConfig()
                }
            }).also { it.start() }
    }

    fun stop() { link?.stop() }

    /**
     * Settings from the dashboard's Cams tab (mount -> mode, quality -> resolution + bitrate,
     * SRT latency). A bitrate change is applied on the fly; mode, resolution or latency need a
     * short stream restart, which waits while this camera is on air. The camera slot stays.
     */
    private fun applyPendingConfig() {
        val c = pendingConfig ?: return
        if (!followDashboard.isChecked) { pendingConfig = null; return }
        val q = VideoQuality.all.firstOrNull { it.width == c.width && it.height == c.height }
        if (q == null) {
            pendingConfig = null
            toast("Dashboard asks for ${c.width}×${c.height}: not offered by this app")
            return
        }
        if (c.fps != a.fps) android.util.Log.i("MatchdayCamera", "dashboard fps ${c.fps} ignored (the frame rate is set in the app: ${a.fps})")
        val srtLatency = a.sendTo.srtLatency
        val latencyChange = a.sendTo.useSrt && (srtLatency.text.toString().toIntOrNull() ?: -1) != c.latencyMs
        val restart = c.mode != role || q != a.quality || latencyChange
        val s = stream
        if (!restart) {
            pendingConfig = null
            val bps = a.videoBitrate(q, c.kbps)
            val changed = bps != a.videoBitrate()
            a.remoteKbps = c.kbps
            if (changed && s != null) {
                if (s.isStreaming || s.isRecording) s.setVideoBitrateOnFly(bps) else a.reconfigureVideo(a.quality, a.hevc)
                toast("Dashboard: %.1f Mbit/s".format(bps / 1_000_000.0))
            }
            markSynced()
            return
        }
        if (c == failedConfig) { pendingConfig = null; markSynced(); return }
        if (!dashboardRestartAllowed(tally)) {
            a.streamStatus.text = "Stream: dashboard settings pending until this camera is confirmed off air"
            return
        }
        pendingConfig = null
        val wasStreaming = streamer.wantStream
        if (wasStreaming) streamer.stopStreaming("Stream: applying dashboard settings…")
        a.remoteKbps = c.kbps
        if (c.mode != role) {
            // Keep the camera slot: the dashboard set up this slot, not the mode's usual one.
            prefs.edit().putString("srtCamera_${c.mode.key}", a.sendTo.selectedCamera()).apply()
            a.selectMode(c.mode)     // -> changeMode (stream is stopped now)
        }
        if (!a.reconfigureVideo(q, a.hevc)) failedConfig = c
        if (latencyChange) srtLatency.setText(c.latencyMs.toString())
        a.sendTo.saveSrtFields()
        markSynced()
        refreshLink()
        val gimbalHint = if (role == CamMode.GIMBAL && chameleon.gimbalState != GimbalBle.State.READY) " — connect the gimbal" else ""
        toast("Dashboard settings: ${role.key} · ${a.quality.height}p · %.1f Mbit/s · ${c.latencyMs} ms$gimbalHint"
            .format(a.videoBitrate() / 1_000_000.0))
        if (wasStreaming) streamer.toggleStream()
    }

    /** Mode, resolution, bitrate (H.264 scale, like the dashboard) and latency as set in the app. */
    private fun currentSettings(): String = org.json.JSONObject()
        .put("mode", role.key).put("width", a.quality.width).put("height", a.quality.height)
        .put("kbps", a.remoteKbps ?: (a.quality.h264 / 1000))
        .put("latency_ms", a.sendTo.srtLatency.text.toString().toIntOrNull() ?: StreamTarget.DEFAULT_LATENCY_MS)
        .toString()

    /**
     * Settings changed in the app since they last matched the dashboard, for the server to take
     * over (last change wins). Never on the very first contact: then the dashboard decides.
     */
    private fun changedSettings(): String? {
        if (!followDashboard.isChecked) return null
        val synced = prefs.getString("syncedSettings", null) ?: return null
        return currentSettings().takeIf { it != synced }
    }

    private fun markSynced() = prefs.edit().putString("syncedSettings", currentSettings()).apply()

    /** Tally from broadcast-control: frame + badge, short vibration when going on air. */
    private fun showTally(t: String?) {
        val before = tally
        tally = t
        val (color, label) = when (t) {
            "live" -> 0xFFE53935.toInt() to "● ON AIR"
            "secondary" -> 0xFFE53935.toInt() to "● ON AIR · inset"
            "returning" -> 0xFFFB8C00.toInt() to "NEXT · after replay"
            "selected" -> 0xFF43A047.toInt() to "PROGRAM · not live"
            else -> 0 to ""
        }
        if (label.isEmpty()) {
            tallyFrame.visibility = View.GONE
            tallyBadge.visibility = View.GONE
        } else {
            tallyFrame.background = android.graphics.drawable.GradientDrawable().apply {
                setStroke((10 * a.resources.displayMetrics.density).toInt(), color)
            }
            tallyFrame.visibility = View.VISIBLE
            tallyBadge.text = label
            tallyBadge.setBackgroundColor(color)
            tallyBadge.visibility = View.VISIBLE
        }
        val onAir = t == "live" || t == "secondary"
        if (onAir && before != "live" && before != "secondary") vibrate()
        if (streamer.wantStream) StreamService.show(a, (if (label.isNotEmpty()) "$label · " else "") + "streaming ${streamer.shortTarget()}")
    }

    private fun vibrate() {
        try {
            val v = if (Build.VERSION.SDK_INT >= 31)
                (a.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager).defaultVibrator
            else @Suppress("DEPRECATION") (a.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator)
            // As a communication request (like an incoming internet call). Tested on MIUI:
            // TOUCH and NOTIFICATION vibrations were off in the phone's settings
            // (IGNORED_FOR_SETTINGS), ALARM was cancelled for normal apps (CANCELLED_BY_APP_OPS).
            val effect = android.os.VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250), -1)
            if (Build.VERSION.SDK_INT >= 33) {
                v.vibrate(effect, android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_COMMUNICATION_REQUEST))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(effect, android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_REQUEST).build())
            }
        } catch (e: Exception) {
            android.util.Log.w("MatchdayCamera", "vibrate", e)
        }
    }

    private fun controlState() = CameraLink.ControlState(
        stream = if (!streamer.wantStream) "stopped" else if (streamer.connected) "live" else "connecting",
        gimbal = when (chameleon.gimbalState) {
            GimbalBle.State.READY -> "ready"
            GimbalBle.State.CONNECTING, GimbalBle.State.SCANNING -> "connecting"
            else -> "disconnected"
        },
        tracking = chameleon.tracking, gimbalError = chameleon.gimbalError
    )

    private fun runDashboardAction(action: String): String? {
        val state = controlState()
        when (action) {
            "start_stream" -> if (!streamer.wantStream) {
                if (!a.foreground || !a.preview.holder.surface.isValid) return "Open the phone preview to start streaming"
                streamer.toggleStream()
                if (!streamer.wantStream) return "Check the phone’s stream settings"
            }
            "stop_stream" -> if (streamer.wantStream) streamer.stopStreaming("Stream: stopped from dashboard")
            "connect_gimbal" -> if (state.gimbal == "disconnected") {
                chameleon.gimbal.connect()
                if (controlState().gimbal == "disconnected") return chameleon.gimbalStatus.text.toString()
            }
            "disconnect_gimbal" -> if (state.gimbal != "disconnected") chameleon.toggleGimbal()
            "start_tracking", "stop_tracking" -> {
                if (!chameleon.gimbal.isReady) return "Connect the gimbal first"
                if (chameleon.tracking != (action == "start_tracking")) chameleon.toggleTracking()
            }
            else -> return "Unknown dashboard command"
        }
        return null
    }
}
