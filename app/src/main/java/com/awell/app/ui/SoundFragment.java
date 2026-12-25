package com.awell.app.ui;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

import com.awell.app.R;
import com.awell.app.model.ApsData;
import com.awell.app.utils.ApsStation;
import com.awell.app.utils.LogUtil;
import com.awell.app.utils.NoFastClickUtils;
import com.awell.app.utils.ToolClass;
import com.awell.kpslibrary.Constant;
import com.awell.kpslibrary.module.AwellAudio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;

public class SoundFragment extends Fragment implements View.OnClickListener, View.OnTouchListener {
    private static final String TAG = SoundFragment.class.getSimpleName();
    private final int[] btnId = {R.id.btn_drive_left,
            R.id.btn_drive_right,
            R.id.btn_drive_center,
            R.id.btn_drive_rear,
            R.id.btn_drive_user1,
            R.id.btn_drive_user2};
    protected View[] buttons;
    protected FrameLayout aps_sound_range;
    protected ImageView aps_car_ball;
    private SwitchCompat mIvLoudness;
    private TextView mTvDefault;
    protected View mContentView;
    protected int ball_w, ball_h, range_w, range_h;
    /**
     * ball 小球的边框: 左、上、右、下
     */
    protected int[] soundRange, ball;
    private int[][] apsSound;
    protected float center_w, center_h;
    protected boolean mLoudnessOpen = false;
    private int gainMax = 0;
    private boolean isFirst = false;
    private SoundHandler soundHandler;
    private final int APS_SOUND_LONG = 0x10;
    private volatile boolean isSoundLong = false;

    private final int[] btnKey = {R.id.dsp_sound_up, R.id.dsp_sound_down, R.id.dsp_sound_left, R.id.dsp_sound_right};
    private final int size = btnKey.length;

    /**
     * 数据库里存的是保存时那一套分辨率下的绝对像素坐标，而 aps_sound_range 的尺寸
     * 会随分辨率变化。这里额外记录小球中心相对 aps_sound_range 的比例，
     * 换分辨率后按比例还原，保证小球位置相对声场区域一致。
     */
    private static final String SP_BALL_SCALE = "aps_ball_scale";
    private static final String KEY_CENTER_X = "_center_x";
    private static final String KEY_CENTER_Y = "_center_y";

