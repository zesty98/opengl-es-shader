package com.gomdev.shader

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListAdapter
import android.widget.ListView
import android.widget.Toast

import androidx.fragment.app.DialogFragment

import com.gomdev.gles.GLESFileUtils

class ShaderRestoreDialog : DialogFragment() {

    private var mSampleName: String? = null
    private val mSelectedShaders = ArrayList<String?>()
    private val mSavedShaders = ArrayList<String?>()
    private lateinit var mListView: ListView

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val activity: Activity? = getActivity()
        val context = ShaderContext.getInstance()!!

        val shaderInfos = context.getShaderInfoList()
        mSampleName = shaderInfos[0].mSampleName

        for (info in shaderInfos) {
            if (GLESFileUtils.isExist(info.mFilePath!!)) {
                mSavedShaders.add(info.mTitle)
            }
        }

        val adapter = ArrayAdapter<String?>(
            requireActivity(),
            android.R.layout.simple_list_item_multiple_choice,
            mSavedShaders
        )

        mListView = getMultiChoiceListView(adapter)

        val builder = AlertDialog.Builder(getActivity())
        builder.setTitle(R.string.sample_shader_list)
            .setView(mListView)
            .setPositiveButton("OK") { _, _ ->
                deleteSelectedFiles()
            }
            .setNegativeButton(
                "Cancel"
            ) { _, _ ->
                mListView.clearChoices()
            }
        return builder.create()
    }

    private fun getMultiChoiceListView(adapter: ListAdapter): ListView {
        val activity: Activity? = getActivity()
        val list = ListView(activity)

        list.adapter = adapter
        list.choiceMode = ListView.CHOICE_MODE_MULTIPLE

        return list
    }

    private fun deleteSelectedFiles() {
        val sb = mListView.checkedItemPositions
        if (sb.size() != 0) {
            for (i in mListView.count - 1 downTo 0) {
                if (sb.get(i)) {
                    mSelectedShaders.add(mSavedShaders[i])
                }
            }
        }

        val activity: Activity? = getActivity()
        var savedFileName: String? = null
        for (title in mSelectedShaders) {
            savedFileName = ShaderUtils.getSavedFilePath(
                requireActivity(), mSampleName,
                title
            )
            GLESFileUtils.delete(savedFileName)
            Toast.makeText(
                activity, savedFileName + " is deleted",
                Toast.LENGTH_SHORT
            )
                .show()
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        requireActivity().recreate()
        super.onDismiss(dialog)
    }

    companion object {
        internal const val CLASS = "ShaderRestoreDialog"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
