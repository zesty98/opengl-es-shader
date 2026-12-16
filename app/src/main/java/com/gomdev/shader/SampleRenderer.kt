package com.gomdev.shader

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Handler
import android.util.Log
import android.view.MotionEvent

import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESUtils

import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

abstract class SampleRenderer(context: Context) : GLSurfaceView.Renderer {

    protected var mContext: Context
    protected lateinit var mView: GLSurfaceView

    private var mIsShaderCompiled = false
    private var mIsOnSurfaceCreatedCalled = false

    protected var mHandler: Handler

    init {
        mContext = context

        GLESContext.getInstance().setContext(context)

        mHandler = SampleHandler(context)
    }

    fun setSurfaceView(surfaceView: GLSurfaceView) {
        mView = surfaceView
    }

    /**
     * 액티비티가 받은 터치 좌표는 창 기준이다. GL 화면 기준 좌표가 필요하면 이 위치를 뺀다.
     * GL 화면은 [ShaderUtils.applyWindowInsetsPadding] 이 준 padding 안쪽에 놓이므로
     * 콘텐츠 뷰의 top 으로는 위치를 구할 수 없다.
     */
    protected fun getSurfaceLocationInWindow(): IntArray {
        val location = IntArray(2)
        mView.getLocationInWindow(location)
        return location
    }

    protected fun updateFPS() {
        val fps = GLESUtils.getFPS().toInt()

        val msg = mHandler.obtainMessage(UPDATE_FPS)
        msg.arg1 = fps
        mHandler.sendMessage(msg)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCreated()")
        }

        mIsShaderCompiled = createShader()

        if (mIsShaderCompiled) {
            mHandler.sendEmptyMessage(SampleRenderer.COMPILE_AND_LINK_SUCCESS)
            onSurfaceCreated()
        } else {
            mHandler.sendEmptyMessage(SampleRenderer.COMPILE_OR_LINK_ERROR)
            Log.e(TAG, "\t shader compiliation fails")
        }

        mIsOnSurfaceCreatedCalled = true
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceChanged()")
        }

        if (!mIsOnSurfaceCreatedCalled) {
            mIsShaderCompiled = createShader()
        }

        if (mIsShaderCompiled) {
            mHandler.sendEmptyMessage(SampleRenderer.COMPILE_AND_LINK_SUCCESS)
            onSurfaceChanged(width, height)
        } else {
            mHandler.sendEmptyMessage(SampleRenderer.COMPILE_OR_LINK_ERROR)
        }

        mIsOnSurfaceCreatedCalled = false
    }

    override fun onDrawFrame(gl: GL10?) {
        if (DEBUG) {
            Log.d(TAG, "onDrawFrame()")
        }

        if (mIsShaderCompiled) {
            onDrawFrame()
        }
    }

    protected open fun onTouchEvent(event: MotionEvent): Boolean {
        return false
    }

    protected abstract fun onSurfaceCreated()

    protected abstract fun onSurfaceChanged(width: Int, height: Int)

    protected abstract fun onDrawFrame()

    protected abstract fun createShader(): Boolean

    companion object {
        internal const val CLASS = "SampleRenderer"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG

        protected const val COMPILE_OR_LINK_ERROR = 1
        protected const val COMPILE_AND_LINK_SUCCESS = 2
        protected const val UPDATE_FPS = 3

        init {
            System.loadLibrary("gomdev")
        }
    }
}
