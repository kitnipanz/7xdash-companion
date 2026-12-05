package com.kooo.evcam;

import android.app.Application;
import android.content.res.Configuration;

import androidx.annotation.NonNull;

import com.kooo.evcam.camera.StallWatch;
import com.kooo.evcam.settings.Languages;

/**
 * 应用入口。
 *
 * <p>在任何界面创建之前把界面语言定下来。放在这里而不是各个 Activity 里，
 * 是因为语言是<b>整个进程</b>的属性 —— 悬浮窗、通知、服务里的提示都要跟着走，
 * 而它们不属于任何一个 Activity。</p>
 *
 * <p>卡顿监测（{@link StallWatch}）也在这里启动，理由一样：它要盯的后视镜是悬浮窗，
 * 主界面没打开过也在跑。</p>
 */
public class ZeekrShortcutApp extends Application {

    /** 上一次看到的配置，拿来和新的比，看变的到底是哪一项。 */
    private Configuration lastConfig;

    @Override
    public void onCreate() {
        super.onCreate();
        // 贴纸广播扫描的 ":ble" 进程只跑 BeaconService，不要相机、黑匣子这些（它们属于主进程）
        if (Application.getProcessName().endsWith(":ble")) {
            return;
        }
        lastConfig = new Configuration(getResources().getConfiguration());
        // 黑匣子尽早接上。ContentProvider 比这里还早，那边也会接一次，谁先谁算
        com.kooo.evcam.blackbox.BlackBox.attach(this, "Application");
        // Logs and the live log to the hub from the start: 7xApps may never open the main screen,
        // which used to be the only place this ran, so a car on 7xApps sent no logs at all
        AppLog.init(this);
        // Settings copy on the USB stick: restored here on a fresh install, before anything reads a setting
        com.kooo.evcam.settings.UsbSettings.start(this);
        // Install / update / system build history (app storage + USB): matches a removal to an OTA
        com.kooo.evcam.update.InstallHistory.recordAsync(this);
        // Anonymous usage stats (GA4): app_open now, the rest from the feature entry points
        com.kooo.evcam.analytics.Analytics.start(this);
        // Memory every 5 min (app storage + USB), for spotting a leak over days
        com.kooo.evcam.blackbox.MemoryLog.start(this);
        // Screen freezes: the main thread's stack to the black box when it is stuck over 2 s
        com.kooo.evcam.blackbox.MainThreadWatch.install(this);
        // The first look for the HUD can take 2 s: done now off the main thread, not when guiding starts
        com.kooo.evcam.zeekr.HudDisplay.warmUp(this);
        com.kooo.evcam.settings.DeveloperMode.init(this);
        // U 盘挂上、卸下、异常掉线进黑匣子（2026-09-26 录像盘掉线，系统那边发生了什么一行都没记下）
        com.kooo.evcam.blackbox.VolumeEvents.register(this);
        // 熄屏判断活在进程上：熄屏 / 亮屏广播在这里注册、车辆信号的核心在这里登记（屏幕真黑了看车辆信号，熄屏 v3），
        // 主界面在不在都一样（规格 §3.1）。这里不会当场判出熄屏：车辆信号在自己的线程上连、读到了才排到主线程，下面的录像意图先接上
        com.kooo.evcam.screen.ScreenState.install(this);
        // Sentry Mode arming plays the picked outside speaker announcement; core telemetry is already reading it
        com.kooo.evcam.announce.SentryAnnouncer.install(this);
        // Mood light follows the gear when its rules are on; gear is core telemetry too
        com.kooo.evcam.light.GearLight.install(this);
        // Off unless switched on in Settings: it writes to the car by itself
        com.kooo.evcam.climate.RearAc.install(this);
        // After GearLight, so a colour picked for a gear change lands on top. Off unless switched on
        com.kooo.evcam.automation.Automation.install(this);
        com.kooo.evcam.telemetry.SettingZeekrWatch.install(this);
        com.kooo.evcam.telemetry.BlindSpotWatch.install(this);
        com.kooo.evcam.telemetry.BlindSpotSniffer.install(this);
        // Experimental: every car signal to the USB drive, when switched on
        com.kooo.evcam.telemetry.SignalRecorder.install(this);
        // 「这一趟」的录像选择落盘（规格 1.2）：进程被杀又拉回来时还在；车机真正开机就清。
        // 「这一趟要录」变了、人按了停止时写到盘上才返回（commit）：熄屏那一刻改的「这一趟要录」要赶在车机几秒后结束进程之前落盘
        // （2026-10-10）；别的几项排队异步写（apply），不在主线程上等盘（审查 2026-10-11）
        final android.content.SharedPreferences choices = getSharedPreferences("recording_intent", MODE_PRIVATE);
        com.kooo.evcam.recording.RecordingIntent.current().attach(new com.kooo.evcam.recording.RecordingIntent.Store() {
            @Override
            public boolean get(String key, boolean fallback) {
                return choices.getBoolean(key, fallback);
            }

            @Override
            public void put(java.util.Map<String, Boolean> values, boolean durable) {
                android.content.SharedPreferences.Editor editor = choices.edit();
                for (java.util.Map.Entry<String, Boolean> entry : values.entrySet()) {
                    editor.putBoolean(entry.getKey(), entry.getValue());
                }
                if (!durable) {
                    editor.apply();
                } else if (!editor.commit()) {
                    AppLog.w("App", "recording intent not saved: " + values);
                }
            }
        });
        if (com.kooo.evcam.blackbox.BlackBox.rebootedSinceLastRun()) {
            com.kooo.evcam.recording.RecordingIntent.current().reset();
            com.kooo.evcam.blackbox.BlackBox.noteImportant("车机重启过：这一趟的录像选择清零（规格 1.2）");
        }
        // 每一台相机的来历（车机重新初始化以来开过几台、最后一次关完；2.11.5 诊断）：读回存下的那一份，在写盘的那条线程上读。
        // 车机重启过没有看上面黑匣子的开机记录，所以排在它后面
        com.kooo.evcam.camera.StepLog.loadHistory(this);
        Languages.apply(this, new AppConfig(this).getLanguageMode());
        com.kooo.evcam.audio.CabinEqEngine.applySaved(this);
        com.kooo.evcam.airplay.AirPlayService.applySaved(this);
        StallWatch.start(this);
        trackAppInFront();
        // 7xDash：每一页左边（或右边）那条固定控制栏
        com.kooo.evcam.home.SideRail.install(this);
        com.kooo.evcam.input.KeyCatcher.sync(this);
        com.kooo.evcam.input.StickerHub.sync(this);
        com.kooo.evcam.overlay.AutoDim.sync(this);
    }

