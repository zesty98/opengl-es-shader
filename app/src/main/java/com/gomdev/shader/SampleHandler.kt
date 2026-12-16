package com.gomdev.shader

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

import com.gomdev.gles.GLESConfig
import com.gomdev.gles.GLESContext

/**
 * Created by gomdev on 15. 6. 17..
 */
class SampleHandler(context: Context) : Handler(Looper.getMainLooper()) {

    private val mContext: Context = context

    private var mFPS: TextView? = null

    override fun handleMessage(msg: Message) {
        when (msg.what) {
            COMPILE_OR_LINK_ERROR -> {
                Toast.makeText(
                    mContext, "Compile or Link fails",
                    Toast.LENGTH_SHORT
                ).show()

                showCompileLog()
            }
            COMPILE_AND_LINK_SUCCESS -> setupInformation()
            UPDATE_FPS -> {
                val context = ShaderContext.getInstance()!!
                val showInfo = context.showInfo()
                val showFPS = context.showFPS()
                if (showInfo) {
                    val layout = (mContext as Activity)
                        .findViewById<LinearLayout>(R.id.layout_fps)
                    if (!showFPS) {
                        layout.visibility = View.INVISIBLE
                    } else {
                        layout.visibility = View.VISIBLE
                    }
                }

                if (!showFPS || !showInfo) {
                    return
                }

                if (mFPS == null) {
                    mFPS = (mContext as Activity)
                        .findViewById(R.id.fps)
                }
                mFPS!!.text = "" + msg.arg1
            }
        }
    }

    private fun setupInformation() {
        val layout = (mContext as Activity)
            .findViewById<LinearLayout>(R.id.layout_info)
        val showInfo = ShaderContext.getInstance()!!.showInfo()
        if (showInfo) {
            layout.visibility = View.VISIBLE
            showGLESVersion()
        } else {
            layout.visibility = View.INVISIBLE
        }
    }

    private fun showGLESVersion() {
        val textView = (mContext as Activity)
            .findViewById<TextView>(R.id.layout_version)

        val version = GLESContext.getInstance().getVersion()
        when (version) {
            GLESConfig.Version.GLES_20 -> textView.text = "OpenGL ES 2.0"
            GLESConfig.Version.GLES_30 -> textView.text = "OpenGL ES 3.0"
            else -> {
            }
        }
    }

    private fun showCompileLog() {
        val view = (mContext as Activity)
            .findViewById<TextView>(R.id.error_log)
        val layout = (mContext as Activity)
            .findViewById<LinearLayout>(R.id.layout_info)

        val compileLog = GLESContext.getInstance()
            .getShaderErrorLog()
        if (compileLog != null) {
            view.text = compileLog
            view.visibility = View.VISIBLE
            layout.visibility = View.INVISIBLE
        } else {
            view.visibility = View.INVISIBLE
            layout.visibility = View.VISIBLE
        }
    }

    companion object {
        private const val CLASS = "SampleHandler"
        private const val TAG = ShaderConfig.TAG + "_" + CLASS
        private const val DEBUG = ShaderConfig.DEBUG

        const val COMPILE_OR_LINK_ERROR = 1
        const val COMPILE_AND_LINK_SUCCESS = 2
        const val UPDATE_FPS = 3
    }
}
