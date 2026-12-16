package com.gomdev.shader.mipmap

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLES30
import android.util.Log

import com.gomdev.gles.GLESBitmapInfo
import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESMeshUtils
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESObjectListener
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESUtils
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

class MipmapRenderer(context: Context) : SampleRenderer(context) {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager

    private var mNonMipmap: GLESObject? = null
    private var mMipmap: GLESObject? = null

    private lateinit var mShader: GLESShader

    private val mVersion: Version

    private var mScreenRatio = 0f

    // Java 에서는 필드 초기화가 생성자 본문보다 먼저 실행된다.
    // 아래 init 블록이 이 리스너를 쓰므로 init 보다 앞에 선언한다.
    private val mNonMipampListener: GLESObjectListener = object : GLESObjectListener {

        override fun update(obj: GLESObject?) {
            val transform = obj!!.getTransform()

            transform.setIdentity()
            transform.setPreTranslate(0f, mScreenRatio, 0f)
            transform.setRotate(-60f, 1f, 0f, 0f)
            transform.setTranslate(0f, -0.5f, 0f)
        }

        override fun apply(obj: GLESObject?) {
        }
    }

    init {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        run {
            mNonMipmap = mSM.createObject("NonMipmap")
            mNonMipmap!!.setListener(mNonMipampListener)

            val state = GLESGLState()
            state.setCullFaceState(true)
            state.setCullFace(GLES20.GL_BACK)
            state.setDepthState(true)
            state.setDepthFunc(GLES20.GL_LEQUAL)
            mNonMipmap!!.setGLState(state)

            root.addChild(mNonMipmap)
        }

        run {
            mMipmap = mSM.createObject("Mipmap")
            mMipmap!!.setListener(mNonMipampListener)

            val state = GLESGLState()
            state.setCullFaceState(true)
            state.setCullFace(GLES20.GL_BACK)
            state.setDepthState(true)
            state.setDepthFunc(GLES20.GL_LEQUAL)
            mMipmap!!.setGLState(state)

            root.addChild(mMipmap)
        }
    }

    fun destroy() {
        mNonMipmap = null
        mMipmap = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mRenderer.reset()

        mScreenRatio = width.toFloat() / height

        val imgWidth = 1024
        val imgHeight = 1024
        val bitmap = GLESUtils.makeCheckerboard(imgWidth, imgHeight, 32)
        run {
            val camera = setupCamera(0, height / 2, width, height / 2)

            mNonMipmap!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils
                .createPlane(
                    mShader,
                    mScreenRatio * 2f, mScreenRatio * 2f,
                    false, true, false, false
                )
            mNonMipmap!!.setVertexInfo(vertexInfo, true, true)

            val builder = GLESTexture.Builder(
                GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height
            )
            val texture = builder.load(bitmap)
            mNonMipmap!!.setTexture(texture)
        }

        run {
            val camera = setupCamera(0, 0, width, height / 2)

            mMipmap!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils
                .createPlane(
                    mShader,
                    mScreenRatio * 2f, mScreenRatio * 2f,
                    false, true, false, false
                )
            mMipmap!!.setVertexInfo(vertexInfo, true, true)

            val builder = GLESTexture.Builder(
                GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height
            )
            val texture = builder.load(bitmap)
            mMipmap!!.setTexture(texture)

            if (mVersion == Version.GLES_20) {
                GLES20.glBindTexture(
                    GLES20.GL_TEXTURE_2D,
                    texture.getTextureID()
                )
                val bitmapInfo = GLESBitmapInfo(bitmap)
                GLESUtils.generateMipamp(bitmapInfo)
            } else {
                GLES30.glBindTexture(
                    GLES30.GL_TEXTURE_2D,
                    texture.getTextureID()
                )
                GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
                GLES30.glTexParameterf(
                    GLES30.GL_TEXTURE_2D,
                    GLES30.GL_TEXTURE_MIN_FILTER,
                    GLES30.GL_LINEAR_MIPMAP_LINEAR.toFloat()
                )

            }
        }
    }

    private fun setupCamera(x: Int, y: Int, width: Int, height: Int): GLESCamera {
        val camera = GLESCamera()

        val fovy = 150f
        val eyeZ = 1f / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.1f, 400f)

        camera.setViewport(GLESRect(x, y, width, height))

        return camera
    }

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        mNonMipmap!!.setShader(mShader)
        mMipmap!!.setShader(mShader)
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

    fun touchDown(x: Float, y: Float) {
        mView.requestRender()
    }

    fun touchUp(x: Float, y: Float) {
        mView.requestRender()
    }

    fun touchMove(x: Float, y: Float) {
        mView.requestRender()
    }

    fun touchCancel(x: Float, y: Float) {
    }

    companion object {
        private const val CLASS = "MipmapRenderer"
        private const val TAG = MipmapConfig.TAG + "_" + CLASS
        private const val DEBUG = MipmapConfig.DEBUG
    }
}
