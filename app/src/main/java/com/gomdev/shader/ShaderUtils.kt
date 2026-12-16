package com.gomdev.shader

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.View

import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

import com.gomdev.gles.GLESFileUtils
import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVertexInfo

import java.io.BufferedReader
import java.io.File
import java.io.FileNotFoundException
import java.io.FileReader
import java.io.IOException

object ShaderUtils {
    internal const val CLASS = "ShaderUtils"
    internal const val TAG = ShaderConfig.TAG + "_" + CLASS
    internal const val DEBUG = ShaderConfig.DEBUG

    private const val CPU_FILE = "/proc/cpuinfo"

    /**
     * targetSdk 35 이상이면 Android 15 부터 창이 화면 전체(edge-to-edge)에 그려져 콘텐츠가 액션바와
     * 시스템 바 뒤에 깔린다. 콘텐츠 영역에 inset 만큼 padding 을 줘 예전처럼 그 안쪽에 배치한다.
     * 액션바가 있는 창은 위쪽 inset 에 액션바 높이가 포함돼 온다. 키보드가 올라오면 그 높이만큼 아래를 줄인다.
     */
    fun applyWindowInsetsPadding(activity: Activity) {
        val content = activity.findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(content) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
                        or WindowInsetsCompat.Type.displayCutout()
                        or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
    }

    fun getSavedFilePath(
        context: Context, prefix: String?,
        shaderTitle: String?
    ): String {
        val file = context.getExternalFilesDir(null)
        val builder = StringBuilder(file!!.absolutePath)
        builder.append(File.separatorChar)
        builder.append(prefix)
        builder.append("_")
        builder.append(shaderTitle)
        builder.append(".dat")

        return builder.toString()
    }

    fun getShaderSource(context: Context): String {
        val shaderContext = ShaderContext.getInstance()!!
        val savedShaderInfo = shaderContext.getSavedShaderInfo()

        val savedFileName = savedShaderInfo!!.mFilePath!!
        var shaderSource: String? = null
        val file = File(savedFileName)
        if (file.exists()) {
            shaderSource = GLESFileUtils.read(savedFileName)
        } else {
            val shaderResID = savedShaderInfo.mResID
            shaderSource = GLESUtils
                .getStringFromResource(context, shaderResID)
        }

        // gles 2.0 의 setShaderSource 는 null 을 받지 않는다. 파일을 읽지 못하면 빈 소스를 넘겨
        // 컴파일이 실패하게 한다. 1.02 에 null 을 넘겼을 때처럼 load() 가 false 를 돌려줘 오류 화면이 뜬다.
        return shaderSource ?: ""
    }

    fun getShaderSource(context: Context, i: Int): String {
        val shaderContext = ShaderContext.getInstance()!!

        val shaderInfos = shaderContext.getShaderInfoList()
        val shaderInfo = shaderInfos[i]

        val savedFileName = shaderInfo.mFilePath!!
        var shaderSource: String? = null
        val file = File(savedFileName)
        if (file.exists()) {
            shaderSource = GLESFileUtils.read(savedFileName)
        } else {
            val shaderResID = shaderInfo.mResID
            shaderSource = GLESUtils
                .getStringFromResource(context, shaderResID)
        }

        return shaderSource ?: ""
    }

    fun getFragmentShaderSource(context: Context, i: Int): String {
        val shaderContext = ShaderContext.getInstance()!!

        val shaderInfos = shaderContext.getShaderInfoList()
        val shaderInfo = shaderInfos[i]

        val savedFileName = shaderInfo.mFilePath!!
        var shaderSource: String? = null
        val file = File(savedFileName)
        if (file.exists()) {
            shaderSource = GLESFileUtils.read(savedFileName)
        } else {
            val shaderResID = shaderInfo.mResID
            shaderSource = GLESUtils
                .getStringFromResource(context, shaderResID)
        }

        return shaderSource ?: ""
    }

    fun restoreShaderContext(icicle: Bundle) {
        var context = ShaderContext.getInstance()
        if (context == null) {
            context = ShaderContext.newInstance()
        }

        val prefShaderInfoList = context.getShaderInfoList()
        val shaderInfoList = ArrayList<ShaderInfo>()

        val savedShaderInfoList = BundleCompat.getParcelableArrayList(
            icicle, ShaderConfig.STATE_SHADER_INFO, ShaderInfo::class.java
        )

        val size = savedShaderInfoList!!.size
        for (i in 0 until size) {
            shaderInfoList.add(savedShaderInfoList[i])
        }
        context.setShaderInfoList(shaderInfoList)
        prefShaderInfoList.clear()

        context.setSampleName(icicle.getString(ShaderConfig.STATE_SAMPLE_NAME))
        context.setNumOfShaders(icicle.getInt(ShaderConfig.STATE_NUM_OF_SHADER))
        context.setSavedShaderInfo(
            BundleCompat.getParcelable(
                icicle, ShaderConfig.STATE_SAVED_SHADER_INFO, ShaderInfo::class.java
            )
        )
        context.setShowInfo(icicle.getBoolean(ShaderConfig.STATE_SHOW_INFO))
        context.setShowFPS(icicle.getBoolean(ShaderConfig.STATE_SHOW_FPS))
        context.setUseGLES30(icicle.getBoolean(ShaderConfig.STATE_USE_GLES30))
        context.setExtensions(icicle.getString(ShaderConfig.STATE_EXTENSIONS))
    }

