package com.awell.app.utils;

import android.os.SystemProperties;

import com.awell.app.BuildConfig;

/**
 * 运行期 UI 皮肤配置。
 * <p>
 * persist.sys.awell.themeUI:
 * 1 -> car_50
 * 2 -> lamborghini
 * 3 -> black
 * 4 -> purple_black
 * 其他值 / 读取失败 -> gongban
 */
public final class SkinConfig {

    private static final String PROP_UI_TYPE = "persist.sys.awell.themeUI";
    private static final int INVALID_UI_TYPE = -1;

    public static final int GONGBAN = 0;
    public static final int CAR_50 = 1;
    public static final int LAMBORGHINI = 2;
    public static final int BLACK = 3;
    // 紫黑风格
    public static final int PURPLE_BLACK = 4;

    /**
     * 广播下发的主题。系统属性写不进去（权限/SELinux）时，当前进程仍能立即使用新主题。
     * sOverridePropertySnapshot 记录下发广播时属性里的值；属性被其他途径改掉后，
     * 自动丢弃覆盖值，保持原来“属性变化无需广播也能生效”的行为。
     */
    private static volatile int sUiTypeOverride = INVALID_UI_TYPE;
    private static volatile int sOverridePropertySnapshot = INVALID_UI_TYPE;

    private SkinConfig() {
    }

    /**
     * 每次读取最新值，不缓存，保证修改属性后无需重启进程即可生效。
     */
    public static int uiType() {
        int propertyValue = readUiType();
        int override = sUiTypeOverride;
        int snapshot = sOverridePropertySnapshot;
        int resolved = resolveUiType(propertyValue, override, snapshot);
        if (override != INVALID_UI_TYPE && propertyValue != snapshot) {
            // 属性已经被其他方式更新，以属性为准，并丢弃覆盖值。
            sUiTypeOverride = INVALID_UI_TYPE;
            sOverridePropertySnapshot = INVALID_UI_TYPE;
        }
        return resolved;
    }

    /**
     * 计算当前生效主题：广播覆盖值只在“属性仍是广播前的值”时有效；
     * 属性被其他途径修改后，属性优先。
     */
    static int resolveUiType(int propertyValue, int override, int snapshot) {
        if (override == INVALID_UI_TYPE) {
            return propertyValue;
        }
        if (propertyValue != snapshot) {
            return propertyValue;
        }
        return override;
    }

    /**
     * 把广播里的主题值转换成合法皮肤值，未知值按公版处理。
     */
    public static int normalize(int uiType) {
        switch (uiType) {
            case CAR_50:
            case LAMBORGHINI:
            case BLACK:
            case PURPLE_BLACK:
                return uiType;
            default:
                return GONGBAN;
        }
    }

    /**
     * 接收 launcher 广播后调用：先尝试持久化系统属性，再用进程内覆盖值立即刷新 UI。
     * 属性写入失败不影响本次切换。
     */
    public static void applyUiType(int uiType) {
        int normalized = normalize(uiType);
        int propertyBefore = readUiType();
        sOverridePropertySnapshot = propertyBefore;
        sUiTypeOverride = normalized;
        // 值相同时不重复 set，避免属性监听方再次广播造成循环。
        if (propertyBefore != normalized) {
            try {
                SystemProperties.set(PROP_UI_TYPE, String.valueOf(normalized));
            } catch (Throwable e) {
                LogUtil.e("write " + PROP_UI_TYPE + " failed: " + e);
            }
        }
        LogUtil.i("apply " + PROP_UI_TYPE + " = " + normalized);
    }

    /**
     * 无缓存，保留方法兼容调用。
     */
    public static void reload() {
        // no-op
    }

    public static boolean isGongban() {
        return normalize(uiType()) == GONGBAN;
    }

    public static boolean isCar50() {
        return uiType() == CAR_50;
    }

    public static boolean isLamborghini() {
        return uiType() == LAMBORGHINI;
    }

    public static boolean isBlack() {
        return uiType() == BLACK;
    }

    public static boolean isPurpleBlack() {
        return uiType() == PURPLE_BLACK;
    }

    /**
     * 是否使用 c50 的 32 段 EQ 资源（仅 multi 变体下的 car_50 / purple_black 皮肤）。
     */
    public static boolean isC50Skin() {
        if (!"multi".equals(BuildConfig.FLAVOR)) {
            return false;
        }
        int type = uiType();
        return type == CAR_50 || type == PURPLE_BLACK;
    }

    private static int readUiType() {
        int value = GONGBAN;
        try {
            value = SystemProperties.getInt(PROP_UI_TYPE, GONGBAN);
        } catch (Throwable e) {
            LogUtil.e("read " + PROP_UI_TYPE + " failed: " + e);
        }
        LogUtil.i(PROP_UI_TYPE + " = " + value);
        return value;
    }

}
