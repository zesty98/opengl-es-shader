/*
 * Copyright (C) 2013 The Android Open Source Project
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

import android.content.Context
import android.graphics.Typeface
import androidx.viewpager2.widget.ViewPager2
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.TextView

/**
 * To be used with ViewPager2 to provide a tab indicator component which give
 * constant feedback as to the user's scroll progress.
 * <p/>
 * To use the component, simply add it to your view hierarchy. Then in your
 * [android.app.Activity] or [androidx.fragment.app.Fragment] call
 * [setViewPager] providing it the
 * ViewPager2 this layout is being used for.
 * <p/>
 * The colors can be customized in two ways. The first and simplest is to
 * provide an array of colors via [setSelectedIndicatorColors]
 * and [setDividerColors]. The alternative is via the
 * [TabColorizer] interface which provides you complete control over which
 * color is used for any individual position.
 * <p/>
 * The views used as tabs can be customized by calling
 * [setCustomTabView], providing the layout ID of your custom
 * layout.
 */
class SlidingTabLayout : HorizontalScrollView {

    private val mContext: Context

    /**
     * Allows complete control over the colors drawn in the tab layout. Set with
     * [setCustomTabColorizer].
     */
    interface TabColorizer {

        /**
         * @return return the color of the indicator used when `position`
         * is selected.
         */
        fun getIndicatorColor(position: Int): Int

        /**
         * @return return the color of the divider drawn to the right of
         * `position`.
         */
        fun getDividerColor(position: Int): Int

    }

    /**
     * Provides the tab titles. ViewPager2 adapters have no page titles.
     */
    interface TabTitleProvider {

        fun getPageTitle(position: Int): CharSequence

    }

    private val mTitleOffset: Int

    private var mTabViewLayoutId = 0
    private var mTabViewTextViewId = 0

    private var mViewPager: ViewPager2? = null
    private val mInternalPageChangeCallback: ViewPager2.OnPageChangeCallback =
        InternalViewPagerListener()
    private var mViewPagerPageChangeCallback: ViewPager2.OnPageChangeCallback? = null

    private val mTabStrip: SlidingTabStrip

