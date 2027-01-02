package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.File;
import java.text.Collator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Remote-friendly settings owned by the launcher; system settings stay one row away. */
public final class LauncherSettingsActivity extends Activity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    static final String EXTRA_REORDER = "com.gathin.tvhome.extra.REORDER_FROM_SETTINGS";
    /** Opened for one list only ({@link #PICK_WALLPAPER}, {@link #PICK_HOLIDAY}): back to Home once it closes. */
    static final String EXTRA_PICK = "com.gathin.tvhome.extra.PICK";
    static final String PICK_WALLPAPER = "wallpaper", PICK_HOLIDAY = "holiday";
    /** A list opened with {@link #EXTRA_PICK} closed without a choice; the result carries that extra back. */
    static final int RESULT_BACK = RESULT_FIRST_USER;
    private boolean pickOnly;
    /** A choice was saved while this screen was open. */
    private boolean choiceMade;
    private boolean browsing;
    private SharedPreferences choices;
    private final TextView[] columnChoices = new TextView[4];
    private static final String[] CLOCK_FORMATS = {"system", "12", "24"};
    private final TextView[] clockChoices = new TextView[CLOCK_FORMATS.length];
    /** "" is the TV's own language. */
    private static final String[] LANGUAGES = {"", "vi"};
    private final TextView[] languageChoices = new TextView[LANGUAGES.length];
    private TextView hiddenAppsChoice;
    private TextView wallpaperChoice;
    private TextView holidayChoice;
    private boolean wallpaperFromStorage;
    private boolean holidayThemes;
    private TextView animationsChoice;
    private TextView followThemeChoice;
    private TextView openOnStartChoice;
    private int columns;
    private String clockFormat;
    private boolean animations;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_launcher_settings);
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        Config config = Config.load(this);
        View reorderChoice = findViewById(R.id.reorderChoice);
        reorderChoice.setVisibility(config.launcherSettingsButton ? View.VISIBLE : View.GONE);
        reorderChoice.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_REORDER, true));
            finish();
        });
        columns = config.columns;
        clockFormat = config.clockFormat;
        animations = config.animations;

        int[] ids = {R.id.columns4, R.id.columns5, R.id.columns6, R.id.columns7};
        for (int i = 0; i < ids.length; i++) {
            final int value = i + 4;
            columnChoices[i] = findViewById(ids[i]);
            columnChoices[i].setOnClickListener(v -> {
                if (columns == value) return;
                columns = value;
                choices.edit().putInt("columns", value).apply();
                changed();
                refresh();
            });
        }
        int[] clockIds = {R.id.clockSystem, R.id.clock12, R.id.clock24};
        for (int i = 0; i < clockIds.length; i++) {
            final String value = CLOCK_FORMATS[i];
            clockChoices[i] = findViewById(clockIds[i]);
            clockChoices[i].setOnClickListener(v -> {
                if (value.equals(clockFormat)) return;
                clockFormat = value;
                choices.edit().putString(Config.CLOCK_FORMAT_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] languageIds = {R.id.languageSystem, R.id.languageVietnamese};
        for (int i = 0; i < languageIds.length; i++) {
            final String value = LANGUAGES[i];
            languageChoices[i] = findViewById(languageIds[i]);
            languageChoices[i].setSelected(value.equals(config.locale));
            languageChoices[i].setOnClickListener(v -> {
                if (v.isSelected()) return;
                choices.edit().putString(Config.LANGUAGE_KEY, value).apply();
                changed();
                recreate();   // attachBaseContext takes the new language
            });
        }
        hiddenAppsChoice = findViewById(R.id.hiddenAppsChoice);
        hiddenAppsChoice.setOnClickListener(v -> showHiddenAppsPicker());
        // Mirror text alignment without globally opting the launcher into RTL. Numeric rows
        // still need explicit ordering in Android's no-supportsRtl compatibility mode.
        if (getResources().getBoolean(R.bool.rtl_menu_bar))
            findViewById(android.R.id.content).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (getResources().getBoolean(R.bool.rtl_app_grid)) {
            reverseRow(columnChoices);
            reverseRow(clockChoices);
            reverseRow(languageChoices);
        }
        wallpaperChoice = findViewById(R.id.wallpaperChoice);
        wallpaperChoice.setOnClickListener(v -> showWallpaperPicker());
        wallpaperFromStorage = config.wallpaperFromStorage;
        holidayThemes = config.holidayThemes;
        holidayChoice = findViewById(R.id.holidayChoice);
        if (holidayThemes) {
            holidayChoice.setVisibility(View.VISIBLE);
            holidayChoice.setOnClickListener(v -> showHolidayPicker());
        }
        animationsChoice = findViewById(R.id.animationsChoice);
        animationsChoice.setOnClickListener(v -> {
            animations = !animations;
            choices.edit().putBoolean("animations", animations).apply();
            changed();
            refresh();
        });
        openOnStartChoice = findViewById(R.id.openOnStartChoice);
        if (config.openOnStartChoice) {
            openOnStartChoice.setVisibility(View.VISIBLE);
            openOnStartChoice.setOnClickListener(v -> showOpenOnStartPicker());
        }
        followThemeChoice = findViewById(R.id.followThemeChoice);
        followThemeChoice.setOnClickListener(v -> {
            if (!hasOnTvChoices()) return;
            choices.edit().remove("columns").remove("animations").remove(Config.WALLPAPER_CHOICE_KEY)
                    .remove(Config.CLOCK_FORMAT_KEY).remove(OpenOnStart.KEY)
                    .remove(Config.HOLIDAY_CHOICE_KEY).commit();
            Config.myWallpaper(this).delete();
            Config current = Config.load(this);
            columns = current.columns;
            clockFormat = current.clockFormat;
            animations = current.animations;
            changed();
            refresh();
        });
        findViewById(R.id.defaultHomeChoice).setOnClickListener(v ->
                open(new Intent(this, HomeSettingsActivity.class)));
        refresh();
        if (config.launcherSettingsButton) reorderChoice.requestFocus();
        else columnChoices[Math.max(0, Math.min(columns - 4, 3))].requestFocus();
        String pick = getIntent().getStringExtra(EXTRA_PICK);
        pickOnly = PICK_WALLPAPER.equals(pick) || PICK_HOLIDAY.equals(pick) && holidayThemes;
        if (!pickOnly) return;
        findViewById(android.R.id.content).setVisibility(View.INVISIBLE);
        // A rebuilt activity still waiting for the browser gets its answer in onActivityResult.
        browsing = state != null && state.getBoolean("browsing");
        if (browsing) return;
        if (PICK_WALLPAPER.equals(pick)) showWallpaperPicker();
        else showHolidayPicker();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("browsing", browsing);
    }

    /** A list closed, by a choice or by Back (or Cancel). */
    private void pickerClosed() {
        if (!pickOnly || browsing || isChangingConfigurations()) return;
        // Not when already finishing: then Home's button is clearing this screen, and Home must stay as it is.
        if (!choiceMade && !isFinishing()) {
            setResult(RESULT_BACK, new Intent().putExtra(EXTRA_PICK, getIntent().getStringExtra(EXTRA_PICK)));
        }
        finish();
    }

    private void reverseRow(TextView[] views) {
        LinearLayout row = (LinearLayout) views[0].getParent();
        row.removeAllViews();
        for (int i = views.length - 1; i >= 0; i--) row.addView(views[i]);
    }

    private void showWallpaperPicker() {
        File dir = Config.dir(this);
        List<File> images = new java.util.ArrayList<>(WallpaperRotation.images(
                dir == null ? null : new File(dir, "wallpapers")));
        // A theme with a single wallpaper.jpg offers that picture too (Config maps the choice back to it).
        File single = dir == null ? null : new File(dir, Config.WALLPAPER_NAME);
        if (single != null && single.isFile()) images.add(0, single);
        if (holidayThemes) images.removeIf(f -> HolidayTheme.isPicture(f.getName()));
        // After the theme's pictures: none, then (wallpaper_from_storage) the owner's own picture and the browser.
        boolean mine = wallpaperFromStorage && Config.myWallpaper(this).isFile();
        int mineRow = mine ? images.size() + 1 : -1;
        int browseRow = wallpaperFromStorage ? images.size() + (mine ? 2 : 1) : -1;
        String[] labels = new String[images.size() + 1 + (mine ? 1 : 0) + (wallpaperFromStorage ? 1 : 0)];
        for (int i = 0; i < images.size(); i++) labels[i] = images.get(i).getName();
        labels[images.size()] = getString(R.string.wallpaper_none);
        if (mine) labels[mineRow] = getString(R.string.wallpaper_mine);
        if (wallpaperFromStorage) labels[browseRow] = getString(R.string.wallpaper_browse);
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        int checked = "none".equals(current) ? images.size()
                : mine && Config.WALLPAPER_MINE.equals(current) ? mineRow : indexOf(images, current);
        new AlertDialog.Builder(this)
                .setTitle(R.string.wallpaper_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    if (which != browseRow) dialog.dismiss();
                    if (which == browseRow) {
                        browsing = true;
                        startActivityForResult(new Intent(this, WallpaperBrowserActivity.class), BROWSE_REQUEST);
                        dialog.dismiss();
                        return;
                    }
                    if (which == mineRow) {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, Config.WALLPAPER_MINE).apply();
                    } else if (which == images.size()) {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, "none").apply();
                    } else {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY,
                                images.get(which).getName()).apply();
                    }
                    changed();
                    Toast.makeText(this, R.string.wallpaper_applied, Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .setNeutralButton(R.string.wallpaper_theme_default, (dialog, which) -> {
                    choices.edit().remove(Config.WALLPAPER_CHOICE_KEY).apply();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .setOnDismissListener(d -> pickerClosed())
                .show();
    }

    private static final int BROWSE_REQUEST = 1;

    /** The browser copied a picture into the launcher's files: use it. */
    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != BROWSE_REQUEST) return;
        browsing = false;
        if (result != RESULT_OK) {
            pickerClosed();
            return;
        }
        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, Config.WALLPAPER_MINE).apply();
        changed();
        Toast.makeText(this, R.string.wallpaper_applied, Toast.LENGTH_SHORT).show();
        refresh();
        pickerClosed();
    }

    /** Automatic (with today's theme), off, then every holiday and season. */
    private void showHolidayPicker() {
        String[] names = getResources().getStringArray(R.array.holiday_names);
        String[] labels = new String[names.length + 2];
        labels[0] = getString(R.string.holiday_auto, holidayName(HolidayTheme.on(LocalDate.now())));
        labels[1] = getString(R.string.off);
        System.arraycopy(names, 0, labels, 2, names.length);
        String current = choices.getString(Config.HOLIDAY_CHOICE_KEY, null);
        int checked = HolidayTheme.CHOICE_OFF.equals(current) ? 1
                : HolidayTheme.ALL.contains(current) ? HolidayTheme.ALL.indexOf(current) + 2 : 0;
        new AlertDialog.Builder(this)
                .setTitle(R.string.holiday_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    SharedPreferences.Editor editor = choices.edit();
                    if (which == 0) editor.remove(Config.HOLIDAY_CHOICE_KEY);
                    else editor.putString(Config.HOLIDAY_CHOICE_KEY,
                            which == 1 ? HolidayTheme.CHOICE_OFF : HolidayTheme.ALL.get(which - 2));
                    editor.apply();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .setOnDismissListener(d -> pickerClosed())
                .show();
    }

    private String holidayName(String theme) {
        return getResources().getStringArray(R.array.holiday_names)[HolidayTheme.ALL.indexOf(theme)];
    }

    /** Off, then every app with a TV entry point by name. Saved at once; it is read on the next boot. */
    private void showOpenOnStartPicker() {
        PackageManager pm = getPackageManager();
        List<String[]> apps = new ArrayList<>();
        Intent tv = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(tv, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean seen = false;
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String[] labels = new String[apps.size() + 1];
        labels[0] = getString(R.string.off);
        String current = choices.getString(OpenOnStart.KEY, "");
        int checked = 0;
        for (int i = 0; i < apps.size(); i++) {
            labels[i + 1] = apps.get(i)[0];
            if (apps.get(i)[1].equals(current)) checked = i + 1;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.open_on_start_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 0) choices.edit().remove(OpenOnStart.KEY).apply();
                    else {
                        OpenOnStart.skipThisBoot(this);
                        choices.edit().putString(OpenOnStart.KEY, apps.get(which - 1)[1]).apply();
                    }
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /**
     * Every app Home has or had a tile for, ticked when hidden. Back or OK closes the list; each tick is saved at
     * once. Apps the config hides (hidden_apps) stay out: they are no choice of the owner's.
     */
    private void showHiddenAppsPicker() {
        Config config = Config.load(this);
        PackageManager pm = getPackageManager();
        Set<String> removed = LibraryApps.loadRemoved(this);
        Set<String> added = new HashSet<>(LibraryApps.load(this));
        added.addAll(config.libraryApps);
        Set<String> seen = new HashSet<>();
        List<String[]> apps = new ArrayList<>();
        List<ResolveInfo> found = new ArrayList<>(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        ResolveInfo store = pm.resolveActivity(
                new Intent(AppAdapter.AMAZON_STORE_ACTION).setPackage(AppAdapter.AMAZON_STORE), 0);
        if (store != null) found.add(store);
        int tvEntries = found.size();
        found.addAll(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        for (int i = 0; i < found.size(); i++) {
            ResolveInfo r = found.get(i);
            if (r.activityInfo == null || !r.activityInfo.exported) continue;
            String pkg = r.activityInfo.packageName;
            boolean listed = removed.contains(pkg)
                    || LibraryApps.visible(i < tvEntries, config.hiddenApps.contains(pkg), added.contains(pkg));
            if (pkg.equals(getPackageName()) || !listed || !seen.add(pkg)) continue;
            String label = config.appLabels.get(pkg);
            apps.add(new String[]{Cards.cleanLabel(label != null ? label : String.valueOf(r.loadLabel(pm)), pkg), pkg});
        }
        Collator collator = Collator.getInstance();
        Collections.sort(apps, (a, b) -> collator.compare(a[0], b[0]));
        String[] labels = new String[apps.size()];
        boolean[] hidden = new boolean[apps.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = apps.get(i)[0];
            hidden[i] = removed.contains(apps.get(i)[1]);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.hidden_apps_title)
                .setMultiChoiceItems(labels, hidden, (dialog, which, hide) -> {
                    if (LibraryApps.save(this, apps.get(which)[1], !hide)) {
                        changed();
                        return;
                    }
                    hidden[which] = !hide;
                    ((AlertDialog) dialog).getListView().setItemChecked(which, !hide);
                    Toast.makeText(this, R.string.hidden_apps_failed, Toast.LENGTH_LONG).show();
                })
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /** The picked app's name, its package when it is gone, or Off. */
    private String openOnStartLabel() {
        String pkg = choices.getString(OpenOnStart.KEY, "");
        if (pkg.isEmpty()) return getString(R.string.off);
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    private static int indexOf(List<File> images, String name) {
        if (name == null) return -1;
        for (int i = 0; i < images.size(); i++) {
            if (images.get(i).getName().equals(name)) return i;
        }
        return -1;
    }

    /**
     * A choice was saved. Home rebuilds when it next resumes because the change count moved, whether these
     * settings are left with Back or with the remote's Home button (which cancels the activity result).
     */
    private void changed() {
        choiceMade = true;
        setResult(RESULT_OK);
        choices.edit().putLong(Config.SETTINGS_REVISION_KEY,
                choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    private void refresh() {
        for (int i = 0; i < columnChoices.length; i++) {
            columnChoices[i].setSelected(columns == i + 4);
        }
        for (int i = 0; i < clockChoices.length; i++) {
            clockChoices[i].setSelected(CLOCK_FORMATS[i].equals(clockFormat));
        }
        animationsChoice.setText(getString(R.string.animations_state,
                getString(animations ? R.string.on : R.string.off)));
        String wallpaperCurrent = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        wallpaperChoice.setText(getString(R.string.wallpaper_state,
                "none".equals(wallpaperCurrent) ? getString(R.string.wallpaper_none)
                        : Config.WALLPAPER_MINE.equals(wallpaperCurrent) ? getString(R.string.wallpaper_mine)
                        : wallpaperCurrent != null ? wallpaperCurrent
                        : getString(R.string.wallpaper_theme_default)));
        String holiday = choices.getString(Config.HOLIDAY_CHOICE_KEY, null);
        holidayChoice.setText(getString(R.string.holiday_state,
                HolidayTheme.CHOICE_OFF.equals(holiday) ? getString(R.string.off)
                        : HolidayTheme.ALL.contains(holiday) ? holidayName(holiday)
                        : getString(R.string.holiday_auto, holidayName(HolidayTheme.on(LocalDate.now())))));
        openOnStartChoice.setText(getString(R.string.open_on_start_state, openOnStartLabel()));
        followThemeChoice.setSelected(!hasOnTvChoices());
    }

    private boolean hasOnTvChoices() {
        return choices.contains("columns") || choices.contains("animations")
                || choices.contains(Config.WALLPAPER_CHOICE_KEY)
                || choices.contains(Config.CLOCK_FORMAT_KEY) || choices.contains(OpenOnStart.KEY)
                || choices.contains(Config.HOLIDAY_CHOICE_KEY);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }
}
