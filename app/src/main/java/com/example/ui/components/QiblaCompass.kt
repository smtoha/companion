package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CompanionTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object QiblaCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206

    /**
     * Computes true great-circle bearing in degrees [0, 360) from user coordinates toward Al-Kaaba.
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val dLambda = Math.toRadians(KAABA_LON - longitude)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return ((bearing + 360.0) % 360.0).toFloat()
    }
}

/**
 * Interactive Real-Sensor Frosted Glass Qibla Compass using Android SensorManager
 * (Rotation Vector with Accelerometer + Magnetometer fallback) + Live GPS City Sync button.
 */
@Composable
fun QiblaCompassCard(
    cityName: String,
    latitude: Double,
    longitude: Double,
    isBangla: Boolean,
    isDetectingLocation: Boolean,
    onRequestGpsLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = CompanionTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val qiblaBearing = remember(latitude, longitude) {
        QiblaCalculator.calculateQiblaBearing(latitude, longitude)
    }

    var rawAzimuth by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var wasAligned by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            hasSensor = false
            onDispose { }
        } else {
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var hasGravity = false
            var hasGeo = false
            val rotMatrix = FloatArray(9)
            val orientation = FloatArray(3)

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val deg: Float = when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                            SensorManager.getOrientation(rotMatrix, orientation)
                            ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                            if (!hasGeo) return
                            if (!SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) return
                            SensorManager.getOrientation(rotMatrix, orientation)
                            ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasGeo = true
                            if (!hasGravity) return
                            if (!SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) return
                            SensorManager.getOrientation(rotMatrix, orientation)
                            ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                        }
                        else -> return
                    }
                    // Smooth shortest-angle low-pass filter to eliminate jitter
                    val diff = ((deg - rawAzimuth + 540f) % 360f) - 180f
                    rawAzimuth = (rawAzimuth + diff * 0.22f + 360f) % 360f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    // Relative angle from device top to Kaaba
    val deltaToQibla = remember(rawAzimuth, qiblaBearing) {
        val d = ((qiblaBearing - rawAzimuth) + 540f) % 360f - 180f
        d
    }
    val isAligned = hasSensor && abs(deltaToQibla) <= 6f

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val animatedNeedleAngle by animateFloatAsState(
        targetValue = if (hasSensor) deltaToQibla else qiblaBearing,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "qiblaNeedleAngle"
    )
    val animatedDialAngle by animateFloatAsState(
        targetValue = if (hasSensor) -rawAzimuth else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 200f),
        label = "qiblaDialAngle"
    )

    CompanionCard(
        modifier = modifier.fillMaxWidth().testTag("qibla_compass_card"),
        cornerRadius = 26.dp,
        borderColor = if (isAligned) c.success.copy(alpha = 0.75f) else Color.Unspecified
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isAligned) c.successMuted else c.accentBlueMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        tint = if (isAligned) c.success else c.accentBlue,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isBangla) "কিবলা কম্পাস" else "Qibla Compass",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "$cityName • ${qiblaBearing.toInt()}° from North",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }

            OutlinedButton(
                onClick = onRequestGpsLocation,
                enabled = !isDetectingLocation,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, c.accentBlue.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("qibla_gps_detect_button")
            ) {
                if (isDetectingLocation) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Auto-detect GPS location",
                        tint = c.accentBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isBangla) "GPS" else "GPS City",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.accentBlue
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Frosted Glass Compass Dial
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(226.dp),
            contentAlignment = Alignment.Center
        ) {
            val activeAccent = if (isAligned) Color(0xFF17A868) else Color(0xFF3B74FF)
            val tickColor = c.textSecondary.copy(alpha = 0.35f)

            Box(
                modifier = Modifier
                    .size(214.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (isAligned) listOf(Color(0x2817A868), Color(0x10FFFFFF))
                            else listOf(Color(0x223B74FF), Color(0x0DFFFFFF))
                        )
                    )
                    .border(
                        width = if (isAligned) 2.dp else 1.2.dp,
                        color = if (isAligned) Color(0xAA17A868) else c.glassBorderTop,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension / 2f

                    // Rotating outer compass ticks (North-aligned)
                    rotate(degrees = animatedDialAngle, pivot = Offset(cx, cy)) {
                        for (deg in 0 until 360 step 10) {
                            val isMajor = deg % 90 == 0
                            val rad = Math.toRadians(deg.toDouble() - 90.0)
                            val inner = r - if (isMajor) 14.dp.toPx() else 7.dp.toPx()
                            val start = Offset(cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat())
                            val end = Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat())
                            drawLine(
                                color = if (deg == 0) Color(0xFFE04556) else tickColor,
                                start = start,
                                end = end,
                                strokeWidth = if (isMajor) 2.4.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Inner frosted ring
                    drawCircle(
                        color = activeAccent.copy(alpha = 0.16f),
                        radius = r * 0.72f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // Qibla pointer needle rotating toward Al-Kaaba
                    rotate(degrees = animatedNeedleAngle, pivot = Offset(cx, cy)) {
                        val tipY = cy - r * 0.76f
                        val tailY = cy + r * 0.34f
                        val needlePath = Path().apply {
                            moveTo(cx, tipY)
                            lineTo(cx - 10.dp.toPx(), cy)
                            lineTo(cx, cy - 10.dp.toPx())
                            lineTo(cx + 10.dp.toPx(), cy)
                            close()
                        }
                        drawPath(
                            path = needlePath,
                            brush = Brush.verticalGradient(
                                listOf(activeAccent, Color(0xFF7B68EE)),
                                startY = tipY,
                                endY = cy
                            )
                        )
                        // Subtle tail shaft
                        drawLine(
                            color = tickColor,
                            start = Offset(cx, cy + 8.dp.toPx()),
                            end = Offset(cx, tailY),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Golden Kaaba beacon at tip
                        drawCircle(
                            color = Color(0xFFF3B33D),
                            radius = 6.dp.toPx(),
                            center = Offset(cx, tipY - 4.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.5.dp.toPx(),
                            center = Offset(cx, tipY - 4.dp.toPx())
                        )
                    }

                    // Center pivot jewel
                    drawCircle(color = activeAccent, radius = 7.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(cx, cy))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Alignment status badge
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isAligned) c.successMuted else c.accentBlueMuted,
            border = BorderStroke(1.dp, (if (isAligned) c.success else c.accentBlue).copy(alpha = 0.35f)),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                text = when {
                    !hasSensor -> if (isBangla) "কম্পাস সেন্সর নেই • কিবলা কোণ ${qiblaBearing.toInt()}°" else "No magnetometer • True Qibla bearing is ${qiblaBearing.toInt()}°"
                    isAligned -> if (isBangla) "✓ কিবলা বরাবর রয়েছে!" else "✓ Facing Qibla (${qiblaBearing.toInt()}°)"
                    else -> {
                        val turn = if (deltaToQibla > 0) "right" else "left"
                        if (isBangla) "কিবলার দিকে ${abs(deltaToQibla).toInt()}° ঘুরুন"
                        else "Turn ${abs(deltaToQibla).toInt()}° $turn toward Kaaba"
                    }
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isAligned) c.success else c.accentBlue,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}
