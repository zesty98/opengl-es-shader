package com.gomdev.shader

import android.graphics.PixelFormat
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import android.util.Log
import android.view.View

import com.gomdev.gles.GLESUtils

class MainActivity : FragmentActivity() {

    internal inner class TabInfo(position: Int, title: String, clss: Class<*>, args: Bundle?) {
        var mPosition: Int = position
        var mTitle: String = title
        var mClass: Class<*> = clss
        var mArgs: Bundle? = args
        var mFragment: Fragment? = null
    }

    private val mTabInfos = ArrayList<TabInfo>()

    private lateinit var mTabsAdapter: TabsAdapter
    private lateinit var mViewPager: ViewPager2
    private lateinit var mSlidingTabLayout: SlidingTabLayout

    private lateinit var mView: GLSurfaceView
    private lateinit var mRenderer: DummyRenderer

    private var mIsGPUInfoUpdated = false

    private val mHandler: Handler = object : Handler(Looper.getMainLooper()) {

        override fun handleMessage(msg: Message) {
            when (msg.what) {
                REMOVE_DUMMY_GL_SURFACE -> {
                    if (DEBUG) {
                        Log.d(TAG, "handleMessage() REMOVE_DUMMY_GL_SURFACE")
                    }

                    val tabInfo = mTabInfos[TAB_DEVICEINFO_POSITION]
                    val fragment = tabInfo.mFragment as DeviceInfoFragment?
                    if (fragment != null) {
                        fragment.updateDeviceInfo()
                        mView.visibility = View.GONE
                    } else {
                        mIsGPUInfoUpdated = true
                    }
                }
                else -> {
                }
            }
        }
    }

    init {
        if (DEBUG) {
            Log.d(TAG, "MainActivity()")
        }

        createTabInfos()
    }

    private fun createTabInfos() {
        mTabInfos.clear()

        var tab = TabInfo(
            TAB_SAMPLELIST_POSITION, "Samples",
            SampleListFragment::class.java, null
        )
        mTabInfos.add(tab)
        tab = TabInfo(
            TAB_OPTIONS_POSITION, "Options",
            OptionsFragment::class.java, null
        )
        mTabInfos.add(tab)
        tab = TabInfo(
            TAB_DEVICEINFO_POSITION, "DeviceInfo",
            DeviceInfoFragment::class.java, null
        )
        mTabInfos.add(tab)
    }

    public override fun onCreate(savedInstanceState: Bundle?) {
        if (DEBUG) {
            Log.d(TAG, "onCreate()")
        }

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        ShaderUtils.applyWindowInsetsPadding(this)

        val actionBar = getActionBar()
        actionBar!!.elevation = 0f

        ShaderContext.newInstance()

        val shaderContext = ShaderContext.getInstance()!!

        val version = GLESUtils.getGLESVersion(this)
        shaderContext.setSupportedGLESVersion(version)

        setupHardwareInfo()

        setupTabs()
    }

    private fun setupHardwareInfo() {
        val pref = getSharedPreferences(
            ShaderConfig.PREF_NAME, 0
        )
        val extensions = pref
            .getString(ShaderConfig.PREF_GLES_EXTENSION, "")

        val renderer = pref
            .getString(ShaderConfig.PREF_GLES_RENDERER, "")

        val vendor = pref
            .getString(ShaderConfig.PREF_GLES_VENDOR, "")

        val version = pref
            .getString(ShaderConfig.PREF_GLES_VERSION, "")

        val hardware = pref
            .getString(ShaderConfig.PREF_CPU_HARDWARE, "")

        val architecture = pref
            .getString(ShaderConfig.PREF_CPU_ARCHITECTURE, "")

        val feature = pref
            .getString(ShaderConfig.PREF_CPU_FEATURE, "")

        if (extensions!!.compareTo("") != 0 &&
            renderer!!.compareTo("") != 0 &&
            vendor!!.compareTo("") != 0 &&
            version!!.compareTo("") != 0 &&
            hardware!!.compareTo("") != 0 &&
            architecture!!.compareTo("") != 0 &&
            feature!!.compareTo("") != 0
        ) {
            ShaderContext.getInstance()!!.setExtensions(extensions)
            ShaderContext.getInstance()!!.setRenderer(renderer)
            ShaderContext.getInstance()!!.setVendor(vendor)
            ShaderContext.getInstance()!!.setVersionStr(version)

            ShaderContext.getInstance()!!.setHardware(hardware)
            ShaderContext.getInstance()!!.setArchitecture(architecture)
            ShaderContext.getInstance()!!.setFeature(feature)

            mView = findViewById(
                R.id.glsurfaceview
            )
            mView.visibility = View.GONE
        } else {
            setupGLRendererForGPUInfo()
            getCPUInfo()
        }
    }

