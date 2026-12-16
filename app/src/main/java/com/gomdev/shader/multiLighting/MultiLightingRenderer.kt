package com.gomdev.shader.multiLighting

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLES30
import android.opengl.Matrix

import com.gomdev.gles.GLESAnimator
import com.gomdev.gles.GLESAnimatorCallback
import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESMeshUtils
import com.gomdev.gles.GLESNode
import com.gomdev.gles.GLESNodeListener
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

class MultiLightingRenderer : SampleRenderer {

    private val mVersion: Version

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private lateinit var mShader: GLESShader

    private var mCube: GLESObject? = null
    private var mLight1: GLESObject? = null
    private var mLight2: GLESObject? = null
    private lateinit var mNode: GLESNode

    private var mIsTouchDown = false

    private var mDownX = 0f
    private var mDownY = 0f

    private var mMoveX = 0f
    private var mMoveY = 0f

    private var mScreenRatio = 0f

    private var mNormalMatrixHandle = -1

    private var mLightPosHandle = -1
    private var mLightStateHandle = -1
    private var mLightPos1Handle = -1
    private var mLightPos2Handle = -1

    private var mLight1Radius = 0f
    private var mLight2Radius = 0f

    private val mLight1Pos = GLESVector4()
    private val mLight2Pos = GLESVector4()

    private var mDegree = 0f

    // 생성자 본문이 아래쪽에 선언된 mAnimator·리스너 필드를 쓴다.
    // Java 처럼 필드 초기화가 모두 끝난 뒤 본문이 실행되도록 보조 생성자로 둔다.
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
            mCube = mSM.createObject("Cube")
            mCube!!.setGLState(state)
            mCube!!.setListener(mCubeListener)

