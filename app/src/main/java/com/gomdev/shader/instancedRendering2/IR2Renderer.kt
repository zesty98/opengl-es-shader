package com.gomdev.shader.instancedRendering2

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLES30
import android.opengl.Matrix
import android.util.Log

import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESMeshUtils
import com.gomdev.gles.GLESNode
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESObjectListener
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTransform
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVector4
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.gles.GLESVertexInfo.RenderType
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.nio.FloatBuffer
import java.util.Random

class IR2Renderer(context: Context) : SampleRenderer(context) {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private var mObject: GLESObject? = null
    private lateinit var mShader: GLESShader

    private val mVersion: Version

    private var mIsTouchDown = false

    private var mDownX = 0f
    private var mDownY = 0f

    private var mMoveX = 0f
    private var mMoveY = 0f

    private var mScreenRatio = 0f

    private val mTranslateDatas = FloatArray(NUM_OF_ELEMENT * NUM_OF_INSTANCE)
    private val mColorDatas = FloatArray(NUM_OF_ELEMENT * NUM_OF_INSTANCE)
    private lateinit var mTranslateBuffer: FloatBuffer
    private lateinit var mColorBuffer: FloatBuffer
    private var mUniformBufferOffsetAlignment = 1

    private val mRandom = Random()

    private var mNormalMatrixHandle = -1
    private var mColorHandle = -1

    private val mLightPos = GLESVector4(1f, 1f, 1f, 0f)

    internal val mObjListener: GLESObjectListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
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

