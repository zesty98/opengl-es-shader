package com.gomdev.shader

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.Handler
import android.util.Log

import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class DummyRenderer(context: Context) : GLSurfaceView.Renderer {

    private val mContext: Context = context
    private lateinit var mHandler: Handler

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCrated()")
        }

        mHandler.sendEmptyMessage(MainActivity.REMOVE_DUMMY_GL_SURFACE)

        saveGPUInfoToPreferences()
    }

    private fun saveGPUInfoToPreferences() {
        val pref = mContext.getSharedPreferences(
            ShaderConfig.PREF_NAME, 0
        )
        val editor = pref.edit()

        // extensions
        val extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS)
        ShaderContext.getInstance()!!.setExtensions(extensions)

        editor.putString(ShaderConfig.PREF_GLES_EXTENSION, extensions)

        // renderer
        val renderer = GLES20.glGetString(GLES20.GL_RENDERER)
        ShaderContext.getInstance()!!.setRenderer(renderer)

        editor.putString(ShaderConfig.PREF_GLES_RENDERER, renderer)

        // vendor
        val vendor = GLES20.glGetString(GLES20.GL_VENDOR)
        ShaderContext.getInstance()!!.setVendor(vendor)

        editor.putString(ShaderConfig.PREF_GLES_VENDOR, vendor)

        // version
        val version = GLES20.glGetString(GLES20.GL_VERSION)
        ShaderContext.getInstance()!!.setVersionStr(version)

        editor.putString(ShaderConfig.PREF_GLES_VERSION, version)

        editor.commit()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        if (DEBUG) {
            Log.d(
                TAG, "onSurfaceChanged() width=" + width + " height="
                        + height
            )
        }

        GLES20.glViewport(0, 0, 1, 1)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (DEBUG) {
            Log.d(TAG, "onDrawFrame()")
        }
    }

    fun setHandler(handler: Handler) {
        mHandler = handler
    }

    companion object {
        internal const val CLASS = "DummyRenderer"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
