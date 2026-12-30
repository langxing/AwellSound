package com.awell.app.ui.c50;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.awell.app.R;
import com.awell.app.ui.equal.SoundEqualFragment;
import com.awell.app.utils.LogUtil;
import com.awell.app.utils.SkinConfig;
import com.awell.app.utils.ToolClass;
import com.h6ah4i.android.widget.verticalseekbar.VerticalSeekBar;

import java.util.ArrayList;
import java.util.Arrays;

public class Car50EqFragment extends SoundEqualFragment implements View.OnClickListener, C50EqualizerTypeWindow.OnEqualizerTypeClickListener {
    /** 每页显示的频段数量：32 段共 2 页 */
    private static final int PAGE_SIZE = 16;
    private String[] mApsType;
    private View layoutCustom;
    private TextView tvCustom;
    private ImageView ivCustom;
    private ImageView ivPrev;
    private ImageView ivNext;
    private int mCurrentPage = 0;
    private boolean mLastChangeSeekbar = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        if (mContentView == null) {
            mContentView = inflater.inflate(R.layout.c50_fragment_eq, container, false);
        }
        return mContentView;
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        int gridW = requireContext().getResources().getDisplayMetrics().widthPixels;
        waveview.setShowVerticalLine(true);
        waveview.setShowHorizontalLine(true);
        waveview.setShowTopValue(false);
        waveview.setShowBottomValue(false);
        // car_50 浅色背景，白粒子看不清，用强调蓝
        waveview.setBackgroundResource(R.drawable.c50_shape_wave_bg);
        waveview.setParticleColor(Color.parseColor("#1769FF"));
        // car_50 不画波浪顶部描边，其他 flavor 保持默认的 true
        waveview.setShowTopOutline(false);
        waveview.setTopOffset(ToolClass.dp2px(requireContext(), 30f));
        waveview.setPaddingBottom(ToolClass.dp2px(requireContext(), 30f));
        // 渐变、网格线用 car_50 的配色覆盖父类默认样式
        // setWaveFillGradient(colors, heightPx, widthPx)：heightPx=0、widthPx=网格宽 → 左到右渐变
        waveview.setWaveFillGradient(new int[]{Color.parseColor("#C3DAFF"),
                Color.parseColor("#C0E9FF"), Color.parseColor("#D2D3FF")}, 0, gridW);
        Paint gridPaint = waveview.getGridPaint();
        // 0.5dp 在 mdpi 上只有半个像素，加上白色在浅色背景上几乎不可见
        gridPaint.setStrokeWidth(ToolClass.dp2px(requireContext(), 0.5f));
        gridPaint.setColor(Color.parseColor("#8AA2BE"));
        // 设置完主动重绘一次，避免首帧还是父类默认样式
        waveview.invalidate();

        layoutCustom = view.findViewById(R.id.layout_custom);
        tvCustom = view.findViewById(R.id.tv_custom);
        ivCustom = view.findViewById(R.id.iv_custom);
        layoutCustom.setOnClickListener(this);
        ivPrev = view.findViewById(R.id.iv_prev);
        ivNext = view.findViewById(R.id.iv_next);
        ivPrev.setOnClickListener(this);
        ivNext.setOnClickListener(this);

        // 父类已根据保存的旗标恢复当前模式到 mCurrentType
        mApsType = getResources().getStringArray(R.array.dsp_aps_type);
        if (mCurrentType < 0 || mCurrentType >= mApsType.length) {
            // 兼容历史遗留的越界模式值，避免取模式名称时数组越界
            setType(getDefaultTypePosition(), false);
        }
        tvCustom.setText(mApsType[mCurrentType]);

        if (SkinConfig.uiType() == SkinConfig.PURPLE_BLACK) {
            initPurpleBlack();
        }
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    private void initPurpleBlack() {
        // 波纹区域底部的圆角深色面板，与卡片底色区分开
        waveview.setBackgroundResource(R.drawable.pb_shape_wave_bg);
        // 显示底部频率标签（父类已预留 paddingBottom 空间）
        waveview.setShowBottomValue(false);
        waveview.setParticleColor(Color.parseColor("#F794EF"));
        waveview.getGridPaint().setColor(Color.parseColor("#3E3A4B"));
        int gridW = requireContext().getResources().getDisplayMetrics().widthPixels;
        waveview.setWaveFillGradient(new int[]{Color.parseColor("#A9C5FA"),
                Color.parseColor("#DEC0FF"), Color.parseColor("#F794EF")}, 0, gridW);
        waveview.invalidate();
        layoutCustom.setBackgroundResource(R.drawable.pb_shape_type_bg);
        tvCustom.setTextColor(Color.WHITE);
        ivCustom.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        // 紫黑皮肤下分页按钮使用专门的图标
        ivPrev.setImageResource(R.drawable.ic_c50_prev);
        ivNext.setImageResource(R.drawable.ic_c50_next);
    }

