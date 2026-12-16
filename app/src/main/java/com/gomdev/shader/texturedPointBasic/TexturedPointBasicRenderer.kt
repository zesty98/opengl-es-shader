package com.gomdev.shader.texturedPointBasic

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.util.Log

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
import java.util.Random

class TexturedPointBasicRenderer(context: Context) : SampleRenderer(context),
        GLESRendererListener {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private var mObject: GLESObject? = null
    private lateinit var mShader: GLESShader
    private val mVersion: Version
    private lateinit var mVertexInfo: GLESVertexInfo
    private val mRandom = Random()

    private var mSizeLocation = -1

    private var mScreenRatio = 0f

    private lateinit var mSizeBuffer: FloatBuffer

    private lateinit var mPosBuffer: FloatBuffer

    // animation
    private val mParticles = ArrayList<GLESParticle>()
    private var mPrevTick = 0L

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
        // state.setDepthFunc(GLES20.GL_LEQUAL);
        state.setBlendState(true)
        state.setBlendFuncSeperate(
                GLES20.GL_ONE,
                GLES20.GL_ONE_MINUS_SRC_ALPHA,
                GLES20.GL_ONE,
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
        val tick = System.currentTimeMillis()

        if (mPrevTick == 0L) {
            mPrevTick = tick
        }

        val normalizedElapsedTime = (tick - mPrevTick).toFloat() *
                INVERSE_DURATION_ANIMATION
        mPrevTick = tick

        var x = 0f
        var y = 0f

        val size = mParticles.size
        for (i in 0 until size) {
            val particle = mParticles[i]
            val velocity = particle.getVelocity()

            x = particle.mX + normalizedElapsedTime * velocity.getX()
            if (x > mScreenRatio) {
                x -= mScreenRatio * 2f
            } else if (x < -mScreenRatio) {
                x += mScreenRatio * 2f
            }
            particle.mX = x

            y = particle.mY - normalizedElapsedTime * velocity.getY()
            if (y < -1f) {
                y += 2f
            }
            particle.mY = y

            mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 0, x)
            mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 1, y)
        }
        mPosBuffer.position(0)
        mVertexInfo.setBuffer(mShader.getPositionAttribIndex(), mPosBuffer)

        mView.requestRender()
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mRenderer.reset()

        mScreenRatio = width.toFloat() / height

        val camera = setupCamera(width, height)

        mObject!!.setCamera(camera)

        mVertexInfo = createParticles(width.toFloat(), height.toFloat())
        mObject!!.setVertexInfo(mVertexInfo, false, false)

        val bitmap = BitmapFactory.decodeResource(mContext.resources,
                R.drawable.snow)
        val builder = GLESTexture.Builder(
                GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height)
        val texture = builder.load(bitmap)
        mObject!!.setTexture(texture)

        mPrevTick = 0L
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
        val size = FloatArray(NUM_OF_PARTICLES * NUM_ELEMENT_OF_SIZE)

        var posX = 0f
        var posY = 0f
        var posZ = 0f

        val basePointSize = GLESUtils.getPixelFromDpi(mContext, 50f).toFloat()

        var velocityX = 0f
        var velocityY = 0f

        mParticles.clear()
        for (i in 0 until NUM_OF_PARTICLES) {
            posX = (mRandom.nextFloat() * 2f - 1f) * mScreenRatio
            posY = mRandom.nextFloat() * 2f - 1f
            posZ = -NUM_OF_PARTICLES * 0.001f + 0.001f * i

            position[i * NUM_ELEMENT_OF_POSITION + 0] = posX
            position[i * NUM_ELEMENT_OF_POSITION + 1] = posY
            position[i * NUM_ELEMENT_OF_POSITION + 2] = posZ

            velocityX = (mRandom.nextFloat() - 0.5f) * 0.4f
            velocityY = mRandom.nextFloat() * 0.7f + 1f

            val particle = GLESParticle(posX, posY, posZ)
            particle.setVelocity(velocityX, velocityY, 0f)

            mParticles.add(particle)

            size[i * NUM_ELEMENT_OF_SIZE] = basePointSize +
                    mRandom.nextFloat() * basePointSize * 2f
        }
        val positionIndex = mShader.getPositionAttribIndex()
        vertexInfo.setBuffer(positionIndex, position, NUM_ELEMENT_OF_POSITION)
        mPosBuffer = vertexInfo.getBuffer(positionIndex) as FloatBuffer

        mSizeBuffer = GLESUtils.makeFloatBuffer(size)

        vertexInfo.setPrimitiveMode(PrimitiveMode.POINTS)
        vertexInfo.setRenderType(RenderType.DRAW_ARRAYS)

        return vertexInfo
    }

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 1.0f)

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
            val attribName = GLESShaderConstant.ATTRIB_POSITION
            mShader.setPositionAttribIndex(attribName)

            mSizeLocation = GLES20.glGetAttribLocation(mShader.getProgram(),
                    "aSize")
        }

        return true
    }

    fun touchDown(x: Float, y: Float) {
        if (DEBUG) {
            Log.d(TAG, "touchDown() x=$x y=$y")
        }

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

    override fun setupVBO(shader: GLESShader, vertexInfo: GLESVertexInfo) {

    }

    override fun setupVAO(shader: GLESShader, vertexInfo: GLESVertexInfo) {

    }

    override fun enableVertexAttribute(`object`: GLESObject) {
        var userAttribLocation = -1

        if (mVersion == Version.GLES_20) {
            userAttribLocation = mSizeLocation
        } else {
            userAttribLocation = USER_ATTRIB_LOCATION
        }

        GLES20.glVertexAttribPointer(userAttribLocation,
                NUM_ELEMENT_OF_SIZE, GLES20.GL_FLOAT, false,
                NUM_ELEMENT_OF_SIZE * GLESConfig.FLOAT_SIZE_BYTES,
                mSizeBuffer)
        GLES20.glEnableVertexAttribArray(userAttribLocation)
    }

    override fun disableVertexAttribute(`object`: GLESObject) {
        var userAttribLocation = -1

        if (mVersion == Version.GLES_20) {
            userAttribLocation = mSizeLocation
        } else {
            userAttribLocation = USER_ATTRIB_LOCATION
        }

        GLES20.glDisableVertexAttribArray(userAttribLocation)
    }

    companion object {
        private const val CLASS = "TexturedPointBasicRenderer"
        private const val TAG = TexturedPointBasicConfig.TAG + "_" + CLASS
        private const val DEBUG = TexturedPointBasicConfig.DEBUG

        private const val NUM_OF_PARTICLES = 100

        private const val NUM_ELEMENT_OF_POSITION = 3
        private const val NUM_ELEMENT_OF_SIZE = 1

        private const val USER_ATTRIB_LOCATION = 4

        private const val DURATION_ANIMATION = 3000
        private const val INVERSE_DURATION_ANIMATION = 1f / DURATION_ANIMATION
    }
}
