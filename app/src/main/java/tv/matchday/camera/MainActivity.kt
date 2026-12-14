package tv.matchday.camera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.pedro.encoder.input.sources.video.Camera2Source
import com.pedro.encoder.input.video.CameraHelper
import com.pedro.library.generic.GenericStream

/**
 * The phone camera / Chameleon gimbal screen. The parts live in their own classes:
 * [PhoneStreamer] (start, stop, reconnect), [SendToPanel] (where the stream goes),
 * [RecordingPanel], [SoundPanel], [CameraControls] (picture and zoom), [ChameleonPanel]
 * (the gimbal) and [DashboardSync] (Matchday Control Center). This class holds the camera
 * mode, resolution and codec, the encoders, the tabs and the lifecycle.
 */
class MainActivity : AppCompatActivity(), SurfaceHolder.Callback {

    companion object {
        /** CamMode key chosen on the start screen. */
        const val EXTRA_MODE = "mode"
        /** Width of the settings panel; the picture gets the rest of the screen. */
        const val PANEL_DP = 320
    }

    internal val streamer = PhoneStreamer(this)
    internal val sendTo = SendToPanel(this)
    internal val recordings = RecordingPanel(this)
    internal val sound = SoundPanel(this)
    internal val camera = CameraControls(this)
    internal val chameleon = ChameleonPanel(this)
    internal val dashboard = DashboardSync(this)

    internal lateinit var preview: SurfaceView
    private lateinit var btnStream: Button
    internal lateinit var streamStatus: TextView
    private lateinit var trackInfo: TextView
    internal lateinit var liveBadge: TextView
    internal lateinit var autoZoomSwitch: SwitchCompat
    internal lateinit var zoom: AutoZoom
    internal var zoomText = ""

    internal var stream: GenericStream? = null
    internal var foreground = false

    private lateinit var camMode: RadioGroup
    internal lateinit var resolution: Spinner
    internal lateinit var gimbalBox: LinearLayout
    private lateinit var codec: RadioGroup
    private lateinit var reporterBox: LinearLayout
    private lateinit var btnSwitchCam: Button
    internal lateinit var stabilize: SwitchCompat
    internal lateinit var followDashboard: SwitchCompat
    internal lateinit var zoomRow: View
    private lateinit var zoomLabel: TextView
    /** Bitrate from the dashboard (kbit/s, H.264 scale); null = the resolution's default. */
    internal var remoteKbps: Int? = null
    private lateinit var ownAddress: OwnAddressLine
    internal var quality = VideoQuality.byId(null)
    internal var hevc = false
    /** Frame rate of the phone's camera (see Picture); the other picture settings are in [CameraControls]. */
    internal var fps = Picture.DEFAULT_FPS
    internal var role = CamMode.GIMBAL
    internal val fixedMode get() = role == CamMode.FIXED

