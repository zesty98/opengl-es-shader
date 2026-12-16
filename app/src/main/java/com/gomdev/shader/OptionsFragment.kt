package com.gomdev.shader

import android.app.Activity
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckedTextView
import android.widget.ListView

import com.gomdev.gles.GLESConfig
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESUtils

class OptionsFragment : MainFragment() {

    enum class Options(index: Int, optionName: String) {
        SHOW_INFO(0, "Show informations"),
        SHOW_FPS(1, "Show FPS"),
        USE_GLES30(2, "Use OpenGL ES 3.0");

        private val mIndex: Int = index
        private val mTitle: String = optionName

        fun getIndex(): Int {
            return mIndex
        }

        fun getTitle(): String {
            return mTitle
        }
    }

    lateinit var mOptionTypes: Array<Options>

    private val mOptions = ArrayList<String>()
    private lateinit var mAdapter: ArrayAdapter<String>
    private var mNumOfOptions = 0

    private lateinit var mPref: SharedPreferences
    private lateinit var mPrefEditor: SharedPreferences.Editor

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        if (DEBUG) {
            Log.d(TAG, "onCreateView() " + this)
        }

        mPref = requireActivity().getSharedPreferences(ShaderConfig.PREF_NAME, 0)
        mPrefEditor = mPref.edit()

        getOptionsFromPref()

        val version = GLESUtils.getGLESVersion(requireActivity())
        if (version == Version.GLES_30 || version == Version.GLES_31) {
            mOptionTypes = arrayOf(
                Options.SHOW_INFO,
                Options.USE_GLES30,
                Options.SHOW_FPS
            )
        } else {
            mOptionTypes = arrayOf(
                Options.SHOW_INFO,
                Options.SHOW_FPS
            )
        }

        mNumOfOptions = mOptionTypes.size

        val listView = makeOptionList(mNumOfOptions)

        return listView
    }

    private fun getOptionsFromPref() {
        val context = ShaderContext.getInstance()!!

        val showInfo = mPref.getBoolean(ShaderConfig.PREF_SHOW_INFO, true)
        context.setShowInfo(showInfo)
        val showFPS = mPref.getBoolean(ShaderConfig.PREF_SHOW_FPS, true)
        context.setShowFPS(showFPS)
        val useGLES30 = mPref.getBoolean(
            ShaderConfig.PREF_USE_GLES_30,
            GLESConfig.DEFAULT_GLES_VERSION == Version.GLES_30
        )
        context.setUseGLES30(useGLES30)
    }

    private fun makeOptionList(numOfOptions: Int): ListView {
        val context = ShaderContext.getInstance()!!

        for (i in 0 until mNumOfOptions) {
            mOptions.add(mOptionTypes[i].getTitle())
        }

        mAdapter = ArrayAdapter<String>(
            requireActivity(),
            android.R.layout.simple_list_item_multiple_choice, mOptions
        )

        val activity: Activity? = getActivity()
        val listView = ListView(activity)
        listView.adapter = mAdapter
        listView.choiceMode = ListView.CHOICE_MODE_MULTIPLE
        listView.setOnItemClickListener { _, view, position, _ ->
            val isChecked = (view as CheckedTextView).isChecked
            val option = mOptionTypes[position]
            when (option) {
                Options.SHOW_INFO -> {
                    context.setShowInfo(isChecked)
                    mPrefEditor.putBoolean(
                        ShaderConfig.PREF_SHOW_INFO,
                        isChecked
                    )
                }
                Options.USE_GLES30 -> {
                    context.setUseGLES30(isChecked)
                    mPrefEditor.putBoolean(
                        ShaderConfig.PREF_USE_GLES_30,
                        isChecked
                    )
                }
                Options.SHOW_FPS -> {
                    context.setShowFPS(isChecked)
                    mPrefEditor.putBoolean(
                        ShaderConfig.PREF_SHOW_FPS,
                        isChecked
                    )
                }
            }

            mPrefEditor.commit()
        }

        for (i in 0 until mNumOfOptions) {
            val option = mOptionTypes[i]
            when (option) {
                Options.SHOW_INFO -> listView.setItemChecked(i, context.showInfo())
                Options.USE_GLES30 -> listView.setItemChecked(i, context.useGLES30())
                Options.SHOW_FPS -> listView.setItemChecked(i, context.showFPS())
            }
        }

        return listView
    }

    override fun getFragmentPosition(): Int {
        return MainActivity.TAB_OPTIONS_POSITION
    }

    companion object {
        internal const val CLASS = "OptionsFragment"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
