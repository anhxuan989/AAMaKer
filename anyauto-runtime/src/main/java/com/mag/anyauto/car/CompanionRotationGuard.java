package com.mag.anyauto.car;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;

import java.io.OutputStreamWriter;
import java.lang.reflect.Method;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;

/**
 * Captures the phone's auto-rotate (`ACCELEROMETER_ROTATION`) and locked orientation (`USER_ROTATION`)
 * before a Companion AnyAuto session starts, and restores them on disconnect via direct WRITE_SETTINGS,
 * Shizuku, or AAMaKer's central DualDisplayProvider bridge.
 */
public final class CompanionRotationGuard {
    private static final String PREFS_NAME = "anyauto_rotation_guard";
    private static final String KEY_AUTO_ROTATE = "saved_accelerometer_rotation";
    private static final String KEY_USER_ROTATION = "saved_user_rotation";
    private static final Uri BRIDGE_URI = Uri.parse("content://com.aamaker.app.dualbridge");

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService BG = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "AnyAuto-RotationRestore");
        t.setDaemon(true);
        return t;
    });

    private static final Object LOCK = new Object();
    private static int activeSessions = 0;
    private static long lastStartedAtMs = 0L;
    private static BroadcastReceiver disconnectReceiver;
    private static Runnable pendingVerify;

    private CompanionRotationGuard() {
    }

    public static void captureBeforeCarSession(Context context) {
        final Context appCtx = context.getApplicationContext();
        synchronized (LOCK) {
            if (pendingVerify != null) {
                MAIN.removeCallbacks(pendingVerify);
                pendingVerify = null;
            }
            activeSessions++;
            lastStartedAtMs = SystemClock.uptimeMillis();
            registerDisconnectReceiverLocked(appCtx);
        }
        try {
            SharedPreferences sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (sp.contains(KEY_AUTO_ROTATE)) return;
            ContentResolver cr = appCtx.getContentResolver();
            int autoRotate = Math.max(0, Math.min(1,
                    Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)));
            int userRotation = Math.max(0, Math.min(3,
                    Settings.System.getInt(cr, Settings.System.USER_ROTATION, 0)));
            sp.edit()
                    .putInt(KEY_AUTO_ROTATE, autoRotate)
                    .putInt(KEY_USER_ROTATION, userRotation)
                    .commit();
        } catch (Throwable ignored) {
        }
    }

    public static void restoreAfterCarSession(Context context, boolean forceClearSessions) {
        final Context appCtx = context.getApplicationContext();
        final int autoRotate;
        final int userRotation;
        synchronized (LOCK) {
            if (forceClearSessions) {
                activeSessions = 0;
            } else {
                activeSessions = Math.max(0, activeSessions - 1);
            }
            if (activeSessions > 0) return;
            unregisterDisconnectReceiverLocked(appCtx);
            SharedPreferences sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (!sp.contains(KEY_AUTO_ROTATE)) return;
            autoRotate = sp.getInt(KEY_AUTO_ROTATE, -1);
            userRotation = sp.getInt(KEY_USER_ROTATION, -1);
            sp.edit().remove(KEY_AUTO_ROTATE).remove(KEY_USER_ROTATION).commit();
        }

        if (autoRotate < 0 || autoRotate > 1) return;
        applyRestoreOnce(appCtx, autoRotate, userRotation);

        synchronized (LOCK) {
            if (pendingVerify != null) MAIN.removeCallbacks(pendingVerify);
            pendingVerify = () -> {
                synchronized (LOCK) {
                    pendingVerify = null;
                    if (activeSessions > 0) return;
                }
                if (isMismatched(appCtx, autoRotate, userRotation)) {
                    applyRestoreOnce(appCtx, autoRotate, userRotation);
                }
            };
            MAIN.postDelayed(pendingVerify, 900L);
        }
    }

    private static boolean isMismatched(Context appCtx, int autoRotate, int userRotation) {
        try {
            ContentResolver cr = appCtx.getContentResolver();
            int curAuto = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, -1);
            if (curAuto != autoRotate) return true;
            if (autoRotate == 0 && userRotation >= 0 && userRotation <= 3) {
                int curUser = Settings.System.getInt(cr, Settings.System.USER_ROTATION, -1);
                if (curUser != userRotation) return true;
            }
            return false;
        } catch (Throwable t) {
            return true;
        }
    }

    private static void applyRestoreOnce(Context appCtx, int autoRotate, int userRotation) {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(appCtx)) {
                ContentResolver cr = appCtx.getContentResolver();
                Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, autoRotate);
                if (autoRotate == 0 && userRotation >= 0 && userRotation <= 3) {
                    Settings.System.putInt(cr, Settings.System.USER_ROTATION, userRotation);
                }
            }
        } catch (Throwable ignored) {
        }

        BG.execute(() -> {
            if (runViaShizuku(autoRotate, userRotation)) return;
            invokeCentralBridge(appCtx, autoRotate, userRotation);
        });
    }

    private static boolean runViaShizuku(int autoRotate, int userRotation) {
        try {
            if (!Shizuku.pingBinder()) return false;
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return false;
            Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            String cmd;
            if (autoRotate == 0) {
                int rot = (userRotation >= 0 && userRotation <= 3) ? userRotation : 0;
                cmd = "settings put system accelerometer_rotation 0 >/dev/null 2>&1; "
                        + "settings put system user_rotation " + rot + " >/dev/null 2>&1; "
                        + "wm user-rotation -d 0 lock " + rot + " >/dev/null 2>&1 || wm user-rotation lock " + rot + " >/dev/null 2>&1\nexit\n";
            } else {
                cmd = "settings put system accelerometer_rotation 1 >/dev/null 2>&1; "
                        + "wm user-rotation -d 0 free >/dev/null 2>&1 || wm user-rotation free >/dev/null 2>&1\nexit\n";
            }
            Process p = (Process) m.invoke(null, new String[]{"sh"}, null, null);
            try (OutputStreamWriter w = new OutputStreamWriter(p.getOutputStream())) {
                w.write(cmd);
                w.flush();
            }
            p.waitFor();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void invokeCentralBridge(Context appCtx, int autoRotate, int userRotation) {
        try {
            Bundle extras = new Bundle();
            extras.putInt("restore_auto_rotate", autoRotate);
            extras.putInt("restore_user_rotation", userRotation);
            String token = readBridgeToken(appCtx);
            if (token != null && !token.isEmpty()) {
                extras.putString("bridge_token", token);
            }
            PendingIntent pi = PendingIntent.getBroadcast(
                    appCtx,
                    0,
                    new Intent("com.aamaker.identity." + appCtx.getPackageName()).setPackage(appCtx.getPackageName()),
                    PendingIntent.FLAG_IMMUTABLE
            );
            extras.putParcelable("caller_identity", pi);
            appCtx.getContentResolver().call(BRIDGE_URI, "restore_phone_rotation", null, extras);
        } catch (Throwable ignored) {
        }
    }

    private static String readBridgeToken(Context appCtx) {
        try {
            ApplicationInfo ai = appCtx.getPackageManager()
                    .getApplicationInfo(appCtx.getPackageName(), PackageManager.GET_META_DATA);
            if (ai.metaData != null) {
                return ai.metaData.getString("com.aamaker.BRIDGE_TOKEN");
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void registerDisconnectReceiverLocked(Context appCtx) {
        if (disconnectReceiver != null) return;
        try {
            BroadcastReceiver r = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (isInitialStickyBroadcast() || intent == null) return;
                    if (SystemClock.uptimeMillis() - lastStartedAtMs < 1500L) return;
                    String action = intent.getAction();
                    if (action == null) return;
                    switch (action) {
                        case "androidx.car.app.connection.action.CAR_CONNECTION_UPDATED": {
                            int st = intent.getIntExtra("CarConnectionState", -1);
                            if (st < 0) st = intent.getIntExtra("connection_type", -1);
                            if (st == 0) {
                                MAIN.postDelayed(() -> restoreAfterCarSession(appCtx, true), 250L);
                            }
                            break;
                        }
                        case "android.app.action.EXIT_CAR_MODE":
                        case "com.google.android.gms.car.PROJECTION_ENDED":
                            MAIN.postDelayed(() -> restoreAfterCarSession(appCtx, true), 250L);
                            break;
                        case Intent.ACTION_POWER_DISCONNECTED:
                            MAIN.postDelayed(() -> restoreAfterCarSession(appCtx, true), 1200L);
                            break;
                        case "android.hardware.usb.action.USB_STATE":
                            if (!intent.getBooleanExtra("connected", true)) {
                                MAIN.postDelayed(() -> restoreAfterCarSession(appCtx, true), 1000L);
                            }
                            break;
                    }
                }
            };
            IntentFilter filter = new IntentFilter();
            filter.addAction("androidx.car.app.connection.action.CAR_CONNECTION_UPDATED");
            filter.addAction("android.app.action.EXIT_CAR_MODE");
            filter.addAction("com.google.android.gms.car.PROJECTION_ENDED");
            filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
            filter.addAction("android.hardware.usb.action.USB_STATE");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appCtx.registerReceiver(r, filter, Context.RECEIVER_EXPORTED);
            } else {
                appCtx.registerReceiver(r, filter);
            }
            disconnectReceiver = r;
        } catch (Throwable ignored) {
        }
    }

    private static void unregisterDisconnectReceiverLocked(Context appCtx) {
        BroadcastReceiver r = disconnectReceiver;
        if (r == null) return;
        disconnectReceiver = null;
        try {
            appCtx.unregisterReceiver(r);
        } catch (Throwable ignored) {
        }
    }
}
