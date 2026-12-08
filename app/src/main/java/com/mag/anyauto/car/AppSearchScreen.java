package com.mag.anyauto.car;

import android.content.ComponentName;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.ScreenManager;
import androidx.car.app.constraints.ConstraintManager;
import androidx.car.app.model.Action;
import androidx.car.app.model.CarIcon;
import androidx.car.app.model.ItemList;
import androidx.car.app.model.Row;
import androidx.car.app.model.SearchTemplate;
import androidx.car.app.model.Template;
import androidx.core.graphics.drawable.IconCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.aamaker.app.i18n.AppLanguage;
import com.aamaker.app.i18n.AppStrings;
import com.aamaker.app.i18n.AppTranslations;
import com.mag.anyauto.Apps;
import com.mag.anyauto.Mirror;
import com.mag.anyauto.Prefs;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Car App Library SearchTemplate screen for quickly finding and launching any enabled phone app
 * from the AnyAuto app grid.
 */
final class AppSearchScreen extends Screen {
    private static final int ICON_PX = 64;
    private static final int MAX_RESULTS = 20;
    private final Mirror mirror;
    private String query = "";

    AppSearchScreen(CarContext c, Mirror mirror) {
        super(c);
        this.mirror = mirror;
        getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStart(@NonNull LifecycleOwner owner) {
                mirror.hold(true);
            }

            @Override
            public void onStop(@NonNull LifecycleOwner owner) {
                mirror.hold(false);
            }
        });
    }

    private static String normalize(String text) {
        if (text == null || text.isEmpty()) return "";
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(decomposed.length());
        for (int i = 0; i < decomposed.length(); i++) {
            char ch = decomposed.charAt(i);
            if (Character.getType(ch) == Character.NON_SPACING_MARK) continue;
            if (ch == 'đ' || ch == 'Đ') sb.append('d');
            else sb.append(Character.toLowerCase(ch));
        }
        return sb.toString();
    }

    @NonNull
    @Override
    public Template onGetTemplate() {
        CarContext c = getCarContext();
        AppStrings strings = AppTranslations.INSTANCE.forLanguage(AppLanguage.Companion.loadSavedLanguage(c));
        List<Apps.App> chosen = Apps.chosen(c);
        String trimmed = query == null ? "" : query.trim();
        String normQuery = normalize(trimmed);

        List<Apps.App> matches = new ArrayList<>();
        for (Apps.App app : chosen) {
            if (normQuery.isEmpty()) {
                matches.add(app);
            } else {
                String label = app.label != null ? app.label : "";
                String pkg = app.component.getPackageName();
                if (label.toLowerCase().contains(trimmed.toLowerCase())
                        || normalize(label).contains(normQuery)
                        || pkg.toLowerCase().contains(normQuery)) {
                    matches.add(app);
                }
            }
        }

        int hostLimit = c.getCarService(ConstraintManager.class)
                .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST);
        int limit = Math.max(1, Math.min(hostLimit > 0 ? hostLimit : MAX_RESULTS, MAX_RESULTS));
        ComponentName open = mirror.currentApp();
        PackageManager pm = c.getPackageManager();

        ItemList.Builder listBuilder = new ItemList.Builder()
                .setNoItemsMessage(strings.getAaLauncherSearchNoItemsMessage());

        int count = Math.min(limit, matches.size());
        for (int i = 0; i < count; i++) {
            Apps.App a = matches.get(i);
            CarIcon icon;
            try {
                android.graphics.drawable.Drawable d = a.icon(pm);
                if (d != null) {
                    icon = new CarIcon.Builder(IconCompat.createWithBitmap(Apps.bitmap(d, ICON_PX))).build();
                } else {
                    icon = CarIcon.APP_ICON;
                }
            } catch (Throwable ignored) {
                icon = CarIcon.APP_ICON;
            }
            String title = (a.label != null && !a.label.trim().isEmpty())
                    ? a.label
                    : a.component.getPackageName();
            Row.Builder row = new Row.Builder()
                    .setTitle(title)
                    .setImage(icon, Row.IMAGE_TYPE_ICON)
                    .setOnClickListener(() -> {
                        Prefs.setLast(c, a.component);
                        mirror.open(a.component);
                        ScreenManager sm = getScreenManager();
                        sm.popToRoot();
                    });
            if (a.component.equals(open)) {
                row.addText(strings.getAaLauncherCarAppOpenLabel());
            } else {
                row.addText(a.component.getPackageName());
            }
            listBuilder.addItem(row.build());
        }

        return new SearchTemplate.Builder(new SearchTemplate.SearchCallback() {
            @Override
            public void onSearchTextChanged(@NonNull String searchText) {
                query = searchText;
                invalidate();
            }

            @Override
            public void onSearchSubmitted(@NonNull String searchText) {
                query = searchText;
                invalidate();
            }
        })
                .setHeaderAction(Action.BACK)
                .setSearchHint(strings.getAaLauncherSearchHint())
                .setInitialSearchText(query)
                .setShowKeyboardByDefault(true)
                .setItemList(listBuilder.build())
                .build();
    }
}