    fun saveShaderContext(outState: Bundle) {
        val context = ShaderContext.getInstance()!!
        outState.putParcelableArrayList(
            ShaderConfig.STATE_SHADER_INFO,
            context.getShaderInfoList()
        )
        outState.putString(
            ShaderConfig.STATE_SAMPLE_NAME,
            context.getSampleName()
        )
        outState.putInt(
            ShaderConfig.STATE_NUM_OF_SHADER,
            context.getNumOfShaders()
        )
        outState.putParcelable(
            ShaderConfig.STATE_SAVED_SHADER_INFO,
            context.getSavedShaderInfo()
        )
        outState.putBoolean(ShaderConfig.STATE_SHOW_INFO, context.showInfo())
        outState.putBoolean(ShaderConfig.STATE_SHOW_FPS, context.showFPS())
        outState.putBoolean(ShaderConfig.STATE_USE_GLES30, context.useGLES30())
        outState.putString(
            ShaderConfig.STATE_EXTENSIONS,
            context.getExtensions()
        )
    }

    fun getCPUInfo(infos: Array<String>): Map<String, String>? {
        val cpuInfos: MutableMap<String, String> = HashMap()
        val fstream: FileReader = try {
            FileReader(CPU_FILE)
        } catch (e: FileNotFoundException) {
            Log.e(TAG, "Could not read " + CPU_FILE)
            return null
        }

        val `in` = BufferedReader(fstream, 500)
        try {
            while (true) {
                val line = `in`.readLine() ?: break
                for (str in infos) {
                    if (line.indexOf(str) >= 0) {
                        val index = line.indexOf(":")
                        cpuInfos[str] = line.substring(index + 2)
                    }
                }
            }
        } catch (e: IOException) {
            Log.e("readMem", e.toString())
        } finally {
            try {
                `in`.close()
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }

        return cpuInfos
    }

    fun createPlane(
        shader: GLESShader,
        x: Float, y: Float,
        width: Float, height: Float,
        useNormal: Boolean, useTexCoord: Boolean, useColor: Boolean,
        useIndex: Boolean, red: Float, green: Float, blue: Float
    ): GLESVertexInfo {

        val left = x
        val right = x + width
        val top = y
        val bottom = y - height
        val z = 0.0f

        val vertex = floatArrayOf(
            left, bottom, z,
            right, bottom, z,
            left, top, z,
            right, top, z
        )

        val vertexInfo = GLESVertexInfo()

        vertexInfo.setBuffer(shader.positionAttribIndex, vertex, 3)

        if (useTexCoord) {
            val texCoord = floatArrayOf(
                0f, 1f,
                1f, 1f,
                0f, 0f,
                1f, 0f
            )

            vertexInfo.setBuffer(shader.texCoordAttribIndex, texCoord, 2)
        }

        if (useNormal) {
            val normal = floatArrayOf(
                0f, 0f, 1f,
                0f, 0f, 1f,
                0f, 0f, 1f,
                0f, 0f, 1f
            )

            vertexInfo.setBuffer(shader.normalAttribIndex, normal, 3)
        }

        if (useColor) {
            val color = floatArrayOf(
                red, green, blue, 1f,
                red, green, blue, 1f,
                red, green, blue, 1f,
                red, green, blue, 1f,
            )

            vertexInfo.setBuffer(shader.colorAttribIndex, color, 4)
        }

        if (useIndex) {
            val index = shortArrayOf(
                0, 1, 2,
                2, 1, 3
            )

            vertexInfo.setIndexBuffer(index)

            vertexInfo.renderType = GLESVertexInfo.RenderType.DRAW_ELEMENTS
            vertexInfo.primitiveMode = GLESVertexInfo.PrimitiveMode.TRIANGLES
        } else {
            vertexInfo.renderType = GLESVertexInfo.RenderType.DRAW_ARRAYS
            vertexInfo.primitiveMode = GLESVertexInfo.PrimitiveMode.TRIANGLE_STRIP
        }

        return vertexInfo
    }
}
