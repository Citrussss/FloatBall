package top.arakawa.floatball

import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 悬浮球
 */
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
            .size(Constant.ballSize)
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
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size((if (expanded) 0.7 else 0.3) * Constant.ballSize)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f))
            )
        }
    }
}

/**
 * 展开后的视图
 */
@Composable
fun FloatingPanel(
    anchorCenter: IntOffset,
    visiblePanelSize: IntSize,
    contentReady: Boolean,
    onClose: () -> Unit,
    onSizeChanged: (IntSize) -> Unit
) {
    val subBallCount = 6
    val baseOrbitRadius = Constant.ballSize
    val subBallSize = Constant.ballSize * Constant.subBallScale
    val minOrbitRadius = baseOrbitRadius * Constant.minOrbitRadiusScale
    val maxOrbitRadius = baseOrbitRadius * Constant.maxOrbitRadiusScale
    val panelSize = Constant.ballSize + maxOrbitRadius * 2 + subBallSize
    val density = LocalDensity.current
    val mainBallRadiusPx = with(density) { (Constant.ballSize / 2).roundToPx() }
    val subBallRadiusPx = with(density) { (subBallSize / 2).roundToPx() }
    val panelSizePx = with(density) { panelSize.roundToPx() }
    val baseOrbitRadiusPx = with(density) { baseOrbitRadius.roundToPx() }
    val minOrbitRadiusPx = with(density) { minOrbitRadius.roundToPx() }
    val maxOrbitRadiusPx = with(density) { maxOrbitRadius.roundToPx() }
    val layout = remember(
        anchorCenter,
        baseOrbitRadiusPx,
        minOrbitRadiusPx,
        maxOrbitRadiusPx,
        subBallRadiusPx,
        visiblePanelSize,
        subBallCount
    ) {
        calculateSubBallLayout(
            anchorCenter = anchorCenter,
            panelWidth = visiblePanelSize.width.coerceAtLeast(1),
            panelHeight = visiblePanelSize.height.coerceAtLeast(1),
            baseOrbitRadius = baseOrbitRadiusPx,
            minOrbitRadius = minOrbitRadiusPx,
            maxOrbitRadius = maxOrbitRadiusPx,
            subBallRadius = subBallRadiusPx,
            subBallCount = subBallCount,
            minCenterDistance = subBallRadiusPx * 2 + with(density) { 8.dp.roundToPx() }
        )
    }

    Box(
        modifier = Modifier
            .background(Color.Blue.copy(0.3f))
            .size(panelSize)
            .onSizeChanged(onSizeChanged)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
    ) {
        if (contentReady) {
            layout.angles.forEachIndexed { index, angle ->
                val offsetX = cos(angle) * layout.radiusPx
                val offsetY = sin(angle) * layout.radiusPx

                SubBall(
                    label = "${index + 1}",
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = anchorCenter.x + offsetX.roundToInt() - subBallRadiusPx,
                                y = anchorCenter.y + offsetY.roundToInt() - subBallRadiusPx
                            )
                        },
                    size = subBallSize
                )
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = anchorCenter.x - mainBallRadiusPx,
                            y = anchorCenter.y - mainBallRadiusPx
                        )
                    }
                    .size(Constant.ballSize)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}

private data class SubBallLayout(
    val radiusPx: Int,
    val angles: List<Double>
)

private fun calculateSubBallLayout(
    anchorCenter: IntOffset,
    panelWidth: Int,
    panelHeight: Int,
    baseOrbitRadius: Int,
    minOrbitRadius: Int,
    maxOrbitRadius: Int,
    subBallRadius: Int,
    subBallCount: Int,
    minCenterDistance: Int
): SubBallLayout {
    if (subBallCount <= 0) return SubBallLayout(baseOrbitRadius, emptyList())

    val targetArcLength = baseOrbitRadius * 2 * PI
    val step = ((maxOrbitRadius - minOrbitRadius) / 18).coerceAtLeast(1)
    val candidateRadii = buildList {
        var radius = minOrbitRadius
        while (radius <= maxOrbitRadius) {
            add(radius)
            radius += step
        }
        if (lastOrNull() != maxOrbitRadius) {
            add(maxOrbitRadius)
        }
        if (!contains(baseOrbitRadius)) {
            add(baseOrbitRadius.coerceIn(minOrbitRadius, maxOrbitRadius))
        }
    }.distinct().sorted()

    val bestCandidate = candidateRadii
        .map { radius ->
            buildLayoutCandidate(
                anchorCenter = anchorCenter,
                panelWidth = panelWidth,
                panelHeight = panelHeight,
                orbitRadius = radius,
                subBallRadius = subBallRadius,
                subBallCount = subBallCount,
                targetArcLength = targetArcLength,
                minCenterDistance = minCenterDistance
            )
        }
        .sortedWith(
            compareByDescending<LayoutCandidate> { it.hasCollision.not() }
                .thenByDescending { it.score }
                .thenByDescending { it.radiusPx }
        )
        .firstOrNull()

    return bestCandidate?.let { SubBallLayout(it.radiusPx, it.angles) }
        ?: SubBallLayout(baseOrbitRadius, List(subBallCount) { -PI / 2 })
}

