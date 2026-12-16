package com.gomdev.shader.pbo

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapRegionDecoder
import android.graphics.Color
import android.graphics.Rect
import android.opengl.GLES20
import android.opengl.GLES30
import android.os.Build
import android.text.InputType
import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

import com.gomdev.gles.GLESAnimator
import com.gomdev.gles.GLESAnimatorCallback
import com.gomdev.gles.GLESCamera
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESGLState
import com.gomdev.gles.GLESNode
import com.gomdev.gles.GLESNodeListener
import com.gomdev.gles.GLESObject
import com.gomdev.gles.GLESObjectListener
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

import java.io.IOException
import java.io.InputStream
import java.util.concurrent.Callable
import java.util.concurrent.CompletionService
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.ThreadPoolExecutor

class PBORenderer(context: Context) : SampleRenderer(context), GLESRendererListener {

    private val mRenderer: GLESRenderer
    private lateinit var mSM: GLESSceneManager

    private lateinit var mScreenNode: GLESNode
    private lateinit var mImageNode: GLESNode
    private var mObjects: Array<PBOObject>? = null
    private var mLineObject: GLESObject? = null
    private var mScreenObject: GLESObject? = null

    private lateinit var mTextureShader: GLESShader
    private lateinit var mColorShader: GLESShader
    private val mVersion: Version

    private var mScreenRatio = 0f
    private var mWidth = 0
    private var mHeight = 0

    private var mDecoder: BitmapRegionDecoder? = null

    private var mBitmapRatio = 0f
    private var mBitmapWidth = 0
    private var mBitmapHeight = 0

    private var mNumOfObjects = 0
    private var mNumOfObjectInWidth = 0
    private var mNumOfObjectInHeight = 0

    private var mLineWidth = 0f

    private lateinit var mPBOIDs: IntArray

    private var mInfoView: TextView? = null

    // touch event
    private val mGestureDetector: GestureDetector
    private val mAnimator: GLESAnimator

    private var mIsDown = false

    private var mPrevX = 0f
    private var mPrevY = 0f

    private var mTranslateX = 0f
    private var mTranslateY = 0f

    private var mCurrentTranslateX = 0f
    private var mCurrentTranslateY = 0f

    private var mIsOnAnimation = false
    private var mIsDownScale = false
    private var mDownScale = 1f
    private var mCurrentScale = 1f

    private var mSmallScreenX = 0f
    private var mSmallScreenY = 0f

    private var mCurrentScreenX = 0f
    private var mCurrentScreenY = 0f

    private val mExecutor: ThreadPoolExecutor
    private lateinit var mCompletionService: CompletionService<BlockInfo>

    internal inner class BlockInfo(index: Int, bitmap: Bitmap?) {
        internal val mIndex: Int = index
        internal val mBitmap: Bitmap? = bitmap
    }

    // 아래 리스너 필드는 Java 원본에서 클래스 끝에 선언돼 있었다.
    // Java 는 필드 초기화가 생성자 본문보다 먼저 실행되지만 Kotlin 은 선언 순서대로 실행되므로,
    // init 블록(createScene, GestureDetector, GLESAnimator 생성)보다 앞에 둔다.
    private val mScreenNodeListener: GLESNodeListener = object : GLESNodeListener {
        override fun update(node: GLESNode) {

            val transform = node.getTransform()
            transform.setIdentity()
            if (mIsOnAnimation || mIsDownScale) {
                transform.setScale(mCurrentScale)
                transform.setTranslate(mCurrentScreenX, mCurrentScreenY, 0f)
            }
        }
    }

    private val mImageNodeListener: GLESNodeListener = object : GLESNodeListener {
        override fun update(node: GLESNode) {
            val transform = node.getTransform()
            transform.setIdentity()
            transform.setScale(mCurrentScale)
            transform.setTranslate(mCurrentTranslateX, mCurrentTranslateY, 0f)
        }
    }

    private val mLineObjectListener: GLESObjectListener = object : GLESObjectListener {
        override fun update(`object`: GLESObject) {

        }

        override fun apply(`object`: GLESObject) {
            GLES20.glLineWidth(1f)
        }
    }

    private val mScreenObjectListener: GLESObjectListener = object : GLESObjectListener {
        override fun update(`object`: GLESObject) {

        }

        override fun apply(`object`: GLESObject) {
            GLES20.glLineWidth(mLineWidth)
        }
    }


