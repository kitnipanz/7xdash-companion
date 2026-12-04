package com.kooo.evcam;

import android.content.Context;
import android.content.SharedPreferences;

import com.kooo.evcam.camera.CameraNames;
import com.kooo.evcam.zeekr.FisheyeProjection;
import com.kooo.evcam.settings.SettingSpec;
import com.kooo.evcam.settings.LicensePlate;
import com.kooo.evcam.settings.SettingsRegistry;

/**
 * 应用配置管理类
 * 管理应用级别的配置项
 */
public class AppConfig {
    private static final String TAG = "AppConfig";
    private static final String PREF_NAME = "app_config";
    
    // 配置项键名
    private static final String KEY_FIRST_LAUNCH = "first_launch";  // 首次启动标记
    private static final String KEY_LANGUAGE_CHOSEN = "language_chosen";  // 首次启动的语言选择是否已完成
    private static final String KEY_RAIL_SIDE_CHOSEN = "rail_side_chosen";  // 「方向盘在哪边」是否问过
    private static final String KEY_REDUCE_MOTION_RECORDING = "reduce_motion_recording";  // 录制时减少动效
    private static final String KEY_SCREEN_OFF_WAKE_MINUTES = "screen_off_wake_min";  // 熄屏录制：最多不让车机睡多久（分钟）
    // 开机自启动（2.10.4 起含保活）。键名沿用合并前「保持后台运行」的，老用户的选择才接得上
    private static final String KEY_AUTO_START_ON_BOOT = "keep_alive_enabled";
    // 合并前「开机自启动」自己的键：只在合并时读一次，读完删掉
    private static final String KEY_AUTO_START_ON_BOOT_LEGACY = "auto_start_on_boot";
    private static final String KEY_AUTO_START_RECORDING = "auto_start_recording";  // 启动自动录制
    private static final String KEY_SCREEN_OFF_RECORDING = "screen_off_recording";  // 息屏录制（锁车录制）
    private static final String KEY_SCREEN_OFF_KEEP_RECORDING = "screen_off_keep_recording";  // 熄屏持续录制
    private static final String KEY_FOOTAGE_LOCK = "footage_lock";  // 锁定影像
    private static final String KEY_FOOTAGE_LOCK_FLASH = "footage_lock_flash";  // 闪远光时自动锁定当前录像
    private static final String KEY_HUD_NOTIFICATIONS = "hud_notifications";
    private static final String KEY_PARKING_AUTO = "parking_auto";  // shifting into P reads the parking signs
    private static final String KEY_PARKING_CREEP = "parking_creep";  // under 3 km/h in D/R keeps reading pillar signs
    private static final String KEY_USAGE_STATS = "usage_stats";  // anonymous usage stats to Google Analytics: the last answer, off until one
    private static final String KEY_USAGE_STATS_REMEMBERED = "usage_stats_remembered";  // don't ask again on open
    private static final String KEY_CRASH_REPORTS = "crash_reports";  // anonymous crash reports, apart from usage stats
    private static final String KEY_CONSENT_ASKED = "usage_consent_asked";  // version of the question last shown
    private static final String KEY_OBD_ADAPTER = "obd_adapter";  // OBD2 (beta): Bluetooth address, "ble:" + address, or "wifi"
    private static final String KEY_OBD_ADAPTER_NAME = "obd_adapter_name";  // Name of a Bluetooth LE adapter: it is not in the paired list
    private static final String KEY_BETA_FEATURES = "beta_features";  // show features still in beta (home cards, automatic triggers)
    private static final String KEY_HUD_NOTICE_LEFT = "hud_notice_left_pct";  // 抬头显示通知离左边多少（%）
    private static final String KEY_HUD_NOTICE_RIGHT = "hud_notice_right_pct";  // 离右边多少（%）  // 别的应用的通知投到抬头显示
    private static final String KEY_SETTINGS_SHOW_ALL = "settings_show_all";  // 设置显示「全部」而不是「常用」
    private static final String KEY_UI_LEFT_FOR_SCREEN_OFF = "ui_left_for_screen_off";  // 主界面是因为熄屏才退下去的
    
    // 存储位置配置
    private static final String KEY_STORAGE_LOCATION = "storage_location";  // 存储位置
    private static final String KEY_CUSTOM_SD_CARD_PATH = "custom_sd_card_path";  // 手动设置的U盘路径
    private static final String KEY_LAST_DETECTED_SD_PATH = "last_detected_sd_path";  // 上次自动检测到的U盘路径（缓存）
    
    // 存储位置常量
    public static final String STORAGE_INTERNAL = "internal";  // 内部存储
    public static final String STORAGE_EXTERNAL_SD = "external_sd";  // U盘（默认）
    
    // U盘回退提示标志（每次冷启动后重置）
    private static boolean sdFallbackShownThisSession = false;
    
    // 悬浮窗配置
    private static final String KEY_FLOATING_WINDOW_ALPHA = "floating_window_alpha";  // 悬浮窗透明度

    // 全屏遮罩：压暗导航地图。跟超级后视镜一样是系统悬浮窗。
    private static final String KEY_DIM_ENABLED = "dim_overlay_enabled";
    private static final String KEY_DIM_OPACITY = "dim_overlay_opacity";
    private static final String KEY_DIM_BRIGHTNESS = "dim_overlay_brightness";
    private static final String KEY_DIM_WARMTH = "dim_overlay_warmth";
    private static final String KEY_DIM_PASS_THROUGH = "dim_overlay_pass_through";
    public static final int DIM_OPACITY_DEFAULT = 90;
    public static final int DIM_BRIGHTNESS_DEFAULT = 0;
    public static final int DIM_WARMTH_DEFAULT = 0;
    
    // 存储清理配置
    private static final String KEY_VIDEO_STORAGE_LIMIT_GB = "video_storage_limit_gb";  // 视频存储限制（GB）
    private static final String KEY_PHOTO_STORAGE_LIMIT_GB = "photo_storage_limit_gb";  // 图片存储限制（GB）
    
    // 分段录制配置
    
    // 录制状态显示配置
    private static final String KEY_RECORDING_STATS_ENABLED = "recording_stats_enabled";  // 录制状态显示开关


    // 超级后视镜：把环视合成流里后方那一路单独放大显示
    private static final String KEY_REARVIEW_ENABLED = "rearview_enabled";        // 总开关
    private static final String KEY_REARVIEW_FISHEYE = "rearview_fisheye";        // 鱼眼校正开关
    private static final String KEY_PHOTO_FISHEYE = "photo_fisheye";              // 图片回看的鱼眼校正开关
    private static final String KEY_RAW_FRAME_DUMP = "raw_frame_dump";            // 拍照时另存原始整帧（工程模式）
    private static final String KEY_GPU_FISHEYE_PREVIEW = "gpu_fisheye_preview";  // 预览鱼眼校正走 GPU 逐像素（开发者选项）
    private static final String KEY_GPU_FISHEYE_VIDEO = "gpu_fisheye_video";      // 视频回看鱼眼校正走 GPU 逐像素（开发者选项）
    private static final String KEY_CAMERA_HOLDER_SUSPECTS = "camera_holder_suspects";  // 记录可能占用摄像头的应用（开发者选项）
    private static final String KEY_PHOTO_FISHEYE_FOV = "photo_fisheye_fov";      // 图片回看的校正视野
    private static final String KEY_REARVIEW_FOV = "rearview_fov";                // 目标视野（度）
    private static final String KEY_REARVIEW_WIDTH = "rearview_width";            // 窗口宽度（px）
    private static final String KEY_REARVIEW_HEIGHT = "rearview_height";          // 窗口高度（px）
    private static final String KEY_CABIN_ENABLED = "cabin_passenger_enabled";
    private static final String KEY_CABIN_WIDTH = "cabin_passenger_width";
    private static final String KEY_CABIN_HEIGHT = "cabin_passenger_height";
    private static final String KEY_CABIN_X = "cabin_passenger_x";
    private static final String KEY_CABIN_Y = "cabin_passenger_y";
    private static final String KEY_REARVIEW_PAN = "rearview_pan";                // 上下平移，0..1
    private static final String KEY_REARVIEW_LANE = "rearview_lane";              // 当前显示哪一路
    private static final String KEY_REARVIEW_FRONT_REAR = "rearview_front_rear";  // 只在前后之间切换
    private static final String KEY_REARVIEW_GUIDE_SEEN = "rearview_guide_seen";  // 后视镜使用指南是否弹过
    private static final String KEY_UPDATE_BETA = "update_include_beta";  // 检查更新是否接收 Beta 版
    private static final String KEY_DRIVE_CLIENT_ID = "drive_client_id";
    private static final String KEY_DRIVE_CLIENT_SECRET = "drive_client_secret";
    private static final String KEY_DRIVE_REFRESH = "drive_refresh_token";
    private static final String KEY_DRIVE_ACCESS = "drive_access_token";
    private static final String KEY_DRIVE_ACCESS_EXPIRY = "drive_access_expiry";
    private static final String KEY_DRIVE_FOLDER = "drive_folder_id";
    private static final String KEY_REARVIEW_X = "rearview_x";                    // 窗口位置
    private static final String KEY_REARVIEW_Y = "rearview_y";


    // 中转写入配置
    private static final String KEY_RELAY_WRITE_ENABLED = "relay_write_enabled";  // 中转写入开关（U盘存储时）


    // 时间角标配置
    private static final String KEY_TIMESTAMP_WATERMARK_ENABLED = "timestamp_watermark_enabled";  // 时间角标开关
    private static final String KEY_WATERMARK_SPEC_ENABLED = "watermark_spec_enabled";  // 角标附带录制规格
    private static final String KEY_PHOTO_VIA_JPEG = "photo_via_jpeg";
    private static final String KEY_INFO_BAR = "info_bar_enabled";  // 录像下方的行驶信息条
    private static final String KEY_VEHICLE_STATUS = "vehicle_status_panel";  // 主界面的车辆状态面板（试验性）
    private static final String KEY_INFO_BAR_ITEMS = "info_bar_items";  // 信息条上放哪几项（系统信息里勾的）
    private static final String KEY_INFO_BAR_ALL = "info_bar_all";  // 开发者：连没验证的栏目一起启用
    private static final String KEY_SIDE_POPUP = "side_popup_enabled";  // 打转向灯弹侧视
    private static final String KEY_SIDE_POPUP_SCREEN = "side_popup_screen";  // 侧视弹在中控；和抬头显示各自开关
    private static final String KEY_SIDE_POPUP_HUD = "side_popup_hud";  // 侧视投到驾驶员抬头显示
    private static final String KEY_SIDE_POPUP_HUD_WIDTH = "side_popup_hud_width";  // 抬头显示上的宽度，屏宽的百分比
    // 新键。2.11.6 的 side_popup_hud_height 默认写过 100，那一版画面更差，不能沿用。
    private static final String KEY_SIDE_POPUP_HUD_HEIGHT = "side_popup_hud_frame_height";
    private static final String KEY_SIDE_POPUP_HUD_LEFT = "side_popup_hud_left_only";  // 左右相机都贴抬头显示左沿
    private static final String KEY_BOTH_MIRRORS_HUD = "both_mirrors_on_hud";
    /** Super mirror window on the driver HUD instead of the centre screen (shortcut toggles it). */
    private static final String KEY_REAR_VIEW_HUD = "rear_view_on_hud";  // 左右侧视两块都投到抬头显示
    private static final String KEY_BOTH_MIRRORS = "both_mirrors_enabled";  // 快捷键同时打开左右侧视
    private static final String KEY_SIDE_POPUP_MIN_SPEED = "side_popup_min_speed";  // 侧视弹窗的车速门槛 km/h
    /** 默认 30 km/h：再慢原厂自己会弹侧方小窗。 */
    public static final int SIDE_POPUP_DEFAULT_MIN_SPEED = 30;
    public static final int SIDE_POPUP_MAX_MIN_SPEED = 80;
    private static final String KEY_SIDE_POPUP_STRAIGHTEN = "side_popup_straighten";  // 侧视拉直鱼眼
    private static final String KEY_SIDE_POPUP_STYLE = "side_popup_style";
    private static final String KEY_SIDE_POPUP_DOOR = "side_popup_door";
    private static final String KEY_SIDE_POPUP_WARNING = "side_popup_warning";
    private static final String KEY_SIDE_POPUP_WARNING_MIN_SPEED = "side_popup_warning_min_speed";
    /** The car's warning alone (no turn signal) shows the side and blinks the lights only from this speed, km/h. */
    public static final int SIDE_POPUP_DEFAULT_WARNING_MIN_SPEED = 60;
    public static final int SIDE_POPUP_MAX_WARNING_MIN_SPEED = 120;
    private static final String KEY_BSD_SNIFFER = "bsd_sniffer";
    private static final String KEY_SIGNAL_RECORDER = "signal_recorder";
    private static final String KEY_BSD_LEFT_ID = "bsd_warn_left_id";
    private static final String KEY_BSD_LEFT_VALUE = "bsd_warn_left_value";
    private static final String KEY_BSD_RIGHT_ID = "bsd_warn_right_id";
    private static final String KEY_BSD_RIGHT_VALUE = "bsd_warn_right_value";
    private static final String KEY_SIDE_POPUP_OVER_FACTORY = "side_popup_over_factory";
    private static final String KEY_SIDE_POPUP_INSTANT = "side_popup_instant";  // D 档时备着相机，打灯即出画面
    private static final String KEY_SIDE_POPUP_CLOSE_DELAY_MS = "side_popup_close_delay_ms";  // 灯灭后再留多少毫秒
    private static final String KEY_SIDE_POPUP_SIZE = "side_popup_size";  // 边长，屏幕高度的百分比
    private static final String KEY_SIDE_POPUP_VERTICAL = "side_popup_vertical";  // 上下位置，0 顶 100 底
    /** 以毫秒存：按秒只有 0–3 四档，车机那条很宽的滑块拖一小段根本不动（PR 作者 2026-10-01 实车）。 */
    public static final int SIDE_POPUP_MAX_CLOSE_DELAY_MS = 3000;
    public static final int SIDE_POPUP_DEFAULT_CLOSE_DELAY_MS = 500;
    public static final int SIDE_POPUP_MIN_SIZE_PERCENT = 25;
    public static final int SIDE_POPUP_MAX_SIZE_PERCENT = 90;
    public static final int SIDE_POPUP_DEFAULT_SIZE_PERCENT = 55;
    private static final String KEY_SIDE_POPUP_FOV = "side_popup_fov";  // 虚拟相机视野（度）
    private static final String KEY_SIDE_POPUP_YAW = "side_popup_yaw";  // 往车尾转多少度，负数往车头
    private static final String KEY_SIDE_POPUP_PITCH = "side_popup_pitch";  // 往上（车外）转多少度，负数往下
    private static final String KEY_SIDE_POPUP_ROLL = "side_popup_roll";  // 旧：左右共用，读时迁到左右键
    private static final String KEY_SIDE_POPUP_ROLL_LEFT = "side_popup_roll_left";
    private static final String KEY_SIDE_POPUP_ROLL_RIGHT = "side_popup_roll_right";
    /** 默认值按项目所有者实车调好的（2026-10-18）：视野 86°，往车尾转 52°，往上 17°，左右各转 37°。 */
    public static final int SIDE_POPUP_DEFAULT_FOV = 86;
    public static final int SIDE_POPUP_DEFAULT_YAW = 52;
    public static final int SIDE_POPUP_DEFAULT_PITCH = 17;
    public static final int SIDE_POPUP_DEFAULT_ROLL = 37;
    /** Left side rotates the other way (project owner on the car, 2026-10-24). Right keeps 37°. */
    public static final int SIDE_POPUP_DEFAULT_ROLL_LEFT = -37;
    private static final String KEY_FORCE_H264_ENCODING = "force_h264_encoding";  // 拍照走相机 JPEG 通道
    private static final String KEY_LICENSE_PLATE = "license_plate";  // 车牌号（可选）
    private static final String KEY_LICENSE_PLATE_ENABLED = "license_plate_enabled";

    // 亮度/降噪调节配置
    private static final String KEY_IMAGE_ADJUST_ENABLED = "image_adjust_enabled";  // 是否启用亮度/降噪调节
    private static final String KEY_EXPOSURE_COMPENSATION = "exposure_compensation";  // 曝光补偿值
    private static final String KEY_AWB_MODE = "awb_mode";  // 白平衡模式
    private static final String KEY_TONEMAP_MODE = "tonemap_mode";  // 色调映射模式
    private static final String KEY_EDGE_MODE = "edge_mode";  // 边缘增强模式
    private static final String KEY_NOISE_REDUCTION_MODE = "noise_reduction_mode";  // 降噪模式
    private static final String KEY_EFFECT_MODE = "effect_mode";  // 特效模式
    
    // 白平衡模式常量（对应 CameraMetadata.CONTROL_AWB_MODE_*）
    public static final int AWB_MODE_DEFAULT = -1;  // 默认（不设置）
    public static final int AWB_MODE_AUTO = 1;  // 自动
    public static final int AWB_MODE_INCANDESCENT = 2;  // 白炽灯
    public static final int AWB_MODE_FLUORESCENT = 3;  // 荧光灯
    public static final int AWB_MODE_WARM_FLUORESCENT = 4;  // 暖荧光灯
    public static final int AWB_MODE_DAYLIGHT = 5;  // 日光
    public static final int AWB_MODE_CLOUDY_DAYLIGHT = 6;  // 阴天
    public static final int AWB_MODE_TWILIGHT = 7;  // 黄昏
    public static final int AWB_MODE_SHADE = 8;  // 阴影
    
    // 色调映射模式常量（对应 CameraMetadata.TONEMAP_MODE_*）
    public static final int TONEMAP_MODE_DEFAULT = -1;  // 默认（不设置）
    public static final int TONEMAP_MODE_CONTRAST_CURVE = 0;  // 对比度曲线
    public static final int TONEMAP_MODE_FAST = 1;  // 快速
    public static final int TONEMAP_MODE_HIGH_QUALITY = 2;  // 高质量
    
    // 边缘增强模式常量（对应 CameraMetadata.EDGE_MODE_*）
    public static final int EDGE_MODE_DEFAULT = -1;  // 默认（不设置）
    public static final int EDGE_MODE_OFF = 0;  // 关闭
    public static final int EDGE_MODE_FAST = 1;  // 快速
    public static final int EDGE_MODE_HIGH_QUALITY = 2;  // 高质量
    
    // 降噪模式常量（对应 CameraMetadata.NOISE_REDUCTION_MODE_*）
    public static final int NOISE_REDUCTION_DEFAULT = -1;  // 默认（不设置）
    public static final int NOISE_REDUCTION_OFF = 0;  // 关闭
    public static final int NOISE_REDUCTION_FAST = 1;  // 快速
    public static final int NOISE_REDUCTION_HIGH_QUALITY = 2;  // 高质量
    
    // 特效模式常量（对应 CameraMetadata.CONTROL_EFFECT_MODE_*）
    public static final int EFFECT_MODE_DEFAULT = -1;  // 默认（不设置）
    public static final int EFFECT_MODE_OFF = 0;  // 关闭
    public static final int EFFECT_MODE_MONO = 1;  // 黑白
    public static final int EFFECT_MODE_NEGATIVE = 2;  // 负片
    public static final int EFFECT_MODE_SOLARIZE = 3;  // 曝光过度
    public static final int EFFECT_MODE_SEPIA = 4;  // 怀旧
    public static final int EFFECT_MODE_AQUA = 6;  // 水蓝

    /** 悬浮窗按钮的默认不透明度（%）。 */
    public static final int FLOATING_ALPHA_DEFAULT = 95;

    // ---- 悬浮按钮的默认位置（2026-09-24 实车调好后测得，见诊断报告第 7 节）----
    //
    // 3200x2000、密度 1.5 的屏上，92 dp 的按钮拖到了 (2881, 29)。
    // 按离右边、离上边多远记，单位 dp：换一块尺寸不同的屏，按钮照样贴在右上角同一个地方，
    // 不会跑到画面外面；按钮调大调小，往左长，右边留的空不变。

