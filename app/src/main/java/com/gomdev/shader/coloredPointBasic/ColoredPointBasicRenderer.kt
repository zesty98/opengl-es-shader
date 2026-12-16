package com.gomdev.shader.coloredPointBasic

import android.content.Context
import android.opengl.GLES20
import android.util.Log

import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.gles.GLESVertexInfo.PrimitiveMode
import com.gomdev.gles.GLESVertexInfo.RenderType
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.util.Random

class ColoredPointBasicRenderer(context: Context) : SampleRenderer(context) {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private var mObject: GLESObject? = null
    private lateinit var mShader: GLESShader
    private val mVersion: Version
    private val mRandom = Random()

    private var mIsTouchDown = false

    private var mDownX = 0f
    private var mDownY = 0f

    private var mMoveX = 0f
    private var mMoveY = 0f

    private var mScreenRatio = 0f

    init {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        mObject = mSM.createObject("BasicObject")

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(true)
        state.setDepthFunc(GLES20.GL_LEQUAL)
        state.setBlendState(true)
        state.setBlendFuncSeperate(
            GLES20.GL_SRC_ALPHA,
            GLES20.GL_ONE_MINUS_SRC_ALPHA, GLES20.GL_ONE,
            GLES20.GL_ONE_MINUS_SRC_ALPHA
        )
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
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mRenderer.reset()

        mScreenRatio = width.toFloat() / height

        val camera = setupCamera(width, height)

        mObject!!.setCamera(camera)

        val vertexInfo = createParticles(width.toFloat(), height.toFloat())
        mObject!!.setVertexInfo(vertexInfo, false, false)

        val pointSize = GLESUtils.getPixelFromDpi(mContext, 10f).toFloat()
        val location = GLES20.glGetUniformLocation(
            mShader.getProgram(),
            "uPointSize"
        )
        GLES20.glUniform1f(location, pointSize)
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        val camera = GLESCamera()

        val fovy = 30f
        val eyeZ = 1f / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, 1f, 400f)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }

    private fun createParticles(width: Float, height: Float): GLESVertexInfo {
        val vertexInfo = GLESVertexInfo()

        val position = FloatArray(NUM_OF_PARTICLES * NUM_ELEMENT_OF_POSITION)
        val color = FloatArray(NUM_OF_PARTICLES * NUM_ELEMENT_OF_COLOR)

        var posX = 0f
        var posY = 0f
        var posZ = 0f

        var r = 0f
        var g = 0f
        var b = 0f

        for (i in 0 until NUM_OF_PARTICLES) {
            posX = (mRandom.nextFloat() * 2f - 1f) * mScreenRatio
            posY = mRandom.nextFloat() * 2f - 1f
            posZ = mRandom.nextFloat() * 0.01f

            position[i * NUM_ELEMENT_OF_POSITION + 0] = posX
            position[i * NUM_ELEMENT_OF_POSITION + 1] = posY
            position[i * NUM_ELEMENT_OF_POSITION + 2] = posZ

            r = mRandom.nextFloat()
            g = mRandom.nextFloat()
            b = mRandom.nextFloat()

            color[i * NUM_ELEMENT_OF_COLOR + 0] = r
            color[i * NUM_ELEMENT_OF_COLOR + 1] = g
            color[i * NUM_ELEMENT_OF_COLOR + 2] = b
            color[i * NUM_ELEMENT_OF_COLOR + 3] = 1.0f
        }
        vertexInfo.setBuffer(
            mShader.getPositionAttribIndex(), position,
            NUM_ELEMENT_OF_POSITION
        )

        vertexInfo.setBuffer(
            mShader.getColorAttribIndex(), color,
            NUM_ELEMENT_OF_COLOR
        )

        vertexInfo.setPrimitiveMode(PrimitiveMode.POINTS)
        vertexInfo.setRenderType(RenderType.DRAW_ARRAYS)

        return vertexInfo
    }

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 0.0f)

        mObject!!.setShader(mShader)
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

            attribName = GLESShaderConstant.ATTRIB_COLOR
            mShader.setColorAttribIndex(attribName)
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
        private const val CLASS = "ColoredPointRenderer"
        private const val TAG = ColoredPointBasicConfig.TAG + "_" + CLASS
        private const val DEBUG = ColoredPointBasicConfig.DEBUG

        private const val NUM_OF_PARTICLES = 1500
        private const val NUM_ELEMENT_OF_POSITION = 3
        private const val NUM_ELEMENT_OF_COLOR = 4
    }
}
