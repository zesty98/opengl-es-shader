package com.gomdev.shader.transformFeedback

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLES30
import android.util.Log
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Interpolator

import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESRendererListener
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVector3
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.nio.FloatBuffer
import java.util.Random

class TransformFeedbackRenderer(context: Context) : SampleRenderer(context), GLESRendererListener {

    // Java 원본은 여기서 private Context mContext 를 따로 선언해 상위 SampleRenderer.mContext 를 가렸다.
    // Kotlin 은 상위의 protected 멤버와 같은 이름의 프로퍼티를 선언할 수 없으므로(override 필요, 상위는 final)
    // 상위 mContext 를 그대로 쓴다. 두 필드는 생성자에서 같은 context 를 받으므로 동작은 같다.

    private val mRandom = Random()

    private val mVersion: GLESConfig.Version

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager

    private var mObject: GLESObject? = null
    private lateinit var mShader: GLESShader
    private lateinit var mVertexInfo: GLESVertexInfo

    private var mWidth = 0f
    private var mHeight = 0f

    private var mScreenRatio = 0f

    private var mNumOfPoints = 0
    private var mPointSize = 0f

    private lateinit var mPosBuffer: FloatBuffer
    private lateinit var mOrigPosBuffer: FloatBuffer
    private lateinit var mTexBuffer: FloatBuffer
    private lateinit var mVelocityFactorBuffer: FloatBuffer

    private lateinit var mUserDataBuffer: FloatBuffer // velocity, normalizedDuration, dirX, dirY

    private var mSrcIndex = 0

    private val mVBOs = IntArray(5)
    private val mTFs = IntArray(2)

    // touch and animation
    private val mParticles = ArrayList<Particle>()

    private val mInterpolator: Interpolator = AccelerateDecelerateInterpolator()

    private var mPrevTick = 0L
    private var mNormalizedTime = 0f

    private var mIsTouchDown = false
    private var mIsDownAnimation = false
    private var mIsUpAnimation = false


    private var mDownX = 0f
    private var mDownY = 0f

    init {
        mContext = context

        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        mObject = mSM.createObject("Object")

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

        mRenderer.setListener(this)
    }

    fun destroy() {
        mObject = null
    }

    public override fun onDrawFrame() {
        super.updateFPS()

        mShader.useProgram()

        update()

        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT or GLES30.GL_COLOR_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)


        mSrcIndex = (mSrcIndex + 1) % 2
    }

    private fun update() {
        if (!mIsDownAnimation && !mIsUpAnimation) {
            return
        }

        val tick = System.currentTimeMillis()

        var normalizedElapsedTime = (tick - mPrevTick).toFloat() * INVERSE_DURATION_ANIMATION
        mPrevTick = tick

        if (mIsDownAnimation) {
            mNormalizedTime += normalizedElapsedTime
        } else if (mIsUpAnimation) {
            mNormalizedTime -= normalizedElapsedTime
            normalizedElapsedTime = -normalizedElapsedTime
        }

        if (mNormalizedTime > 1f) {
            mNormalizedTime = 1f
            mIsDownAnimation = false
            normalizedElapsedTime = 0f
        }

        if (mNormalizedTime < 0f) {
            mNormalizedTime = 0f
            mIsUpAnimation = false
            normalizedElapsedTime = 0f
        }

        var x = 0f
        var y = 0f

        if (mVersion == GLESConfig.Version.GLES_20) {

//            synchronized (this) {
            val size = mParticles.size
            for (i in 0 until size) {
                val particle = mParticles[i]
                val dir = particle.getDirection()

                var elapsedTime = normalizedElapsedTime

                x = mPosBuffer.get(i * NUM_ELEMENT_OF_POSITION + 0)
                y = mPosBuffer.get(i * NUM_ELEMENT_OF_POSITION + 1)

                if (mNormalizedTime > particle.getNormalizedDuration()) {
                    elapsedTime = 0f
                }

                x = x + dir.getX() * elapsedTime * particle.getVelocityX()

                if (mNormalizedTime == 0f) {
                    mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 0, particle.mX)
                } else {
                    mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 0, x)
                }

                y = y + dir.getY() * elapsedTime * particle.getVelocityX()

                if (mNormalizedTime == 0f) {
                    mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 1, particle.mY)
                } else {
                    mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 1, y)
                }
            }
