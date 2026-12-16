/*
 * Copyright (C) 2009 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.gomdev.shader

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast

import androidx.fragment.app.FragmentActivity

import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.gles.GLESFileUtils

@SuppressLint("Registered")
open class SampleActivity : FragmentActivity(), Ad {

    protected lateinit var mView: GLSurfaceView

    public override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)

        if (icicle != null) {
            ShaderUtils.restoreShaderContext(icicle)
        }

        setContentView(R.layout.common_main)
        ShaderUtils.applyWindowInsetsPadding(this)

        hideInfomation()
    }

    private fun hideInfomation() {
        val layout = findViewById<LinearLayout>(R.id.layout_info)
        layout.visibility = View.INVISIBLE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        ShaderUtils.saveShaderContext(outState)
    }

    override fun getLayoutID(): Int {
        return R.layout.fragment_sample
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.sample_options, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val id = item.itemId
        if (id == R.id.shader_list) {
            showShaderListDialog()
            return true
        } else if (id == R.id.restore) {
            showRestoreDialog()
            return true
        }

        return super.onOptionsItemSelected(item)
    }

    private fun showRestoreDialog() {
        if (isEmptySavedFile()) {
            Toast.makeText(this, "No saved shader file", Toast.LENGTH_SHORT)
                .show()
            return
        }

        hideInfomation()

        val dialog = ShaderRestoreDialog()
        dialog.show(supportFragmentManager, "restore")
    }

    private fun isEmptySavedFile(): Boolean {
        val context = ShaderContext.getInstance()!!

        val shaders = context.getShaderInfoList()
        for (shaderInfo in shaders) {
            if (GLESFileUtils.isExist(shaderInfo.mFilePath)) {
                return false
            }
        }

        return true
    }

    private fun showShaderListDialog() {
        hideInfomation()

        val dialog = ShaderListDialog()
        dialog.show(supportFragmentManager, "shaderlist")
    }

    protected fun setGLESVersion() {
        val version = GLESContext.getInstance().getVersion()
        when (version) {
            Version.GLES_20 -> mView.setEGLContextClientVersion(2)
            Version.GLES_30 -> mView.setEGLContextClientVersion(3)
            else -> mView.setEGLContextClientVersion(2)
        }
    }

    companion object {
        internal const val CLASS = "SampleActivity"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
