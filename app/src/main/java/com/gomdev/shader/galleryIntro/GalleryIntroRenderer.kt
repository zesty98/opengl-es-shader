package com.gomdev.shader.galleryIntro

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.util.Log
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.Interpolator

import com.gomdev.gles.GLESAnimator
import com.gomdev.gles.GLESAnimatorCallback
import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESNode
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESVector3
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.nio.FloatBuffer
import java.util.Random

class GalleryIntroRenderer(context: Context) : SampleRenderer(context) {

    private inner class Particle(x: Float, y: Float, z: Float) {
        var mX = 0f
        var mY = 0f
        var mZ = 0f

        var mInitX = 0f
        var mInitY = 0f
        var mInitZ = 0f

        var mVelocity = 1f

        init {
            mX = x
            mY = y
            mZ = z
        }
    }

    private inner class ParticleSet {
        val mParticles = ArrayList<Particle>()

        lateinit var mShader: GLESShader

        var mNumOfPointsInWidth = 0
        var mNumOfPointsInHeight = 0
        var mNumOfPoints = 0

        var mX = 0f
        var mY = 0f

        var mWidth = 0f
        var mHeight = 0f

        var mPointSize = 0f
    }

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private val mRoot: GLESNode
    private val mIntroObject: GLESObject

    private val mVersion: Version

    private val mRandom = Random()
    private val mInterpolator: Interpolator = AccelerateDecelerateInterpolator()

    private lateinit var mShader: GLESShader

    private val mAnimator: GLESAnimator

    private var mWidth = 0
    private var mHeight = 0

    private val mParticleSet = ParticleSet()

    private var mIsOnAnimation = false

    private val mAnimatorCB: GLESAnimatorCallback = object : GLESAnimatorCallback {
        override fun onAnimation(current: GLESVector3) {
            val normalizedValue = mInterpolator.getInterpolation(current.getX())

            run {
                val shader = mParticleSet.mShader
                val particles = mParticleSet.mParticles

                val vertexInfo = mIntroObject.getVertexInfo()
                val position = vertexInfo.getBuffer(shader.getPositionAttribIndex()) as FloatBuffer

                var x = 0f
                var y = 0f

                var scaledNormalizedValue = 0f

                val size = particles.size
                for (i in 0 until size) {
                    val particle = particles[i]

                    scaledNormalizedValue = normalizedValue * particle.mVelocity

                    if (scaledNormalizedValue > 1f) {
                        scaledNormalizedValue = 1f
                    }

                    x = particle.mInitX + (particle.mX - particle.mInitX) * scaledNormalizedValue
                    y = particle.mInitY + (particle.mY - particle.mInitY) * scaledNormalizedValue

                    position.put(i * NUM_ELEMENT_OF_POSITION + 0, x)
                    position.put(i * NUM_ELEMENT_OF_POSITION + 1, y)
                }
            }
        }

        override fun onCancel() {

        }

        override fun onFinished() {
            mIsOnAnimation = false
        }
    }

    init {
        if (DEBUG) {
            Log.d(TAG, "IntroRenderer()")
        }

        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        mRoot = mSM.createRootNode("root")

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(false)
        state.setBlendState(true)
        state.setBlendFuncSeperate(
            GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA,
            GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA
        )

        mIntroObject = mSM.createObject("Intro")
        mIntroObject.setGLState(state)
        mRoot.addChild(mIntroObject)

        mAnimator = GLESAnimator(mAnimatorCB)
        mAnimator.setValues(0f, 1f)
        mAnimator.setDuration(0L, GalleryIntroConfig.INTRO_ANIMATION_DURATION)
    }

    fun destroy() {
    }

    override fun onDrawFrame() {
        super.updateFPS()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (mAnimator.doAnimation()) {
            mView.requestRender()
        }

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceChanged() width=" + width + " height=" + height)
        }

        mWidth = width
        mHeight = height

        mRenderer.reset()

        val camera = setupCamera(width, height)
        mIntroObject.setCamera(camera)

        val bitmap = BitmapFactory.decodeResource(mContext.resources, R.drawable.intro)
        val imgWidth = bitmap.width.toFloat()
        val imgHeight = bitmap.height.toFloat()

        val gomTexture = GLESTexture.Builder(GLES20.GL_TEXTURE_2D, imgWidth.toInt(), imgHeight.toInt())
            .load(bitmap)
        mIntroObject.setTexture(gomTexture)
        bitmap.recycle()

        run {
            val startX = -imgWidth * 0.5f
            val startY = imgHeight * 0.7f

            val pointSize = Math.round(imgWidth / NUM_OF_POINT_IN_GOM_WIDTH).toFloat()
            val numOfPointsInWidth = Math.ceil((imgWidth / pointSize).toDouble()).toInt()
            val temp = numOfPointsInWidth * imgHeight / imgWidth
            val numOfPointsInHeight = Math.ceil(temp.toDouble()).toInt()
            val numOfPoints = numOfPointsInWidth * numOfPointsInHeight

            mParticleSet.mX = startX
            mParticleSet.mY = startY
            mParticleSet.mWidth = imgWidth
            mParticleSet.mHeight = imgHeight
            mParticleSet.mNumOfPointsInWidth = numOfPointsInWidth
            mParticleSet.mNumOfPointsInHeight = numOfPointsInHeight
            mParticleSet.mNumOfPoints = numOfPoints
            mParticleSet.mPointSize = pointSize
            mParticleSet.mShader = mShader

            val gomVertexInfo = createParticles(mParticleSet)
            mIntroObject.setVertexInfo(gomVertexInfo, false, false)

            setUniforms(mParticleSet)
        }

