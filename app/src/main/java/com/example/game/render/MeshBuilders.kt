package com.example.game.render

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

class MeshData(
    val vertexBuffer: FloatBuffer,
    val indexBuffer: ShortBuffer,
    val indexCount: Int,
    // stride in floats: x, y, z, nx, ny, nz, u, v, faceMask (1.0 = front/back textured, 0.0 = bevel/side color)
    val strideFloats: Int = 9,
)

object MeshBuilders {

    /**
     * Generates a true CNC-beveled, rounded squircle 3D app-icon tile centered at origin
     * with nominal half-extents (0.5, 0.5, 0.24) that can be scaled per TileSpec.
     * Smoothly curved corner bevels produce authentic studio specular ribbons!
     */
    fun createSquircleTileMesh(
        halfW: Float = 0.50f,
        halfH: Float = 0.50f,
        halfD: Float = 0.24f,
        cornerRadius: Float = 0.125f,
        bevelSize: Float = 0.055f,
        cornerSegs: Int = 7,
        bevelRings: Int = 4,
    ): MeshData {
        val innerW = halfW - cornerRadius
        val innerH = halfH - cornerRadius

        // Build 2D rounded-rect perimeter loop (counter-clockwise)
        val perim = ArrayList<Pair<Float, Float>>()
        val corners = listOf(
            Triple(innerW, innerH, 0.0),
            Triple(-innerW, innerH, PI * 0.5),
            Triple(-innerW, -innerH, PI),
            Triple(innerW, -innerH, PI * 1.5),
        )
        for ((cx, cy, startAngle) in corners) {
            for (s in 0..cornerSegs) {
                val a = startAngle + (PI * 0.5) * (s.toFloat() / cornerSegs)
                perim.add(Pair(cx + cos(a).toFloat() * cornerRadius, cy + sin(a).toFloat() * cornerRadius))
            }
        }
        val nPerim = perim.size

        // Profile along Z from front face (+halfD) -> front bevel -> flat side -> back bevel -> back face (-halfD)
        data class ProfileRing(val inset: Float, val z: Float, val nXY: Float, val nZ: Float)
        val rings = ArrayList<ProfileRing>()
        val flatZ = halfD - bevelSize

        // Front bevel rings (from flat face toward side)
        for (i in 0..bevelRings) {
            val t = (i.toFloat() / bevelRings) * (PI.toFloat() * 0.5f)
            rings.add(
                ProfileRing(
                    inset = bevelSize * (1f - sin(t)),
                    z = flatZ + bevelSize * cos(t),
                    nXY = sin(t),
                    nZ = cos(t),
                )
            )
        }
        // Back bevel rings (from side toward back face)
        for (i in 0..bevelRings) {
            val t = (i.toFloat() / bevelRings) * (PI.toFloat() * 0.5f)
            rings.add(
                ProfileRing(
                    inset = bevelSize * (1f - cos(t)),
                    z = -flatZ - bevelSize * sin(t),
                    nXY = cos(t),
                    nZ = -sin(t),
                )
            )
        }

        val verts = ArrayList<Float>()
        val indices = ArrayList<Short>()

        fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float, faceMask: Float) {
            verts.add(x); verts.add(y); verts.add(z)
            verts.add(nx); verts.add(ny); verts.add(nz)
            verts.add(u); verts.add(v); verts.add(faceMask)
        }

        // Precompute outward 2D normals for each perimeter point
        val pNorm = ArrayList<Pair<Float, Float>>(nPerim)
        for (p in perim) {
            val dx = max(0f, abs(p.first) - innerW) * sign(p.first)
            val dy = max(0f, abs(p.second) - innerH) * sign(p.second)
            val len = sqrt(dx * dx + dy * dy)
            if (len > 1e-5f) {
                pNorm.add(Pair(dx / len, dy / len))
            } else {
                val pLen = sqrt(p.first * p.first + p.second * p.second).coerceAtLeast(1e-5f)
                pNorm.add(Pair(p.first / pLen, p.second / pLen))
            }
        }

