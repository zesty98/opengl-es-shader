package com.gomdev.shader.shaderIcon

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLES30
import android.util.Log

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
import com.gomdev.gles.GLESTexture
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

class ShaderIconRenderer : SampleRenderer {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager

    private lateinit var mBGNode: GLESNode
    private lateinit var mCubeNode: GLESNode

    private var mFront: GLESObject? = null
    private var mLeft: GLESObject? = null
    private var mRight: GLESObject? = null
    private var mBack: GLESObject? = null
    private var mTop: GLESObject? = null
    private var mBottom: GLESObject? = null

    private var mBG: GLESObject? = null

    private lateinit var mShader: GLESShader
    private lateinit var mBGShader: GLESShader
    private val mVersion: Version

    private var mIsTouchDown = false

    private var mDownX = 0f
    private var mDownY = 0f

    private var mMoveX = 0f
    private var mMoveY = 0f

    private var mScreenRatio = 0f

    private var mPreTranslate = 0f

    // 생성자 본문이 아래쪽에 선언된 리스너 필드를 쓴다.
    // Java 처럼 필드 초기화가 모두 끝난 뒤 본문이 실행되도록 보조 생성자로 둔다.
    constructor(context: Context) : super(context) {
        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        run {
            mBGNode = mSM.createNode("BGNode")
            root.addChild(mBGNode)

            run {
                mBG = mSM.createObject("BG")
                mBG!!.setListener(mBGListener)

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(false)
                mBG!!.setGLState(state)
            }

            mBGNode.addChild(mBG)
        }

        run {
            mCubeNode = mSM.createNode("CubeNode")
            mCubeNode.setListener(mCubeNodeListener)
            root.addChild(mCubeNode)

            run {
                mFront = mSM.createObject("Front")
                mFront!!.setListener(mFrontListener)

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(true)
                state.setDepthFunc(GLES20.GL_LEQUAL)
                mFront!!.setGLState(state)

                mCubeNode.addChild(mFront)
            }

            run {
                mLeft = mSM.createObject("Left")
                mLeft!!.setListener(mLeftListener)

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(true)
                state.setDepthFunc(GLES20.GL_LEQUAL)
                mLeft!!.setGLState(state)

                mCubeNode.addChild(mLeft)
            }

            run {
                mRight = mSM.createObject("Right")
                mRight!!.setListener(mRightListener)

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(true)
                state.setDepthFunc(GLES20.GL_LEQUAL)
                mRight!!.setGLState(state)

                mCubeNode.addChild(mRight)
            }

            run {
                mBack = mSM.createObject("Back")
                mBack!!.setListener(mBackListener)

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(true)
                state.setDepthFunc(GLES20.GL_LEQUAL)
                mBack!!.setGLState(state)

                mCubeNode.addChild(mBack)
            }

            run {
                mTop = mSM.createObject("Top")
                mTop!!.setListener(mTopListener)

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(true)
                state.setDepthFunc(GLES20.GL_LEQUAL)
                mTop!!.setGLState(state)

                mCubeNode.addChild(mTop)
            }

            run {
                mBottom = mSM.createObject("Bottom")
                mBottom!!.setListener(mBottomListener)

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(true)
                state.setDepthFunc(GLES20.GL_LEQUAL)
                mBottom!!.setGLState(state)

                mCubeNode.addChild(mBottom)
            }
        }
    }

