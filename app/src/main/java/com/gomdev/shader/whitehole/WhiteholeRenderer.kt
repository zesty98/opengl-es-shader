package com.gomdev.shader.whitehole

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.util.Log

import com.gomdev.gles.GLESAnimator
import com.gomdev.gles.GLESAnimatorCallback
import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESMeshUtils
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVector3
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

class WhiteholeRenderer(context: Context) : SampleRenderer(context) {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager

    private var mWhiteholeObject: WhiteholeObject? = null
    private lateinit var mWhiteholeTexture: GLESTexture

    private val mVersion: Version

    private var mWidth = 0
    private var mHeight = 0
    private lateinit var mShaderWhitehole: GLESShader

    private var mIsTouchDown = false
    private var mDownX = 0f
    private var mDownY = 0f

    private lateinit var mCallback: GLESAnimatorCallback

    internal val mAnimatorList = ArrayList<GLESAnimator?>()
    private lateinit var mAnimator: GLESAnimator
    private var mRadius = 0f
    private var mMinRingSize = 0f
    private var mMaxRingSize = 0.0f
    private var mBoundaryRingSize = 0f

    init {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        mWhiteholeObject = WhiteholeObject()

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(true)
        state.setDepthFunc(GLES20.GL_LEQUAL)
        mWhiteholeObject!!.setGLState(state)

        root.addChild(mWhiteholeObject)

    }

    fun destroy() {
        mWhiteholeObject = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        var count = 0
        var needToRequestRender = false

        for (animator in mAnimatorList) {
            if (animator != null) {
                needToRequestRender = animator.doAnimation()

                if (needToRequestRender) {
                    count++
                }
            }
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)

        if (count > 0) {
            mView.requestRender()
        }
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mWidth = width
        mHeight = height

        mRenderer.reset()

        val camera = setupCamera(width, height)

        mWhiteholeObject!!.setCamera(camera)
        mWhiteholeObject!!.setScreenSize(width.toFloat(), height.toFloat())

        val vertexInfo = GLESMeshUtils.createPlaneMesh(
            mShaderWhitehole,
            mWidth.toFloat(), mHeight.toFloat(), WhiteholeConfig.MESH_RESOLUTION, true, false
        )
        mWhiteholeObject!!.setVertexInfo(vertexInfo, true, true)
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        val camera = GLESCamera()
        camera.setLookAt(0f, 0f, 64f, 0f, 0f, 0f, 0f, 1f, 0f)

        val right = width * 0.5f / 4f
        val left = -right
        val top = height * 0.5f / 4f
        val bottom = -top
        val near = 16f
        val far = 256f

        camera.setFrustum(left, right, bottom, top, near, far)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.0f, 0.0f, 1.0f, 0.0f)

        createAnimation()

        mWhiteholeObject!!.setShader(mShaderWhitehole)
        val bitmap = BitmapFactory.decodeResource(
            mContext.resources,
            R.drawable.galaxy
        )
        val builder = GLESTexture.Builder(
            GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height
        )
        mWhiteholeTexture = builder.setWrapMode(GLES20.GL_REPEAT)
            .load(bitmap)

        bitmap.recycle()
        mWhiteholeObject!!.setTexture(mWhiteholeTexture)

        mMinRingSize = GLESUtils.getPixelFromDpi(
            mContext,
            WhiteholeConfig.MIN_RING_SIZE
        ).toFloat()
        mMaxRingSize = Math.hypot(
            GLESUtils.getWidthPixels(mContext).toDouble(),
            GLESUtils.getHeightPixels(mContext).toDouble()
        ).toFloat()
        mBoundaryRingSize = GLESUtils.getPixelFromDpi(
            mContext,
            WhiteholeConfig.BOUNDARY_RING_SIZE
        ).toFloat()
    }

    override fun createShader(): Boolean {
        if (DEBUG) {
            Log.d(TAG, "createShader()")
        }

        mShaderWhitehole = GLESShader(mContext)

        val vsSource = ShaderUtils.getShaderSource(mContext, 0)
        val fsSource = ShaderUtils.getShaderSource(mContext, 1)

        mShaderWhitehole.setShaderSource(vsSource, fsSource)
        if (!mShaderWhitehole.load()) {
            return false
        }

        if (mVersion == Version.GLES_20) {
            var attribName = GLESShaderConstant.ATTRIB_POSITION
            mShaderWhitehole.setPositionAttribIndex(attribName)

            attribName = GLESShaderConstant.ATTRIB_TEXCOORD
            mShaderWhitehole.setTexCoordAttribIndex(attribName)
        }

        return true
    }

    fun touchDown(x: Float, y: Float) {
        if (DEBUG) {
            Log.d(TAG, "touchDown() x=$x y=$y")
        }

        mIsTouchDown = true

        for (animator in mAnimatorList) {
            if (animator != null) {
                animator.cancel()
            }
        }

        mDownX = x
        mDownY = y

        mWhiteholeObject!!.setPosition(x, y)
        mWhiteholeObject!!.setRadius(mMinRingSize)

        mView.requestRender()
    }

    fun touchUp(x: Float, y: Float) {
        if (!mIsTouchDown) {
            return
        }

        mRadius = Math.hypot((x - mDownX).toDouble(), (y - mDownY).toDouble()).toFloat() + mMinRingSize

        if (mRadius > mBoundaryRingSize) {
            mAnimator.setDuration(0L, 500L)
            mAnimator.start(mRadius, mMaxRingSize)
        } else {
            mAnimator.setDuration(0L, 500L)
            mAnimator.start(mRadius, 0f)
        }

        mView.requestRender()

        mIsTouchDown = false
    }

    fun touchMove(x: Float, y: Float) {
        if (!mIsTouchDown) {
            return
        }

        mRadius = Math.hypot((x - mDownX).toDouble(), (y - mDownY).toDouble()).toFloat() + mMinRingSize
        mWhiteholeObject!!.setRadius(mRadius)

        mView.requestRender()
    }

    fun touchCancel(x: Float, y: Float) {

    }

    private fun createAnimation() {
        mCallback = object : GLESAnimatorCallback {

            override fun onAnimation(currentValue: GLESVector3?) {
                mRadius = currentValue!!.getX()
                mWhiteholeObject!!.setRadius(mRadius)
            }

            override fun onFinished() {
            }

            override fun onCancel() {
                // TODO Auto-generated method stub

            }
        }

        mAnimator = GLESAnimator(mCallback)
        mAnimatorList.add(mAnimator)
    }

    companion object {
        private const val CLASS = "WhiteholeRenderer"
        private const val TAG = WhiteholeConfig.TAG + "_" + CLASS
        private const val DEBUG = WhiteholeConfig.DEBUG
    }
}
