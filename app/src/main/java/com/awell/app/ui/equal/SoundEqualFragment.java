package com.awell.app.ui.equal;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.awell.app.BuildConfig;
import com.awell.app.R;
import com.awell.app.model.ApsData;
import com.awell.app.utils.ApsStation;
import com.awell.app.utils.EqConverter;
import com.awell.app.utils.LogUtil;
import com.awell.app.utils.ToolClass;
import com.awell.app.view.InteractiveWaveView;
import com.awell.kpslibrary.Constant;
import com.awell.kpslibrary.module.AwellAudio;
import com.h6ah4i.android.widget.verticalseekbar.VerticalSeekBar;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;

public class SoundEqualFragment extends Fragment implements Contract.EqualView {
    protected final ArrayList<Integer> list = new ArrayList<>();
    protected View mContentView;
    private ImageView ivLogo;
    protected ViewGroup layoutSeekbar;
    protected InteractiveWaveView waveview;
    /**
     * apsGain:当前seekbar的值
     * apsFreq:底部HZ显示值
     */
    protected int[] apsGain, apsFreq;
    protected int mCurrentType = 0;
    protected int gainMax = 0;
    private int[] mUserGain;
    protected int[][] mDataArray;
    protected boolean isInit = false;
    private Contract.EqualPresenter mPresenter;
    private SharedPreferences sp;
    // 12 段和 32 段（c50）使用不同的数据库行，切换皮肤时数据互不影响
    private int mGainDbName = ApsStation.NAME_GAIN;
    private int mCustomGainDbName = ApsStation.NAME_GAIN_CUSTOM;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        if (mContentView == null) {
            mContentView = inflater.inflate(R.layout.fragment_sound_equal, container, false);
        }
        return mContentView;
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LogUtil.i("FLAVOR:" + BuildConfig.FLAVOR);
        ivLogo = mContentView.findViewById(R.id.iv_logo);
        waveview = mContentView.findViewById(R.id.waveview);
        layoutSeekbar = mContentView.findViewById(R.id.layout_seekbar);
        if (isShowLogo()) {
            ivLogo.setVisibility(View.VISIBLE);
        } else {
            ivLogo.setVisibility(View.GONE);
        }
        int gridW = requireContext().getResources().getDisplayMetrics().widthPixels;
        // 2. 画渐变
        waveview.setWaveFillGradient(new int[] {Color.parseColor("#0036FF"),
                Color.parseColor("#00FF5A"),
                Color.parseColor("#C5CF20")}, 0, gridW);
        waveview.setOnGainChange((index, progress) -> {
            try {
                int bandIndex = getBandIndexFromWave(index);
                int localIndex = bandIndex - getSeekBarStartIndex(getBandCount());
                if (localIndex >= 0 && localIndex < layoutSeekbar.getChildCount()) {
                    View seekbarLayout = layoutSeekbar.getChildAt(localIndex);
                    if (seekbarLayout != null) {
                        VerticalSeekBar seekBar = seekbarLayout.findViewById(R.id.seekbar);
                        if (seekBar != null) {
                            seekBar.setProgress(progress);
                        }
                    }
                }
                if (bandIndex >= 0 && bandIndex < list.size()) {
                    setDataView(bandIndex, progress, false);
                }
            } catch (Exception e) {
                LogUtil.e("onGainChange："+ e.getMessage());
            }
            return null;
        });
        initData();
    }

    @SuppressLint("SetTextI18n")
    protected void initData() {
        sp = requireContext().getSharedPreferences("eq_gain", Context.MODE_PRIVATE);
        int[] apsGainRange = null;
        try {
            apsGainRange = AwellAudio.getIntParameter(Constant.IAUDIOCONTROL.CMD.GETBANDLEVELRANGE.code, null);
        }catch (Exception e){
            LogUtil.e("Exception = " + e);
        }
        if (apsGainRange == null){
            LogUtil.e("apsGainRange is null");
            apsGainRange = ToolClass.apsGainRange.clone();
        }

        if (apsGainRange.length > 1) {
            LogUtil.i("apsGainRange[0] = " + apsGainRange[0] + " apsGainRange[1] = " + apsGainRange[1]);
            gainMax = apsGainRange[1] - apsGainRange[0];
        }
        waveview.setMaxGain(gainMax);
        mPresenter = new EqualPresenterImpl();
        mPresenter.setContext(requireContext());
        mPresenter.setView(this);
        mPresenter.initData();
    }

    /**
     * 是否显示 logo。默认保持各 flavor 原来的 BuildConfig.showLogo 行为，
     * multi 等运行期换肤的变体可以按皮肤覆盖。
     */
    protected boolean isShowLogo() {
        return BuildConfig.showLogo;
    }

    /**
     * EQ seekbar 子项的布局。默认使用公版布局，
     * car_50 等皮肤可以覆盖成自己的布局。
     */
    protected int getSeekBarItemLayoutRes() {
        return R.layout.layout_item_seekbar;
    }

    /**
     * 默认 EQ 模式：默认使用标准模式（1）。
     */
    protected int getDefaultTypePosition() {
        return 1;
    }

    /**
     * 当前皮肤显示的总段数。
     */
    protected int getBandCount() {
        if (apsFreq != null) {
            return apsFreq.length;
        }
        return ApsData.getInstance().getApsFreq().length;
    }

    /**
     * 当前页显示的 seekbar 起始下标，默认不分页。
     */
    protected int getSeekBarStartIndex(int total) {
        return 0;
    }

    /**
     * 当前页显示的 seekbar 结束下标（不包含），默认不分页。
     */
    protected int getSeekBarEndIndex(int total) {
        return total;
    }

    /**
     * 波形图点击下标映射到总段数下标，默认一一对应。
     */
    protected int getBandIndexFromWave(int waveIndex) {
        return waveIndex;
    }

    /**
     * 刷新波形图数据，分页皮肤可以只传当前页的数据。
     */
    protected void updateWaveList() {
        waveview.updateList(list);
    }

    @SuppressLint("SetTextI18n")
    protected void updateSeekBar(int[] apsGain, boolean changeSeekbar) {
        layoutSeekbar.removeAllViews();
        int total = getBandCount();
        int start = Math.max(0, getSeekBarStartIndex(total));
        int end = Math.min(total, getSeekBarEndIndex(total));
        for (int i = start; i < end; i++) {
            View view = LayoutInflater.from(requireContext()).inflate(getSeekBarItemLayoutRes(), null);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.MATCH_PARENT);
            layoutParams.weight = 1;
            view.setLayoutParams(layoutParams);
            layoutSeekbar.addView(view);
            VerticalSeekBar seekBar = view.findViewById(R.id.seekbar);
            TextView tvValue = view.findViewById(R.id.tv_value);
            TextView tvHz = view.findViewById(R.id.tv_hz);
            int gain = apsGain != null && i < apsGain.length ? apsGain[i] : 0;
            seekBar.setMax(gainMax);
            seekBar.setProgress(gain);
            tvValue.setText("" + (gain - gainMax/2));
            if (apsFreq != null && i < apsFreq.length) {
                int apsHz = apsFreq[i];
                if (apsHz < 1000) {
                    tvHz.setText(apsFreq[i] + "Hz");
                } else {
                    float hzValue = new BigDecimal(apsHz).divide(new BigDecimal(1000), 1, RoundingMode.DOWN)
                            .floatValue();
                    tvHz.setText(hzValue + "kHz");
                }
            }
            seekBar.setEnabled(changeSeekbar);
            waveview.setNeedIntercept(changeSeekbar);
            waveview.setEnabled(changeSeekbar);
            if (changeSeekbar) {
                setSeekbarListener(seekBar, i);
            }
        }
    }

    private void setSeekbarListener(SeekBar seekBar, int index) {
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    LogUtil.i("type = " + mCurrentType + " ---- index = " + index + " ---- progress = " + progress);
                    setDataView(index, progress, true);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
    }

    /**
     * 设置增益
     *
     * @param index
     * @param progress
     */
    @SuppressLint("SetTextI18n")
    protected void setDataView(int index, int progress, boolean updateWaveView) {
        if (index < 0 || index >= list.size()) {
            return;
        }
        int total = getBandCount();
        list.set(index, progress);
        if (index >= total/2) {
            // 高音
            mUserGain[1] = progress;
            ToolClass.setTrebleGain(requireContext(), progress);
        } else {
            // 低音
            mUserGain[0] = progress;
            ToolClass.setBassGain(requireContext(), progress);
        }
        LogUtil.d("type = " + mCurrentType + " index = " + index + " progress = " + progress + " userGain = " + Arrays.toString(mUserGain));
        if (updateWaveView) {
            updateWaveList();
        }
        saveGain(index, progress);
        int high = 0;
        if (index >= total/2) {
            high = 1;
        }
        saveGain(mCurrentType, high, progress);
        int localIndex = index - getSeekBarStartIndex(total);
        if (localIndex >= 0 && layoutSeekbar.getChildCount() > localIndex) {
            View itemView = layoutSeekbar.getChildAt(localIndex);
            TextView tvValue = itemView.findViewById(R.id.tv_value);
            tvValue.setText("" + (progress - gainMax/2));
        }
        ApsStation.updateApsInDb(requireContext(), index, progress, mCustomGainDbName);
        if (mCurrentType == 0 && isDualBandSupported()) {
            int[] currentGain = new int[list.size()];
            for (int i = 0; i < currentGain.length; i++) {
                currentGain[i] = list.get(i);
            }
            syncOtherCustomGainRows(currentGain, total);
        }
    }

    private boolean isDualBandSupported() {
        return "multi".equals(BuildConfig.FLAVOR);
    }

    private int getC50BandCount() {
        return ApsData.getInstance().c50ApsFreq.length;
    }

    private int[] getFreqByBandCount(int bandCount) {
        if (bandCount == getC50BandCount()) {
            return ApsData.getInstance().c50ApsFreq;
        }
        return ApsData.DefaultData.apsFreqSend;
    }

    private int[] convertGainArray(int[] gain, int targetCount) {
        if (gain == null) {
            return null;
        }
        if (gain.length == targetCount) {
            return gain;
        }
        int[] srcFreq = getFreqByBandCount(gain.length);
        int[] dstFreq = getFreqByBandCount(targetCount);
        return EqConverter.resample(srcFreq, gain, dstFreq, true);
    }

    private int getGainRowName(int bandCount) {
        return bandCount == getC50BandCount()
                ? ApsStation.NAME_GAIN_C50 : ApsStation.NAME_GAIN;
    }

    private int getCustomGainRowName(int bandCount) {
        return bandCount == getC50BandCount()
                ? ApsStation.NAME_GAIN_CUSTOM_C50 : ApsStation.NAME_GAIN_CUSTOM;
    }

    /**
     * 把当前段数的自定义数组转换后同步到另一种段数的行，替换掉旧的独立数组，
     * 保证 12 段和 32 段皮肤下的用户自定义波形保持一致。
     */
    private void syncOtherCustomGainRows(int[] currentGain, int currentCount) {
        if (currentGain == null) {
            return;
        }
        int otherCount = currentCount == getC50BandCount()
                ? ApsData.DefaultData.apsFreqSend.length : getC50BandCount();
        int[] otherGain = convertGainArray(currentGain, otherCount);
        if (otherGain == null) {
            return;
        }
        Context context = requireContext();
        ApsStation.saveApsGainInDb(context, otherGain, getGainRowName(otherCount));
        ApsStation.saveApsGainInDb(context, otherGain, getCustomGainRowName(otherCount));
    }

    /**
     * 初始化/切换皮肤时，补齐缺失的镜像行；另一种段数的数据已经存在时保持不动，
     * 避免把 32 段细节经过 12 段往返转换后丢失。
     */
    private void initCustomGainRows(int[] currentGain, int currentCount, boolean currentMissing,
                                    int[] otherGain, int otherCount) {
        Context context = requireContext();
        if (currentMissing) {
            ApsStation.saveApsGainInDb(context, currentGain, getGainRowName(currentCount));
            ApsStation.saveApsGainInDb(context, currentGain, getCustomGainRowName(currentCount));
        } else {
            // 当前自定义行已有数据，保证镜像增益行与之一致
            ApsStation.saveApsGainInDb(context, currentGain, getGainRowName(currentCount));
        }
        if (otherGain == null) {
            int[] converted = convertGainArray(currentGain, otherCount);
            if (converted != null) {
                ApsStation.saveApsGainInDb(context, converted, getGainRowName(otherCount));
                ApsStation.saveApsGainInDb(context, converted, getCustomGainRowName(otherCount));
            }
        } else {
            ApsStation.saveApsGainInDb(context, otherGain, getGainRowName(otherCount));
        }
    }

    public void setType(int position) {
        setType(position, true);
    }

    /**
     * 设置当前模式
     */
    public void setType(int position, boolean send) {
        LogUtil.i("position = " + position);
        // 数据还没从 presenter 回调回来时（例如子类在 initData 里提前调用），直接忽略，
        // 等 setData(int[][]) 里再按保存的模式初始化，避免 mDataArray 为 null 崩溃
        if (mDataArray == null || position < 0 || position >= mDataArray.length) {
            LogUtil.e("setType skipped: mDataArray is not ready, position = " + position);
            return;
        }
        mCurrentType = position;
        if (position == 0) {
            int[] apsGainCustom = ApsStation.getApsGain(requireContext(), mCustomGainDbName);
            if (apsGainCustom == null) {
                apsGainCustom = mDataArray[position];
            }
            setData(apsGainCustom, false, send);
        } else {
            int[] apsType = mDataArray == null ? null : mDataArray[position];
            LogUtil.i("setType position = " + position + " data = " + (apsType == null ? "null" : "len=" + apsType.length));
            setData(mDataArray[position], false, send);
        }
        ToolClass.setTypeFlag(requireContext(), position);
    }

    /**
     * 设置指定增益
     *
     * @param save
     */
    public void setData(int[] data, boolean save, boolean sendData) {
        Context context = requireContext();
        int size = getBandCount();
        // 统一转成当前皮肤段数，避免 12/32 段数据混用导致写入错行或缺失段被补 0
        int[] normalized = data;
        if (normalized == null || normalized.length != size) {
            normalized = convertGainArray(data, size);
        }
        if (normalized == null || normalized.length != size) {
            normalized = new int[size];
            Arrays.fill(normalized, ApsData.DEFAULT_BAND_GAIN);
        }
        if (save) {
            ApsStation.deleteApsInDb(context, mCustomGainDbName);
            ApsStation.insertApsToDb(context, normalized, mCustomGainDbName);
        }
        list.clear();
        if (mUserGain == null) {
            mUserGain = new int[]{ToolClass.getBassGain(requireContext()), ToolClass.getTrebleGain(requireContext())};
        }
        for (int i = 0; i < size; i++) {
            list.add(normalized[i]);
        }
        int lowGain = 0;
        int highGain = 0;
        if (mCurrentType == 0) {
            lowGain = mUserGain[0];
            highGain = mUserGain[1];
            if (sendData) {
                sendGain(lowGain, highGain);
            }
        } else {
            int[] preset = ApsData.getTypeLowHigh(context, mCurrentType);
            if (preset != null && preset.length >= 2) {
                lowGain = preset[0];
                highGain = preset[1];
                if (sendData) {
                    sendGain(lowGain, highGain);
                }
            }
        }
        if (sendData) {
            setModel(mCurrentType);
        }
        LogUtil.i("curType = " + mCurrentType + " low = " + lowGain + " high = " + highGain);
        updateSeekBar(normalized, mCurrentType == 0);
        updateWaveList();
    }

    protected void sendGain(int lowValue, int highValue) {
        if (!isInit) {
            isInit = true;
            return;
        }
        // 低音
        int[] lowGains = new int[2];
        lowGains[0] = 1;
        lowGains[1] = lowValue - gainMax / 2;
        LogUtil.d(Arrays.toString(lowGains));
        AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETBANDLEVEL.code, lowGains, 2);
        // 高音
        int[] highGains = new int[2];
        highGains[0] = 2;
        highGains[1] = highValue - gainMax / 2;
        LogUtil.i("gains = " + Arrays.toString(highGains));
        AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETBANDLEVEL.code, highGains, 2);
    }

    protected void setModel(int type) {

    }

    /**
     * 发送增益更新数据库值
     *
     * @param index
     */
    protected void saveGain(int index, int progress) {
        ApsStation.updateApsInDb(requireContext(), index, progress, mGainDbName);
        int[] gains = new int[2];
        int gainIndex = 1;
        if (index >= getBandCount()/2) {
            // 高音
            gainIndex = 2;
        }
        gains[0] = gainIndex;
        gains[1] = progress - gainMax / 2;
        LogUtil.i("gains = " + Arrays.toString(gains));
        AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETBANDLEVEL.code, gains, 2);
    }

    @Override
    public void setData(int[][] data) {
        mDataArray = data;
        int[] targetFreq = ApsData.getInstance().getApsFreq();
        boolean is32Band = targetFreq.length > ApsData.DefaultData.apsFreqSend.length;
        mGainDbName = is32Band ? ApsStation.NAME_GAIN_C50 : ApsStation.NAME_GAIN;
        mCustomGainDbName = is32Band ? ApsStation.NAME_GAIN_CUSTOM_C50 : ApsStation.NAME_GAIN_CUSTOM;
        apsFreq = AwellAudio.getIntParameter(Constant.IAUDIOCONTROL.CMD.GETBANDS.code, null);
        if (apsFreq == null || apsFreq.length != targetFreq.length){
            LogUtil.e("apsFreq is null ");
            apsFreq = targetFreq.clone();
        }
        final int typeFlag = ToolClass.getTypeFlag(requireContext());
        int position = typeFlag == -1 ? getDefaultTypePosition() : typeFlag;
        if (position < 0 || position >= mDataArray.length) {
            position = getDefaultTypePosition();
        }
        apsGain = ApsStation.getApsGain(requireContext(), mCustomGainDbName);
        LogUtil.i("apsGain = " + Arrays.toString(apsGain));
        if (isDualBandSupported()) {
            int targetCount = targetFreq.length;
            int otherCount = is32Band
                    ? ApsData.DefaultData.apsFreqSend.length : getC50BandCount();
            int otherCustomName = is32Band
                    ? ApsStation.NAME_GAIN_CUSTOM : ApsStation.NAME_GAIN_CUSTOM_C50;
            int[] otherGain = ApsStation.getApsGain(requireContext(), otherCustomName);
            boolean currentMissing = apsGain == null;
            if (currentMissing) {
                // 当前自定义行缺失但当前段数的增益行还在时，优先保留本皮肤原有数据
                int[] currentGainRow = ApsStation.getApsGain(requireContext(), mGainDbName);
                if (currentGainRow != null && currentGainRow.length == targetCount) {
                    apsGain = currentGainRow;
                } else if (otherGain != null) {
                    // 否则从另一种段数的自定义数组转换得到（32 段时默认来自 12 段数组）
                    apsGain = convertGainArray(otherGain, targetCount);
                }
                if (apsGain == null) {
                    apsGain = convertGainArray(mDataArray[0], targetCount);
                }
            }
            initCustomGainRows(apsGain, targetCount, currentMissing, otherGain, otherCount);
        } else if (apsGain == null) {
            int[] currentGainRow = ApsStation.getApsGain(requireContext(), mGainDbName);
            if (currentGainRow != null && currentGainRow.length == targetFreq.length) {
                apsGain = currentGainRow;
                ApsStation.insertApsToDb(requireContext(), apsGain, mCustomGainDbName);
            } else {
                apsGain = convertGainArray(mDataArray[0], targetFreq.length);
                ApsStation.insertApsToDb(requireContext(), apsGain, mGainDbName);
                ApsStation.insertApsToDb(requireContext(), apsGain, mCustomGainDbName);
            }
        } else if (ApsStation.getApsGain(requireContext(), mGainDbName) == null) {
            ApsStation.insertApsToDb(requireContext(), apsGain, mGainDbName);
        }
        setType(position);
    }

    private void saveGain(int type, int high, int gain) {
        sp.edit().putInt(type + "_" + high, gain).apply();
    }

}
