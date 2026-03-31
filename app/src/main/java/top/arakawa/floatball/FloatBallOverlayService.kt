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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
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
    private lateinit var overlayView: ComposeView
    private lateinit var layoutParams: WindowManager.LayoutParams

    private var expanded by mutableStateOf(false)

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
        layoutParams = createLayoutParams()
        overlayView = createOverlayView()

        windowManager.addView(overlayView, layoutParams)
        overlayView.post {
            applyConstrainedPosition(layoutParams.x, layoutParams.y)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lifecycleDispatcher.onServicePreSuperOnStart()
        return START_STICKY
    }

    override fun onDestroy() {
        lifecycleDispatcher.onServicePreSuperOnDestroy()
        isRunning = false

        if (::overlayView.isInitialized && overlayView.isAttachedToWindow) {
            windowManager.removeView(overlayView)
        }
        serviceViewModelStore.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createOverlayView(): ComposeView {
        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatBallOverlayService)
            setViewTreeViewModelStoreOwner(this@FloatBallOverlayService)
            setViewTreeSavedStateRegistryOwner(this@FloatBallOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)

            setContent {
                val outPadding by animateDpAsState(
                    targetValue = if (expanded) 150.dp else 0.dp,
                    label = "float_ball_outer_padding"
                )
                FloatBallTheme {
                    Box(
                        modifier = Modifier
                            .background(Color.Red)
                            .defaultMinSize(200.dp, 200.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(Color.Blue)
                                .defaultMinSize(outPadding, outPadding)
                        ) {

                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                        ) {
                            FloatBallOverlay(
                                expanded = false,//不要修改expanded
                                onBallClick = { toggleExpanded() },
                                onBallDrag = { deltaX, deltaY ->
                                    updateOverlayPosition(
                                        deltaX,
                                        deltaY
                                    )
                                },
                                onClose = { stopSelf() }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun updateOverlayPosition(deltaX: Float, deltaY: Float) {
        applyConstrainedPosition(
            targetX = layoutParams.x + deltaX.roundToInt(),
            targetY = layoutParams.y + deltaY.roundToInt()
        )
    }

    private fun toggleExpanded() {
        expanded = !expanded
        overlayView.post {
            applyConstrainedPosition(layoutParams.x, layoutParams.y)
        }
    }

    private fun applyConstrainedPosition(targetX: Int, targetY: Int) {
        val screenWidth = getScreenWidth()
        val screenHeight = getScreenHeight()
        val overlayWidth = overlayView.width.takeIf { it > 0 } ?: overlayView.measuredWidth
        val overlayHeight = overlayView.height.takeIf { it > 0 } ?: overlayView.measuredHeight

        val maxX = (screenWidth - overlayWidth).coerceAtLeast(0)
        val maxY = (screenHeight - overlayHeight).coerceAtLeast(0)

        layoutParams.x = targetX.coerceIn(0, maxX)
        layoutParams.y = targetY.coerceIn(0, maxY)
        windowManager.updateViewLayout(overlayView, layoutParams)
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

    private fun createLayoutParams(): WindowManager.LayoutParams {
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
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 260
        }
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