    internal val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.btnChange).setOnClickListener { backToHome() }
        // Back leads to the start screen and would end a running stream: refuse like "‹" does.
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = backToHome()
        })

        preview = findViewById(R.id.preview)
        sendTo.bind()
        btnStream = findViewById(R.id.btnStream)
        chameleon.bind()
        streamStatus = findViewById(R.id.streamStatus)
        trackInfo = findViewById(R.id.trackInfo)
        liveBadge = findViewById(R.id.liveBadge)
        dashboard.bind()
        autoZoomSwitch = findViewById(R.id.autoZoom)
        camMode = findViewById(R.id.camMode)
        resolution = findViewById(R.id.resolution)
        gimbalBox = findViewById(R.id.gimbalBox)
        codec = findViewById(R.id.codec)
        reporterBox = findViewById(R.id.reporterBox)
        followDashboard = findViewById(R.id.followDashboard)
        followDashboard.text = "${followDashboard.text} · ${CameraLink.installationId(this).take(8)}"
        ownAddress = OwnAddressLine(this, findViewById(R.id.ownIp))
        zoomRow = findViewById(R.id.zoomRow)
        zoomLabel = findViewById(R.id.zoomLabel)
        camera.setupZoomButtons()
        setupTabs()
        setupInsets()
        ownAddress.start()
        followDashboard.isChecked = prefs.getBoolean("followDashboard", true)
        followDashboard.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("followDashboard", on).apply()
            if (!on) dashboard.dropPending()
            dashboard.refreshLink(force = true)
        }
        btnSwitchCam = findViewById(R.id.btnSwitchCam)
        stabilize = findViewById(R.id.stabilize)
        // The start screen passes the chosen mode; without it (e.g. restored task) keep the saved one.
        intent?.getStringExtra(EXTRA_MODE)?.let { prefs.edit().putString("camMode", it).apply() }
        role = CamMode.byKey(prefs.getString("camMode", null))

        chameleon.createGimbal()
        zoom = AutoZoom({ stream?.videoSource as? Camera2Source }) { z ->
            zoomText = if (z > 1.005f) "zoom %.1fx".format(z) else ""
            refreshInfo()
        }
        autoZoomSwitch.isChecked = prefs.getBoolean("autoZoom", true)
        autoZoomSwitch.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("autoZoom", on).apply()
            applyCameraMode()
        }
        chameleon.setupTuning()
        setupModeAndQuality()
        sound.setup()
        camera.setupPinchZoom()

        sendTo.setupDestination()
        recordings.setup()
        sendTo.setupSrtFields()
        sendTo.setupSrtListeners()
        chameleon.setupModeSpinner()

        btnStream.setOnClickListener { streamer.toggleStream() }
        refreshStartLabel()
        sound.applySound()  // mute button text and colour
        chameleon.setupButtons()

        preview.holder.addCallback(this)
        requestPermissionsIfNeeded()
    }

    // ---------------------------------------------------------------- permissions

    private fun neededPermissions(): Array<String> {
        val p = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            p += Manifest.permission.BLUETOOTH_SCAN
            p += Manifest.permission.BLUETOOTH_CONNECT
        } else {
            p += Manifest.permission.ACCESS_FINE_LOCATION
        }
        return p.toTypedArray()
    }

    internal fun hasAll() = neededPermissions().all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    internal fun requestPermissionsIfNeeded() {
        // Notifications are optional (the streaming notification is hidden without it).
        val optional = if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            arrayOf(Manifest.permission.POST_NOTIFICATIONS) else emptyArray()
        if (hasAll()) {
            streamer.setupStream()
            if (optional.isNotEmpty()) ActivityCompat.requestPermissions(this, optional, 2)
        } else ActivityCompat.requestPermissions(this, neededPermissions() + optional, 1)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (hasAll()) {
            streamer.setupStream()
            if (preview.holder.surface.isValid) startPreview()
            dashboard.refreshLink()
        } else {
            toast("Camera, microphone and Bluetooth permissions are required")
        }
    }

    // ---------------------------------------------------------------- camera mode + resolution

    private fun modeOf(id: Int) = when (id) {
        R.id.modeFixed -> CamMode.FIXED
        R.id.modeReporter -> CamMode.REPORTER
        else -> CamMode.GIMBAL
    }

    private fun radioOf(m: CamMode) = when (m) {
        CamMode.FIXED -> R.id.modeFixed
        CamMode.REPORTER -> R.id.modeReporter
        CamMode.GIMBAL -> R.id.modeGimbal
    }

    /** Selects mode [m] as if tapped (-> changeMode, which refuses while streaming). */
    internal fun selectMode(m: CamMode) = camMode.check(radioOf(m))

    private fun setupModeAndQuality() {
        camMode.check(radioOf(role))
        quality = VideoQuality.byId(prefs.getString("quality_${role.key}", prefs.getString("quality", null)), role.defaultQuality)
        hevc = prefs.getBoolean("hevc", false)
        camera.setupPicture()
        codec.check(if (hevc) R.id.codecH265 else R.id.codecH264)
        camMode.setOnCheckedChangeListener { _, id -> changeMode(modeOf(id)) }
        codec.setOnCheckedChangeListener { _, id -> changeCodec(id == R.id.codecH265) }
        refreshResolutionLabels()
        resolution.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val q = VideoQuality.all[pos]
                if (q != quality) { remoteKbps = null; reconfigureVideo(q, hevc) }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        btnSwitchCam.setOnClickListener {
            (stream?.videoSource as? Camera2Source)?.let { cam ->
                cam.switchCamera()
                zoom.reset()
                // The other camera has its own brightness range; the locks start open on it.
                preview.postDelayed({ camera.afterCameraSwitch() }, 600)
            }
        }
        stabilize.isChecked = prefs.getBoolean("stabilize", true)
        stabilize.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("stabilize", on).apply()
            camera.applyStabilization()
        }
        applyCameraMode(moveZoom = false)
    }

    private fun refreshResolutionLabels() {
        resolution.adapter = ArrayAdapter(this, R.layout.spinner_item, VideoQuality.all.map { it.label(hevc, fps) }).also {
            it.setDropDownViewResource(R.layout.spinner_dropdown_item)
        }
        resolution.setSelection(VideoQuality.all.indexOf(quality))
    }

    private fun changeMode(m: CamMode) {
        if (m == role) return
        // wantStream / isRecording: between connection attempts the stream is "not streaming"
        // while a recording keeps the encoders running.
        if (stream?.isStreaming == true || stream?.isRecording == true || streamer.wantStream) {
            toast("Stop the stream to change the camera mode")
            camMode.check(radioOf(role))
            return
        }
        sendTo.saveSrtFields()  // keeps the camera slot of the old mode
        role = m
        prefs.edit().putString("camMode", m.key).apply()
        if (m != CamMode.GIMBAL) prefs.edit().putString(HomeActivity.KEY_PHONE_MODE, m.key).apply()
        if (m != CamMode.GIMBAL && chameleon.gimbalState != GimbalBle.State.IDLE && chameleon.gimbalState != GimbalBle.State.DISCONNECTED) {
            chameleon.gimbal.disconnect()
            chameleon.onState(GimbalBle.State.DISCONNECTED, "off (${m.key} mode)")
        }
        // Each mode has its own camera slot (e.g. reporter = cam5) and resolution.
        val slot = prefs.getString("srtCamera_${m.key}", m.defaultSlot)
        sendTo.srtCamera.setSelection(StreamTarget.cameras.indexOf(slot).coerceAtLeast(0))
        val q = VideoQuality.byId(prefs.getString("quality_${m.key}", null), m.defaultQuality)
        // Reporter may have switched to the selfie camera: other modes always use the back camera.
        val cam = stream?.videoSource as? Camera2Source
        if (m != CamMode.REPORTER && cam != null && cam.getCameraFacing() == CameraHelper.Facing.FRONT) cam.switchCamera()
        // Frame rate and brightness are kept per mode too.
        val f = prefs.getInt("fps_${m.key}", Picture.DEFAULT_FPS)
        camera.exposureIndex = prefs.getInt("exposure_${m.key}", 0)
        camera.refreshExposureRange()
        if (q != quality || f != fps) reconfigureVideo(q, hevc, f) else applyCameraMode()
        dashboard.refreshLink()
    }

    /**
     * Gimbal: gimbal panel, auto zoom per switch, home zoom 1x, no stabilisation (the gimbal does it).
     * Fixed: no gimbal, no auto zoom, saved framing (default widest = ultra-wide 0.6x), no stabilisation.
     * Reporter: handheld, home zoom 1x, pinch freely, front/back switch, stabilisation (default on).
     */
    private fun applyCameraMode(moveZoom: Boolean = true) {
        // Gimbal = "Chameleon gimbal" screen without the mode choice; fixed/reporter = "Phone camera"
        // with only those two. The dashboard may still switch modes remotely; the header follows.
        findViewById<TextView>(R.id.modeTitle).text = if (role == CamMode.GIMBAL) "Chameleon gimbal" else "Phone camera"
        val phone = if (role == CamMode.GIMBAL) View.GONE else View.VISIBLE
        camMode.visibility = phone
        findViewById<View>(R.id.camModeLabel).visibility = phone
        findViewById<View>(R.id.modeGimbal).visibility = View.GONE
        gimbalBox.visibility = if (role == CamMode.GIMBAL) View.VISIBLE else View.GONE
        findViewById<View>(R.id.gimbalButtons).visibility = gimbalBox.visibility
        findViewById<View>(R.id.tabGimbalBtn).visibility = gimbalBox.visibility
        if (role != CamMode.GIMBAL && currentTab == R.id.tabGimbal) showTab(R.id.tabLive)
        reporterBox.visibility = if (role == CamMode.REPORTER) View.VISIBLE else View.GONE
        zoom.home = if (role == CamMode.FIXED) prefs.getFloat("fixedZoom", 0f) else 1f
        zoom.enabled = role == CamMode.GIMBAL && autoZoomSwitch.isChecked
        if (moveZoom || role == CamMode.FIXED) zoom.reset()
        camera.applyStabilization()
        camera.showZoomRow()
    }

    private fun changeCodec(h265: Boolean) {
        if (h265 == hevc) return
        if (!reconfigureVideo(quality, h265)) codec.check(if (hevc) R.id.codecH265 else R.id.codecH264)
    }

    /** New resolution, codec and/or frame rate; only while not streaming. Returns false if refused/failed. */
    internal fun reconfigureVideo(q: VideoQuality, h265: Boolean, wantFps: Int = fps): Boolean {
        val s = stream
        if (s != null && (s.isStreaming || s.isRecording || streamer.wantStream)) {
            toast("Stop the stream to change resolution, codec or frame rate")
            resolution.setSelection(VideoQuality.all.indexOf(quality))
            return false
        }
        val oldQ = quality
        val oldHevc = hevc
        val oldFps = fps
        quality = q
        hevc = h265
        // A frame rate the camera does not hold at the new resolution goes back to 30.
        fps = Picture.fps(wantFps, camera.fpsChoicesFor(q))
        var ok = true
        if (s != null) {
            val wasPreview = s.isOnPreview
            if (wasPreview) s.stopPreview()
            if (!prepareVideo(s)) {
                ok = false
                toast("${q.height}p ${if (h265) "H.265" else "H.264"} is not supported by this phone")
                quality = oldQ
                hevc = oldHevc
                fps = oldFps
                prepareVideo(s)
            }
            if (wasPreview && preview.holder.surface.isValid) startPreview()
        }
        prefs.edit().putString("quality_${role.key}", quality.id).putBoolean("hevc", hevc).putInt("fps_${role.key}", fps).apply()
        camera.refreshFpsChoices()
        if (hevc != oldHevc || fps != oldFps || !ok) refreshResolutionLabels() else resolution.setSelection(VideoQuality.all.indexOf(quality))
        applyCameraMode()
        return ok
    }

    /** Dashboard bitrate (scaled for H.265 like the built-in table) or the resolution's default. */
    internal fun videoBitrate(q: VideoQuality = quality, kbps: Int? = remoteKbps): Int =
        kbps?.let { k -> if (hevc) (k * 1000L * q.h265 / q.h264).toInt() else k * 1000 } ?: q.bitrate(hevc, fps)

    internal fun prepareVideo(s: GenericStream): Boolean = try {
        s.setVideoCodec(if (hevc) com.pedro.common.VideoCodec.H265 else com.pedro.common.VideoCodec.H264)
        s.prepareVideo(width = quality.width, height = quality.height, bitrate = videoBitrate(),
            fps = fps, iFrameInterval = 1, rotation = CameraHelper.getCameraOrientation(this))
    } catch (e: IllegalArgumentException) {
        android.util.Log.w("MatchdayCamera", "prepareVideo ${quality.id} failed", e)
        false
    } catch (e: IllegalStateException) {  // encoders still running (stream or recording)
        android.util.Log.w("MatchdayCamera", "prepareVideo ${quality.id} refused", e)
        false
    }

    // ---------------------------------------------------------------- preview + lifecycle

    internal fun startPreview() {
        val s = stream ?: return
        if (!s.isOnPreview) {
            s.startPreview(preview)
            preview.postDelayed({ if (fixedMode) zoom.reset(); camera.applyStabilization() }, 600)
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {}
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = startPreview()
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        // Always detach the view; while streaming RootEncoder keeps camera + encoder running.
        // (Leaving isOnPreview set meant startPreview was skipped after returning to the app.)
        stream?.let { if (it.isOnPreview) it.stopPreview() }
    }

    private var wasStopped = false

    override fun onStop() {
        super.onStop()
        foreground = false
        dashboard.refreshLink()
        recordings.pause()
        // a typed stream key and the choice Control Center/platform must survive leaving the screen
        if (sendTo.isInitialized) sendTo.destination.save()
        sendTo.search.stop()
        wasStopped = true
    }

    /** With the foreground service the camera normally stays open: only a closed one is replaced. */
    private fun cameraNeedsRecovery(): Boolean {
        if (!streamer.wantStream && !streamer.recordOnly) return true
        val cam = stream?.videoSource as? Camera2Source ?: return false
        return !cam.isRunning()
    }

    override fun onStart() {
        super.onStart()
        foreground = true
        dashboard.refreshLink()
        recordings.resume()
        sendTo.search.start()
        if (wasStopped) {
            wasStopped = false
            if (cameraNeedsRecovery()) recoverCamera()
        }
    }

    /**
     * Android (and MIUI in particular) closes the camera of an app in the background. A fresh
     * Camera2Source reopens it, also in the middle of a stream; the encoder keeps running.
     */
    private fun recoverCamera() {
        val s = stream ?: return
        if (!hasAll()) return
        try {
            s.changeVideoSource(Camera2Source(this))
            zoom.reset()
            preview.postDelayed({ camera.applyStabilization() }, 600)   // stabilisation, brightness and locks again
        } catch (e: IllegalArgumentException) {
            android.util.Log.w("MatchdayCamera", "camera recovery failed", e)
        }
    }

    internal fun setStreamUi(on: Boolean, text: String) {
        streaming = on
        refreshStartLabel()
        if (!on) dashboard.refreshLink()
        recordings.refreshCloudSummary()
        resolution.isEnabled = !on
        streamStatus.text = text
        liveBadge.visibility = if (on && text.startsWith("Stream: live")) View.VISIBLE else View.GONE
    }

    internal fun refreshInfo() {
        trackInfo.text = listOf(chameleon.aiText, zoomText).filter { it.isNotEmpty() }.joinToString(" · ")
        if (::zoomLabel.isInitialized && ::zoom.isInitialized) {
            val z = camera.currentZoom()
            val range = camera.zoomRange()
            zoomLabel.text = if (z == null) "Zoom" else "Zoom %.2fx".format(z) +
                (if (range != null && z <= range.lower + 0.01f) " (widest)" else "")
        }
    }

    override fun onDestroy() {
        foreground = false
        streamer.shutdown()
        StreamService.stop(this)
        dashboard.stop()
        ownAddress.stop()
        sound.release()
        zoom.release()
        chameleon.gimbal.disconnect()
        stream?.let {
            if (it.isStreaming) it.stopStream()
            streamer.recordOnly = false
            recordings.stopRecording()
            if (it.isOnPreview) it.stopPreview()
            it.release()
        }
        super.onDestroy()
    }

    /**
     * Edge to edge (target SDK 35): the panel stays clear of the navigation buttons and cutout,
     * and the picture area ends where the panel begins, so no part of the picture is covered.
     */
    private fun setupInsets() {
        val panel = findViewById<View>(R.id.panel)
        val area = findViewById<View>(R.id.previewArea)
        val dp = resources.displayMetrics.density
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(panel) { v, insets ->
            val b = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()
                or androidx.core.view.WindowInsetsCompat.Type.displayCutout())
            val pad = (8 * dp).toInt()
            v.setPadding(pad, b.top, pad + b.right, b.bottom)
            // The panel grows by the navigation bar, so its content keeps its width.
            val width = (PANEL_DP * dp).toInt() + b.right
            v.layoutParams = v.layoutParams.also { it.width = width }
            (area.layoutParams as android.widget.FrameLayout.LayoutParams).let {
                it.marginEnd = width; it.leftMargin = b.left; area.layoutParams = it
            }
            insets
        }
    }

    // ---------------------------------------------------------------- tabs
    private var currentTab = R.id.tabLive
    private val tabs = mapOf(R.id.tabLiveBtn to R.id.tabLive, R.id.tabCameraBtn to R.id.tabCamera, R.id.tabGimbalBtn to R.id.tabGimbal)

    private fun setupTabs() {
        tabs.forEach { (btn, panel) -> findViewById<Button>(btn).setOnClickListener { showTab(panel) } }
        val saved = when (prefs.getString("mainTab", "live")) { "camera" -> R.id.tabCamera; "gimbal" -> R.id.tabGimbal; else -> R.id.tabLive }
        showTab(saved)
    }

    private fun showTab(panel: Int) {
        currentTab = panel
        tabs.forEach { (btn, p) ->
            findViewById<View>(p).visibility = if (p == panel) View.VISIBLE else View.GONE
            findViewById<Button>(btn).apply {
                alpha = if (p == panel) 1f else 0.6f
                setTypeface(null, if (p == panel) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                backgroundTintList = android.content.res.ColorStateList.valueOf(if (p == panel) 0xFF00695C.toInt() else 0xFF2A2A2A.toInt())
            }
        }
        findViewById<android.widget.ScrollView>(R.id.tabScroll).scrollTo(0, 0)
        prefs.edit().putString("mainTab", when (panel) { R.id.tabCamera -> "camera"; R.id.tabGimbal -> "gimbal"; else -> "live" }).apply()
    }

    // ---------------------------------------------------------------- start button
    /** Stream or recording running (see setStreamUi). */
    private var streaming = false

    /** "▶ Go live: YouTube", "● Start recording", "■ Stop stream": the button says where it goes. */
    internal fun refreshStartLabel() {
        if (!sendTo.isInitialized) return
        val destination = sendTo.destination
        btnStream.text = when {
            streamer.recordOnly -> "■ Stop recording"
            streaming -> "■ Stop stream"
            sendTo.useSrt -> "▶ Go live: Control Center " + sendTo.selectedCamera()
            destination.selected == Destination.Platform.RECORD -> "● Start recording"
            destination.selected == Destination.Platform.URL -> "▶ Go live: URL"
            else -> "▶ Go live: ${destination.selected.label}"
        }
        tint(btnStream, if (streaming || streamer.recordOnly) 0xFFC62828.toInt() else 0xFF2E7D32.toInt())
    }

    /** Colours a button; null = its own colour again. */
    internal fun tint(b: Button, color: Int?) {
        if (b.getTag(R.id.tint_original) == null)
            b.setTag(R.id.tint_original, b.backgroundTintList ?: android.content.res.ColorStateList.valueOf(0xFF424242.toInt()))
        b.backgroundTintList = color?.let { android.content.res.ColorStateList.valueOf(it) } ?: b.getTag(R.id.tint_original) as android.content.res.ColorStateList
    }

    internal fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    /** Back to the start screen (the stream must be stopped: it lives in this activity). */
    private fun backToHome() {
        if (streamer.recordOnly) { toast("Stop the recording first"); return }
        if (streamer.wantStream || stream?.isStreaming == true) { toast("Stop the stream first"); return }
        if (isTaskRoot) startActivity(android.content.Intent(this, HomeActivity::class.java))
        finish()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val m = intent.getStringExtra(EXTRA_MODE)?.let { CamMode.byKey(it) } ?: return
        if (m != role) camMode.check(radioOf(m))  // -> changeMode (refuses while streaming)
    }
}
