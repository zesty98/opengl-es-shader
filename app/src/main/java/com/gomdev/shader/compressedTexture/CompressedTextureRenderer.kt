package com.gomdev.shader.compressedTexture

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.opengl.GLES20
import android.text.InputType
import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESCompressedTextureInfo
import com.gomdev.gles.GLESConfig
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESDDSDecoder
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESMeshUtils
import com.gomdev.gles.GLESNode
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESUtils
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils
import java.io.IOException

class CompressedTextureRenderer(context: Context) : SampleRenderer(context) {

    internal enum class TextureType {
        NONE,
        ORIGINAL,
        ETC1,
        ATC_RGB,
        ATC_RGBA_EXPLICIT,
        ATC_RGBA_INTERPOLATED,
        ETC2_RGB,
        ETC2_RGB_PUNCHTHROUGHT_ALPHA,
        ETC2_RGBA,
        S3TC_DXT1_RGBA,
        S3TC_DXT3_RGBA,
        S3TC_DXT5_RGBA
    }

    internal inner class TextureInfo(type: TextureType, info: String) {
        private val mType: TextureType = type
        private val mInfo: String = info
        private var mTexture: GLESTexture? = null
        private var mResID = 0
        private var mInternalFormat = 0

        internal fun getType(): TextureType {
            return mType
        }

        internal fun getInfo(): String {
            return mInfo
        }

        internal fun setTexture(texture: GLESTexture?) {
            mTexture = texture
        }

        internal fun getTexture(): GLESTexture? {
            return mTexture
        }

        internal fun setResID(resID: Int) {
            mResID = resID
        }

        internal fun getResID(): Int {
            return mResID
        }

        internal fun setInternalFormat(internalFormat: Int) {
            mInternalFormat = internalFormat
        }

        internal fun getInternalFormat(): Int {
            return mInternalFormat
        }
    }

    private val mRenderer: GLESRenderer
    private lateinit var mSM: GLESSceneManager

    private lateinit var mRoot: GLESNode
    private var mObject: GLESObject? = null
    private var mBGObject: GLESObject? = null
    private lateinit var mShader: GLESShader

    private lateinit var mBGTexture: GLESTexture
    private lateinit var mOriginalTexture: GLESTexture

    private val mGestureDetector: GestureDetector

    private val mVersion: Version

    private var mScreenRatio = 0f

    private var mIndex = 0

    private val mLockObject = Any()

    private lateinit var mLayout: LinearLayout
    private lateinit var mInfoView: TextView

    private val mTextureInfos: MutableMap<TextureType, TextureInfo> = LinkedHashMap()
    private lateinit var mTextureTypes: Array<TextureType>

    // init 블록의 GestureDetector 생성자에 넘기므로 init 블록보다 앞에 선언한다.
    val mGestureListener: GestureDetector.SimpleOnGestureListener = object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            mIndex++

            val size = mTextureInfos.size
            if (mIndex > size - 1) {
                mIndex = 0
            }

