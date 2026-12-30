package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.OrderItem
import com.example.data.safeOrderStatus
import com.example.ui.theme.BroxeEmerald
import com.example.ui.theme.BroxeObsidian
import com.example.ui.theme.BroxeVermilion

@Composable
fun DeliveryMapCanvas(
    order: OrderItem,
    onShareGpsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = order.courierProgress.toFloat().coerceIn(0.05f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "courierProgress"
    )
    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 16f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    val status = safeOrderStatus(order.status)
    val mapBg = Color(0xFFEEEAE2)
    val roadColor = Color(0xFFFFFFFF)
    val minorRoadColor = Color(0xFFE3DED4)
    val parkColor = Color(0xFFD6E2D5)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = mapBg,
        tonalElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Minimalist city park blocks
                drawRoundRect(
                    color = parkColor,
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = androidx.compose.ui.geometry.Size(w * 0.22f, h * 0.24f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = parkColor,
                    topLeft = Offset(w * 0.66f, h * 0.56f),
                    size = androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.28f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
                )

                // Minor street grid
                for (i in 1..6) {
                    val x = w * (i / 7f)
                    drawLine(minorRoadColor, Offset(x, 0f), Offset(x, h), strokeWidth = 5f)
                }
                for (j in 1..4) {
                    val y = h * (j / 5f)
                    drawLine(minorRoadColor, Offset(0f, y), Offset(w, y), strokeWidth = 5f)
                }

                // Major avenues
                drawLine(roadColor, Offset(0f, h * 0.72f), Offset(w, h * 0.24f), strokeWidth = 18f)
                drawLine(roadColor, Offset(w * 0.32f, 0f), Offset(w * 0.52f, h), strokeWidth = 14f)
                drawLine(roadColor, Offset(0f, h * 0.42f), Offset(w, h * 0.42f), strokeWidth = 11f)

                // Route waypoints (Atelier BROXE -> Client address)
                val p0 = Offset(w * 0.14f, h * 0.66f)
                val p1 = Offset(w * 0.36f, h * 0.62f)
                val p2 = Offset(w * 0.43f, h * 0.42f)
                val p3 = Offset(w * 0.66f, h * 0.38f)
                val p4 = Offset(w * 0.84f, h * 0.28f)
                val points = listOf(p0, p1, p2, p3, p4)

                // Dashed full route
                val fullPath = Path().apply {
                    moveTo(p0.x, p0.y)
                    for (idx in 1 until points.size) {
                        lineTo(points[idx].x, points[idx].y)
                    }
                }
                drawPath(
                    path = fullPath,
                    color = BroxeObsidian.copy(alpha = 0.22f),
                    style = Stroke(
                        width = 8f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 14f), 0f)
                    )
                )

                // Compute courier position along polyline
                val segments = points.size - 1
                val scaled = animatedProgress * segments
                val segIndex = scaled.toInt().coerceIn(0, segments - 1)
                val segT = (scaled - segIndex).coerceIn(0f, 1f)
                val courierPos = Offset(
                    x = points[segIndex].x + (points[segIndex + 1].x - points[segIndex].x) * segT,
                    y = points[segIndex].y + (points[segIndex + 1].y - points[segIndex].y) * segT
                )

                // Active completed route segment
                val donePath = Path().apply {
                    moveTo(p0.x, p0.y)
                    for (idx in 1..segIndex) {
                        lineTo(points[idx].x, points[idx].y)
                    }
                    lineTo(courierPos.x, courierPos.y)
                }
                drawPath(
                    path = donePath,
                    color = BroxeVermilion,
                    style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Atelier origin pin
                drawCircle(BroxeObsidian, radius = 14f, center = p0)
                drawCircle(Color.White, radius = 6f, center = p0)

                // Client destination pin
                drawCircle(BroxeEmerald, radius = 15f, center = p4)
                drawCircle(Color.White, radius = 6f, center = p4)

                // Animated live courier pulse + pin
                drawCircle(
                    color = BroxeVermilion.copy(alpha = pulseAlpha),
                    radius = pulseRadius,
                    center = courierPos
                )
                drawCircle(Color.White, radius = 16f, center = courierPos)
                drawCircle(BroxeVermilion, radius = 11f, center = courierPos)
            }

            // Top ETA & Live indicator bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BroxeObsidian.copy(alpha = 0.92f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(BroxeEmerald)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (order.etaMinutes <= 0L) "Livré" else "ETA · ${order.etaMinutes} min",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }

                // GPS share button (48dp touch target)
                Surface(
                    onClick = onShareGpsClick,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.95f),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("share_gps_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Partager ma position GPS",
                            tint = BroxeObsidian,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Ma position",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = BroxeObsidian
                        )
                    }
                }
            }

            // Bottom legend overlay
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.90f))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${order.courierName} · ${status.labelFr}",
                        style = MaterialTheme.typography.titleSmall,
                        color = BroxeObsidian
                    )
                    val gpsInfo = if (order.clientLat != null && order.clientLng != null) {
                        "GPS client : ${"%.4f".format(order.clientLat)}, ${"%.4f".format(order.clientLng)}"
                    } else {
                        "Atelier BROXE → ${order.deliveryAddress}"
                    }
                    Text(
                        text = gpsInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF55514B),
                        maxLines = 1
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LegendDot(BroxeObsidian, "Atelier")
                    LegendDot(BroxeEmerald, "Vous")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BroxeObsidian
        )
    }
}