private data class LayoutCandidate(
    val radiusPx: Int,
    val angles: List<Double>,
    val score: Double,
    val hasCollision: Boolean
)

private fun buildLayoutCandidate(
    anchorCenter: IntOffset,
    panelWidth: Int,
    panelHeight: Int,
    orbitRadius: Int,
    subBallRadius: Int,
    subBallCount: Int,
    targetArcLength: Double,
    minCenterDistance: Int
): LayoutCandidate {
    val samples = 720
    val validAngles = mutableListOf<Double>()

    for (step in 0 until samples) {
        val angle = -PI / 2 + (2 * PI * step) / samples
        val centerX = anchorCenter.x + cos(angle) * orbitRadius
        val centerY = anchorCenter.y + sin(angle) * orbitRadius
        val fitsHorizontally = centerX >= subBallRadius && centerX <= panelWidth - subBallRadius
        val fitsVertically = centerY >= subBallRadius && centerY <= panelHeight - subBallRadius
        if (fitsHorizontally && fitsVertically) {
            validAngles += angle
        }
    }

    if (validAngles.isEmpty()) {
        return LayoutCandidate(
            radiusPx = orbitRadius,
            angles = List(subBallCount) { -PI / 2 },
            score = Double.NEGATIVE_INFINITY,
            hasCollision = true
        )
    }

    if (validAngles.size == samples) {
        val angles = List(subBallCount) { index ->
            -PI / 2 + (2 * PI * index) / subBallCount
        }
        val arcLengthScore = -kotlin.math.abs(targetArcLength - orbitRadius * 2 * PI)
        return LayoutCandidate(
            radiusPx = orbitRadius,
            angles = angles,
            score = arcLengthScore,
            hasCollision = hasSubBallCollision(
                radiusPx = orbitRadius,
                angles = angles,
                minCenterDistance = minCenterDistance
            )
        )
    }

    val segments = splitAngleSegments(validAngles)
    val preferredAngle = calculatePreferredAngle(
        anchorCenter = anchorCenter,
        panelWidth = panelWidth,
        panelHeight = panelHeight
    )
    val selectedSegment = selectPreferredSegment(
        segments = segments,
        fallback = validAngles,
        preferredAngle = preferredAngle
    )
    val startAngle = selectedSegment.first()
    val endAngle = selectedSegment.last()
    val span = (endAngle - startAngle).coerceAtLeast(0.0)
    val arcLength = orbitRadius * span
    val desiredSpacing = subBallRadius * 2.6
    val minRequiredArcLength = if (subBallCount > 1) desiredSpacing * (subBallCount - 1) else 0.0
    val shortagePenalty = (minRequiredArcLength - arcLength).coerceAtLeast(0.0) * 8
    val arcLengthPenalty = kotlin.math.abs(targetArcLength - arcLength)
    val angles = createDistributedAngles(
        segment = selectedSegment,
        preferredAngle = preferredAngle,
        orbitRadius = orbitRadius,
        subBallCount = subBallCount,
        minRequiredArcLength = minRequiredArcLength
    )
    val hasCollision = hasSubBallCollision(
        radiusPx = orbitRadius,
        angles = angles,
        minCenterDistance = minCenterDistance
    )
    val collisionPenalty = if (hasCollision) targetArcLength * 4 else 0.0
    val score = -(shortagePenalty + arcLengthPenalty + collisionPenalty)
    return LayoutCandidate(
        radiusPx = orbitRadius,
        angles = angles,
        score = score,
        hasCollision = hasCollision
    )
}

