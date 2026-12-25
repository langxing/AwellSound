package com.awell.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.awell.app.utils.LogUtil;
import com.awell.app.utils.SkinConfig;

public class ThemeReceiver extends BroadcastReceiver {

    public static final String ACTION_THEME_CHANGED = "com.awell.launcher.action.THEME_CHANGED";
    public static final String EXTRA_THEME = "theme";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION_THEME_CHANGED.equals(intent.getAction())) {
            return;
        }
        if (!intent.hasExtra(EXTRA_THEME)) {
            LogUtil.e("theme extra missing");
            return;
        }
        int theme = intent.getIntExtra(EXTRA_THEME, SkinConfig.GONGBAN);
        LogUtil.i("receive theme: " + theme);
        // theme 的值与 SkinConfig 中的主题值保持一致，由 App 统一更新配置并刷新当前页面。
        Context appContext = context.getApplicationContext();
        if (appContext instanceof App) {
            ((App) appContext).applyTheme(theme);
        } else {
            SkinConfig.applyUiType(theme);
        }
    }

}
