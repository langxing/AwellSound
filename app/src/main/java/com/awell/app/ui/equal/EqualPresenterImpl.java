package com.awell.app.ui.equal;

import com.awell.app.R;
import com.awell.app.model.ApsData;
import com.awell.app.utils.EqConverter;
import com.awell.app.utils.LogUtil;

import java.util.Arrays;

public class EqualPresenterImpl extends Contract.EqualPresenter {

    // 预设统一以 12 段数组为源，c50 皮肤下再用 EqConverter 转成 32 段，
    // 不再单独维护一套 32 段预设数组，保证两边波形保持一致。
    private static final int[] DEFAULT_ARRAY_IDS = {
            R.array.aps_default,
            R.array.aps_normal,
            R.array.aps_jazz,
            R.array.aps_pop,
            R.array.aps_rock,
            R.array.aps_classical,
            R.array.aps_bass,
            R.array.aps_treble,
            R.array.aps_soft,
            R.array.aps_disco
    };

    @Override
    public void initData() {
        int[] targetFreq = ApsData.getInstance().getApsFreq();
        // 只依据本次拿到的 targetFreq 判断是否需要转换，避免与 SkinConfig 的二次读取产生竞态
        boolean convertTo32 = targetFreq.length != ApsData.DefaultData.apsFreqSend.length;
        int[][] dataArray = new int[DEFAULT_ARRAY_IDS.length][];
        for (int i = 0; i < DEFAULT_ARRAY_IDS.length; i++) {
            int[] array = mContext.getResources().getIntArray(DEFAULT_ARRAY_IDS[i]);
            if (array == null) {
                array = new int[ApsData.DefaultData.apsFreqSend.length];
                Arrays.fill(array, ApsData.DEFAULT_BAND_GAIN);
            }
            if (convertTo32 && array.length == ApsData.DefaultData.apsFreqSend.length) {
                array = EqConverter.resample(
                        ApsData.DefaultData.apsFreqSend, array, targetFreq, true);
            }
            dataArray[i] = array;
        }
        for (int i = 0; i < dataArray.length; i++) {
            int[] a = dataArray[i];
            LogUtil.i("equal initData[" + i + "] = " + (a == null ? "null" : "len=" + a.length + " " + Arrays.toString(a)));
        }
        mView.setData(dataArray);
    }

}