    private fun setupGLRendererForGPUInfo() {
        mRenderer = DummyRenderer(this)
        mRenderer.setHandler(mHandler)
        mView = findViewById(R.id.glsurfaceview)
        mView.setEGLContextClientVersion(2)
        mView.setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        mView.setRenderer(mRenderer)
        mView.setZOrderOnTop(true)
        mView.holder.setFormat(PixelFormat.TRANSLUCENT)
        mView.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
    }

    private fun getCPUInfo() {
        val infos = arrayOf(
            ShaderConfig.PREF_CPU_HARDWARE,
            ShaderConfig.PREF_CPU_ARCHITECTURE,
            ShaderConfig.PREF_CPU_FEATURE
        )
        val cpuInfos = ShaderUtils.getCPUInfo(infos)

        val pref = getSharedPreferences(
            ShaderConfig.PREF_NAME, 0
        )
        val editor = pref.edit()

        // cpu hardware
        val hardware = cpuInfos!![ShaderConfig.PREF_CPU_HARDWARE]
        ShaderContext.getInstance()!!.setHardware(hardware)

        editor.putString(ShaderConfig.PREF_CPU_HARDWARE, hardware)

        // cpu architecture
        val architecture = cpuInfos[ShaderConfig.PREF_CPU_ARCHITECTURE]
        ShaderContext.getInstance()!!.setArchitecture(architecture)

        editor.putString(ShaderConfig.PREF_CPU_FEATURE, architecture)

        // cpu feature
        val feature = cpuInfos[ShaderConfig.PREF_CPU_FEATURE]
        ShaderContext.getInstance()!!.setFeature(feature)

        editor.putString(ShaderConfig.PREF_CPU_FEATURE, feature)

        editor.commit()
    }

    private fun setupTabs() {
        mTabsAdapter = TabsAdapter(this)

        mViewPager = findViewById(R.id.pager)
        mViewPager.adapter = mTabsAdapter
        // 탭 프래그먼트는 attach 될 때 mTabInfos 에 자신을 등록하고, 탭 전환과 GPU 정보 갱신이
        // 그 참조로 호출된다. FragmentStateAdapter 는 화면 밖 프래그먼트를 제거할 수 있으므로 모든 탭을 유지한다.
        mViewPager.setOffscreenPageLimit(mTabInfos.size - 1)

        mSlidingTabLayout = findViewById(R.id.sliding_tabs)
        mSlidingTabLayout.setViewPager(mViewPager, mTabsAdapter)
        mSlidingTabLayout.setOnPageChangeCallback(MyPageChangeCallback())

        val color = getColor(R.color.selectedIndicatorColor)
        mSlidingTabLayout.setSelectedIndicatorColors(color)

        val bgColor = getColor(R.color.colorPrimary)
        mSlidingTabLayout.setBackgroundColor(bgColor)
    }

    internal fun setCurrentFragment(index: Int, fragment: Fragment) {
        if (DEBUG) {
            Log.d(TAG, "setCurrentFragment()")
        }

        mTabInfos[index].mFragment = fragment
    }

    internal inner class MyPageChangeCallback : ViewPager2.OnPageChangeCallback() {

        override fun onPageSelected(position: Int) {
            val tabInfo = mTabInfos[position]
            val fragment = tabInfo.mFragment

            when (position) {
                TAB_SAMPLELIST_POSITION -> if (fragment != null) {
                    (fragment as SampleListFragment)
                        .resetSampleList()
                }
                TAB_DEVICEINFO_POSITION -> if (mIsGPUInfoUpdated
                    && fragment != null
                ) {
                    (fragment as DeviceInfoFragment)
                        .updateDeviceInfo()
                    mView.visibility = View.GONE
                    mIsGPUInfoUpdated = false
                }
                else -> {
                }
            }
        }
    }

    inner class TabsAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity),
        SlidingTabLayout.TabTitleProvider {

        override fun createFragment(i: Int): Fragment {
            if (DEBUG) {
                Log.d(TAG + "_TabsAdapter", "createFragment() i=" + i)
            }

            val fragment: Fragment
            when (i) {
                TAB_SAMPLELIST_POSITION -> fragment = SampleListFragment()
                TAB_OPTIONS_POSITION -> fragment = OptionsFragment()
                TAB_DEVICEINFO_POSITION -> fragment = DeviceInfoFragment()
                else -> fragment = SampleListFragment()
            }

            return fragment
        }

        override fun getItemCount(): Int {
            return mTabInfos.size
        }

        override fun getPageTitle(position: Int): CharSequence {
            if (DEBUG) {
                Log.d(
                    TAG + "_TabsAdapter", "getPageTitle() position="
                            + position
                )
            }

            val tabInfo = mTabInfos[position]

            return tabInfo.mTitle
        }
    }

    companion object {
        internal const val CLASS = "MainActivity"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG

        internal const val REMOVE_DUMMY_GL_SURFACE = 100

        internal const val TAB_SAMPLELIST_POSITION = 0
        internal const val TAB_OPTIONS_POSITION = 1
        internal const val TAB_DEVICEINFO_POSITION = 2
    }
}
