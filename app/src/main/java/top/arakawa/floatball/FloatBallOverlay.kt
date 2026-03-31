package top.arakawa.floatball

import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun FloatingBall(
    expanded: Boolean,
    onClick: () -> Unit,
    onDrag: (deltaX: Float, deltaY: Float) -> Unit,
    onSizeChanged: (IntSize) -> Unit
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

    Card(
        shape = CircleShape,
        modifier = Modifier
            .onSizeChanged(onSizeChanged)
            .pointerInteropFilter { event ->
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
                            onDrag(event.rawX - lastRawX, event.rawY - lastRawY)
                            lastRawX = event.rawX
                            lastRawY = event.rawY
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (!dragging) {
                            onClick()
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
            },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f))
            )
            Text(
                text = if (expanded) "收起" else "悬浮球",
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
fun FloatingPanel(
    onClose: () -> Unit,
    onSizeChanged: (IntSize) -> Unit
) {
    Card(
        modifier = Modifier.onSizeChanged(onSizeChanged),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "这是运行在 Service 里的 Compose 悬浮层。",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onClose) {
                Text("关闭悬浮球")
            }
        }
    }
}
