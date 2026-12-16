package com.gomdev.shader

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ListView

class SampleListFragment : MainFragment() {
    private lateinit var mSampleList: SampleList

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        if (DEBUG) {
            Log.d(TAG, "onCreateView() " + this)
        }

        val rootView = inflater.inflate(
            R.layout.fragment_list, container,
            false
        )

        mSampleList = SampleList(requireActivity())
        mSampleList.setupSampleInfos()

        val mTitles = mSampleList.getTitleList()
        val adapter = ArrayAdapter<String>(
            requireActivity(),
            android.R.layout.simple_list_item_1, mTitles
        )

        val list = rootView.findViewById<ListView>(R.id.list)
        list.adapter = adapter
        list.onItemClickListener = mItemClickListener

        return rootView
    }

    internal fun resetSampleList() {
        mSampleList.setupSampleInfos()
    }

    override fun getFragmentPosition(): Int {
        return MainActivity.TAB_SAMPLELIST_POSITION
    }

    private val mItemClickListener = AdapterView.OnItemClickListener { parent, _, position, _ ->
        val sampleName = parent.getItemAtPosition(position).toString()

        val info = mSampleList.getSampleInfo(sampleName)
        val numOfShader = info!!.mShaderResIDs.size

        val context = ShaderContext.getInstance()!!
        context.setSampleName(sampleName)
        context.setNumOfShaders(numOfShader)

        context.clearShaderInfos()

        var title: String? = null
        var savedFileName: String? = null
        for (i in 0 until numOfShader) {
            title = info.mShaderTitle[i]
            savedFileName = ShaderUtils.getSavedFilePath(
                requireActivity(), info.mSampleName, title
            )
            context.setShaderInfo(
                info.mSampleName, info.mShaderTitle[i],
                info.mShaderResIDs[i], savedFileName
            )
        }

        requireActivity().startActivity(info.mIntent)
    }
}
