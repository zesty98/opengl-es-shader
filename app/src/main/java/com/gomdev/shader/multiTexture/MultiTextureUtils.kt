package com.gomdev.shader.multiTexture

import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESVertexInfo

/**
 * Created by gomdev on 15. 4. 21..
 */
object MultiTextureUtils {
    private const val CLASS = "MultiTextureUtils"
    private const val TAG = MultiTextureConfig.TAG + "_" + CLASS
    private const val DEBUG = MultiTextureConfig.DEBUG

    fun createObject(
        shader: GLESShader,
        x: Float, y: Float,
        width: Float, height: Float
    ): GLESVertexInfo {

        val left = x
        val right = x + width
        val top = y
        val bottom = y - height
        val z = 0f

        val vertex = floatArrayOf(
            left, bottom, z,
            right, bottom, z,
            left, top, z,
            right, top, z
        )

        val vertexInfo = GLESVertexInfo()

        vertexInfo.setBuffer(shader.getPositionAttribIndex(), vertex, 3)

        val texCoord = floatArrayOf(
            0f, 1f,
            1f, 1f,
            0f, 0f,
            1f, 0f
        )

        vertexInfo.setBuffer(shader.getTexCoordAttribIndex(), texCoord, 2)

        vertexInfo.setRenderType(GLESVertexInfo.RenderType.DRAW_ARRAYS)
        vertexInfo.setPrimitiveMode(GLESVertexInfo.PrimitiveMode.TRIANGLE_STRIP)

        return vertexInfo
    }
}
