package com.gomdev.shader

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView

import androidx.fragment.app.FragmentActivity

class ShaderViewActivity : FragmentActivity(), Ad {

    private lateinit var mTextView: TextView
    private var mShaderSource: String? = null

    // shader_view 는 common_main 의 PlaceholderFragment 가 setContentView() 안에서 inflate 하는
    // fragment_shader_view 에 있다.
    @SuppressLint("MissingInflatedId")
    public override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)

        if (icicle != null) {
            ShaderUtils.restoreShaderContext(icicle)
        }

        setContentView(R.layout.common_main)
        ShaderUtils.applyWindowInsetsPadding(this)

        mTextView = findViewById(R.id.shader_view)

        val savedShaderInfo = ShaderContext.getInstance()!!.getSavedShaderInfo()
        actionBar!!.title = savedShaderInfo!!.mTitle
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        ShaderUtils.saveShaderContext(outState)
    }

    override fun getLayoutID(): Int {
        return R.layout.fragment_shader_view
    }

    override fun onStart() {
        super.onStart()

        mShaderSource = ShaderUtils.getShaderSource(this)

        mTextView.text = mShaderSource
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.shader_view_options, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val intent = Intent(
            this,
            com.gomdev.shader.ShaderEditActivity::class.java
        )
        if (item.itemId == R.id.edit) {
            startActivity(intent)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    companion object {
        internal const val CLASS = "ShaderViewActivity"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
