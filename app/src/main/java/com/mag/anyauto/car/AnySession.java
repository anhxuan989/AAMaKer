package com.mag.anyauto.car;

import android.content.ComponentName;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.ScreenManager;
import androidx.car.app.Session;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.aamaker.app.input.PhoneRotationStateGuard;
import com.mag.anyauto.Apps;
import com.mag.anyauto.Mirror;
import com.mag.anyauto.Prefs;
import com.mag.anyauto.Shell;
import com.mag.anyauto.TargetAppConfig;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * One car session, one virtual display for its whole life. The root screen is the mirror; the
 * apps grid goes on top of it when no app was shown before (or that app is gone).
 */
public final class AnySession extends Session {
    private static final AtomicInteger ACTIVE_SESSIONS = new AtomicInteger(0);

    public static boolean isConnected() {
        return ACTIVE_SESSIONS.get() > 0;
    }

    private Mirror mirror;
    private MirrorScreen screen;

    @NonNull
    @Override
    public Screen onCreateScreen(@NonNull Intent intent) {
        CarContext c = getCarContext();
        ACTIVE_SESSIONS.incrementAndGet();
        PhoneRotationStateGuard.captureBeforeCarSession(c.getApplicationContext(), "anyauto");
        Shell.init(c);
        mirror = new Mirror(c, () -> {
            if (screen != null) screen.invalidate();
        }, true);
        screen = new MirrorScreen(c, mirror);
        getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner owner) {
                int remaining = ACTIVE_SESSIONS.updateAndGet(v -> Math.max(0, v - 1));
                mirror.release();
                if (remaining == 0) {
                    PhoneRotationStateGuard.restoreAfterCarSession(c.getApplicationContext(), "anyauto");
                }
            }
        });
        TargetAppConfig.Info dedicated = TargetAppConfig.get(c);
        if (dedicated != null && dedicated.component != null) {
            mirror.open(dedicated.component);
            return screen;
        }
        ComponentName last = Prefs.last(c);
        if (last != null && Apps.find(c, last) != null) {
            mirror.open(last);
            return screen;
        }
        c.getCarService(ScreenManager.class).push(screen);
        return new AppsScreen(c, mirror);
    }
}
