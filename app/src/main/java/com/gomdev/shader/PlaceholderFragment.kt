package com.gomdev.shader

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup

import androidx.fragment.app.Fragment

class PlaceholderFragment : Fragment() {

    private var mFragmentLayoutID = -1

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val rootView = inflater.inflate(
            mFragmentLayoutID, container,
            false
        )
        return rootView
    }

    override fun onAttach(context: Context) {
        mFragmentLayoutID = (context as Ad).getLayoutID()
        super.onAttach(context)
    }

    companion object {
        internal const val CLASS = "PlaceholderFragment"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
