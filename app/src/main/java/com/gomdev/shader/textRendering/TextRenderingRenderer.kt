package com.gomdev.shader.textRendering

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.opengl.GLES20
import android.opengl.GLES30
import android.util.Log

import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESMeshUtils
import com.gomdev.gles.GLESNode
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESRendererListener
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Calendar

class TextRenderingRenderer(context: Context) : SampleRenderer(context), GLESRendererListener {

    private val TEXT_SIZE = 20f        // dpi
    private val TEXT_SHADOW_RADIUS = 0.7f  // dpi
    private val TEXT_SHADOW_DX = 0.3f  // dpi
    private val TEXT_SHADOW_DY = 0.3f  // dpi
    private val TEXT_SHADOW_COLOR = 0x88444444.toInt()
    private val TEXT_COLOR = 0xFF222222.toInt()
    private val TEXT_MARGIN = 3

    private val mRenderer: GLESRenderer
    private lateinit var mSM: GLESSceneManager

    private var mObject: GLESObject? = null
    private lateinit var mTexture: GLESTexture

    private lateinit var mShader: GLESShader
    private val mVersion: Version

    private var mScreenRatio = 0f
    private var mWidth = 0
    private var mHeight = 0

    private var mMargin = 0

    private lateinit var mBitmap: Bitmap

    private var mNumOfObject = 0
    private var mTextWidth = 0
    private var mTextHeight = 0

    private var mPBOID = -1
    private var mTextureID = -1

    init {
        if (DEBUG) {
            Log.d(TAG, "TextRenderingRenderer()")
        }

        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        createScene()

        mMargin = GLESUtils.getPixelFromDpi(mContext, TEXT_MARGIN.toFloat())
    }

    private fun createScene() {
        mSM = GLESSceneManager.createSceneManager()

        mRenderer.setListener(this)

        val root: GLESNode = mSM.createRootNode("Root")

        mObject = mSM.createObject("Object")

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(true)
        state.setDepthFunc(GLES20.GL_LEQUAL)
        mObject!!.setGLState(state)

        root.addChild(mObject)
    }

    fun destroy() {
        mObject = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)

        updateBitmap()

        if (mVersion == Version.GLES_30) {
            updateTextUsingPBO()
        }
    }

    internal fun updateBitmap() {
        val calendar = Calendar.getInstance()

        mBitmap.eraseColor(0xFFFFFFFF.toInt())
        for (i in 0 until mNumOfObject) {
            val text = calendar.time.toString()
            drawText(i, text)
        }
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceChanged() width=" + width + " height=" + height)
        }

        mWidth = width
        mHeight = height
        mScreenRatio = width.toFloat() / height

        mBitmap = createBitmap()
        updateBitmap()

        mRenderer.reset()

        val camera = setupCamera(width, height)

        mObject!!.setCamera(camera)

        val vertexInfo = GLESMeshUtils.createPlane(
            mShader,
            mBitmap.width.toFloat(), mBitmap.height.toFloat(),
            false, true, false, false
        )
        mObject!!.setVertexInfo(vertexInfo, true, false)

        if (mVersion == Version.GLES_30) {
            setupBufferObject()
        } else {
            val builder = GLESTexture.Builder(
                GLES20.GL_TEXTURE_2D, mBitmap.width, mBitmap.height
            )
            mTexture = builder.load(mBitmap)
            mTextureID = mTexture.getTextureID()

            mObject!!.setTexture(mTexture)
        }

        Log.d(TAG, "onSurfaceChanged() bitmap width=" + mBitmap.width + " height=" + mBitmap.height)
        Log.d(TAG, "\t bitmap width * height=" + (mBitmap.width * mBitmap.height * 4))
        Log.d(TAG, "\t config=" + mBitmap.config)
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        if (DEBUG) {
            Log.d(TAG, "setupCamera() width=" + width + " hegiht=" + height)
        }

        val camera = GLESCamera()

        val fovy = 30f
        val eyeZ = (height / 2f) / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.001f, eyeZ * 3f)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }

    private fun setupBufferObject() {
        val ids = IntArray(1)

        GLES30.glGenTextures(1, ids, 0)
        mTextureID = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mTextureID)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, mBitmap.width, mBitmap.height, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)

        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

        GLES30.glGenBuffers(1, ids, 0)
        mPBOID = ids[0]

        GLES30.glBindBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER, mPBOID)
        GLES30.glBufferData(GLES30.GL_PIXEL_UNPACK_BUFFER, mBitmap.byteCount, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER, 0)
    }

    private fun updateTextUsingPBO() {
        GLES30.glBindBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER, mPBOID)

        val buffer = GLES30.glMapBufferRange(GLES30.GL_PIXEL_UNPACK_BUFFER, 0, mBitmap.byteCount, GLES30.GL_MAP_WRITE_BIT)

        mBitmap.copyPixelsToBuffer(buffer)
    }

    override fun onSurfaceCreated() {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCreated()")
        }

        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)
