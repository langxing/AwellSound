package com.awell.app.model;

import android.content.Context;

import com.awell.app.R;
import com.awell.app.utils.LogUtil;
import com.awell.kpslibrary.Constant;
import com.awell.kpslibrary.module.AwellAudio;

import java.util.Arrays;

public class ApsData {

    private static ApsData apsData = null;

    private int[] apsFreqSend; //实际频率
    /**
     * 底部Q值增益
     */
    private float[] apsQ;
    private int[] apsGainRange; //增益范围
    private int apsGain;//增益
    private int defaultGain = 20;
    /**
     * 用户模式选择
     * 标准-爵士-流行-...
     */
    private int[][] typeValue;
    public int[] apsFreq = {60, 80, 100, 120, 500, 1000, 1500, 2500, 7500, 10000, 12500, 15000};
    public static int gainRange = 10;
    public static int gainMax = 38;
    public static int gainMin = 0;
    private int[] typeId = {R.array.aps_default, R.array.aps_normal, R.array.aps_jazz, R.array.aps_pop,
            R.array.aps_rock, R.array.aps_classical, R.array.aps_bass, R.array.aps_treble};
    /**
     * Q值范围
     */
    public static float[] apsQRange;

    public static ApsData getInstance() {
        if (apsData == null)
            apsData = new ApsData();
        return apsData;
    }

    private ApsData() {}

    public int getApsGain() {
        return apsGain;
    }

    public void setApsGain(int apsGain) {
        this.apsGain = apsGain;
    }

    //    [20, 31, 50, 80, 125, 200, 315, 500, 800, 1250, 2000, 3150, 5000, 8000, 12500, 20000]
    public int[] getApsFreqSend() {
        if (apsFreqSend == null) {
            apsFreqSend = AwellAudio.getIntParameter(Constant.IAUDIOCONTROL.CMD.GETBANDS.code, null);
            if (apsFreqSend == null || apsFreqSend.length != DefaultData.apsFreqSend.length) {
                apsFreqSend = DefaultData.apsFreqSend.clone();
            }
        }
        return apsFreqSend;
    }

    public float[] getApsQ() {
        if (apsQ == null) {
            int[] freq = getApsFreqSend();
            LogUtil.i(Arrays.toString(freq));
            apsQ = new float[freq.length];
            float[] apsQDef;
            for (int i = 0; i < freq.length; i++) {
                apsQDef = AwellAudio.getFloatParameter(Constant.IAUDIOCONTROL.CMD.GETCURQFACTORREAR.code, String.valueOf(freq[i]));
                if (apsQDef != null && apsQDef.length > 0) {
                    apsQ[i] = apsQDef[0] == 0f ? 1.7f : apsQDef[0];
                }
            }
        }
        return apsQ;
    }

    public int[] getApsGainRange(int size) {
        if (apsGainRange == null) {
            apsGainRange = new int[size];
            int[] apsGainRange1;
            for (int i = 0; i < size; i++) {
                apsGainRange1 = AwellAudio.getIntParameter(Constant.IAUDIOCONTROL.CMD.GETBANDLEVELRANGE.code, String.valueOf(apsFreqSend[i]));
                LogUtil.i("apsGainRange1 = " + Arrays.toString(apsGainRange1));
                if (apsGainRange1 != null && apsGainRange1.length > 1) {
                    apsGainRange[i] = apsGainRange1[1] - apsGainRange1[0];
                    gainRange = apsGainRange[i];
//                    gainMax = apsGainRange1[1];
//                    gainMin = apsGainRange1[0];
                }
            }
        }
        return apsGainRange;
    }

    public void getApsQRange(int size) {
        if (apsQRange == null) {
            for (int i = 0; i < size; i++) {
                apsQRange = AwellAudio.getFloatParameter(Constant.IAUDIOCONTROL.CMD.GETQFACTORRANGE.code, String.valueOf(apsFreqSend[i]));
                LogUtil.i("apsQRange = " + Arrays.toString(apsQRange));
            }
            if (apsQRange == null)
                apsQRange = DefaultData.apsQRange.clone();
        }
    }

    /**
     * 各 EQ 模式对应的低音/高音原始进度值（0 ~ gainMax）
     */
    public static int[] getTypeLowHigh(Context context, int type) {
        switch (type) {
            case 1: // 标准
                return new int[]{14, 14};
            case 2: // 爵士
                return new int[]{4, 28};
            case 3: // 流行
                return new int[]{20, 19};
            case 4: // 摇滚
                return new int[]{28, 24};
            case 5: // 古典
                return new int[]{26, 14};
            case 8: // 轻柔
                return new int[]{10, 8};
            case 9: // 迪斯科
                return new int[]{28, 25};
            case 6: // 低音
            case 7: { // 高音
                int[] data = context.getResources().getIntArray(
                        type == 6 ? R.array.aps_bass : R.array.aps_treble);
                int size = DefaultData.apsFreqSend.length;
                if (data == null || data.length < size) {
                    return null;
                }
                // 用户模式只有2位数字是真正有效的，所以取第一段、第二段结尾数字
                return new int[]{data[(size / 2) - 1], data[size - 1]};
            }
            default:
                return null;
        }
    }

    public int[][] getTypeValue(Context context) {
        if (typeValue != null)
            return typeValue;
        String[] typeStrings = context.getResources().getStringArray(R.array.dsp_aps_type);
        int i, j;
        int size = typeStrings.length;
        typeValue = new int[size][apsFreq.length];
        for (i = 0; i < size; i++) {
            typeValue[i] = context.getResources().getIntArray(typeId[i]);
            for (j = 0; j < apsFreq.length; j++) {
                // 20是默认值
                typeValue[i][j] = gainMax - defaultGain;
            }
        }
        return typeValue;
    }

    public interface DefaultData {
        int[] apsFreqSend = {60, 80, 100, 120, 500, 1000, 1500, 2500, 7500, 10000, 12500, 15000};
        int[] surroundRange = {21};
        float[] apsQRange = {0.7f, 1.7f, 2.7f, 3.7f, 4.7f, 5.7f, 6.7f};
        int[] soundRange = {0, 79};
        int[] apsFreqFilter = {0, 25, 31, 40, 50, 63, 80, 100, 125, 160, 200, 250};
    }
}
