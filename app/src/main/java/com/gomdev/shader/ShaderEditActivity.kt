package com.gomdev.shader

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.Toast

import androidx.fragment.app.FragmentActivity

import com.gomdev.gles.GLESFileUtils

class ShaderEditActivity : FragmentActivity(), Ad {

    private lateinit var mEditView: EditText

    private var mShaderSource: String? = null

    // shader_edit 은 common_main 의 PlaceholderFragment 가 setContentView() 안에서 inflate 하는
    // fragment_shader_edit 에 있다.
    @SuppressLint("MissingInflatedId")
    public override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)

        if (icicle != null) {
            ShaderUtils.restoreShaderContext(icicle)
        }

        setContentView(R.layout.common_main)
        ShaderUtils.applyWindowInsetsPadding(this)

        mEditView = findViewById(R.id.shader_edit)

        mShaderSource = ShaderUtils.getShaderSource(this)

        mEditView.setText(mShaderSource)

        val savedShaderInfo = ShaderContext.getInstance()!!.getSavedShaderInfo()
        actionBar!!.title = savedShaderInfo!!.mTitle
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        ShaderUtils.saveShaderContext(outState)
    }

    override fun getLayoutID(): Int {
        return R.layout.fragment_shader_edit
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu; this adds items to the action bar if it is present.
        menuInflater.inflate(R.menu.shader_edit_options, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.save) {
            if (!GLESFileUtils.isExternalStorageWritable()) {
                Toast.makeText(
                    this, "SDCard is not available",
                    Toast.LENGTH_SHORT
                ).show()
                return false
            }

            val context = ShaderContext.getInstance()!!
            val savedFileName = context.getSavedShaderInfo()!!.mFilePath

            GLESFileUtils.write(savedFileName!!, mEditView.text.toString())

            Toast.makeText(this, savedFileName + " Saved", Toast.LENGTH_SHORT)
                .show()

            this.finish()

            return true
        }
        return super.onOptionsItemSelected(item)
    }

    companion object {
        internal const val CLASS = "ShaderEditActivity"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
