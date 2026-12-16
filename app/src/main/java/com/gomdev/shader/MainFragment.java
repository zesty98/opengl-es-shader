package com.gomdev.shader;

import android.app.Activity;
import android.content.Context;
import androidx.fragment.app.Fragment;
import android.util.Log;

public abstract class MainFragment extends Fragment {
    static final String CLASS = "MainFragment";
    static final String TAG = ShaderConfig.TAG + "_" + CLASS;
    static final boolean DEBUG = ShaderConfig.DEBUG;

    private Activity mActivity = null;

    @Override
    public void onDestroy() {
        if (DEBUG) {
            Log.d(TAG, "onDestroy() " + this);
        }
        super.onDestroy();
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);

        if (DEBUG) {
            Log.d(TAG, "onAttach() " + this);
        }

        mActivity = (Activity) context;
        ((MainActivity) context).setCurrentFragment(getFragmentPosition(), this);
    }

    @Override
    public void onDetach() {
        if (DEBUG) {
            Log.d(TAG, "onDestroy() " + this);
        }

        if (mActivity != null) {
            ((MainActivity) mActivity).setCurrentFragment(getFragmentPosition(),
                    this);
        }

        super.onDetach();
    }

    abstract int getFragmentPosition();

}
