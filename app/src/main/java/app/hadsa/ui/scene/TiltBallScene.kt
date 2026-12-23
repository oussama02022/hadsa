package app.hadsa.ui.scene

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.BallState
import app.hadsa.domain.scene.TiltBallLogic
import app.hadsa.domain.scene.TiltBallSpec

/**
 * «أسقط الكرة»: كرة على لوحة وحفرة بعيدة. يميل اللاعب الهاتف فتتدحرج الكرة (مقياس التسارع).
 * إن لم يوجد الحسّاس أو فضّل اللاعب اللمس: السحب بالإصبع يحاكي الميل (نحو اتجاه السحب من مركز اللوحة).
 * لا عقوبة: الكرة السريعة تعبر الحفرة ولا شيء يُخسر.
 */
@Composable
fun TiltBallScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { TiltBallSpec.from(params) }
    val aspect = ctx.level.aspect
    var ball by remember(ctx.level.id) { mutableStateOf(TiltBallLogic.start(spec, aspect)) }
    var done by remember(ctx.level.id) { mutableStateOf(false) }
    var dragTilt by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var sensorTilt by remember { mutableStateOf(0.0 to 0.0) }

    val context = LocalContext.current
    DisposableEffect(ctx.level.id) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                // محور x موجب نحو اليمين: إمالة الحافة اليمنى للأسفل تعطي ax سالباً، فالكرة تذهب يميناً.
                val tx = TiltBallLogic.tiltFromAccel(-e.values[0].toDouble())
                val ty = TiltBallLogic.tiltFromAccel(e.values[1].toDouble())
                sensorTilt = TiltBallLogic.smooth(sensorTilt.first, tx) to TiltBallLogic.smooth(sensorTilt.second, ty)
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(listener) }
    }

    LaunchedEffect(ctx.level.id) {
        var last = 0L
        var lastNear = -1f
        while (!done) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0.016 else (now - last) / 1e9
                last = now
                val g = dragTilt ?: sensorTilt
                val next: BallState = TiltBallLogic.step(ball, g.first, g.second, dt, spec, aspect)
                ball = next
                val n = TiltBallLogic.nearness(next, spec, aspect)
                if (kotlin.math.abs(n - lastNear) > 0.02f) { lastNear = n; ctx.reportNearness(n) }
                if (TiltBallLogic.fell(next, spec, aspect)) {
                    done = true
                    ctx.haptic(Proximity.HIT)
                    ctx.solved()
                }
            }
        }
    }

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectDragGestures(
                onDragStart = { dragTilt = 0.0 to 0.0 },
                onDragEnd = { dragTilt = null },
                onDragCancel = { dragTilt = null },
            ) { change, _ ->
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                val gx = ((change.position.x - w / 2f) / (w / 2f)).toDouble().coerceIn(-1.0, 1.0)
                val gy = ((change.position.y - h / 2f) / (h / 2f)).toDouble().coerceIn(-1.0, 1.0)
                dragTilt = gx to gy
            }
        },
    ) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2B2250), Color(0xFF15122B))))
        // الحفرة.
        val hc = Offset((spec.holeX * w).toFloat(), (spec.holeY * h).toFloat())
        val hr = (spec.holeRadius * w).toFloat()
        drawCircle(Color(0xFF05040C), hr * 1.25f, hc)
        drawCircle(Color(0xFF000000), hr, hc)
        // الكرة (إحداثياتها بوحدات العرض).
        val bc = Offset((ball.x * w).toFloat(), (ball.y * w).toFloat())
        val br = (spec.ballRadius * w).toFloat()
        drawCircle(Color(0x55000000), br * 1.05f, bc.copy(y = bc.y + br * 0.25f))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFE9A8), Color(0xFFE0A030)), center = bc - Offset(br * 0.3f, br * 0.3f), radius = br * 1.4f),
            br, bc,
        )
    }
}