private fun createDistributedAngles(
    segment: List<Double>,
    preferredAngle: Double,
    orbitRadius: Int,
    subBallCount: Int,
    minRequiredArcLength: Double
): List<Double> {
    if (segment.isEmpty()) return emptyList()
    if (segment.size == 1 || subBallCount <= 1) {
        return List(subBallCount.coerceAtLeast(1)) { segment.first() }
    }

    val segmentStart = segment.first()
    val segmentEnd = segment.last()
    val segmentSpan = (segmentEnd - segmentStart).coerceAtLeast(0.0)
    val requiredSpan = if (orbitRadius > 0) {
        (minRequiredArcLength / orbitRadius).coerceAtLeast(0.0)
    } else {
        0.0
    }
    val targetSpan = requiredSpan
        .coerceAtLeast(minOf(segmentSpan, PI * 0.9))
        .coerceAtMost(segmentSpan)

    val preferredInsideSegment = closestAngleInSegment(
        start = segmentStart,
        end = segmentEnd,
        angle = preferredAngle
    )
    val desiredStart = (preferredInsideSegment - targetSpan / 2).coerceAtLeast(segmentStart)
    val desiredEnd = (desiredStart + targetSpan).coerceAtMost(segmentEnd)
    val adjustedStart = (desiredEnd - targetSpan).coerceAtLeast(segmentStart)
    val adjustedEnd = (adjustedStart + targetSpan).coerceAtMost(segmentEnd)

    val filteredSegment = segment.filter { it in adjustedStart..adjustedEnd }
    val workingSegment = if (filteredSegment.size >= subBallCount) filteredSegment else segment

    return List(subBallCount) { index ->
        val position = if (subBallCount == 1) {
            (workingSegment.size - 1) / 2.0
        } else {
            index * (workingSegment.size - 1).toDouble() / (subBallCount - 1)
        }
        workingSegment[position.roundToInt().coerceIn(0, workingSegment.lastIndex)]
    }
}

private fun closestAngleInSegment(
    start: Double,
    end: Double,
    angle: Double
): Double {
    val candidates = listOf(angle, angle + 2 * PI, angle - 2 * PI)
    return candidates.minByOrNull { candidate ->
        when {
            candidate < start -> start - candidate
            candidate > end -> candidate - end
            else -> 0.0
        }
    }?.coerceIn(start, end) ?: start
}

private fun hasSubBallCollision(
    radiusPx: Int,
    angles: List<Double>,
    minCenterDistance: Int
): Boolean {
    if (angles.size < 2) return false

    val minCenterDistanceSq = minCenterDistance.toDouble() * minCenterDistance
    for (i in 0 until angles.lastIndex) {
        val x1 = cos(angles[i]) * radiusPx
        val y1 = sin(angles[i]) * radiusPx
        for (j in i + 1 until angles.size) {
            val x2 = cos(angles[j]) * radiusPx
            val y2 = sin(angles[j]) * radiusPx
            val dx = x1 - x2
            val dy = y1 - y2
            if (dx * dx + dy * dy < minCenterDistanceSq) {
                return true
            }
        }
    }
    return false
}

private fun calculatePreferredAngle(
    anchorCenter: IntOffset,
    panelWidth: Int,
    panelHeight: Int
): Double {
    val horizontalBias = (panelWidth - anchorCenter.x) - anchorCenter.x
    val verticalBias = (panelHeight - anchorCenter.y) - anchorCenter.y
    if (horizontalBias == 0 && verticalBias == 0) {
        return -PI / 2
    }
    return atan2(verticalBias.toDouble(), horizontalBias.toDouble())
}

private fun selectPreferredSegment(
    segments: List<List<Double>>,
    fallback: List<Double>,
    preferredAngle: Double
): List<Double> {
    if (segments.isEmpty()) return fallback

    return segments.minByOrNull { segment ->
        distanceToSegment(
            segment = segment,
            angle = preferredAngle
        )
    } ?: fallback
}

private fun distanceToSegment(
    segment: List<Double>,
    angle: Double
): Double {
    val start = segment.first()
    val end = segment.last()
    val candidates = listOf(angle, angle + 2 * PI, angle - 2 * PI)

    return candidates.minOf { candidate ->
        when {
            candidate < start -> start - candidate
            candidate > end -> candidate - end
            else -> 0.0
        }
    }
}

private fun splitAngleSegments(validAngles: List<Double>): List<List<Double>> {
    if (validAngles.isEmpty()) return emptyList()

    val segments = mutableListOf<MutableList<Double>>()
    var currentSegment = mutableListOf(validAngles.first())

    for (index in 1 until validAngles.size) {
        val previous = validAngles[index - 1]
        val current = validAngles[index]
        if (current - previous <= 0.05) {
            currentSegment += current
        } else {
            segments += currentSegment
            currentSegment = mutableListOf(current)
        }
    }
    segments += currentSegment

    if (segments.size > 1) {
        val first = segments.first()
        val last = segments.last()
        val wrapsAround = (first.first() + 2 * PI) - last.last() <= 0.05
        if (wrapsAround) {
            val merged = (last + first.map { it + 2 * PI }).toMutableList()
            return listOf(merged) + segments.subList(1, segments.lastIndex)
        }
    }

    return segments
}

@Composable
private fun SubBall(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp
) {
    Card(
        shape = CircleShape,
        modifier = modifier.size(size),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
