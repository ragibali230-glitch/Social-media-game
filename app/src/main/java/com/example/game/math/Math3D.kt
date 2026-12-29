package com.example.game.math

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun copyOf(): Vec3 = Vec3(x, y, z)
    fun set(nx: Float, ny: Float, nz: Float): Vec3 {
        x = nx; y = ny; z = nz
        return this
    }
    fun set(o: Vec3): Vec3 = set(o.x, o.y, o.z)
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    operator fun unaryMinus() = Vec3(-x, -y, -z)
    fun addScaled(o: Vec3, s: Float): Vec3 {
        x += o.x * s; y += o.y * s; z += o.z * s
        return this
    }
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
    fun lengthSq(): Float = x * x + y * y + z * z
    fun length(): Float = sqrt(lengthSq())
    fun normalized(): Vec3 {
        val l = length()
        return if (l > 1e-6f) Vec3(x / l, y / l, z / l) else Vec3(0f, 1f, 0f)
    }
}

data class Quat(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f, var w: Float = 1f) {
    fun copyOf(): Quat = Quat(x, y, z, w)

    fun set(nx: Float, ny: Float, nz: Float, nw: Float): Quat {
        x = nx; y = ny; z = nz; w = nw
        return this
    }

    fun normalize(): Quat {
        val l = sqrt(x * x + y * y + z * z + w * w)
        if (l > 1e-6f) {
            val inv = 1f / l
            x *= inv; y *= inv; z *= inv; w *= inv
        } else {
            x = 0f; y = 0f; z = 0f; w = 1f
        }
        return this
    }

    operator fun times(o: Quat): Quat = Quat(
        w * o.x + x * o.w + y * o.z - z * o.y,
        w * o.y - x * o.z + y * o.w + z * o.x,
        w * o.z + x * o.y - y * o.x + z * o.w,
        w * o.w - x * o.x - y * o.y - z * o.z,
    )

    fun rotate(v: Vec3): Vec3 {
        val qx = x; val qy = y; val qz = z; val qw = w
        val ix = qw * v.x + qy * v.z - qz * v.y
        val iy = qw * v.y + qz * v.x - qx * v.z
        val iz = qw * v.z + qx * v.y - qy * v.x
        val iw = -qx * v.x - qy * v.y - qz * v.z
        return Vec3(
            ix * qw + iw * -qx + iy * -qz - iz * -qy,
            iy * qw + iw * -qy + iz * -qx - ix * -qz,
            iz * qw + iw * -qz + ix * -qy - iy * -qx,
        )
    }

    fun rotateInv(v: Vec3): Vec3 {
        val qx = -x; val qy = -y; val qz = -z; val qw = w
        val ix = qw * v.x + qy * v.z - qz * v.y
        val iy = qw * v.y + qz * v.x - qx * v.z
        val iz = qw * v.z + qx * v.y - qy * v.x
        val iw = -qx * v.x - qy * v.y - qz * v.z
        return Vec3(
            ix * qw + iw * -qx + iy * -qz - iz * -qy,
            iy * qw + iw * -qy + iz * -qx - ix * -qz,
            iz * qw + iw * -qz + ix * -qy - iy * -qx,
        )
    }

    fun integrate(omega: Vec3, dt: Float) {
        val halfDt = 0.5f * dt
        val dx = (omega.x * w + omega.y * z - omega.z * y) * halfDt
        val dy = (omega.y * w + omega.z * x - omega.x * z) * halfDt
        val dz = (omega.z * w + omega.x * y - omega.y * x) * halfDt
        val dw = (-omega.x * x - omega.y * y - omega.z * z) * halfDt
        x += dx; y += dy; z += dz; w += dw
        normalize()
    }

    fun toRotationMatrix3(out: FloatArray) {
        val xx = x * x; val yy = y * y; val zz = z * z
        val xy = x * y; val xz = x * z; val yz = y * z
        val wx = w * x; val wy = w * y; val wz = w * z
        // Column-major 3x3 basis vectors: X, Y, Z
        out[0] = 1f - 2f * (yy + zz)
        out[1] = 2f * (xy + wz)
        out[2] = 2f * (xz - wy)

        out[3] = 2f * (xy - wz)
        out[4] = 1f - 2f * (xx + zz)
        out[5] = 2f * (yz + wx)

        out[6] = 2f * (xz + wy)
        out[7] = 2f * (yz - wx)
        out[8] = 1f - 2f * (xx + yy)
    }

