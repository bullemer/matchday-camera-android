package tv.matchday.camera

import android.annotation.SuppressLint
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView

/**
 * The Chameleon gimbal on the phone camera screen: Bluetooth connection, tracking mode,
 * tracking on/off, rotation range and speed, hold-to-aim and the remembered tilt.
 * Part of [MainActivity]; the stream itself is [PhoneStreamer].
 */
internal class ChameleonPanel(private val a: MainActivity) : GimbalBle.Listener {

    companion object {
        const val AXIS_YAW = 0
        const val AXIS_PITCH = 1
        const val AIM_SPEED = 200   // remote: 100 slow / 400 fast
    }

    private val prefs get() = a.prefs
    private fun toast(msg: String) = a.toast(msg)
    private fun refreshInfo() = a.refreshInfo()

    // How fast and how far the gimbal turns while tracking (see Tuning); set with two sliders.
    private var gimbalSpeed = Tuning.CHAMELEON_SPEED_DEFAULT
    private var gimbalRange = Tuning.CHAMELEON_RANGE_DEFAULT

    lateinit var gimbal: GimbalBle
        private set
    var gimbalError: String? = null
        private set
    var gimbalState = GimbalBle.State.IDLE
        private set
    var tracking = false
        private set
    private var status = ""   // last gimbal status line (version, battery …)
    /** What the gimbal's AI reports (targets, tilt), shown beside the zoom. */
    var aiText = ""
        private set

    private lateinit var btnGimbal: Button
    private lateinit var btnTrack: Button
    private lateinit var mode: Spinner
    lateinit var gimbalStatus: TextView
        private set
    private lateinit var aimButtons: List<Button>
    private lateinit var aimLabel: TextView
    private val tilt = TiltHold()
    private var pitchNow: Float? = null
    private val aimHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val selectedMode get() = Modes.all[mode.selectedItemPosition]

    fun bind() {
        btnGimbal = a.findViewById(R.id.btnGimbal)
        btnTrack = a.findViewById(R.id.btnTrack)
        mode = a.findViewById(R.id.mode)
        gimbalStatus = a.findViewById(R.id.gimbalStatus)
    }

    fun createGimbal() {
        gimbal = GimbalBle(a, this)
    }

    fun setupModeSpinner() {
        mode.adapter = ArrayAdapter(a, R.layout.spinner_item, Modes.all.map { "${it.label}  (#${it.id})" }).also {
            it.setDropDownViewResource(R.layout.spinner_dropdown_item)
        }
        mode.setSelection(Modes.indexOf(prefs.getInt("mode", Modes.DEFAULT_ID)))
        mode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = onModeChanged()
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
    }

    fun setupButtons() {
        btnGimbal.setOnClickListener { toggleGimbal() }
        btnGimbal.setOnLongClickListener {
            val id = gimbal.mountId ?: return@setOnLongClickListener false
            android.app.AlertDialog.Builder(a)
                .setTitle("Forget Chameleon ${id.take(8)}?")
                .setMessage("Release the rig in Control Center before switching mounts.")
                .setPositiveButton("Forget") { _, _ ->
                    toast(if (gimbal.forgetMount()) "Choose a mount on next connect" else "Disconnect the gimbal first")
                }
                .setNegativeButton("Cancel", null).show()
            true
        }
        btnTrack.setOnClickListener { toggleTracking() }
        aimLabel = a.findViewById(R.id.aimLabel)
        tilt.target = prefs.getFloat("tilt", Float.NaN).takeUnless { it.isNaN() }
        aimLabel.setOnClickListener {
            if (tilt.target != null) {
                tilt.target = null
                prefs.edit().remove("tilt").apply()
                toast("Saved tilt cleared: the gimbal's default tilt is used")
                updateAimLabel()
            }
        }
        updateAimLabel()
        aimButtons = listOf(
            holdToMove(R.id.btnLeft, AXIS_YAW, -AIM_SPEED),
            holdToMove(R.id.btnRight, AXIS_YAW, AIM_SPEED),
            holdToMove(R.id.btnUp, AXIS_PITCH, -AIM_SPEED),   // negative pitch = up (remote code)
            holdToMove(R.id.btnDown, AXIS_PITCH, AIM_SPEED),
        )
    }

    fun toggleGimbal() {
        if (!a.hasAll()) return a.requestPermissionsIfNeeded()
        if (gimbalState == GimbalBle.State.READY || gimbalState == GimbalBle.State.SCANNING ||
            gimbalState == GimbalBle.State.CONNECTING) {
            gimbal.disconnect()
            onState(GimbalBle.State.DISCONNECTED, "disconnected")
        } else {
            gimbal.connect()
        }
    }

