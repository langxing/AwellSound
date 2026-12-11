package com.awell.app.ui.black;

import com.awell.app.R;
import com.awell.app.ui.equal.SoundEqualFragment;

/**
 * 黑色风格 EQ：沿用公版布局，只把 seekbar 换成黑色皮肤的资源。
 */
public class BlackEqFragment extends SoundEqualFragment {

    @Override
    protected int getSeekBarItemLayoutRes() {
        return R.layout.black_layout_item_seekbar;
    }

    @Override
    protected boolean isShowLogo() {
        return false;
    }
}
