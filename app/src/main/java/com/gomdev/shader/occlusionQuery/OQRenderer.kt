package com.gomdev.shader.occlusionQuery

import android.content.Context
import android.graphics.Bitmap.Config
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLES30
import android.opengl.Matrix
import android.util.Log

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
import com.gomdev.gles.GLESVector4
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.util.Random

class OQRenderer : SampleRenderer {

    private val mVersion: Version

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager

    private var mObject: GLESObject? = null
    private lateinit var mShader: GLESShader

    private var mIsTouchDown = false

    private var mDownX = 0f
    private var mDownY = 0f

    private var mMoveX = 0f
    private var mMoveY = 0f

    private var mScreenRatio = 0f

    private val mTrans = FloatArray(NUM_OF_ELEMENT * NUM_OF_INSTANCE)
    private val mScales = FloatArray(NUM_OF_INSTANCE)
    private val mRandom = Random()

    private val mQueryID = IntArray(NUM_OF_INSTANCE)
    private val mNumOfPass = IntArray(NUM_OF_INSTANCE)

    private var mNumOfFrames = 0
    private var mIsVisibilityChecked = false

    private var mNormalMatrixHandle = -1

    private val mLightPos = GLESVector4(1f, 1f, 1f, 0f)

    constructor(context: Context) : super(context) {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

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
            if (MAX_NUM_OF_FRAMES > mNumOfFrames) {
                mNumOfFrames++
                GLES30.glGenQueries(NUM_OF_INSTANCE, mQueryID, 0)

                for (i in 0 until NUM_OF_INSTANCE) {
                    GLES30.glBeginQuery(GLES30.GL_ANY_SAMPLES_PASSED,
                            mQueryID[i])

                    drawObjects(i)

                    GLES30.glEndQuery(GLES30.GL_ANY_SAMPLES_PASSED)
                }
            } else {
                for (i in 0 until NUM_OF_INSTANCE) {
                    if (!mIsVisibilityChecked) {
                        GLES30.glGetQueryObjectuiv(mQueryID[i],
                                GLES30.GL_QUERY_RESULT, mNumOfPass, i)

                        if (mNumOfPass[i] == 0) {
                            if (DEBUG) {
                                Log.d(TAG, "\t i=$i skipped")
                            }
                        }
                    }

                    if (mNumOfPass[i] > 0) {
                        drawObjects(i)
                    }
                }

                mIsVisibilityChecked = true
            }
        } else {
            for (i in 0 until NUM_OF_INSTANCE) {
                drawObjects(i)
            }
        }
    }

    private fun drawObjects(index: Int) {
        val transform = mObject!!.getTransform()
        transform.setIdentity()
        transform.setTranslate(
                mTrans[index * NUM_OF_ELEMENT + 0],
                mTrans[index * NUM_OF_ELEMENT + 1],
                mTrans[index * NUM_OF_ELEMENT + 2])

        transform.setRotate(mMoveX * 0.2f, 0f, 1f, 0f)
        transform.rotate(mMoveY * 0.2f, 1f, 0f, 0f)

        transform.setScale(mScales[index])

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mScreenRatio = width.toFloat() / height

        mRenderer.reset()

        val camera = setupCamera(width, height)

        mObject!!.setCamera(camera)

        makeTransformInfo()

        val vertexInfo = GLESMeshUtils.createCube(mShader,
                0.1f, true, true, false)
        mObject!!.setVertexInfo(vertexInfo, true, true)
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

    private fun makeTransformInfo() {
        for (i in 0 until NUM_OF_INSTANCE) {
            mTrans[i * NUM_OF_ELEMENT + 0] = (mRandom.nextFloat() - 0.5f) *
                    mScreenRatio * 2f
            mTrans[i * NUM_OF_ELEMENT + 1] = (mRandom.nextFloat() - 0.5f) * 2f
            mTrans[i * NUM_OF_ELEMENT + 2] = (mRandom.nextFloat() - 0.5f) * 4f

            mScales[i] = 1f // (mRandom.nextFloat() + 0.1f) * 6f;
        }
    }

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        mObject!!.setShader(mShader)

        val bitmap = GLESUtils.makeBitmap(512, 512, Config.ARGB_8888,
                Color.GREEN)
        val builder = GLESTexture.Builder(
                GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height)
        val texture = builder.load(bitmap)
        mObject!!.setTexture(texture)

        mIsVisibilityChecked = false
        mNumOfFrames = 0

        val program = mShader.getProgram()
        mNormalMatrixHandle = GLES20.glGetUniformLocation(program,
                "uNormalMatrix")

        val location = GLES20.glGetUniformLocation(program,
                "uLightPos")
        GLES20.glUniform4f(location,
                mLightPos.getX(),
                mLightPos.getY(),
                mLightPos.getZ(),
                mLightPos.getW())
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

            GLES20.glUniformMatrix3fv(mNormalMatrixHandle, 1, false,
                    normalMatrix, 0)
        }
    }

    companion object {
        private const val CLASS = "OQRenderer"
        private const val TAG = OQConfig.TAG + "_" + CLASS
        private const val DEBUG = OQConfig.DEBUG

        private const val NUM_OF_INSTANCE = 1000
        private const val NUM_OF_ELEMENT = 3
        private const val MAX_NUM_OF_FRAMES = 5
    }
}
