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

package com.gomdev.shader.textRendering

import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.MotionEvent

import com.gomdev.shader.R
import com.gomdev.shader.SampleActivity

class TextRenderingActivity : SampleActivity() {
    private var mRenderer: TextRenderingRenderer? = null

    override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)

        mRenderer = TextRenderingRenderer(this)
        mView = findViewById<GLSurfaceView>(R.id.sample_surfaceview)
        mRenderer!!.setSurfaceView(mView)

        setGLESVersion()

        mView.setEGLConfigChooser(8, 8, 8, 8, 16, 0)

        mView.setRenderer(mRenderer)
        mView.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY)
    }

    override fun onResume() {
        super.onResume()
        mView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mView.onPause()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {

        if (mRenderer == null) {
            return super.onTouchEvent(event)
        }

        val x = event.x
        val y = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> mRenderer!!.touchDown(x, y)
            MotionEvent.ACTION_UP -> mRenderer!!.touchUp(x, y)
            MotionEvent.ACTION_MOVE -> mRenderer!!.touchMove(x, y)
        }

        return super.onTouchEvent(event)
    }

    companion object {
        internal const val CLASS = "TextRenderingActivity"
        internal const val TAG = TextRenderingConfig.TAG + "_" + CLASS
        internal const val DEBUG = TextRenderingConfig.DEBUG
    }
}
