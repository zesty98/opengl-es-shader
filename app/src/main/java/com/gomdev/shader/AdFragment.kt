package com.gomdev.shader

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup

import androidx.fragment.app.Fragment

import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView

class AdFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view: View?

        if (ShaderConfig.ENABLE_AD) {
            view = inflater.inflate(R.layout.fragment_ad, container, false)
        } else {
            view = inflater.inflate(R.layout.fragment_dummy, container, false)
        }

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (ShaderConfig.ENABLE_AD) {
            val mAdView = view.findViewById<AdView>(R.id.adView)
            val adRequest = AdRequest.Builder()
                .build()
            mAdView.loadAd(adRequest)
        }
    }

    companion object {
        internal const val CLASS = "AdFragment"
        internal const val TAG = ShaderConfig.TAG + "_" + CLASS
        internal const val DEBUG = ShaderConfig.DEBUG
    }
}