        // 1. Side & bevel strip vertices
        val ringStartIdx = ArrayList<Int>()
        for (r in rings) {
            ringStartIdx.add(verts.size / 9)
            for (k in 0 until nPerim) {
                val px = perim[k].first - pNorm[k].first * r.inset
                val py = perim[k].second - pNorm[k].second * r.inset
                val nx = pNorm[k].first * r.nXY
                val ny = pNorm[k].second * r.nXY
                val nz = r.nZ
                val u = (px + halfW) / (2f * halfW)
                val v = 1f - (py + halfH) / (2f * halfH)
                addVertex(px, py, r.z, nx, ny, nz, u, v, 0f)
            }
        }

        for (ri in 0 until rings.size - 1) {
            val row0 = ringStartIdx[ri]
            val row1 = ringStartIdx[ri + 1]
            for (k in 0 until nPerim) {
                val next = (k + 1) % nPerim
                val a = (row0 + k).toShort()
                val b = (row0 + next).toShort()
                val c = (row1 + k).toShort()
                val d = (row1 + next).toShort()
                indices.add(a); indices.add(c); indices.add(b)
                indices.add(b); indices.add(c); indices.add(d)
            }
        }

        // 2. Front textured flat face (+Z)
        val frontCenterIdx = (verts.size / 9).toShort()
        addVertex(0f, 0f, halfD, 0f, 0f, 1f, 0.5f, 0.5f, 1f)
        val frontEdgeStart = verts.size / 9
        for (k in 0 until nPerim) {
            val px = perim[k].first - pNorm[k].first * bevelSize
            val py = perim[k].second - pNorm[k].second * bevelSize
            val u = (px + halfW - bevelSize * 0.55f) / (2f * (halfW - bevelSize * 0.55f))
            val v = 1f - (py + halfH - bevelSize * 0.55f) / (2f * (halfH - bevelSize * 0.55f))
            addVertex(px, py, halfD, 0f, 0f, 1f, u.coerceIn(0f, 1f), v.coerceIn(0f, 1f), 1f)
        }
        for (k in 0 until nPerim) {
            val next = (k + 1) % nPerim
            indices.add(frontCenterIdx)
            indices.add((frontEdgeStart + k).toShort())
            indices.add((frontEdgeStart + next).toShort())
        }

        // 3. Back textured flat face (-Z, mirrored U so emblem reads upright from behind too!)
        val backCenterIdx = (verts.size / 9).toShort()
        addVertex(0f, 0f, -halfD, 0f, 0f, -1f, 0.5f, 0.5f, 1f)
        val backEdgeStart = verts.size / 9
        for (k in 0 until nPerim) {
            val px = perim[k].first - pNorm[k].first * bevelSize
            val py = perim[k].second - pNorm[k].second * bevelSize
            val u = 1f - (px + halfW - bevelSize * 0.55f) / (2f * (halfW - bevelSize * 0.55f))
            val v = 1f - (py + halfH - bevelSize * 0.55f) / (2f * (halfH - bevelSize * 0.55f))
            addVertex(px, py, -halfD, 0f, 0f, -1f, u.coerceIn(0f, 1f), v.coerceIn(0f, 1f), 1f)
        }
        for (k in 0 until nPerim) {
            val next = (k + 1) % nPerim
            indices.add(backCenterIdx)
            indices.add((backEdgeStart + next).toShort())
            indices.add((backEdgeStart + k).toShort())
        }