    fun destroy() {
        mBG = null

        mFront = null
        mLeft = null
        mRight = null
        mBack = null
        mTop = null
        mBottom = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        mScreenRatio = width.toFloat() / height
        mPreTranslate = mScreenRatio * 0.4f

        val cubeSize = mScreenRatio * 0.7f

        mRenderer.reset()

        val camera = setupCamera(width, height)

        run {
            mBG!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mBGShader,
                    mScreenRatio * 2f, 2f, false, true, false, false)
            mBG!!.setVertexInfo(vertexInfo, true, true)

            val bitmap = BitmapFactory.decodeResource(
                    mContext.resources, R.drawable.bg)
            val builder = GLESTexture.Builder(
                    GLES20.GL_TEXTURE_2D, bitmap.width, bitmap.height)
            val texture = builder.load(bitmap)

            if (mVersion == Version.GLES_30) {
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D,
                        texture.getTextureID())
                GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
                GLES30.glTexParameterf(GLES30.GL_TEXTURE_2D,
                        GLES30.GL_TEXTURE_MIN_FILTER,
                        GLES30.GL_LINEAR_MIPMAP_LINEAR.toFloat())
            }
            mBG!!.setTexture(texture)
        }

        run {
            mFront!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    cubeSize, cubeSize,
                    false, false, true, false,
                    0.5f, 0.5f, 0.5f)
            mFront!!.setVertexInfo(vertexInfo, true, true)
        }

        run {
            mLeft!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    cubeSize, cubeSize,
                    false, false, true, false,
                    1f, 1f, 1f)
            mLeft!!.setVertexInfo(vertexInfo, true, true)
        }

        run {
            mRight!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    cubeSize, cubeSize,
                    false, false, true, false,
                    0.5f, 0.5f, 0.5f)
            mRight!!.setVertexInfo(vertexInfo, true, true)
        }

        run {
            mBack!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    cubeSize, cubeSize,
                    false, false, true, false,
                    1f, 1f, 1f)
            mBack!!.setVertexInfo(vertexInfo, true, true)
        }

        run {
            mTop!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    cubeSize, cubeSize,
                    false, false, true, false,
                    1f, 1f, 1f)
            mTop!!.setVertexInfo(vertexInfo, true, true)
        }

        run {
            mBottom!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    cubeSize, cubeSize,
                    false, false, true, false,
                    0.5f, 0.5f, 0.5f)
            mBottom!!.setVertexInfo(vertexInfo, true, true)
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

    override fun onSurfaceCreated() {
        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        mFront!!.setShader(mShader)
        mLeft!!.setShader(mShader)
        mRight!!.setShader(mShader)
        mBack!!.setShader(mShader)
        mTop!!.setShader(mShader)
        mBottom!!.setShader(mShader)

        mBG!!.setShader(mBGShader)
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

                attribName = GLESShaderConstant.ATTRIB_COLOR
                mShader.setColorAttribIndex(attribName)
            }
        }

        run {
            mBGShader = GLESShader(mContext)

            val vsSource = ShaderUtils.getShaderSource(mContext, 2)
            val fsSource = ShaderUtils.getShaderSource(mContext, 3)

            mBGShader.setShaderSource(vsSource, fsSource)
            if (!mBGShader.load()) {
                mHandler.sendEmptyMessage(SampleRenderer.COMPILE_OR_LINK_ERROR)
                return false
            }

            if (mVersion == Version.GLES_20) {
                var attribName = GLESShaderConstant.ATTRIB_POSITION
                mBGShader.setPositionAttribIndex(attribName)

                attribName = GLESShaderConstant.ATTRIB_TEXCOORD
                mBGShader.setTexCoordAttribIndex(attribName)
            }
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

    private val mCubeNodeListener = object : GLESNodeListener {

        override fun update(node: GLESNode) {
            val transform = node.getTransform()

            transform.setIdentity()

            transform.setRotate(mMoveX * 0.2f + 45f, 0f, 1f, 0f)
            transform.rotate(mMoveY * 0.2f + 35f, 1f, 0f, 0f)
        }
    }

    private val mFrontListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setPreTranslate(0f, 0f, mPreTranslate)
        }

        override fun apply(`object`: GLESObject) {
        }
    }

    private val mLeftListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setPreTranslate(0f, 0f, mPreTranslate)
            transform.setRotate(-90f, 0f, 1f, 0f)
        }

        override fun apply(`object`: GLESObject) {
        }
    }

    private val mRightListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setPreTranslate(0f, 0f, mPreTranslate)
            transform.setRotate(90f, 0f, 1f, 0f)
        }

        override fun apply(`object`: GLESObject) {
        }
    }

    private val mTopListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setPreTranslate(0f, 0f, mPreTranslate)
            transform.setRotate(-90f, 1f, 0f, 0f)
        }

        override fun apply(`object`: GLESObject) {
        }
    }

    private val mBackListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setPreTranslate(0f, 0f, mPreTranslate)
            transform.setRotate(180f, 0f, 1f, 0f)
        }

        override fun apply(`object`: GLESObject) {
        }
    }

    private val mBottomListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
            transform.setPreTranslate(0f, 0f, mPreTranslate)
            transform.setRotate(90f, 1f, 0f, 0f)
        }

        override fun apply(`object`: GLESObject) {
        }
    }

    private val mBGListener = object : GLESObjectListener {

        override fun update(`object`: GLESObject) {
            val transform = `object`.getTransform()

            transform.setIdentity()
        }

        override fun apply(`object`: GLESObject) {
        }
    }

    companion object {
        private const val CLASS = "ShaderIconRenderer"
        private const val TAG = ShaderIconConfig.TAG + "_" + CLASS
        private const val DEBUG = ShaderIconConfig.DEBUG
    }
}
