package top.arakawa.floatball

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ServiceLifecycleDispatcher
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import top.arakawa.floatball.ui.theme.FloatBallTheme
import kotlin.math.roundToInt

class FloatBallOverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val lifecycleDispatcher = ServiceLifecycleDispatcher(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceViewModelStore = ViewModelStore()

    private lateinit var windowManager: WindowManager
    private lateinit var ballView: ComposeView
    private lateinit var ballLayoutParams: WindowManager.LayoutParams
    private var panelView: ComposeView? = null
    private var panelLayoutParams: WindowManager.LayoutParams? = null

    private var expanded by mutableStateOf(false)
    private var ballSize = IntSize.Zero
    private var panelSize = IntSize.Zero

    override val lifecycle: Lifecycle
        get() = lifecycleDispatcher.lifecycle

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val viewModelStore: ViewModelStore
        get() = serviceViewModelStore

    override fun onCreate() {
        lifecycleDispatcher.onServicePreSuperOnCreate()
        super.onCreate()
        isRunning = true
        savedStateRegistryController.performAttach()
        savedStateRegistryController.performRestore(null)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        ballLayoutParams = createBallLayoutParams()
        ballView = createBallView()

        windowManager.addView(ballView, ballLayoutParams)
        ballView.post {
            updateBallPosition(ballLayoutParams.x, ballLayoutParams.y)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lifecycleDispatcher.onServicePreSuperOnStart()
        return START_STICKY
    }

    override fun onDestroy() {
        lifecycleDispatcher.onServicePreSuperOnDestroy()
        isRunning = false

        removePanelView()
        if (::ballView.isInitialized && ballView.isAttachedToWindow) {
            windowManager.removeView(ballView)
        }
        serviceViewModelStore.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createBallView(): ComposeView {
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatBallOverlayService)
            setViewTreeViewModelStoreOwner(this@FloatBallOverlayService)
            setViewTreeSavedStateRegistryOwner(this@FloatBallOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

            setContent {
                FloatBallTheme {
                    FloatingBall(
                        expanded = expanded,
                        onClick = { toggleExpanded() },
                        onDrag = { deltaX, deltaY -> moveBallBy(deltaX, deltaY) },
                        onSizeChanged = { size ->
                            ballSize = size
                            if (expanded) {
                                updatePanelPosition()
                            }
                        }
                    )
                }
            }
        }
    }

    private fun createPanelView(): ComposeView {
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatBallOverlayService)
            setViewTreeViewModelStoreOwner(this@FloatBallOverlayService)
            setViewTreeSavedStateRegistryOwner(this@FloatBallOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

            setContent {
                FloatBallTheme {
                    FloatingPanel(
                        onClose = {
                            toggleExpanded()
                        },
                        onSizeChanged = { size ->
                            panelSize = size
                            updatePanelPosition()
                        }
                    )
                }
            }
        }
    }

    private fun moveBallBy(deltaX: Float, deltaY: Float) {
        updateBallPosition(
            targetX = ballLayoutParams.x + deltaX.roundToInt(),
            targetY = ballLayoutParams.y + deltaY.roundToInt()
        )
    }

    private fun toggleExpanded() {
        expanded = !expanded
        if (expanded) {
            showPanelView()
        } else {
            removePanelView()
        }
    }

    private fun showPanelView() {
        if (panelView?.isAttachedToWindow == true) {
            updatePanelPosition()
            return
        }
        val params = createPanelLayoutParams()
        val view = createPanelView()
        panelLayoutParams = params
        panelView = view
        windowManager.addView(view, params)
        view.post {
            updatePanelPosition()
        }
    }

    private fun removePanelView() {
        val view = panelView
        if (view != null && view.isAttachedToWindow) {
            windowManager.removeView(view)
        }
        panelView = null
        panelLayoutParams = null
        panelSize = IntSize.Zero
    }

    private fun updateBallPosition(targetX: Int, targetY: Int) {
        val screenWidth = getScreenWidth()
        val screenHeight = getScreenHeight()
        val ballWidth = ballView.width.takeIf { it > 0 } ?: ballView.measuredWidth
        val ballHeight = ballView.height.takeIf { it > 0 } ?: ballView.measuredHeight

        val maxX = (screenWidth - ballWidth).coerceAtLeast(0)
        val maxY = (screenHeight - ballHeight).coerceAtLeast(0)

        ballLayoutParams.x = targetX.coerceIn(0, maxX)
        ballLayoutParams.y = targetY.coerceIn(0, maxY)
        windowManager.updateViewLayout(ballView, ballLayoutParams)

        if (expanded) {
            updatePanelPosition()
        }
    }

    private fun updatePanelPosition() {
        val view = panelView ?: return
        val params = panelLayoutParams ?: return

        val screenWidth = getScreenWidth()
        val screenHeight = getScreenHeight()
        val ballWidth = ballSize.width.takeIf { it > 0 } ?: ballView.width
        val ballHeight = ballSize.height.takeIf { it > 0 } ?: ballView.height
        val panelWidth = panelSize.width.takeIf { it > 0 } ?: view.width
        val panelHeight = panelSize.height.takeIf { it > 0 } ?: view.height
        val gap = 12.dpPx()

        val preferredX = ballLayoutParams.x + (ballWidth - panelWidth) / 2
        val preferredY = ballLayoutParams.y + (ballHeight - panelHeight) / 2

//        val belowY = ballLayoutParams.y + ballHeight + gap
//        val aboveY = ballLayoutParams.y - panelHeight - gap
//        val targetY = if (belowY + panelHeight <= screenHeight || aboveY < 0) {
//            belowY
//        } else {
//            aboveY
//        }

        params.x = preferredX.coerceIn(0, (screenWidth - panelWidth).coerceAtLeast(0))
        params.y = preferredY.coerceIn(0, (screenHeight - panelHeight).coerceAtLeast(0))
        windowManager.updateViewLayout(view, params)
    }

    private fun getScreenWidth(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.width()
        } else {
            @Suppress("DEPRECATION")
            resources.displayMetrics.widthPixels
        }
    }

    private fun getScreenHeight(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.height()
        } else {
            @Suppress("DEPRECATION")
            resources.displayMetrics.heightPixels
        }
    }

    private fun createBallLayoutParams(): WindowManager.LayoutParams {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 260
        }
    }

    private fun createPanelLayoutParams(): WindowManager.LayoutParams {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ballLayoutParams.x
            y = ballLayoutParams.y
        }
    }

    private fun Int.dpPx(): Int {
        return (this * resources.displayMetrics.density).roundToInt()
    }

    companion object {
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatBallOverlayService::class.java)
            context.startService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatBallOverlayService::class.java))
        }
    }
}
