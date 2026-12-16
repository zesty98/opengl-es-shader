package com.gomdev.shader.pbo

import com.gomdev.gles.GLESObject

/**
 * Created by gomdev on 15. 4. 5..
 */
class PBOObject : GLESObject {

    internal enum class TextureState {
        NONE,
        DECODING,
        QUEUED,
        MAPPING
    }

    private var mX = 0
    private var mY = 0

    private var mImageX = 0
    private var mImageY = 0

    private var mWidth = 0
    private var mHeight = 0

    private var mTextureID = -1

    private var mIsTextureMapped = false

    constructor() : super()

    constructor(name: String?) : super(name)

    internal fun getX(): Int {
        return mX
    }

    internal fun getY(): Int {
        return mY
    }

    internal fun setPosition(x: Int, y: Int) {
        mX = x
        mY = y
    }

    internal fun getImageX(): Int {
        return mImageX
    }

    internal fun getmImageY(): Int {
        return mImageY
    }

    internal fun setImagePosition(x: Int, y: Int) {
        mImageX = x
        mImageY = y
    }

    internal fun setWidth(width: Int) {
        mWidth = width
    }

    internal fun getWidth(): Int {
        return mWidth
    }

    internal fun setHeight(height: Int) {
        mHeight = height
    }

    internal fun getHeight(): Int {
        return mHeight
    }

    internal fun setTextureMapped(isTextureMapped: Boolean) {
        mIsTextureMapped = isTextureMapped
    }

    internal fun setTextureID(textureID: Int) {
        mTextureID = textureID
    }

    internal fun getTextureID(): Int {
        return mTextureID
    }

    internal fun isTextureMapped(): Boolean {
        return mIsTextureMapped
    }

    companion object {
        private const val CLASS = "PBOObject"
        private const val TAG = PBOConfig.TAG + "_" + CLASS
        private const val DEBUG = PBOConfig.DEBUG
    }
}