    /** 本应用有界面在前台时，按键捕捉窗让开焦点。 */
    private void trackAppInFront() {
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            private int resumed;

            @Override
            public void onActivityResumed(@NonNull android.app.Activity activity) {
                resumed++;
                com.kooo.evcam.input.KeyCatcher.setAppInFront(ZeekrShortcutApp.this, true);
                if (resumed == 1) {
                    com.kooo.evcam.input.StickerHub.setAppInFront(ZeekrShortcutApp.this, true);
                }
            }

            @Override
            public void onActivityPaused(@NonNull android.app.Activity activity) {
                resumed = Math.max(0, resumed - 1);
                if (resumed == 0) {
                    com.kooo.evcam.input.KeyCatcher.setAppInFront(ZeekrShortcutApp.this, false);
                    com.kooo.evcam.input.StickerHub.setAppInFront(ZeekrShortcutApp.this, false);
                }
            }

            @Override
            public void onActivityCreated(@NonNull android.app.Activity activity, android.os.Bundle state) {
            }

            @Override
            public void onActivityStarted(@NonNull android.app.Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull android.app.Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull android.app.Activity activity,
                                                    @NonNull android.os.Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(@NonNull android.app.Activity activity) {
            }
        });
    }

    /**
     * 配置一变，界面就被系统重建。2026-09-26 那次车机卡死、恢复之后，主界面被重建过一次，
     * 当时看不出变的是什么 —— 现在把变了的那几项记进黑匣子。
     */
    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // 系统配置一变，Application 的资源会被冲回系统语言：按设置再换一次
        Languages.applyToApp(this, new AppConfig(this).getLanguageMode());
        Configuration old = lastConfig;
        lastConfig = new Configuration(newConfig);
        if (old != null) {
            com.kooo.evcam.blackbox.BlackBox.noteImportant("配置变化：" + describeChange(old, newConfig));
        }
    }

    /** 变了哪几项、从什么变成什么。只给维护者看，写英文字段名。 */
    static String describeChange(Configuration a, Configuration b) {
        StringBuilder sb = new StringBuilder();
        int nightA = a.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        int nightB = b.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (nightA != nightB) {
            sb.append(" night ").append(nightA == Configuration.UI_MODE_NIGHT_YES ? "on" : "off")
                    .append("->").append(nightB == Configuration.UI_MODE_NIGHT_YES ? "on" : "off");
        }
        if (a.screenWidthDp != b.screenWidthDp || a.screenHeightDp != b.screenHeightDp) {
            sb.append(" screen ").append(a.screenWidthDp).append('x').append(a.screenHeightDp)
                    .append("dp->").append(b.screenWidthDp).append('x').append(b.screenHeightDp).append("dp");
        }
        if (a.densityDpi != b.densityDpi) {
            sb.append(" density ").append(a.densityDpi).append("->").append(b.densityDpi);
        }
        if (a.orientation != b.orientation) {
            sb.append(" orientation ").append(a.orientation).append("->").append(b.orientation);
        }
        if (a.fontScale != b.fontScale) {
            sb.append(" fontScale ").append(a.fontScale).append("->").append(b.fontScale);
        }
        if (!a.getLocales().equals(b.getLocales())) {
            sb.append(" locale ").append(a.getLocales().toLanguageTags())
                    .append("->").append(b.getLocales().toLanguageTags());
        }
        // 上面没列到的也不漏：系统给的差异位原样写上
        sb.append(" (diff=0x").append(Integer.toHexString(a.diff(b))).append(')');
        return sb.toString().trim();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        // 系统在催内存。卡顿报告带着日志尾巴，内存紧张和卡住是不是同时发生，一看便知
        AppLog.w("App", "onTrimMemory level " + level);
        com.kooo.evcam.blackbox.MemoryLog.trim(level);
    }
}