    private val mGestureListener: GestureDetector.SimpleOnGestureListener = object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTapEvent(e: MotionEvent): Boolean {
            val result = false
            val action = e.action
            when (action) {
                MotionEvent.ACTION_DOWN -> {
                }
                MotionEvent.ACTION_UP -> {
                    if (mScreenRatio < mBitmapRatio) {
                        mDownScale = mWidth.toFloat() / mBitmapWidth
                    } else {
                        mDownScale = mHeight.toFloat() / mBitmapHeight
                    }

                    mSmallScreenX = -mTranslateX * mDownScale
                    mSmallScreenY = -mTranslateY * mDownScale

                    if (mIsDownScale) {
                        mIsDownScale = false
                    } else {
                        mIsDownScale = true
                    }

                    mAnimator.start()
                }
                MotionEvent.ACTION_MOVE -> {
                }
            }
            return true
        }
    }

    private var mNormalizedValue = 0f
    private val mAnimatorCB: GLESAnimatorCallback = object : GLESAnimatorCallback {
        override fun onAnimation(current: GLESVector3) {
            mIsOnAnimation = true

            val normalizedValue = current.getX()
            mNormalizedValue = normalizedValue
            if (mIsDownScale) {
                mCurrentScale = 1f + (mDownScale - 1f) * normalizedValue

                mCurrentTranslateX = mTranslateX * (1f - normalizedValue)
                mCurrentTranslateY = mTranslateY * (1f - normalizedValue)

                mCurrentScreenX = mSmallScreenX * normalizedValue
                mCurrentScreenY = mSmallScreenY * normalizedValue
            } else {
                mCurrentScale = mDownScale + (1f - mDownScale) * normalizedValue
                mCurrentTranslateX = mTranslateX * normalizedValue
                mCurrentTranslateY = mTranslateY * normalizedValue

                mCurrentScreenX = mSmallScreenX * (1f - normalizedValue)
                mCurrentScreenY = mSmallScreenY * (1f - normalizedValue)
            }
        }

        override fun onCancel() {
            if (mIsDownScale) {
                mCurrentScale = mDownScale
                mIsDownScale = false
            } else {
                mCurrentScale = 1f
                mIsDownScale = true
            }

            mIsOnAnimation = false
        }

        override fun onFinished() {
            if (mIsDownScale) {
                mCurrentScale = mDownScale
            } else {
                mCurrentScale = 1f
            }

            mIsOnAnimation = false
        }
    }

    init {
        if (DEBUG) {
            Log.d(TAG, "PBORenderer() cpu count=" + CPU_COUNT)
        }

        mVersion = GLESContext.getInstance().getVersion()

        val `is` = mContext.resources.openRawResource(R.raw.large_image_2340x4160)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                mDecoder = BitmapRegionDecoder.newInstance(`is`)
            } else {
                mDecoder = newDecoderBeforeS(`is`)
            }
        } catch (e: IOException) {
            e.printStackTrace()
        }

        mBitmapWidth = mDecoder!!.width
        mBitmapHeight = mDecoder!!.height
        mNumOfObjectInWidth = Math.ceil((mBitmapWidth.toFloat() / GRID_SIZE).toDouble()).toInt()
        mNumOfObjectInHeight = Math.ceil((mBitmapHeight.toFloat() / GRID_SIZE).toDouble()).toInt()
        mNumOfObjects = mNumOfObjectInWidth * mNumOfObjectInHeight

        mLineWidth = GLESUtils.getPixelFromDpi(mContext, LINE_WIDTH_IN_DP).toFloat()

        mRenderer = GLESRenderer.createRenderer()

        createScene()
        setupInfoView()

        mGestureDetector = GestureDetector(mContext, mGestureListener)
        mAnimator = GLESAnimator(mAnimatorCB)
        mAnimator.setValues(0f, 1f)
        mAnimator.setDuration(0L, SCALE_ANIMATION_DURATION)

        mExecutor = Executors.newFixedThreadPool(CPU_COUNT) as ThreadPoolExecutor
    }

    private fun createScene() {
        mSM = GLESSceneManager.createSceneManager()

        mRenderer.setListener(this)

        val root = mSM.createRootNode("Root")

        mImageNode = mSM.createNode("ImageNode")
        root.addChild(mImageNode)
        mImageNode.setListener(mImageNodeListener)

        mScreenNode = mSM.createNode("Node")
        root.addChild(mScreenNode)
        mScreenNode.setListener(mScreenNodeListener)

        mObjects = Array(mNumOfObjects) { PBOObject() }

        val state = GLESGLState()
        state.setCullFaceState(true)
        state.setCullFace(GLES20.GL_BACK)
        state.setDepthState(false)

        for (i in 0 until mNumOfObjects) {
            mObjects!![i].setGLState(state)
            mImageNode.addChild(mObjects!![i])

            mObjects!![i].setTextureMapped(false)
        }

        mLineObject = mSM.createObject("Line")
        mLineObject!!.setGLState(state)
        mLineObject!!.setListener(mLineObjectListener)
        mImageNode.addChild(mLineObject)

        mScreenObject = mSM.createObject("Screen")
        mScreenObject!!.setGLState(state)
        mScreenObject!!.setListener(mScreenObjectListener)
        mScreenNode.addChild(mScreenObject)
    }

    private fun setupInfoView() {
        val mLayout = (mContext as Activity)
                .findViewById<LinearLayout>(R.id.layout_info)
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)

        mInfoView = TextView(mContext)
        mLayout.addView(mInfoView, params)

        val metrics = mContext.resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels

        val builder = StringBuilder()
        builder.append("Red grid line : one object\n")
        builder.append("Red thick line : screen\n")
        builder.append("Image size : " + mBitmapWidth + "x" + mBitmapHeight + "\n")
        builder.append("Screen size : " + width + "x" + height + "\n\n")
        builder.append("Double tap : scale up or down")

        mInfoView!!.text = builder.toString()

        val margin = mContext.resources.getDimensionPixelSize(R.dimen.textview_margin)
        mInfoView!!.setPadding(margin, margin, margin, margin)
        mInfoView!!.inputType = (InputType.TYPE_CLASS_TEXT
                or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        mInfoView!!.setTextColor(Color.WHITE)
        mInfoView!!.visibility = View.VISIBLE
    }

    fun destroy() {
        mObjects = null
        mLineObject = null
        mScreenObject = null
    }

    override fun onDrawFrame() {
        super.updateFPS()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (mAnimator.doAnimation()) {
            mView.requestRender()
        }

        if (mVersion == Version.GLES_20) {
            updateTexture()
        } else {
            updatePBO()
        }

        mRenderer.updateScene(mSM)
        mRenderer.drawScene(mSM)
    }

    private fun updateTexture() {
        var numOfUpdatedTexture = 0

        mCompletionService = ExecutorCompletionService<BlockInfo>(mExecutor)

        for (i in 0 until mNumOfObjects) {
            val `object` = mObjects!![i]

            val width = `object`.getWidth()
            val height = `object`.getHeight()

            val left = `object`.getX() + mTranslateX
            val right = left + width
            val top = `object`.getY() + mTranslateY
            val bottom = top - height

            val isInScreen = isInScreen(left, right, bottom, top)

            if (isInScreen && !`object`.isTextureMapped()) {
                val imageX = `object`.getImageX()
                val imageY = `object`.getmImageY()
                numOfUpdatedTexture++

                val rect = Rect(imageX, imageY, imageX + width, imageY + height)
                val index = i

                mCompletionService.submit(Callable<BlockInfo> { decodeRegion(index, rect) })
            } else if (!isInScreen && `object`.isTextureMapped()) {
                val texture = `object`.getTexture()
                if (texture != null) {
                    texture.destroy()
                }

                `object`.setTexture(null)
                `object`.setTextureMapped(false)
            }
        }

        for (i in 0 until numOfUpdatedTexture) {
            var f: Future<BlockInfo>? = null
            try {
                f = mCompletionService.take()
                val blockInfo = f!!.get()

                var bitmap: Bitmap? = blockInfo.mBitmap
                val index = blockInfo.mIndex

                val builder = GLESTexture.Builder(
                        GLES20.GL_TEXTURE_2D, bitmap!!.width, bitmap.height)
                        .setWrapMode(GLES20.GL_CLAMP_TO_EDGE)
                        .setFilter(GLES20.GL_NEAREST, GLES20.GL_NEAREST)
                val texture = builder.load(bitmap)
                bitmap.recycle()
                bitmap = null

                mObjects!![index].setTexture(texture)
                mObjects!![index].setTextureMapped(true)

            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
            } catch (e: ExecutionException) {
//                throw launderThrowable(e.getCause());
                e.printStackTrace()
            }

        }
    }

    private fun updatePBO() {
        var numOfUpdatedTexture = 0

        mCompletionService = ExecutorCompletionService<BlockInfo>(mExecutor)

        for (i in 0 until mNumOfObjects) {
            val `object` = mObjects!![i]

            val width = `object`.getWidth()
            val height = `object`.getHeight()

            val left = `object`.getX() + mTranslateX
            val right = left + width
            val top = `object`.getY() + mTranslateY
            val bottom = top - height

            val isInScreen = isInScreen(left, right, bottom, top)

            if (isInScreen && !`object`.isTextureMapped()) {
                numOfUpdatedTexture++

                val imageX = `object`.getImageX()
                val imageY = `object`.getmImageY()

                val rect = Rect(imageX, imageY, imageX + width, imageY + height)
                val index = i

                mCompletionService.submit(Callable<BlockInfo> { decodeRegion(index, rect) })
            } else if (!isInScreen && `object`.isTextureMapped()) {
                PBOUtils.destroyTexture(`object`)
                `object`.setTextureMapped(false)
            }
        }

        for (i in 0 until numOfUpdatedTexture) {
            var f: Future<BlockInfo>? = null
            try {
                f = mCompletionService.take()
                val blockInfo = f!!.get()

                val bitmap: Bitmap? = blockInfo.mBitmap
                val index = blockInfo.mIndex

                val width = bitmap!!.width
                val height = bitmap.height

                val `object` = mObjects!![index]

                PBOUtils.createTexture(`object`)

                GLES30.glBindBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER, mPBOIDs[index])

                val byteSize = width * height * 4
                mTextureShader.mapBufferRange(byteSize)
                mTextureShader.uploadBuffer(bitmap, width, 0, 0, width, height)
                mTextureShader.unmapBuffer()
                bitmap.recycle()

                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, `object`.getTextureID())
                mTextureShader.texSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0, width, height, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, 0)

                `object`.setTextureMapped(true)

                GLES30.glBindBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER, 0)

            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
            } catch (e: ExecutionException) {
//                throw launderThrowable(e.getCause());
                e.printStackTrace()
            }
        }
    }

    private fun decodeRegion(index: Int, rect: Rect): BlockInfo {
        val bitmap = mDecoder!!.decodeRegion(rect, null)
        val blockInfo = BlockInfo(index, bitmap)

        return blockInfo
    }

    override fun onSurfaceChanged(width: Int, height: Int) {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceChanged() width=" + width + " height=" + height)
        }

        mWidth = width
        mHeight = height
        mScreenRatio = width.toFloat() / height

        mBitmapRatio = mBitmapWidth.toFloat() / mBitmapHeight

        mRenderer.reset()

        val camera = setupCamera(width, height)

        val halfWidth = mBitmapWidth / 2
        val halfHeight = mBitmapHeight / 2

        var objX = 0
        var objY = 0
        var objWidth = 0
        var objHeight = 0

        var imageX = 0
        var imageY = 0
        val rect = Rect()
        for (i in 0 until mNumOfObjectInHeight) {
            objY = halfHeight - GRID_SIZE * i

            for (j in 0 until mNumOfObjectInWidth) {
                val index = i * mNumOfObjectInWidth + j

                mObjects!![index].setCamera(camera)

                objX = -halfWidth + GRID_SIZE * j

                imageX = halfWidth + objX
                objWidth = GRID_SIZE
                if (imageX + objWidth > mBitmapWidth) {
                    objWidth = mBitmapWidth - imageX
                }

                imageY = halfHeight - objY
                objHeight = GRID_SIZE
                if (imageY + objHeight > mBitmapHeight) {
                    objHeight = mBitmapHeight - imageY
                }

                mObjects!![index].setPosition(objX, objY)
                mObjects!![index].setImagePosition(imageX, imageY)
                mObjects!![index].setWidth(objWidth)
                mObjects!![index].setHeight(objHeight)

                val vertexInfo = ShaderUtils.createPlane(mTextureShader,
                        objX.toFloat(), objY.toFloat(),
                        objWidth.toFloat(), objHeight.toFloat(),
                        false, true, false, false,
                        1f, 1f, 1f)
                mObjects!![index].setVertexInfo(vertexInfo, true, false)

                if (mVersion == Version.GLES_20) {
                    if (isInScreen(mObjects!![index])) {
                        rect.set(imageX, imageY, imageX + objWidth, imageY + objHeight)
                        var bitmap: Bitmap? = mDecoder!!.decodeRegion(rect, null)
                        val builder = GLESTexture.Builder(
                                GLES20.GL_TEXTURE_2D, bitmap!!.width, bitmap.height)
                                .setWrapMode(GLES20.GL_CLAMP_TO_EDGE)
                                .setFilter(GLES20.GL_NEAREST, GLES20.GL_NEAREST)
                        val texture = builder.load(bitmap)
                        bitmap.recycle()
                        bitmap = null

                        mObjects!![index].setTexture(texture)
                        mObjects!![index].setTextureMapped(true)
                    } else {
                        mObjects!![index].setTexture(null)
                        mObjects!![index].setTextureMapped(false)
                    }
                }
            }
        }

        mLineObject!!.setCamera(camera)
        var vertexInfo = PBOUtils.createLineVertexInfo(mColorShader,
                -mBitmapWidth * 0.5f, mBitmapHeight * 0.5f,
                mBitmapWidth.toFloat(), mBitmapHeight.toFloat(),
                mNumOfObjectInWidth, mNumOfObjectInHeight, GRID_SIZE)
        mLineObject!!.setVertexInfo(vertexInfo, true, false)

        mScreenObject!!.setCamera(camera)
        vertexInfo = PBOUtils.createScreenVertexInfo(mColorShader,
                -mWidth * 0.5f + mLineWidth * 0.5f, mHeight * 0.5f - mLineWidth * 0.5f,
                mWidth - mLineWidth, mHeight - mLineWidth)
        mScreenObject!!.setVertexInfo(vertexInfo, true, false)

        if (mVersion == Version.GLES_30) {
            setupBufferObject()
            updatePBO()
        }
    }

    private fun isInScreen(`object`: PBOObject): Boolean {
        val isInScreen = false

        val left = `object`.getX().toFloat()
        val right = left + `object`.getWidth()
        val top = `object`.getY().toFloat()
        val bottom = top - `object`.getHeight()

        this.isInScreen(left, right, bottom, top)

        return isInScreen
    }

    private fun isInScreen(left: Float, right: Float, bottom: Float, top: Float): Boolean {
        var isInScreen = false

        val screenLeft = -mWidth * 0.5f
        val screenRight = mWidth * 0.5f
        val screenTop = mHeight * 0.5f
        val screenBottom = -mHeight * 0.5f

        if (left < screenRight && right > screenLeft
                && top > screenBottom && bottom < screenTop) {
            isInScreen = true
        }

        return isInScreen
    }

    private fun setupCamera(width: Int, height: Int): GLESCamera {
        if (DEBUG) {
            Log.d(TAG, "setupCamera() width=" + width + " hegiht=" + height)
        }

        val camera = GLESCamera()

        val fovy = 30f
        val eyeZ = (height / 2f) / Math.tan(Math.toRadians(fovy * 0.5)).toFloat()

        camera.setLookAt(0f, 0f, eyeZ, 0f, 0f, 0f, 0f, 1f, 0f)

        camera.setFrustum(fovy, mScreenRatio, eyeZ * 0.001f, eyeZ * 3f)

        camera.setViewport(GLESRect(0, 0, width, height))

        return camera
    }


    private fun setupBufferObject() {
        mPBOIDs = IntArray(mNumOfObjects)
        GLES30.glGenBuffers(mNumOfObjects, mPBOIDs, 0)

        for (i in 0 until mNumOfObjects) {
            val byteSize = mObjects!![i].getWidth() * mObjects!![i].getHeight() * 4
            GLES30.glBindBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER, mPBOIDs[i])
            GLES30.glBufferData(GLES30.GL_PIXEL_UNPACK_BUFFER, byteSize, null, GLES30.GL_DYNAMIC_DRAW)
            GLES30.glBindBuffer(GLES30.GL_PIXEL_UNPACK_BUFFER, 0)
            mObjects!![i].setTextureMapped(false)
        }
    }


    override fun onSurfaceCreated() {
        if (DEBUG) {
            Log.d(TAG, "onSurfaceCreated()")
        }

        GLES20.glClearColor(0.7f, 0.7f, 0.7f, 0.0f)

        for (i in 0 until mNumOfObjects) {
            mObjects!![i].setShader(mTextureShader)
        }

        mLineObject!!.setShader(mColorShader)
        mScreenObject!!.setShader(mColorShader)
    }

    override fun createShader(): Boolean {
        if (DEBUG) {
            Log.d(TAG, "createShader()")
        }

        run {
            mTextureShader = GLESShader(mContext)

            val vsSource = ShaderUtils.getShaderSource(mContext, 0)
            val fsSource = ShaderUtils.getShaderSource(mContext, 1)

            mTextureShader.setShaderSource(vsSource, fsSource)
            if (!mTextureShader.load()) {
                return false
            }

            if (mVersion == Version.GLES_20) {
                var attribName = GLESShaderConstant.ATTRIB_POSITION
                mTextureShader.setPositionAttribIndex(attribName)

                attribName = GLESShaderConstant.ATTRIB_TEXCOORD
                mTextureShader.setTexCoordAttribIndex(attribName)
            }
        }

        run {
            mColorShader = GLESShader(mContext)

            val vsSource = ShaderUtils.getShaderSource(mContext, 2)
            val fsSource = ShaderUtils.getShaderSource(mContext, 3)

            mColorShader.setShaderSource(vsSource, fsSource)
            if (!mColorShader.load()) {
                return false
            }

            if (mVersion == Version.GLES_20) {
                val attribName = GLESShaderConstant.ATTRIB_POSITION
                mColorShader.setPositionAttribIndex(attribName)
            }
        }

        return true
    }

    fun onResume() {
        if (mInfoView != null) {
            mInfoView!!.visibility = View.VISIBLE
        }
    }

    fun onPause() {
        if (mInfoView != null) {
            mInfoView!!.visibility = View.GONE
        }
    }

    // Java 원본은 protected 지만 같은 패키지의 PBOActivity 가 호출한다(Java protected 는 패키지 접근 포함).
    // Kotlin protected 는 패키지 접근이 없으므로 public 으로 연다.
    public override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.action

        val x = event.x
        val y = event.y

        mGestureDetector.onTouchEvent(event)

        if (mIsDownScale) {
            return true
        }

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                mIsDown = true

                touchDown(x, y)
            }
            MotionEvent.ACTION_UP -> {
                if (mIsDown) {
                    touchUp(x, y)
                }

                mIsDown = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (mIsDown) {
                    touchMove(x, y)
                }
            }
        }

        return true
    }


    fun touchDown(x: Float, y: Float) {
        mPrevX = x
        mPrevY = y
    }

    fun touchUp(x: Float, y: Float) {

    }

    fun touchMove(x: Float, y: Float) {
        var translateX = 0f
        var translateY = 0f

        var maxTranslateX = 0f
        if (mBitmapWidth > mWidth) {
            maxTranslateX = (mBitmapWidth - mWidth) * 0.5f
        }

        var maxTranslateY = 0f
        if (mBitmapHeight > mHeight) {
            maxTranslateY = (mBitmapHeight - mHeight) * 0.5f
        }

        translateX = mTranslateX
        translateX += (x - mPrevX)

        if (maxTranslateX < Math.abs(translateX)) {
            if (translateX < 0) {
                translateX = -maxTranslateX
            } else {
                translateX = maxTranslateX
            }
        }

        mTranslateX = translateX

        translateY = mTranslateY
        translateY += (mPrevY - y)
        if (maxTranslateY < Math.abs(translateY)) {
            if (translateY < 0) {
                translateY = -maxTranslateY
            } else {
                translateY = maxTranslateY
            }
        }

        mTranslateY = translateY

        mCurrentTranslateX = mTranslateX
        mCurrentTranslateY = mTranslateY

        mPrevX = x
        mPrevY = y
    }

    fun touchCancel(x: Float, y: Float) {
    }

    override fun setupVBO(shader: GLESShader, vertexInfo: GLESVertexInfo) {

    }

    override fun setupVAO(shader: GLESShader, vertexInfo: GLESVertexInfo) {

    }

    override fun enableVertexAttribute(`object`: GLESObject) {
        if (mVersion == Version.GLES_30) {
            if (`object` is PBOObject) {
                val pboObject = `object` as PBOObject
                if (pboObject.isTextureMapped()) {
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, pboObject.getTextureID())
                }
            }
        }
    }

    override fun disableVertexAttribute(`object`: GLESObject) {

    }

    companion object {
        private const val CLASS = "PBORenderer"
        private const val TAG = PBOConfig.TAG + "_" + CLASS
        private const val DEBUG = PBOConfig.DEBUG

        private const val SCALE_ANIMATION_DURATION = 500L
        private const val GRID_SIZE = 256
        private const val LINE_WIDTH_IN_DP = 5f   // dp

        private val CPU_COUNT = Runtime.getRuntime().availableProcessors()

        @Suppress("DEPRECATION")
        @Throws(IOException::class)
        private fun newDecoderBeforeS(`is`: InputStream): BitmapRegionDecoder? {
            return BitmapRegionDecoder.newInstance(`is`, false)
        }
    }
}