//            }
            mPosBuffer.position(0)

            mVertexInfo.setBuffer(mShader.getPositionAttribIndex(), mPosBuffer)
        } else {
            mShader.useProgram()
            val location = mShader.getUniformLocation("uUserData")
            GLES20.glUniform4f(location, mDownX, mDownY, normalizedElapsedTime, mNormalizedTime)
        }

        mView.requestRender()
    }

    public override fun onSurfaceChanged(width: Int, height: Int) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceChanged()")
        }

        mRenderer.reset()

        mObject!!.setShader(mShader)

        mWidth = width.toFloat()
        mHeight = height.toFloat()

        mScreenRatio = width.toFloat() / height

        GLES30.glViewport(0, 0, width, height)

        val camera = setupCamera(width, height)
        mObject!!.setCamera(camera)

        mPointSize = width.toFloat() / NUM_OF_POINT_IN_WIDTH

        mVertexInfo = createParticles()
        mObject!!.setVertexInfo(mVertexInfo, false, false)

        if (mVersion == GLESConfig.Version.GLES_30) {
            createVBO()
        }

        val bitmap = BitmapFactory.decodeResource(mContext.resources,
                R.drawable.lockscreen)
        val builder = GLESTexture.Builder(
                GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height)
        val texture = builder.load(bitmap)
        mObject!!.setTexture(texture)

        val location = mShader.getUniformLocation("uPointSize")
        GLES20.glUniform1f(location, mPointSize)
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        val camera = GLESCamera()

        val fovy = 30f
        val eyeZ = (height / 2f) / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.01f, eyeZ * 10f)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }

    private fun createParticles(): GLESVertexInfo {
        val vertexInfo = GLESVertexInfo()

        val temp = NUM_OF_POINT_IN_WIDTH / mScreenRatio
        val numOfPointInHeight = Math.ceil(temp.toDouble()).toInt()
        mNumOfPoints = NUM_OF_POINT_IN_WIDTH * numOfPointInHeight

        vertexInfo.setNumOfVertex(mNumOfPoints)

        val position = FloatArray(mNumOfPoints * NUM_ELEMENT_OF_POSITION)
        val texCoord = FloatArray(mNumOfPoints * NUM_ELEMENT_OF_TEXCOORD)

        val user = FloatArray(mNumOfPoints)


        val halfPointSize = mPointSize * 0.5f

        val startOffsetPosX = -mWidth * 0.5f + halfPointSize
        val startOffsetPosY = -mHeight * 0.5f + halfPointSize

        var yPosOffset = 0
        var xPosOffset = 0

        var yTexOffset = 0
        var xTexOffset = 0

        var yUserOffset = 0
        var xUserOffset = 0

        var posX = 0f
        var posY = 0f
        var posZ = 0f

        val velocity = 0f

        var s = 0f
        var t = 0f

        val startOffsetTexCoordX = halfPointSize / mWidth
        val startOffsetTexCoordY = 1.0f - halfPointSize / mHeight

        mParticles.clear()
        for (i in 0 until numOfPointInHeight) {
            yPosOffset = i * NUM_OF_POINT_IN_WIDTH * NUM_ELEMENT_OF_POSITION
            yTexOffset = i * NUM_OF_POINT_IN_WIDTH * NUM_ELEMENT_OF_TEXCOORD
            yUserOffset = i * NUM_OF_POINT_IN_WIDTH

            for (j in 0 until NUM_OF_POINT_IN_WIDTH) {
                xPosOffset = j * NUM_ELEMENT_OF_POSITION
                xTexOffset = j * NUM_ELEMENT_OF_TEXCOORD
                xUserOffset = j

                posX = startOffsetPosX + mPointSize * j
                posY = startOffsetPosY + mPointSize * i
                posZ = mRandom.nextFloat() * 0.01f

                position[yPosOffset + xPosOffset + 0] = posX
                position[yPosOffset + xPosOffset + 1] = posY
                position[yPosOffset + xPosOffset + 2] = posZ
                position[yPosOffset + xPosOffset + 3] = 1f

                val velocityFactor = mRandom.nextFloat() * 0.5f + 1f

                user[yUserOffset + xUserOffset] = velocityFactor

                val particle = Particle(posX, posY, posZ)
                particle.setVelocityFactor(velocityFactor)

                mParticles.add(particle)

                s = startOffsetTexCoordX +
                        (mPointSize * j) / mWidth
                t = startOffsetTexCoordY - mPointSize * i / mHeight

                texCoord[yTexOffset + xTexOffset + 0] = s
                texCoord[yTexOffset + xTexOffset + 1] = t
            }
        }

        var attribIndex = 0

        if (GLESConfig.Version.GLES_20 == mVersion) {
            attribIndex = mShader.getPositionAttribIndex()
            vertexInfo.setBuffer(attribIndex, position, NUM_ELEMENT_OF_POSITION)
            mPosBuffer = vertexInfo.getBuffer(attribIndex) as FloatBuffer

            attribIndex = mShader.getTexCoordAttribIndex()
            vertexInfo.setBuffer(attribIndex, texCoord, NUM_ELEMENT_OF_TEXCOORD)
            mTexBuffer = vertexInfo.getBuffer(attribIndex) as FloatBuffer
        } else {
            mPosBuffer = GLESUtils.makeFloatBuffer(position)
            mOrigPosBuffer = GLESUtils.makeFloatBuffer(position)

            mTexBuffer = GLESUtils.makeFloatBuffer(texCoord)

            mVelocityFactorBuffer = GLESUtils.makeFloatBuffer(user)

            val userDatas = FloatArray(mNumOfPoints * 4)   // velocity, normalizedDuration, dirX, dirY
            mUserDataBuffer = GLESUtils.makeFloatBuffer(userDatas)
        }

        vertexInfo.setPrimitiveMode(GLESVertexInfo.PrimitiveMode.POINTS)
        vertexInfo.setRenderType(GLESVertexInfo.RenderType.DRAW_ARRAYS)

        return vertexInfo
    }

    private fun createVBO() {
        GLES30.glGenTransformFeedbacks(2, mTFs, 0)
        GLES30.glGenBuffers(5, mVBOs, 0)

        for (i in 0 until 2) {
            GLES30.glBindTransformFeedback(GLES30.GL_TRANSFORM_FEEDBACK, mTFs[i])
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mVBOs[i])
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER,
                    mPosBuffer.capacity() * GLESConfig.FLOAT_SIZE_BYTES,
                    mPosBuffer, GLES30.GL_DYNAMIC_COPY)
            GLES30.glBindBufferBase(GLES30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, mVBOs[i])
        }

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mVBOs[2])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER,
                mOrigPosBuffer.capacity() * GLESConfig.FLOAT_SIZE_BYTES,
                mOrigPosBuffer, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mVBOs[3])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER,
                mTexBuffer.capacity() * GLESConfig.FLOAT_SIZE_BYTES,
                mTexBuffer, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, mVBOs[4])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER,
                mVelocityFactorBuffer.capacity() * GLESConfig.FLOAT_SIZE_BYTES,
                mVelocityFactorBuffer, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindTransformFeedback(GLES30.GL_TRANSFORM_FEEDBACK, 0)
    }

    public override fun onSurfaceCreated() {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCreated()")
        }

        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 0.0f)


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

        if (mVersion == GLESConfig.Version.GLES_30) {
            GLES30.glTransformFeedbackVaryings(mShader.getProgram(), sVaryings,
                    GLES30.GL_INTERLEAVED_ATTRIBS)

            mShader.linkProgram()
        } else {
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
            Log.d(TAG, "touchDown() x=" + x + " y=" + y)
        }

        mIsTouchDown = true

        val surfaceLocation = getSurfaceLocationInWindow()
        x -= surfaceLocation[0]
        y -= surfaceLocation[1]

        mDownX = x - mWidth * 0.5f
        mDownY = mHeight * 0.5f - y


        mIsDownAnimation = true

