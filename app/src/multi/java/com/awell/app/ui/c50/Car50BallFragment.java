package com.awell.app.ui.c50;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;

import com.awell.app.R;
import com.awell.app.databinding.C50FragmentBallBinding;
import com.awell.app.ui.SoundFragment;
import com.awell.app.utils.SkinConfig;

public class Car50BallFragment extends SoundFragment{
    private int mSkin = 0;
    private C50FragmentBallBinding mBinding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        if (mContentView == null) {
            mContentView = inflater.inflate(R.layout.c50_fragment_ball, container, false);
        }
        mBinding = C50FragmentBallBinding.bind(mContentView);
        return mContentView;
    }

    @Override
    protected void setBallBg(ImageView view, boolean flag) {
        view.setImageAlpha(flag ? 128 : 255);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        int uiType = SkinConfig.uiType();
        mSkin = (uiType == SkinConfig.CAR_50 || uiType == SkinConfig.LAMBORGHINI
                || uiType == SkinConfig.BLACK|| uiType == SkinConfig.PURPLE_BLACK)
                ? uiType : SkinConfig.GONGBAN;
        if (mSkin == SkinConfig.PURPLE_BLACK) {
            initPurpleBlack();
        }
    }

    private void initPurpleBlack() {

        // 左侧tab
        mBinding.tvDriveLeft.setTextColor(Color.WHITE);
        mBinding.tvDriveRight.setTextColor(Color.WHITE);
        mBinding.tvDriveCenter.setTextColor(Color.WHITE);
        mBinding.tvDriveRear.setTextColor(Color.WHITE);
        mBinding.tvDriveUser1.setTextColor(Color.WHITE);
        mBinding.tvDriveUser2.setTextColor(Color.WHITE);

        mBinding.tvDriveLeft.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.pb_ic_driver, 0, 0, 0);
        mBinding.tvDriveRight.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.pb_ic_drive_right, 0, 0, 0);
        mBinding.tvDriveCenter.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.pb_ic_drive_center, 0, 0, 0);
        mBinding.tvDriveRear.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.pb_ic_drive_rear, 0, 0, 0);
        mBinding.tvDriveUser1.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.pb_ic_drive_user1, 0, 0, 0);
        mBinding.tvDriveUser2.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.pb_ic_drive_user2, 0, 0, 0);

        mBinding.btnDriveLeft.setBackgroundResource(R.drawable.purpleblack_selector_mode_bg);
        mBinding.btnDriveRight.setBackgroundResource(R.drawable.purpleblack_selector_mode_bg);
        mBinding.btnDriveCenter.setBackgroundResource(R.drawable.purpleblack_selector_mode_bg);
        mBinding.btnDriveRear.setBackgroundResource(R.drawable.purpleblack_selector_mode_bg);
        mBinding.btnDriveUser1.setBackgroundResource(R.drawable.purpleblack_selector_mode_bg);
        mBinding.btnDriveUser2.setBackgroundResource(R.drawable.purpleblack_selector_mode_bg);

        mBinding.ivDriveLeft.setImageResource(R.drawable.pb_selector_group_bg);
        mBinding.ivDriveRight.setImageResource(R.drawable.pb_selector_group_bg);
        mBinding.ivDriveCenter.setImageResource(R.drawable.pb_selector_group_bg);
        mBinding.ivDriveRear.setImageResource(R.drawable.pb_selector_group_bg);
        mBinding.ivDriveUser1.setImageResource(R.drawable.pb_selector_group_bg);
        mBinding.ivDriveUser2.setImageResource(R.drawable.pb_selector_group_bg);

        // 响度开关
        mBinding.layoutLoudnessSwitch.setBackgroundResource(R.drawable.purpleblack_selector_mode_bg);
        mBinding.tvLoudness.setTextColor(Color.WHITE);
        mBinding.sbLoudness.setThumbResource(R.drawable.pb_switch_button);
        mBinding.sbLoudness.setTrackResource(R.drawable.pb_selector_loudness_switch);

        // 声场位置及焦点
        mBinding.ivPosition.setImageResource(R.drawable.purpleblack_selector_mode_bg);
        mBinding.tvFocus.setBackgroundResource(R.drawable.pb_focus_bg);
        mBinding.tvFocus.setTextColor(Color.WHITE);

        // 上下左右箭头
        mBinding.dspSoundUp.setImageResource(R.drawable.pb_arrow_up);
        mBinding.dspSoundDown.setImageResource(R.drawable.pb_arrow_down);
        mBinding.dspSoundLeft.setImageResource(R.drawable.pb_arrow_left);
        mBinding.dspSoundRight.setImageResource(R.drawable.pb_arrow_right);

        // 车身与声浪图
        mBinding.ivChair.setBackgroundResource(R.drawable.pb_c50_ic_sound_car);
        mBinding.apsCarBall.setBackgroundResource(R.drawable.pb_c50_fg_soundwave);

        // 恢复默认
        ViewCompat.setBackgroundTintList(mBinding.ivRest, null);
        mBinding.tvDefault.setTextColor(Color.WHITE);
        mBinding.tvDefault.setBackgroundResource(R.drawable.purpleblack_selector_mode_bg);
    }

}