    /** Sliders for the gimbal's rotation range and turning speed, under the auto zoom switch. */
    fun setupTuning() {
        gimbalRange = Tuning.range(prefs.getInt("gimbalRange", Tuning.CHAMELEON_RANGE_DEFAULT))
        gimbalSpeed = Tuning.speed(prefs.getInt("gimbalSpeed", Tuning.CHAMELEON_SPEED_DEFAULT))
        val ui = tv.matchday.camera.falcon.FalconUi(a)
        val gimbalBox = a.gimbalBox
        var at = gimbalBox.indexOfChild(a.autoZoomSwitch) + 1
        fun slider(limits: IntRange, step: Int, value: Int, text: (Int) -> String, changed: (Int) -> Unit) {
            val label = TextView(a).apply { textSize = 13f; setTextColor(android.graphics.Color.WHITE); this.text = text(value) }
            val bar = android.widget.SeekBar(a).apply {
                max = Tuning.steps(limits, step)
                progress = Tuning.toStep(value, limits, step)
                setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(b: android.widget.SeekBar, position: Int, fromUser: Boolean) {
                        if (fromUser) label.text = text(Tuning.fromStep(position, limits, step))
                    }
                    override fun onStartTrackingTouch(b: android.widget.SeekBar) {}
                    override fun onStopTrackingTouch(b: android.widget.SeekBar) = changed(Tuning.fromStep(b.progress, limits, step))
                })
            }
            gimbalBox.addView(label, at++)
            gimbalBox.addView(bar, at++)
        }
        slider(Tuning.CHAMELEON_RANGE, Tuning.RANGE_STEP, gimbalRange, { "Rotation range: ${Tuning.rangeText(it)}" }) {
            gimbalRange = it; prefs.edit().putInt("gimbalRange", it).apply(); sendTuning()
        }
        slider(Tuning.CHAMELEON_SPEED, Tuning.SPEED_STEP, gimbalSpeed, { "Turning speed: ${Tuning.speedText(it)}" }) {
            gimbalSpeed = it; prefs.edit().putInt("gimbalSpeed", it).apply(); sendTuning()
        }
        gimbalBox.addView(ui.note("How far the gimbal turns to the sides and how quickly it follows. A smaller range keeps the camera on the pitch; a lower speed gives a calmer picture."), at)
    }

    /** New values go to the gimbal at once when it is connected, otherwise with the next tracking start. */
    private fun sendTuning() {
        if (gimbal.isReady) gimbal.send(Protocol.sdkConfig(gimbalSpeed, gimbalRange))
    }

    fun toggleTracking() {
        if (!gimbal.isReady) return
        if (tracking) {
            gimbal.send(Protocol.tracking(false))
        } else {
            startTrackingSequence()
        }
    }

    private fun startTrackingSequence() {
        gimbal.send(Protocol.modelType(selectedMode.id))
        gimbal.send(Protocol.sdkConfig(gimbalSpeed, gimbalRange))
        gimbal.send(Protocol.tracking(true))
    }

    private fun onModeChanged() {
        prefs.edit().putInt("mode", selectedMode.id).apply()
        if (!gimbal.isReady) return
        if (tracking) {
            gimbal.send(Protocol.tracking(false))
            startTrackingSequence()
        } else {
            gimbal.send(Protocol.modelType(selectedMode.id))
        }
    }

    override fun onState(state: GimbalBle.State, detail: String) {
        gimbalState = state
        gimbalError = detail.takeIf { state == GimbalBle.State.DISCONNECTED && it != "disconnected" }
        when (state) {
            GimbalBle.State.READY -> {
                // The gimbal expects API and firmware version requests first.
                gimbal.send(Protocol.frame(Protocol.CMD_API_VERSION, byteArrayOf(1)))
                gimbal.send(Protocol.frame(Protocol.CMD_FIRMWARE_VERSION, byteArrayOf(1)))
                gimbal.send(Protocol.frame(Protocol.CMD_UDID, byteArrayOf(1)))
                gimbal.send(Protocol.frame(Protocol.CMD_PITCH_TO_MID, byteArrayOf(8)))
                gimbal.send(Protocol.modelType(selectedMode.id))
                gimbalStatus.text = "Gimbal: connected ($detail)"
                btnGimbal.text = "Disconnect gimbal"
                btnTrack.isEnabled = true
                setAimEnabled(true)
            }
            GimbalBle.State.SCANNING, GimbalBle.State.CONNECTING -> {
                gimbalStatus.text = "Gimbal: $detail"
                btnGimbal.text = "Cancel"
                btnTrack.isEnabled = false
            }
            else -> {
                tracking = false
                gimbalStatus.text = "Gimbal: $detail"
                btnGimbal.text = "Connect gimbal"
                btnTrack.isEnabled = false
                btnTrack.text = "Start tracking"
                setAimEnabled(false)
                aiText = ""
                a.zoom.reset()
                refreshInfo()
            }
        }
    }

    /**
     * Manual aim like the XbotGo remote: motor command repeated every 100 ms while held
     * (the gimbal stops by itself ~250 ms after the last one), explicit stop on release.
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun holdToMove(id: Int, axis: Int, speed: Int): Button {
        val b = a.findViewById<Button>(id)
        val tick = object : Runnable {
            override fun run() {
                gimbal.send(Protocol.motor(axis, speed))
                aimHandler.postDelayed(this, 100)
            }
        }
        b.setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    if (!v.isEnabled) return@setOnTouchListener false
                    v.isPressed = true
                    tilt.cancel()
                    aimHandler.removeCallbacksAndMessages(null)
                    tick.run()
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    aimHandler.removeCallbacksAndMessages(null)
                    gimbal.send(Protocol.motor(axis, 0))
                    // Tilt chosen during tracking is remembered and restored after each start
                    // (the 11v11 profile always drives to its own ~12° down first).
                    if (axis == AXIS_PITCH && tracking) aimHandler.postDelayed({ saveTilt() }, 700)
                }
            }
            true
        }
        return b
    }

    private fun saveTilt() {
        val p = pitchNow ?: return
        tilt.target = p
        prefs.edit().putFloat("tilt", p).apply()
        updateAimLabel()
    }

    private fun updateAimLabel() {
        aimLabel.text = tilt.target?.let { "Aim (hold) · saved tilt ${TiltHold.describe(it)} — tap to clear" }
            ?: "Aim (hold) · tilt set while tracking is remembered"
    }

    private fun setAimEnabled(on: Boolean) {
        if (!on) aimHandler.removeCallbacksAndMessages(null)
        aimButtons.forEach { it.isEnabled = on }
    }

    override fun onPacket(p: Protocol.Packet) {
        when (p.cmd) {
            Protocol.RX_TRACK_STATE -> if (p.payload.size >= 2) {
                val wasTracking = tracking
                tracking = p.payload[1].toInt() == 1
                if (tracking && !wasTracking) tilt.arm()
                if (!tracking) { tilt.cancel(); pitchNow = null }
                val modeId = p.payload[0].toInt() and 0xFF
                btnTrack.text = if (tracking) "Stop tracking" else "Start tracking"
                gimbalStatus.text = "Gimbal: ${if (tracking) "TRACKING" else "ready"} · mode #$modeId $status"
                if (!tracking) { aiText = ""; a.zoom.reset(); refreshInfo() }
            }
            Protocol.RX_DEBUG_TEXT -> {
                val t = String(p.payload, Charsets.US_ASCII)
                android.util.Log.d("ChameleonGimbal", t.replace('\n', '|'))
                val pitch = TiltHold.parsePitch(t)
                if (pitch != null) {
                    pitchNow = pitch
                    val n = TiltHold.parseTargets(t) ?: 0
                    aiText = "AI: $n targets · tilt ${TiltHold.describe(pitch)}" + if (tilt.active) " → ${TiltHold.describe(tilt.target!!)}" else ""
                    tilt.onPitch(pitch)?.let { gimbal.send(Protocol.motor(AXIS_PITCH, it)) }
                } else if (t.contains("SDK")) {
                    aiText = t.lineSequence().firstOrNull() ?: ""
                }
                refreshInfo()
            }
            Protocol.RX_ZOOM -> if (p.payload.size >= 4) {
                val raw = (p.payload[0].toInt() and 0xFF) or ((p.payload[1].toInt() and 0xFF) shl 8) or
                    ((p.payload[2].toInt() and 0xFF) shl 16) or ((p.payload[3].toInt() and 0xFF) shl 24)
                android.util.Log.i("ChameleonZoom", "q target=${raw / 1000f} autoZoom=${a.zoom.enabled}")
                a.zoom.request(raw / 1000f)
            }
            Protocol.RX_API_VERSION -> if (p.payload.isNotEmpty()) status = "· API ${p.payload[0].toInt() and 0xFF}"
            Protocol.RX_G -> if (p.payload.isNotEmpty()) {
                // Sent every 10 s; 0x47 = 71 observed. Probably battery %, not yet confirmed.
                status = status.substringBefore(" · g=") + " · g=${p.payload[0].toInt() and 0xFF}"
            }
        }
    }
}
