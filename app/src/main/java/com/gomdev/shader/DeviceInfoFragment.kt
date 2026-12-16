package com.gomdev.shader

import android.annotation.SuppressLint
import android.app.Service
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView

import com.gomdev.gles.GLESConfig

@SuppressLint("InflateParams")
class DeviceInfoFragment : MainFragment() {

    private var mLayout: FrameLayout? = null
    private var mProgressBar: ProgressBar? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        if (DEBUG) {
            Log.d(TAG, "onCreateView() " + this)
        }

        val layout = inflater.inflate(
            R.layout.fragment_device_info, null
        ) as FrameLayout
        mLayout = layout

        mProgressBar = mLayout!!.findViewById(R.id.progressBar)
        mProgressBar!!.visibility = View.VISIBLE

        setDeviceInfo()

        return layout
    }

    private fun setDeviceInfo() {
        if (DEBUG) {
            Log.d(TAG, "setDeviceInfo()")
        }

        val shaderContext = ShaderContext.getInstance()!!

        // Hardware
        val hardwareView = mLayout!!.findViewById<TextView>(R.id.hardware)

        val hardware = shaderContext.getHardware()
        hardwareView.text = hardware

        // Architecture
        val architectureView = mLayout!!
            .findViewById<TextView>(R.id.architecture)

        val architecture = shaderContext.getArchitecture()
        architectureView.text = architecture

        // Feature
        val featureView = mLayout!!.findViewById<TextView>(R.id.feature)

        val feature = shaderContext.getFeature()
        featureView.text = feature

        // Vendor
        val vendorView = mLayout!!.findViewById<TextView>(R.id.vendor)

        val vendor = shaderContext.getVendor()
        vendorView.text = vendor

        // Renderer
        val rendererView = mLayout!!.findViewById<TextView>(R.id.renderer)

        val renderer = shaderContext.getRenderer()
        rendererView.text = renderer

        // set GLESVersion
        val versionView = mLayout!!.findViewById<TextView>(R.id.version)

        val versionStr = getGLESVersionStr()
        versionView.text = versionStr

        val extensionView = mLayout!!
            .findViewById<TextView>(R.id.extensions)
        val extensions = shaderContext.getExtensions()
        extensionView.text = extensions

        if (extensions != null) {
            mProgressBar!!.visibility = View.GONE
        }
    }

    private fun getGLESVersionStr(): String? {
        val shaderContext = ShaderContext.getInstance()!!
        var versionStr = shaderContext.getVersionStr()
        if (versionStr != null) {
            return versionStr
        } else {
            val version = shaderContext.getSupportedGLESVersion()
            when (version) {
                GLESConfig.Version.GLES_31 -> versionStr = "OpenGL ES 3.1"
                GLESConfig.Version.GLES_30 -> versionStr = "OpenGL ES 3.0"
                GLESConfig.Version.GLES_20 -> versionStr = "OpenGL ES 2.0"
                GLESConfig.Version.GLES_10 -> versionStr = "OpenGL ES 1.0"
                else -> versionStr = "OpenGL ES 1.0"
            }
        }

        return versionStr
    }

    internal fun updateDeviceInfo() {
        if (DEBUG) {
            Log.d(TAG, "updateDeviceInfo()")
        }

        if (mLayout == null) {
            val inflater = requireActivity()
                .getSystemService(Service.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            mLayout = inflater.inflate(
                R.layout.fragment_device_info, null
            ) as FrameLayout?

            if (mLayout == null) {
                Log.e(TAG, "updateDeviceInfo() mLayout is null")
                return
            }
        }

        if (mProgressBar == null) {
            mProgressBar = mLayout!!.findViewById(R.id.progressBar)
            if (mProgressBar == null) {
                Log.e(TAG, "updateDeviceInfo() mProgressBar is null")
                return
            }
        }

        setDeviceInfo()
    }

    override fun getFragmentPosition(): Int {
        return MainActivity.TAB_DEVICEINFO_POSITION
    }

    companion object {
        internal const val CLASS = "DeviceInfoFragment"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
