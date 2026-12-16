package com.gomdev.shader.coloredPointBlending

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.opengl.GLES20
import android.text.InputType
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import android.widget.LinearLayout.LayoutParams
import android.widget.TextView

import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESMeshUtils
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESParticle
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESRendererListener
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.gles.GLESVertexInfo.PrimitiveMode
import com.gomdev.gles.GLESVertexInfo.RenderType
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

import java.nio.FloatBuffer
import java.util.LinkedList
import java.util.Random

class ColoredPointBlendingRenderer(context: Context) : SampleRenderer(context),
        GLESRendererListener {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager
    private var mParticleObject: GLESObject? = null
    private lateinit var mParticleShader: GLESShader
    private var mCubeObject: GLESObject? = null
    private lateinit var mCubeShader: GLESShader
    private val mVersion: Version
    private lateinit var mVertexInfo: GLESVertexInfo
    private val mRandom = Random()

    private val mState: GLESGLState

    private var mPointSizeLocation = -1

    private var mScreenRatio = 0f

    private lateinit var mPointSizeBuffer: FloatBuffer

    private lateinit var mLayout: LinearLayout
    private lateinit var mBlendingInfoView: TextView

    private var mIsParticlesSorted = true

    private val mParticles = ArrayList<GLESParticle>()
    private val mSortedParticles = LinkedList<GLESParticle>()

    // Java 원본에서는 onPause() 아래에 선언돼 있었다. init 보다 먼저 초기화되도록 위로 옮겼다.
    private var mIndex = 0

    init {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        mParticleObject = mSM.createObject("Particle")
        mCubeObject = mSM.createObject("Cube")

        mState = GLESGLState()
        mState.setCullFaceState(true)
        mState.setCullFace(GLES20.GL_BACK)
        mState.setDepthState(true)
        mState.setBlendState(false)
        mState.setBlendFunc(
                GLES20.GL_SRC_ALPHA,
                GLES20.GL_ONE_MINUS_SRC_ALPHA)
        mParticleObject!!.setGLState(mState)

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(true)
        state.setDepthFunc(GLES20.GL_LEQUAL)
        state.setBlendState(true)
        state.setBlendFunc(
                GLES20.GL_SRC_ALPHA,
                GLES20.GL_ONE_MINUS_SRC_ALPHA)
        mCubeObject!!.setGLState(state)

        mIsParticlesSorted = false

        root.addChild(mCubeObject)
        root.addChild(mParticleObject)

        mRenderer.setListener(this)

        setupBlendingInfoView()
    }

    private fun setupBlendingInfoView() {
        mLayout = (mContext as Activity)
                .findViewById<LinearLayout>(R.id.layout_info)
        val params = LayoutParams(LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT)

        mBlendingInfoView = TextView(mContext)
        mLayout.addView(mBlendingInfoView, params)

        val builder = StringBuilder()
        builder.append("DepthTest : enable\n")
        builder.append("Sorting : false\n")
        builder.append("Blending : disable\n")

        val margin = mContext.resources.getDimensionPixelSize(R.dimen.textview_margin)
        mBlendingInfoView.setPadding(margin, margin, margin, margin)
        mBlendingInfoView.text = builder.toString()
        mBlendingInfoView.inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE
        mBlendingInfoView.setTextColor(Color.WHITE)
        mBlendingInfoView.visibility = View.VISIBLE
    }

    fun destroy() {
        mParticleObject = null
        mCubeObject = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        update()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    private fun update() {

        val positionIndex = mParticleShader.getPositionAttribIndex()
        val positionBuffer = mVertexInfo
                .getBuffer(positionIndex) as FloatBuffer
        val colorBuffer = mVertexInfo
                .getBuffer(mParticleShader.getColorAttribIndex()) as FloatBuffer

        if (mIsParticlesSorted) {
            for (i in 0 until NUM_OF_PARTICLES) {
                val particle = mSortedParticles[i]
                positionBuffer
                        .put(i * NUM_ELEMENT_OF_POSITION + 0, particle.mX)
                positionBuffer
                        .put(i * NUM_ELEMENT_OF_POSITION + 1, particle.mY)
                positionBuffer
                        .put(i * NUM_ELEMENT_OF_POSITION + 2, particle.mZ)

                colorBuffer.put(i * NUM_ELEMENT_OF_COLOR + 0, particle.mR)
                colorBuffer.put(i * NUM_ELEMENT_OF_COLOR + 1, particle.mG)
                colorBuffer.put(i * NUM_ELEMENT_OF_COLOR + 2, particle.mB)
                colorBuffer.put(i * NUM_ELEMENT_OF_COLOR + 3, particle.mA)

                mPointSizeBuffer.put(i, particle.mSize)
            }
        } else {
            for (i in 0 until NUM_OF_PARTICLES) {
                val particle = mParticles[i]
                positionBuffer
                        .put(i * NUM_ELEMENT_OF_POSITION + 0, particle.mX)
                positionBuffer
                        .put(i * NUM_ELEMENT_OF_POSITION + 1, particle.mY)
                positionBuffer
                        .put(i * NUM_ELEMENT_OF_POSITION + 2, particle.mZ)

                colorBuffer.put(i * NUM_ELEMENT_OF_COLOR + 0, particle.mR)
                colorBuffer.put(i * NUM_ELEMENT_OF_COLOR + 1, particle.mG)
                colorBuffer.put(i * NUM_ELEMENT_OF_COLOR + 2, particle.mB)
                colorBuffer.put(i * NUM_ELEMENT_OF_COLOR + 3, particle.mA)

                mPointSizeBuffer.put(i, particle.mSize)
            }
        }

        val transform = mCubeObject!!.getTransform()
        transform.setIdentity()
        transform.setRotate(30f, 1f, 0f, 0f)
        transform.rotate(45f, 0f, 1f, 0f)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mRenderer.reset()

        mScreenRatio = width.toFloat() / height

        val camera = setupCamera(width, height)

        mParticleObject!!.setCamera(camera)
        mCubeObject!!.setCamera(camera)

        mVertexInfo = createParticles(width.toFloat(), height.toFloat())
        mParticleObject!!.setVertexInfo(mVertexInfo, false, false)

        val vertexInfo = GLESMeshUtils.createCube(mCubeShader,
                mScreenRatio * 0.5f, false, false, true)
        mCubeObject!!.setVertexInfo(vertexInfo, false, false)
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        val camera = GLESCamera()

        val fovy = 30f
        val eyeZ = 1f / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.1f, 400f)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }

    private fun createParticles(width: Float, height: Float): GLESVertexInfo {
        mVertexInfo = GLESVertexInfo()

        val position = FloatArray(NUM_OF_PARTICLES * NUM_ELEMENT_OF_POSITION)
        val color = FloatArray(NUM_OF_PARTICLES * NUM_ELEMENT_OF_COLOR)
        val size = FloatArray(NUM_OF_PARTICLES * NUM_ELEMENT_OF_POINTSIZE)

        var posX = 0f
        var posY = 0f
        var posZ = 0f

        var r = 1f
        var g = 1f
        var b = 1f
        var a = 1f

        val basePointSize = GLESUtils.getPixelFromDpi(mContext, 50f).toFloat()
        var particleSize = 0f

        mParticles.clear()
        mSortedParticles.clear()
        for (i in 0 until NUM_OF_PARTICLES) {
            posX = (mRandom.nextFloat() * 2f - 1f) * mScreenRatio
            posY = mRandom.nextFloat() * 2f - 1f
            posZ = -mRandom.nextFloat() * 0.01f

            val particle = GLESParticle(posX, posY, posZ)

            position[i * NUM_ELEMENT_OF_POSITION + 0] = posX
            position[i * NUM_ELEMENT_OF_POSITION + 1] = posY
            position[i * NUM_ELEMENT_OF_POSITION + 2] = posZ

            r = mRandom.nextFloat()
            g = mRandom.nextFloat()
            b = mRandom.nextFloat()
            a = mRandom.nextFloat() * 0.5f + 0.3f

            color[i * NUM_ELEMENT_OF_COLOR + 0] = r
            color[i * NUM_ELEMENT_OF_COLOR + 1] = g
            color[i * NUM_ELEMENT_OF_COLOR + 2] = b
            color[i * NUM_ELEMENT_OF_COLOR + 3] = a

            particle.mR = r
            particle.mG = g
            particle.mB = b
            particle.mA = a

            particleSize = basePointSize + mRandom.nextFloat() * basePointSize *
                    2f
            size[i * NUM_ELEMENT_OF_POINTSIZE] = particleSize

            particle.mSize = particleSize

            mParticles.add(particle)
            mSortedParticles.add(particle)
        }

        val positionIndex = mParticleShader.getPositionAttribIndex()
        mVertexInfo.setBuffer(positionIndex, position,
                NUM_ELEMENT_OF_POSITION)

        mVertexInfo.setBuffer(mParticleShader.getColorAttribIndex(), color,
                NUM_ELEMENT_OF_COLOR)

        mPointSizeBuffer = GLESUtils.makeFloatBuffer(size)

        mVertexInfo.setPrimitiveMode(PrimitiveMode.POINTS)
        mVertexInfo.setRenderType(RenderType.DRAW_ARRAYS)

        quicksort(mSortedParticles, 0, mSortedParticles.size - 1)

        return mVertexInfo
    }

    private fun quicksort(particles: LinkedList<GLESParticle>, left: Int,
                          right: Int) {
        if (left < right) {
            val p = partition(particles, left, right)
            quicksort(particles, left, p - 1)
            quicksort(particles, p + 1, right)
        }
    }

    private fun partition(particles: LinkedList<GLESParticle>, left: Int,
                          right: Int): Int {
        val pivotIndex = right
        val pivotParticle = particles[pivotIndex]
        val pivotValue = pivotParticle.mZ
        swap(particles, pivotIndex, right)
        var storeIndex = left

        var particle: GLESParticle? = null
        for (i in left until right) {
            particle = particles[i]
            if (particle.mZ < pivotValue) {
                swap(particles, i, storeIndex)
                storeIndex++
            }
        }
        swap(particles, storeIndex, right)
        return storeIndex
    }

    private fun swap(particles: LinkedList<GLESParticle>, indexA: Int, indexB: Int) {
        var indexA = indexA
        var indexB = indexB
        if (indexA == indexB) {
            return
        }

        if (indexA > indexB) {
            val temp = indexA
            indexA = indexB
            indexB = temp
        }

        val particleA = particles[indexA]
        val particleB = particles[indexB]
        particles.removeAt(indexA)
        particles.removeAt(indexB - 1)
        particles.add(indexA, particleB)
        particles.add(indexB, particleA)
    }

    override fun onSurfaceCreated() {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCreated()")
        }

        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 1.0f)

        mParticleObject!!.setShader(mParticleShader)
        mCubeObject!!.setShader(mCubeShader)
    }

    override fun createShader(): Boolean {
        if (DEBUG) {
            Log.d(TAG, "createShader()")
        }

        mParticleShader = GLESShader(mContext)

        var vsSource = ShaderUtils.getShaderSource(mContext, 0)
        var fsSource = ShaderUtils.getShaderSource(mContext, 1)

        mParticleShader.setShaderSource(vsSource, fsSource)
        if (!mParticleShader.load()) {
            return false
        }

        if (mVersion == Version.GLES_20) {
            var attribName = GLESShaderConstant.ATTRIB_POSITION
            mParticleShader.setPositionAttribIndex(attribName)

            attribName = GLESShaderConstant.ATTRIB_COLOR
            mParticleShader.setColorAttribIndex(attribName)

            mPointSizeLocation = GLES20.glGetAttribLocation(
                    mParticleShader.getProgram(),
                    "aPointSize")
        }

        mCubeShader = GLESShader(mContext)

        vsSource = ShaderUtils.getShaderSource(mContext, 2)
        fsSource = ShaderUtils.getShaderSource(mContext, 3)

        mCubeShader.setShaderSource(vsSource, fsSource)
        if (!mCubeShader.load()) {
            return false
        }

        if (mVersion == Version.GLES_20) {
            var attribName = GLESShaderConstant.ATTRIB_POSITION
            mCubeShader.setPositionAttribIndex(attribName)

            attribName = GLESShaderConstant.ATTRIB_COLOR
            mCubeShader.setColorAttribIndex(attribName)
        }

        return true
    }

    fun onResume() {
        mBlendingInfoView.visibility = View.VISIBLE
    }

    fun onPause() {
        mBlendingInfoView.visibility = View.GONE
    }

    fun touchDown(x: Float, y: Float) {
        if (DEBUG) {
            Log.d(TAG, "touchDown() x=$x y=$y")
        }

        var builder: StringBuilder? = null

        val index = mIndex % 4

        when (index) {
            0 -> {
                mState.setDepthState(true)
                mState.setBlendState(true)
                mState.setBlendFunc(
                        GLES20.GL_SRC_ALPHA,
                        GLES20.GL_ONE_MINUS_SRC_ALPHA)
                mIsParticlesSorted = false

                builder = StringBuilder()
                builder.append("DepthTest : enable\n")
                builder.append("Sorting : false\n")
                builder.append("Blending : enable\n")
                builder.append("BlendFunc : \n")
                builder.append("\tSrcFactor : GL_SRC_ALPHA\n")
                builder.append("\tDstFactor : GL_ONE_MINUS_SRC_ALPHA\n")

                mBlendingInfoView.text = builder.toString()
            }
            1 -> {
                mState.setDepthState(false)
                mState.setBlendState(true)
                mState.setBlendFunc(
                        GLES20.GL_SRC_ALPHA,
                        GLES20.GL_ONE_MINUS_SRC_ALPHA)
                mIsParticlesSorted = false

                builder = StringBuilder()
                builder.append("DepthTest : disable\n")
                builder.append("Sorting : false\n")
                builder.append("Blending : enable\n")
                builder.append("BlendFunc : \n")
                builder.append("\tSrcFactor : GL_SRC_ALPHA\n")
                builder.append("\tDstFactor : GL_ONE_MINUS_SRC_ALPHA\n")

                mBlendingInfoView.text = builder.toString()
            }
            2 -> {
                mState.setDepthState(true)
                mState.setBlendState(true)
                mState.setBlendFunc(
                        GLES20.GL_SRC_ALPHA,
                        GLES20.GL_ONE_MINUS_SRC_ALPHA)
                mIsParticlesSorted = true

                builder = StringBuilder()
                builder.append("DepthTest : enable\n")
                builder.append("Sorting : true\n")
                builder.append("Blending : enable\n")
                builder.append("BlendFunc : \n")
                builder.append("\tSrcFactor : GL_SRC_ALPHA\n")
                builder.append("\tDstFactor : GL_ONE_MINUS_SRC_ALPHA\n")

                mBlendingInfoView.text = builder.toString()
            }
            3 -> {
                mState.setDepthState(true)
                mState.setBlendState(false)
                mIsParticlesSorted = false

                builder = StringBuilder()
                builder.append("DepthTest : enable\n")
                builder.append("Sorting : false\n")
                builder.append("Blending : disable\n")

                mBlendingInfoView.text = builder.toString()
            }
            else -> {

            }
        }

        mIndex++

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
        if (`object` === mCubeObject) {
            return
        }

        var userAttribLocation = -1

        if (mVersion == Version.GLES_20) {
            userAttribLocation = mPointSizeLocation
        } else {
            userAttribLocation = GLESConfig.POINTSIZE_LOCATION
        }

        GLES20.glVertexAttribPointer(userAttribLocation,
                NUM_ELEMENT_OF_POINTSIZE, GLES20.GL_FLOAT, false,
                NUM_ELEMENT_OF_POINTSIZE * GLESConfig.FLOAT_SIZE_BYTES,
                mPointSizeBuffer)
        GLES20.glEnableVertexAttribArray(userAttribLocation)
    }

    override fun disableVertexAttribute(`object`: GLESObject) {
        if (`object` === mCubeObject) {
            return
        }

        var userAttribLocation = -1

        if (mVersion == Version.GLES_20) {
            userAttribLocation = mPointSizeLocation
        } else {
            userAttribLocation = GLESConfig.POINTSIZE_LOCATION
        }

        GLES20.glDisableVertexAttribArray(userAttribLocation)
    }

    companion object {
        private const val CLASS = "ColoredPointBlendingRenderer"
        private const val TAG = ColoredPointBlendingConfig.TAG + "_" +
                CLASS
        private const val DEBUG = ColoredPointBlendingConfig.DEBUG

        private const val NUM_OF_PARTICLES = 20

        private const val NUM_ELEMENT_OF_POSITION = 3
        private const val NUM_ELEMENT_OF_COLOR = 4
        private const val NUM_ELEMENT_OF_POINTSIZE = 1
    }
}