//        synchronized (this) {
        val dir = GLESVector3()
        val size = mParticles.size
        for (i in 0 until size) {
            val particle = mParticles[i]

            dir.set(mDownX - particle.mX, mDownY - particle.mY, 0f)
            val length = dir.length()
            dir.normalize()
            particle.setDirection(dir.getX(), dir.getY(), dir.getZ())
            particle.setDistance(length)

            val velocity = length * particle.getVelocityFactor()
            particle.setVelocityX(velocity)

            if (mVersion == GLESConfig.Version.GLES_20) {
                mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 0, particle.mX)
                mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 1, particle.mY)
                mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 2, 0f)
                mPosBuffer.put(i * NUM_ELEMENT_OF_POSITION + 3, 1f)
            } else {
                val particleNormalizedDuration = particle.getNormalizedDuration()

                mUserDataBuffer.put(i * 4 + 0, velocity)
                mUserDataBuffer.put(i * 4 + 1, particleNormalizedDuration)
                mUserDataBuffer.put(i * 4 + 2, dir.getX())
                mUserDataBuffer.put(i * 4 + 3, dir.getY())
            }
        }
//        }

        mPrevTick = System.currentTimeMillis()
        mNormalizedTime = 0f

        mView.requestRender()
    }

    fun touchUp(x: Float, y: Float) {
        if (!mIsTouchDown) {
            return
        }

        mIsDownAnimation = false
        mIsUpAnimation = true

        mPrevTick = System.currentTimeMillis()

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

    override fun setupVBO(shader: GLESShader, vertexInfo: GLESVertexInfo) {

    }

    override fun setupVAO(shader: GLESShader, vertexInfo: GLESVertexInfo) {

    }

    override fun enableVertexAttribute(`object`: GLESObject) {

        if (mVersion == GLESConfig.Version.GLES_30) {
            mShader.useProgram()

            bindUserDatas()

            bindVertexBuffers(mVBOs[mSrcIndex])

            val dstIndex = (mSrcIndex + 1) % 2
            GLES30.glBindTransformFeedback(GLES30.GL_TRANSFORM_FEEDBACK, mTFs[dstIndex])

            GLES30.glBeginTransformFeedback(GLES30.GL_POINTS)

            bindOriginPositionBuffers(mVBOs[2])

            bindTexCoordBuffer(mVBOs[3])

            bindUserBuffer(mVBOs[4])
        }
    }

    private fun bindUserDatas() {
        val index = mShader.getAttribLocation("aUserData")
        GLES30.glVertexAttribPointer(index, 4, GLES30.GL_FLOAT, false,
                4 * GLESConfig.FLOAT_SIZE_BYTES,
                mUserDataBuffer)
        GLES30.glEnableVertexAttribArray(index)
    }

    private fun bindVertexBuffers(vbo: Int) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)

        val index = mShader.getPositionAttribIndex()
        GLES30.glVertexAttribPointer(index, 4, GLES30.GL_FLOAT, false,
                4 * GLESConfig.FLOAT_SIZE_BYTES,
                0)
        GLES30.glEnableVertexAttribArray(index)
    }

    private fun bindOriginPositionBuffers(vbo: Int) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)

        val index = mShader.getAttribLocation("aOriginPosition")
        GLES30.glVertexAttribPointer(index, NUM_ELEMENT_OF_POSITION, GLES30.GL_FLOAT, false,
                NUM_ELEMENT_OF_POSITION * GLESConfig.FLOAT_SIZE_BYTES,
                0)
        GLES30.glEnableVertexAttribArray(index)
    }

    private fun bindTexCoordBuffer(vbo: Int) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)

        val index = mShader.getTexCoordAttribIndex()
        GLES30.glVertexAttribPointer(index, NUM_ELEMENT_OF_TEXCOORD, GLES30.GL_FLOAT, false,
                NUM_ELEMENT_OF_TEXCOORD * GLESConfig.FLOAT_SIZE_BYTES,
                0)
        GLES30.glEnableVertexAttribArray(index)
    }

    private fun bindUserBuffer(vbo: Int) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)

        val index = mShader.getAttribLocation("aVelocityFactor")
        GLES30.glVertexAttribPointer(index, 1, GLES30.GL_FLOAT, false,
                GLESConfig.FLOAT_SIZE_BYTES,
                0)
        GLES30.glEnableVertexAttribArray(index)
    }

    override fun disableVertexAttribute(`object`: GLESObject) {
        if (mVersion == GLESConfig.Version.GLES_30) {
            GLES30.glEndTransformFeedback()
            GLES30.glBindTransformFeedback(GLES30.GL_TRANSFORM_FEEDBACK, 0)

            unbindVertexBuffer()

            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        }
    }

    private fun unbindVertexBuffer() {
        mShader.useProgram()

        var index = mShader.getPositionAttribIndex()
        GLES30.glDisableVertexAttribArray(index)

        index = mShader.getAttribLocation("aOriginPosition")
        GLES30.glDisableVertexAttribArray(index)

        index = mShader.getTexCoordAttribIndex()
        GLES30.glDisableVertexAttribArray(index)

        index = mShader.getAttribLocation("aVelocityFactor")
        GLES30.glDisableVertexAttribArray(index)

        index = mShader.getAttribLocation("aUserData")
        GLES30.glDisableVertexAttribArray(index)
    }

    companion object {
        private const val CLASS = "TransformFeedbackRenderer"
        private const val TAG = TransformFeedbackConfig.TAG + "_" + CLASS
        private const val DEBUG = TransformFeedbackConfig.DEBUG

        private const val NUM_OF_POINT_IN_WIDTH = 200
        private const val NUM_ELEMENT_OF_POSITION = 4
        private const val NUM_ELEMENT_OF_TEXCOORD = 2

        private const val DURATION_ANIMATION = 1500
        private const val INVERSE_DURATION_ANIMATION = 1f / DURATION_ANIMATION

        private val sVaryings = arrayOf(
                "vPosition"
        )
    }
}
