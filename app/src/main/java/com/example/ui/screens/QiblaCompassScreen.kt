package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

private const val KAABA_LAT = 21.422487
private const val KAABA_LNG = 39.826206

fun qiblaBearing(lat: Double, lng: Double): Double {
    val kLat = Math.toRadians(KAABA_LAT)
    val kLng = Math.toRadians(KAABA_LNG)
    val la = Math.toRadians(lat)
    val ln = Math.toRadians(lng)
    val y = sin(kLng - ln)
    val x = cos(la) * tan(kLat) - sin(la) * cos(kLng - ln)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
}

/** المسافة بالكيلومترات بين الموقع ومكة المكرمة */
fun distanceToKaabaKm(lat: Double, lng: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(KAABA_LAT - lat)
    val dLng = Math.toRadians(KAABA_LNG - lng)
    val a = (sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat)) * cos(Math.toRadians(KAABA_LAT)) * sin(dLng / 2) * sin(dLng / 2))
        .coerceIn(0.0, 1.0)
    return r * 2 * atan2(Math.sqrt(a), Math.sqrt(1 - a))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaCompassScreen(
    latitude: Double,
    longitude: Double,
    locationName: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var azimuth by remember { mutableStateOf(0f) }
    var sensorsAvailable by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = if (rotationSensor == null) sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
        val magnetSensor = if (rotationSensor == null) sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) else null
        val usingFallback = rotationSensor == null && accelSensor != null && magnetSensor != null
        sensorsAvailable = rotationSensor != null || usingFallback

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false

        fun updateAzimuthFromMatrix(rawMatrix: FloatArray) {
            val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            val remapped = FloatArray(9)
            val ok = when (rotation) {
                Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(rawMatrix, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remapped)
                Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(rawMatrix, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remapped)
                Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(rawMatrix, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remapped)
                else -> {
                    System.arraycopy(rawMatrix, 0, remapped, 0, 9)
                    true
                }
            }
            if (!ok) return
            val orientation = FloatArray(3)
            SensorManager.getOrientation(remapped, orientation)
            var deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
            if (deg < 0f) deg += 360f
            azimuth = deg
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        val rotationMatrix = FloatArray(9)
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        updateAzimuthFromMatrix(rotationMatrix)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                        if (hasGeomagnetic) {
                            val r = FloatArray(9)
                            if (SensorManager.getRotationMatrix(r, null, gravity, geomagnetic)) {
                                updateAzimuthFromMatrix(r)
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasGeomagnetic = true
                        if (hasGravity) {
                            val r = FloatArray(9)
                            if (SensorManager.getRotationMatrix(r, null, gravity, geomagnetic)) {
                                updateAzimuthFromMatrix(r)
                            }
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (usingFallback) {
            sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val bearing = remember(latitude, longitude) { qiblaBearing(latitude, longitude) }
    val distanceKm = remember(latitude, longitude) { distanceToKaabaKm(latitude, longitude) }
    val needleAngle = (((bearing - azimuth.toDouble()) + 360.0) % 360.0).toFloat()
    val diffToQibla = needleAngle
    val isAligned = diffToQibla < 6f || diffToQibla > 354f

    val muslimuna = isMuslimunaTheme()
    Scaffold(
        containerColor = if (muslimuna) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            if (muslimuna) {
                MuslimunaInternalTopBar(
                    title = "اتجاه القبلة",
                    subtitle = locationName,
                    onBack = onClose,
                    includeStatusBars = true
                )
            } else {
                TopAppBar(
                    title = { Text("اتجاه القبلة", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "موقعك: $locationName",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "القبلة على بعد ${bearing.toInt()}° من الشمال",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = GoldAccent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "المسافة إلى مكة المكرمة: ${"%.0f".format(distanceKm)} كم",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent
                    )
                )
            }

            if (!sensorsAvailable) {
                Text(
                    text = "هاتفك لا يدعم مستشعر البوصلة. اتجه ${bearing.toInt()}° من الشمال الجغرافي.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val centerDotColor = MaterialTheme.colorScheme.primary
                Canvas(modifier = Modifier.size(280.dp)) {
                    val radius = size.minDimension / 2 - 12.dp.toPx()
                    val center = Offset(size.width / 2, size.height / 2)

                    drawCircle(color = EmeraldDark, radius = radius + 12.dp.toPx(), center = center)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF1B3A2E), Color(0xFF12211B), Color(0xFF0A1512)),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                    drawCircle(color = GoldAccent, radius = radius, center = center, style = Stroke(width = 3.dp.toPx()))
                    drawCircle(
                        color = GoldAccent.copy(alpha = 0.18f),
                        radius = radius - 16.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    if (isAligned) {
                        drawCircle(
                            color = EmeraldPrimary.copy(alpha = 0.35f),
                            radius = radius + 6.dp.toPx(),
                            center = center,
                            style = Stroke(width = 6.dp.toPx())
                        )
                    }

                    // Cardinal ticks (rotate with the phone so North points to real North)
                    rotate(degrees = -azimuth.toFloat(), pivot = center) {
                        for (i in 0 until 72) {
                            val angle = Math.toRadians((i * 5).toDouble())
                            val isCardinal = i % 18 == 0
                            val tickLen = if (isCardinal) 18.dp.toPx() else 8.dp.toPx()
                            val color = if (isCardinal) GoldAccent else Color.White.copy(alpha = 0.4f)
                            val sinA = sin(angle).toFloat()
                            val cosA = cos(angle).toFloat()
                            val start = Offset(
                                center.x + (radius - tickLen) * sinA,
                                center.y - (radius - tickLen) * cosA
                            )
                            val end = Offset(
                                center.x + radius * sinA,
                                center.y - radius * cosA
                            )
                            drawLine(color = color, start = start, end = end, strokeWidth = if (isCardinal) 3.dp.toPx() else 1.5.dp.toPx())
                        }
                    }

                    // سهم القبلة وفي آخره رسم الكعبة (مرسوم بالكود، بدون صور)
                    rotate(degrees = needleAngle, pivot = center) {
                        drawLine(
                            color = GoldAccent,
                            start = Offset(center.x, center.y + 24.dp.toPx()),
                            end = Offset(center.x, center.y - radius + 52.dp.toPx()),
                            strokeWidth = 6.dp.toPx()
                        )
                        val tipY = center.y - radius + 34.dp.toPx()
                        val cubeW = 40.dp.toPx()
                        val cubeH = 34.dp.toPx()
                        val topLeft = Offset(center.x - cubeW / 2, tipY - cubeH / 2)
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.35f),
                            topLeft = Offset(topLeft.x + 1.5f, topLeft.y + 3f),
                            size = Size(cubeW, cubeH),
                            cornerRadius = CornerRadius(5.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF141414),
                            topLeft = topLeft,
                            size = Size(cubeW, cubeH),
                            cornerRadius = CornerRadius(5.dp.toPx())
                        )
                        drawRect(
                            color = GoldAccent,
                            topLeft = Offset(topLeft.x, topLeft.y + cubeH * 0.40f),
                            size = Size(cubeW, cubeH * 0.17f)
                        )
                        drawRect(
                            color = Color(0xFFD8B24A),
                            topLeft = Offset(center.x - cubeW * 0.11f, topLeft.y + cubeH * 0.62f),
                            size = Size(cubeW * 0.22f, cubeH * 0.36f)
                        )
                    }

                    drawCircle(color = centerDotColor, radius = 8.dp.toPx(), center = center)
                    drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 3.dp.toPx(), center = center)
                }
            }

            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            LaunchedEffect(isAligned) {
                if (isAligned) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isAligned) EmeraldPrimary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = null,
                        tint = if (isAligned) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isAligned) "أنت الآن باتجاه القبلة تقريباً" else "أدر هاتفك حتى يشير السهم للأعلى",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isAligned) FontWeight.Bold else FontWeight.Normal,
                            color = if (isAligned) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}