    /** 按钮右边到屏幕右边：3200 − 2881 − 138（92 dp）= 181 px，÷ 1.5。 */
    public static final float DEFAULT_FLOATING_RIGHT_MARGIN_DP = 120.67f;
    /** 按钮上边到屏幕上边：29 px，÷ 1.5。 */
    public static final float DEFAULT_FLOATING_TOP_MARGIN_DP = 19.33f;

    /** 默认位置的 X（窗口左上角，像素）。 */
    public static int defaultFloatingX(int screenWidth, int buttonSizePx, float density) {
        return screenWidth - buttonSizePx - Math.round(DEFAULT_FLOATING_RIGHT_MARGIN_DP * density);
    }

    /** 默认位置的 Y（窗口左上角，像素）。 */
    public static int defaultFloatingY(float density) {
        return Math.round(DEFAULT_FLOATING_TOP_MARGIN_DP * density);
    }
    
    // 录制模式常量
    public static final String RECORDING_MODE_AUTO = "auto";  // 自动（根据车型决定）
    public static final String RECORDING_MODE_MEDIA_RECORDER = "media_recorder";  // MediaRecorder（硬件编码）
    public static final String RECORDING_MODE_CODEC = "codec";  // MediaCodec（软编码）
    
    // 码率等级常量
    public static final String BITRATE_LOW = "low";        // 低码率（计算值的50%）
    public static final String BITRATE_MEDIUM = "medium";  // 中码率（计算值，默认）
    public static final String BITRATE_HIGH = "high";      // 高码率（计算值的150%）
    
    private static final String KEY_CAMERA_OVERRIDE_PREFIX = "zeekr_camera_override_";  // 手动指定的相机映射
    private static final String KEY_SLOT_MAP_PREFIX = "slot_map_";  // 存下的槽位映射（按车型），见 getStoredSlotMap


    public static final String CAR_MODEL_ZEEKR_7X_MULTI = "zeekr_7x_multi";  // 极氪7X（环视合成流 + 两路座舱）
    
    private final SharedPreferences prefs;
    private final Context context;

    public AppConfig(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        // 开发者模式是存着的（见 DeveloperMode）；进程里谁先建 AppConfig 谁把它读进来
        com.kooo.evcam.settings.DeveloperMode.init(this.context);
        repairInvalidSettings();
    }
    
    // ==================== 首次启动相关方法 ====================
    
    /**
     * 检查是否为首次启动
     * @return true 表示首次启动（新安装后第一次打开）
     */
    public boolean isFirstLaunch() {
        return prefs.getBoolean(KEY_FIRST_LAUNCH, true);
    }
    
    /**
     * 标记首次启动已完成
     */
    public void setFirstLaunchCompleted() {
        prefs.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply();
        AppLog.d(TAG, "首次启动标记已设置为完成");
    }


    // ==================== 开机自启动 ====================

    public void setAutoStartOnBoot(boolean enabled) {
        // 用户亲手设过，合并前的旧键就没有再合并的必要
        prefs.edit().putBoolean(KEY_AUTO_START_ON_BOOT, enabled)
                .remove(KEY_AUTO_START_ON_BOOT_LEGACY).apply();
        AppLog.d(TAG, "开机自启动: " + (enabled ? "开" : "关"));
    }

    /** 熄屏录制默认最多不让车机睡 1 小时（项目所有者 2026-09-27 定）。 */
    public static final int DEFAULT_SCREEN_OFF_WAKE_MINUTES = 60;

    /**
     * 熄屏录制最多不让车机睡多久（分钟）。用户在设置里按小时填，可带小数（24、30 都行）。
     *
     * <p>从熄屏那一刻起算。熄屏 v3 起熄屏是屏幕真黑了（车辆信号判的，车主下车关门那一下；平台笔记 §3.6「屏幕真黑了」），
     * 不再是几分钟后车机下电时的安卓熄屏。到点照熄屏那张表再判（规格 §3.1）。</p>
     */
    public int getScreenOffWakeMinutes() {
        int minutes = readInt(KEY_SCREEN_OFF_WAKE_MINUTES, DEFAULT_SCREEN_OFF_WAKE_MINUTES);
        return minutes > 0 ? minutes : DEFAULT_SCREEN_OFF_WAKE_MINUTES;
    }

    public void setScreenOffWakeMinutes(int minutes) {
        prefs.edit().putInt(KEY_SCREEN_OFF_WAKE_MINUTES, Math.max(1, minutes)).apply();
    }

    /**
     * 开机自启动（规格 §1、§3）：App 不在了要不要自己回来。一个开关管两件事 ——
     * 保活（WorkManager 任务、广播拉起、每分钟的 TIME_TICK、ContentProvider 起前台服务、
     * 系统对 START_STICKY 服务的重启）让进程尽量活着、被杀了拉回来；回来之后 {@code Recovery}
     * 按设置恢复悬浮按钮、超级后视镜和自动录制。关 = 被杀了不回来、也不恢复。默认开。
     */
    public boolean isAutoStartOnBoot() {
        mergeAutoStartSwitches();
        return prefs.getBoolean(KEY_AUTO_START_ON_BOOT, true);
    }

    /**
     * 2.10.4 之前「开机自启动」和「保持后台运行」是两个开关，任一开着，合并后的就开（项目所有者 2026-10-08 定）。
     * 旧「开机自启动」键还在就说明没合并过：算一次、写入、删旧键，之后用户再关不会被旧值翻回来。
     */
    private void mergeAutoStartSwitches() {
        if (!prefs.contains(KEY_AUTO_START_ON_BOOT_LEGACY)) {
            return;
        }
        boolean on = prefs.getBoolean(KEY_AUTO_START_ON_BOOT, true)
                || prefs.getBoolean(KEY_AUTO_START_ON_BOOT_LEGACY, false);
        prefs.edit().putBoolean(KEY_AUTO_START_ON_BOOT, on)
                .remove(KEY_AUTO_START_ON_BOOT_LEGACY).apply();
        AppLog.i(TAG, "开机自启动：「保持后台运行」并入，合并结果 " + (on ? "开" : "关"));
    }
    
