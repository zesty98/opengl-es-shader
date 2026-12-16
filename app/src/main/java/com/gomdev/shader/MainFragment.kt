package com.gomdev.shader

import android.app.Activity
import android.content.Context
import androidx.fragment.app.Fragment
import android.util.Log

abstract class MainFragment : Fragment() {

    private var mActivity: Activity? = null

    override fun onDestroy() {
        if (DEBUG) {
            Log.d(TAG, "onDestroy() " + this)
        }
        super.onDestroy()
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)

        if (DEBUG) {
            Log.d(TAG, "onAttach() " + this)
        }

        mActivity = context as Activity
        (context as MainActivity).setCurrentFragment(getFragmentPosition(), this)
    }

    override fun onDetach() {
        if (DEBUG) {
            Log.d(TAG, "onDestroy() " + this)
        }

        if (mActivity != null) {
            (mActivity as MainActivity).setCurrentFragment(
                getFragmentPosition(),
                this
            )
        }

        super.onDetach()
    }

    internal abstract fun getFragmentPosition(): Int

    companion object {
        internal const val CLASS = "MainFragment"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
