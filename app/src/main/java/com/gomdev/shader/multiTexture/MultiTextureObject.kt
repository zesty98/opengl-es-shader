package com.gomdev.shader.multiTexture

import com.gomdev.gles.GLESObject

/**
 * Created by gomdev on 15. 4. 21..
 */
class MultiTextureObject : GLESObject {

    private var mIndex = 0
    private var mIsChecked = false

    constructor() : super()

    constructor(name: String) : super(name)

    internal fun setIndex(index: Int) {
        mIndex = index
    }

    internal fun getIndex(): Int {
        return mIndex
    }

    internal fun setCheck(isChecked: Boolean) {
        mIsChecked = isChecked
    }

    internal fun isChecked(): Boolean {
        return mIsChecked
    }

    companion object {
        private const val CLASS = "MultiTextureObject"
        private const val TAG = MultiTextureConfig.TAG + "_" + CLASS
        private const val DEBUG = MultiTextureConfig.DEBUG
    }
}
