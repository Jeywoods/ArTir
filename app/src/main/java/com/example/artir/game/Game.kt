package com.example.artir.game

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.artir.Settings
import com.google.ar.core.Anchor
import com.google.ar.core.AugmentedImage
import com.google.ar.core.Camera
import com.google.ar.core.Frame
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

const val TARGET_RADIUS = 0.15f
private const val MAX_TARGETS = 5
private const val TARGET_MIN_LIFE = 3f
private const val TARGET_LIFE_RANGE = 3f
private const val SPAWN_DISTANCE_MIN = 1.2f
private const val SPAWN_DISTANCE_RANGE = 1.3f
private const val SPAWN_VIEW_MARGIN = 1.25f

enum class State { SEARCH, PLAY, RESULT }

data class Sprite(
    val id: Int,
    val x: Float,
    val y: Float,
    val r: Float
)

class Target(val id: Int, val anchor: Anchor, val life: Float, var age: Float = 0f)

private fun multiply(a: FloatArray, b: FloatArray): FloatArray {
    val out = FloatArray(16)
    for (col in 0..3) for (row in 0..3) {
        var sum = 0f
        for (k in 0..3) sum += a[k * 4 + row] * b[col * 4 + k]
        out[col * 4 + row] = sum
    }
    return out
}

private fun multiplyMV(m: FloatArray, v: FloatArray): FloatArray = FloatArray(4) { row ->
    m[row] * v[0] + m[4 + row] * v[1] + m[8 + row] * v[2] + m[12 + row] * v[3]
}

private fun normalized(x: Float, y: Float, z: Float): FloatArray {
    val len = sqrt(x * x + y * y + z * z)
    return if (len == 0f) floatArrayOf(0f, 0f, -1f) else floatArrayOf(x / len, y / len, z / len)
}

class Game(private val settings: Settings) {
    var state by mutableStateOf(State.SEARCH)
        private set
    var hits = 0
        private set
    var shots = 0
        private set
    var timeLeft = settings.durationSec.toFloat()
        private set
    var sprites = listOf<Sprite>()
        private set
    var hint = ""
        private set
    var arrowAngle: Float? = null
        private set
    val targets = mutableStateListOf<Target>()

    val durationSec: Int get() = settings.durationSec

    private var center = floatArrayOf(0f, 0f, 0f)
    private var right = floatArrayOf(1f, 0f, 0f)
    private var up = floatArrayOf(0f, 1f, 0f)
    private var forward = floatArrayOf(0f, 0f, -1f)
    private var tanHalfH = 0.5f
    private var tanHalfV = 0.8f
    private var spawnIn = 0f
    private var nextId = 0
    private var last = 0L

    @Synchronized
    fun update(session: Session, frame: Frame, w: Int, h: Int) {
        val now = SystemClock.elapsedRealtime()
        val dt = ((now - last) / 1000f).coerceIn(0f, 0.1f)
        last = now
        val camera = frame.camera
        sprites = emptyList()
        arrowAngle = null
        if (camera.trackingState != TrackingState.TRACKING) {
            hint = "Медленно поводите телефоном"; return
        }
        hint = ""
        if (state == State.SEARCH) search(frame, camera)
        if (state != State.PLAY) return

        timeLeft -= dt
        if (timeLeft <= 0f) {
            timeLeft = 0f
            state = State.RESULT
            clearTargets()
            return
        }

        targets.forEach { it.age += dt }
        val expired = targets.filter { it.age >= it.life }
        expired.forEach { it.anchor.detach() }
        targets.removeAll(expired)
        spawnIn -= dt
        if (spawnIn <= 0f && targets.size < MAX_TARGETS) spawn(session)

        val view = FloatArray(16); val proj = FloatArray(16)
        camera.getViewMatrix(view, 0)
        camera.getProjectionMatrix(proj, 0, 0.1f, 50f)
        val vp = multiply(proj, view)
        sprites = targets.mapNotNull { t ->
            if (t.anchor.trackingState != TrackingState.TRACKING) return@mapNotNull null
            val p = t.anchor.pose.translation
            val world = floatArrayOf(p[0], p[1], p[2], 1f)
            val c = multiplyMV(vp, world)
            if (c[3] <= 0.1f || abs(c[0] / c[3]) > 1f || abs(c[1] / c[3]) > 1f) return@mapNotNull null
            Sprite(t.id, (c[0] / c[3] + 1) / 2 * w, (1 - c[1] / c[3]) / 2 * h,
                TARGET_RADIUS * proj[5] / c[3] * h / 2)
        }
        if (sprites.isEmpty()) arrowAngle = nearestDirection(view, camera)
    }

