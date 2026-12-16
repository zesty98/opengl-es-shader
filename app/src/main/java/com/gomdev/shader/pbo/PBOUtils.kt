package com.gomdev.shader.pbo

import android.opengl.GLES20
import android.opengl.GLES30

import com.gomdev.gles.GLESShader
import com.gomdev.gles.GLESUtils
import com.gomdev.gles.GLESVertexInfo

/**
 * Created by gomdev on 15. 4. 9..
 */
object PBOUtils {

    internal fun createGridPlane(`object`: PBOObject): GLESVertexInfo {

        val left = `object`.getX().toFloat()
        val right = left + `object`.getWidth()
        val top = `object`.getY().toFloat()
        val bottom = top - `object`.getHeight()
        val z = 0.0f

        val vertex = floatArrayOf(
                left, bottom, z,
                right, bottom, z,
                left, top, z,
                right, top, z
        )

        val vertexInfo = GLESVertexInfo()

        val shader = `object`.getShader()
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

    internal fun createLineVertexInfo(shader: GLESShader,
                                      x: Float, y: Float, width: Float, height: Float,
                                      numOfObjectInWidth: Int, numOfObjectInHeight: Int,
                                      gridSize: Int): GLESVertexInfo {
        val left = x
        val right = x + width
        val top = y
        val bottom = y - height
        val z = 0.0f

        val numOfVertex = (numOfObjectInWidth - 1) * 2 + (numOfObjectInHeight - 1) * 2
        val position = FloatArray(numOfVertex * 3)

        var i = 0
        while (i < (numOfObjectInHeight - 1)) {
            position[i * 6 + 0] = left
            position[i * 6 + 1] = top - gridSize * (i + 1)
            position[i * 6 + 2] = 0f

            position[i * 6 + 3] = right
            position[i * 6 + 4] = top - gridSize * (i + 1)
            position[i * 6 + 5] = 0f
            i++
        }

        var j = 0
        while (j < (numOfObjectInWidth - 1)) {
            position[i * 6 + 0] = left + gridSize * (j + 1)
            position[i * 6 + 1] = top
            position[i * 6 + 2] = 0f

            position[i * 6 + 3] = left + gridSize * (j + 1)
            position[i * 6 + 4] = bottom
            position[i * 6 + 5] = 0f
            i++
            j++
        }

        val vertexInfo = GLESVertexInfo()

        vertexInfo.setBuffer(shader.getPositionAttribIndex(), position, 3)

        vertexInfo.setRenderType(GLESVertexInfo.RenderType.DRAW_ARRAYS)
        vertexInfo.setPrimitiveMode(GLESVertexInfo.PrimitiveMode.LINES)

        return vertexInfo
    }

    internal fun createScreenVertexInfo(shader: GLESShader,
                                        x: Float, y: Float, width: Float, height: Float): GLESVertexInfo {
        val left = x
        val right = x + width
        val top = y
        val bottom = y - height
        val z = 0.0f

        val vertex = floatArrayOf(
                left, bottom, z,
                right, bottom, z,
                right, top, z,
                left, top, z
        )

        val vertexInfo = GLESVertexInfo()

        vertexInfo.setBuffer(shader.getPositionAttribIndex(), vertex, 3)

        vertexInfo.setRenderType(GLESVertexInfo.RenderType.DRAW_ARRAYS)
        vertexInfo.setPrimitiveMode(GLESVertexInfo.PrimitiveMode.LINE_LOOP)

        return vertexInfo
    }

    internal fun isInScreen(`object`: PBOObject, screenWidth: Float, screenHeight: Float): Boolean {
        val isInScreen = false

        val left = `object`.getX().toFloat()
        val right = left + `object`.getWidth()
        val top = `object`.getY().toFloat()
        val bottom = top - `object`.getHeight()

        this.isInScreen(left, right, bottom, top, screenWidth, screenHeight)

        return isInScreen
    }

    internal fun isInScreen(left: Float, right: Float, bottom: Float, top: Float,
                            screenWidth: Float, screenHeight: Float): Boolean {
        var isInScreen = false

        val screenLeft = -screenWidth * 0.5f
        val screenRight = screenWidth * 0.5f
        val screenTop = screenHeight * 0.5f
        val screenBottom = -screenHeight * 0.5f

        if (left < screenRight && right > screenLeft
                && top > screenBottom && bottom < screenTop) {
            isInScreen = true
        }

        return isInScreen
    }

    internal fun createTexture(`object`: PBOObject) {
        val ids = IntArray(1)

        GLES30.glGenTextures(1, ids, 0)
        val textureID = ids[0]
        `object`.setTextureID(textureID)

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureID)
        GLESUtils.checkGLError("glBindTexture()")

        val width = `object`.getWidth()
        val height = `object`.getHeight()
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, width, height, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        GLESUtils.checkGLError("glTexImage2D()")

        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)

        GLESUtils.checkGLError("glTexParameteri()")

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

        GLESUtils.checkGLError("glBindTexture() ")
    }

    internal fun destroyTexture(`object`: PBOObject) {
        val textureID = `object`.getTextureID()

        if (GLES30.glIsTexture(textureID)) {
            val ids = intArrayOf(
                    textureID
            )
            GLES30.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
            GLES30.glDeleteTextures(1, ids, 0)
        }
    }
}