    @Override
    protected int getSeekBarStartIndex(int total) {
        int pageCount = getPageCount(total);
        int page = ((mCurrentPage % pageCount) + pageCount) % pageCount;
        return page * PAGE_SIZE;
    }

    @Override
    protected int getSeekBarEndIndex(int total) {
        int start = getSeekBarStartIndex(total);
        return Math.min(total, start + PAGE_SIZE);
    }

    @Override
    protected int getBandIndexFromWave(int waveIndex) {
        return getSeekBarStartIndex(getBandCount()) + waveIndex;
    }

    @Override
    protected void updateWaveList() {
        if (waveview == null || list.isEmpty()) {
            return;
        }
        int total = getBandCount();
        int start = Math.min(getSeekBarStartIndex(total), list.size());
        int end = Math.min(getSeekBarEndIndex(total), list.size());
        if (start >= end) {
            waveview.updateList(new ArrayList<>());
            return;
        }
        waveview.updateList(new ArrayList<>(list.subList(start, end)));
    }

    private int getPageCount(int total) {
        return Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private void updateWaveFreq() {
        if (waveview == null || apsFreq == null) {
            return;
        }
        int total = apsFreq.length;
        int start = getSeekBarStartIndex(total);
        int end = getSeekBarEndIndex(total);
        if (start >= end) {
            return;
        }
        waveview.updateFreq(Arrays.copyOfRange(apsFreq, start, end));
    }

    private void changePage(int delta) {
        int pageCount = getPageCount(getBandCount());
        if (pageCount <= 1) {
            return;
        }
        if (delta > 0 && mCurrentPage < pageCount - 1) {
            mCurrentPage++;
        } else if (delta < 0 && mCurrentPage > 0) {
            mCurrentPage--;
        } else {
            return;
        }
        updateWaveFreq();
        updateWaveList();
        if (!list.isEmpty()) {
            // 必须用 list 当前值重建 seekbar，直接用初始数组会丢失用户在当前页做过的修改
            int[] currentGain = new int[list.size()];
            for (int i = 0; i < currentGain.length; i++) {
                currentGain[i] = list.get(i);
            }
            updateSeekBar(currentGain, mLastChangeSeekbar);
        }
    }

    @Override
    protected void updateSeekBar(int[] apsGain, boolean changeSeekbar) {
        mLastChangeSeekbar = changeSeekbar;
        int pageCount = getPageCount(getBandCount());
        mCurrentPage = ((mCurrentPage % pageCount) + pageCount) % pageCount;
        super.updateSeekBar(apsGain, changeSeekbar);
        if (SkinConfig.uiType() == SkinConfig.PURPLE_BLACK) {
            applyPurpleBlackSeekBar();
        }
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    private void applyPurpleBlackSeekBar() {
        for (int i = 0; i < layoutSeekbar.getChildCount(); i++) {
            View item = layoutSeekbar.getChildAt(i);
            VerticalSeekBar seekBar = item.findViewById(R.id.seekbar);
            if (seekBar != null) {
                seekBar.setProgressDrawable(requireContext().getDrawable(R.drawable.pb_seekbar_bg));
            }
            TextView tvValue = item.findViewById(R.id.tv_value);
            if (tvValue != null) {
                tvValue.setTextColor(Color.WHITE);
            }
            TextView tvHz = item.findViewById(R.id.tv_hz);
            if (tvHz != null) {
                tvHz.setTextColor(Color.WHITE);
            }
        }
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void setData(int[][] data) {
        super.setData(data);
        LogUtil.i("freq = " + Arrays.toString(apsFreq));
    }

    @Override
    public void setData(int[] data, boolean save, boolean sendData) {
        super.setData(data, save, sendData);
        // 切换音效类型/回到第一页时同步刷新波形底部频点，避免保留上一页的频率标签
        updateWaveFreq();
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.layout_custom) {
            showTypeWindow();
        } else if (id == R.id.iv_prev) {
            changePage(-1);
        } else if (id == R.id.iv_next) {
            changePage(1);
        }
    }

    private void showTypeWindow() {
        ivCustom.setRotation(0);
        C50EqualizerTypeWindow typeWindow = new C50EqualizerTypeWindow(requireContext());
        typeWindow.setSelectedPosition(mCurrentType);
        typeWindow.setListener(this);
        typeWindow.showAsDropDown(layoutCustom, 0, 0, Gravity.START);
    }

    @Override
    protected int getSeekBarItemLayoutRes() {
        return R.layout.c50_layout_item_seekbar;
    }

    @Override
    protected boolean isShowLogo() {
        return false;
    }

    @Override
    public void onEqualizerTypeClick(int position, String type) {
        ivCustom.setRotation(180);
        tvCustom.setText(type);
        if (mCurrentType != position) {
            // 切换音效类型后回到第一页，避免停留在上一类型的第二页
            mCurrentPage = 0;
            setType(position);
        }
    }

}