    /**
     * 设置启动自动录制
     * @param enabled true 表示启用启动自动录制
     */
    public void setAutoStartRecording(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_START_RECORDING, enabled).apply();
        AppLog.d(TAG, "启动自动录制设置: " + (enabled ? "启用" : "禁用"));
    }
    
    /**
     * 获取启动自动录制设置
     * @return true 表示启用启动自动录制
     */
    public boolean isAutoStartRecording() {
        // 默认禁用启动自动录制（需要用户主动开启）
        return prefs.getBoolean(KEY_AUTO_START_RECORDING, false);
    }
    
    /**
     * 设置息屏录制（锁车录制）
     * @param enabled true 表示息屏时继续录制
     */
    public void setScreenOffRecordingEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SCREEN_OFF_RECORDING, enabled).apply();
        AppLog.d(TAG, "息屏录制设置: " + (enabled ? "启用" : "禁用"));
    }
    
    /**
     * 主界面是不是<b>因为熄屏</b>才退到后台的。
     *
     * <p>熄屏 15 秒后主界面会把自己退到后台（见 MainActivity 的 {@code scheduleBackgroundTask}）。
     * 既然是我们自己退下去的，亮屏时就该自己回来 —— 在这之前只退不回，人上车看到的是车机桌面，得自己再点一次图标。
     * 熄屏那一刻主界面在前就记（2.11 阶段 6）：车辆信号读不到时熄屏就是车机下电，几秒后就可能结束进程，等不到 15 秒。
     * 熄屏 v3 起熄屏是屏幕真黑了：车主下车那一下就记，开车门亮屏时主界面就接回来（规格 2.4）。</p>
     *
     * <p>存在配置里而不是内存字段里：退到后台之后这个界面很可能撑不到亮屏那一刻，
     * 被系统收走之后只有存下来的记号还在。所以同步落盘（commit），和「这一趟要录」一样：车机下电（安卓熄屏）后 3–5 秒进程就可能被结束，
     * 异步写可能还没落盘（2026-10-11 审查）。没变就不写 —— 主界面每次回到前台都清一次，不为它每次进一趟盘。</p>
     *
     * <p>只有这个记号在时才会把界面拉回前台。用户自己切走的、从来没进过前台的，
     * 一律不动 —— 不能因为有人点亮了屏幕就抢到最前面。</p>
     */
    public void setUiLeftForScreenOff(boolean value) {
        if (prefs.getBoolean(KEY_UI_LEFT_FOR_SCREEN_OFF, false) == value) {
            return;
        }
        prefs.edit().putBoolean(KEY_UI_LEFT_FOR_SCREEN_OFF, value).commit();
    }

    public boolean didUiLeaveForScreenOff() {
        return prefs.getBoolean(KEY_UI_LEFT_FOR_SCREEN_OFF, false);
    }

    /**
     * 息屏录制<b>存着</b>的值，不管开发者选项开没开（{@link #DEVELOPER_KEYS} 那道门不过）。
     *
     * <p>只给黑匣子和诊断报告用：开发者选项关着时，「存着是开的、实际没生效」会发生
     * （1.42.0 之前解锁不保存，每次更新都会这样）。两个值摆在一起，才看得出是这种情况。</p>
     */
    public boolean isScreenOffRecordingStoredOn() {
        return prefs.getBoolean(KEY_SCREEN_OFF_RECORDING, false);
    }

    /**
     * 熄屏持续录制（项目拥有者 2026-09-26 定）。
     *
     * <p>停车前在录像（手动、自动都算），熄屏（屏幕真黑了）后接着录环视；两路座舱屏幕黑满 30 秒放开，亮屏再回来
     * （项目所有者 2026-10-12，熄屏 v3）。只管录：不申请唤醒、不拉住车机；醒着的时候被存储一类打断了，收拾完、查过盘就接回。
     * 哨兵模式开着，车机一直醒着，环视一直录；没开（车也没在走），录到车机要睡（安卓熄屏，离车约 4–6 分钟后），
     * 那一刻停录、相机按次序关，亮屏后接着录（{@code ScreenOffPlan}）。关着时屏幕一黑 10 秒后停录。每一段都记黑匣子。</p>
     *
     * <p>为什么要有它（项目拥有者，实测过的事实）：下车前打开车机自己的「哨兵模式」，
     * 车机会一直醒着、只是黑屏；这时 App 开着录像，人下车、屏幕黑了，录像照样一直录。
     * 这个选项就是为了保住这件事，所以<b>默认开</b>。</p>
     *
     * <p>和开发者选项里的「息屏录制」是两回事：那个拿唤醒锁拉住车机，这个不拉。</p>
     */
    public boolean isScreenOffKeepRecording() {
        return prefs.getBoolean(KEY_SCREEN_OFF_KEEP_RECORDING, true);
    }

    public void setScreenOffKeepRecording(boolean enabled) {
        prefs.edit().putBoolean(KEY_SCREEN_OFF_KEEP_RECORDING, enabled).apply();
    }

    /**
     * 锁定影像（存储页，默认开）：回放里能锁录像和照片，锁定的不会被自动清理删掉、也不能直接删。
     * 关掉时锁定按钮收起、清理不再跳过锁定的；清单留在 U 盘上，重新打开恢复保护。见 {@code FootageLocks}。
     */
    public boolean isFootageLockEnabled() {
        return prefs.getBoolean(KEY_FOOTAGE_LOCK, true);
    }

    public void setFootageLockEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_FOOTAGE_LOCK, enabled).apply();
    }

    /**
     * 闪远光时自动锁定当前录像（存储页「锁定影像」下面，默认关 —— 自动锁的也占空间，锁满了就停录）。
     * 这是存着的值；只在「锁定影像」也开着时起作用，见 {@code AutoLock.flashEnabled}。
     */
    public boolean isFlashLockEnabled() {
        return prefs.getBoolean(KEY_FOOTAGE_LOCK_FLASH, false);
    }

    public void setFlashLockEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_FOOTAGE_LOCK_FLASH, enabled).apply();
    }

    /** 7xDash 自己的提示也写到抬头显示上（主页的开关，默认关）。见 {@code HudNotice}。 */
    public boolean isHudNotificationsEnabled() {
        return prefs.getBoolean(KEY_HUD_NOTIFICATIONS, false);
    }

    public void setHudNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_HUD_NOTIFICATIONS, enabled).apply();
    }

    /**
     * Beta features: features still being tried on the car (Where I parked, Outside speaker). Off by default: their
     * home cards are hidden and their automatic triggers do not run.
     */
    public boolean isBetaFeaturesEnabled() {
        return prefs.getBoolean(KEY_BETA_FEATURES, false);
    }

    public void setBetaFeaturesEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BETA_FEATURES, enabled).apply();
    }

    /** OBD2 (beta): the adapter last connected, null before the first time. */
    public String getObdAdapter() {
        return prefs.getString(KEY_OBD_ADAPTER, null);
    }

    public void setObdAdapter(String adapter) {
        prefs.edit().putString(KEY_OBD_ADAPTER, adapter).apply();
    }

    public String getObdAdapterName() {
        return prefs.getString(KEY_OBD_ADAPTER_NAME, null);
    }

    public void setObdAdapterName(String name) {
        prefs.edit().putString(KEY_OBD_ADAPTER_NAME, name).apply();
    }

    /** Anonymous usage stats (see {@link com.kooo.evcam.analytics.Analytics}): the last answer. Off until one. */
    public boolean isUsageStatsEnabled() {
        return prefs.getBoolean(KEY_USAGE_STATS, false);
    }

    /** Whether the first-open question stops asking (ticked "Remember my choice", or set in Settings). */
    public boolean isUsageStatsRemembered() {
        return prefs.getBoolean(KEY_USAGE_STATS_REMEMBERED, false);
    }

    public void setUsageStats(boolean enabled, boolean remember) {
        prefs.edit()
                // Pin crash reports to what they are now, so this does not change them
                .putBoolean(KEY_CRASH_REPORTS, isCrashReportsEnabled())
                .putBoolean(KEY_USAGE_STATS, enabled)
                .putBoolean(KEY_USAGE_STATS_REMEMBERED, remember)
                .apply();
    }

    /**
     * Anonymous crash reports. Before 1.5.7 they were part of usage stats, so with no answer of
     * its own a remembered yes to usage stats counts as yes here too.
     */
    public boolean isCrashReportsEnabled() {
        if (prefs.contains(KEY_CRASH_REPORTS)) {
            return prefs.getBoolean(KEY_CRASH_REPORTS, false);
        }
        return isUsageStatsEnabled() && isUsageStatsRemembered();
    }

    /** Set in Settings: a remembered answer, like the usage stats switch. */
    public void setCrashReports(boolean enabled) {
        prefs.edit()
                .putBoolean(KEY_CRASH_REPORTS, enabled)
                .putBoolean(KEY_USAGE_STATS_REMEMBERED, true)
                .apply();
    }

    /** The first-open question's answer: both choices at once, remembered. */
    public void setConsent(boolean usageStats, boolean crashReports) {
        prefs.edit()
                .putBoolean(KEY_USAGE_STATS, usageStats)
                .putBoolean(KEY_CRASH_REPORTS, crashReports)
                .putBoolean(KEY_USAGE_STATS_REMEMBERED, true)
                .apply();
    }

    /** Which version of the first-open question was last shown (0: none, or the one before 1.5.7). */
    public int getConsentAsked() {
        return prefs.getInt(KEY_CONSENT_ASKED, 0);
    }

    public void setConsentAsked(int version) {
        prefs.edit().putInt(KEY_CONSENT_ASKED, version).apply();
    }

    /** Where did I park: read the floor and bay signs every time the car goes into P. On by default. */
    public boolean isParkingAutoEnabled() {
        return prefs.getBoolean(KEY_PARKING_AUTO, true);
    }

    public void setParkingAutoEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_PARKING_AUTO, enabled).apply();
    }

    /** Where did I park: keep reading the pillar signs while creeping under 3 km/h. Off by default. */
    public boolean isParkingCreepEnabled() {
        return prefs.getBoolean(KEY_PARKING_CREEP, false);
    }

    public void setParkingCreepEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_PARKING_CREEP, enabled).apply();
    }

    /**
     * 抬头显示通知卡片的左边，按屏宽的百分比。实车上整块屏的最左边看不到，
     * 所以默认往里挪；设置里可以调，调的时候抬头显示上会弹一张试看的卡片。
     */
    public static final int HUD_NOTICE_LEFT_MIN = 0;
    public static final int HUD_NOTICE_LEFT_MAX = 60;
    public static final int HUD_NOTICE_LEFT_DEFAULT = 20;

    public int getHudNoticeLeftPercent() {
        int v = prefs.getInt(KEY_HUD_NOTICE_LEFT, HUD_NOTICE_LEFT_DEFAULT);
        return Math.max(HUD_NOTICE_LEFT_MIN, Math.min(HUD_NOTICE_LEFT_MAX, v));
    }

    public void setHudNoticeLeftPercent(int percent) {
        prefs.edit().putInt(KEY_HUD_NOTICE_LEFT, percent).apply();
    }

    /** 卡片右边离屏右沿多少（屏宽的百分比）：实车最右边一截也看不到。 */
    public static final int HUD_NOTICE_RIGHT_DEFAULT = 20;

    public int getHudNoticeRightPercent() {
        int v = prefs.getInt(KEY_HUD_NOTICE_RIGHT, HUD_NOTICE_RIGHT_DEFAULT);
        return Math.max(HUD_NOTICE_LEFT_MIN, Math.min(HUD_NOTICE_LEFT_MAX, v));
    }

    public void setHudNoticeRightPercent(int percent) {
        prefs.edit().putInt(KEY_HUD_NOTICE_RIGHT, percent).apply();
    }

    /** 设置页显示全部设置项；默认关（只显示常用的，见 {@code SettingsLevel}）。 */
    public boolean isSettingsShowAll() {
        return prefs.getBoolean(KEY_SETTINGS_SHOW_ALL, false);
    }

    public void setSettingsShowAll(boolean all) {
        prefs.edit().putBoolean(KEY_SETTINGS_SHOW_ALL, all).apply();
    }

    /**
     * 熄屏录制（开发者选项，规格 §3.1）有没有生效：熄屏时在录像就接着录环视（座舱屏幕黑满 30 秒放开，熄屏 v3），
     * 并拿住唤醒锁不让车机睡，最长 {@link #getScreenOffWakeMinutes()} 分钟；到点照熄屏那张表再判（{@code ScreenOffPlan}）。
     *
     * <p>没在录时不拿锁，空闲时也不再留着相机（大纲 §7 第 5 问，项目所有者 2026-10-11「按建议」：照登记表）：
     * 熄屏时主界面不算看得见、预览不算有人要，座舱谁都不要，也不保持，于是相机照登记表按次序关 —— 车机要睡
     * （安卓熄屏，哨兵模式没开、车没在走）的话当场按次序关。以前这个开关开着时主界面熄屏不退后台、相机一直开着。主界面熄屏时照旧不退后台（只是界面，不管相机）。</p>
     */
    public boolean isScreenOffRecordingEnabled() {
        // 默认关。归开发者选项管：关着时按关算，存着的值不动（DEVELOPER_KEYS）
        return readBoolean(KEY_SCREEN_OFF_RECORDING, false);
    }

    /**
     * 设置录制模式
     * @param mode 录制模式（auto/media_recorder/codec）
     */
    public void setRecordingMode(String mode) {
        writeEnum(SettingsRegistry.RECORDING_MODE, mode);
        AppLog.d(TAG, "录制模式设置: " + mode);
    }
    
    /**
     * 获取录制模式。归开发者选项管，关着开发者选项时是默认的自动。
     * @return 录制模式，默认为自动
     */
    public String getRecordingMode() {
        return readEnum(SettingsRegistry.RECORDING_MODE);
    }
    
    /**
     * 判断是否应该使用 Codec 录制模式
     * @return true 表示应该使用 CodecVideoRecorder
     */
    public boolean shouldUseCodecRecording() {
        // 2026-10-26 起录像只有一个引擎：MediaCodec，编码器整场不停、按关键帧切段（CodecVideoRecorder）。
        // 「录制模式」不再给选；旧设置里存着的 media_recorder 不再起作用
        return true;
    }
    
    // ==================== 码率配置相关方法 ====================


    /**
     * 根据分辨率和帧率计算码率（bps）
     * 公式：像素数 × 帧率 × 0.1
     * @param width 宽度
     * @param height 高度
     * @param frameRate 帧率
     * @return 计算出的码率（bps）
     */
    public static int calculateBitrate(int width, int height, int frameRate) {
        // 像素数 × 帧率 × 0.1
        long bitrate = (long) width * height * frameRate / 10;
        return (int) bitrate;
    }
    
    /**
     * 同上，但码率等级由调用方给。
     *
     * <p>等级现在写在每一路自己的配置里，而不是一个全局键 —— 取值的地方变了，
     * 这条公式没变。</p>
     */
    public static int actualBitrate(String level, int width, int height, int frameRate) {
        int baseBitrate = calculateBitrate(width, height, frameRate);
        switch (level == null ? "" : level) {
            case BITRATE_LOW:
                // 50%，取整到 0.5Mbps
                return roundToHalfMbps(baseBitrate / 2);
            case BITRATE_HIGH:
                // 150%，取整到 0.5Mbps
                return roundToHalfMbps(baseBitrate * 3 / 2);
            case BITRATE_MEDIUM:
            default:
                // 100%，取整到 0.5Mbps
                return roundToHalfMbps(baseBitrate);
        }
    }
    
    /**
     * 将码率四舍五入到最接近的 0.5Mbps
     * @param bitrate 原始码率（bps）
     * @return 四舍五入后的码率（bps）
     */
    private static int roundToHalfMbps(int bitrate) {
        // 转换为 0.5Mbps 的倍数
        int halfMbps = 500000;
        int rounded = ((bitrate + halfMbps / 2) / halfMbps) * halfMbps;
        // 最小 0.5Mbps，最大 20Mbps
        return Math.max(halfMbps, Math.min(rounded, 20000000));
    }
    
    
    // ==================== 帧率配置相关方法 ====================


    /**
     * 实际使用的录制帧率。
     *
     * <p>只由「录制帧率」一个设置决定：选「原始帧率」就跟随硬件，否则用选中的数值。
     * 旧的「标准/低」等级已整体删除 —— 它的界面在 0.6.1 合并两个帧率控件时就撤掉了，
     * 此后只是为了被迁移而存在，留着只会让「我到底在用多少帧录」多一个变量。</p>
     *
     * @param hardwareMaxFps 硬件支持的最大帧率
     * @return 实际使用的帧率
     */
    /**
     * 读不到相机声明时，录制链路当作「硬件最大帧率」用的兜底值。
     *
     * <p>只在 {@code CameraCapabilities.declaredMaxFps()} 拿不到数时才会用到 ——
     * 相机说得出话就听相机的，这个数不参与决策。</p>
     */
    public static final int RECORDER_MAX_FPS = 25;

    /**
     * 「不限制帧率」。
     *
     * <p>0 而不是某个很大的数：下游拿到 0 就知道「不要设任何门槛」，
     * 拿到 999 还得先判断这是不是一个真实的目标值。</p>
     */

    // ==================== 手动指定相机映射 ====================

    /**
     * 覆盖某个槽位使用的相机 id。
     *
     * <p>自动分配是「合成流按能力找、其余按 id 顺序补」，这在多路配置里只是猜测 ——
     * Camera2 无法告诉我们哪一路是后排、哪一路是驾驶位。这里允许直接指定。</p>
     *
     * @param slot     槽位：front / back / left
     * @param cameraId 相机 id；传 null 或空表示恢复自动
     */
    public void setCameraOverride(String slot, String cameraId) {
        String key = KEY_CAMERA_OVERRIDE_PREFIX + slot;
        if (cameraId == null || cameraId.trim().isEmpty()) {
            prefs.edit().remove(key).apply();
        } else {
            prefs.edit().putString(key, cameraId).apply();
        }
        AppLog.d(TAG, "相机映射覆盖 " + slot + " = " + cameraId);
    }

    /** 返回 null 表示该槽位走自动分配。归开发者选项管：关着时一律自动分配。 */
    public String getCameraOverride(String slot) {
        String value = readString(KEY_CAMERA_OVERRIDE_PREFIX + slot, null);
        return (value == null || value.trim().isEmpty()) ? null : value;
    }

    /** 是否有任何槽位被手动指定过。 */
    public boolean hasCameraOverride() {
        for (String slot : CAMERA_OVERRIDE_SLOTS) {
            if (getCameraOverride(slot) != null) {
                return true;
            }
        }
        return false;
    }

    /** 清掉所有手动指定，全部恢复自动。 */
    public void clearCameraOverrides() {
        SharedPreferences.Editor editor = prefs.edit();
        for (String slot : CAMERA_OVERRIDE_SLOTS) {
            editor.remove(KEY_CAMERA_OVERRIDE_PREFIX + slot);
        }
        editor.apply();
        AppLog.i(TAG, "相机映射已全部恢复自动");
    }

    // ==================== 存下的槽位映射（2.11 阶段 6） ====================

    /**
     * 存下的槽位映射，按车型存（大纲 §1 CameraManagerHolder）：上一次相机列表完整时分好的三路相机 id、环视是不是真合成流、
     * 合成流尺寸，外加那时的手动指定。编码和读回在 {@code ZeekrMultiPlan.Stored} 里，这里只存一行字。
     *
     * <p>为什么存：车机拿着后座舱（相机 1）时它不在相机列表里，这时冷启动照列表分，后座舱这一格就没有了，以后既认不出、
     * 也开不了。列表不完整时照存下的建，少的那一路照样建出来，交给通道调度判「不在」。不归开发者选项管：这是车的事实，不是设置。</p>
     *
     * @return 存着的那一行；没存过是 null
     */
    public String getStoredSlotMap(String carModel) {
        return prefs.getString(KEY_SLOT_MAP_PREFIX + carModel, null);
    }

    /** 存下这个车型的槽位映射（建管线的那条线程上调；只在变了时写）。 */
    public void setStoredSlotMap(String carModel, String encoded) {
        prefs.edit().putString(KEY_SLOT_MAP_PREFIX + carModel, encoded).apply();
    }


    // ==================== 归开发者选项管的设置 ====================

    /** 「摄像头映射」能手动指定的三格。 */
    private static final String[] CAMERA_OVERRIDE_SLOTS = {"front", "back", "left"};

    /**
     * 归开发者选项管的设置，按存储键列（项目所有者 2026-10-05：关闭开发者选项后，「其中的功能停止生效」）。
     *
     * <h3>规则只有一条</h3>
     *
     * <p>开发者选项关着时，这些键<b>按没存过算</b>：getter 读到的是默认值，而每一项的默认值就是
     * 普通用户用的那个值 —— 关、自动、U 盘。存着的值不动，再打开开发者选项就回来。
     * 判断只在 {@link #readsAsUnset} 这一处，读取走 {@link #readBoolean} 这几个；
     * 用的地方照旧调原来的 getter，不用各自再问开发者模式。</p>
     *
     * <p>什么时候按新的算，和改这一项本身一样，看它在哪一刻被读：开录时读的（存储位置、中转写入、
     * 强制 H.264）从下一次开录起；建相机时读的（录制模式、相机映射、画面调节、预览走 GPU）
     * 从下一次启动应用起；熄屏录制从下一次熄屏起；拍照另存整帧从下一张起；视频回看走 GPU 从下一次打开回看起；
     * 记录可能占用摄像头的应用从下一次别的程序占用或放开相机起。</p>
     *
     * <p>收进来的有两种：开发者选项分区里的设置（{@code preferences.xml} 的 {@code screen_developer}）；
     * 别的分区里只有开发者才选得了的值 —— 存储位置选内置存储、中转写入（先写内置存储）。
     * 分区里只是动作的几行（恢复画面调节默认值、权限、修复录像、归档）不存设置，不在这里。
     * 画面调节的几个参数也不在：它们只在「画面调节」开着时才用到；按没存过算的话，
     * 画面调节窗口在开发者选项关着时建好、打开后再存一次，就把存着的参数冲掉了。</p>
     *
     * <p>加一项开发者设置 = 把它的键加进这里，并让它的默认值就是关着时该用的值。
     * {@code DeveloperSettingsTest} 对着 {@code screen_developer} 逐行核对。</p>
     */
    private static final java.util.Set<String> DEVELOPER_KEYS = developerKeys();

    private static java.util.Set<String> developerKeys() {
        java.util.Set<String> keys = new java.util.HashSet<>(java.util.Arrays.asList(
                KEY_FORCE_H264_ENCODING,              // 强制 H.264 → 关，各路按自己配置里的编码
                KEY_SCREEN_OFF_RECORDING,             // 熄屏录制 → 关
                KEY_SCREEN_OFF_WAKE_MINUTES,          // 熄屏录制的最长时长 → 默认（熄屏录制关着，用不到）
                KEY_IMAGE_ADJUST_ENABLED,             // 画面调节 → 关
                KEY_RAW_FRAME_DUMP,                   // 拍照另存原始整帧 → 关
                KEY_GPU_FISHEYE_PREVIEW,              // 预览鱼眼校正走 GPU → 关
                KEY_GPU_FISHEYE_VIDEO,                // 视频回看鱼眼校正走 GPU → 关
                KEY_CAMERA_HOLDER_SUSPECTS,           // 记录可能占用摄像头的应用 → 关
                KEY_PHOTO_VIA_JPEG,                   // 拍照使用 JPEG 输出 → 开（关着时主界面在后台拍不到画面）
                KEY_STORAGE_LOCATION,                 // 存储位置 → U 盘（内置存储只有开发者选得了）
                KEY_RELAY_WRITE_ENABLED));            // 中转写入 → 关
        for (String slot : CAMERA_OVERRIDE_SLOTS) {
            keys.add(KEY_CAMERA_OVERRIDE_PREFIX + slot);  // 相机映射 → 自动分配
        }
        return java.util.Collections.unmodifiableSet(keys);
    }

    /** 这个键此刻按没存过算吗：开发者选项关着，而它归开发者选项管。纯函数，测试直接调。 */
    static boolean readsAsUnset(String key, boolean developerUnlocked) {
        return !developerUnlocked && DEVELOPER_KEYS.contains(key);
    }

    private static boolean readsAsUnset(String key) {
        return readsAsUnset(key, com.kooo.evcam.settings.DeveloperMode.isUnlocked());
    }

    private boolean readBoolean(String key, boolean defaultValue) {
        return readsAsUnset(key) ? defaultValue : prefs.getBoolean(key, defaultValue);
    }

    private int readInt(String key, int defaultValue) {
        return readsAsUnset(key) ? defaultValue : prefs.getInt(key, defaultValue);
    }

    private String readString(String key, String defaultValue) {
        return readsAsUnset(key) ? defaultValue : prefs.getString(key, defaultValue);
    }


    // ==================== 设置项自检 ====================

    /** 每个进程只自检一次，AppConfig 到处都在 new，不必每次都查。 */
    private static volatile boolean settingsRepaired = false;

    /**
     * 校验枚举型设置项，把不在合法取值内的值修回默认值。
     *
     * <p>起因是一个真实故障：设置页显示「四宫格」，录出来却是原始长条，
     * 把选项切走再切回来就好了。这正是<b>存的值和显示的值对不上</b>的表现。</p>
     *
     * <p>设置页每个下拉框都是这么读的：</p>
     *
     * <pre>
     *   int selectedIndex = 0;
     *   for (...) if (VALUES[i].equals(current)) { selectedIndex = i; break; }
     *   spinner.setSelection(selectedIndex);
     * </pre>
     *
     * <p>存的字符串一个都没匹配上时，界面<b>默默</b>显示第 0 项，而配置里还是那个
     * 对不上的值 —— 于是屏幕上写着一回事，程序按另一回事跑；切换选项之所以能「修好」，
     * 只是因为那一下终于写进了一个两边一致的值。八个下拉框都是这个形状。</p>
     *
     * <p>与其在每个读取点各打一个补丁，不如让配置自己兜底：凡是取值不在合法集合里的
     * 枚举项，一律修回文档写明的默认值并记日志。这样无论坏值是怎么来的 ——
     * 写入被打断、版本之间合法取值变了、还是装了旧版本回去 —— 界面都不会再显示一个
     * 程序不会遵守的设置。</p>
     */
    private void repairInvalidSettings() {
        if (settingsRepaired) {
            return;
        }
        settingsRepaired = true;

        // 遍历注册表，新增设置项自动纳入自检，不必记得回来加一行
        for (SettingSpec spec : SettingsRegistry.ALL) {
            repairEnum(spec);
        }
        resetPhotoViaJpegOnce();
    }

    /** 做过一次「拍照使用 JPEG 输出改回开」的记号（2.10.12）。 */
    private static final String KEY_PHOTO_VIA_JPEG_RESET = "photo_via_jpeg_reset_2_10_12";

    /**
     * 「拍照使用 JPEG 输出」2.10.12 起锁成开（见 {@link #isPhotoViaJpegEnabled}）：以前关掉的，升级后一次性改回开。
     * 只做一次 —— 之后开发者再关，不会被这里翻回来。
     */
    private void resetPhotoViaJpegOnce() {
        if (prefs.getBoolean(KEY_PHOTO_VIA_JPEG_RESET, false)) {
            return;
        }
        boolean wasOn = prefs.getBoolean(KEY_PHOTO_VIA_JPEG, true);
        prefs.edit().putBoolean(KEY_PHOTO_VIA_JPEG, true).putBoolean(KEY_PHOTO_VIA_JPEG_RESET, true).apply();
        if (!wasOn) {
            AppLog.i(TAG, "拍照使用 JPEG 输出：以前关着，2.10.12 起一律开（只有开发者能关），已改回开");
        }
    }

    /** 一个枚举项的自检：存的值不合法就修回默认值。 */
    private void repairEnum(SettingSpec spec) {
        if (!prefs.contains(spec.key)) {
            return;  // 没存过就走默认，没什么可修的
        }
        String current = prefs.getString(spec.key, null);
        if (spec.isValid(current)) {
            return;
        }
        AppLog.w(TAG, spec.label + " 的存值「" + current + "」不在合法取值内，已修回默认「"
                + spec.defaultValue + "」");
        prefs.edit().putString(spec.key, spec.defaultValue).apply();
    }

    /**
     * 读一个枚举型设置。
     *
     * <p>一律过一遍 {@link SettingSpec#sanitize(String)} —— 不合法的值<b>根本不可能被
     * 读出来</b>，启动自检只是顺手把坏值从存储里清掉，不是唯一的防线。
     * 归开发者选项管的（录制模式）关着开发者选项时读到默认值，见 {@link #DEVELOPER_KEYS}。</p>
     */
    private String readEnum(SettingSpec spec) {
        return spec.sanitize(readString(spec.key, spec.defaultValue));
    }

    /** 写一个枚举型设置；不合法的值直接拒绝，避免把坏值写进存储。 */
    private void writeEnum(SettingSpec spec, String value) {
        if (!spec.isValid(value)) {
            AppLog.w(TAG, "拒绝把不合法的值「" + value + "」写入 " + spec.label);
            return;
        }
        prefs.edit().putString(spec.key, value).apply();
    }

    // ==================== 超级后视镜 ====================

    /**
     * 后视镜窗口的默认尺寸（px）。
     *
     * <p>宽高分开，而不是正方形：后视镜天然是横向的，喂给它的取景也是该路画面里
     * 一条横向的带 —— 硬做成正方形，要么上下留黑边，要么把两侧裁掉。</p>
     */
    public static final int REARVIEW_DEFAULT_WIDTH = 900;
    public static final int REARVIEW_DEFAULT_HEIGHT = 340;
    /** 允许的窗口尺寸范围。 */
    /**
     * 窗口尺寸下限。
     *
     * <p>不是 0：小到抓不住的话，就再也没法把它拖出来改大了 ——
     * 一个不可恢复的状态不该让人一滑就滑进去。</p>
     */
    public static final int REARVIEW_MIN_SIZE = 120;
    private static final String KEY_REARVIEW_BUTTON_MODE = "rearview_button_mode";

    public boolean isRearViewEnabled() {
        return prefs.getBoolean(KEY_REARVIEW_ENABLED, false);
    }

    public void setRearViewEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_REARVIEW_ENABLED, enabled).apply();
        AppLog.d(TAG, "超级后视镜: " + (enabled ? "开" : "关"));
    }

    /** 窗口宽度（px），上限为屏幕宽。 */
    public int getRearViewWidth(int screenWidth) {
        return clampRearViewSize(
                prefs.getInt(KEY_REARVIEW_WIDTH, REARVIEW_DEFAULT_WIDTH), screenWidth);
    }

    /** 窗口高度（px），上限为屏幕高。 */
    public int getRearViewHeight(int screenHeight) {
        return clampRearViewSize(
                prefs.getInt(KEY_REARVIEW_HEIGHT, REARVIEW_DEFAULT_HEIGHT), screenHeight);
    }

    public void setRearViewSize(int widthPx, int heightPx, int screenWidth, int screenHeight) {
        prefs.edit()
                .putInt(KEY_REARVIEW_WIDTH, clampRearViewSize(widthPx, screenWidth))
                .putInt(KEY_REARVIEW_HEIGHT, clampRearViewSize(heightPx, screenHeight))
                .apply();
    }

    public boolean isCabinPassengerEnabled() {
        return prefs.getBoolean(KEY_CABIN_ENABLED, false);
    }

    public void setCabinPassengerEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_CABIN_ENABLED, enabled).apply();
    }

    public int getCabinPassengerWidth(int screenWidth) {
        return com.kooo.evcam.zeekr.CabinWindow.clamp(
                prefs.getInt(KEY_CABIN_WIDTH, com.kooo.evcam.zeekr.CabinWindow.DEFAULT_WIDTH),
                screenWidth);
    }

    public int getCabinPassengerHeight(int screenHeight) {
        return com.kooo.evcam.zeekr.CabinWindow.clamp(
                prefs.getInt(KEY_CABIN_HEIGHT, com.kooo.evcam.zeekr.CabinWindow.DEFAULT_HEIGHT),
                screenHeight);
    }

    public void setCabinPassengerSize(int widthPx, int heightPx, int screenWidth, int screenHeight) {
        prefs.edit()
                .putInt(KEY_CABIN_WIDTH, com.kooo.evcam.zeekr.CabinWindow.clamp(widthPx, screenWidth))
                .putInt(KEY_CABIN_HEIGHT, com.kooo.evcam.zeekr.CabinWindow.clamp(heightPx, screenHeight))
                .apply();
    }

    /** Saved window origin. Negative means "not placed yet". */
    public int getCabinPassengerX() {
        return prefs.getInt(KEY_CABIN_X, -1);
    }

    public int getCabinPassengerY() {
        return prefs.getInt(KEY_CABIN_Y, -1);
    }

    public void setCabinPassengerOrigin(int x, int y) {
        prefs.edit().putInt(KEY_CABIN_X, x).putInt(KEY_CABIN_Y, y).apply();
    }

    /** 是否对后视镜画面做鱼眼校正。只影响显示，录制的原始画面不动。 */
    public boolean isRearViewFisheyeCorrection() {
        // 默认关。0.52.0 之前默认开，那次默认值调整把它改成了关
        return prefs.getBoolean(KEY_REARVIEW_FISHEYE, false);
    }

    public void setRearViewFisheyeCorrection(boolean on) {
        prefs.edit().putBoolean(KEY_REARVIEW_FISHEYE, on).apply();
    }

    /**
     * 环视画面在屏幕上是否做鱼眼校正：主界面预览、图片回看、视频回看共用这一个开关。
     *
     * <p>三处各有一个按钮（{@code FisheyeToggleButton}），拨的都是它。和后视镜那一档各管各的。
     * 只改屏幕上看到的样子：录像和照片落盘的都是原始画面，一个字节都不动。
     * 默认关 —— 回看首先要能看到「拍下来的就是这样」。</p>
     *
     * <p>键名还是 {@code photo_fisheye}：它最早只管图片回看，改名的话用户拨过的状态就丢了。</p>
     */
    public boolean isFisheyeCorrection() {
        return prefs.getBoolean(KEY_PHOTO_FISHEYE, false);
    }

    public void setFisheyeCorrection(boolean on) {
        prefs.edit().putBoolean(KEY_PHOTO_FISHEYE, on).apply();
    }

    /**
     * 屏幕上的鱼眼校正（开关、投影、视野、强度）一有变化就叫 {@code action}，在主线程上。
     *
     * <p>开关在三个界面上都能拨，投影这几项在设置里改 —— 正在显示的画面得跟上，
     * 不然就是「按钮亮着、画面没变」。</p>
     *
     * <p>返回的监听器<b>调用方要自己拿住</b>，用完交给 {@link #removeFisheyeListener}：
     * SharedPreferences 只弱引用监听器，不拿住会被回收，之后就再也收不到了。</p>
     */
    public SharedPreferences.OnSharedPreferenceChangeListener onFisheyeChanged(Runnable action) {
        return onChanged(action, KEY_PHOTO_FISHEYE, KEY_PHOTO_FISHEYE_FOV,
                SettingsRegistry.FISHEYE_PROJECTION.key);
    }

    public void removeFisheyeListener(SharedPreferences.OnSharedPreferenceChangeListener listener) {
        removeChangeListener(listener);
    }

    /** 车辆状态面板的开关一变就叫 {@code action}（主线程）。拿住返回值，同上。 */
    public SharedPreferences.OnSharedPreferenceChangeListener onVehicleStatusChanged(Runnable action) {
        return onChanged(action, KEY_VEHICLE_STATUS);
    }

    /** 熄屏后录像会怎样（{@code ScreenOffPlan}）看的这几项，一变就叫 {@code action}（主线程）。拿住返回值，同上。 */
    public SharedPreferences.OnSharedPreferenceChangeListener onScreenOffPlanChanged(Runnable action) {
        return onChanged(action, KEY_SCREEN_OFF_RECORDING, KEY_SCREEN_OFF_KEEP_RECORDING, KEY_AUTO_START_RECORDING);
    }

    /** 这几项里有一项变了就叫 {@code action}。返回的监听器调用方要拿住，用完交给 {@link #removeChangeListener}。 */
    public SharedPreferences.OnSharedPreferenceChangeListener onChanged(Runnable action, String... keys) {
        java.util.List<String> watched = java.util.Arrays.asList(keys);
        SharedPreferences.OnSharedPreferenceChangeListener listener = (changed, key) -> {
            if (watched.contains(key)) {
                action.run();
            }
        };
        prefs.registerOnSharedPreferenceChangeListener(listener);
        return listener;
    }

    public void removeChangeListener(SharedPreferences.OnSharedPreferenceChangeListener listener) {
        if (listener != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(listener);
        }
    }

    /**
     * 拍照时是否另存一份没动过的整帧（见 {@code RawFrameDump}）。
     *
     * <p>工程模式用：拿去量画面几何和鱼眼参数。平时没有理由开着 —— 每拍一张多占一份空间。</p>
     */
    public boolean isRawFrameDumpEnabled() {
        return readBoolean(KEY_RAW_FRAME_DUMP, false);
    }

    public void setRawFrameDumpEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_RAW_FRAME_DUMP, on).apply();
    }

    /**
     * 主界面环视预览的鱼眼校正走 GPU 逐像素（{@code PreviewDewarp}），而不是分格近似。
     *
     * <p>开发者选项：相机画面要先进应用自己的 GL 再显示，还没在车上验证过。归开发者选项管，
     * 关着时按关算 —— 关掉开发者选项就回到验证过的那条路。改了要重启应用才生效。</p>
     *
     * <p>只决定算法。校正开不开还是看 {@link #isFisheyeCorrection}。</p>
     */
    public boolean isGpuFisheyePreview() {
        return readBoolean(KEY_GPU_FISHEYE_PREVIEW, false);
    }

    public void setGpuFisheyePreview(boolean on) {
        prefs.edit().putBoolean(KEY_GPU_FISHEYE_PREVIEW, on).apply();
    }

    /**
     * 视频回看里环视那一格的鱼眼校正走 GPU 逐像素（{@code FisheyeVideoFrame}）。
     * 开发者选项，同上归开发者选项管；下次打开视频回看时生效。
     */
    public boolean isGpuFisheyeVideo() {
        return readBoolean(KEY_GPU_FISHEYE_VIDEO, false);
    }

    public void setGpuFisheyeVideo(boolean on) {
        prefs.edit().putBoolean(KEY_GPU_FISHEYE_VIDEO, on).apply();
    }

    /**
     * 别的程序占用或放开相机时，查那几秒里哪些应用起停了前台服务、切了前后台，记进黑匣子
     * （{@code CameraHolderSuspects}）。只是嫌疑，不是定论。
     *
     * <p>开发者选项，默认关：要使用情况访问，还会把别的应用的包名写进诊断报告。
     * 归开发者选项管，关着时按关算；从下一次争用起生效。</p>
     */
    public boolean isCameraHolderSuspectsEnabled() {
        return readBoolean(KEY_CAMERA_HOLDER_SUSPECTS, false);
    }

    public void setCameraHolderSuspectsEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_CAMERA_HOLDER_SUSPECTS, on).apply();
    }

    /** 鱼眼校正用哪种投影（直线 / 柱面 / 立体）。主界面预览、图片回看、视频回看共用；后视镜不用它。 */
    public String getFisheyeProjection() {
        return readEnum(SettingsRegistry.FISHEYE_PROJECTION);
    }

    public void setFisheyeProjection(String projection) {
        writeEnum(SettingsRegistry.FISHEYE_PROJECTION, projection);
    }

    /**
     * 屏幕上鱼眼校正的视野。主界面预览、图片回看、视频回看共用；后视镜有它自己的一项。
     *
     * <p>读的时候按<b>当前投影</b>夹一次：两种投影的上限不一样（直线 140°、柱面 180°），
     * 从柱面切回直线时存着的 170° 不该还当 170° 用 —— 界面显示多少，生效的就得是多少。</p>
     */
    public float getFisheyeFov() {
        return FisheyeProjection.clampFov(
                prefs.getFloat(KEY_PHOTO_FISHEYE_FOV, FisheyeProjection.PHOTO_FOV_DEGREES),
                getFisheyeProjection());
    }

    public void setFisheyeFov(float degrees) {
        prefs.edit().putFloat(KEY_PHOTO_FISHEYE_FOV,
                FisheyeProjection.clampFov(degrees, getFisheyeProjection())).apply();
    }


    /** 校正的目标视野角度（度）。 */
    public float getRearViewFov() {
        return FisheyeProjection.clampFov(
                prefs.getFloat(KEY_REARVIEW_FOV, FisheyeProjection.DEFAULT_FOV_DEGREES));
    }

    public void setRearViewFov(float degrees) {
        prefs.edit().putFloat(KEY_REARVIEW_FOV, FisheyeProjection.clampFov(degrees)).apply();
    }

    /**
     * 夹住窗口尺寸。
     *
     * <p>上限就是屏幕本身 —— 想铺满整块屏就该允许，没有理由替用户设一个更小的天花板。</p>
     */
    public static int clampRearViewSize(int px, int screenLimit) {
        int max = Math.max(REARVIEW_MIN_SIZE, screenLimit);
        return Math.max(REARVIEW_MIN_SIZE, Math.min(max, px));
    }

    /**
     * 上下平移量，0..1。
     *
     * <p>以前这里存的是一个四值蒙版矩形。现在画面比例锁死了，
     * 看得到多宽由窗口形状和视野角度决定、看得到多高由比例决定 ——
     * <b>可调的只剩「这一条落在画面的哪个高度」</b>，一个数就够了。</p>
     */
    public float getRearViewPan() {
        return com.kooo.evcam.zeekr.RearViewGeometry.clampPan(
                prefs.getFloat(KEY_REARVIEW_PAN, com.kooo.evcam.zeekr.RearViewGeometry.DEFAULT_PAN));
    }

    /**
     * 后视镜当前显示哪一路。
     *
     * <p>记下来是因为它是用手势改的 —— 关掉再打开还停在原处，
     * 比每次都跳回后视更符合预期。</p>
     */
    public int getRearViewLane() {
        int lane = prefs.getInt(KEY_REARVIEW_LANE, com.kooo.evcam.zeekr.LaneCycle.REAR);
        boolean frontRearOnly = isRearViewFrontRearOnly();
        // 存的那一路可能已经不在当前模式的环上了（比如停在「左」时打开了只看前后）
        return com.kooo.evcam.zeekr.LaneCycle.isOnRing(lane, frontRearOnly)
                ? lane : com.kooo.evcam.zeekr.LaneCycle.REAR;
    }

    public void setRearViewLane(int lane) {
        prefs.edit().putInt(KEY_REARVIEW_LANE, lane).apply();
    }

    /**
     * 按键模式：中间三分之一不再左右划换路，改成四个按钮。默认关。
     *
     * <p>划动是个好手势，但要先知道它存在。按钮是看得见的 ——
     * 代价是占掉一块画面，而且窗口不能再缩得比那一排按钮还小。</p>
     */
    public boolean isRearViewButtonMode() {
        return prefs.getBoolean(KEY_REARVIEW_BUTTON_MODE, false);
    }

    public void setRearViewButtonMode(boolean on) {
        prefs.edit().putBoolean(KEY_REARVIEW_BUTTON_MODE, on).apply();
    }

    /** 只在前后之间切换，不去侧视。 */
    public boolean isRearViewFrontRearOnly() {
        return prefs.getBoolean(KEY_REARVIEW_FRONT_REAR, false);
    }

    public void setRearViewFrontRearOnly(boolean on) {
        prefs.edit().putBoolean(KEY_REARVIEW_FRONT_REAR, on).apply();
    }

    public void setRearViewPan(float pan) {
        prefs.edit().putFloat(KEY_REARVIEW_PAN,
                com.kooo.evcam.zeekr.RearViewGeometry.clampPan(pan)).apply();
    }

    /** 窗口位置；返回 -1 表示还没拖过，由调用方决定初始位置。 */
    public int getRearViewX() {
        return prefs.getInt(KEY_REARVIEW_X, -1);
    }

    public int getRearViewY() {
        return prefs.getInt(KEY_REARVIEW_Y, -1);
    }

    public void setRearViewPosition(int x, int y) {
        prefs.edit().putInt(KEY_REARVIEW_X, x).putInt(KEY_REARVIEW_Y, y).apply();
    }

    /** 恢复出厂：位置、大小、取景范围一并复位。 */
    public void resetRearViewLayout() {
        prefs.edit()
                .remove(KEY_REARVIEW_X)
                .remove(KEY_REARVIEW_Y)
                .remove(KEY_REARVIEW_FISHEYE)
                .remove(KEY_REARVIEW_FOV)
                .remove(KEY_REARVIEW_WIDTH)
                .remove(KEY_REARVIEW_HEIGHT)
                .remove(KEY_REARVIEW_PAN)
                .remove(KEY_REARVIEW_LANE)
                .remove(KEY_REARVIEW_FRONT_REAR)
                .apply();
        AppLog.i(TAG, "超级后视镜布局已恢复默认");
    }

    // ==================== 车型配置相关方法 ====================
    
    /**
     * 设置车型
     * @param carModel 车型标识（galaxy_e5 或 custom）
     */
    public void setCarModel(String carModel) {
        writeEnum(SettingsRegistry.CAR_MODEL, carModel);
        AppLog.d(TAG, "车型设置: " + carModel);
    }
    
    /**
     * 获取车型
     * @return 车型标识，默认为银河E5
     */
    /** 界面语言：auto / zh / en。 */
    public String getLanguageMode() {
        return readEnum(SettingsRegistry.LANGUAGE);
    }

    public void setLanguageMode(String mode) {
        writeEnum(SettingsRegistry.LANGUAGE, mode);
    }

    /** 动作栏在屏幕哪一侧：right / left。 */
    public String getActionRailSide() {
        return readEnum(SettingsRegistry.ACTION_RAIL_SIDE);
    }

    public void setActionRailSide(String side) {
        writeEnum(SettingsRegistry.ACTION_RAIL_SIDE, side);
    }

    /** 侧边菜单在哪边：left / right（见 SettingsRegistry.MENU_SIDE）。 */
    public String getMenuSide() {
        return readEnum(SettingsRegistry.MENU_SIDE);
    }

    public boolean isMenuOnRight() {
        return "right".equals(getMenuSide());
    }

    public void setMenuSide(String side) {
        writeEnum(SettingsRegistry.MENU_SIDE, side);
    }

    /** 「方向盘在哪边」问过没有。和语言一样单独记：老用户升级上来也问这一次。 */
    public boolean isRailSideChosen() {
        return prefs.getBoolean(KEY_RAIL_SIDE_CHOSEN, false);
    }

    public void setRailSideChosen() {
        prefs.edit().putBoolean(KEY_RAIL_SIDE_CHOSEN, true).apply();
    }

    /**
     * 超级后视镜的使用指南弹过没有。只在第一次打开后视镜时弹，之后从设置里看。
     *
     * <p>「恢复默认布局」不清它：那是把窗口挪回来，不是重新学一遍怎么用。</p>
     */
    public boolean isRearViewGuideSeen() {
        return prefs.getBoolean(KEY_REARVIEW_GUIDE_SEEN, false);
    }

    public void setRearViewGuideSeen() {
        prefs.edit().putBoolean(KEY_REARVIEW_GUIDE_SEEN, true).apply();
    }

    /**
     * 检查更新时接不接收 Beta 版。默认接收：现在发出去的除了 alpha 就是 beta，
     * 默认关掉等于「永远没有更新」。关掉之后只推正式版。alpha 无论如何都不推。
     */
    public boolean isUpdateBetaEnabled() {
        return prefs.getBoolean(KEY_UPDATE_BETA, true);
    }

    public void setUpdateBetaEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_UPDATE_BETA, enabled).apply();
    }

    public String getDriveClientId() {
        String saved = prefs.getString(KEY_DRIVE_CLIENT_ID, "");
        if (saved != null && !saved.trim().isEmpty()) {
            return saved.trim();
        }
        return BuildConfig.DRIVE_CLIENT_ID;
    }

    public void setDriveClientId(String value) {
        prefs.edit().putString(KEY_DRIVE_CLIENT_ID, value == null ? "" : value.trim()).apply();
    }

    public String getDriveClientSecret() {
        String saved = prefs.getString(KEY_DRIVE_CLIENT_SECRET, "");
        if (saved != null && !saved.trim().isEmpty()) {
            return saved.trim();
        }
        return BuildConfig.DRIVE_CLIENT_SECRET;
    }

    public void setDriveClientSecret(String value) {
        prefs.edit().putString(KEY_DRIVE_CLIENT_SECRET, value == null ? "" : value.trim()).apply();
    }

    public boolean hasDriveClient() {
        return !getDriveClientId().isEmpty() && !getDriveClientSecret().isEmpty();
    }

    public boolean hasDriveRefreshToken() {
        return !getDriveRefreshToken().isEmpty();
    }

    public String getDriveRefreshToken() {
        return prefs.getString(KEY_DRIVE_REFRESH, "");
    }

    public String getDriveAccessToken() {
        return prefs.getString(KEY_DRIVE_ACCESS, "");
    }

    public long getDriveAccessExpiry() {
        return prefs.getLong(KEY_DRIVE_ACCESS_EXPIRY, 0L);
    }

    public String getDriveFolderId() {
        return prefs.getString(KEY_DRIVE_FOLDER, "");
    }

    public void setDriveFolderId(String id) {
        prefs.edit().putString(KEY_DRIVE_FOLDER, id == null ? "" : id).apply();
    }

    public void setDriveTokens(String accessToken, String refreshToken, long expiresAtMs) {
        prefs.edit()
                .putString(KEY_DRIVE_ACCESS, accessToken == null ? "" : accessToken)
                .putString(KEY_DRIVE_REFRESH, refreshToken == null ? "" : refreshToken)
                .putLong(KEY_DRIVE_ACCESS_EXPIRY, expiresAtMs)
                .apply();
    }

    /** 退出登录。客户端 ID 和密钥留着，下次还能登。 */
    public void clearDriveSession() {
        prefs.edit()
                .remove(KEY_DRIVE_REFRESH)
                .remove(KEY_DRIVE_ACCESS)
                .remove(KEY_DRIVE_ACCESS_EXPIRY)
                .remove(KEY_DRIVE_FOLDER)
                .apply();
    }

    /** 录制时减少装饰性动效。默认开：编码器在用 GPU，界面不跟它抢。 */
    public boolean isReduceMotionWhileRecording() {
        return prefs.getBoolean(KEY_REDUCE_MOTION_RECORDING, true);
    }

    public void setReduceMotionWhileRecording(boolean on) {
        prefs.edit().putBoolean(KEY_REDUCE_MOTION_RECORDING, on).apply();
    }

    /**
     * 首次启动时的语言选择做过没有。
     *
     * <p>和「首次启动」分开记：语言一选中就可能触发界面重建，
     * 重建之后引导弹窗还得照常出现，所以两件事各有各的标记。</p>
     */
    public boolean isLanguageChosen() {
        return prefs.getBoolean(KEY_LANGUAGE_CHOSEN, false);
    }

    public void setLanguageChosen() {
        prefs.edit().putBoolean(KEY_LANGUAGE_CHOSEN, true).apply();
    }

    public String getCarModel() {
        // 默认极氪7X：本项目就是为极氪合成流做的，其余车型不再提供
        return readEnum(SettingsRegistry.CAR_MODEL);
    }


    /**
     * 这份配置用几路相机：极氪7X 多路是环视 + 两路座舱，其余就环视一路。
     */
    public int getCameraCount() {
        return CAR_MODEL_ZEEKR_7X_MULTI.equals(getCarModel()) ? 3 : 1;
    }


    /**
     * 获取摄像头名称
     * 对于预设车型返回默认名称，对于自定义车型返回用户设置的名称
     *
     * <p>要传<b>界面</b>的 Context（Activity / Fragment）：默认名字是从资源表里取的，
     * 理由见 {@link CameraNames}。</p>
     *
     * @param uiContext 要显示这个名字的界面
     * @param position 位置（front/back/left/right）
     * @return 摄像头名称
     */
    public String getCameraName(Context uiContext, String position) {
        // 认出来的那几路有定名，不让改 —— 否则「配置编辑里叫后座舱、主界面角标
        // 叫别的」，两处对不上。给相机起名的地方（自定义车型的相机映射）1.44.0 删了，
        // 剩下的路一律用默认名
        Integer fixed = CameraNames.roleResFor(uiContext, position);
        return fixed != null ? uiContext.getString(fixed) : CameraNames.of(uiContext, position);
    }


    // ==================== 存储位置配置相关方法 ====================
    
    /**
     * 设置存储位置
     * @param location 存储位置（internal 或 external_sd）
     */
    public void setStorageLocation(String location) {
        prefs.edit().putString(KEY_STORAGE_LOCATION, location).apply();
        AppLog.d(TAG, "存储位置设置: " + location);
    }
    
    /**
     * 存储位置：U 盘（默认）或内置存储。
     *
     * <p>默认 U 盘：行车记录是持续大量写入，默认写内置闪存会消耗它的寿命。内置存储只有开发者选得了，
     * 所以这一项归开发者选项管（{@link #DEVELOPER_KEYS}）：关着开发者选项时一律是 U 盘 ——
     * 录像写 U 盘、没插 U 盘就不录、插上就录；存着的「内置存储」不动，再打开开发者选项就回来。</p>
     */
    public String getStorageLocation() {
        return readString(KEY_STORAGE_LOCATION, STORAGE_EXTERNAL_SD);
    }
    
    /**
     * 是否使用U盘存储
     * @return true 表示使用U盘
     */
    public boolean isUsingExternalSdCard() {
        return STORAGE_EXTERNAL_SD.equals(getStorageLocation());
    }
    
    /**
     * 设置自定义U盘路径
     * @param path U盘路径，设为null或空字符串表示使用自动检测
     */
    public void setCustomSdCardPath(String path) {
        if (path == null || path.trim().isEmpty()) {
            prefs.edit().remove(KEY_CUSTOM_SD_CARD_PATH).apply();
            AppLog.d(TAG, "清除自定义U盘路径，使用自动检测");
        } else {
            prefs.edit().putString(KEY_CUSTOM_SD_CARD_PATH, path.trim()).apply();
            AppLog.d(TAG, "设置自定义U盘路径: " + path.trim());
        }
    }
    
    /**
     * 获取自定义U盘路径
     * @return 自定义路径，如果未设置返回null
     */
    public String getCustomSdCardPath() {
        String path = prefs.getString(KEY_CUSTOM_SD_CARD_PATH, null);
        if (path != null && path.trim().isEmpty()) {
            return null;
        }
        return path;
    }
    
        
    /**
     * 设置上次自动检测到的U盘路径（缓存）
     * @param path U盘路径
     */
    public void setLastDetectedSdPath(String path) {
        if (path == null || path.trim().isEmpty()) {
            prefs.edit().remove(KEY_LAST_DETECTED_SD_PATH).apply();
        } else {
            prefs.edit().putString(KEY_LAST_DETECTED_SD_PATH, path.trim()).apply();
            AppLog.d(TAG, "缓存U盘路径: " + path.trim());
        }
    }
    
    /**
     * 获取上次自动检测到的U盘路径（缓存）
     * @return 缓存的路径，如果未设置返回null
     */
    public String getLastDetectedSdPath() {
        return prefs.getString(KEY_LAST_DETECTED_SD_PATH, null);
    }
    
    /**
     * 检查本次启动是否已显示过U盘回退提示
     */
    public static boolean isSdFallbackShownThisSession() {
        return sdFallbackShownThisSession;
    }
    
    /**
     * 标记本次启动已显示过U盘回退提示
     */
    public static void setSdFallbackShownThisSession(boolean shown) {
        sdFallbackShownThisSession = shown;
    }
    
    /**
     * 重置U盘回退提示标志（应用启动时调用）
     */
    public static void resetSdFallbackFlag() {
        sdFallbackShownThisSession = false;
    }
    
    /**
     * 检查当前是否应该使用中转写入
     * 当选择U盘存储且启用了中转写入时，使用中转写入以避免U盘慢速写入导致录制卡顿
     * @return true 表示应该使用中转写入
     */
    public boolean shouldUseRelayWrite() {
        // 只有使用U盘存储时才考虑中转写入
        if (!isUsingExternalSdCard()) {
            return false;
        }
        // 走同一个入口，不要在这里另外写一个默认值——
        // 之前这里写死为 true，而 isRelayWriteEnabled() 已改为默认 false，
        // 结果开关显示关闭、实际却仍在走内部存储中转。
        return isRelayWriteEnabled();
    }
    
    /**
     * 设置中转写入开关
     * @param enabled true 表示启用中转写入
     */
    public void setRelayWriteEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_RELAY_WRITE_ENABLED, enabled).apply();
        AppLog.d(TAG, "中转写入设置: " + (enabled ? "启用" : "禁用"));
    }
    
    /**
     * 中转写入开没开。
     *
     * <p>默认关闭：中转写入会先写内部存储再搬到 U 盘，闪存写入量翻倍。
     * 只有在 U 盘写入速度确实跟不上、录制出现卡顿时才值得开。
     * 它是规律性地写内置存储，和内置存储同一个门槛：归开发者选项管，关着时按关算（{@link #DEVELOPER_KEYS}）。</p>
     */
    public boolean isRelayWriteEnabled() {
        return readBoolean(KEY_RELAY_WRITE_ENABLED, false);
    }
    
    // ==================== 悬浮按钮透明度 ====================
    
    /**
     * 设置悬浮窗透明度（0-100）
     * @param alpha 透明度百分比，0为完全透明，100为完全不透明
     */
    public void setFloatingWindowAlpha(int alpha) {
        prefs.edit().putInt(KEY_FLOATING_WINDOW_ALPHA, alpha).apply();
        AppLog.d(TAG, "悬浮窗透明度设置: " + alpha + "%");
    }
    
    /**
     * 获取悬浮窗透明度（0-100）
     * @return 透明度百分比，默认为100（完全不透明）
     */
    public int getFloatingWindowAlpha() {
        return prefs.getInt(KEY_FLOATING_WINDOW_ALPHA, FLOATING_ALPHA_DEFAULT);
    }
    
    // ==================== 存储清理配置相关方法 ====================
    
    /**
     * 设置视频存储限制（GB）
     * @param limitGb 存储限制，单位GB，0表示不限制
     */
    public void setVideoStorageLimitGb(int limitGb) {
        prefs.edit().putInt(KEY_VIDEO_STORAGE_LIMIT_GB, limitGb).apply();
        AppLog.d(TAG, "视频存储限制设置: " + limitGb + " GB");
    }
    
    /**
     * 获取视频存储限制（GB）
     * @return 存储限制，单位GB，0表示不限制，默认10GB
     */
    public int getVideoStorageLimitGb() {
        return prefs.getInt(KEY_VIDEO_STORAGE_LIMIT_GB, 10);
    }
    
    /**
     * 设置图片存储限制（GB）
     * @param limitGb 存储限制，单位GB，0表示不限制
     */
    public void setPhotoStorageLimitGb(int limitGb) {
        prefs.edit().putInt(KEY_PHOTO_STORAGE_LIMIT_GB, limitGb).apply();
        AppLog.d(TAG, "图片存储限制设置: " + limitGb + " GB");
    }
    
    /**
     * 获取图片存储限制（GB）
     * @return 存储限制，单位GB，0表示不限制，默认10GB
     */
    public int getPhotoStorageLimitGb() {
        return prefs.getInt(KEY_PHOTO_STORAGE_LIMIT_GB, 10);
    }
    
        
    // ==================== 录制状态显示配置相关方法 ====================
    
    /**
     * 设置录制状态显示开关
     * @param enabled true 表示显示录制时间和分段数
     */
    public void setRecordingStatsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_RECORDING_STATS_ENABLED, enabled).apply();
        AppLog.d(TAG, "录制状态显示设置: " + (enabled ? "显示" : "隐藏"));
    }
    
    /**
     * 获取录制状态显示开关状态
     * @return true 表示显示录制时间和分段数
     */
    public boolean isRecordingStatsEnabled() {
        // 默认开启录制状态显示
        return prefs.getBoolean(KEY_RECORDING_STATS_ENABLED, true);
    }
    
    // ==================== 时间角标配置相关方法 ====================
    
    /**
     * 设置时间角标开关
     * @param enabled true 表示在保存的视频和图片上添加时间角标
     */
    public void setTimestampWatermarkEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TIMESTAMP_WATERMARK_ENABLED, enabled).apply();
        AppLog.d(TAG, "时间角标设置: " + (enabled ? "启用" : "禁用"));
    }
    
    /**
     * 角标是否附带录制规格（分辨率 / 帧率 / 编码 / 码率）。
     *
     * <p>默认开启：录像上带着自己的录制参数，事后回看时不必再去猜当时是什么设置。
     * 需要角标尽量小的场合可以关掉。</p>
     */
    public boolean isWatermarkSpecEnabled() {
        return prefs.getBoolean(KEY_WATERMARK_SPEC_ENABLED, true);
    }

    public void setWatermarkSpecEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_WATERMARK_SPEC_ENABLED, enabled).apply();
        AppLog.d(TAG, "角标规格行: " + (enabled ? "显示" : "隐藏"));
    }

    /**
     * 要落进画面的车牌号；关掉开关或者没填时返回空串。
     *
     * <p>存进来的值一律先过 {@link LicensePlate#sanitize} —— 界面上显示的、
     * 存下来的、录进画面的必须是同一个串。</p>
     */
    public String getLicensePlate() {
        if (!prefs.getBoolean(KEY_LICENSE_PLATE_ENABLED, false)) {
            return "";
        }
        return LicensePlate.sanitize(prefs.getString(KEY_LICENSE_PLATE, ""));
    }

    /** 设置界面要看的原始值（不受开关影响）。 */
    public String getLicensePlateRaw() {
        return LicensePlate.sanitize(prefs.getString(KEY_LICENSE_PLATE, ""));
    }

    public void setLicensePlate(String value) {
        String clean = LicensePlate.sanitize(value);
        prefs.edit().putString(KEY_LICENSE_PLATE, clean).apply();
        AppLog.i(TAG, "车牌号设为 " + (clean.isEmpty() ? "（空）" : clean));
    }

    /**
     * 强制所有相机用 H.264 编码。
     *
     * <h3>它和配置里的「编码」是什么关系</h3>
     *
     * <p>配置里每一路可以各自选 auto / h264 —— 这个开关<b>盖过</b>它们：
     * 打开之后所有相机一律 H.264。它是一个排查用的总闸，
     * 用在「怀疑 H.265 有问题、想一次性排除掉」的时候。</p>
     *
     * <p>关着时（默认）各路按自己配置里的编码走。归开发者选项管，关着开发者选项时按关算。</p>
     */
    public boolean isForceH264Encoding() {
        return readBoolean(KEY_FORCE_H264_ENCODING, false);
    }

    public void setForceH264Encoding(boolean enabled) {
        prefs.edit().putBoolean(KEY_FORCE_H264_ENCODING, enabled).apply();
        AppLog.d(TAG, "强制 H.264 编码: " + (enabled ? "启用" : "禁用"));
    }

    /**
     * 拍照走相机自己的 JPEG 输出通道，而不是抓预览画面。
     *
     * <h3>为什么一直开着、只有开发者能关（项目所有者 2026-10-09）</h3>
     *
     * <p>关着时照片只能从主界面的预览上截。主界面在后台时没有预览 —— 悬浮按钮怎么拍都拍不到画面
     * （为一张照片开三路相机，一张也存不下，再关三路）。所以 2.10.12 起它归开发者选项管
     * （{@link #DEVELOPER_KEYS}，没解锁时一律按开算），以前关掉的升级时一次性改回开（{@link #resetPhotoViaJpegOnce}）。
     * 开关留在「设置 → 录制」：没解锁时开着、灰着、点不动，下面写「需开启开发者选项」。</p>
     *
     * <h3>为什么默认开着</h3>
     *
     * <p>关着时拍照是从预览画面上抓一张，尺寸只能是预览的尺寸 —— 配置里那个
     * 「拍照分辨率」完全不参与，设成 1600×900 也照样出预览那一份。
     * 一个设了不生效的选项比没有更糟。</p>
     *
     * <h3>它的风险，以及退路</h3>
     *
     * <p>它要在每一路的相机会话里常驻一条 JPEG 输出流。撑爆平台的流数量上限时，
     * 表现是<b>会话配置失败 = 没有画面</b> —— 比「照片糊一点」严重得多。所以
     * {@code SingleCamera} 在会话配不上时<b>第一个丢掉的就是它</b>：丢掉之后
     * 画面照旧，拍照退回抓预览。画面优先于照片清晰度。</p>
     *
     * <p>开发者仍然可以关（开发者选项开着时，设置 → 录制），代价是拍照分辨率随之失效，主界面在后台时拍不到画面。</p>
     */
    public boolean isPhotoViaJpegEnabled() {
        return readBoolean(KEY_PHOTO_VIA_JPEG, true);
    }

    public void setPhotoViaJpegEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_PHOTO_VIA_JPEG, enabled).apply();
        AppLog.i(TAG, "拍照通道: " + (enabled ? "相机 JPEG 输出" : "抓预览画面"));
    }

    /**
     * 录像下方的行驶信息条（试验项目，1.68.0）。默认关。
     *
     * <p>开着时录制走 MediaCodec（{@link #shouldUseCodecRecording}），画面比视频高 100 像素。
     * 显示哪几项在系统信息里勾选（{@link #getInfoBarItems}，{@code telemetry.InfoBar}）。</p>
     */
    public boolean isInfoBarEnabled() {
        return prefs.getBoolean(KEY_INFO_BAR, false);
    }

    public void setInfoBarEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_INFO_BAR, enabled).apply();
        AppLog.i(TAG, "行驶信息条: " + (enabled ? "开" : "关"));
    }

    /** 主界面动作栏里的车辆状态面板（试验性）。默认关。 */
    public boolean isVehicleStatusEnabled() {
        return prefs.getBoolean(KEY_VEHICLE_STATUS, false);
    }

    public void setVehicleStatusEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_VEHICLE_STATUS, enabled).apply();
    }

    /**
     * 信息条上放哪几项：信号名（{@code telemetry.Signal}），加上经纬度那一项。系统信息里勾选；
     * 没存过时是 2.0.10 信息条上在用的那些（{@code InfoBarLayout.defaultSelection}）。读写走 {@code telemetry.InfoBar}。
     */
    public java.util.Set<String> getInfoBarItems() {
        java.util.Set<String> saved = prefs.getStringSet(KEY_INFO_BAR_ITEMS, null);
        return saved == null ? com.kooo.evcam.telemetry.InfoBarLayout.defaultSelection()
                : new java.util.LinkedHashSet<>(saved);
    }

    public void setInfoBarItems(java.util.Set<String> items) {
        prefs.edit().putStringSet(KEY_INFO_BAR_ITEMS, new java.util.HashSet<>(items)).apply();
        AppLog.i(TAG, "信息条显示项: " + items);
    }

    /** 打转向灯弹侧视，默认关。 */
    public boolean isSidePopupEnabled() {
        return prefs.getBoolean(KEY_SIDE_POPUP, false);
    }

    public void setSidePopupEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SIDE_POPUP, enabled).apply();
        AppLog.i(TAG, "打转向灯弹侧视: " + (enabled ? "开" : "关"));
    }

    /** 侧视投到挡风玻璃抬头显示。默认开；这块车没有抬头显示屏时仍弹在中控。 */
    public boolean isSidePopupOnHud() {
        return prefs.getBoolean(KEY_SIDE_POPUP_HUD, true);
    }

    public void setSidePopupOnHud(boolean enabled) {
        SharedPreferences.Editor edit = prefs.edit();
        if (!prefs.contains(KEY_SIDE_POPUP_SCREEN)) {
            // 中控那个开关还跟着旧规则走：先把它此刻的值记下，拨抬头显示不再连带它
            edit.putBoolean(KEY_SIDE_POPUP_SCREEN, isSidePopupOnScreen());
        }
        edit.putBoolean(KEY_SIDE_POPUP_HUD, enabled).apply();
        AppLog.i(TAG, "侧视投抬头显示: " + (enabled ? "开" : "关"));
    }

    /**
     * 侧视弹在中控屏。和 {@link #isSidePopupOnHud} 各管各的，两个都开就两块屏一起弹。
     * 以前只有「投抬头显示」一个开关（开 = 只在抬头显示），没设过时照它来：投了抬头显示就不在中控。
     */
    public boolean isSidePopupOnScreen() {
        return prefs.getBoolean(KEY_SIDE_POPUP_SCREEN, !isSidePopupOnHud());
    }

    public void setSidePopupOnScreen(boolean enabled) {
        prefs.edit().putBoolean(KEY_SIDE_POPUP_SCREEN, enabled).apply();
        AppLog.i(TAG, "侧视弹在中控: " + (enabled ? "开" : "关"));
    }

    public static final int SIDE_POPUP_HUD_MIN_WIDTH = 10;
    public static final int SIDE_POPUP_HUD_MAX_WIDTH = 100;
    /** 47% (project owner on the car, 2026-10-24). Was 100 (full strip), before that 27. */
    public static final int SIDE_POPUP_HUD_DEFAULT_WIDTH = 47;

    /** 抬头显示上侧视窗的宽度，屏宽的百分比。靠外沿。 */
    public int getSidePopupHudWidthPercent() {
        int v = prefs.getInt(KEY_SIDE_POPUP_HUD_WIDTH, SIDE_POPUP_HUD_DEFAULT_WIDTH);
        return Math.max(SIDE_POPUP_HUD_MIN_WIDTH, Math.min(SIDE_POPUP_HUD_MAX_WIDTH, v));
    }

    public void setSidePopupHudWidthPercent(int percent) {
        prefs.edit().putInt(KEY_SIDE_POPUP_HUD_WIDTH,
                Math.max(SIDE_POPUP_HUD_MIN_WIDTH, Math.min(SIDE_POPUP_HUD_MAX_WIDTH, percent))).apply();
    }

    public static final int SIDE_POPUP_HUD_MIN_HEIGHT = 20;
    public static final int SIDE_POPUP_HUD_MAX_HEIGHT = 100;
    /** 默认 100 顶满这条屏（项目所有者 2026-10-18）。以前固定 45%。 */
    public static final int SIDE_POPUP_HUD_DEFAULT_HEIGHT = 100;

    /** 抬头显示上侧视窗的高度，屏高的百分比。上下居中。 */
    public int getSidePopupHudHeightPercent() {
        int v = prefs.getInt(KEY_SIDE_POPUP_HUD_HEIGHT, SIDE_POPUP_HUD_DEFAULT_HEIGHT);
        return Math.max(SIDE_POPUP_HUD_MIN_HEIGHT, Math.min(SIDE_POPUP_HUD_MAX_HEIGHT, v));
    }

    public void setSidePopupHudHeightPercent(int percent) {
        prefs.edit().putInt(KEY_SIDE_POPUP_HUD_HEIGHT,
                Math.max(SIDE_POPUP_HUD_MIN_HEIGHT, Math.min(SIDE_POPUP_HUD_MAX_HEIGHT, percent))).apply();
    }

    /** 开着时左右相机都贴抬头显示左沿。默认关：左灯贴左、右灯贴右。 */
    public boolean isSidePopupHudLeftOnly() {
        return prefs.getBoolean(KEY_SIDE_POPUP_HUD_LEFT, false);
    }

    public void setSidePopupHudLeftOnly(boolean enabled) {
        prefs.edit().putBoolean(KEY_SIDE_POPUP_HUD_LEFT, enabled).apply();
    }

    /** 左右侧视快捷键把两块画面投到抬头显示。默认关，两块留在中控。 */
    public boolean isRearViewOnHud() {
        return prefs.getBoolean(KEY_REAR_VIEW_HUD, false);
    }

    public void setRearViewOnHud(boolean onHud) {
        prefs.edit().putBoolean(KEY_REAR_VIEW_HUD, onHud).apply();
    }

    public boolean isBothMirrorsOnHud() {
        return prefs.getBoolean(KEY_BOTH_MIRRORS_HUD, false);
    }

    public void setBothMirrorsOnHud(boolean enabled) {
        prefs.edit().putBoolean(KEY_BOTH_MIRRORS_HUD, enabled).apply();
    }

    /** 快捷键同时打开左右侧视。和超级后视镜共用一路相机输出，所以开着时后视镜关掉。 */
    public boolean isBothMirrorsEnabled() {
        return prefs.getBoolean(KEY_BOTH_MIRRORS, false);
    }

    public void setBothMirrorsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BOTH_MIRRORS, enabled).apply();
        AppLog.i(TAG, "左右侧视: " + (enabled ? "开" : "关"));
    }

    /** 低于这个车速（km/h）不弹；0 表示不看车速。 */
    public int getSidePopupMinSpeed() {
        int v = prefs.getInt(KEY_SIDE_POPUP_MIN_SPEED, SIDE_POPUP_DEFAULT_MIN_SPEED);
        return Math.max(0, Math.min(SIDE_POPUP_MAX_MIN_SPEED, v));
    }

    public void setSidePopupMinSpeed(int kmh) {
        prefs.edit().putInt(KEY_SIDE_POPUP_MIN_SPEED,
                Math.max(0, Math.min(SIDE_POPUP_MAX_MIN_SPEED, kmh))).apply();
    }

    /** 侧视拉直鱼眼，默认开；视野和朝向见 getSidePopupFov / Yaw / Pitch。 */
    public boolean isSidePopupStraighten() {
        return prefs.getBoolean(KEY_SIDE_POPUP_STRAIGHTEN, true);
    }

    public void setSidePopupStraighten(boolean on) {
        prefs.edit().putBoolean(KEY_SIDE_POPUP_STRAIGHTEN, on).apply();
    }

    /** 试验：亮屏时盯着像盲区的车辆设置，一变就写日志、黑匣子，并在抬头显示上提示。默认关。 */
    public boolean isBlindSpotSnifferEnabled() {
        return prefs.getBoolean(KEY_BSD_SNIFFER, false);
    }

    public void setBlindSpotSnifferEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_BSD_SNIFFER, on).apply();
        AppLog.i(TAG, "盲区信号试验: " + (on ? "开" : "关"));
    }

    /** Experimental: write every car signal to the USB drive (telemetry.SignalRecorder). Off by default. */
    public boolean isSignalRecorderEnabled() {
        return prefs.getBoolean(KEY_SIGNAL_RECORDER, false);
    }

    public void setSignalRecorderEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_SIGNAL_RECORDER, on).apply();
    }

    /** 盲区报警学到的号码（盲区报警查找页）：每一侧一个车辆设置号码和报警时读到的值；0 = 没学。 */
    public com.kooo.evcam.telemetry.BlindSpotWatch.Learned getBlindSpotLearned() {
        return new com.kooo.evcam.telemetry.BlindSpotWatch.Learned(
                prefs.getInt(KEY_BSD_LEFT_ID, 0), prefs.getInt(KEY_BSD_LEFT_VALUE, 0),
                prefs.getInt(KEY_BSD_RIGHT_ID, 0), prefs.getInt(KEY_BSD_RIGHT_VALUE, 0));
    }

    /** 记下一侧：{@code left} 为 true 是左侧。{@code id} 0 = 忘掉这一侧。 */
    public void setBlindSpotLearned(boolean left, int id, int value) {
        prefs.edit()
                .putInt(left ? KEY_BSD_LEFT_ID : KEY_BSD_RIGHT_ID, id)
                .putInt(left ? KEY_BSD_LEFT_VALUE : KEY_BSD_RIGHT_VALUE, value)
                .apply();
        AppLog.i(TAG, "盲区报警学到" + (left ? "左" : "右") + "侧: 0x" + Integer.toHexString(id) + " = " + value);
    }

    /** 停着开门时弹那一侧的侧视，看后面来车。默认开。 */
    /** Show the side the car warns about (blind spot / RCTA), even without a turn signal. On by default. */
    public boolean isSidePopupOnWarning() {
        return prefs.getBoolean(KEY_SIDE_POPUP_WARNING, true);
    }

    public void setSidePopupOnWarning(boolean on) {
        prefs.edit().putBoolean(KEY_SIDE_POPUP_WARNING, on).apply();
    }

    /** Below this speed (km/h) the car's warning alone does not show the side or blink the lights; 0 = any speed. */
    public int getSidePopupWarningMinSpeed() {
        int v = prefs.getInt(KEY_SIDE_POPUP_WARNING_MIN_SPEED, SIDE_POPUP_DEFAULT_WARNING_MIN_SPEED);
        return Math.max(0, Math.min(SIDE_POPUP_MAX_WARNING_MIN_SPEED, v));
    }

    public void setSidePopupWarningMinSpeed(int kmh) {
        prefs.edit().putInt(KEY_SIDE_POPUP_WARNING_MIN_SPEED,
                Math.max(0, Math.min(SIDE_POPUP_MAX_WARNING_MIN_SPEED, kmh))).apply();
    }

    public boolean isSidePopupOnDoor() {
        return prefs.getBoolean(KEY_SIDE_POPUP_DOOR, true);
    }

    public void setSidePopupOnDoor(boolean on) {
        prefs.edit().putBoolean(KEY_SIDE_POPUP_DOOR, on).apply();
    }

    /** 中控屏上侧视弹窗的样式，见 {@code SettingsRegistry.SIDE_POPUP_STYLE}。 */
    public String getSidePopupStyle() {
        return com.kooo.evcam.settings.SettingsRegistry.SIDE_POPUP_STYLE.sanitize(
                prefs.getString(KEY_SIDE_POPUP_STYLE, null));
    }

    public void setSidePopupStyle(String style) {
        prefs.edit().putString(KEY_SIDE_POPUP_STYLE, style).apply();
    }

    /** 宽幅圆角的侧视弹窗（像特斯拉的盲区画面）。 */
    public boolean isSidePopupWide() {
        return "wide".equals(getSidePopupStyle());
    }

    /** 原厂画面（360、侧方小窗、泊车辅助）在时侧视照弹；R 档不弹。默认开。 */
    public boolean isSidePopupOverFactory() {
        return prefs.getBoolean(KEY_SIDE_POPUP_OVER_FACTORY, true);
    }

    public void setSidePopupOverFactory(boolean on) {
        prefs.edit().putBoolean(KEY_SIDE_POPUP_OVER_FACTORY, on).apply();
    }

    /** D 档时把侧视窗备着（透明、相机照推），打灯即出画面；代价是开车时相机一直开着。默认开。 */
    public boolean isSidePopupInstant() {
        return prefs.getBoolean(KEY_SIDE_POPUP_INSTANT, true);
    }

    public void setSidePopupInstant(boolean on) {
        prefs.edit().putBoolean(KEY_SIDE_POPUP_INSTANT, on).apply();
    }

    /** 灯灭后再留多少毫秒，0..3000，按 100 取整，默认 500（项目所有者 2026-10-18；之前是 1000）。 */
    public int getSidePopupCloseDelayMs() {
        int v = prefs.getInt(KEY_SIDE_POPUP_CLOSE_DELAY_MS, SIDE_POPUP_DEFAULT_CLOSE_DELAY_MS);
        return Math.max(0, Math.min(SIDE_POPUP_MAX_CLOSE_DELAY_MS, v));
    }

    public void setSidePopupCloseDelayMs(int ms) {
        int rounded = Math.round(ms / 100f) * 100;
        prefs.edit().putInt(KEY_SIDE_POPUP_CLOSE_DELAY_MS,
                Math.max(0, Math.min(SIDE_POPUP_MAX_CLOSE_DELAY_MS, rounded))).apply();
    }

    /** 侧视窗边长，屏幕高度的百分比。 */
    public int getSidePopupSizePercent() {
        int v = prefs.getInt(KEY_SIDE_POPUP_SIZE, SIDE_POPUP_DEFAULT_SIZE_PERCENT);
        return Math.max(SIDE_POPUP_MIN_SIZE_PERCENT, Math.min(SIDE_POPUP_MAX_SIZE_PERCENT, v));
    }

    public void setSidePopupSizePercent(int percent) {
        prefs.edit().putInt(KEY_SIDE_POPUP_SIZE,
                Math.max(SIDE_POPUP_MIN_SIZE_PERCENT, Math.min(SIDE_POPUP_MAX_SIZE_PERCENT, percent))).apply();
    }

    /** 侧视窗上下位置：剩余高度里的百分比，0 贴顶、100 贴底，默认 0。 */
    public int getSidePopupVerticalPercent() {
        int v = prefs.getInt(KEY_SIDE_POPUP_VERTICAL, 0);
        return Math.max(0, Math.min(100, v));
    }

    public void setSidePopupVerticalPercent(int percent) {
        prefs.edit().putInt(KEY_SIDE_POPUP_VERTICAL, Math.max(0, Math.min(100, percent))).apply();
    }

    /** 侧视虚拟相机的视野（度）。 */
    public int getSidePopupFov() {
        int v = prefs.getInt(KEY_SIDE_POPUP_FOV, SIDE_POPUP_DEFAULT_FOV);
        return Math.round(Math.max(com.kooo.evcam.zeekr.SideViewProjection.MIN_FOV_DEGREES,
                Math.min(com.kooo.evcam.zeekr.SideViewProjection.MAX_FOV_DEGREES, v)));
    }

    public void setSidePopupFov(int degrees) {
        prefs.edit().putInt(KEY_SIDE_POPUP_FOV, degrees).apply();
    }

    /** 侧视往车尾转多少度（负数往车头）。 */
    public int getSidePopupYaw() {
        int max = Math.round(com.kooo.evcam.zeekr.SideViewProjection.MAX_YAW_DEGREES);
        return Math.max(-max, Math.min(max, prefs.getInt(KEY_SIDE_POPUP_YAW, SIDE_POPUP_DEFAULT_YAW)));
    }

    public void setSidePopupYaw(int degrees) {
        prefs.edit().putInt(KEY_SIDE_POPUP_YAW, degrees).apply();
    }

    /** 侧视往上（车外）转多少度（负数往下）。 */
    public int getSidePopupPitch() {
        int max = Math.round(com.kooo.evcam.zeekr.SideViewProjection.MAX_PITCH_DEGREES);
        return Math.max(-max, Math.min(max, prefs.getInt(KEY_SIDE_POPUP_PITCH, SIDE_POPUP_DEFAULT_PITCH)));
    }

    public void setSidePopupPitch(int degrees) {
        prefs.edit().putInt(KEY_SIDE_POPUP_PITCH, degrees).apply();
    }

    /** 侧视画面平面内旋转多少度（正数顺时针）。左右分开：镜子安装倾斜往往不一样。 */
    public int getSidePopupRollLeft() {
        return readSidePopupRoll(KEY_SIDE_POPUP_ROLL_LEFT, SIDE_POPUP_DEFAULT_ROLL_LEFT);
    }

    public void setSidePopupRollLeft(int degrees) {
        prefs.edit().putInt(KEY_SIDE_POPUP_ROLL_LEFT, degrees).apply();
    }

    public int getSidePopupRollRight() {
        return readSidePopupRoll(KEY_SIDE_POPUP_ROLL_RIGHT, SIDE_POPUP_DEFAULT_ROLL);
    }

    public void setSidePopupRollRight(int degrees) {
        prefs.edit().putInt(KEY_SIDE_POPUP_ROLL_RIGHT, degrees).apply();
    }

    /** {@code lane} 为 {@link com.kooo.evcam.zeekr.LaneCycle#LEFT} / {@code RIGHT}。 */
    public int getSidePopupRollForLane(int lane) {
        return lane == com.kooo.evcam.zeekr.LaneCycle.RIGHT
                ? getSidePopupRollRight()
                : getSidePopupRollLeft();
    }

    private int readSidePopupRoll(String key, int fallback) {
        int max = Math.round(com.kooo.evcam.zeekr.SideViewProjection.MAX_ROLL_DEGREES);
        // A roll saved before left and right were split still counts for both sides
        int legacy = prefs.getInt(KEY_SIDE_POPUP_ROLL, fallback);
        int v = prefs.contains(key) ? prefs.getInt(key, legacy) : legacy;
        return Math.max(-max, Math.min(max, v));
    }

    public boolean isLicensePlateEnabled() {
        return prefs.getBoolean(KEY_LICENSE_PLATE_ENABLED, false);
    }

    public void setLicensePlateEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_LICENSE_PLATE_ENABLED, enabled).apply();
    }

    /**
     * 「时间水印」开关：只管日期时间（录像还有跟着它的规格行，照片还有尺寸行）。
     * 左上角的应用名和车牌号不看它。
     * @return true 表示启用时间水印
     */
    public boolean isTimestampWatermarkEnabled() {
        // 默认开启（项目所有者 2026-09-27 定；以前默认关）
        return prefs.getBoolean(KEY_TIMESTAMP_WATERMARK_ENABLED, true);
    }

    // ==================== 亮度/降噪调节配置相关方法 ====================
    
    /**
     * 设置是否启用亮度/降噪调节
     * @param enabled true 表示启用
     */
    public void setImageAdjustEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_IMAGE_ADJUST_ENABLED, enabled).apply();
        AppLog.d(TAG, "亮度/降噪调节设置: " + (enabled ? "启用" : "禁用"));
    }
    
    /**
     * 画面调节开没开。归开发者选项管，关着开发者选项时按关算；下面那几个参数只在开着时才用到。
     * @return true 表示启用
     */
    public boolean isImageAdjustEnabled() {
        return readBoolean(KEY_IMAGE_ADJUST_ENABLED, false);
    }
    
    /**
     * 设置曝光补偿值
     * @param value 曝光补偿值（范围取决于设备，通常 -12 到 +12）
     */
    public void setExposureCompensation(int value) {
        prefs.edit().putInt(KEY_EXPOSURE_COMPENSATION, value).apply();
        AppLog.d(TAG, "曝光补偿设置: " + value);
    }
    
    /**
     * 获取曝光补偿值
     * @return 曝光补偿值，默认为 0
     */
    public int getExposureCompensation() {
        return prefs.getInt(KEY_EXPOSURE_COMPENSATION, 0);
    }
    
    /**
     * 设置白平衡模式
     * @param mode 白平衡模式（AWB_MODE_* 常量）
     */
    public void setAwbMode(int mode) {
        prefs.edit().putInt(KEY_AWB_MODE, mode).apply();
        AppLog.d(TAG, "白平衡模式设置: " + mode);
    }
    
    /**
     * 获取白平衡模式
     * @return 白平衡模式，默认为 AWB_MODE_DEFAULT（不设置）
     */
    public int getAwbMode() {
        return prefs.getInt(KEY_AWB_MODE, AWB_MODE_DEFAULT);
    }
    
    /**
     * 设置色调映射模式
     * @param mode 色调映射模式（TONEMAP_MODE_* 常量）
     */
    public void setTonemapMode(int mode) {
        prefs.edit().putInt(KEY_TONEMAP_MODE, mode).apply();
        AppLog.d(TAG, "色调映射模式设置: " + mode);
    }
    
    /**
     * 获取色调映射模式
     * @return 色调映射模式，默认为 TONEMAP_MODE_DEFAULT（不设置）
     */
    public int getTonemapMode() {
        return prefs.getInt(KEY_TONEMAP_MODE, TONEMAP_MODE_DEFAULT);
    }
    
    /**
     * 设置边缘增强模式
     * @param mode 边缘增强模式（EDGE_MODE_* 常量）
     */
    public void setEdgeMode(int mode) {
        prefs.edit().putInt(KEY_EDGE_MODE, mode).apply();
        AppLog.d(TAG, "边缘增强模式设置: " + mode);
    }
    
    /**
     * 获取边缘增强模式
     * @return 边缘增强模式，默认为 EDGE_MODE_DEFAULT（不设置）
     */
    public int getEdgeMode() {
        return prefs.getInt(KEY_EDGE_MODE, EDGE_MODE_DEFAULT);
    }
    
    /**
     * 设置降噪模式
     * @param mode 降噪模式（NOISE_REDUCTION_* 常量）
     */
    public void setNoiseReductionMode(int mode) {
        prefs.edit().putInt(KEY_NOISE_REDUCTION_MODE, mode).apply();
        AppLog.d(TAG, "降噪模式设置: " + mode);
    }
    
    /**
     * 获取降噪模式
     * @return 降噪模式，默认为 NOISE_REDUCTION_DEFAULT（不设置）
     */
    public int getNoiseReductionMode() {
        return prefs.getInt(KEY_NOISE_REDUCTION_MODE, NOISE_REDUCTION_DEFAULT);
    }
    
    /**
     * 设置特效模式
     * @param mode 特效模式（EFFECT_MODE_* 常量）
     */
    public void setEffectMode(int mode) {
        prefs.edit().putInt(KEY_EFFECT_MODE, mode).apply();
        AppLog.d(TAG, "特效模式设置: " + mode);
    }
    
    /**
     * 获取特效模式
     * @return 特效模式，默认为 EFFECT_MODE_DEFAULT（不设置）
     */
    public int getEffectMode() {
        return prefs.getInt(KEY_EFFECT_MODE, EFFECT_MODE_DEFAULT);
    }


    /**
     * 重置所有亮度/降噪调节参数为默认值
     */
    public void resetImageAdjustParams() {
        prefs.edit()
            .putInt(KEY_EXPOSURE_COMPENSATION, 0)
            .putInt(KEY_AWB_MODE, AWB_MODE_DEFAULT)
            .putInt(KEY_TONEMAP_MODE, TONEMAP_MODE_DEFAULT)
            .putInt(KEY_EDGE_MODE, EDGE_MODE_DEFAULT)
            .putInt(KEY_NOISE_REDUCTION_MODE, NOISE_REDUCTION_DEFAULT)
            .putInt(KEY_EFFECT_MODE, EFFECT_MODE_DEFAULT)
            .apply();
        AppLog.d(TAG, "亮度/降噪调节参数已重置为默认值");
    }
    
    /**
     * 获取白平衡模式的显示名称
     */
    public static String getAwbModeDisplayName(Context context, int mode) {
        switch (mode) {
            case AWB_MODE_DEFAULT: return context.getString(R.string.adj_default);
            case AWB_MODE_AUTO: return context.getString(R.string.awb_auto);
            case AWB_MODE_INCANDESCENT: return context.getString(R.string.awb_incandescent);
            case AWB_MODE_FLUORESCENT: return context.getString(R.string.awb_fluorescent);
            case AWB_MODE_WARM_FLUORESCENT: return context.getString(R.string.awb_warm_fluorescent);
            case AWB_MODE_DAYLIGHT: return context.getString(R.string.awb_daylight);
            case AWB_MODE_CLOUDY_DAYLIGHT: return context.getString(R.string.awb_cloudy);
            case AWB_MODE_TWILIGHT: return context.getString(R.string.awb_twilight);
            case AWB_MODE_SHADE: return context.getString(R.string.awb_shade);
            default: return "—";
        }
    }
    
    /**
     * 获取色调映射模式的显示名称
     */
    public static String getTonemapModeDisplayName(Context context, int mode) {
        switch (mode) {
            case TONEMAP_MODE_DEFAULT: return context.getString(R.string.adj_default);
            case TONEMAP_MODE_CONTRAST_CURVE: return context.getString(R.string.tonemap_contrast_curve);
            case TONEMAP_MODE_FAST: return context.getString(R.string.mode_fast);
            case TONEMAP_MODE_HIGH_QUALITY: return context.getString(R.string.mode_high_quality);
            default: return "—";
        }
    }
    
    /**
     * 获取边缘增强模式的显示名称
     */
    public static String getEdgeModeDisplayName(Context context, int mode) {
        switch (mode) {
            case EDGE_MODE_DEFAULT: return context.getString(R.string.adj_default);
            case EDGE_MODE_OFF: return context.getString(R.string.mode_off);
            case EDGE_MODE_FAST: return context.getString(R.string.mode_fast);
            case EDGE_MODE_HIGH_QUALITY: return context.getString(R.string.mode_high_quality);
            default: return "—";
        }
    }
    
    /**
     * 获取降噪模式的显示名称
     */
    public static String getNoiseReductionModeDisplayName(Context context, int mode) {
        switch (mode) {
            case NOISE_REDUCTION_DEFAULT: return context.getString(R.string.adj_default);
            case NOISE_REDUCTION_OFF: return context.getString(R.string.mode_off);
            case NOISE_REDUCTION_FAST: return context.getString(R.string.mode_fast);
            case NOISE_REDUCTION_HIGH_QUALITY: return context.getString(R.string.mode_high_quality);
            default: return "—";
        }
    }
    
    /**
     * 获取特效模式的显示名称
     */
    public static String getEffectModeDisplayName(Context context, int mode) {
        switch (mode) {
            case EFFECT_MODE_DEFAULT: return context.getString(R.string.adj_default);
            case EFFECT_MODE_OFF: return context.getString(R.string.mode_off);
            case EFFECT_MODE_MONO: return context.getString(R.string.effect_mono);
            case EFFECT_MODE_NEGATIVE: return context.getString(R.string.effect_negative);
            case EFFECT_MODE_SOLARIZE: return context.getString(R.string.effect_solarize);
            case EFFECT_MODE_SEPIA: return context.getString(R.string.effect_sepia);
            case EFFECT_MODE_AQUA: return context.getString(R.string.effect_aqua);
            default: return "—";
        }
    }


    // ==================== 悬浮按钮的动作 ====================

    private static final String KEY_FLOATING_TAP_ACTION = "floating_tap_action";
    private static final String KEY_FLOATING_LONG_PRESS_ACTION = "floating_long_press_action";
    private static final String KEY_FLOATING_DURATION_VISIBLE = "floating_duration_visible";
    private static final String KEY_FLOATING_LOCKED = "floating_position_locked";

    /**
     * 位置锁上之后就拖不动了。
     *
     * <p>摆好之后再碰它，多半是误触 —— 而这个按钮就摆在画面上，开车时手
     * 蹭一下它就跑了。锁只锁拖拽，单击和长按照旧。</p>
     */
    public boolean isFloatingPositionLocked() {
        return prefs.getBoolean(KEY_FLOATING_LOCKED, false);
    }

    public void setFloatingPositionLocked(boolean locked) {
        prefs.edit().putBoolean(KEY_FLOATING_LOCKED, locked).apply();
    }

    /**
     * 单击做什么。默认「打开主界面」—— 手指擦到按钮就停了录像，
     * 是行车记录仪最不该发生的事。
     */
    public String getFloatingTapAction() {
        return prefs.getString(KEY_FLOATING_TAP_ACTION,
                com.kooo.evcam.overlay.FloatingAction.OPEN_APP.key);
    }

    public void setFloatingTapAction(String key) {
        prefs.edit().putString(KEY_FLOATING_TAP_ACTION, key).apply();
    }

    /** 长按做什么。默认同上。 */
    public String getFloatingLongPressAction() {
        return prefs.getString(KEY_FLOATING_LONG_PRESS_ACTION,
                com.kooo.evcam.overlay.FloatingAction.OPEN_APP.key);
    }

    public void setFloatingLongPressAction(String key) {
        prefs.edit().putString(KEY_FLOATING_LONG_PRESS_ACTION, key).apply();
    }

    /** 录制时在按钮旁显示已录时长。 */
    public boolean isFloatingDurationVisible() {
        return prefs.getBoolean(KEY_FLOATING_DURATION_VISIBLE, false);
    }

    public void setFloatingDurationVisible(boolean visible) {
        prefs.edit().putBoolean(KEY_FLOATING_DURATION_VISIBLE, visible).apply();
    }

    // ==================== 录制悬浮按钮配置 ====================

    private static final String KEY_RECORDING_FLOATING_ENABLED = "recording_floating_enabled";
    private static final String KEY_RECORDING_FLOATING_BUTTON_SIZE = "recording_floating_button_size";
    private static final String KEY_RECORDING_FLOATING_TIME_TEXT_SIZE = "recording_floating_time_text_size";
    // 录制悬浮按钮的位置。上游没有存过位置，所以每次启动都回到默认点。
    private static final String KEY_RECORDING_FLOATING_X = "recording_floating_x";
    private static final String KEY_RECORDING_FLOATING_Y = "recording_floating_y";
    private static final boolean DEFAULT_RECORDING_FLOATING_ENABLED = true;  // 默认开启
    // 0.45.2 起整档上移 50%：65dp 在车上偏小，最小档也够不着。原值是实车测的，
    // 新值就是它乘 1.5，不另起炉灶
    private static final int DEFAULT_BUTTON_SIZE_DP = 92;
    private static final int DEFAULT_TIME_TEXT_SIZE_SP = 14;

    /**
     * 是否启用录制悬浮按钮
     */
    public boolean isRecordingFloatingEnabled() {
        return prefs.getBoolean(KEY_RECORDING_FLOATING_ENABLED, DEFAULT_RECORDING_FLOATING_ENABLED);
    }

    /**
     * 设置录制悬浮按钮启用状态
     */
    public void setRecordingFloatingEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_RECORDING_FLOATING_ENABLED, enabled).apply();
        AppLog.d(TAG, "录制悬浮按钮设置: " + (enabled ? "启用" : "禁用"));
    }

    /**
     * 获取录制悬浮按钮大小（dp）
     */
    public int getRecordingFloatingButtonSizeDp() {
        return prefs.getInt(KEY_RECORDING_FLOATING_BUTTON_SIZE, DEFAULT_BUTTON_SIZE_DP);
    }

    /**
     * 设置录制悬浮按钮大小（dp）
     */
    public void setRecordingFloatingButtonSizeDp(int sizeDp) {
        prefs.edit().putInt(KEY_RECORDING_FLOATING_BUTTON_SIZE, sizeDp).apply();
        AppLog.d(TAG, "录制悬浮按钮大小设置: " + sizeDp + "dp");
    }

    /**
     * 获取录制悬浮按钮时间文字大小（sp）
     */
    public int getRecordingFloatingTimeTextSizeSp() {
        return prefs.getInt(KEY_RECORDING_FLOATING_TIME_TEXT_SIZE, DEFAULT_TIME_TEXT_SIZE_SP);
    }

    /**
     * 设置录制悬浮按钮时间文字大小（sp）
     */
    /**
     * 记住录制悬浮按钮被拖到哪里。
     *
     * <p>上游只在内存里改 layoutParams，从不落盘，所以每次重启都回到屏幕左侧中间。</p>
     */
    public void setRecordingFloatingPosition(int x, int y) {
        prefs.edit()
                .putInt(KEY_RECORDING_FLOATING_X, x)
                .putInt(KEY_RECORDING_FLOATING_Y, y)
                .apply();
    }

    /** 返回 -1 表示还没存过，调用方应使用默认位置。 */
    public int getRecordingFloatingX() {
        return prefs.getInt(KEY_RECORDING_FLOATING_X, -1);
    }

    public int getRecordingFloatingY() {
        return prefs.getInt(KEY_RECORDING_FLOATING_Y, -1);
    }

    /**
     * 把录制悬浮按钮恢复出厂：位置、按钮大小、时间字号。
     */
    public void resetRecordingFloatingLayout() {
        prefs.edit()
                .remove(KEY_RECORDING_FLOATING_X)
                .remove(KEY_RECORDING_FLOATING_Y)
                .remove(KEY_RECORDING_FLOATING_BUTTON_SIZE)
                .remove(KEY_RECORDING_FLOATING_TIME_TEXT_SIZE)
                .apply();
        AppLog.i(TAG, "录制悬浮按钮布局已恢复默认");
    }

    public void setRecordingFloatingTimeTextSizeSp(int sizeSp) {
        prefs.edit().putInt(KEY_RECORDING_FLOATING_TIME_TEXT_SIZE, sizeSp).apply();
        AppLog.d(TAG, "录制悬浮按钮时间文字大小设置: " + sizeSp + "sp");
    }

    // ==================== Dash panel ====================

    private static final String KEY_DASH_PANEL = "dash_panel";
    private static final String KEY_DASH_PANEL_BOUNDS = "dash_panel_bounds";

    /** Floating Dash panel over other apps (overlay.DashPanelService). Off by default. */
    public boolean isDashPanelEnabled() {
        return prefs.getBoolean(KEY_DASH_PANEL, false);
    }

    public void setDashPanelEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_DASH_PANEL, on).apply();
    }

    /** x, y, width, height in pixels; width 0 = never moved. */
    public int[] getDashPanelBounds() {
        int[] out = new int[4];
        String[] parts = prefs.getString(KEY_DASH_PANEL_BOUNDS, "").split(",");
        if (parts.length == 4) {
            try {
                for (int i = 0; i < 4; i++) {
                    out[i] = Integer.parseInt(parts[i].trim());
                }
            } catch (NumberFormatException e) {
                return new int[4];
            }
        }
        return out;
    }

    public void setDashPanelBounds(int x, int y, int width, int height) {
        prefs.edit().putString(KEY_DASH_PANEL_BOUNDS, x + "," + y + "," + width + "," + height).apply();
    }

    private static final String KEY_DASH_PANEL_MINIMIZED = "dash_panel_minimized";

    /** Dash panel shown as its small pill (speed and gear) instead of the whole panel. */
    public boolean isDashPanelMinimized() {
        return prefs.getBoolean(KEY_DASH_PANEL_MINIMIZED, false);
    }

    public void setDashPanelMinimized(boolean minimized) {
        prefs.edit().putBoolean(KEY_DASH_PANEL_MINIMIZED, minimized).apply();
    }

    private static final String KEY_DASH_GAUGES = "dash_gauges";
    private static final String KEY_DASH_GAUGE_SLOTS = "dash_gauge_slots";

    /** Three gauges under the Dash panel (overlay.DashGaugesView). Off by default. */
    public boolean isDashGaugesEnabled() {
        return prefs.getBoolean(KEY_DASH_GAUGES, false);
    }

    public void setDashGaugesEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_DASH_GAUGES, on).apply();
    }

    /** The gauges as stored by {@link com.kooo.evcam.overlay.DashGauge#write}; empty = the defaults. */
    public String getDashGaugeSlots() {
        return prefs.getString(KEY_DASH_GAUGE_SLOTS, "");
    }

    public void setDashGaugeSlots(String slots) {
        prefs.edit().putString(KEY_DASH_GAUGE_SLOTS, slots).apply();
    }

    private static final String KEY_DASH_GAUGES_BOUNDS = "dash_gauges_bounds";

    /** Where the gauges float on their own (no Dash panel): x, y, width, height in pixels; width 0 = never moved. */
    public int[] getDashGaugesBounds() {
        int[] out = new int[4];
        String[] parts = prefs.getString(KEY_DASH_GAUGES_BOUNDS, "").split(",");
        if (parts.length == 4) {
            try {
                for (int i = 0; i < 4; i++) {
                    out[i] = Integer.parseInt(parts[i].trim());
                }
            } catch (NumberFormatException e) {
                return new int[4];
            }
        }
        return out;
    }

    public void setDashGaugesBounds(int x, int y, int width, int height) {
        prefs.edit().putString(KEY_DASH_GAUGES_BOUNDS, x + "," + y + "," + width + "," + height).apply();
    }

    // ==================== Macro pad ====================

    private static final String KEY_HOME_CARD_ORDER = "home_card_order";
    private static final String KEY_HOME_CARDS_HIDDEN = "home_cards_hidden";

    /** Home cards in the person's order ({@link com.kooo.evcam.home.HomeCardOrder}), null for the usual order. */
    public String getHomeCardOrder() {
        return prefs.getString(KEY_HOME_CARD_ORDER, null);
    }

    public void setHomeCardOrder(String ids) {
        prefs.edit().putString(KEY_HOME_CARD_ORDER, ids).apply();
    }

    /** Home cards the person removed from the page, null for none. */
    public String getHomeCardsHidden() {
        return prefs.getString(KEY_HOME_CARDS_HIDDEN, null);
    }

    public void setHomeCardsHidden(String ids) {
        prefs.edit().putString(KEY_HOME_CARDS_HIDDEN, ids).apply();
    }

    private static final String KEY_SAVED_PLACES = "saved_places";

    /** Places the person named, as JSON ({@link com.kooo.evcam.nav.SavedPlaces}). */
    public String getSavedPlaces() {
        return prefs.getString(KEY_SAVED_PLACES, null);
    }

    public void setSavedPlaces(String json) {
        prefs.edit().putString(KEY_SAVED_PLACES, json).apply();
    }

    private static final String KEY_AUTOMATION = "automation_on";
    private static final String KEY_AUTOMATION_RULES = "automation_rules";

    /** Run the person's automations (automation.Automation). Off by default: it writes to the car. */
    public boolean isAutomationOn() {
        return prefs.getBoolean(KEY_AUTOMATION, false);
    }

    public void setAutomationOn(boolean on) {
        prefs.edit().putBoolean(KEY_AUTOMATION, on).apply();
    }

    /** The automations as JSON ({@link com.kooo.evcam.automation.AutomationRule}), null before the first one. */
    public String getAutomationRules() {
        return prefs.getString(KEY_AUTOMATION_RULES, null);
    }

    public void setAutomationRules(String json) {
        prefs.edit().putString(KEY_AUTOMATION_RULES, json).apply();
    }

    private static final String KEY_BATTERY_PILL = "battery_pill";
    private static final String KEY_BATTERY_PILL_BOUNDS = "battery_pill_bounds";

    /** Battery only, a small floating pill (overlay.BatteryPill). Off by default. */
    public boolean isBatteryPillEnabled() {
        return prefs.getBoolean(KEY_BATTERY_PILL, false);
    }

    public void setBatteryPillEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_BATTERY_PILL, on).apply();
    }

    /** x, y, width, height in pixels; width 0 = never moved. */
    public int[] getBatteryPillBounds() {
        int[] out = new int[4];
        String[] parts = prefs.getString(KEY_BATTERY_PILL_BOUNDS, "").split(",");
        if (parts.length == 4) {
            try {
                for (int i = 0; i < 4; i++) {
                    out[i] = Integer.parseInt(parts[i].trim());
                }
            } catch (NumberFormatException e) {
                return new int[4];
            }
        }
        return out;
    }

    public void setBatteryPillBounds(int x, int y, int width, int height) {
        prefs.edit().putString(KEY_BATTERY_PILL_BOUNDS, x + "," + y + "," + width + "," + height).apply();
    }

    private static final String KEY_MACRO_PAD = "macro_pad";
    private static final String KEY_MACRO_PAD_SLOTS = "macro_pad_slots";
    private static final String KEY_MACRO_PAD_BOUNDS = "macro_pad_bounds";

    /** Floating Macro pad over other apps (overlay.MacroPadService). Off by default. */
    public boolean isMacroPadEnabled() {
        return prefs.getBoolean(KEY_MACRO_PAD, false);
    }

    public void setMacroPadEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_MACRO_PAD, on).apply();
    }

    /** The pad's buttons as stored by {@link com.kooo.evcam.overlay.MacroPadSlots}; null = never set. */
    public String getMacroPadSlots() {
        return prefs.getString(KEY_MACRO_PAD_SLOTS, null);
    }

    public void setMacroPadSlots(String slots) {
        prefs.edit().putString(KEY_MACRO_PAD_SLOTS, slots).apply();
    }

    /** x, y, width, height in pixels; width 0 = never moved. */
    public int[] getMacroPadBounds() {
        int[] out = new int[4];
        String[] parts = prefs.getString(KEY_MACRO_PAD_BOUNDS, "").split(",");
        if (parts.length == 4) {
            try {
                for (int i = 0; i < 4; i++) {
                    out[i] = Integer.parseInt(parts[i].trim());
                }
            } catch (NumberFormatException e) {
                return new int[4];
            }
        }
        return out;
    }

    public void setMacroPadBounds(int x, int y, int width, int height) {
        prefs.edit().putString(KEY_MACRO_PAD_BOUNDS, x + "," + y + "," + width + "," + height).apply();
    }

    // ==================== Places from the iPhone (trip.Trip, for Navigation) ====================

    private static final String KEY_ARRIVAL_TOKEN = "arrival_token";
    private static final String KEY_ARRIVAL_DESTINATION = "arrival_destination";

    /** The secret part of the phone's address, made once and kept so the iPhone Shortcut keeps working. */
    public String getArrivalToken() {
        String token = prefs.getString(KEY_ARRIVAL_TOKEN, "");
        if (token.isEmpty()) {
            byte[] bytes = new byte[5];
            new java.security.SecureRandom().nextBytes(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format(java.util.Locale.US, "%02x", b));
            }
            token = sb.toString();
            prefs.edit().putString(KEY_ARRIVAL_TOKEN, token).apply();
        }
        return token;
    }

    /** The current destination as "lat,lng,setAtMillis,name", or "" for none. */
    public String getArrivalDestination() {
        return prefs.getString(KEY_ARRIVAL_DESTINATION, "");
    }

    public void setArrivalDestination(String value) {
        prefs.edit().putString(KEY_ARRIVAL_DESTINATION, value == null ? "" : value).apply();
    }

    // ==================== 全屏遮罩 ====================

    public boolean isDimOverlayEnabled() {
        return prefs.getBoolean(KEY_DIM_ENABLED, false);
    }

    public void setDimOverlayEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DIM_ENABLED, enabled).apply();
    }

    private static final String KEY_BUTTON_SHORTCUTS = "button_shortcuts";

    public String getButtonShortcuts() {
        return prefs.getString(KEY_BUTTON_SHORTCUTS, "");
    }

    public void setButtonShortcuts(String raw) {
        prefs.edit().putString(KEY_BUTTON_SHORTCUTS, raw == null ? "" : raw).apply();
    }

    private static final String KEY_SPEAK_MODE = "speak_mode";
    private static final String KEY_SPEAK_SECONDS = "speak_seconds";
    private static final String KEY_SPEAK_VOLUME = "speak_volume";
    private static final String KEY_SPEAK_SPEAKER = "speak_speaker";
    private static final String KEY_SPEAK_BOOST = "speak_boost";

    /** {@code hold} or {@code once}. Missing value is press-and-hold. */
    public String getSpeakMode() {
        return prefs.getString(KEY_SPEAK_MODE, com.kooo.evcam.input.SpeakPlan.MODE_HOLD);
    }

    public void setSpeakMode(String mode) {
        prefs.edit().putString(KEY_SPEAK_MODE,
                com.kooo.evcam.input.SpeakPlan.isOnce(mode)
                        ? com.kooo.evcam.input.SpeakPlan.MODE_ONCE
                        : com.kooo.evcam.input.SpeakPlan.MODE_HOLD).apply();
    }

    public int getSpeakSeconds() {
        return com.kooo.evcam.input.SpeakPlan.seconds(prefs.getInt(KEY_SPEAK_SECONDS, 10));
    }

    public void setSpeakSeconds(int seconds) {
        prefs.edit().putInt(KEY_SPEAK_SECONDS, com.kooo.evcam.input.SpeakPlan.seconds(seconds)).apply();
    }

    /** 100 is the level the outside speaker was tuned at. */
    public int getSpeakVolume() {
        return com.kooo.evcam.input.SpeakPlan.volume(prefs.getInt(KEY_SPEAK_VOLUME, 100));
    }

    public void setSpeakVolume(int volume) {
        prefs.edit().putInt(KEY_SPEAK_VOLUME, com.kooo.evcam.input.SpeakPlan.volume(volume)).apply();
    }

    /** Mic boost for the megaphone: 1 normal, 2 high, 3 max. */
    public int getSpeakBoost() {
        return com.kooo.evcam.input.SpeakPlan.boost(prefs.getInt(KEY_SPEAK_BOOST, 1));
    }

    public void setSpeakBoost(int boost) {
        prefs.edit().putInt(KEY_SPEAK_BOOST, com.kooo.evcam.input.SpeakPlan.boost(boost)).apply();
    }

    /**
     * Speakers the megaphone and the outside speaker play on, all at once. Before 1.2.1 one
     * address was saved under the same key, which reads as a list of one.
     */
    public java.util.List<String> getSpeakSpeakers() {
        return com.kooo.evcam.input.SpeakPlan.speakers(prefs.getString(KEY_SPEAK_SPEAKER, ""));
    }

    public void setSpeakSpeakers(java.util.List<String> addresses) {
        prefs.edit().putString(KEY_SPEAK_SPEAKER, com.kooo.evcam.input.SpeakPlan.joinSpeakers(addresses)).apply();
    }

    private static final String KEY_OUTSIDE_SPEAKER_VOLUME = "outside_speaker_volume";

    /** Beta outside speaker (head unit playback on the outside bus), 0–100. Plays on the megaphone's speaker. */
    public int getOutsideSpeakerVolume() {
        return com.kooo.evcam.input.SpeakPlan.volume(prefs.getInt(KEY_OUTSIDE_SPEAKER_VOLUME, 70));
    }

    public void setOutsideSpeakerVolume(int volume) {
        prefs.edit().putInt(KEY_OUTSIDE_SPEAKER_VOLUME, com.kooo.evcam.input.SpeakPlan.volume(volume)).apply();
    }

    private static final String KEY_SHORTCUT_CATCH_EVERYWHERE = "shortcut_catch_everywhere";

    /** 没有无障碍服务时，用按键捕捉窗让快捷键在任何界面生效（试验）。 */
    public boolean isShortcutCatchEverywhere() {
        return prefs.getBoolean(KEY_SHORTCUT_CATCH_EVERYWHERE, true);
    }

    public void setShortcutCatchEverywhere(boolean on) {
        prefs.edit().putBoolean(KEY_SHORTCUT_CATCH_EVERYWHERE, on).apply();
    }

    private static final String KEY_STICKER_ENABLED = "sticker_enabled";
    private static final String KEY_STICKER_DEVICES = "sticker_devices";

    /** Smart sticker shortcut. Off until turned on from the experimental screen. */
    public boolean isStickerEnabled() {
        return prefs.getBoolean(KEY_STICKER_ENABLED, false);
    }

    public void setStickerEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_STICKER_ENABLED, on).apply();
    }

    /** Saved sticker addresses, one MAC per line. */
    public String getStickerDevices() {
        return prefs.getString(KEY_STICKER_DEVICES, "");
    }

    public void setStickerDevices(String raw) {
        prefs.edit().putString(KEY_STICKER_DEVICES, raw == null ? "" : raw).apply();
    }

    private static final String KEY_MOOD_LIGHT_ADDRESS = "mood_light_address";
    private static final String KEY_MOOD_LIGHT_FAMILY = "mood_light_family";
    private static final String KEY_MOOD_LIGHT_COLOR = "mood_light_color";
    private static final String KEY_MOOD_LIGHT_BRIGHTNESS = "mood_light_brightness";

    /** Mood light's MAC, empty when none is saved. */
    public String getMoodLightAddress() {
        return prefs.getString(KEY_MOOD_LIGHT_ADDRESS, "");
    }

    public void setMoodLightAddress(String address) {
        prefs.edit().putString(KEY_MOOD_LIGHT_ADDRESS, address == null ? "" : address).apply();
    }

    /** {@code LightProtocol.Family} name last read from the light, empty before the first link. */
    public String getMoodLightFamily() {
        return prefs.getString(KEY_MOOD_LIGHT_FAMILY, "");
    }

    public void setMoodLightFamily(String family) {
        prefs.edit().putString(KEY_MOOD_LIGHT_FAMILY, family == null ? "" : family).apply();
    }

    /** Last color sent, {@code 0xRRGGBB}. */
    public int getMoodLightColor() {
        return prefs.getInt(KEY_MOOD_LIGHT_COLOR, 0x8000FF);
    }

    public void setMoodLightColor(int rgb) {
        prefs.edit().putInt(KEY_MOOD_LIGHT_COLOR, rgb & 0xFFFFFF).apply();
    }

    /** Last brightness sent, 0–100. */
    public int getMoodLightBrightness() {
        return prefs.getInt(KEY_MOOD_LIGHT_BRIGHTNESS, 80);
    }

    public void setMoodLightBrightness(int brightness) {
        prefs.edit().putInt(KEY_MOOD_LIGHT_BRIGHTNESS, Math.max(0, Math.min(100, brightness))).apply();
    }

    private static final String KEY_MOOD_LIGHT_GEAR = "mood_light_gear";
    private static final String KEY_MOOD_LIGHT_ADDRESSES = "mood_light_addresses";
    private static final String KEY_MOOD_LIGHT_GROUPS = "mood_light_groups";
    private static final String KEY_MOOD_LIGHT_ON = "mood_light_on";
    private static final String KEY_MOOD_LIGHT_PAGE = "mood_light_page";

    /** Page open on the mood light screen last time: 0 Color, 1 Gear &amp; speed, 2 Try it. */
    public int getMoodLightPage() {
        return prefs.getInt(KEY_MOOD_LIGHT_PAGE, 0);
    }

    public void setMoodLightPage(int page) {
        prefs.edit().putInt(KEY_MOOD_LIGHT_PAGE, page).apply();
    }

    /** Master switch: off, no group follows the gear and their lights are turned off. On by default. */
    public boolean isMoodLightOn() {
        return prefs.getBoolean(KEY_MOOD_LIGHT_ON, true);
    }

    public void setMoodLightOn(boolean on) {
        prefs.edit().putBoolean(KEY_MOOD_LIGHT_ON, on).apply();
    }

    private static final String KEY_MOOD_LIGHT_BLIND_SPOT_BLINK = "mood_light_blind_spot_blink";

    /** Blink the mood lights orange while signalling towards a car in the blind spot ({@code light.BlindSpotBlink}). On by default. */
    public boolean isMoodLightBlindSpotBlink() {
        return prefs.getBoolean(KEY_MOOD_LIGHT_BLIND_SPOT_BLINK, true);
    }

    public void setMoodLightBlindSpotBlink(boolean on) {
        prefs.edit().putBoolean(KEY_MOOD_LIGHT_BLIND_SPOT_BLINK, on).apply();
    }
    private static final String KEY_REAR_AC_RESTORE = "rear_ac_restore";
    private static final String KEY_REAR_AC_WANTED = "rear_ac_wanted";

    /** Turn the rear AC back on after the climate went off and on ({@code climate.RearAc}). Off by default. */
    public boolean isRearAcRestore() {
        return prefs.getBoolean(KEY_REAR_AC_RESTORE, false);
    }

    public void setRearAcRestore(boolean on) {
        prefs.edit().putBoolean(KEY_REAR_AC_RESTORE, on).apply();
    }

    /** The rear AC was last set on while the climate ran. */
    public boolean isRearAcWanted() {
        return prefs.getBoolean(KEY_REAR_AC_WANTED, false);
    }

    public void setRearAcWanted(boolean on) {
        prefs.edit().putBoolean(KEY_REAR_AC_WANTED, on).apply();
    }

    private static final String KEY_MOOD_LIGHT_GROUP_SHOWN = "mood_light_group_shown";

    /**
     * {@code light.MoodLightGroups} as JSON. Empty before groups: the old one set of lights,
     * rules and colour ({@link #getMoodLightAddresses}, {@link #getMoodLightGearRules}) is then
     * read as the first group.
     */
    public String getMoodLightGroups() {
        return prefs.getString(KEY_MOOD_LIGHT_GROUPS, "");
    }

    public void setMoodLightGroups(String json) {
        prefs.edit().putString(KEY_MOOD_LIGHT_GROUPS, json == null ? "" : json).apply();
    }

    /** Group open on the mood light screen last time, empty for the first. */
    public String getMoodLightGroupShown() {
        return prefs.getString(KEY_MOOD_LIGHT_GROUP_SHOWN, "");
    }

    public void setMoodLightGroupShown(String id) {
        prefs.edit().putString(KEY_MOOD_LIGHT_GROUP_SHOWN, id == null ? "" : id).apply();
    }

    /**
     * Every light in the mood light group, in the order they were added. Before groups there was
     * one ({@link #getMoodLightAddress}); it is the group until the list is first written.
     */
    public java.util.List<String> getMoodLightAddresses() {
        java.util.List<String> out = new java.util.ArrayList<>();
        String raw = prefs.getString(KEY_MOOD_LIGHT_ADDRESSES, null);
        if (raw == null) {
            raw = getMoodLightAddress();
        }
        for (String line : raw.split("\n")) {
            String address = line.trim();
            if (!address.isEmpty() && !out.contains(address)) {
                out.add(address);
            }
        }
        return out;
    }

    public void setMoodLightAddresses(java.util.List<String> addresses) {
        prefs.edit()
                .putString(KEY_MOOD_LIGHT_ADDRESSES, android.text.TextUtils.join("\n", addresses))
                .putString(KEY_MOOD_LIGHT_ADDRESS, addresses.isEmpty() ? "" : addresses.get(0))
                .apply();
    }

    /** {@code light.GearLightRules} as JSON, empty before the first edit (the defaults, off). */
    public String getMoodLightGearRules() {
        return prefs.getString(KEY_MOOD_LIGHT_GEAR, "");
    }

    public void setMoodLightGearRules(String json) {
        prefs.edit().putString(KEY_MOOD_LIGHT_GEAR, json == null ? "" : json).apply();
    }

    private static final String KEY_SAVED_CLIPS = "saved_clip_groups";
    private static final String KEY_SAVE_MOMENT_USB = "save_moment_usb";
    private static final String KEY_SAVE_MOMENT_DRIVE = "save_moment_drive";

    /** Protected segment stamps ({@code yyyyMMdd_HHmmss}). Auto-delete never removes them. */
    public java.util.Set<String> getSavedClipGroups() {
        return com.kooo.evcam.recording.SavedClips.parse(prefs.getString(KEY_SAVED_CLIPS, ""));
    }

    public void setSavedClipGroups(java.util.Set<String> stamps) {
        prefs.edit().putString(KEY_SAVED_CLIPS,
                com.kooo.evcam.recording.SavedClips.write(stamps)).apply();
    }

    /** 保存这一刻时，把已完成的文件再拷一份到 U 盘的 moments。默认开。 */
    public boolean isSaveMomentUsb() {
        return prefs.getBoolean(KEY_SAVE_MOMENT_USB, true);
    }

    public void setSaveMomentUsb(boolean on) {
        prefs.edit().putBoolean(KEY_SAVE_MOMENT_USB, on).apply();
    }

    /** 保存这一刻时再上传到 Google Drive。默认关，而且要已登录。 */
    public boolean isSaveMomentDrive() {
        return prefs.getBoolean(KEY_SAVE_MOMENT_DRIVE, false);
    }

    public void setSaveMomentDrive(boolean on) {
        prefs.edit().putBoolean(KEY_SAVE_MOMENT_DRIVE, on).apply();
    }

    public void addSavedClipGroups(java.util.Collection<String> stamps) {
        if (stamps == null || stamps.isEmpty()) {
            return;
        }
        java.util.Set<String> all = getSavedClipGroups();
        boolean changed = false;
        for (String stamp : stamps) {
            String n = com.kooo.evcam.recording.SavedClips.normalize(stamp);
            if (n != null && all.add(n)) {
                changed = true;
            }
        }
        if (changed) {
            setSavedClipGroups(all);
        }
    }

    private static final String KEY_AUTO_DIM = "auto_dim_enabled";
    private static final String KEY_AUTO_DIM_START = "auto_dim_start_hour";
    private static final String KEY_AUTO_DIM_END = "auto_dim_end_hour";

    /** Experimental: dim on by wall-clock night window. */
    public boolean isAutoDimEnabled() {
        return prefs.getBoolean(KEY_AUTO_DIM, false);
    }

    public void setAutoDimEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_AUTO_DIM, on).apply();
    }

    /** Hour 0–23 when dim turns on (default 19). */
    public int getAutoDimStartHour() {
        return clampHour(prefs.getInt(KEY_AUTO_DIM_START, 19));
    }

    public void setAutoDimStartHour(int hour) {
        prefs.edit().putInt(KEY_AUTO_DIM_START, clampHour(hour)).apply();
    }

    /** Hour 0–23 when dim turns off (default 7). */
    public int getAutoDimEndHour() {
        return clampHour(prefs.getInt(KEY_AUTO_DIM_END, 7));
    }

    public void setAutoDimEndHour(int hour) {
        prefs.edit().putInt(KEY_AUTO_DIM_END, clampHour(hour)).apply();
    }

    private static int clampHour(int hour) {
        if (hour < 0) {
            return 0;
        }
        if (hour > 23) {
            return 23;
        }
        return hour;
    }

    public int getDimOpacity() {
        return clampPercent(prefs.getInt(KEY_DIM_OPACITY, DIM_OPACITY_DEFAULT));
    }

    public void setDimOpacity(int percent) {
        prefs.edit().putInt(KEY_DIM_OPACITY, clampPercent(percent)).apply();
    }

    public int getDimBrightness() {
        return clampPercent(prefs.getInt(KEY_DIM_BRIGHTNESS, DIM_BRIGHTNESS_DEFAULT));
    }

    public void setDimBrightness(int percent) {
        prefs.edit().putInt(KEY_DIM_BRIGHTNESS, clampPercent(percent)).apply();
    }

    public int getDimWarmth() {
        return clampPercent(prefs.getInt(KEY_DIM_WARMTH, DIM_WARMTH_DEFAULT));
    }

    public void setDimWarmth(int percent) {
        prefs.edit().putInt(KEY_DIM_WARMTH, clampPercent(percent)).apply();
    }

    /** 开着时手指穿过遮罩，地图照常能点。 */
    public boolean isDimPassThrough() {
        return prefs.getBoolean(KEY_DIM_PASS_THROUGH, true);
    }

    public void setDimPassThrough(boolean passThrough) {
        prefs.edit().putBoolean(KEY_DIM_PASS_THROUGH, passThrough).apply();
    }

    public void resetDimOverlay() {
        prefs.edit()
                .putInt(KEY_DIM_OPACITY, DIM_OPACITY_DEFAULT)
                .putInt(KEY_DIM_BRIGHTNESS, DIM_BRIGHTNESS_DEFAULT)
                .putInt(KEY_DIM_WARMTH, DIM_WARMTH_DEFAULT)
                .putBoolean(KEY_DIM_PASS_THROUGH, true)
                .apply();
    }

    private static int clampPercent(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 100) {
            return 100;
        }
        return value;
    }


    // ==================== Navigation ====================

    private static final String KEY_NAV_VOICE = "nav_voice";
    private static final String KEY_NAV_HUD = "nav_hud";

    /** Navigation (nav.Navigator): speak the turns in the cabin. On by default. */
    public boolean isNavVoiceEnabled() {
        return prefs.getBoolean(KEY_NAV_VOICE, true);
    }

    public void setNavVoiceEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_NAV_VOICE, on).apply();
    }

    /** Navigation: keep the next turn on the HUD while guiding. On by default. */
    public boolean isNavHudEnabled() {
        return prefs.getBoolean(KEY_NAV_HUD, true);
    }

    public void setNavHudEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_NAV_HUD, on).apply();
    }

    private static final String KEY_NAV_GOOGLE_MAP = "nav_google_map";

    /** Navigation: Google's map where Play services or microG is there (else TomTom's). On by default. */
    public boolean isNavGoogleMapEnabled() {
        return prefs.getBoolean(KEY_NAV_GOOGLE_MAP, true);
    }

    public void setNavGoogleMapEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_NAV_GOOGLE_MAP, on).apply();
    }

    private static final String KEY_NAV_GOOGLE_MAP_BROKEN = "nav_google_map_broken";

    /**
     * The Play services / microG version the Google map last failed with (0 = none): that version
     * isn't tried again; an update, or turning the setting back on, tries it again.
     */
    public long getNavGoogleMapBrokenVersion() {
        return prefs.getLong(KEY_NAV_GOOGLE_MAP_BROKEN, 0L);
    }

    public void setNavGoogleMapBrokenVersion(long version) {
        prefs.edit().putLong(KEY_NAV_GOOGLE_MAP_BROKEN, version).apply();
    }

    private static final String KEY_NAV_MAP_SCHEME = "nav_map_scheme";
    /** The map's colours follow the head unit's day / night. */
    public static final int NAV_MAP_AUTO = 0;
    public static final int NAV_MAP_LIGHT = 1;
    public static final int NAV_MAP_DARK = 2;
    /** Near-black map with glass 3D buildings and a glowing route; always the night look. */
    public static final int NAV_MAP_SPACE = 3;

    /** Navigation: light, dark or space map, or following the head unit ({@link #NAV_MAP_AUTO}, the default). */
    public int getNavMapScheme() {
        int v = prefs.getInt(KEY_NAV_MAP_SCHEME, NAV_MAP_AUTO);
        return v == NAV_MAP_LIGHT || v == NAV_MAP_DARK || v == NAV_MAP_SPACE ? v : NAV_MAP_AUTO;
    }

    public void setNavMapScheme(int scheme) {
        prefs.edit().putInt(KEY_NAV_MAP_SCHEME, scheme).apply();
    }

    private static final String KEY_NAV_ZOOM_BIAS = "nav_zoom_bias";
    private static final String KEY_HUD_ZOOM_BIAS = "hud_zoom_bias";
    /** How far the zoom buttons move the guiding map from its own speed-based zoom, in zoom levels. */
    public static final float NAV_ZOOM_BIAS_MIN = -3f;
    public static final float NAV_ZOOM_BIAS_MAX = 2f;

    /** Navigation's map (full screen and floating window): closer (+) or further (-) than its own zoom. */
    public float getNavZoomBias() {
        return clampZoomBias(prefs.getFloat(KEY_NAV_ZOOM_BIAS, 0f));
    }

    public void setNavZoomBias(float bias) {
        prefs.edit().putFloat(KEY_NAV_ZOOM_BIAS, clampZoomBias(bias)).apply();
    }

    /** The map on the HUD: closer (+) or further (-) than its own zoom. */
    public float getHudZoomBias() {
        return clampZoomBias(prefs.getFloat(KEY_HUD_ZOOM_BIAS, 0f));
    }

    public void setHudZoomBias(float bias) {
        prefs.edit().putFloat(KEY_HUD_ZOOM_BIAS, clampZoomBias(bias)).apply();
    }

    public static float clampZoomBias(float bias) {
        return Float.isNaN(bias) ? 0f : Math.max(NAV_ZOOM_BIAS_MIN, Math.min(NAV_ZOOM_BIAS_MAX, bias));
    }

    private static final String KEY_NAV_SHARE = "nav_share";

    /**
     * Navigation: a place shared from the iPhone (the Battery at arrival receiver) opens Navigation
     * with its route, and switches to it while guiding. On by default.
     */
    public boolean isNavShareEnabled() {
        return prefs.getBoolean(KEY_NAV_SHARE, true);
    }

    public void setNavShareEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_NAV_SHARE, on).apply();
    }

    private static final String KEY_NAV_HUD_PREVIEW = "nav_hud_preview";

    /** Navigation: show the HUD card over the map too (a sample when nothing is guided). On by default. */
    public boolean isNavHudPreviewEnabled() {
        return prefs.getBoolean(KEY_NAV_HUD_PREVIEW, true);
    }

    public void setNavHudPreviewEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_NAV_HUD_PREVIEW, on).apply();
    }

    private static final String KEY_NAV_HUD_PLACE = "nav_hud_place";

    /** Navigation: where the turn card sits on the HUD, "x,y,w,h" as shares of the HUD; empty = like the notice cards. */
    public String getNavHudPlace() {
        return prefs.getString(KEY_NAV_HUD_PLACE, "");
    }

    public void setNavHudPlace(String place) {
        prefs.edit().putString(KEY_NAV_HUD_PLACE, place == null ? "" : place).apply();
    }

    private static final String KEY_HUD_STATUS = "hud_status";
    private static final String KEY_HUD_STATUS_PLACE = "hud_status_place";
    private static final String KEY_HUD_STATUS_ITEM = "hud_status_item_";

    /** The always-on status card on the HUD (recording and the rest, {@link com.kooo.evcam.hud.HudStatusWindow}). */
    public boolean isHudStatusEnabled() {
        return prefs.getBoolean(KEY_HUD_STATUS, false);
    }

    public void setHudStatusEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_HUD_STATUS, on).apply();
    }

    /** Where the status card sits on the HUD, "x,y,w,h" as shares; empty = on the right. */
    public String getHudStatusPlace() {
        return prefs.getString(KEY_HUD_STATUS_PLACE, "");
    }

    public void setHudStatusPlace(String place) {
        prefs.edit().putString(KEY_HUD_STATUS_PLACE, place == null ? "" : place).apply();
    }

    /** One line of the status card on or off. */
    public boolean isHudStatusItemOn(com.kooo.evcam.hud.HudStatus.Item item) {
        return prefs.getBoolean(KEY_HUD_STATUS_ITEM + item.name().toLowerCase(java.util.Locale.US),
                com.kooo.evcam.hud.HudStatus.defaultOn(item));
    }

    public void setHudStatusItemOn(com.kooo.evcam.hud.HudStatus.Item item, boolean on) {
        prefs.edit().putBoolean(KEY_HUD_STATUS_ITEM + item.name().toLowerCase(java.util.Locale.US), on).apply();
    }

    private static final String KEY_NAV_HUD_MAP = "nav_hud_map";
    private static final String KEY_NAV_HUD_MAP_PLACE = "nav_hud_map_place";

    /** Navigation: a live map on the HUD too while guiding. On by default. */
    public boolean isNavHudMapEnabled() {
        return prefs.getBoolean(KEY_NAV_HUD_MAP, true);
    }

    public void setNavHudMapEnabled(boolean on) {
        prefs.edit().putBoolean(KEY_NAV_HUD_MAP, on).apply();
    }

    /** Navigation: where the HUD map sits, "x,y,w,h" as shares of the HUD; empty = the right part. */
    public String getNavHudMapPlace() {
        return prefs.getString(KEY_NAV_HUD_MAP_PLACE, "");
    }

    public void setNavHudMapPlace(String place) {
        prefs.edit().putString(KEY_NAV_HUD_MAP_PLACE, place == null ? "" : place).apply();
    }

    private static final String KEY_NAV_CAR_COLOR = "nav_car_color";

    /** Navigation: the car's colour on the map, 0 forest green, 1 silver, 2 black, 3 white. */
    public int getNavCarColor() {
        int v = prefs.getInt(KEY_NAV_CAR_COLOR, 0);
        return v >= 0 && v <= 3 ? v : 0;
    }

    public void setNavCarColor(int color) {
        prefs.edit().putInt(KEY_NAV_CAR_COLOR, color).apply();
    }
}