            root.addChild(mCube)
        }

        run {
            mNode = mSM.createNode("Node")
            mNode.setListener(mNodeListener)

            root.addChild(mNode)

            run {
                mLight1 = mSM.createObject("Light")
                mLight1!!.setGLState(state)
                mLight1!!.setListener(mLightListener)

                mNode.addChild(mLight1)
            }

            run {
                mLight2 = mSM.createObject("Light2")
                mLight2!!.setGLState(state)
                mLight2!!.setListener(mLight2Listener)

                mNode.addChild(mLight2)
            }
        }

        mAnimator.setDuration(0, 10000)
        mAnimator.setRepeat(true)
    }

    fun destroy() {
        mCube = null
        mLight1 = null
        mLight2 = null
    }

    override fun onDrawFrame() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        super.updateFPS()

        if (mAnimator.doAnimation()) {
            mView.requestRender()
        }

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mScreenRatio = width.toFloat() / height
        mLight1Radius = mScreenRatio
        mLight2Radius = mScreenRatio * 0.3f

        mRenderer.reset()

        val camera = setupCamera(width, height)

        run {
            mCube!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createCube(mShader,
                    mScreenRatio * 0.5f, true, false, true)
            mCube!!.setVertexInfo(vertexInfo, true, true)
        }

        run {
            mLight1!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createSphere(mShader,
                    0.1f, 10, 10,
                    false, true, true,
                    1f, 0f, 0f, 1f)
            mLight1!!.setVertexInfo(vertexInfo, true, false)
        }

        run {
            mLight2!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createSphere(mShader,
                    0.04f, 10, 10,
                    false, true, true,
                    0f, 1f, 0f, 1f)
            mLight2!!.setVertexInfo(vertexInfo, true, false)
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

        mCube!!.setShader(mShader)
        mLight1!!.setShader(mShader)
        mLight2!!.setShader(mShader)

        val program = mShader.getProgram()
        mNormalMatrixHandle = GLES20.glGetUniformLocation(program,
                "uNormalMatrix")

        mLightStateHandle = GLES20.glGetUniformLocation(program, "uLightState")
        if (mVersion == Version.GLES_20) {
            mLightPosHandle = GLES20.glGetUniformLocation(program, "uLightPos")

        } else {
            mLightPos1Handle = GLES20.glGetUniformLocation(program,
                    "uLightPos")
            mLightPos2Handle = GLES20.glGetUniformLocation(program,
                    "uLight2Pos")
        }
    }

    override fun createShader(): Boolean {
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
                    mDegree = Math.toDegrees(vector.getX().toDouble()).toFloat()

                    var x = Math.cos(vector.getX().toDouble()).toFloat() * mLight1Radius
                    var y = Math.sin(vector.getX().toDouble()).toFloat() * mLight1Radius
                    var z = 0f
                    var w = 1f

                    mLight1Pos.set(x, y, z, w)

                    x = Math.cos((vector.getX() * 2f).toDouble()).toFloat() * mLight2Radius + x
                    y = Math.sin((vector.getX() * 2f).toDouble()).toFloat() * mLight2Radius + y
                    z = 0f
                    w = 1f

                    mLight2Pos.set(x, y, z, w)
                }
            })

    private val mCubeListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setRotate(mMoveX * 0.2f, 0f, 1f, 0f)
            transform.rotate(mMoveY * 0.2f, 1f, 0f, 0f)

        }

        override fun apply(`object`: GLESObject) {
            val shader = `object`.getShader()
            val transform = `object`.getWorldTransform()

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

            if (mVersion == Version.GLES_20) {
                val lightPos = floatArrayOf(
                        mLight1Pos.getX(),
                        mLight1Pos.getY(),
                        mLight1Pos.getZ(),
                        mLight1Pos.getW(),
                        mLight2Pos.getX(),
                        mLight2Pos.getY(),
                        mLight2Pos.getZ(),
                        mLight2Pos.getW(),
                )
                GLES20.glUniform4fv(mLightPosHandle, 2, lightPos, 0)

                val lightState = intArrayOf(
                        1,
                        1,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0
                )
                GLES20.glUniform1iv(mLightStateHandle, 8, lightState, 0)
            } else {
                GLES30.glUniform4f(mLightPos1Handle, mLight1Pos.getX(),
                        mLight1Pos.getY(), mLight1Pos.getZ(), mLight1Pos.getW())
                GLES30.glUniform4f(mLightPos2Handle, mLight2Pos.getX(),
                        mLight2Pos.getY(), mLight2Pos.getZ(), mLight2Pos.getW())

                val lightState = intArrayOf(
                        1,
                        1
                )
                GLES30.glUniform1iv(mLightStateHandle, 2, lightState, 0)

            }
        }
    }

    internal val mLightListener: GLESObjectListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
        }

        override fun apply(`object`: GLESObject) {
            val shader = `object`.getShader()
            val transform = `object`.getWorldTransform()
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

            if (mVersion == Version.GLES_20) {
                val lightPos = floatArrayOf(
                        mLight1Pos.getX(),
                        mLight1Pos.getY(),
                        mLight1Pos.getZ(),
                        mLight1Pos.getW(),
                        mLight2Pos.getX(),
                        mLight2Pos.getY(),
                        mLight2Pos.getZ(),
                        mLight2Pos.getW(),
                )
                GLES20.glUniform4fv(mLightPosHandle, 2, lightPos, 0)

                val lightState = intArrayOf(
                        0,
                        1,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0
                )
                GLES20.glUniform1iv(mLightStateHandle, 8, lightState, 0)
            } else {
                // GLES30.glUniform4f(mLightPos1Handle, mLightPos.getX(),
                // mLightPos.getY(), mLightPos.getZ(), mLightPos.getW());
                GLES30.glUniform4f(mLightPos2Handle, mLight2Pos.getX(),
                        mLight2Pos.getY(), mLight2Pos.getZ(), mLight2Pos.getW())

                val lightState = intArrayOf(
                        0,
                        1
                )
                GLES30.glUniform1iv(mLightStateHandle, 2, lightState, 0)
            }
        }
    }

    internal val mLight2Listener: GLESObjectListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setPreTranslate(mLight2Radius, 0f, 0f)
            transform.setRotate(mDegree, 0f, 0f, 1f)

        }

        override fun apply(`object`: GLESObject) {
            val shader = `object`.getShader()
            val transform = `object`.getWorldTransform()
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

            if (mVersion == Version.GLES_20) {
                val lightPos = floatArrayOf(
                        mLight1Pos.getX(),
                        mLight1Pos.getY(),
                        mLight1Pos.getZ(),
                        mLight1Pos.getW(),
                        mLight2Pos.getX(),
                        mLight2Pos.getY(),
                        mLight2Pos.getZ(),
                        mLight2Pos.getW()
                )
                GLES20.glUniform4fv(mLightPosHandle, 2, lightPos, 0)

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
            } else {
                GLES30.glUniform4f(mLightPos1Handle, mLight1Pos.getX(),
                        mLight1Pos.getY(), mLight1Pos.getZ(), mLight1Pos.getW())
                // GLES30.glUniform4f(mLightPos2Handle, mLight2Pos.getX(),
                // mLight2Pos.getY(), mLight2Pos.getZ(), mLight2Pos.getW());

                val lightState = intArrayOf(
                        1,
                        0
                )
                GLES30.glUniform1iv(mLightStateHandle, 2, lightState, 0)
            }
        }
    }

    private val mNodeListener = object : GLESNodeListener {

        override fun update(node: GLESNode) {
            val transform = node.getTransform()

            transform.setIdentity()
            transform.setRotate(mDegree, 0f, 0f, 1f)
            transform.setPreTranslate(mLight1Radius, 0f, 0f)
        }
    }

    companion object {
        internal const val CLASS = "PVLRenderer"
        internal const val TAG = MultiLightingConfig.TAG + "_" + CLASS
        internal const val DEBUG = MultiLightingConfig.DEBUG
    }
}