    private fun search(frame: Frame, camera: Camera) {
        frame.getUpdatedTrackables(AugmentedImage::class.java).firstOrNull {
            it.trackingState == TrackingState.TRACKING &&
                it.trackingMethod == AugmentedImage.TrackingMethod.FULL_TRACKING
        } ?: return
        val pose = camera.pose
        center = pose.translation.copyOf()
        val x = pose.xAxis
        val y = pose.yAxis
        val z = pose.zAxis
        right = floatArrayOf(x[0], x[1], x[2])
        up = floatArrayOf(y[0], y[1], y[2])
        forward = floatArrayOf(-z[0], -z[1], -z[2])
        val proj = FloatArray(16)
        camera.getProjectionMatrix(proj, 0, 0.1f, 50f)
        tanHalfH = 1f / proj[0]
        tanHalfV = 1f / proj[5]
        state = State.PLAY
    }

    private fun spawn(session: Session) {
        val u = (Random.nextFloat() * 2f - 1f) * tanHalfH * SPAWN_VIEW_MARGIN
        val v = (Random.nextFloat() * 2f - 1f) * tanHalfV * SPAWN_VIEW_MARGIN
        val dir = normalized(
            forward[0] + right[0] * u + up[0] * v,
            forward[1] + right[1] * u + up[1] * v,
            forward[2] + right[2] * u + up[2] * v
        )
        val d = SPAWN_DISTANCE_MIN + Random.nextFloat() * SPAWN_DISTANCE_RANGE
        val pose = Pose.makeTranslation(
            center[0] + dir[0] * d,
            center[1] + dir[1] * d,
            center[2] + dir[2] * d
        )
        targets += Target(nextId++, session.createAnchor(pose), TARGET_MIN_LIFE + Random.nextFloat() * TARGET_LIFE_RANGE)
        spawnIn = settings.spawnIntervalSec
    }

    private fun nearestDirection(view: FloatArray, camera: Camera): Float? {
        val cam = camera.pose.translation
        val nearest = targets
            .filter { it.anchor.trackingState == TrackingState.TRACKING }
            .minByOrNull { t ->
                val p = t.anchor.pose.translation
                val dx = p[0] - cam[0]
                val dy = p[1] - cam[1]
                val dz = p[2] - cam[2]
                dx * dx + dy * dy + dz * dz
            } ?: return null
        val p = nearest.anchor.pose.translation
        val eye = multiplyMV(view, floatArrayOf(p[0], p[1], p[2], 1f))
        return if (eye[2] < 0f) atan2(eye[0], eye[1])
        else if (eye[0] >= 0f) (PI / 2).toFloat() else (-PI / 2).toFloat()
    }

    private fun clearTargets() {
        targets.forEach { it.anchor.detach() }
        targets.clear()
        sprites = emptyList()
    }

    @Synchronized
    fun shoot(x: Float, y: Float) {
        if (state != State.PLAY || arrowAngle != null) return
        shots++
        val hit = sprites.filter { hypot(it.x - x, it.y - y) <= it.r }.maxByOrNull { it.r } ?: return
        val target = targets.firstOrNull { it.id == hit.id } ?: return
        target.anchor.detach()
        targets.remove(target)
        hits++
        sprites = sprites - hit
    }
}
