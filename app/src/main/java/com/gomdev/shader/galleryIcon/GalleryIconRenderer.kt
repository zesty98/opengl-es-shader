package com.gomdev.shader.galleryIcon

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
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESRect
import com.gomdev.gles.GLESRenderer
import com.gomdev.gles.GLESSceneManager
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESShaderConstant
import com.gomdev.gles.GLESTexture
import com.gomdev.gles.GLESVertexInfo
import com.gomdev.shader.R
import com.gomdev.shader.SampleRenderer
import com.gomdev.shader.ShaderUtils

class GalleryIconRenderer(context: Context) : SampleRenderer(context) {

    private val mRenderer: GLESRenderer
    private val mSM: GLESSceneManager

    private lateinit var mBGNode: GLESNode
    private lateinit var mIconNode: GLESNode

    private var mFirst: GLESObject? = null
    private var mSecond: GLESObject? = null
    private var mThird: GLESObject? = null

    private lateinit var mMountain: GLESObject
    private lateinit var mSun: GLESObject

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

    init {
        if (DEBUG) {
            Log.d(TAG, "GalleryIconRenderer()")
        }

        mVersion = GLESContext.getInstance().getVersion()

        mRenderer = GLESRenderer.createRenderer()
        mSM = GLESSceneManager.createSceneManager()
        val root = mSM.createRootNode("Root")

        run {
            mBGNode = mSM.createNode("BGNode")
            root.addChild(mBGNode)

            run {
                mBG = mSM.createObject("BG")

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(false)
                mBG!!.setGLState(state)
            }

            mBGNode.addChild(mBG)
        }

        run {
            mIconNode = mSM.createNode("CubeNode")
            root.addChild(mIconNode)

            run {
                mThird = mSM.createObject("Third")

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(false)
                mThird!!.setGLState(state)

                mIconNode.addChild(mThird)
            }

            run {
                mSecond = mSM.createObject("Second")

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(false)
                mSecond!!.setGLState(state)

                mIconNode.addChild(mSecond)
            }

            run {
                mFirst = mSM.createObject("First")

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(false)
                mFirst!!.setGLState(state)

                mIconNode.addChild(mFirst)
            }

            run {
                mMountain = mSM.createObject("Mountain")

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(false)
                mMountain.setGLState(state)

                mIconNode.addChild(mMountain)
            }

            run {
                mSun = mSM.createObject("Sun")

                val state = GLESGLState()
                state.setCullFaceState(true)
                state.setCullFace(GLES20.GL_BACK)
                state.setDepthState(false)
                mSun.setGLState(state)

                mIconNode.addChild(mSun)
            }
        }
    }

    fun destroy() {
        mBG = null

        mFirst = null
        mSecond = null
        mThird = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceChanged() width=$width height=$height")
        }

        mScreenRatio = width.toFloat() / height

        mRenderer.reset()

        val camera = setupCamera(width, height)

        run {
            mBG!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mBGShader,
                    width.toFloat(), height.toFloat(),
                    false, true, false, false)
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

        val imageWidth = width * 0.4f
        val imageHeight = width * 0.4f

        val translate = width * 0.02f

        run {
            mFirst!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    imageWidth, imageHeight,
                    false, false, true, false,
                    1f, 1f, 1f)
            mFirst!!.setVertexInfo(vertexInfo, true, true)

