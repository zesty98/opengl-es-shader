package com.gomdev.shader.coloredPointAdv

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.util.Log
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Interpolator

import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESParticle
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.gles.GLESVertexInfo.PrimitiveMode
import com.gomdev.gles.GLESVertexInfo.RenderType
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.nio.FloatBuffer
import java.util.Random

class ColoredPointAdvRenderer(context: Context) : SampleRenderer(context) {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private var mObject: GLESObject? = null
    private lateinit var mShader: GLESShader
    private val mVersion: Version
    private lateinit var mVertexInfo: GLESVertexInfo
    private val mRandom = Random()
    private val mInterpolator: Interpolator = AccelerateDecelerateInterpolator()

    private var mIsTouchDown = false

    private var mWidth = 0
    private var mHeight = 0

    private var mDownXInSpace = 0f
    private var mDownYInSpace = 0f


    private var mScreenRatio = 0f

    private var mPointSize = 0f
    private var mPointSizeInSpace = 0f

    private lateinit var mPosBuffer: FloatBuffer

    // animation
    private val mParticles = ArrayList<GLESParticle>()
    private var mPrevTick = 0L

    private var mIsDownAnimation = false
    private var mIsUpAnimation = false
    private var mNormalizedTime = 0f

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
        state.setBlendFuncSeperate(GLES20.GL_SRC_ALPHA,
                GLES20.GL_ONE_MINUS_SRC_ALPHA, GLES20.GL_ONE,
                GLES20.GL_ONE_MINUS_SRC_ALPHA)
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
        if (!mIsDownAnimation && !mIsUpAnimation) {
            return
        }

        val tick = System.currentTimeMillis()

        val normalizedElapsedTime = (tick - mPrevTick).toFloat() *
                INVERSE_DURATION_ANIMATION
        mPrevTick = tick

        if (mIsDownAnimation) {
            mNormalizedTime += normalizedElapsedTime
        } else if (mIsUpAnimation) {
            mNormalizedTime -= normalizedElapsedTime
        }

        if (mNormalizedTime >= 1f) {
            mNormalizedTime = 1f
            mIsDownAnimation = false
        }

        if (mNormalizedTime <= 0f) {
            mNormalizedTime = 0f
            mIsUpAnimation = false
        }

        val normalizedTime =
                mInterpolator.getInterpolation(mNormalizedTime)

        var x = 0f
        var y = 0f

        var particleTime = 0f
        val size = mParticles.size
        for (i in 0 until size) {
            val particle = mParticles[i]
            if (normalizedTime > particle.getNormalizedDuration()) {
                particleTime = particle.getNormalizedDuration()
            } else {
                particleTime = normalizedTime
            }
            x = particle.mX + (mDownXInSpace - particle.mX) * particleTime *
                    particle.getVelocityX()
            mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 0, x)