            GLES20.glUniformMatrix3fv(
                mNormalMatrixHandle, 1, false,
                normalMatrix, 0
            )
        }
    }

    init {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root: GLESNode = mSM.createRootNode("Root")

        mObject = mSM.createObject("Cube")

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(true)
        state.setDepthFunc(GLES20.GL_LEQUAL)
        mObject!!.setGLState(state)

        mObject!!.setListener(mObjListener)

        root.addChild(mObject)
    }

    fun destroy() {
        mObject = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (mVersion == Version.GLES_30) {
            val transform: GLESTransform = mObject!!.getTransform()
            transform.setIdentity()
            transform.setRotate(mMoveX * 0.2f, 0f, 1f, 0f)
            transform.rotate(mMoveY * 0.2f, 1f, 0f, 0f)

            mRenderer.updateScene(mSM)
            mRenderer.drawScene(mSM)
        } else {
            for (i in 0 until NUM_OF_INSTANCE) {
                val transform: GLESTransform = mObject!!.getTransform()
                transform.setIdentity()
                transform.setTranslate(
                    mTranslateDatas[i * NUM_OF_ELEMENT + 0],
                    mTranslateDatas[i * NUM_OF_ELEMENT + 1],
                    mTranslateDatas[i * NUM_OF_ELEMENT + 2]
                )
                transform.setRotate(mMoveX * 0.2f, 0f, 1f, 0f)
                transform.rotate(mMoveY * 0.2f, 1f, 0f, 0f)

                GLES20.glUniform4f(
                    mColorHandle,
                    mColorDatas[i * NUM_OF_ELEMENT + 0],
                    mColorDatas[i * NUM_OF_ELEMENT + 1],
                    mColorDatas[i * NUM_OF_ELEMENT + 2],
                    mColorDatas[i * NUM_OF_ELEMENT + 3]
                )

                mRenderer.updateScene(mSM)
                mRenderer.drawScene(mSM)
            }
        }
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mScreenRatio = width.toFloat() / height

        mRenderer.reset()

        val camera = setupCamera(width, height)

        mObject!!.setCamera(camera)

        makeInstanceDataBuffer()

        if (mVersion == Version.GLES_20) {
            val vertexInfo = GLESMeshUtils.createCube(
                mShader,
                0.1f, true, false, false
            )
            mObject!!.setVertexInfo(vertexInfo, true, true)
        } else {
            updateInstanceUniform()

            val vertexInfo = GLESMeshUtils.createCube(
                mShader,
                0.1f, true, false, false
            )
            mObject!!.setVertexInfo(vertexInfo, true, true)

            vertexInfo.setRenderType(RenderType.DRAW_ELEMENTS_INSTANCED)
            vertexInfo.setNumOfInstance(NUM_OF_INSTANCE)
        }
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

    private fun makeInstanceDataBuffer() {
        for (i in 0 until NUM_OF_INSTANCE) {
            mTranslateDatas[i * NUM_OF_ELEMENT + 0] = (mRandom.nextFloat() - 0.5f) * mScreenRatio * 2f
            mTranslateDatas[i * NUM_OF_ELEMENT + 1] = (mRandom.nextFloat() - 0.5f) * 2f
            mTranslateDatas[i * NUM_OF_ELEMENT + 2] = (mRandom.nextFloat() - 0.5f)
            mTranslateDatas[i * NUM_OF_ELEMENT + 3] = 0f
        }

        mTranslateBuffer = GLESUtils.makeFloatBuffer(mTranslateDatas)

        for (i in 0 until NUM_OF_INSTANCE) {
            mColorDatas[i * NUM_OF_ELEMENT + 0] = mRandom.nextFloat()
            mColorDatas[i * NUM_OF_ELEMENT + 1] = mRandom.nextFloat()
            mColorDatas[i * NUM_OF_ELEMENT + 2] = mRandom.nextFloat()
            mColorDatas[i * NUM_OF_ELEMENT + 3] = 1f
        }

        mColorBuffer = GLESUtils.makeFloatBuffer(mColorDatas)
    }

    private fun updateInstanceUniform() {
        if (mVersion == Version.GLES_30) {
            // buffer object
            var uBufferID1 = -1
            var uBufferID2 = -1
            val uniformBufIDs = IntArray(2)
            GLES30.glGenBuffers(2, uniformBufIDs, 0)
            uBufferID1 = uniformBufIDs[0]
            uBufferID2 = uniformBufIDs[1]

            GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, uBufferID1)
            GLES30.glBufferData(
                GLES30.GL_UNIFORM_BUFFER,
                mTranslateBuffer.capacity() * 4,
                mTranslateBuffer,
                GLES30.GL_DYNAMIC_DRAW
            )

            GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, uBufferID2)
            GLES30.glBufferData(
                GLES30.GL_UNIFORM_BUFFER,
                mColorBuffer.capacity() * 4,
                mColorBuffer,
                GLES30.GL_DYNAMIC_DRAW
            )

            val program = mShader.getProgram()

            // translate
            GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, uBufferID1)

            val bindingPoint1 = 1
            var location = GLES30.glGetUniformBlockIndex(
                program,
                "uTranslateBlock"
            )
            GLES30.glUniformBlockBinding(program, location, bindingPoint1)

            val blockSizes = IntArray(1)
            GLES30.glGetActiveUniformBlockiv(
                program, location,
                GLES30.GL_UNIFORM_BLOCK_DATA_SIZE, blockSizes, 0
            )
            var blockSize = blockSizes[0]

            GLES30.glBindBufferRange(
                GLES30.GL_UNIFORM_BUFFER, bindingPoint1,
                uBufferID1, 0, blockSize
            )

            // color
            GLES30.glBindBuffer(GLES30.GL_UNIFORM_BUFFER, uBufferID2)

            val bindingPoint2 = 2
            location = GLES30.glGetUniformBlockIndex(program, "uColorBlock")
            GLES30.glUniformBlockBinding(program, location, bindingPoint2)

            GLES30.glGetActiveUniformBlockiv(
                program, location,
                GLES30.GL_UNIFORM_BLOCK_DATA_SIZE, blockSizes, 0
            )
            blockSize = blockSizes[0]

            GLES30.glBindBufferRange(
                GLES30.GL_UNIFORM_BUFFER, bindingPoint2,
                uBufferID2, 0, blockSize
            )

            val sizes = LongArray(1)
            GLES30.glGetInteger64v(GLES30.GL_MAX_UNIFORM_BLOCK_SIZE, sizes, 0)
            if (DEBUG) {
                Log.d(TAG, "updateTransUniform() max uniform block size=" + sizes[0])
            }
        }
    }

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        mObject!!.setShader(mShader)

        val program = mShader.getProgram()
        mNormalMatrixHandle = GLES20.glGetUniformLocation(
            program,
            "uNormalMatrix"
        )
        var location = GLES20.glGetUniformLocation(program, "uLightPos")
        GLES20.glUniform4f(
            location,
            mLightPos.getX(),
            mLightPos.getY(),
            mLightPos.getZ(),
            mLightPos.getW()
        )

        location = GLES20.glGetUniformLocation(program, "uLightState")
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
        GLES20.glUniform1iv(location, 8, lightState, 0)

        if (mVersion == Version.GLES_20) {
            mColorHandle = GLES20.glGetUniformLocation(program, "uColor")
        }

        if (DEBUG) {
            val res = IntArray(1)
            GLES30.glGetIntegerv(
                GLES30.GL_UNIFORM_BUFFER_OFFSET_ALIGNMENT,
                res, 0
            )
            mUniformBufferOffsetAlignment = res[0]
            Log.d(TAG, "mUniformBufferOffsetAlignment=" + mUniformBufferOffsetAlignment)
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
        }

        return true
    }

    fun touchDown(x: Float, y: Float) {
        if (DEBUG) {
            Log.d(TAG, "touchDown() x=" + x + " y=" + y)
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
        private const val CLASS = "IR2Renderer"
        private const val TAG = IR2Config.TAG + "_" + CLASS
        private const val DEBUG = IR2Config.DEBUG

        private const val NUM_OF_INSTANCE = 1000
        private const val NUM_OF_ELEMENT = 4
    }
}
