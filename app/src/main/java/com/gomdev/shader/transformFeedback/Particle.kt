package com.gomdev.shader.transformFeedback

import com.gomdev.gles.GLESParticle
import com.gomdev.gles.GLESVector3

/**
 * Created by gomdev on 15. 2. 3..
 */
internal class Particle(x: Float, y: Float, z: Float) : GLESParticle(x, y, z) {

    private val mVelocity = GLESVector3(1f, 1f, 1f)
    private val mDirection = GLESVector3()
    private var mNormalizedDuration = 1f
    private var mDistance = 0f
    private var mVelocityFactor = 1f

    internal fun setDirection(x: Float, y: Float, z: Float) {
        mDirection.set(x, y, z)
    }

    internal fun getDirection(): GLESVector3 {
        return mDirection
    }

    internal fun setDistance(distance: Float) {
        mDistance = distance
    }

    internal fun getDistance(): Float {
        return mDistance
    }

    internal fun setVelocityFactor(factor: Float) {
        mVelocityFactor = factor
    }

    internal fun getVelocityFactor(): Float {
        return mVelocityFactor
    }

    override fun setVelocityX(vel: Float) {
        mVelocity.setX(vel)

        if (mVelocity.getX() != 1.0f) {
            mNormalizedDuration = mDistance / mVelocity.getX()
        }
    }

    override fun getVelocityX(): Float {
        return mVelocity.getX()
    }

    override fun getNormalizedDuration(): Float {
        return mNormalizedDuration
    }

    companion object {
        private const val CLASS = "Particle"
        private const val TAG = TransformFeedbackConfig.TAG + "_" + CLASS
        private const val DEBUG = TransformFeedbackConfig.DEBUG
    }
}
