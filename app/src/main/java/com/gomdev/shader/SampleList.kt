package com.gomdev.shader

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ListView

import com.gomdev.gles.GLESConfig
import com.gomdev.gles.GLESConfig.Version
import com.gomdev.gles.GLESContext
import com.gomdev.shader.coloredPointAdv.ColoredPointAdvActivity
import com.gomdev.shader.coloredPointAdv.ColoredPointAdvConfig
import com.gomdev.shader.coloredPointBasic.ColoredPointBasicConfig
import com.gomdev.shader.coloredPointBlending.ColoredPointBlendingConfig
import com.gomdev.shader.coloredRectangle.ColoredRectangleConfig
import com.gomdev.shader.coloredTriangle.ColoredTriangleConfig
import com.gomdev.shader.compressedTexture.CompressedTextureConfig
import com.gomdev.shader.cubemapAdv.CubemapAdvConfig
import com.gomdev.shader.cubemapBasic.CubemapBasicConfig
import com.gomdev.shader.galleryIcon.GalleryIconActivity
import com.gomdev.shader.galleryIcon.GalleryIconConfig
import com.gomdev.shader.galleryIntro.GalleryIntroActivity
import com.gomdev.shader.galleryIntro.GalleryIntroConfig
import com.gomdev.shader.instancedRendering.IRConfig
import com.gomdev.shader.instancedRendering2.IR2Config
import com.gomdev.shader.mipmap.MipmapConfig
import com.gomdev.shader.multiLighting.MultiLightingConfig
import com.gomdev.shader.multiTexture.MultiTextureConfig
import com.gomdev.shader.pbo.PBOActivity
import com.gomdev.shader.pbo.PBOConfig
import com.gomdev.shader.perFragmentLighting.PFLConfig
import com.gomdev.shader.perVertexLighting.PVLConfig
import com.gomdev.shader.shaderIcon.ShaderIconActivity
import com.gomdev.shader.shaderIcon.ShaderIconConfig
import com.gomdev.shader.textRendering.TextRenderingActivity
import com.gomdev.shader.textRendering.TextRenderingConfig
import com.gomdev.shader.texturedCube.TexturedCubeConfig
import com.gomdev.shader.texturedPointAdv.TexturedPointAdvConfig
import com.gomdev.shader.texturedPointBasic.TexturedPointBasicConfig
import com.gomdev.shader.texturedRectangle.TexturedRectangleConfig
import com.gomdev.shader.transformFeedback.TransformFeedbackActivity
import com.gomdev.shader.transformFeedback.TransformFeedbackConfig

class SampleList(context: Context) {

    private val mContext: Context = context
    private val mSamples = ArrayList<SampleInfo>()

    private var mVersion = Version.GLES_20

    internal fun setupSampleInfos() {
        mSamples.clear()

        val pref = mContext.getSharedPreferences(
            ShaderConfig.PREF_NAME, 0
        )
        val useGLES30 = pref.getBoolean(
            ShaderConfig.PREF_USE_GLES_30,
            GLESConfig.DEFAULT_GLES_VERSION == Version.GLES_30
        )

        if (useGLES30) {
            GLESContext.getInstance().setVersion(Version.GLES_30)
            mVersion = Version.GLES_30
        } else {
            GLESContext.getInstance().setVersion(Version.GLES_20)
            mVersion = Version.GLES_20
        }

        setupColoredTriangle()
        setupColoredPlane()
        setupTexturePlane()
        setupTextureCube()
        setupMultiTexture()
        setupShaderIcon()
        setupGalleryIcon()
        setupGalleryIntro()
        setupMipmap()
        setupPVL()
        setupPFL()
        setupMultiLighting()
        setupColoredPointBasic()
        setupColoredPointAdv()
        setupTexturedPointBasic()
        setupTexturedPointAdv()
        setupColoredPointBlending()
        setupCubemap()
        setupCubemapAdv()
        // setupOQ(version);
        setupIR()
        setupIR2()
        setupCompressedTexture()
        setupTransformFeedback()
        setupPBO()
//        setupTextRendering(version);
        // setupWhitehole(version);

        if (DEBUG) {
            Log.d(TAG, "onCreate() Samples")
            for (sampleInfo in mSamples) {
                Log.d(TAG, "\t " + sampleInfo.mSampleName)
            }
        }
    }

