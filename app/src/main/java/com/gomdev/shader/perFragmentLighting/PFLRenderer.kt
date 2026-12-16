package com.gomdev.shader.perFragmentLighting

import android.content.Context
import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log

import com.gomdev.gles.GLESAnimator
import com.gomdev.gles.GLESAnimatorCallback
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
import com.gomdev.gles.GLESVector3
import com.gomdev.gles.GLESVector4
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

class PFLRenderer : SampleRenderer {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager

    private var mCubeObject: GLESObject? = null
    private var mLightObject: GLESObject? = null
    private lateinit var mShader: GLESShader
    private val mVersion: Version

    private var mIsTouchDown = false

    private var mDownX = 0f
    private var mDownY = 0f

    private var mMoveX = 0f
    private var mMoveY = 0f

    private var mScreenRatio = 0f

    private var mNormalMatrixHandle = -1
    private var mLightPosHandle = -1
    private var mLightStateHandle = -1

    private val mCubeLight = GLESVector4()
    private var mRadius = 0f

    private val mLightLight = GLESVector4(0f, 0f, 0f, 1f)

    constructor(context: Context) : super(context) {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(true)
        state.setDepthFunc(GLES20.GL_LEQUAL)

        run {
            mCubeObject = mSM.createObject("Cube")
            mCubeObject!!.setGLState(state)
            mCubeObject!!.setListener(mCubeObjectListener)

            root.addChild(mCubeObject)
        }

        run {
            mLightObject = mSM.createObject("Light")
            mLightObject!!.setGLState(state)
            mLightObject!!.setListener(mLightObjectListener)

            root.addChild(mLightObject)
        }

        mAnimator.setDuration(0, 10000)
        mAnimator.setRepeat(true)
    }

    fun destroy() {
        mCubeObject = null
        mLightObject = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        if (mAnimator.doAnimation()) {
            mView.requestRender()
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mScreenRatio = width.toFloat() / height
        mRadius = mScreenRatio

        mRenderer.reset()

        val camera = setupCamera(width, height)

        run {
            mCubeObject!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createCube(mShader,
                    mScreenRatio * 0.5f, true, false, true)
            mCubeObject!!.setVertexInfo(vertexInfo, true, true)
        }

        run {
            mLightObject!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createSphere(mShader,
                    0.1f, 10, 10,
                    false, true, true)
            mLightObject!!.setVertexInfo(vertexInfo, true, false)
        }

        mAnimator.start(0f, (Math.PI * 2f).toFloat())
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

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        mShader.useProgram()

        mCubeObject!!.setShader(mShader)
        mLightObject!!.setShader(mShader)

        val program = mShader.getProgram()
        mNormalMatrixHandle = GLES20.glGetUniformLocation(program,
                "uNormalMatrix")
        mLightPosHandle = GLES20.glGetUniformLocation(program,
                "uLightPos")
        mLightStateHandle = GLES20.glGetUniformLocation(program, "uLightState")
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

    private val mAnimator = GLESAnimator(
            object : GLESAnimatorCallback {

                override fun onFinished() {

                }

                override fun onCancel() {

                }

                override fun onAnimation(vector: GLESVector3) {
                    val x = (Math.cos(vector.getX().toDouble()) * mRadius).toFloat()
                    val y = (Math.sin(vector.getX().toDouble()) * mRadius).toFloat()
                    val z = 0f
                    mCubeLight.set(x, y, z, 0.0f)
                }
            })

    private val mCubeObjectListener: GLESObjectListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setRotate(mMoveX * 0.2f, 0f, 1f, 0f)
            transform.rotate(mMoveY * 0.2f, 1f, 0f, 0f)

        }

        override fun apply(`object`: GLESObject) {
            val shader = `object`.getShader()
            val transform = `object`.getTransform()

            val camera = `object`.getCamera()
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

            shader.useProgram()

            GLES20.glUniformMatrix3fv(mNormalMatrixHandle, 1, false,
                    normalMatrix, 0)

            GLES20.glUniform4f(mLightPosHandle,
                    mCubeLight.getX(),
                    mCubeLight.getY(),
                    mCubeLight.getZ(),
                    mCubeLight.getW())

            val lightState = intArrayOf(
                    1,
                    0,
                    0,
                    0,
                    0,
                    0,
                    0,
                    0
            )
            GLES20.glUniform1iv(mLightStateHandle, 8, lightState, 0)

        }
    }

    internal val mLightObjectListener: GLESObjectListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setTranslate(mCubeLight.getX(), mCubeLight.getY(), mCubeLight.getZ())

        }

        override fun apply(`object`: GLESObject) {
            val shader = `object`.getShader()
            val transform = `object`.getTransform()
            val camera = `object`.getCamera()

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

            shader.useProgram()

            GLES20.glUniformMatrix3fv(mNormalMatrixHandle, 1, false,
                    normalMatrix, 0)

            GLES20.glUniform4f(mLightPosHandle,
                    mLightLight.getX(),
                    mLightLight.getY(),
                    mLightLight.getZ(),
                    mLightLight.getW())

            val lightState = intArrayOf(
                    1,
                    0,
                    0,
                    0,
                    0,
                    0,
                    0,
                    0
            )
            GLES20.glUniform1iv(mLightStateHandle, 8, lightState, 0)
        }
    }

    companion object {
        private const val CLASS = "PVLRenderer"
        private const val TAG = PFLConfig.TAG + "_" + CLASS
        private const val DEBUG = PFLConfig.DEBUG
    }
}
