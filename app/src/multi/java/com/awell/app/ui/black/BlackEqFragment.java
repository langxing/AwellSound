package com.awell.app.ui.black;

import android.os.Bundle;
import android.os.SystemProperties;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.awell.app.R;
import com.awell.app.ui.equal.SoundEqualFragment;

/**
 * 黑色风格 EQ：沿用公版布局，只把 seekbar 换成黑色皮肤的资源。
 */
public class BlackEqFragment extends SoundEqualFragment {
    private String ui;
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ui = SystemProperties.get("ro.product.manufacturer.ui", "");
        super.onViewCreated(view, savedInstanceState);
    }

    @Override
    protected int getSeekBarItemLayoutRes() {
        return R.layout.black_layout_item_seekbar;
    }

    @Override
    protected boolean isShowLogo() {
        if (ui != null && ui.toUpperCase().contains("UI4")) {
            return true;
        }
        return super.isShowLogo();
    }

}