            val transform = mFirst!!.getTransform()
            transform.setIdentity()
            transform.setTranslate(0f, 0f, 0f)
        }

        run {
            mSecond!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    imageWidth, imageHeight,
                    false, false, true, false,
                    0.8f, 0.8f, 0.8f)
            mSecond!!.setVertexInfo(vertexInfo, true, true)

            val transform = mSecond!!.getTransform()
            transform.setIdentity()
            transform.setTranslate(translate, -translate, 0f)
        }

        run {
            mThird!!.setCamera(camera)

            val vertexInfo = GLESMeshUtils.createPlane(mShader,
                    imageWidth, imageHeight,
                    false, false, true, false,
                    0.6f, 0.6f, 0.6f)
            mThird!!.setVertexInfo(vertexInfo, true, true)

            val transform = mThird!!.getTransform()
            transform.setIdentity()
            transform.setTranslate(translate * 2f, -translate * 2f, 0f)
        }

        run {
            val red = 0.4f
            val green = 0.4f
            val blue = 0.4f

            mMountain.setCamera(camera)

            val vertexInfo = createMountain(imageWidth, imageHeight,
                    red, green, blue)
            mMountain.setVertexInfo(vertexInfo, true, true)
        }

        run {
            mSun.setCamera(camera)

            val red = 0.890f
            val green = 0.713f
            val blue = 0.255f
            val alpha = 1f

            val vertexInfo = createSun(imageWidth * 0.25f, imageHeight * 0.22f, imageWidth * 0.13f,
                    red, green, blue, alpha)
            mSun.setVertexInfo(vertexInfo, true, true)
        }
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        if (DEBUG) {
            Log.d(TAG, "setupCamera() width=$width hegiht=$height")
        }

        val camera = GLESCamera()

        val fovy = 30f
        val eyeZ = (height / 2f) / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.001f, eyeZ * 3f)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }

    private fun createMountain(width: Float, height: Float, red: Float, green: Float, blue: Float): GLESVertexInfo {
        val right = width * 0.5f
        val left = -right
        val top = height * 0.5f
        val bottom = -top
        val z = 0f

        val offset = width * 0.02f

        val vertex = floatArrayOf(
                left, bottom * 0.66f, z,
                left, bottom, z,
                left * 0.2f, top * 0.33f, z,
                left * 0.2f, bottom, z,
                right * 0.5f, bottom * 0.33f, z,
                right * 0.5f, bottom, z,
                right, 0f, z,
                right, bottom, z,

//                right, bottom, z,
//                right, 0f - offset, z,
//                right * 0.5f, bottom, z,
//                right * 0.5f, bottom * 0.33f - offset, z,
//                left * 0.2f, bottom, z,
//                left * 0.2f, top * 0.33f - offset, z,
//                left, bottom, z,
//                left, bottom * 0.66f - offset, z,
        )

        val vertexInfo = GLESVertexInfo()

        vertexInfo.setBuffer(mShader.getPositionAttribIndex(), vertex, 3)


//        float red = 0.321f;
//        float green = 0.380f;
//        float blue = 0.901f;

//        float red = 0.282f;
//        float green = 0.553f;
//        float blue = 0.839f;

        val color = floatArrayOf(
                red, green, blue, 1f,
                red, green, blue, 1f,
                red, green, blue, 1f,
                red, green, blue, 1f,
                red, green, blue, 1f,
                red, green, blue, 1f,
                red, green, blue, 1f,
                red, green, blue, 1f,

//                1f, 1f, 1f, 1f,
//                1f, 1f, 1f, 1f,
//                1f, 1f, 1f, 1f,
//                1f, 1f, 1f, 1f,
//                1f, 1f, 1f, 1f,
//                1f, 1f, 1f, 1f,
//                1f, 1f, 1f, 1f,
//                1f, 1f, 1f, 1f,
        )

        vertexInfo.setBuffer(mShader.getColorAttribIndex(), color, 4)


        vertexInfo.setRenderType(GLESVertexInfo.RenderType.DRAW_ARRAYS)
        vertexInfo.setPrimitiveMode(GLESVertexInfo.PrimitiveMode.TRIANGLE_STRIP)

        return vertexInfo
    }

    private fun createSun(centerX: Float, centerY: Float, radius: Float,
                          red: Float, green: Float, blue: Float, alpha: Float): GLESVertexInfo {
        val numOfTriangle = 30
        val numOfVertex = numOfTriangle + 2
        val numOfPositionElements = numOfVertex * 3

        val angleUnit = 2 * Math.PI / numOfTriangle

        val positions = FloatArray(numOfPositionElements)

        positions[0] = centerX
        positions[1] = centerY
        positions[2] = 0f

        var j = 0
        for (i in 1 until numOfVertex) {
            positions[i * 3 + 0] = centerX + Math.cos(j * angleUnit).toFloat() * radius
            positions[i * 3 + 1] = centerY + Math.sin(j * angleUnit).toFloat() * radius
            positions[i * 3 + 2] = 0f
            j++
        }

        val vertexInfo = GLESVertexInfo()

        vertexInfo.setBuffer(mShader.getPositionAttribIndex(), positions, 3)

        val color = FloatArray(numOfVertex * 4)

        for (i in 0 until numOfVertex) {
            color[i * 4 + 0] = red
            color[i * 4 + 1] = green
            color[i * 4 + 2] = blue
            color[i * 4 + 3] = alpha
        }

        vertexInfo.setBuffer(mShader.getColorAttribIndex(), color, 4)

        vertexInfo.setRenderType(GLESVertexInfo.RenderType.DRAW_ARRAYS)
        vertexInfo.setPrimitiveMode(GLESVertexInfo.PrimitiveMode.TRIANGLE_FAN)

        return vertexInfo
    }

    override fun onSurfaceCreated() {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCreated()")
        }

        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        mBG!!.setShader(mBGShader)
        mFirst!!.setShader(mShader)
        mSecond!!.setShader(mShader)
        mThird!!.setShader(mShader)
        mMountain.setShader(mShader)
        mSun.setShader(mShader)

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
                mHandler.sendEmptyMessage(COMPILE_OR_LINK_ERROR)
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

    companion object {
        private const val CLASS = "GalleryIconRenderer"
        private const val TAG = GalleryIconConfig.TAG + "_" + CLASS
        private const val DEBUG = GalleryIconConfig.DEBUG
    }
}