            synchronized(mLockObject) {

                val type = mTextureTypes[mIndex]
                val info = mTextureInfos[type]

                if (type == TextureType.NONE) {
                    mObject!!.hide()
                } else {
                    mObject!!.show()
                }
                // 1.02 의 setTexture 는 null 을 받으면 아무것도 하지 않았다. 2.0 은 null 을 받지 않는다.
                val texture = info!!.getTexture()
                if (texture != null) {
                    mObject!!.setTexture(texture)
                }
                mInfoView.text = info.getInfo()

                mView.requestRender()
            }
            return super.onSingleTapUp(e)
        }
    }

    init {
        mVersion = GLESContext.version

        mRenderer = GLESRenderer.createRenderer()!!

        setupInfoView()

        createScene()

        mGestureDetector = GestureDetector(context, mGestureListener)
    }

    private fun setupTextureInfos() {
        mTextureInfos.clear()

        var info = TextureInfo(TextureType.NONE, "BG")
        mTextureInfos[TextureType.NONE] = info

        info = TextureInfo(TextureType.ORIGINAL, "BG + Original")
        mTextureInfos[TextureType.ORIGINAL] = info

        var isSupport = GLESUtils.checkGLESExtension("GL_OES_compressed_ETC1_RGB8_texture")
        if (isSupport) {
            info = TextureInfo(TextureType.ETC1, "BG + ETC1")
            info.setResID(R.raw.transparent_etc1_rgb)
            info.setInternalFormat(GLESConfig.GL_ETC1_RGB8_OES)

            mTextureInfos[TextureType.ETC1] = info
        }

        isSupport = GLESUtils.checkGLESExtension("GL_AMD_compressed_ATC_texture")
        if (isSupport) {
            info = TextureInfo(TextureType.ATC_RGB, "BG + ATC_RGB")
            info.setResID(R.raw.transparent_atc_rgb)
            info.setInternalFormat(GLESConfig.GL_ATC_RGB_AMD)
            mTextureInfos[TextureType.ATC_RGB] = info

            info = TextureInfo(TextureType.ATC_RGBA_EXPLICIT, "BG + ATC_RGBA_EXPLICIT")
            info.setResID(R.raw.transparent_atc_rgba_e)
            info.setInternalFormat(GLESConfig.GL_ATC_RGBA_EXPLICIT_ALPHA_AMD)
            mTextureInfos[TextureType.ATC_RGBA_EXPLICIT] = info

            info = TextureInfo(TextureType.ATC_RGBA_INTERPOLATED, "BG + ATC_RGBA_INTERPOLATED")
            info.setResID(R.raw.transparent_atc_rgba_i)
            info.setInternalFormat(GLESConfig.GL_ATC_RGBA_INTERPOLATED_ALPHA_AMD)
            mTextureInfos[TextureType.ATC_RGBA_INTERPOLATED] = info
        }

        isSupport = GLESUtils.checkGLESExtension("GL_EXT_texture_compression_dxt1")
        if (isSupport) {
            info = TextureInfo(TextureType.S3TC_DXT1_RGBA, "BG + S3TC_DXT1_RGBA")
            info.setResID(R.raw.transparent_s3tc_dxt1_rgba)
            info.setInternalFormat(GLESConfig.GL_COMPRESSED_RGBA_S3TC_DXT1_EXT)
            mTextureInfos[TextureType.S3TC_DXT1_RGBA] = info
        }

        isSupport = GLESUtils.checkGLESExtension("GL_EXT_texture_compression_s3tc")
        if (isSupport) {
            info = TextureInfo(TextureType.S3TC_DXT3_RGBA, "BG + S3TC_DXT3_RGBA")
            info.setResID(R.raw.transparent_s3tc_dxt3_rgba)
            info.setInternalFormat(GLESConfig.GL_COMPRESSED_RGBA_S3TC_DXT3_EXT)
            mTextureInfos[TextureType.S3TC_DXT3_RGBA] = info

            info = TextureInfo(TextureType.S3TC_DXT5_RGBA, "BG + S3TC_DXT5_RGBA")
            info.setResID(R.raw.transparent_s3tc_dxt5_rgba)
            info.setInternalFormat(GLESConfig.GL_COMPRESSED_RGBA_S3TC_DXT5_EXT)
            mTextureInfos[TextureType.S3TC_DXT5_RGBA] = info
        }

        if (mVersion == Version.GLES_30) {
            info = TextureInfo(TextureType.ETC2_RGB, "BG + ETC2_RGB")
            info.setResID(R.raw.transparent_etc2_rgb8)
            info.setInternalFormat(GLESConfig.GL_COMPRESSED_RGB8_ETC2)
            mTextureInfos[TextureType.ETC2_RGB] = info

            info = TextureInfo(TextureType.ETC2_RGB_PUNCHTHROUGHT_ALPHA, "BG + ETC2_RGB8_PUNCHTHROUGH_ALPHA1")
            info.setResID(R.raw.transparent_etc2_rgb8_a1)
            info.setInternalFormat(GLESConfig.GL_COMPRESSED_RGB8_PUNCHTHROUGH_ALPHA1_ETC2)
            mTextureInfos[TextureType.ETC2_RGB_PUNCHTHROUGHT_ALPHA] = info

            info = TextureInfo(TextureType.ETC2_RGBA, "BG + ETC2_RGBA")
            info.setResID(R.raw.transparent_etc2_rgba)
            info.setInternalFormat(GLESConfig.GL_COMPRESSED_RGBA8_ETC2_EAC)
            mTextureInfos[TextureType.ETC2_RGBA] = info
        }

        val types: Set<TextureType> = mTextureInfos.keys
        mTextureTypes = types.toTypedArray()
    }

    private fun setupInfoView() {
        mLayout = (mContext as Activity)
                .findViewById<LinearLayout>(R.id.layout_info)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)

        mInfoView = TextView(mContext)
        mLayout.addView(mInfoView, params)
        mInfoView.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        mInfoView.setTextColor(Color.WHITE)
        mInfoView.visibility = View.VISIBLE
        val margin = mContext.resources.getDimensionPixelSize(R.dimen.textview_margin)
        mInfoView.setPadding(margin, margin, margin, margin)
        mInfoView.text = "BG"

        mIndex = 0
    }

    private fun createScene() {
        mSM = GLESSceneManager.createSceneManager()
        mRoot = mSM.createRootNode("Root")

        mBGObject = mSM.createObject("BG")
        mObject = mSM.createObject("Object")

        run {
            val state = GLESGLState()
            state.cullFaceState = true
            state.cullFace = GLES20.GL_BACK
            state.depthState = true
            state.depthFunc = GLES20.GL_LEQUAL
            state.blendState = true
            state.setBlendFunc(
                    GLES20.GL_SRC_ALPHA,
                    GLES20.GL_ONE_MINUS_SRC_ALPHA)

            mObject!!.glState = state
        }

        run {
            val state = GLESGLState()
            state.cullFaceState = true
            state.cullFace = GLES20.GL_BACK
            state.depthState = true
            state.depthFunc = GLES20.GL_LEQUAL
            state.blendState = true
            state.setBlendFunc(
                    GLES20.GL_SRC_ALPHA,
                    GLES20.GL_ONE_MINUS_SRC_ALPHA)

            mBGObject!!.glState = state
        }

        mRoot.addChild(mBGObject!!)
        mRoot.addChild(mObject!!)
    }

    fun destroy() {
        mObject = null
        mBGObject = null
    }

    override fun onDrawFrame() {
        synchronized(mLockObject) {
            super.updateFPS()

            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

            mRenderer.updateScene(mSM)
            mRenderer.drawScene(mSM)
        }
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mRenderer.reset()

        mScreenRatio = width.toFloat() / height

        val camera = setupCamera(width, height)

        mObject!!.camera = camera
        mBGObject!!.camera = camera

        val vertexInfo = GLESMeshUtils.createPlane(mShader,
                width.toFloat(), height.toFloat(), false, true, false, false)

        mObject!!.setVertexInfo(vertexInfo, true, true)
        mObject!!.hide()

        mBGObject!!.setVertexInfo(vertexInfo, true, true)
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        val camera = GLESCamera()

        val fovy = 30f
        val eyeZ = (height / 2f) / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.01f, eyeZ * 10f)

        camera.viewport = GLESRect(0, 0, width, height)

        return camera
    }

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        setupTextureInfos()

        createTextures()

        mObject!!.setShader(mShader)
        mObject!!.setTexture(mOriginalTexture)

        mBGObject!!.setShader(mShader)
        mBGObject!!.setTexture(mBGTexture)
    }

    private fun createTextures() {
        run {
            val bitmap = GLESUtils.makeBitmap(512, 512, Bitmap.Config.ARGB_8888, 0xFFFFFF00.toInt())
            val builder = GLESTexture.Builder(
                    GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height)
            mBGTexture = builder.load(bitmap)
        }

        run {
            val bitmap = BitmapFactory.decodeResource(mContext.resources, R.drawable.transparent)
            val builder = GLESTexture.Builder(
                    GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height)
            mOriginalTexture = builder.load(bitmap)
            val textureInfo = mTextureInfos[TextureType.ORIGINAL]
            textureInfo!!.setTexture(mOriginalTexture)
        }

        for (i in 2 until mTextureTypes.size) {
            val type = mTextureTypes[i]
            val info = mTextureInfos[type]

            val inputStream = mContext.resources.openRawResource(info!!.getResID())
            var compressedTextureInfo: GLESCompressedTextureInfo? = null
            try {
                compressedTextureInfo = GLESDDSDecoder.decode(inputStream)
            } catch (e: IOException) {
                e.printStackTrace()
            }
            val builder = GLESTexture.Builder(
                    GLES20.GL_TEXTURE_2D, compressedTextureInfo!!.width, compressedTextureInfo.height)
                    .setInternalFormat(info.getInternalFormat())
            val texture = builder.load(compressedTextureInfo.data!!)

            val textureInfo = mTextureInfos[type]
            textureInfo!!.setTexture(texture)
        }
    }

    override fun createShader(): Boolean {
        if (DEBUG) {
            Log.d(TAG, "createShader()")
        }

        mShader = GLESShader(mContext)

        val vsSource = ShaderUtils.getShaderSource(mContext, 0)
        val fsSource = ShaderUtils.getShaderSource(mContext, 1)

        mShader.setShaderSource(vsSource, fsSource)
        if (!mShader.load()) {
            return false
        }

        if (mVersion == Version.GLES_20) {
            var attribName = GLESShaderConstant.ATTRIB_POSITION
            mShader.setPositionAttribIndex(attribName)

            attribName = GLESShaderConstant.ATTRIB_TEXCOORD
            mShader.setTexCoordAttribIndex(attribName)
        }

        return true
    }

    // 같은 패키지의 CompressedTextureActivity 가 호출하므로 public 으로 연다
    // (Java protected 는 같은 패키지에서 보였지만 Kotlin protected 는 그렇지 않다).
    public override fun onTouchEvent(event: MotionEvent): Boolean {
        return mGestureDetector.onTouchEvent(event)
    }

    companion object {
        private const val CLASS = "CompressedTextureRenderer"
        private const val TAG = CompressedTextureConfig.TAG + "_" + CLASS
        private const val DEBUG = CompressedTextureConfig.DEBUG
    }
}