    fun writeToMat4(out: FloatArray, tx: Float, ty: Float, tz: Float, sx: Float = 1f, sy: Float = 1f, sz: Float = 1f) {
        val xx = x * x; val yy = y * y; val zz = z * z
        val xy = x * y; val xz = x * z; val yz = y * z
        val wx = w * x; val wy = w * y; val wz = w * z
        out[0] = (1f - 2f * (yy + zz)) * sx
        out[1] = (2f * (xy + wz)) * sx
        out[2] = (2f * (xz - wy)) * sx
        out[3] = 0f

        out[4] = (2f * (xy - wz)) * sy
        out[5] = (1f - 2f * (xx + zz)) * sy
        out[6] = (2f * (yz + wx)) * sy
        out[7] = 0f

        out[8] = (2f * (xz + wy)) * sz
        out[9] = (2f * (yz - wx)) * sz
        out[10] = (1f - 2f * (xx + yy)) * sz
        out[11] = 0f

        out[12] = tx
        out[13] = ty
        out[14] = tz
        out[15] = 1f
    }

    companion object {
        fun fromAxisAngle(axis: Vec3, angleRad: Float): Quat {
            val h = angleRad * 0.5f
            val s = sin(h)
            val n = axis.normalized()
            return Quat(n.x * s, n.y * s, n.z * s, cos(h)).normalize()
        }

        fun fromYaw(yawRad: Float): Quat {
            val h = yawRad * 0.5f
            return Quat(0f, sin(h), 0f, cos(h))
        }
    }
}

object Mat4Utils {
    fun multiply(out: FloatArray, a: FloatArray, b: FloatArray) {
        for (col in 0..3) {
            val c = col * 4
            val b0 = b[c]; val b1 = b[c + 1]; val b2 = b[c + 2]; val b3 = b[c + 3]
            out[c]     = a[0] * b0 + a[4] * b1 + a[8]  * b2 + a[12] * b3
            out[c + 1] = a[1] * b0 + a[5] * b1 + a[9]  * b2 + a[13] * b3
            out[c + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3
            out[c + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3
        }
    }

    fun perspective(out: FloatArray, fovyDeg: Float, aspect: Float, near: Float, far: Float) {
        val f = 1f / kotlin.math.tan(Math.toRadians(fovyDeg.toDouble()).toFloat() * 0.5f)
        out.fill(0f)
        out[0] = f / aspect
        out[5] = f
        out[10] = (far + near) / (near - far)
        out[11] = -1f
        out[14] = (2f * far * near) / (near - far)
    }

    fun lookAt(out: FloatArray, eye: Vec3, center: Vec3, up: Vec3) {
        val f = (center - eye).normalized()
        val s = f.cross(up).normalized()
        val u = s.cross(f)
        out[0] = s.x;  out[4] = s.y;  out[8]  = s.z;  out[12] = -s.dot(eye)
        out[1] = u.x;  out[5] = u.y;  out[9]  = u.z;  out[13] = -u.dot(eye)
        out[2] = -f.x; out[6] = -f.y; out[10] = -f.z; out[14] = f.dot(eye)
        out[3] = 0f;   out[7] = 0f;   out[11] = 0f;   out[15] = 1f
    }

    fun projectPoint(vp: FloatArray, world: Vec3): FloatArray? {
        val cx = vp[0] * world.x + vp[4] * world.y + vp[8] * world.z + vp[12]
        val cy = vp[1] * world.x + vp[5] * world.y + vp[9] * world.z + vp[13]
        val cw = vp[3] * world.x + vp[7] * world.y + vp[11] * world.z + vp[15]
        if (cw <= 0.05f) return null
        val ndcX = cx / cw
        val ndcY = cy / cw
        val u = (ndcX + 1f) * 0.5f
        val v = (1f - ndcY) * 0.5f
        return floatArrayOf(u, v)
    }
}