        return packMesh(verts, indices)
    }

    fun createSphereMesh(stacks: Int = 24, slices: Int = 32): MeshData {
        val verts = ArrayList<Float>()
        val indices = ArrayList<Short>()
        for (i in 0..stacks) {
            val phi = PI * i / stacks
            val sinP = sin(phi).toFloat()
            val cosP = cos(phi).toFloat()
            for (j in 0..slices) {
                val theta = 2.0 * PI * j / slices
                val x = (cos(theta) * sinP).toFloat()
                val y = cosP
                val z = (sin(theta) * sinP).toFloat()
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(j.toFloat() / slices)
                verts.add(i.toFloat() / stacks)
                verts.add(0f)
            }
        }
        val row = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                indices.add(a); indices.add(d); indices.add(b)
                indices.add(b); indices.add(d); indices.add(c)
            }
        }
        return packMesh(verts, indices)
    }

    fun createPedestalMesh(slices: Int = 64, height: Float = 0.65f, bevel: Float = 0.09f): MeshData {
        val verts = ArrayList<Float>()
        val indices = ArrayList<Short>()

        fun addV(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float, mask: Float) {
            verts.add(x); verts.add(y); verts.add(z)
            verts.add(nx); verts.add(ny); verts.add(nz)
            verts.add(u); verts.add(v); verts.add(mask)
        }

        // Top disk (y = 0)
        val topCenter = 0.toShort()
        addV(0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0.5f, 1f)
        for (i in 0..slices) {
            val a = 2.0 * PI * i / slices
            val cx = cos(a).toFloat()
            val cz = sin(a).toFloat()
            val r = 1f - bevel * 0.6f
            addV(cx * r, 0f, cz * r, 0f, 1f, 0f, 0.5f + cx * 0.5f, 0.5f + cz * 0.5f, 1f)
        }
        for (i in 1..slices) {
            indices.add(topCenter)
            indices.add((i + 1).toShort())
            indices.add(i.toShort())
        }

        // Bevel rim + vertical skirt + flared base
        val rimProfile = listOf(
            Triple(1f - bevel * 0.6f, 0f, Pair(0.35f, 0.94f)),
            Triple(1f, -bevel * 0.7f, Pair(0.85f, 0.52f)),
            Triple(1f, -height * 0.65f, Pair(1.0f, 0.0f)),
            Triple(1.07f, -height, Pair(0.95f, 0.30f)),
        )
        val starts = ArrayList<Int>()
        for ((r, y, n) in rimProfile) {
            starts.add(verts.size / 9)
            for (i in 0..slices) {
                val a = 2.0 * PI * i / slices
                val cx = cos(a).toFloat()
                val cz = sin(a).toFloat()
                addV(cx * r, y, cz * r, cx * n.first, n.second, cz * n.first, i.toFloat() / slices, -y / height, 0f)
            }
        }
        for (ri in 0 until rimProfile.size - 1) {
            val s0 = starts[ri]
            val s1 = starts[ri + 1]
            for (i in 0 until slices) {
                val a = (s0 + i).toShort()
                val b = (s0 + i + 1).toShort()
                val c = (s1 + i).toShort()
                val d = (s1 + i + 1).toShort()
                indices.add(a); indices.add(b); indices.add(c)
                indices.add(b); indices.add(d); indices.add(c)
            }
        }
        return packMesh(verts, indices)
    }

    fun createUnitBoxMesh(): MeshData =
        createSquircleTileMesh(
            halfW = 0.5f,
            halfH = 0.5f,
            halfD = 0.5f,
            cornerRadius = 0.08f,
            bevelSize = 0.05f,
            cornerSegs = 4,
            bevelRings = 2,
        )

    fun createFlatQuadMesh(): MeshData {
        val verts = listOf(
            -1f, 0f, -1f,  0f, 1f, 0f,  0f, 0f, 1f,
             1f, 0f, -1f,  0f, 1f, 0f,  1f, 0f, 1f,
             1f, 0f,  1f,  0f, 1f, 0f,  1f, 1f, 1f,
            -1f, 0f,  1f,  0f, 1f, 0f,  0f, 1f, 1f,
        )
        val indices = listOf<Short>(0, 2, 1, 0, 3, 2)
        return packMesh(verts, indices)
    }

    fun createScreenQuadMesh(): MeshData {
        val verts = listOf(
            -1f, -1f, 0f,  0f, 0f, 1f,  0f, 0f, 1f,
             1f, -1f, 0f,  0f, 0f, 1f,  1f, 0f, 1f,
             1f,  1f, 0f,  0f, 0f, 1f,  1f, 1f, 1f,
            -1f,  1f, 0f,  0f, 0f, 1f,  0f, 1f, 1f,
        )
        val indices = listOf<Short>(0, 1, 2, 0, 2, 3)
        return packMesh(verts, indices)
    }

    private fun packMesh(verts: List<Float>, indices: List<Short>): MeshData {
        val vArr = verts.toFloatArray()
        val iArr = indices.toShortArray()
        val vBuf = ByteBuffer.allocateDirect(vArr.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(vArr); position(0) }
        val iBuf = ByteBuffer.allocateDirect(iArr.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply { put(iArr); position(0) }
        return MeshData(vBuf, iBuf, iArr.size, strideFloats = 9)
    }
}
