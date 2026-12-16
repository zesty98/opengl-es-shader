package com.gomdev.shader.texturedPointAdv

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.util.Log
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Interpolator
import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESParticle
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESRendererListener
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.gles.GLESVertexInfo.PrimitiveMode
import com.gomdev.gles.GLESVertexInfo.RenderType
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils
import java.nio.FloatBuffer

class TexturedPointAdvRenderer(context: Context) : SampleRenderer(context),
        GLESRendererListener {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private var mObject: GLESObject? = null
    private lateinit var mShader: GLESShader
    private val mVersion: Version
    private lateinit var mVertexInfo: GLESVertexInfo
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
    private lateinit var mUserBuffer: FloatBuffer

    private var mDistFromTouchLocation = -1

    // animation
    private val mParticles = ArrayList<GLESParticle>()
    private var mPrevTick = 0L

    private var mIsDownAnimation = false
    private var mIsUpAnimation = false

    private var mMaxDepth = 0f
    private var mCurrentDepth = 0f
    private var mMaxRadius = 0f

    init {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        mObject = mSM.createObject("BasicObject")

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(false)
        state.setBlendState(true)
        state.setBlendFuncSeperate(
                GLES20.GL_SRC_ALPHA,
                GLES20.GL_ONE_MINUS_SRC_ALPHA,
                GLES20.GL_SRC_ALPHA,
                GLES20.GL_ONE_MINUS_SRC_ALPHA)
        mObject!!.setGLState(state)

        root.addChild(mObject)

        mRenderer.setListener(this)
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

        val normalizedElapsedTime = (tick - mPrevTick).toFloat() * INVERSE_DURATION_ANIMATION
        mPrevTick = tick

        if (mIsDownAnimation) {
            mCurrentDepth += normalizedElapsedTime * mMaxDepth

            if (mCurrentDepth > mMaxDepth) {
                mCurrentDepth = mMaxDepth
                mIsDownAnimation = false
            }
        } else if (mIsUpAnimation) {
            mCurrentDepth -= normalizedElapsedTime * mMaxDepth
            if (mCurrentDepth < 0f) {
                mCurrentDepth = 0f
                mIsUpAnimation = false
            }
        }

        val normalizedTime = mCurrentDepth / mMaxDepth

        var z = 0f

        var distFromTouch = 0f
        var normalizedDist = 1f
        var userData = 1f

        val size = mParticles.size
        for (i in 0 until size) {
            val particle = mParticles[i]

            distFromTouch = Math.hypot((particle.mX - mDownXInSpace).toDouble(),
                    (particle.mY - mDownYInSpace).toDouble()).toFloat()
            if (distFromTouch <= mMaxRadius) {
                normalizedDist = mInterpolator
                        .getInterpolation(distFromTouch / mMaxRadius)
                z = -mCurrentDepth * (1f - normalizedDist)
                // ROUND_FACTOR affect point is seen as a circle.
                normalizedDist *= ROUND_FACTOR
                userData = normalizedDist + (1.0f - normalizedTime)
                userData = Math.min(userData, 1.0f)
            } else {
                normalizedDist = 1f
                z = 0f
                userData = 1f
            }
            mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 2, z)
            mUserBuffer.put(i * NUM_ELEMENT_OF_USER_ATTRIB, userData)
        }
        mPosBuffer.position(0)
        val positionIndex = mShader.getPositionAttribIndex()
        mVertexInfo.setBuffer(positionIndex, mPosBuffer)

        mUserBuffer.position(0)

        mView.requestRender()
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mRenderer.reset()

        mWidth = width
        mHeight = height

        mScreenRatio = width.toFloat() / height

        val camera = setupCamera(width, height)
        mObject!!.setCamera(camera)

        mMaxDepth = mScreenRatio * 0.05f
        mMaxRadius = mScreenRatio * 0.5f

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

        var location = GLES20.glGetUniformLocation(mShader.getProgram(),
                "uPointSize")
        GLES20.glUniform1f(location, mPointSize)

        location = GLES20.glGetUniformLocation(mShader.getProgram(),
                "uPointSizeInTexCoord")
        val texCoordFactorX = mPointSizeInSpace / (mScreenRatio * 2f)
        val texCoordFactorY = mPointSizeInSpace / 2f
        GLES20.glUniform2f(location, texCoordFactorX, texCoordFactorY)
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        val camera = GLESCamera()

        val fovy = 120f
        val eyeZ = 1f / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.1f, 400f)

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
        val normalizedDist = FloatArray(numOfPoints *
                NUM_ELEMENT_OF_USER_ATTRIB)

        val halfPointSizeInSpace = mPointSizeInSpace * 0.5f

        var yPosOffset = 0
        var xPosOffset = 0
        var yTexOffset = 0
        var xTexOffset = 0
        var yDistOffset = 0
        var xDistOffset = 0

        var posX = 0f
        var posY = 0f
        var posZ = 0f

        val startOffsetPosX = -mScreenRatio + halfPointSizeInSpace
        val startOffstPosY = -1f + halfPointSizeInSpace

        var s = 0f
        var t = 0f

        val startOffsetTexCoordX = halfPointSizeInSpace / (mScreenRatio * 2f)
        val startOffsetTexCoordY = 1.0f - halfPointSizeInSpace / 2f

        mParticles.clear()
        for (i in 0 until numOfPointInHeight) {
            yPosOffset = i * NUM_OF_POINT_IN_WIDTH * NUM_ELEMENT_OF_POSITION
            yTexOffset = i * NUM_OF_POINT_IN_WIDTH * NUM_ELEMENT_OF_TEXCOORD
            yDistOffset = i * NUM_OF_POINT_IN_WIDTH *
                    NUM_ELEMENT_OF_USER_ATTRIB

            for (j in 0 until NUM_OF_POINT_IN_WIDTH) {
                xPosOffset = j * NUM_ELEMENT_OF_POSITION
                xTexOffset = j * NUM_ELEMENT_OF_TEXCOORD
                xDistOffset = j * NUM_ELEMENT_OF_USER_ATTRIB

                posX = startOffsetPosX + mPointSizeInSpace * j
                posY = startOffstPosY + mPointSizeInSpace * i
                posZ = 0f

                position[yPosOffset + xPosOffset + 0] = posX
                position[yPosOffset + xPosOffset + 1] = posY
                position[yPosOffset + xPosOffset + 2] = posZ

                val particle = GLESParticle(posX, posY, posZ)

                mParticles.add(particle)

                s = startOffsetTexCoordX +
                        (mPointSizeInSpace * j) / (mScreenRatio * 2f)
                t = startOffsetTexCoordY - mPointSizeInSpace * i / 2f

                texCoord[yTexOffset + xTexOffset + 0] = s
                texCoord[yTexOffset + xTexOffset + 1] = t

                normalizedDist[yDistOffset + xDistOffset] = 1f
            }
        }

        var attribIndex = mShader.getPositionAttribIndex()
        vertexInfo.setBuffer(attribIndex, position, NUM_ELEMENT_OF_POSITION)
        mPosBuffer = vertexInfo.getBuffer(attribIndex) as FloatBuffer

        attribIndex = mShader.getTexCoordAttribIndex()
        vertexInfo.setBuffer(attribIndex, texCoord, NUM_ELEMENT_OF_TEXCOORD)

        mUserBuffer = GLESUtils.makeFloatBuffer(normalizedDist)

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

            mDistFromTouchLocation = GLES20.glGetAttribLocation(
                    mShader.getProgram(), "aNormalizedDistFromTouch")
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
        x -= surfaceLocation[0].toFloat()
        y -= surfaceLocation[1].toFloat()

        mDownXInSpace = (x - mWidth * 0.5f) * mScreenRatio * 2f / mWidth
        mDownYInSpace = (mHeight * 0.5f - y) * 2f / mHeight

        mPrevTick = System.currentTimeMillis()
        mIsDownAnimation = true

        mCurrentDepth = 0f

        mView.requestRender()
    }

    fun touchUp(x: Float, y: Float) {
        if (!mIsTouchDown) {
            return
        }

        mPrevTick = System.currentTimeMillis()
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

    override fun setupVBO(shader: GLESShader?, vertexInfo: GLESVertexInfo?) {
        // TODO Auto-generated method stub

    }

    override fun setupVAO(shader: GLESShader?, vertexInfo: GLESVertexInfo?) {
        // TODO Auto-generated method stub

    }

    override fun enableVertexAttribute(`object`: GLESObject?) {
        var userAttribLocation = -1

        if (mVersion == Version.GLES_20) {
            userAttribLocation = mDistFromTouchLocation
        } else {
            userAttribLocation = USER_ATTRIB_LOCATION
        }

        GLES20.glVertexAttribPointer(userAttribLocation,
                NUM_ELEMENT_OF_USER_ATTRIB, GLES20.GL_FLOAT, false,
                NUM_ELEMENT_OF_USER_ATTRIB * GLESConfig.FLOAT_SIZE_BYTES,
                mUserBuffer)
        GLES20.glEnableVertexAttribArray(userAttribLocation)
    }

    override fun disableVertexAttribute(`object`: GLESObject?) {
        var userAttribLocation = -1

        if (mVersion == Version.GLES_20) {
            userAttribLocation = mDistFromTouchLocation
        } else {
            userAttribLocation = USER_ATTRIB_LOCATION
        }

        GLES20.glDisableVertexAttribArray(userAttribLocation)
    }

    companion object {
        private const val CLASS = "TexturedPointAdvRenderer"
        private const val TAG = TexturedPointAdvConfig.TAG + "_" + CLASS
        private const val DEBUG = TexturedPointAdvConfig.DEBUG

        private const val NUM_OF_POINT_IN_WIDTH = 40
        private const val NUM_ELEMENT_OF_POSITION = 3
        private const val NUM_ELEMENT_OF_TEXCOORD = 2
        private const val NUM_ELEMENT_OF_USER_ATTRIB = 1

        private const val USER_ATTRIB_LOCATION = 4

        private const val DURATION_ANIMATION = 500
        private const val INVERSE_DURATION_ANIMATION = 1f / DURATION_ANIMATION

        private const val ROUND_FACTOR = 0.5f
    }
}