//        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);

        mObject!!.setShader(mShader)
    }

    override fun createShader(): Boolean {
        if (DEBUG) {
            Log.d(TAG, "createShader()")
        }

        run {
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
        }

        return true
    }

    private fun createBitmap(): Bitmap {
        val calendar = Calendar.getInstance()
        val text = calendar.time.toString()

        val textPaint = Paint()
        textPaint.setAntiAlias(true)
        textPaint.setShadowLayer(
            GLESUtils.getPixelFromDpi(mContext, TEXT_SHADOW_RADIUS).toFloat(),
            GLESUtils.getPixelFromDpi(mContext, TEXT_SHADOW_DX).toFloat(),
            GLESUtils.getPixelFromDpi(mContext, TEXT_SHADOW_DY).toFloat(),
            TEXT_SHADOW_COLOR
        )
        textPaint.setTextSize(GLESUtils.getPixelFromDpi(mContext, TEXT_SIZE).toFloat())
        textPaint.setARGB(0xFF, 0x00, 0x00, 0x00)
        textPaint.setColor(TEXT_COLOR)

        val rect = Rect()
        textPaint.getTextBounds(text, 0, text.length, rect)
        val textWidth = textPaint.measureText(text, 0, text.length)
        val textHeight = rect.height().toFloat()

        rect.left -= mMargin
        rect.top -= mMargin
        rect.right += mMargin
        rect.bottom += mMargin

        mTextWidth = (textWidth + mMargin * 2f).toInt()
        mTextHeight = (textHeight + mMargin * 2f).toInt()

        mNumOfObject = Math.ceil((mHeight.toFloat() / mTextHeight).toDouble()).toInt()
        val bitmap = Bitmap.createBitmap(mTextWidth, mNumOfObject * mTextHeight, Bitmap.Config.ARGB_8888)

        return bitmap
    }

    private fun drawText(index: Int, text: String) {
        val textPaint = Paint()
        textPaint.setAntiAlias(true)
        textPaint.setShadowLayer(
            GLESUtils.getPixelFromDpi(mContext, TEXT_SHADOW_RADIUS).toFloat(),
            GLESUtils.getPixelFromDpi(mContext, TEXT_SHADOW_DX).toFloat(),
            GLESUtils.getPixelFromDpi(mContext, TEXT_SHADOW_DY).toFloat(),
            TEXT_SHADOW_COLOR
        )
        textPaint.setTextSize(GLESUtils.getPixelFromDpi(mContext, TEXT_SIZE).toFloat())
        textPaint.setARGB(0xFF, 0x00, 0x00, 0x00)
        textPaint.setColor(TEXT_COLOR)

        val rect = Rect()
        textPaint.getTextBounds(text, 0, text.length, rect)
        val textWidth = textPaint.measureText(text, 0, text.length)
        val textHeight = rect.height().toFloat()

        rect.left -= mMargin
        rect.top -= mMargin
        rect.right += mMargin
        rect.bottom += mMargin

        val width = textWidth + mMargin * 2f
        val height = textHeight + mMargin * 2f

        val x = mMargin.toFloat()
        val y = (height - textHeight) * 0.5f + textHeight + index * mTextHeight

        GLESUtils.drawTextToBitmap(x.toInt(), y.toInt(), text, textPaint, mBitmap, false)
    }

    fun touchDown(x: Float, y: Float) {
    }

    fun touchUp(x: Float, y: Float) {
    }

    fun touchMove(x: Float, y: Float) {
    }

    fun touchCancel(x: Float, y: Float) {
    }

    override fun setupVBO(shader: GLESShader, vertexInfo: GLESVertexInfo) {

    }

    override fun setupVAO(shader: GLESShader, vertexInfo: GLESVertexInfo) {

    }

    override fun enableVertexAttribute(`object`: GLESObject) {
        if (mVersion == Version.GLES_30) {
            unmap()
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mTextureID)
            mShader.texSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0, mBitmap.width, mBitmap.height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, 0)
        } else {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTextureID)
            val buffer: Buffer = ByteBuffer
                .allocateDirect(mBitmap.byteCount)
                .order(ByteOrder.nativeOrder()).asIntBuffer()

            mBitmap.copyPixelsToBuffer(buffer)
            buffer.position(0)

            GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, mBitmap.width, mBitmap.height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer)
        }
    }

    private fun unmap() {
        GLES30.glUnmapBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER)
    }

    override fun disableVertexAttribute(`object`: GLESObject) {
        GLES30.glBindBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER, 0)
    }

    companion object {
        private const val CLASS = "TextRenderingRenderer"
        private const val TAG = TextRenderingConfig.TAG + "_" + CLASS
        private const val DEBUG = true//TextRenderingConfig.DEBUG
    }
}