    constructor(context: Context) : this(context, null)

    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)

    constructor(context: Context, attrs: AttributeSet?, defStyle: Int) : super(context, attrs, defStyle) {
        mContext = context

        // Disable the Scroll Bar
        isHorizontalScrollBarEnabled = false
        // Make sure that the Tab Strips fills this View
        isFillViewport = true

        mTitleOffset = (TITLE_OFFSET_DIPS * resources
            .displayMetrics.density).toInt()

        mTabStrip = SlidingTabStrip(context)
        addView(mTabStrip, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    /**
     * Set the custom [TabColorizer] to be used.
     * <p/>
     * If you only require simple custmisation then you can use
     * [setSelectedIndicatorColors] and
     * [setDividerColors] to achieve similar effects.
     */
    fun setCustomTabColorizer(tabColorizer: TabColorizer?) {
        mTabStrip.setCustomTabColorizer(tabColorizer)
    }

    /**
     * Sets the colors to be used for indicating the selected tab. These colors
     * are treated as a circular array. Providing one color will mean that all
     * tabs are indicated with the same color.
     */
    fun setSelectedIndicatorColors(vararg colors: Int) {
        mTabStrip.setSelectedIndicatorColors(*colors)
    }

    /**
     * Sets the colors to be used for tab dividers. These colors are treated as
     * a circular array. Providing one color will mean that all tabs are
     * indicated with the same color.
     */
    fun setDividerColors(vararg colors: Int) {
        mTabStrip.setDividerColors(*colors)
    }

    /**
     * Set the [ViewPager2.OnPageChangeCallback] that receives the page
     * change events after this layout has updated its tab strip.
     *
     * @see ViewPager2.registerOnPageChangeCallback
     */
    fun setOnPageChangeCallback(callback: ViewPager2.OnPageChangeCallback?) {
        mViewPagerPageChangeCallback = callback
    }

    /**
     * Set the custom layout to be inflated for the tab views.
     *
     * @param layoutResId Layout id to be inflated
     * @param textViewId  id of the [TextView] in the inflated view
     */
    fun setCustomTabView(layoutResId: Int, textViewId: Int) {
        mTabViewLayoutId = layoutResId
        mTabViewTextViewId = textViewId
    }

    /**
     * Sets the associated view pager. Note that the assumption here is that the
     * pager content (number of tabs and tab titles) does not change after this
     * call has been made.
     */
    fun setViewPager(viewPager: ViewPager2?, titleProvider: TabTitleProvider) {
        mTabStrip.removeAllViews()

        if (mViewPager != null) {
            mViewPager!!.unregisterOnPageChangeCallback(mInternalPageChangeCallback)
        }

        mViewPager = viewPager
        if (viewPager != null) {
            viewPager.registerOnPageChangeCallback(mInternalPageChangeCallback)
            populateTabStrip(titleProvider)
        }
    }

    /**
     * Create a default view to be used for tabs. This is called if a custom tab
     * view is not set via [setCustomTabView].
     */
    protected fun createDefaultTabView(context: Context): TextView {
        val textView = TextView(context)
        textView.gravity = Gravity.CENTER
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, TAB_VIEW_TEXT_SIZE_SP.toFloat())
        textView.typeface = Typeface.DEFAULT_BOLD

        // Use the Theme's selectableItemBackground to ensure that the View has
        // a pressed state
        val outValue = TypedValue()
        getContext().theme.resolveAttribute(
            android.R.attr.selectableItemBackground,
            outValue, true
        )
        textView.setBackgroundResource(outValue.resourceId)

        // Enable all-caps to match the Action Bar tab style
        textView.setAllCaps(true)

        val padding = (TAB_VIEW_PADDING_DIPS * resources
            .displayMetrics.density).toInt()
        textView.setPadding(padding, padding, padding, padding)

        val colorStateList = mContext
            .getColorStateList(R.color.text_color)
        textView.setTextColor(colorStateList)

        return textView
    }

    private fun populateTabStrip(titleProvider: TabTitleProvider) {
        val itemCount = mViewPager!!.adapter!!.itemCount
        val tabClickListener: View.OnClickListener = TabClickListener()

        for (i in 0 until itemCount) {
            var tabView: View? = null
            var tabTitleView: TextView? = null

            if (mTabViewLayoutId != 0) {
                // If there is a custom tab view layout id set, try and inflate
                // it
                tabView = LayoutInflater.from(getContext()).inflate(
                    mTabViewLayoutId, mTabStrip,
                    false
                )
                tabTitleView = tabView
                    .findViewById<View>(mTabViewTextViewId) as TextView?
            }

            if (tabView == null) {
                tabView = createDefaultTabView(getContext())
            }

            if (tabTitleView == null && TextView::class.java.isInstance(tabView)) {
                tabTitleView = tabView as TextView
            }

            tabTitleView!!.text = titleProvider.getPageTitle(i)
            tabView.setOnClickListener(tabClickListener)

            mTabStrip.addView(tabView)
        }

        val defaultView = mTabStrip.getChildAt(0)
        defaultView.isSelected = true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()

        if (mViewPager != null) {
            scrollToTab(mViewPager!!.currentItem, 0)
        }
    }

    private fun scrollToTab(tabIndex: Int, positionOffset: Int) {
        val tabStripChildCount = mTabStrip.childCount
        if (tabStripChildCount == 0 || tabIndex < 0
            || tabIndex >= tabStripChildCount
        ) {
            return
        }

        val selectedChild = mTabStrip.getChildAt(tabIndex)
        if (selectedChild != null) {
            var targetScrollX = selectedChild.left + positionOffset

            if (tabIndex > 0 || positionOffset > 0) {
                // If we're not at the first child and are mid-scroll, make sure
                // we obey the offset
                targetScrollX -= mTitleOffset
            }

            scrollTo(targetScrollX, 0)
        }
    }

    private inner class InternalViewPagerListener : ViewPager2.OnPageChangeCallback() {
        private var mScrollState = 0

        override fun onPageScrolled(
            position: Int, positionOffset: Float,
            positionOffsetPixels: Int
        ) {
            val tabStripChildCount = mTabStrip.childCount
            if ((tabStripChildCount == 0) || (position < 0)
                || (position >= tabStripChildCount)
            ) {
                return
            }

            mTabStrip.onViewPagerPageChanged(position, positionOffset)

            val selectedTitle = mTabStrip.getChildAt(position)
            val extraOffset = if (selectedTitle != null)
                (positionOffset * selectedTitle.width).toInt()
            else
                0
            scrollToTab(position, extraOffset)

            if (mViewPagerPageChangeCallback != null) {
                mViewPagerPageChangeCallback!!.onPageScrolled(
                    position,
                    positionOffset,
                    positionOffsetPixels
                )
            }
        }

        override fun onPageScrollStateChanged(state: Int) {
            mScrollState = state

            if (mViewPagerPageChangeCallback != null) {
                mViewPagerPageChangeCallback!!.onPageScrollStateChanged(state)
            }
        }

        override fun onPageSelected(position: Int) {
            if (mScrollState == ViewPager2.SCROLL_STATE_IDLE) {
                mTabStrip.onViewPagerPageChanged(position, 0f)
                scrollToTab(position, 0)
            }

            if (mViewPagerPageChangeCallback != null) {
                mViewPagerPageChangeCallback!!.onPageSelected(position)
            }

            val tabStripChildCount = mTabStrip.childCount
            for (i in 0 until tabStripChildCount) {
                val title = mTabStrip.getChildAt(i)
                if (i == position) {
                    title.isSelected = true
                } else {
                    title.isSelected = false
                }
            }
        }
    }

    private inner class TabClickListener : View.OnClickListener {
        override fun onClick(v: View) {
            for (i in 0 until mTabStrip.childCount) {
                if (v === mTabStrip.getChildAt(i)) {
                    mViewPager!!.currentItem = i
                    return
                }
            }
        }
    }

    companion object {
        internal const val CLASS = "SlidingTabLayout"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG

        private const val TITLE_OFFSET_DIPS = 24
        private const val TAB_VIEW_PADDING_DIPS = 16
        private const val TAB_VIEW_TEXT_SIZE_SP = 12
    }
}