        mAnimator.start()

        mIsOnAnimation = true
    }

    private fun setUniforms(particleSet: ParticleSet) {
        particleSet.mShader.useProgram()

        var location = GLES20.glGetUniformLocation(
            particleSet.mShader.getProgram(),
            "uPointSize"
        )
        GLES20.glUniform1f(location, particleSet.mPointSize)

        location = GLES20.glGetUniformLocation(
            particleSet.mShader.getProgram(),
            "uPointSizeInTexCoord"
        )
        val texCoordFactorX = particleSet.mPointSize / particleSet.mWidth
        val texCoordFactorY = particleSet.mPointSize / particleSet.mHeight
        GLES20.glUniform2f(location, texCoordFactorX, texCoordFactorY)
    }


    private fun createParticles(particleSet: ParticleSet): GLESVertexInfo {
        particleSet.mParticles.clear()

        val position = FloatArray(particleSet.mNumOfPoints * NUM_ELEMENT_OF_POSITION)
        val texCoord = FloatArray(particleSet.mNumOfPoints * NUM_ELEMENT_OF_TEXCOORD)

        var posX = 0f
        var posY = 0f
        val posZ = 0f

        var posIndexOffsetX = 0
        var posIndexOffsetY = 0
        var texIndexOffsetX = 0
        var texIndexOffsetY = 0

        val halfPointSize = particleSet.mPointSize * 0.5f

        for (i in 0 until particleSet.mNumOfPointsInHeight) {
            posIndexOffsetY = i * NUM_ELEMENT_OF_POSITION * particleSet.mNumOfPointsInWidth
            texIndexOffsetY = i * NUM_ELEMENT_OF_TEXCOORD * particleSet.mNumOfPointsInWidth

            posX = particleSet.mX + halfPointSize
            posY = particleSet.mY - i * particleSet.mPointSize - halfPointSize

            for (j in 0 until particleSet.mNumOfPointsInWidth) {
                posIndexOffsetX = j * NUM_ELEMENT_OF_POSITION
                texIndexOffsetX = j * NUM_ELEMENT_OF_TEXCOORD

                posX += particleSet.mPointSize

                position[posIndexOffsetY + posIndexOffsetX + 0] = posX
                position[posIndexOffsetY + posIndexOffsetX + 1] = posY
                position[posIndexOffsetY + posIndexOffsetX + 2] = posZ

                val particle = Particle(posX, posY, posZ)
                particleSet.mParticles.add(particle)

                val rightSide = mRandom.nextBoolean()
                if (rightSide) {
                    particle.mInitX = -mWidth - mRandom.nextFloat() * 0.2f * mWidth
                } else {
                    particle.mInitX = mWidth + mRandom.nextFloat() * 0.2f * mWidth
                }

                particle.mInitY = (mRandom.nextFloat() - 0.5f) * mHeight
                particle.mInitZ = 0f

                particle.mVelocity = 1f + mRandom.nextFloat() * 0.3f

                texCoord[texIndexOffsetY + texIndexOffsetX + 0] = (j * particleSet.mPointSize + halfPointSize) / particleSet.mWidth
                texCoord[texIndexOffsetY + texIndexOffsetX + 1] = (i * particleSet.mPointSize + halfPointSize) / particleSet.mHeight
            }
        }

        val vertexInfo = GLESVertexInfo()

        vertexInfo.setBuffer(particleSet.mShader.getPositionAttribIndex(), position, NUM_ELEMENT_OF_POSITION)
        vertexInfo.setBuffer(particleSet.mShader.getTexCoordAttribIndex(), texCoord, NUM_ELEMENT_OF_TEXCOORD)

        vertexInfo.setPrimitiveMode(GLESVertexInfo.PrimitiveMode.POINTS)
        vertexInfo.setRenderType(GLESVertexInfo.RenderType.DRAW_ARRAYS)

        return vertexInfo
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        if (DEBUG) {
            Log.d(TAG, "setupCamera() width=" + width + " hegiht=" + height)
        }

        val camera = GLESCamera()

        val eyeZ = 0.1f

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)
        camera.setOrtho(-mWidth * 0.5f, mWidth * 0.5f, -mHeight * 0.5f, mHeight * 0.5f, -1f, 1f)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }

    override fun onSurfaceCreated() {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCreated()")
        }

        GLES20.glClearColor(1f, 1f, 1f, 1f)

        mIntroObject.setShader(mShader)
    }

    override fun createShader(): Boolean {
        if (DEBUG) {
            Log.d(TAG, "createShader()")
        }

        run {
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
        }

        return true
    }

    fun touchDown(x: Float, y: Float) {
        if (DEBUG) {
            Log.d(TAG, "touchDown() x=" + x + " y=" + y)
        }

        if (!mIsOnAnimation) {
            mAnimator.start()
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

    companion object {
        private const val CLASS = "GalleryIntroRenderer"
        private const val TAG = GalleryIntroConfig.TAG + "_" + CLASS
        private const val DEBUG = GalleryIntroConfig.DEBUG

        private const val NUM_OF_POINT_IN_GOM_WIDTH = 100
        private const val NUM_ELEMENT_OF_POSITION = 3
        private const val NUM_ELEMENT_OF_TEXCOORD = 2
    }
}
