package com.sifat.appgate

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.ActionMode
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.roundToInt

class OverlayController(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var challengeRoot: View? = null
    private var durationRoot: View? = null
    private var timerRoot: View? = null
    private var timerParams: WindowManager.LayoutParams? = null
    private var timerTextView: TextView? = null
    private var pasteFlashRunnable: Runnable? = null
    private var lastTimerText: String = ""
    private var lastTimerUrgent: Boolean = false

    fun isChallengeShowing(): Boolean = challengeRoot != null

    fun isAnyModalShowing(): Boolean = challengeRoot != null || durationRoot != null

    private fun overlayType(): Int {
        return if (Settings.canDrawOverlays(context)) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        }
    }

    private fun dp(value: Int): Int {
        return (value * context.resources.displayMetrics.density).roundToInt()
    }

    fun showChallenge(
        challenge: String,
        bonusRemaining: Int,
        onOpen: () -> Unit,
        onBonus: () -> Unit,
        onCancel: () -> Unit,
    ) {
        if (challengeRoot != null) return

        val wrapper = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    dismissChallenge()
                    onCancel()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }

        val cardView = LayoutInflater.from(context).inflate(R.layout.overlay_challenge, wrapper, false)
        wrapper.addView(cardView)

        val glassCard = cardView.findViewById<LinearLayout>(R.id.glassCard)
        val challengeText = cardView.findViewById<TextView>(R.id.challengeText)
        val inputWell = cardView.findViewById<LinearLayout>(R.id.inputWell)
        val inputEdit = cardView.findViewById<EditText>(R.id.challengeInput)
        val bonusBtn = cardView.findViewById<TextView>(R.id.bonusBtn)
        val cancelBtn = cardView.findViewById<TextView>(R.id.cancelBtn)
        val openBtn = cardView.findViewById<TextView>(R.id.openBtn)

        val blurEnabled = windowManager.isCrossWindowBlurEnabled
        glassCard.setBackgroundResource(
            if (blurEnabled) R.drawable.bg_glass_card else R.drawable.bg_glass_card_fallback,
        )

        challengeText.text = ChallengeEngine.buildHighlightedText(challenge, "")

        bonusBtn.text = "3m · $bonusRemaining"
        if (bonusRemaining > 0) {
            bonusBtn.isEnabled = true
            bonusBtn.isClickable = true
            bonusBtn.setBackgroundResource(R.drawable.bg_btn_bonus)
            bonusBtn.setTextColor(Color.argb(230, 255, 255, 255))
        } else {
            bonusBtn.isEnabled = false
            bonusBtn.isClickable = false
            bonusBtn.setBackgroundResource(R.drawable.bg_btn_disabled)
            bonusBtn.setTextColor(Color.argb(72, 255, 255, 255))
        }

        fun updateOpenButton(enabled: Boolean) {
            openBtn.isEnabled = enabled
            openBtn.isClickable = enabled
            if (enabled) {
                openBtn.setBackgroundResource(R.drawable.bg_btn_open)
                openBtn.setTextColor(Color.rgb(11, 15, 20))
            } else {
                openBtn.setBackgroundResource(R.drawable.bg_btn_disabled)
                openBtn.setTextColor(Color.argb(72, 255, 255, 255))
            }
        }
        updateOpenButton(false)

        fun syncInputBorder(hasTypo: Boolean) {
            inputWell.setBackgroundResource(
                if (hasTypo) R.drawable.bg_input_well_error else R.drawable.bg_input_well,
            )
        }

        fun flashPasteError() {
            pasteFlashRunnable?.let { mainHandler.removeCallbacks(it) }
            inputWell.setBackgroundResource(R.drawable.bg_input_well_error)
            val r = Runnable {
                pasteFlashRunnable = null
                val state = ChallengeEngine.evaluate(challenge, inputEdit.text?.toString().orEmpty())
                syncInputBorder(state.hasTypo)
            }
            pasteFlashRunnable = r
            mainHandler.postDelayed(r, 450L)
        }

        // Disable paste, selection action modes, suggestions, and multi-char insertions
        inputEdit.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE
        inputEdit.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        inputEdit.isLongClickable = false
        val emptyActionMode = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?) = false
            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?) = false
            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?) = false
            override fun onDestroyActionMode(mode: ActionMode?) {}
        }
        inputEdit.customSelectionActionModeCallback = emptyActionMode
        inputEdit.customInsertionActionModeCallback = emptyActionMode

        val noPasteFilter = InputFilter { source, start, end, _, _, _ ->
            val len = end - start
            if (len == 0) {
                return@InputFilter null // Allow backspace / deletion
            }
            if (len > 1) {
                flashPasteError()
                return@InputFilter ""
            }
            val ch = source[start]
            if (ch == '\n' || ch == '\r') {
                flashPasteError()
                return@InputFilter ""
            }
            null
        }
        inputEdit.filters = arrayOf(noPasteFilter)

        inputEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val typed = s?.toString().orEmpty()
                val match = ChallengeEngine.evaluate(challenge, typed)
                challengeText.text = ChallengeEngine.buildHighlightedText(challenge, typed)
                syncInputBorder(match.hasTypo)
                updateOpenButton(match.isExactMatch)
            }
        })

        bonusBtn.setOnClickListener {
            if (bonusRemaining > 0) {
                dismissChallenge()
                onBonus()
            }
        }
        cancelBtn.setOnClickListener {
            dismissChallenge()
            onCancel()
        }
        openBtn.setOnClickListener {
            val typed = inputEdit.text?.toString().orEmpty()
            if (typed == challenge) {
                dismissChallenge()
                onOpen()
            }
        }

        val screenWidth = context.resources.displayMetrics.widthPixels
        val cardWidth = minOf((screenWidth * 0.90f).roundToInt(), dp(380))

        val params = WindowManager.LayoutParams(
            cardWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(76)
            dimAmount = 0.28f
            blurBehindRadius = 48
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
        }

        try {
            windowManager.addView(wrapper, params)
            challengeRoot = wrapper
            inputEdit.post {
                inputEdit.requestFocus()
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showSoftInput(inputEdit, InputMethodManager.SHOW_IMPLICIT)
            }
        } catch (_e: Exception) {
            challengeRoot = null
        }
    }

    fun dismissChallenge() {
        pasteFlashRunnable?.let {
            mainHandler.removeCallbacks(it)
            pasteFlashRunnable = null
        }
        val view = challengeRoot ?: return
        challengeRoot = null
        try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view.windowToken, 0)
        } catch (_e: Exception) {
        }
        try {
            windowManager.removeViewImmediate(view)
        } catch (_e: Exception) {
        }
    }

    fun showDurationPicker(
        defaultMinutes: Int = ChallengeEngine.DEFAULT_DURATION_MINUTES,
        onStart: (Int) -> Unit,
        onCancel: () -> Unit,
    ) {
        if (durationRoot != null) return

        val wrapper = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    dismissDurationPicker()
                    onCancel()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }

        val cardView = LayoutInflater.from(context).inflate(
            R.layout.overlay_duration_picker,
            wrapper,
            false,
        )
        wrapper.addView(cardView)

        val glassCard = cardView.findViewById<LinearLayout>(R.id.durationGlassCard)
        val valueText = cardView.findViewById<TextView>(R.id.durationValueText)
        val seekBar = cardView.findViewById<SeekBar>(R.id.durationSeekBar)
        val cancelBtn = cardView.findViewById<TextView>(R.id.durationCancelBtn)
        val startBtn = cardView.findViewById<TextView>(R.id.durationStartBtn)

        val blurEnabled = windowManager.isCrossWindowBlurEnabled
        glassCard.setBackgroundResource(
            if (blurEnabled) R.drawable.bg_glass_card else R.drawable.bg_glass_card_fallback,
        )

        var selectedMinutes = defaultMinutes.coerceIn(
            ChallengeEngine.MIN_DURATION_MINUTES,
            ChallengeEngine.MAX_DURATION_MINUTES,
        )
        seekBar.max = ChallengeEngine.MAX_DURATION_STEPS
        seekBar.progress = ChallengeEngine.stepForDurationMinutes(selectedMinutes)
        valueText.text = "${selectedMinutes}m"

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                selectedMinutes = ChallengeEngine.durationMinutesForStep(progress)
                valueText.text = "${selectedMinutes}m"
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        cancelBtn.setOnClickListener {
            dismissDurationPicker()
            onCancel()
        }
        startBtn.setOnClickListener {
            dismissDurationPicker()
            onStart(selectedMinutes)
        }

        val screenWidth = context.resources.displayMetrics.widthPixels
        val cardWidth = minOf((screenWidth * 0.84f).roundToInt(), dp(330))

        val params = WindowManager.LayoutParams(
            cardWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
            dimAmount = 0.28f
            blurBehindRadius = 48
        }

        try {
            windowManager.addView(wrapper, params)
            durationRoot = wrapper
        } catch (_e: Exception) {
            durationRoot = null
        }
    }

    fun dismissDurationPicker() {
        val view = durationRoot ?: return
        durationRoot = null
        try {
            windowManager.removeViewImmediate(view)
        } catch (_e: Exception) {
        }
    }

    fun showTimerPill(initialSeconds: Int) {
        if (timerRoot != null) {
            updateTimerPill(initialSeconds)
            return
        }

        val root = LayoutInflater.from(context).inflate(R.layout.overlay_timer_pill, null)
        val label = root.findViewById<TextView>(R.id.timerPillText)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(14)
            y = dp(48)
            blurBehindRadius = 32
        }

        // Smooth drag so Sifat can move the pill to any corner
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        root.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).roundToInt()
                    val dy = (event.rawY - touchY).roundToInt()
                    if (abs(dx) > 2 || abs(dy) > 2) {
                        val metrics = context.resources.displayMetrics
                        val maxX = (metrics.widthPixels - root.width).coerceAtLeast(0)
                        val maxY = (metrics.heightPixels - root.height - dp(24)).coerceAtLeast(dp(24))
                        params.x = (initialX - dx).coerceIn(0, maxX)
                        params.y = (initialY + dy).coerceIn(dp(24), maxY)
                        try {
                            windowManager.updateViewLayout(root, params)
                        } catch (_e: Exception) {
                        }
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(root, params)
            timerRoot = root
            timerParams = params
            timerTextView = label
            lastTimerText = ""
            lastTimerUrgent = false
            updateTimerPill(initialSeconds)
        } catch (_e: Exception) {
            timerRoot = null
            timerParams = null
            timerTextView = null
        }
    }

    fun updateTimerPill(remainingSeconds: Int) {
        val label = timerTextView ?: return
        val root = timerRoot ?: return
        val clamped = remainingSeconds.coerceAtLeast(0)
        val text = ChallengeEngine.formatCountdown(clamped)
        val urgent = clamped <= 10

        if (text != lastTimerText) {
            lastTimerText = text
            label.text = text
        }
        if (urgent != lastTimerUrgent) {
            lastTimerUrgent = urgent
            root.setBackgroundResource(
                if (urgent) R.drawable.bg_timer_pill_urgent else R.drawable.bg_timer_pill,
            )
            label.setTextColor(
                if (urgent) Color.WHITE else Color.argb(230, 255, 255, 255),
            )
        }
    }

    fun hideTimerPill() {
        val view = timerRoot ?: return
        timerRoot = null
        timerParams = null
        timerTextView = null
        lastTimerText = ""
        lastTimerUrgent = false
        try {
            windowManager.removeViewImmediate(view)
        } catch (_e: Exception) {
        }
    }
}
