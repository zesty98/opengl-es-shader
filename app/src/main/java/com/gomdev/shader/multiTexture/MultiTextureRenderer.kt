package com.gomdev.shader.multiTexture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.util.Log

import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESNode
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESObjectListener
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESRendererListener
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.util.Random

class MultiTextureRenderer(context: Context) : SampleRenderer(context), GLESRendererListener {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private val mRoot: GLESNode

    private var mObjects: Array<MultiTextureObject?>? = null
    private lateinit var mShader: GLESShader
    private lateinit var mCheckTexture: GLESTexture

    private val mRandom = Random()

    private var mSpacing = 0
    private var mObjectWidth = 0
    private var mNumOfObjectsInWidth = 0
    private var mNumOfObjectsInHeight = 0
    private var mNumOfObjects = 0

    private val mVersion: Version

    private var mScreenRatio = 0f

    init {
        if (DEBUG) {
            Log.d(TAG, "MultiTextureRenderer()")
        }

        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        mRoot = mSM.createRootNode("Root")

        mRenderer.setListener(this)
    }

    fun destroy() {
        mObjects = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceChanged() width=$width height=$height")
        }

        mRenderer.reset()

        mScreenRatio = width.toFloat() / height

        val camera = setupCamera(width, height)

        mSpacing = GLESUtils.getPixelFromDpi(mContext, SPACING.toFloat())
        mObjectWidth = GLESUtils.getPixelFromDpi(mContext, DEFAULT_WIDTH.toFloat())
        mNumOfObjectsInWidth = width / (mObjectWidth + mSpacing)
        mObjectWidth = (width - mSpacing * (mNumOfObjectsInWidth + 1)) / mNumOfObjectsInWidth
        mNumOfObjectsInHeight = Math.ceil(height.toDouble() / (mObjectWidth + mSpacing)).toInt()
        mNumOfObjects = mNumOfObjectsInWidth * mNumOfObjectsInHeight

        mObjects = arrayOfNulls(mNumOfObjects)

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(false)
        state.setBlendState(true)
        state.setBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        mRoot.removeAll()

        for (i in 0 until mNumOfObjects) {
            val obj = MultiTextureObject("Object $i")
            mObjects!![i] = obj
            obj.setGLState(state)
            obj.setCamera(camera)
            obj.setShader(mShader)
            obj.setListener(mListener)
            obj.setIndex(i)

            mRoot.addChild(obj)

            val x = -width * 0.5f + mSpacing + (i % mNumOfObjectsInWidth) * (mObjectWidth + mSpacing)
            val y = height * 0.5f - mSpacing - (i / mNumOfObjectsInWidth) * (mObjectWidth + mSpacing)

            val vertexInfo = MultiTextureUtils.createObject(
                mShader,
                x, y, mObjectWidth.toFloat(), mObjectWidth.toFloat()
            )
            obj.setVertexInfo(vertexInfo, true, true)

            val color = mRandom.nextInt() or 0xFF000000.toInt()
            val bitmap = GLESUtils.makeBitmap(16, 16, Bitmap.Config.ARGB_8888, color)
            val texture = GLESTexture.Builder(GLES20.GL_TEXTURE_2D, 16, 16)
                .load(bitmap)
            bitmap.recycle()

            obj.setTexture(texture)
        }
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        if (DEBUG) {
            Log.d(TAG, "setupCamera() width=$width hegiht=$height")
        }

        val camera = GLESCamera()

        val fovy = 30f
        val eyeZ = (height / 2f) / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.001f, eyeZ * 3f)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }

    override fun onSurfaceCreated() {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCreated()")
        }

        GLES20.glClearColor(1f, 1f, 1f, 1f)

        val bitmap = BitmapFactory.decodeResource(mContext.resources, R.drawable.check_white_80)
        mCheckTexture = GLESTexture.Builder(GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height)
            .load(bitmap)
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

        var location = mShader.getUniformLocation("uTexture")
        GLES20.glUniform1i(location, 0)

        location = mShader.getUniformLocation("uTexture2")
        GLES20.glUniform1i(location, 1)

        location = mShader.getUniformLocation("uUseMultiTexture")
        GLES20.glUniform1i(location, 1)

        return true
    }

    internal fun getIndex(x: Float, y: Float): Int {
        val xOffset = (x / mObjectWidth).toInt()
        val yOffset = (y / mObjectWidth).toInt()

        val index = yOffset * mNumOfObjectsInWidth + xOffset

        return index
    }

    fun touchDown(x: Float, y: Float) {
        var x = x
        var y = y
        if (DEBUG) {
            Log.d(TAG, "touchDown() x=$x y=$y")
        }

        val surfaceLocation = getSurfaceLocationInWindow()
        x -= surfaceLocation[0]
        y -= surfaceLocation[1]

        val index = getIndex(x, y)
        val obj = mObjects!![index]!!
        val isChecked = obj.isChecked()
        if (isChecked) {
            obj.setCheck(false)
        } else {
            obj.setCheck(true)
        }

        mView.requestRender()
    }

    fun touchUp(x: Float, y: Float) {
        mView.requestRender()
    }

    fun touchMove(x: Float, y: Float) {
    }

    fun touchCancel(x: Float, y: Float) {
    }

    override fun setupVBO(shader: GLESShader?, vertexInfo: GLESVertexInfo?) {

    }

    override fun setupVAO(shader: GLESShader?, vertexInfo: GLESVertexInfo?) {

    }

    override fun enableVertexAttribute(obj: GLESObject?) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mCheckTexture.getTextureID())
    }

    override fun disableVertexAttribute(obj: GLESObject?) {

    }

    private val mListener: GLESObjectListener = object : GLESObjectListener {
        override fun update(obj: GLESObject?) {

        }

        override fun apply(obj: GLESObject?) {
            val multiTextureObject = obj as MultiTextureObject
            if (multiTextureObject.isChecked()) {
                val location = mShader.getUniformLocation("uUseMultiTexture")
                GLES20.glUniform1i(location, 1)
            } else {
                val location = mShader.getUniformLocation("uUseMultiTexture")
                GLES20.glUniform1i(location, 0)
            }
        }
    }

    companion object {
        private const val CLASS = "MultiTextureRenderer"
        private const val TAG = MultiTextureConfig.TAG + "_" + CLASS
        private const val DEBUG = MultiTextureConfig.DEBUG

        private const val SPACING = 1           // dp
        private const val DEFAULT_WIDTH = 100   // dp
    }
}