    private fun setupIR() {
        val info = SampleInfo()
        info.mSampleName = IRConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.instancedRendering.IRActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.pfl_color_20_vs,
                R.raw.pfl_color_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "IR 20 VS",
                "IR 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.ir_30_vs,
                R.raw.pfl_color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "IR 30 VS",
                "IR 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupIR2() {
        val info = SampleInfo()
        info.mSampleName = IR2Config.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.instancedRendering2.IR2Activity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.ir2_20_vs,
                R.raw.pfl_color_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "IR2 20 VS",
                "IR2 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.ir2_30_vs,
                R.raw.pfl_color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "IR2 30 VS",
                "IR2 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupTexturePlane() {
        val info = SampleInfo()
        info.mSampleName = TexturedRectangleConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            com.gomdev.shader.texturedRectangle.TexturedRectangleActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_20_vs,
                R.raw.texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Texture Rectangle 20 VS",
                "Texture Rectangle 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_30_vs,
                R.raw.texture_30_fs,
            )

            info.mShaderTitle = arrayOf(
                "Texture Rectangle 30 VS",
                "Texture Rectangle 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupTextureCube() {
        val info = SampleInfo()
        info.mSampleName = TexturedCubeConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            com.gomdev.shader.texturedCube.TexturedCubeActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_20_vs,
                R.raw.texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Texture Cube 20 VS",
                "Texture Cube 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_30_vs,
                R.raw.texture_30_fs,
            )

            info.mShaderTitle = arrayOf(
                "Texture Cube 30 VS",
                "Texture Cube 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupMultiTexture() {
        val info = SampleInfo()
        info.mSampleName = MultiTextureConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            com.gomdev.shader.multiTexture.MultiTextureActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.multi_texture_20_vs,
                R.raw.multi_texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Multi-Texture 20 VS",
                "Multi-Rectangle 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.multi_texture_30_vs,
                R.raw.multi_texture_30_fs,
            )

            info.mShaderTitle = arrayOf(
                "Multi-Rectangle 30 VS",
                "Multi-Rectangle 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupMipmap() {
        val info = SampleInfo()
        info.mSampleName = MipmapConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.mipmap.MipmapActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_20_vs,
                R.raw.texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Mipmapping 20 VS",
                "Mipmapping 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_30_vs,
                R.raw.texture_30_fs,
            )

            info.mShaderTitle = arrayOf(
                "Mipmaping 30 VS",
                "Mipampping 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupColoredTriangle() {
        val info = SampleInfo()
        info.mSampleName = ColoredTriangleConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.coloredTriangle.ColoredTriangleActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.color_20_vs,
                R.raw.color_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Colored Triangle 20 VS",
                "Colored Triangle 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.color_30_vs,
                R.raw.color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Colored Triangle 30 VS",
                "Colored Triangle 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupColoredPlane() {
        val info = SampleInfo()
        info.mSampleName = ColoredRectangleConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            com.gomdev.shader.coloredRectangle.ColoredRectangleActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.color_20_vs,
                R.raw.color_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Colored Rectangle 20 VS",
                "Colored Rectangle 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.color_30_vs,
                R.raw.color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Colored Rectangle 30 VS",
                "Colored Rectangle 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupColoredPointBasic() {
        val info = SampleInfo()
        info.mSampleName = ColoredPointBasicConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            com.gomdev.shader.coloredPointBasic.ColoredPointBasicActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.point_color_20_vs,
                R.raw.color_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Colored Point 20 VS",
                "Colored Point 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.point_color_30_vs,
                R.raw.color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Colored Point 30 VS",
                "Colored Point 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupColoredPointAdv() {
        val info = SampleInfo()
        info.mSampleName = ColoredPointAdvConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            ColoredPointAdvActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.point2_color_20_vs,
                R.raw.point2_color_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Colored Point 20 VS",
                "Colored Point 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.point2_color_30_vs,
                R.raw.point2_color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Colored Point 30 VS",
                "Colored Point 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupTexturedPointBasic() {
        val info = SampleInfo()
        info.mSampleName = TexturedPointBasicConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            com.gomdev.shader.texturedPointBasic.TexturedPointBasicActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.point_texture_20_vs,
                R.raw.point_texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Textured Point 20 VS",
                "Textured Point 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.point_texture_30_vs,
                R.raw.point_texture_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Textured Point 30 VS",
                "Textured Point 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupTexturedPointAdv() {
        val info = SampleInfo()
        info.mSampleName = TexturedPointAdvConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            com.gomdev.shader.texturedPointAdv.TexturedPointAdvActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.point2_texture_20_vs,
                R.raw.point2_texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Textured Point 20 VS",
                "Textured Point 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.point2_texture_30_vs,
                R.raw.point2_texture_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Textured Point 30 VS",
                "Textured Point 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupColoredPointBlending() {
        val info = SampleInfo()
        info.mSampleName = ColoredPointBlendingConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            com.gomdev.shader.coloredPointBlending.ColoredPointBlendingActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.point_cs_20_vs,
                R.raw.custom_point_c_20_fs,
                R.raw.color_20_vs,
                R.raw.color_20_fs
            )

