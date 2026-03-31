package top.arakawa.floatball

import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FloatingBallContainer(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onDrag: (deltaX: Float, deltaY: Float) -> Unit,
    modifier: Modifier = Modifier,
    ballContent: @Composable (expanded: Boolean) -> Unit,
    expandedContent: @Composable () -> Unit
) {
    var downRawX by remember { mutableStateOf(0f) }
    var downRawY by remember { mutableStateOf(0f) }
    var lastRawX by remember { mutableStateOf(0f) }
    var lastRawY by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val touchSlop = remember {
        ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.pointerInteropFilter { event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        lastRawX = event.rawX
                        lastRawY = event.rawY
                        dragging = false
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val totalDeltaX = event.rawX - downRawX
                        val totalDeltaY = event.rawY - downRawY
                        if (!dragging) {
                            val distance = kotlin.math.sqrt(
                                totalDeltaX * totalDeltaX + totalDeltaY * totalDeltaY
                            )
                            dragging = distance > touchSlop
                        }

                        if (dragging) {
                            onDrag(
                                event.rawX - lastRawX,
                                event.rawY - lastRawY
                            )
                            lastRawX = event.rawX
                            lastRawY = event.rawY
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (!dragging) {
                            onExpandedChange(!expanded)
                        }
                        dragging = false
                        true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        dragging = false
                        true
                    }

                    else -> false
                }
            }
        ) {
            ballContent(expanded)
        }

        AnimatedVisibility(visible = expanded) {
            expandedContent()
        }
    }
}
