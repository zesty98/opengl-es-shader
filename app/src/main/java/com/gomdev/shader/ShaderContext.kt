package com.gomdev.shader

import com.gomdev.gles.GLESConfig
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext

class ShaderContext private constructor() {

    private var mShaderInfos: ArrayList<ShaderInfo>
    private var mSampleName: String? = null
    private var mNumOfShaders = 0
    private var mSavedShaderInfo: ShaderInfo? = null

    private var mShowInfo = true
    private var mShowFPS = true
    private var mUseGLES30 = GLESConfig.DEFAULT_GLES_VERSION == Version.GLES_30

    private var mExtensions: String? = null
    private var mRenderer: String? = null
    private var mVendor: String? = null
    private var mVersion: String? = null

    private var mHardware: String? = null
    private var mArchitecture: String? = null
    private var mFeature: String? = null

    private var mSupportedGLESVersion = Version.GLES_20

    init {
        mShaderInfos = ArrayList()
    }

    fun setSampleName(name: String?) {
        mSampleName = name
    }

    fun getSampleName(): String? {
        return mSampleName
    }

    fun setNumOfShaders(num: Int) {
        mNumOfShaders = num
    }

    fun getNumOfShaders(): Int {
        return mNumOfShaders
    }

    fun setShaderInfo(
        sampleName: String?, title: String?,
        resID: Int, filePath: String?
    ) {
        val shader = ShaderInfo()
        shader.mSampleName = sampleName
        shader.mTitle = title
        shader.mResID = resID
        shader.mFilePath = filePath

        mShaderInfos.add(shader)
    }

    fun setShaderInfoList(list: ArrayList<ShaderInfo>) {
        mShaderInfos = list
    }

    fun getShaderInfoList(): ArrayList<ShaderInfo> {
        return mShaderInfos
    }

    fun clearShaderInfos() {
        mShaderInfos.clear()
    }

    fun setSavedShaderInfo(info: ShaderInfo?) {
        mSavedShaderInfo = info
    }

    fun getSavedShaderInfo(): ShaderInfo? {
        return mSavedShaderInfo
    }

    fun setShowInfo(showInfo: Boolean) {
        mShowInfo = showInfo
    }

    fun showInfo(): Boolean {
        return mShowInfo
    }

    fun setShowFPS(showFPS: Boolean) {
        mShowFPS = showFPS
    }

    fun showFPS(): Boolean {
        return mShowFPS
    }

    fun setUseGLES30(useGLES30: Boolean) {
        val supportedVersion = getInstance()!!.getSupportedGLESVersion()
        if (supportedVersion != Version.GLES_30 && supportedVersion != Version.GLES_31) {
            mUseGLES30 = false
            GLESContext.getInstance().setVersion(Version.GLES_20)
            return
        }
        mUseGLES30 = useGLES30

        if (useGLES30) {
            GLESContext.getInstance().setVersion(Version.GLES_30)
        } else {
            GLESContext.getInstance().setVersion(Version.GLES_20)
        }
    }

    fun useGLES30(): Boolean {
        return mUseGLES30
    }

    fun setExtensions(extensions: String?) {
        mExtensions = extensions
    }

    fun getExtensions(): String? {
        return mExtensions
    }

    fun setRenderer(renderer: String?) {
        mRenderer = renderer
    }

    fun getRenderer(): String? {
        return mRenderer
    }

    fun setVendor(vendor: String?) {
        mVendor = vendor
    }

    fun getVendor(): String? {
        return mVendor
    }

    fun setVersionStr(version: String?) {
        mVersion = version
    }

    fun getVersionStr(): String? {
        return mVersion
    }

    fun setHardware(hardware: String?) {
        mHardware = hardware
    }

    fun getHardware(): String? {
        return mHardware
    }

    fun setArchitecture(architecture: String?) {
        mArchitecture = architecture
    }

    fun getArchitecture(): String? {
        return mArchitecture
    }

    fun setFeature(feature: String?) {
        mFeature = feature
    }

    fun getFeature(): String? {
        return mFeature
    }

    fun setSupportedGLESVersion(version: Version) {
        mSupportedGLESVersion = version
    }

    fun getSupportedGLESVersion(): Version {
        return mSupportedGLESVersion
    }

    companion object {
        internal const val CLASS = "ShaderContext"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG

        private var sShaderContext: ShaderContext? = null

        fun getInstance(): ShaderContext? {
            return sShaderContext
        }

        fun newInstance(): ShaderContext {
            val shaderContext = ShaderContext()
            sShaderContext = shaderContext
            return shaderContext
        }
    }
}