            info.mShaderTitle = arrayOf(
                "Colored Point 20 VS",
                "Colored Point 20 FS",
                "Cube 20 VS",
                "Cube 20 FS"
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.point_cs_30_vs,
                R.raw.custom_point_c_30_fs,
                R.raw.color_30_vs,
                R.raw.color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Colored Point 30 VS",
                "Colored Point 30 FS",
                "Cube 30 VS",
                "Cube 30 FS"
            )
        }

        mSamples.add(info)
    }

    private fun setupShaderIcon() {
        val info = SampleInfo()
        info.mSampleName = ShaderIconConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            ShaderIconActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.color_20_vs,
                R.raw.color_20_fs,
                R.raw.texture_20_vs,
                R.raw.texture_20_fs
            )

            info.mShaderTitle = arrayOf(
                "Object 20 VS",
                "Object 20 FS",
                "BG 20 VS",
                "BG 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.color_30_vs,
                R.raw.color_30_fs,
                R.raw.texture_30_vs,
                R.raw.texture_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Object 30 VS",
                "Object 30 FS",
                "BG 30 VS",
                "BG 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupGalleryIcon() {
        val info = SampleInfo()
        info.mSampleName = GalleryIconConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            GalleryIconActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.color_20_vs,
                R.raw.color_20_fs,
                R.raw.texture_20_vs,
                R.raw.texture_20_fs
            )

            info.mShaderTitle = arrayOf(
                "Object 20 VS",
                "Object 20 FS",
                "BG 20 VS",
                "BG 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.color_30_vs,
                R.raw.color_30_fs,
                R.raw.texture_30_vs,
                R.raw.texture_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Object 30 VS",
                "Object 30 FS",
                "BG 30 VS",
                "BG 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupGalleryIntro() {
        val info = SampleInfo()
        info.mSampleName = GalleryIntroConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            GalleryIntroActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.gallery_intro_20_vs,
                R.raw.gallery_intro_20_fs
            )

            info.mShaderTitle = arrayOf(
                "Gallery Intro 20 VS",
                "Gallery Intro 20 FS"
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.gallery_intro_20_vs,
                R.raw.gallery_intro_20_fs
            )

            info.mShaderTitle = arrayOf(
                "Gallery Intro 20 VS",
                "Gallery Intro 20 FS"
            )
        }

        mSamples.add(info)
    }

    private fun setupPVL() {
        val info = SampleInfo()
        info.mSampleName = PVLConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.perVertexLighting.PVLActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.pvl_color_20_vs,
                R.raw.pvl_color_20_fs
            )

            info.mShaderTitle = arrayOf(
                "Per Vertex Lighting 20 VS",
                "Per Vertex Lighting 20 FS"
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.pvl_color_30_vs,
                R.raw.pvl_color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Per Vertex Lighting 30 VS",
                "Per Vertex Lighting 30 FS"
            )
        }

        mSamples.add(info)
    }

    private fun setupCubemap() {
        val info = SampleInfo()
        info.mSampleName = CubemapBasicConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.cubemapBasic.CubemapBasicActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.cubemap_texture_20_vs,
                R.raw.cubemap_texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Cubemap 20 VS",
                "Cubemap 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.cubemap_texture_30_vs,
                R.raw.cubemap_texture_30_fs,
            )

            info.mShaderTitle = arrayOf(
                "Cubemap 30 VS",
                "Cubemap 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupCubemapAdv() {
        val info = SampleInfo()
        info.mSampleName = CubemapAdvConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.cubemapAdv.CubemapAdvActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.cubemap2_texture_20_vs,
                R.raw.cubemap2_texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Cubemap 20 VS",
                "Cubemap 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.cubemap2_texture_30_vs,
                R.raw.cubemap2_texture_30_fs,
            )

            info.mShaderTitle = arrayOf(
                "Cubemap 30 VS",
                "Cubemap 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupPFL() {
        val info = SampleInfo()
        info.mSampleName = PFLConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.perFragmentLighting.PFLActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.pfl_color_20_vs,
                R.raw.pfl_color_20_fs
            )

            info.mShaderTitle = arrayOf(
                "Per Fragment Lighting 20 VS",
                "Per Fragment Lighting 20 FS"
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.pfl_color_30_vs,
                R.raw.pfl_color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Per Fragment Lighting 30 VS",
                "Per Fragment Lighting 30 FS"
            )
        }

        mSamples.add(info)
    }

    // private void setupOQ() {
    // SampleInfo info = new SampleInfo();
    // info.mSampleName = OQConfig.EFFECT_NAME;
    // info.mIntent = new Intent(mContext,
    // com.gomdev.shader.occlusionQuery.OQActivity.class);
    // if (mVersion == Version.GLES_20) {
    // info.mShaderResIDs = new int[] {
    // R.raw.oq_20_vs,
    // R.raw.oq_20_fs,
    // };
    //
    // info.mShaderTitle = new String[] {
    // "Occlusion Query 20 VS",
    // "Occlusion Query 20 FS",
    // };
    // } else {
    // info.mShaderResIDs = new int[] {
    // R.raw.oq_30_vs,
    // R.raw.oq_30_fs
    // };
    //
    // info.mShaderTitle = new String[] {
    // "Occlusion Query 30 VS",
    // "Occlusion Query 30 FS",
    // };
    // }
    //
    // mSamples.add(info);
    // }

    private fun setupMultiLighting() {
        val info = SampleInfo()
        info.mSampleName = MultiLightingConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.multiLighting.MultiLightingActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.pfl_color_20_vs,
                R.raw.pfl_color_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "MultiLighting 20 VS",
                "MultiLighting 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.pfl_color_30_vs,
                R.raw.pfl_color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "MultiLighting 30 VS",
                "MultiLighting 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupCompressedTexture() {
        val info = SampleInfo()
        info.mSampleName = CompressedTextureConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            com.gomdev.shader.compressedTexture.CompressedTextureActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_20_vs,
                R.raw.texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "ComressedTexture 20 VS",
                "ComressedTexture 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_30_vs,
                R.raw.texture_30_fs
            )

            info.mShaderTitle = arrayOf(
                "ComressedTexture 30 VS",
                "ComressedTexture 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupTransformFeedback() {
        val info = SampleInfo()
        info.mSampleName = TransformFeedbackConfig.EFFECT_NAME
        info.mIntent = Intent(
            mContext,
            TransformFeedbackActivity::class.java)
        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.point2_color_20_vs,
                R.raw.transformfeedback_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Transform feedback 20 VS",
                "Transform feedback 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.transformfeedback_30_vs,
                R.raw.transformfeedback_30_fs
            )

            info.mShaderTitle = arrayOf(
                "Transform feedback 30 VS",
                "Transform feedback 30 FS",
            )
        }

        mSamples.add(info)
    }

    private fun setupPBO() {
        val info = SampleInfo()
        info.mSampleName = PBOConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            PBOActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_20_vs,
                R.raw.texture_20_fs,
                R.raw.pbo_color_20_vs,
                R.raw.pbo_color_20_fs
            )

            info.mShaderTitle = arrayOf(
                "PBO 20 VS",
                "PBO 20 FS",
                "Red line 20 VS",
                "Red line 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_30_vs,
                R.raw.texture_30_fs,
                R.raw.pbo_color_30_vs,
                R.raw.pbo_color_30_fs
            )

            info.mShaderTitle = arrayOf(
                "PBO 30 VS",
                "PBO 30 FS",
                "Red line 30 VS",
                "Red line 30 FS"
            )
        }

        mSamples.add(info)
    }

    private fun setupTextRendering() {
        val info = SampleInfo()
        info.mSampleName = TextRenderingConfig.EFFECT_NAME
        info.mIntent = Intent(mContext,
            TextRenderingActivity::class.java)

        if (mVersion == Version.GLES_20) {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_20_vs,
                R.raw.texture_20_fs,
            )

            info.mShaderTitle = arrayOf(
                "Texture Rectangle 20 VS",
                "Texture Rectangle 20 FS",
            )
        } else {
            info.mShaderResIDs = intArrayOf(
                R.raw.texture_30_vs,
                R.raw.texture_30_fs,
            )

            info.mShaderTitle = arrayOf(
                "Texture Rectangle 30 VS",
                "Texture Rectangle 30 FS",
            )
        }

        mSamples.add(info)
    }

    // private void setupWhitehole() {
    // SampleInfo info = new SampleInfo();
    // info.mSampleName = WhiteholeConfig.EFFECT_NAME;
    // info.mIntent = new Intent(mContext,
    // com.gomdev.shader.whitehole.WhiteholeActivity.class);
    // if (mVersion == Version.GLES_20) {
    // info.mShaderResIDs = new int[] {
    // R.raw.whitehole_20_vs,
    // R.raw.whitehole_20_fs,
    // };
    //
    // info.mShaderTitle = new String[] {
    // "Whitehole 20 VS",
    // "Whitehole 20 FS",
    // };
    // } else {
    // info.mShaderResIDs = new int[] {
    // R.raw.whitehole_30_vs,
    // R.raw.whitehole_30_fs
    // };
    //
    // info.mShaderTitle = new String[] {
    // "Whitehole 30 VS",
    // "Whitehole 30 FS",
    // };
    // }
    //
    // mSamples.add(info);
    // }

    internal fun makeSampleList() {
        val sampleList = ArrayList<String>()
        for (i in 0 until mSamples.size) {
            val info = mSamples[i]
            val sampleTitle = (i + 1).toString() + ". " + info.mSampleName
            sampleList.add(sampleTitle)
        }

        if (DEBUG) {
            Log.d(TAG, "onCreate() string list")

            for (str in sampleList) {
                Log.d(TAG, "\t Item=" + str)
            }
        }

        val adapter = ArrayAdapter<String>(
            mContext,
            android.R.layout.simple_list_item_1, sampleList
        )

        val list = (mContext as Activity)
            .findViewById<ListView>(R.id.list)
        list.adapter = adapter
        list.onItemClickListener = mItemClickListener
    }

    internal fun getTitleList(): ArrayList<String> {
        val sampleList = ArrayList<String>()
        for (i in 0 until mSamples.size) {
            val info = mSamples[i]
            val sampleTitle = (i + 1).toString() + ". " + info.mSampleName
            sampleList.add(sampleTitle)
        }

        if (DEBUG) {
            Log.d(TAG, "onCreate() string list")

            for (str in sampleList) {
                Log.d(TAG, "\t Item=" + str)
            }
        }

        return sampleList
    }

    private val mItemClickListener = AdapterView.OnItemClickListener { parent, _, position, _ ->
        val sampleName = parent.getItemAtPosition(position).toString()

        val info = getSampleInfo(sampleName)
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
                mContext, info.mSampleName, title
            )
            context.setShaderInfo(
                info.mSampleName, info.mShaderTitle[i],
                info.mShaderResIDs[i], savedFileName
            )
        }

        if (DEBUG) {
            Log.d(TAG, "onItemClick() item=" + sampleName)
        }
        (mContext as Activity).startActivity(info.mIntent)
    }

    internal fun getSampleInfo(sampleName: String): SampleInfo? {
        for (sampleInfo in mSamples) {
            val index = sampleName.indexOf(' ')
            val name = sampleName.substring(index + 1)
            if (name.compareTo(sampleInfo.mSampleName) == 0) {
                return sampleInfo
            }
        }

        return null
    }

    companion object {
        internal const val CLASS = "SampleList"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
