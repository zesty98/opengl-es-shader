package com.gomdev.shader;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;

public class PlaceholderFragment extends Fragment {
    static final String CLASS = "PlaceholderFragment";
    static final String TAG = ShaderConfig.TAG + "_" + CLASS;
    static final boolean DEBUG = ShaderConfig.DEBUG;

    private int mFragmentLayoutID = -1;

    public PlaceholderFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(mFragmentLayoutID, container,
                false);
        return rootView;
    }

    @Override
    public void onAttach(Context context) {
        mFragmentLayoutID = ((Ad) context).getLayoutID();
        super.onAttach(context);
    }
}
