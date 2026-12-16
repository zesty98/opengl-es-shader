package com.gomdev.shader.whitehole

import android.opengl.GLES20

import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESObjectListener
import com.gomdev.gles.GLESUtils

class WhiteholeObject : GLESObject {

    private var mPositionInVSHandle = -1
    private var mPositionInFSHandle = -1
    private var mRadiusHandle = -1

    private val mDownPosInVS = FloatArray(2)
    private val mDownPosInFS = FloatArray(2)
    private var mRadius = 100.0f

    private var mWidth = 0f
    private var mHeight = 0f

    // 부 생성자 본문은 모든 프로퍼티 초기화 뒤에 실행되므로, Java 와 같이
    // 아래쪽에 선언된 mWhiteholeObjectListener 가 이미 대입된 상태에서 setListener 가 불린다.
    constructor() : super("WhiteholeObject") {
        setListener(mWhiteholeObjectListener)
    }

    override fun update() {
        GLES20.glUniform2f(
            mPositionInVSHandle, mDownPosInVS[0],
            mDownPosInVS[1]
        )
        GLES20.glUniform2f(
            mPositionInFSHandle, mDownPosInFS[0],
            mDownPosInFS[1]
        )
        GLES20.glUniform1f(mRadiusHandle, mRadius)
    }

    override fun getUniformLocations() {
        mPositionInVSHandle = mShader.getUniformLocation("uTouchPosInVS")
        mPositionInFSHandle = mShader.getUniformLocation("uTouchPosInFS")

        mRadiusHandle = mShader.getUniformLocation("uRadius")
        GLES20.glUniform1f(mRadiusHandle, 0.1f)

        val handle = mShader.getUniformLocation("uBandWidth")
        val context = GLESContext.getInstance().getContext()
        GLES20.glUniform1f(
            handle, GLESUtils
                .getPixelFromDpi(context, WhiteholeConfig.BAND_WIDTH).toFloat()
        )
    }

    fun setScreenSize(width: Float, height: Float) {
        mWidth = width
        mHeight = height
    }

    fun setPosition(x: Float, y: Float) {

        mDownPosInVS[0] = x - mWidth * 0.5f
        mDownPosInVS[1] = mHeight * 0.5f - y

        mDownPosInFS[0] = x / mWidth
        mDownPosInFS[1] = y / mHeight
    }

    fun setRadius(radius: Float) {
        mRadius = radius
    }

    private val mWhiteholeObjectListener: GLESObjectListener = object : GLESObjectListener {

        override fun update(obj: GLESObject?) {

        }

        override fun apply(obj: GLESObject?) {
            GLES20.glUniform2f(
                mPositionInVSHandle, mDownPosInVS[0],
                mDownPosInVS[1]
            )
            GLES20.glUniform2f(
                mPositionInFSHandle, mDownPosInFS[0],
                mDownPosInFS[1]
            )
            GLES20.glUniform1f(mRadiusHandle, mRadius)
        }
    }
}
