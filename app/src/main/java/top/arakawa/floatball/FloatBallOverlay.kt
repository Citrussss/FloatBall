package top.arakawa.floatball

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun FloatBallOverlay(
    expanded: Boolean,
    onBallClick: () -> Unit,
    onBallDrag: (deltaX: Float, deltaY: Float) -> Unit,
    onClose: () -> Unit
) {
    FloatingBallContainer(
        expanded = expanded,
        onExpandedChange = { _ -> onBallClick() },
        onDrag = onBallDrag,
        ballContent = { isExpanded ->
            Card(
                shape = CircleShape,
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
                        text = if (isExpanded) "收起" else "悬浮球",
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        },
        expandedContent = {
            Card(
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
    )
}
