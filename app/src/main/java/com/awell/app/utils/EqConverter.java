package com.awell.app.utils;

import com.awell.app.model.ApsData;

/**
 * 12 段与 32 段 EQ 数据互转工具。
 * <p>
 * 频率轴固定以 12 段数组为基准：32 段数据由 12 段数组按对数频率插值得到，
 * 这样同一份自定义/预设曲线在两种皮肤下画出来的波形基本一致。
 */
public final class EqConverter {

    private EqConverter() {
    }

    /**
     * 12 段增益数组转 32 段（使用平滑插值）。
     */
    public static int[] convert12To32(int[] gain12) {
        return convert12To32(gain12, true);
    }

    public static int[] convert12To32(int[] gain12, boolean useSmoothstep) {
        return resample(ApsData.DefaultData.apsFreqSend, gain12,
                ApsData.getInstance().c50ApsFreq, useSmoothstep);
    }

    /**
     * 32 段增益数组转 12 段（使用平滑插值）。
     */
    public static int[] convert32To12(int[] gain32) {
        return convert32To12(gain32, true);
    }

    public static int[] convert32To12(int[] gain32, boolean useSmoothstep) {
        return resample(ApsData.getInstance().c50ApsFreq, gain32,
                ApsData.DefaultData.apsFreqSend, useSmoothstep);
    }

    /**
     * 在对数频率轴上做重采样（支持 12→32 和 32→12 双向互转）。
     *
     * @param srcFreq       源频点数组（如 12 段或 32 段 Hz）
     * @param srcGain       源增益数组（0~28 或 -14~14 均可）
     * @param dstFreq       目标频点数组
     * @param useSmoothstep true = 余弦平滑（波浪图更圆润），false = 分段线性
     * @return 目标频点对应的增益数组，长度与 dstFreq 一致
     */
    public static int[] resample(int[] srcFreq, int[] srcGain, int[] dstFreq, boolean useSmoothstep) {
        if (dstFreq == null) {
            return new int[0];
        }
        int m = dstFreq.length;
        int[] result = new int[m];
        if (m == 0) {
            return result;
        }
        if (srcFreq == null || srcGain == null) {
            return result;
        }
        int n = Math.min(srcFreq.length, srcGain.length);
        if (n <= 0) {
            return result;
        }
        if (n == 1) {
            int value = srcGain[0];
            for (int j = 0; j < m; j++) {
                result[j] = value;
            }
            return result;
        }

        double[] logSrc = new double[n];
        for (int i = 0; i < n; i++) {
            logSrc[i] = Math.log10(Math.max(1, srcFreq[i]));
        }
        // 保证源频点单调递增；数据本身应当有序，这里做一次防御，避免除以 0
        for (int i = 1; i < n; i++) {
            if (logSrc[i] <= logSrc[i - 1]) {
                logSrc[i] = Math.nextUp(logSrc[i - 1]);
            }
        }

        for (int j = 0; j < m; j++) {
            double x = Math.log10(Math.max(1, dstFreq[j]));

            // 超出边界时直接钳位到首尾值
            if (x <= logSrc[0]) {
                result[j] = srcGain[0];
                continue;
            }
            if (x >= logSrc[n - 1]) {
                result[j] = srcGain[n - 1];
                continue;
            }

            // 找到 x 所在的区间 [logSrc[i], logSrc[i + 1]]
            int i = 0;
            while (i < n - 2 && x > logSrc[i + 1]) {
                i++;
            }

            double t = (x - logSrc[i]) / (logSrc[i + 1] - logSrc[i]);
            t = Math.max(0d, Math.min(1d, t));
            if (useSmoothstep) {
                t = 0.5 * (1.0 - Math.cos(Math.PI * t));
            }

            double val = srcGain[i] + t * (srcGain[i + 1] - srcGain[i]);
            int min = Math.min(srcGain[i], srcGain[i + 1]);
            int max = Math.max(srcGain[i], srcGain[i + 1]);
            int rounded = (int) Math.round(val);
            result[j] = Math.max(min, Math.min(max, rounded));
        }

        return result;
    }

}
