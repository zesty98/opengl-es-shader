package com.gomdev.shader.cubemapAdv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log

import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESMeshUtils
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

class CubemapAdvRenderer(context: Context) : SampleRenderer(context) {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager

    private var mObject: GLESObject? = null
    private lateinit var mShader: GLESShader

    private var mNormalMatrixHandle = -1

    private val mVersion: Version

    private var mIsTouchDown = false

    private var mDownX = 0f
    private var mDownY = 0f

    private var mMoveX = 0f
    private var mMoveY = 0f

    private var mScreenRatio = 0f

    private val mResIDs = intArrayOf(
        R.drawable.x_pos,
        R.drawable.x_neg,
        R.drawable.y_pos,
        R.drawable.y_neg,
        R.drawable.z_pos,
        R.drawable.z_neg
    )

    init {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        mObject = mSM.createObject("TextureObject")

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

        update()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    private fun update() {
        val transform = mObject!!.getTransform()

        transform.setIdentity()

        transform.setRotate(mMoveX * 0.2f, 0f, 1f, 0f)
        transform.rotate(mMoveY * 0.2f, 1f, 0f, 0f)

        val camera = mObject!!.getCamera()

        val vMatrix = camera.getViewMatrix()
        val mMatrix = transform.getMatrix()

        val vmMatrix = FloatArray(16)
        Matrix.multiplyMM(vmMatrix, 0, vMatrix, 0, mMatrix, 0)
        val normalMatrix = FloatArray(9)

        for (i in 0 until 3) {
            normalMatrix[i * 3 + 0] = vmMatrix[i * 4 + 0]
            normalMatrix[i * 3 + 1] = vmMatrix[i * 4 + 1]
            normalMatrix[i * 3 + 2] = vmMatrix[i * 4 + 2]
        }

        GLES20.glUniformMatrix3fv(
            mNormalMatrixHandle, 1, false,
            normalMatrix, 0
        )
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mRenderer.reset()

        mScreenRatio = width.toFloat() / height

        val camera = setupCamera(width, height)

        mObject!!.setCamera(camera)

        val size = mScreenRatio
        val vertexInfo = GLESMeshUtils.createPlane(
            mShader,
            size, size, true, false, false, false
        )

        mObject!!.setVertexInfo(vertexInfo, true, true)

        val bitmaps = arrayOfNulls<Bitmap>(mResIDs.size)
        for (i in mResIDs.indices) {
            bitmaps[i] = BitmapFactory.decodeResource(
                mContext.resources,
                mResIDs[i]
            )
        }
        val imgWidth = bitmaps[0]!!.width
        val imgHeight = bitmaps[0]!!.height
        val builder = GLESTexture.Builder(
            GLES20.GL_TEXTURE_CUBE_MAP, imgWidth, imgHeight
        )
        val texture = builder.load(bitmaps)
        mObject!!.setTexture(texture)
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        val camera = GLESCamera()

        val fovy = 60f
        val eyeZ = 1f / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, 1f, 400f)

        camera.setViewport(GLESRect(0, 0, width, height))

        val location = GLES20.glGetUniformLocation(
            mShader.getProgram(),
            "uEyePos"
        )
        GLES20.glUniform4f(location, 0f, 0f, eyeZ, 1f)

        return camera
    }

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        mObject!!.setShader(mShader)

        mNormalMatrixHandle = GLES20.glGetUniformLocation(
            mShader.getProgram(),
            "uNormalMatrix"
        )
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

            attribName = GLESShaderConstant.ATTRIB_NORMAL
            mShader.setNormalAttribIndex(attribName)
        }

        return true
    }

    fun touchDown(x: Float, y: Float) {
        if (DEBUG) {
            Log.d(TAG, "touchDown() x=$x y=$y")
        }

        mIsTouchDown = true

        mDownX = x
        mDownY = y

        mView.requestRender()
    }

    fun touchUp(x: Float, y: Float) {
        if (!mIsTouchDown) {
            return
        }

        mView.requestRender()

        mIsTouchDown = false
    }

    fun touchMove(x: Float, y: Float) {
        if (!mIsTouchDown) {
            return
        }

        mMoveX = x - mDownX
        mMoveY = y - mDownY

        mView.requestRender()
    }

    fun touchCancel(x: Float, y: Float) {
    }

    companion object {
        private const val CLASS = "CubemapAdvRenderer"
        private const val TAG = CubemapAdvConfig.TAG + "_" + CLASS
        private const val DEBUG = CubemapAdvConfig.DEBUG
    }
}
