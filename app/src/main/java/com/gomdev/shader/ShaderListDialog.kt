package com.gomdev.shader

import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.os.Bundle

import androidx.fragment.app.DialogFragment

class ShaderListDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = ShaderContext.getInstance()!!
        val numOfShaders = context.getNumOfShaders()
        val list = arrayOfNulls<String>(numOfShaders)

        val mShaderInfos = context.getShaderInfoList()

        for (i in 0 until numOfShaders) {
            list[i] = mShaderInfos[i].mTitle
        }

        val builder = AlertDialog.Builder(activity)
        builder.setTitle(R.string.sample_shader_list)
            .setItems(list) { _, which ->
                saveSelectedShaderInfo(which)

                val intent = Intent(
                    activity,
                    com.gomdev.shader.ShaderViewActivity::class.java
                )
                startActivity(intent)
            }
        return builder.create()
    }

    private fun saveSelectedShaderInfo(which: Int) {
        val context = ShaderContext.getInstance()!!
        val mShaderInfos = context.getShaderInfoList()

        val info = mShaderInfos[which]

        context.setSavedShaderInfo(info)
    }

    companion object {
        internal const val CLASS = "ShaderListDialog"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
