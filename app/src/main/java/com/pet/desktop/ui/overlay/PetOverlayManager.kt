package com.pet.desktop.ui.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import androidx.appcompat.view.ContextThemeWrapper
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.pet.desktop.R
import com.pet.desktop.domain.model.GrowthStage
import com.pet.desktop.domain.model.PetAnimation
import com.pet.desktop.domain.model.PetState
import com.pet.desktop.live2d.FaceParams
import com.pet.desktop.live2d.PetModel
import com.pet.desktop.live2d.PetModelLoader
import com.pet.desktop.live2d.PetParameterDriver
import com.pet.desktop.live2d.PetRenderView
import android.webkit.WebView
import android.webkit.WebSettings
import com.pet.desktop.util.Constants
import com.pet.desktop.util.GeneratedSpriteSkinStore
import com.pet.desktop.util.GifLoader
import pl.droidsonroids.gif.GifImageView
import java.io.File

class PetOverlayManager(
    private val context: Context,
    private val onPetTapped: () -> Unit,
    private val onMessageSent: (String) -> Unit,
    private val onFeedTapped: () -> Unit = {},
    private val onPlayTapped: () -> Unit = {},
    private val onRestTapped: () -> Unit = {}
) {
    private val themedContext: Context = ContextThemeWrapper(context, R.style.Theme_DesktopPet)
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())

    private var petView: View? = null
    private var bubbleView: View? = null
    private var chatDialogView: View? = null
    private var petGifView: GifImageView? = null
    private var petLive2dView: PetRenderView? = null
    private var petWebView: WebView? = null
    private var live2dModel: PetModel? = null
    private var isLive2dMode = false
    private var isWebLive2dMode = false

    private var petParams: WindowManager.LayoutParams? = null
    private var quickMenuView: View? = null
    private var isChatOpen = false
    private var longPressRunnable: Runnable? = null
    private var isPetDragging = false
    private var currentDragAnimation: String? = null
    private var lastAnimation: PetAnimation = PetAnimation.IDLE
    private var lastStage: GrowthStage = GrowthStage.BABY

    private val petSizePx = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        Constants.PET_OVERLAY_SIZE_DP.toFloat(),
        context.resources.displayMetrics
    ).toInt()

    @SuppressLint("ClickableViewAccessibility")
    fun showPet() {
        if (petView != null) return

        petView = LayoutInflater.from(themedContext).inflate(R.layout.overlay_pet, null)
        petGifView = petView?.findViewById(R.id.gif_pet)
        petLive2dView = petView?.findViewById(R.id.live2d_pet)
        petWebView = petView?.findViewById(R.id.webview_live2d)

        petParams = createOverlayParams(petSizePx, petSizePx).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 300
        }

        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var lastRawX = 0f
        var lastRawY = 0f
        var isDragging = false

        petView?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = petParams!!.x
                    initY = petParams!!.y
                    touchX = event.rawX
                    touchY = event.rawY
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    isDragging = false
                    isPetDragging = false
                    currentDragAnimation = null
                    longPressRunnable = Runnable { showQuickMenu() }
                    handler.postDelayed(longPressRunnable!!, 500)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    val stepDx = event.rawX - lastRawX
                    val stepDy = event.rawY - lastRawY
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    if (dx * dx + dy * dy > Constants.DRAG_THRESHOLD_PX * Constants.DRAG_THRESHOLD_PX) {
                        isDragging = true
                        isPetDragging = true
                        longPressRunnable?.let { handler.removeCallbacks(it) }
                        updateDragRunAnimation(stepDx, stepDy, dx, dy)
                    }
                    petParams!!.x = initX + dx.toInt()
                    petParams!!.y = initY + dy.toInt()
                    windowManager.updateViewLayout(petView, petParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    longPressRunnable?.let { handler.removeCallbacks(it) }
                    if (isPetDragging) {
                        isPetDragging = false
                        currentDragAnimation = null
                        updateAnimation(lastAnimation, lastStage)
                    }
                    if (!isDragging && quickMenuView == null) {
                        onPetTapped()
                    }
                    true
                }
                else -> false
            }
        }

        windowManager.addView(petView, petParams)

        // Setup skin mode AFTER view is attached to window (WebView needs it)
        val skinId = context.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
            .getString("selected_skin", "skin_gremlin") ?: "skin_gremlin"
        handler.postDelayed({ setupSkinMode(skinId) }, 200)
        updateAnimation(PetAnimation.IDLE, GrowthStage.BABY)
    }

    fun hidePet() {
        hideQuickMenu()
        hideChatDialog()
        hideBubble()
        petWebView?.let { wv ->
            wv.loadUrl("about:blank")
            wv.destroy()
        }
        petWebView = null
        petLive2dView = null
        petView?.let {
            windowManager.removeView(it)
            petView = null
            petGifView = null
        }
    }

    fun updateAnimation(animation: PetAnimation, stage: GrowthStage) {
        lastAnimation = animation
        lastStage = stage
        val skinId = context.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
            .getString("selected_skin", "skin_gremlin") ?: "skin_gremlin"
        if (isPetDragging && GeneratedSpriteSkinStore.isGeneratedSkin(skinId)) return
        if (GeneratedSpriteSkinStore.isGeneratedSkin(skinId)) {
            val drawable = GeneratedSpriteSkinStore.loadAnimationDrawable(context, skinId, animation)
            handler.post {
                petGifView?.let { view ->
                    if (drawable != null) {
                        view.setImageDrawable(drawable)
                        (drawable as? android.graphics.drawable.Animatable)?.start()
                    } else view.setImageResource(R.drawable.pet_placeholder)
                }
            }
            return
        }

        val gif = GifLoader.loadGif(context, stage, animation)
        handler.post {
            petGifView?.let { view ->
                if (gif != null) {
                    view.setImageDrawable(gif)
                } else {
                    view.setImageResource(R.drawable.pet_placeholder)
                }
            }
        }
    }

    private fun updateDragRunAnimation(stepDx: Float, stepDy: Float, totalDx: Float, totalDy: Float) {
        val skinId = context.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
            .getString("selected_skin", "skin_gremlin") ?: "skin_gremlin"
        if (!GeneratedSpriteSkinStore.isGeneratedSkin(skinId)) return

        val direction = dragDirectionName(stepDx, stepDy, totalDx, totalDy)
            ?: currentDragAnimation
            ?: return
        if (direction == currentDragAnimation) return
        currentDragAnimation = direction

        val drawable = GeneratedSpriteSkinStore.loadNamedAnimationDrawable(context, skinId, direction)
        handler.post {
            petGifView?.let { view ->
                if (drawable != null) {
                    view.setImageDrawable(drawable)
                    (drawable as? android.graphics.drawable.Animatable)?.start()
                } else view.setImageResource(R.drawable.pet_placeholder)
            }
        }
    }

    private fun dragDirectionName(stepDx: Float, stepDy: Float, totalDx: Float, totalDy: Float): String? {
        val vx = if (kotlin.math.abs(stepDx) >= 1.5f) stepDx else totalDx
        val vy = if (kotlin.math.abs(stepDy) >= 1.5f) stepDy else totalDy
        val ax = kotlin.math.abs(vx)
        val ay = kotlin.math.abs(vy)
        if (ax < Constants.DRAG_THRESHOLD_PX && ay < Constants.DRAG_THRESHOLD_PX) return null

        val horizontal = when {
            vx > 0 -> "right"
            vx < 0 -> "left"
            else -> null
        }
        val vertical = when {
            vy > 0 -> "down"
            vy < 0 -> "up"
            else -> null
        }

        return when {
            horizontal != null && vertical != null && ax > ay * 0.45f && ay > ax * 0.45f ->
                "run_${vertical}_${horizontal}"
            ax >= ay && horizontal != null -> "run_$horizontal"
            vertical != null -> "run_$vertical"
            else -> null
        }
    }

    fun showBubble(text: String, durationMs: Long = Constants.CHAT_BUBBLE_DURATION_MS) {
        hideBubble()

        bubbleView = LayoutInflater.from(themedContext).inflate(R.layout.overlay_chat_bubble, null)
        bubbleView?.findViewById<TextView>(R.id.tv_bubble_text)?.text = text

        val params = createOverlayParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (petParams?.x ?: 100) + petSizePx / 2
            y = (petParams?.y ?: 300) - 80
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }

        windowManager.addView(bubbleView, params)
        handler.postDelayed({ hideBubble() }, durationMs)
    }

    private fun hideBubble() {
        bubbleView?.let {
            try { windowManager.removeView(it) } catch (_: Exception) {}
            bubbleView = null
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun showChatDialog() {
        if (isChatOpen) return
        isChatOpen = true

        chatDialogView = LayoutInflater.from(themedContext).inflate(R.layout.overlay_chat_dialog, null)

        val params = createOverlayParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            (context.resources.displayMetrics.heightPixels * 0.5).toInt()
        ).apply {
            gravity = Gravity.BOTTOM
            flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND
            dimAmount = 0.3f
        }

        val etInput = chatDialogView?.findViewById<EditText>(R.id.et_chat_input)
        val btnSend = chatDialogView?.findViewById<ImageButton>(R.id.btn_send)
        val btnClose = chatDialogView?.findViewById<ImageButton>(R.id.btn_close_chat)

        btnSend?.setOnClickListener {
            val text = etInput?.text?.toString()?.trim()
            if (!text.isNullOrEmpty()) {
                onMessageSent(text)
                etInput.text.clear()
            }
        }

        btnClose?.setOnClickListener { hideChatDialog() }

        chatDialogView?.findViewById<Button>(R.id.btn_feed)?.setOnClickListener { onFeedTapped() }
        chatDialogView?.findViewById<Button>(R.id.btn_play)?.setOnClickListener { onPlayTapped() }
        chatDialogView?.findViewById<Button>(R.id.btn_rest)?.setOnClickListener { onRestTapped() }

        windowManager.addView(chatDialogView, params)
    }

    fun hideChatDialog() {
        if (!isChatOpen) return
        isChatOpen = false
        chatDialogView?.let {
            try { windowManager.removeView(it) } catch (_: Exception) {}
            chatDialogView = null
        }
    }

    fun addChatMessage(sender: String, text: String) {
        val container = chatDialogView?.findViewById<LinearLayout>(R.id.chat_messages_container)
            ?: return
        val scrollView = container.parent as? ScrollView
        val isUser = sender != "小宠"

        handler.post {
            val row = LinearLayout(themedContext).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 12 }
                gravity = if (isUser) Gravity.END else Gravity.START
            }

            if (!isUser) {
                val avatar = ImageView(themedContext).apply {
                    layoutParams = LinearLayout.LayoutParams(56, 56).apply { marginEnd = 8; gravity = Gravity.BOTTOM }
                    setImageResource(R.drawable.pet_placeholder)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                row.addView(avatar)
            }

            val bubble = TextView(themedContext).apply {
                this.text = text
                textSize = 14f
                setTextColor(0xFF333333.toInt())
                setPadding(28, 16, 28, 16)
                maxWidth = (context.resources.displayMetrics.widthPixels * 0.65).toInt()
                setBackgroundResource(if (isUser) R.drawable.chat_bubble_user else R.drawable.chat_bubble_pet)
            }
            row.addView(bubble)

            container.addView(row)
            scrollView?.post { scrollView.fullScroll(View.FOCUS_DOWN) }
        }
    }

    private fun showQuickMenu() {
        if (quickMenuView != null) { hideQuickMenu(); return }

        quickMenuView = LayoutInflater.from(themedContext).inflate(R.layout.overlay_quick_menu, null)
        val params = createOverlayParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (petParams?.x ?: 100) - 40
            y = (petParams?.y ?: 300) - 70
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        quickMenuView?.findViewById<View>(R.id.menu_feed)?.setOnClickListener { onFeedTapped(); hideQuickMenu() }
        quickMenuView?.findViewById<View>(R.id.menu_play)?.setOnClickListener { onPlayTapped(); hideQuickMenu() }
        quickMenuView?.findViewById<View>(R.id.menu_rest)?.setOnClickListener { onRestTapped(); hideQuickMenu() }
        quickMenuView?.findViewById<View>(R.id.menu_chat)?.setOnClickListener { onPetTapped(); hideQuickMenu() }
        quickMenuView?.findViewById<View>(R.id.menu_hide)?.setOnClickListener { hideQuickMenu() }
        windowManager.addView(quickMenuView, params)
        handler.postDelayed({ hideQuickMenu() }, 5000)
    }

    private fun hideQuickMenu() {
        quickMenuView?.let {
            try { windowManager.removeView(it) } catch (_: Exception) {}
            quickMenuView = null
        }
    }

    fun updateStatusPanel(state: PetState) {
        val view = chatDialogView ?: return
        handler.post {
            val stageLabel = when (state.growthStage) {
                GrowthStage.BABY -> "幼生"
                GrowthStage.CHILD -> "幼年"
                GrowthStage.TEEN -> "青春"
                GrowthStage.ADULT -> "成年"
            }
            view.findViewById<TextView>(R.id.tv_pet_info)?.text = "${state.name} · $stageLabel"

            val nextThreshold = when (state.growthStage) {
                GrowthStage.BABY -> 500
                GrowthStage.CHILD -> 2000
                GrowthStage.TEEN -> 5000
                GrowthStage.ADULT -> state.xp.coerceAtLeast(1)
            }
            val currentBase = state.growthStage.xpThreshold
            val xpProgress = if (nextThreshold > currentBase)
                ((state.xp - currentBase) * 100) / (nextThreshold - currentBase) else 100
            view.findViewById<ProgressBar>(R.id.pb_xp)?.progress = xpProgress.coerceIn(0, 100)

            view.findViewById<ProgressBar>(R.id.pb_hunger)?.progress = state.hunger
            view.findViewById<ProgressBar>(R.id.pb_happiness)?.progress = state.happiness
            view.findViewById<ProgressBar>(R.id.pb_energy)?.progress = state.energy
            view.findViewById<ProgressBar>(R.id.pb_affection)?.progress = state.affection
        }
    }

    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    private fun setupSkinMode(skinId: String) {
        if (GifLoader.isLive2dSkin(skinId)) {
            isLive2dMode = false
            isWebLive2dMode = true
            live2dModel = null
            handler.post {
                petGifView?.visibility = View.GONE
                petLive2dView?.visibility = View.GONE
                petWebView?.visibility = View.VISIBLE
                petWebView?.let { wv ->
                    wv.settings.javaScriptEnabled = true
                    wv.settings.domStorageEnabled = true
                    wv.settings.allowFileAccess = true
                    wv.settings.allowFileAccessFromFileURLs = true
                    wv.settings.allowUniversalAccessFromFileURLs = true
                    wv.settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    wv.settings.useWideViewPort = false
                    wv.setBackgroundColor(0x00000000)
                    wv.setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    wv.isClickable = false
                    wv.isFocusable = false
                    wv.isFocusableInTouchMode = false
                    wv.webChromeClient = object : android.webkit.WebChromeClient() {
                        override fun onConsoleMessage(msg: android.webkit.ConsoleMessage): Boolean {
                            android.util.Log.w("Live2DWebView", "${msg.messageLevel()}: ${msg.message()}")
                            return true
                        }
                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            android.util.Log.w("Live2DWebView", "title: $title")
                        }
                    }
                    android.util.Log.w("Live2DWebView", "Loading Live2D model from WebView")
                    wv.loadUrl("file:///android_asset/live2d_web/index.html")
                }
            }
        } else if (GeneratedSpriteSkinStore.isGeneratedSkin(skinId)) {
            isLive2dMode = false
            isWebLive2dMode = false
            live2dModel = null
            handler.post {
                petGifView?.visibility = View.VISIBLE
                petLive2dView?.visibility = View.GONE
                petWebView?.visibility = View.GONE
            }
            updateAnimation(PetAnimation.IDLE, GrowthStage.BABY)
        } else if (skinId.startsWith("custom:")) {
            val modelName = skinId.removePrefix("custom:")
            val modelDir = File(context.filesDir, "custom_models/$modelName")
            val model = PetModelLoader.loadFromFiles(modelDir)
            if (model != null) {
                isLive2dMode = true
                isWebLive2dMode = false
                live2dModel = model
                handler.post {
                    petLive2dView?.model = model
                    petGifView?.visibility = View.GONE
                    petLive2dView?.visibility = View.VISIBLE
                    petWebView?.visibility = View.GONE
                    petLive2dView?.updateAndDraw()
                }
            } else {
                isLive2dMode = false
                isWebLive2dMode = false
                live2dModel = null
                handler.post {
                    petGifView?.visibility = View.VISIBLE
                    petLive2dView?.visibility = View.GONE
                    petWebView?.visibility = View.GONE
                }
            }
        } else {
            isLive2dMode = false
            isWebLive2dMode = false
            live2dModel = null
            handler.post {
                petGifView?.visibility = View.VISIBLE
                petLive2dView?.visibility = View.GONE
                petWebView?.visibility = View.GONE
            }
        }
    }

    fun reloadSkin() {
        val skinId = context.getSharedPreferences("pet_config", android.content.Context.MODE_PRIVATE)
            .getString("selected_skin", "skin_gremlin") ?: "skin_gremlin"
        android.util.Log.d("Live2DWebView", "reloadSkin called with skinId=$skinId isLive2d=${GifLoader.isLive2dSkin(skinId)}")
        setupSkinMode(skinId)
        if (GeneratedSpriteSkinStore.isGeneratedSkin(skinId)) {
            handler.post {
                val drawable = GeneratedSpriteSkinStore.loadAnimationDrawable(context, skinId, PetAnimation.IDLE)
                if (drawable != null) {
                    petGifView?.setImageDrawable(drawable)
                    (drawable as? android.graphics.drawable.Animatable)?.start()
                } else petGifView?.setImageResource(R.drawable.pet_placeholder)
            }
        } else if (!GifLoader.isLive2dSkin(skinId) && !skinId.startsWith("custom:")) {
            handler.post {
                val gif = GifLoader.loadGif(context, GrowthStage.BABY, PetAnimation.IDLE)
                if (gif != null) petGifView?.setImageDrawable(gif)
                else petGifView?.setImageResource(R.drawable.pet_placeholder)
            }
        }
    }

    fun updateLive2dFace(face: FaceParams) {
        if (isWebLive2dMode) {
            handler.post {
                petWebView?.evaluateJavascript(
                    "try{setSmile(${face.smile});setHeadAngleX(${face.headAngleY});setHeadAngleZ(${face.headAngleZ});setEyeOpenL(${face.eyeOpenL});setEyeOpenR(${face.eyeOpenR})}catch(e){}",
                    null
                )
            }
            return
        }
        val model = live2dModel ?: return
        if (!isLive2dMode) return
        handler.post {
            PetParameterDriver.driveFromFace(model, face)
            petLive2dView?.updateAndDraw()
        }
    }

    fun updateLive2dState(state: PetState) {
        val model = live2dModel ?: return
        if (!isLive2dMode) return
        handler.post {
            PetParameterDriver.driveFromState(model, state)
            petLive2dView?.updateAndDraw()
        }
    }

    fun isChatDialogOpen(): Boolean = isChatOpen

    private fun createOverlayParams(w: Int, h: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
}
