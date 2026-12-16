package com.gomdev.shader

import android.os.Parcel
import android.os.Parcelable

class ShaderInfo : Parcelable {

    var mSampleName: String? = null
    var mTitle: String? = null
    var mResID = 0
    var mFilePath: String? = null

    constructor()

    private constructor(`in`: Parcel) {
        mSampleName = `in`.readString()
        mTitle = `in`.readString()
        mResID = `in`.readInt()
        mFilePath = `in`.readString()
    }

    override fun describeContents(): Int {
        return 0
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(mSampleName)
        dest.writeString(mTitle)
        dest.writeInt(mResID)
        dest.writeString(mFilePath)
    }

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<ShaderInfo> = object : Parcelable.Creator<ShaderInfo> {
            override fun createFromParcel(`in`: Parcel): ShaderInfo {
                return ShaderInfo(`in`)
            }

            override fun newArray(size: Int): Array<ShaderInfo?> {
                return arrayOfNulls(size)
            }
        }
    }
}
