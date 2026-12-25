package com.awell.app;

import android.app.Activity;
import android.app.Application;
import android.content.IntentFilter;
import android.os.Bundle;

import androidx.core.content.ContextCompat;

import com.awell.app.ui.SoundActivity;
import com.awell.app.ui.lambo.BallActivity;
import com.awell.app.ui.lambo.EqActivity;
import com.awell.app.utils.SkinConfig;

import java.lang.ref.WeakReference;

public class App extends Application {

    private WeakReference<Activity> mResumedActivity = new WeakReference<>(null);

    @Override
    public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(Activity activity) {
            }

            @Override
            public void onActivityResumed(Activity activity) {
                mResumedActivity = new WeakReference<>(activity);
                // launcher 切走兰博基尼主题时，已经打开的二级页面直接退出，回到主页面后再按新皮肤重建。
                if (isLamboPage(activity) && !SkinConfig.isLamborghini()) {
                    activity.finish();
                }
            }

            @Override
            public void onActivityPaused(Activity activity) {
                Activity resumed = mResumedActivity.get();
                if (resumed == activity) {
                    mResumedActivity = new WeakReference<>(null);
                }
            }

            @Override
            public void onActivityStopped(Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
                Activity resumed = mResumedActivity.get();
                if (resumed == activity) {
                    mResumedActivity = new WeakReference<>(null);
                }
            }
        });

        IntentFilter intentFilter = new IntentFilter(ThemeReceiver.ACTION_THEME_CHANGED);
        // launcher 是外部应用，必须用 exported 才能收到它发送的广播。
        ContextCompat.registerReceiver(this, new ThemeReceiver(), intentFilter,
                ContextCompat.RECEIVER_EXPORTED);
    }

    /**
     * 广播收到后先更新主题配置，再让当前可见页面刷新。
     * 页面重建只发生在当前进程内，不会重启整个应用。
     */
    void applyTheme(int theme) {
        SkinConfig.applyUiType(theme);

        Activity activity = mResumedActivity.get();
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (activity instanceof SoundActivity) {
            ((SoundActivity) activity).onThemeChanged();
        } else if (isLamboPage(activity) && !SkinConfig.isLamborghini()) {
            activity.finish();
        }
    }

    private boolean isLamboPage(Activity activity) {
        return activity instanceof BallActivity || activity instanceof EqActivity;
    }

}