            y = particle.mY + (mDownYInSpace - particle.mY) * particleTime *
                    particle.getVelocityX()
            mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 1, y)
        }
        mPosBuffer.position(0)
        mVertexInfo.setBuffer(mShader.getPositionAttribIndex(), mPosBuffer)

        mView.requestRender()
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mRenderer.reset()

        mWidth = width
        mHeight = height

        mScreenRatio = width.toFloat() / height

        val camera = setupCamera(width, height)

        mObject!!.setCamera(camera)

        mPointSize = width.toFloat() / NUM_OF_POINT_IN_WIDTH
        mPointSizeInSpace = 2f * mScreenRatio * mPointSize / width

        mVertexInfo = createParticles(width.toFloat(), height.toFloat())
        mObject!!.setVertexInfo(mVertexInfo, false, false)

        val bitmap = BitmapFactory.decodeResource(mContext.resources,
                R.drawable.lockscreen)
        val builder = GLESTexture.Builder(
                GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height)
        val texture = builder.load(bitmap)
        mObject!!.setTexture(texture)

        val location = GLES20.glGetUniformLocation(mShader.getProgram(),
                "uPointSize")
        GLES20.glUniform1f(location, mPointSize)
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

        val temp = NUM_OF_POINT_IN_WIDTH / mScreenRatio
        val numOfPointInHeight = Math.ceil(temp.toDouble()).toInt()
        val numOfPoints = NUM_OF_POINT_IN_WIDTH * numOfPointInHeight
        val position = FloatArray(numOfPoints * NUM_ELEMENT_OF_POSITION)
        val texCoord = FloatArray(numOfPoints * NUM_ELEMENT_OF_TEXCOORD)

        val halfPointSizeInSpace = mPointSizeInSpace * 0.5f

        val startOffsetPosX = -mScreenRatio + halfPointSizeInSpace
        val startOffsetPosY = -1 + halfPointSizeInSpace

        var yPosOffset = 0
        var xPosOffset = 0
        var yTexOffset = 0
        var xTexOffset = 0

        var posX = 0f
        var posY = 0f
        var posZ = 0f

        var velocity = 0f

        var s = 0f
        var t = 0f

        val startOffsetTexCoordX = halfPointSizeInSpace / (mScreenRatio * 2f)
        val startOffsetTexCoordY = 1.0f - halfPointSizeInSpace / 2f

        mParticles.clear()
        for (i in 0 until numOfPointInHeight) {
            yPosOffset = i * NUM_OF_POINT_IN_WIDTH * NUM_ELEMENT_OF_POSITION
            yTexOffset = i * NUM_OF_POINT_IN_WIDTH * NUM_ELEMENT_OF_TEXCOORD
            for (j in 0 until NUM_OF_POINT_IN_WIDTH) {
                xPosOffset = j * NUM_ELEMENT_OF_POSITION
                xTexOffset = j * NUM_ELEMENT_OF_TEXCOORD

                posX = startOffsetPosX + mPointSizeInSpace * j
                posY = startOffsetPosY + mPointSizeInSpace * i
                posZ = mRandom.nextFloat() * 0.01f

                position[yPosOffset + xPosOffset + 0] = posX
                position[yPosOffset + xPosOffset + 1] = posY
                position[yPosOffset + xPosOffset + 2] = posZ

                velocity = mRandom.nextFloat() * 0.5f + 1f

                val particle = GLESParticle(posX, posY, posZ)
                particle.setVelocityX(velocity)

                mParticles.add(particle)

                s = startOffsetTexCoordX +
                        (mPointSizeInSpace * j) / (mScreenRatio * 2f)
                t = startOffsetTexCoordY - mPointSizeInSpace * i / 2f

                texCoord[yTexOffset + xTexOffset + 0] = s
                texCoord[yTexOffset + xTexOffset + 1] = t
            }
        }
        var attribIndex = mShader.getPositionAttribIndex()
        vertexInfo.setBuffer(attribIndex, position, NUM_ELEMENT_OF_POSITION)
        mPosBuffer = vertexInfo.getBuffer(attribIndex) as FloatBuffer

        attribIndex = mShader.getTexCoordAttribIndex()
        vertexInfo.setBuffer(attribIndex, texCoord, NUM_ELEMENT_OF_TEXCOORD)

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

            attribName = GLESShaderConstant.ATTRIB_TEXCOORD
            mShader.setTexCoordAttribIndex(attribName)
        }

        return true
    }

    fun touchDown(x: Float, y: Float) {
        var x = x
        var y = y
        if (DEBUG) {
            Log.d(TAG, "touchDown() x=$x y=$y")
        }

        mIsTouchDown = true

        val surfaceLocation = getSurfaceLocationInWindow()
        x -= surfaceLocation[0]
        y -= surfaceLocation[1]

        mDownXInSpace = (x - mWidth * 0.5f) * mScreenRatio * 2f / mWidth
        mDownYInSpace = (mHeight * 0.5f - y) * 2f / mHeight

        mPrevTick = System.currentTimeMillis()
        mIsDownAnimation = true

        mView.requestRender()
    }

    fun touchUp(x: Float, y: Float) {
        if (!mIsTouchDown) {
            return
        }

        mIsDownAnimation = false
        mIsUpAnimation = true

        mView.requestRender()

        mIsTouchDown = false
    }

    fun touchMove(x: Float, y: Float) {
        if (!mIsTouchDown) {
            return
        }

        mView.requestRender()
    }

    fun touchCancel(x: Float, y: Float) {
    }

    companion object {
        private const val CLASS = "ColoredPointAdbRenderer"
        private const val TAG = ColoredPointAdvConfig.TAG + "_" + CLASS
        private const val DEBUG = ColoredPointAdvConfig.DEBUG

        private const val NUM_OF_POINT_IN_WIDTH = 100
        private const val NUM_ELEMENT_OF_POSITION = 3
        private const val NUM_ELEMENT_OF_TEXCOORD = 2

        private const val DURATION_ANIMATION = 1500
        private const val INVERSE_DURATION_ANIMATION = 1f / DURATION_ANIMATION
    }
}
