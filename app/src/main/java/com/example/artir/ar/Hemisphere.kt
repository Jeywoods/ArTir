package com.example.artir.ar

import com.example.artir.game.TARGET_RADIUS
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import io.github.sceneview.geometries.Geometry
import io.github.sceneview.math.Direction
import io.github.sceneview.math.Position
import io.github.sceneview.node.GeometryNode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val STACKS = 15
private const val SLICES = 24
private const val BANDS = 5

fun createTargetNode(engine: Engine, red: MaterialInstance, white: MaterialInstance): GeometryNode =
    GeometryNode(
        engine = engine,
        geometry = buildHemisphereGeometry(engine, TARGET_RADIUS),
        materialInstances = listOf(red, white, red, white, red, red)
    )

private fun buildHemisphereGeometry(engine: Engine, radius: Float): Geometry {
    val vertices = mutableListOf<Geometry.Vertex>()
    for (stack in 0..STACKS) {
        val phi = (PI.toFloat() / 2f) * stack / STACKS
        val y = cos(phi) * radius
        val ring = sin(phi) * radius
        for (slice in 0..SLICES) {
            val theta = (2f * PI.toFloat()) * slice / SLICES
            val x = ring * cos(theta)
            val z = ring * sin(theta)
            vertices += Geometry.Vertex(
                position = Position(x, y, z),
                normal = Direction(x / radius, y / radius, z / radius)
            )
        }
    }

    val primitives = MutableList(BANDS + 1) { mutableListOf<Int>() }
    val stacksPerBand = STACKS / BANDS
    for (stack in 0 until STACKS) {
        val band = stack / stacksPerBand
        for (slice in 0 until SLICES) {
            val a = stack * (SLICES + 1) + slice
            val b = a + SLICES + 1
            val c = a + 1
            val d = b + 1
            if (stack > 0) primitives[band] += listOf(a, c, b)
            primitives[band] += listOf(c, d, b)
        }
    }

    val capCenter = vertices.size
    vertices += Geometry.Vertex(position = Position(0f, 0f, 0f), normal = Direction(0f, -1f, 0f))
    val capStart = vertices.size
    for (slice in 0 until SLICES) {
        val theta = (2f * PI.toFloat()) * slice / SLICES
        vertices += Geometry.Vertex(
            position = Position(radius * cos(theta), 0f, radius * sin(theta)),
            normal = Direction(0f, -1f, 0f)
        )
    }
    for (slice in 0 until SLICES) {
        primitives[BANDS] += listOf(capCenter, capStart + slice, capStart + (slice + 1) % SLICES)
    }

    return Geometry.Builder()
        .vertices(vertices)
        .primitivesIndices(primitives)
        .build(engine)
}