    protected int location;
    protected int[] sounds = new int[4];

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        if (mContentView == null) {
            mContentView = LayoutInflater.from(requireContext()).inflate(R.layout.fragment_sound, null);
        }
        return mContentView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initView();
        initData();
    }

    @SuppressLint("ClickableViewAccessibility")
    protected void initView() {
        aps_sound_range = mContentView.findViewById(R.id.aps_sound_range);
        mTvDefault = mContentView.findViewById(R.id.tv_default);
        aps_car_ball = mContentView.findViewById(R.id.aps_car_ball);
        mIvLoudness = mContentView.findViewById(R.id.sb_loudness);
        aps_sound_range.setOnTouchListener(this);

        for (int i = 0; i < size; i++) {
            mContentView.findViewById(btnKey[i]).setOnTouchListener(this);
        }

        buttons = new View[btnId.length];
        for (int i = 0; i < btnId.length; i++) {
            buttons[i] = mContentView.findViewById(btnId[i]);
            buttons[i].setOnClickListener(this);
        }
        mTvDefault.setOnClickListener(this);
        mIvLoudness.setOnCheckedChangeListener((compoundButton, checked) -> {
            if (!isFirst) {
                return;
            }
            mLoudnessOpen = checked;
            loudnessSwitch();
        });
    }

    protected void initData() {
        HandlerThread handlerThread = new HandlerThread("SoundFragment");
        handlerThread.start();
        soundHandler = new SoundHandler(handlerThread.getLooper());

        ball = ApsStation.getSoundData(requireContext(), ApsStation.NAME_LAYOUT);
        location = ToolClass.getLocationFlag(requireContext());
        if (location < 0 || location >= buttons.length) {
            LogUtil.e("location flag is invalid: " + location + ", fallback to 2");
            location = 2;
        }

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
        apsSound = new int[4][4];
        mLoudnessOpen = ToolClass.getLoudnessGain(requireContext()) == 1;
        mIvLoudness.setChecked(mLoudnessOpen);
        initSoundRange();
        init();
    }

    public void setLoudnessOpen(boolean open, boolean send) {
        isFirst = !send;
        mLoudnessOpen = open;
        mIvLoudness.setChecked(mLoudnessOpen);
    }

    protected void initSoundRange() {
        soundRange = AwellAudio.getIntParameter(Constant.IAUDIOCONTROL.CMD.GETSOUNDFIELDRANGE.code, null);
        if (soundRange == null) {
            soundRange = ApsData.DefaultData.soundRange.clone();
        }
        LogUtil.d("soundRange[0] = " + soundRange[0] + " soundRange[1] = " + soundRange[1]);
    }


    @Override
    public void onResume() {
        super.onResume();
        isFirst = true;
    }

    @Override
    public void onPause() {
        super.onPause();
        ToolClass.setLocationFlag(requireContext(), location);
    }

    private void init() {
        aps_sound_range.postDelayed(() -> {
            if (!isAdded() || getView() == null) {
                return;
            }
            range_w = aps_sound_range.getWidth();
            range_h = aps_sound_range.getHeight();
            ball_w = aps_car_ball.getWidth();
            ball_h = aps_car_ball.getHeight();
            center_w = range_w / 2f;
            center_h = range_h / 2f;
            LogUtil.d("ball_w = " + ball_w + " ball_h = " + ball_h);
            LogUtil.d("range_w = " + range_w + " range_h = " + range_h);

            setFixedValue();

            Activity activity = getActivity();
            if (activity == null) {
                return;
            }
            activity.runOnUiThread(() -> {
                if (!isAdded() || getView() == null) {
                    return;
                }
                LogUtil.i("location = " + location);
                buttons[location].setSelected(true);
                if (location >= 4) {
                    setSounds();
                    setLayout();
                } else {
                    // location < 4 表示小球停在四个预设位置上，预设位置本身就是按当前
                    // range 尺寸算出来的，直接重算，避免沿用旧分辨率的绝对像素。
                    ball = apsSound[location].clone();
                    setLayout(false, true);
                }
            });
        }, 70);
    }

    @Override
    public void onDestroy() {
        isSoundLong = false;
        if (soundHandler != null) {
            soundHandler.removeCallbacksAndMessages(null);
            Looper looper = soundHandler.getLooper();
            if (looper != null) {
                looper.quitSafely();
            }
            soundHandler = null;
        }
        super.onDestroy();
    }

    /**
     * 显示用户模式 sound
     */
    private void setSounds() {
        sounds = ApsStation.getSoundData(requireContext(), location == 4 ? ApsStation.USER_MODE_1 : ApsStation.USER_MODE_2);
        LogUtil.i(Arrays.toString(sounds));
        if (sounds == null) {
            sounds = new int[]{soundRange[1], soundRange[1], soundRange[1], soundRange[1]};
            ApsStation.insertSoundToDb(requireContext(), sounds, location == 4 ? ApsStation.USER_MODE_1 : ApsStation.USER_MODE_2);
        }
        setUserBall();
    }

    private void setUserBall() {
        int name = location == 4 ? ApsStation.USER_MODE_LAYOUT_1 : ApsStation.USER_MODE_LAYOUT_2;
        ball = normalizeBall(ApsStation.getSoundData(requireContext(), name), name);
        if (ball == null) ball = apsSound[2].clone();
    }

    /**
     * 把数据库里存的绝对像素坐标换算成当前分辨率下的坐标。
     * <p>
     * 换分辨率后 aps_sound_range 和球本身的尺寸都会变，直接沿用旧像素会出现
     * “位置偏了”或“球跑到可视区外看不见”。这里用保存时记录的小球中心比例还原，
     * 并最终收敛到可视区内。
     *
     * @param data 数据库里存的 {l, t, r, b}
     * @param name 数据对应的存储 name，用于区分不同模式各自的比例
     */
    private int[] normalizeBall(int[] data, int name) {
        if (data == null || data.length < 4) return null;
        if (range_w <= 0 || range_h <= 0 || ball_w <= 0 || ball_h <= 0) {
            return data.clone();
        }

        int halfW = ball_w / 2;
        int halfH = ball_h / 2;
        int cx, cy;

        SharedPreferences sp = requireContext().getSharedPreferences(SP_BALL_SCALE, Context.MODE_PRIVATE);
        String keyX = name + KEY_CENTER_X;
        String keyY = name + KEY_CENTER_Y;
        if (sp.contains(keyX) && sp.contains(keyY)) {
            // 按保存时记录的相对位置还原，换分辨率后相对声场区域的位置保持一致
            cx = Math.round(sp.getFloat(keyX, 0.5f) * range_w);
            cy = Math.round(sp.getFloat(keyY, 0.5f) * range_h);
        } else {
            // 没有比例记录：沿用已存的绝对像素，下面收敛到可视区内
            cx = (data[0] + data[2]) / 2;
            cy = (data[1] + data[3]) / 2;
        }

        cx = Math.max(halfW, Math.min(range_w - halfW, cx));
        cy = Math.max(halfH, Math.min(range_h - halfH, cy));
        return new int[]{cx - halfW, cy - halfH, cx + halfW, cy + halfH};
    }

    /**
     * 记录小球中心相对 aps_sound_range 的比例，供换分辨率后还原。
     */
    private void saveBallScale(int[] data, int name) {
        if (data == null || data.length < 4) return;
        if (range_w <= 0 || range_h <= 0) return;
        float ratioX = ((data[0] + data[2]) / 2f) / range_w;
        float ratioY = ((data[1] + data[3]) / 2f) / range_h;
        requireContext().getSharedPreferences(SP_BALL_SCALE, Context.MODE_PRIVATE)
                .edit()
                .putFloat(name + KEY_CENTER_X, ratioX)
                .putFloat(name + KEY_CENTER_Y, ratioY)
                .apply();
    }

    /**
     * 右边按键的固定值
     */
    private void setFixedValue() {
        apsSound[0] = new int[]{0, 0, ball_w, ball_h};
        apsSound[1] = new int[]{range_w - ball_w, 0, range_w, ball_h};
        apsSound[2] = new int[]{(int) center_w - ball_w / 2, (int) center_h - ball_h / 2, (int) (center_w + ball_w / 2f), (int) (center_h + ball_h / 2f)};
        apsSound[3] = new int[]{(int) center_w - ball_w / 2, range_h - ball_h, (int) (center_w + ball_w / 2f), range_h};
    }

    /**
     * 存数据
     *
     * @param l
     * @param t
     * @param r
     * @param b
     */
    private void saveBallData(int l, int t, int r, int b) {
        ball = new int[4];
        ball[0] = l;
        ball[1] = t;
        ball[2] = r;
        ball[3] = b;
        setLayoutVolumeText();
    }

    /**
     * 存数据
     *
     * @param da
     */
    private void saveBallData(int[] da) {
        ball = da.clone();
        setLayout(true, true);
    }

    /**
     * 根据点击上下左右加减按钮 数据变化及存数据
     *
     * @param viewId
     */
    private void setBallData(int viewId) {
        int data, progress = 5;
        if (viewId == R.id.dsp_sound_up) {
            data = ball[1] - progress;
            if (data < 0) data = 0;
            ball[1] = data;
            ball[3] = data + ball_h;
            setLayoutVolumeText();
        } else if (viewId == R.id.dsp_sound_down) {
            data = ball[1] + progress;
            if (data > range_h - ball_h) data = range_h - ball_h;
            ball[1] = data;
            ball[3] = data + ball_h;
            setLayoutVolumeText();
        } else if (viewId == R.id.dsp_sound_left) {
            data = ball[0] - progress;
            if (data < 0) data = 0;
            ball[0] = data;
            ball[2] = data + ball_w;
            setLayoutVolumeText();
        } else if (viewId == R.id.dsp_sound_right) {
            data = ball[0] + progress;
            if (data > range_w - ball_w) data = range_w - ball_w;
            ball[0] = data;
            ball[2] = data + ball_w;
            setLayoutVolumeText();
        }
    }

    /**
     * 设置小球显示位置 发送功能数据 保存数据
     */
    private void setLayoutVolumeText() {
        setLayout(true, true);
    }

    /**
     * 设置小球显示位置
     */
    private void setLayout() {
        LogUtil.i("l = " + ball[0] + " t = " + ball[1] + " r = " + ball[2] + " b = " + ball[3]);
        aps_car_ball.layout(ball[0], ball[1], ball[2], ball[3]);
    }

    /**
     * 根据小球当前位置换算四个声道的值。
     * <p>
     * 旧逻辑直接用像素 x、y 互相比较（如 {@code x > y}）并在两个方向间取 min/max，
     * 隐含了“声场区域是正方形且小球宽高相等”的前提。car_50 的 aps_sound_range
     * 跟着 iv_chair 走，是矩形（实测 352x528），这个前提不成立，算出来的值就会和
     * gongban 不一致。这里改成按各轴半径归一化后再比较，正方形场景下与旧逻辑完全一致。
     *
     * @return {lf, rf, lr, rr}，取值在 [0, soundRange[1] - soundRange[0]] 之间；
     * 尺寸尚未就绪时返回 null
     */
    protected int[] computeSounds() {
        // 半径：小球中心到各边的最大可移动距离
        float radiusW = center_w - ball_w / 2f;
        float radiusH = center_h - ball_h / 2f;
        if (radiusW <= 0 || radiusH <= 0) return null;

        // 小球中心相对声场中心的偏移，归一化到 [-1, 1]
        float u = (ball[0] - center_w + ball_w / 2f) / radiusW;
        float v = (ball[1] - center_h + ball_h / 2f) / radiusH;
        u = Math.max(-1f, Math.min(1f, u));
        v = Math.max(-1f, Math.min(1f, v));

        // 各方向剩余距离，1 表示在中心（满值），0 表示已贴到该侧边缘
        float right = 1f - u, left = 1f + u;
        float bottom = 1f - v, top = 1f + v;

        float lf, lr, rf, rr;
        if (u >= 0) {
            if (v > 0) {
                // 右下：rr 满值，相邻两侧线性衰减，对角取两者中衰减更小的
                lf = Math.min(right, bottom);
                lr = right;
                rf = bottom;
                rr = 1f;
            } else {
                // 右上
                lf = right;
                lr = Math.min(right, top);
                rf = 1f;
                rr = top;
            }
        } else {
            if (v > 0) {
                // 左下
                lf = bottom;
                lr = 1f;
                rf = Math.min(left, bottom);
                rr = left;
            } else {
                // 左上
                lf = 1f;
                lr = top;
                rf = left;
                rr = Math.min(left, top);
            }
        }

        int max = soundRange[1] - soundRange[0];
        int[] result = new int[4];
        result[0] = new BigDecimal(lf * max).setScale(0, RoundingMode.HALF_UP).intValue();
        result[1] = new BigDecimal(rf * max).setScale(0, RoundingMode.HALF_UP).intValue();
        result[2] = new BigDecimal(lr * max).setScale(0, RoundingMode.HALF_UP).intValue();
        result[3] = new BigDecimal(rr * max).setScale(0, RoundingMode.HALF_UP).intValue();

        LogUtil.i("u = " + u + " v = " + v
                + "  lf = " + lf + " rf = " + rf + " lr = " + lr + " rr = " + rr
                + "  sounds = " + Arrays.toString(result));
        return result;
    }

    /**
     * 设置小球显示位置 发送功能数据 保存数据
     *
     * @param send
     */
    protected void setLayout(boolean send, boolean sound) {
        LogUtil.i("l = " + ball[0] + " t = " + ball[1] + " r = " + ball[2] + " b = " + ball[3]);
        aps_car_ball.layout(ball[0], ball[1], ball[2], ball[3]);

        LogUtil.i("location = " + location);

        if (location < 4 && isExist() < 0) {
            location = 4;
            for (View view : buttons) {
                view.setSelected(false);
            }
            buttons[location].setSelected(true);
        }

        if (sound) {
            int[] computed = computeSounds();
            if (computed == null) return;
            sounds = computed;
        }
        if (!send) return;
        LogUtil.i("sound[0] = " + sounds[0] + " sound[1] = " + sounds[1] + " sound[2] = " + sounds[2] + " sound[3] = " + sounds[3]);
        AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETLFOUTFADER.code, new int[]{sounds[0]}, 1);
        AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETRFOUTFADER.code, new int[]{sounds[1]}, 1);
        AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETLROUTFADER.code, new int[]{sounds[2]}, 1);
        AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETRROUTFADER.code, new int[]{sounds[3]}, 1);

        if (location == 4) {
            saveSQL(ApsStation.USER_MODE_LAYOUT_1, ApsStation.USER_MODE_1);
        } else if (location == 5) {
            saveSQL(ApsStation.USER_MODE_LAYOUT_2, ApsStation.USER_MODE_2);
        } else {
            saveSQL(ApsStation.NAME_LAYOUT, ApsStation.NAME_SEND);
        }
    }

    protected void saveSQL(int layout, int send) {
        ApsStation.deleteSoundInDb(requireContext(), layout);
        ApsStation.deleteSoundInDb(requireContext(), send);
        ApsStation.insertSoundToDb(requireContext(), ball, layout);
        ApsStation.insertSoundToDb(requireContext(), sounds, send);
        // 同时记录小球中心比例，换分辨率后据此还原位置
        saveBallScale(ball, layout);
    }

    /**
     * 判断是否存在该位置
     *
     * @return
     */
    protected int isExist() {
        int i, j;
        boolean exist;
        for (i = 0; i < apsSound.length; i++) {
            exist = false;
            for (j = 0; j < ball.length; j++) {
                if (apsSound[i][j] >= ball[j] + 2 || apsSound[i][j] <= ball[j] - 2) {
                    break;
                }
                if (j == ball.length - 1) exist = true;
            }
            if (exist) return i;
        }
        return -1;
    }

    /**
     * 上下左右按钮 高亮
     *
     * @param view
     * @param flag
     */
    protected void setBallBg(ImageView view, boolean flag) {
        int id = view.getId();
        if (id == R.id.dsp_sound_up) {
            view.setImageResource(flag ? R.drawable.dsp_sound_up_d_new : R.drawable.dsp_sound_up_new);
        } else if (id == R.id.dsp_sound_down) {
            view.setImageResource(flag ? R.drawable.dsp_sound_down_d_new : R.drawable.dsp_sound_down_new);
        } else if (id == R.id.dsp_sound_left) {
            view.setImageResource(flag ? R.drawable.dsp_sound_left_d_new : R.drawable.dsp_sound_left_new);
        } else if (id == R.id.dsp_sound_right) {
            view.setImageResource(flag ? R.drawable.dsp_sound_right_d_new : R.drawable.dsp_sound_right_new);
        }
    }

    /**
     * 长按事件
     *
     * @param view
     * @param action
     */
    private void setLongClick(View view, int action) {
        if (action == MotionEvent.ACTION_DOWN) {
            isSoundLong = true;
            setBallBg((ImageView) view, true);
            soundHandler.removeMessages(APS_SOUND_LONG);
            Message msg = Message.obtain();
            msg.what = APS_SOUND_LONG;
            msg.obj = view.getId();
            soundHandler.sendMessageDelayed(msg, 1000);
        } else if (action == MotionEvent.ACTION_UP) {
            isSoundLong = false;
            setBallBg((ImageView) view, false);
            soundHandler.removeMessages(APS_SOUND_LONG);
            setBallData(view.getId());
        }
    }

    @SuppressLint("NonConstantResourceId")
    @Override
    public void onClick(View v) {
        if (NoFastClickUtils.isFastClickSpeaker()) return;
        if (v.getId() == R.id.tv_default) {
            resetConfig();
        } else {
            for (int i = 0; i < buttons.length; i++) {
                if (buttons[i] == v) {
                    location = i;
                    buttons[i].setSelected(true);
                    if (i > 3) {
                        setSounds();
                        setLayout(true, false);
                        LogUtil.i("click the user mode 1 sounds = " + Arrays.toString(sounds));
                    } else {
                        saveBallData(apsSound[i]);
                    }
                    ToolClass.setLocationFlag(requireContext(), location);
                } else {
                    buttons[i].setSelected(false);
                }
            }
        }
    }

    protected void loudnessSwitch() {
        LogUtil.d("Loudness =" + mLoudnessOpen);
        if (mLoudnessOpen){
            AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETLOUDNESSGAIN.code, new int[]{1}, 1);
            ToolClass.setLoudnessGain(requireContext(), 1);
        } else {
            AwellAudio.setIntParameter(Constant.IAUDIOCONTROL.CMD.SETLOUDNESSGAIN.code, new int[]{0}, 1);
            ToolClass.setLoudnessGain(requireContext(), 0);
        }
    }

    private void resetConfig() {
        // 响度开
        mLoudnessOpen = true;
        mIvLoudness.setChecked(true);
        // 高音
//        mHighSeekbar.setProgress(gainMax/2);
//        ToolClass.setTrebleGain(requireContext(), gainMax/2);
//        saveGain(2, gainMax/2);
//        mLowSeekBar.setProgress(gainMax/2);
//        ToolClass.setBassGain(requireContext(), gainMax/2);
//        saveGain(1, gainMax/2);
        // 模式
        soundRange = ApsData.DefaultData.soundRange.clone();
        ball = new int[4];
        location = 2;
        for (int i = 0; i < buttons.length; i ++) {
            if (i == location) {
                buttons[location].setSelected(true);
            } else {
                buttons[i].setSelected(false);
            }
        }
        ToolClass.setLocationFlag(requireContext(), location);
        saveBallData(apsSound[2]);
    }

    @SuppressLint({"NonConstantResourceId", "ClickableViewAccessibility"})
    @Override
    public boolean onTouch(View v, MotionEvent event) {
        if (v.getId() == R.id.aps_sound_range) {
            int touch_x = (int) event.getX();
            int touch_y = (int) event.getY();
            LogUtil.i("touch_x = " + touch_x + " touch_y = " + touch_y);
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                if (touch_x < ball_w / 2) {
                    touch_x = ball_w / 2;
                }
                if (touch_x > range_w - ball_w / 2) {
                    touch_x = range_w - ball_w / 2;
                }
                if (touch_y < ball_h / 2) {
                    touch_y = ball_h / 2;
                }
                if (touch_y > range_h - ball_h / 2) {
                    touch_y = range_h - ball_h / 2;
                }
                saveBallData(touch_x - ball_w / 2, touch_y - ball_h / 2, touch_x + ball_w / 2, touch_y + ball_h / 2);
            }
        } else {
            setLongClick(v, event.getAction());
        }
        return true;
    }

    private class SoundHandler extends Handler {

        public SoundHandler(Looper looper) {
            super(looper);
        }

        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            int what = msg.what;
            int APS_SOUND_ADJUST = 0x20;
            if (what == APS_SOUND_LONG) {
                int status = (int) msg.obj;
                obtainMessage(APS_SOUND_ADJUST, status).sendToTarget();
            } else if (what == APS_SOUND_ADJUST) {
                int status = (int) msg.obj;
                LogUtil.i("status = " + status);
                int index = 30;
                if (status == R.id.dsp_sound_left || status == R.id.dsp_sound_right) {
                    index = range_w;
                } else if (status == R.id.dsp_sound_up || status == R.id.dsp_sound_down) {
                    index = range_h;
                }
                LogUtil.d("index = " + index);
                while (index > 0 && isSoundLong) {
                    if (!isAdded()) {
                        break;
                    }
                    try {
                        requireActivity().runOnUiThread(() -> {
                            if (isAdded()) {
                                setBallData(status);
                            }
                        });
                        Thread.sleep(30);
                        if (!isSoundLong) break;
                    } catch (IllegalStateException e) {
                        break;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                    index--;
                }
            }
        }
    }
}
