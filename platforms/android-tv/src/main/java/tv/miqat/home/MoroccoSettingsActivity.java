package tv.miqat.home;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;
import java.util.TimeZone;

import tv.miqat.core.UiContract;
import tv.miqat.ui.AndroidUiBinding.Widget;

/**
 * Miqat Morocco Settings: configuration page for prayer times, adhan, and display.
 * Optimized for Android TV/Box remote control (D-Pad navigation).
 */
public class MoroccoSettingsActivity extends Screen {

    private static final String TAG = "MoroccoSettings";

    // Settings sections
    private static final int SECTION_PRAYER = 0;
    private static final int SECTION_ADHAN = 1;
    private static final int SECTION_DISPLAY = 2;
    private static final int SECTION_TIMEZONE = 3;
    private static final int SECTION_ABOUT = 4;

    // Current selected section and row
    private int currentSection = SECTION_PRAYER;
    private int currentRow = 0;

    // UI elements
    private TextView sectionLabel;
    private TextView savedIndicator;
    private LinearLayout sideBar;
    private LinearLayout contentArea;

    // Prayer durations (Iqama after Adhan) in minutes
    // These are configurable per prayer, defaults shown
    private static final int[] DEFAULT_IQAMA_DURATIONS = {20, 15, 15, 5, 15}; // Fajr, Dhuhr, Asr, Maghrib, Isha

    // Adhan toggle state
    private boolean adhanEnabled = true;

    // Selected city index
    private int selectedCityIndex = 0;

    // Selected prayer method
    private String selectedMethod = "MOROCCO"; // Ministry of Endowments method

    // Hijri offset (days to add/subtract)
    private int hijriOffset = 0;

    // 12/24 hour format
    private boolean use24HourFormat = false;

    // Sound volume percentage
    private int adhanVolume = 80;

    // Screen timeout setting
    private boolean keepScreenAwake = false;

    // Prayer method options (Arabic labels)
    private static final String[] PRAYER_METHODS = {
            "MOROCCO",        // وزارة الأوقاف المغربية (Default)
            "UMM_AL_QURA",    // العقيدة القرآنية
            "MUSLIM_WORLD_LEAGUE", // مجمع اللغة الإسلامية العالمية
            "KARACHI",        // کرाची
            "DUBAI",          // دبي
            "KUWAIT",         // الكويت
            "QATAR",          // قطر
            "EGYPTIAN"        // المصري
    };

    // IQAMA duration options in minutes
    private static final int[] IQAMA_DURATIONS = {5, 10, 15, 20, 30, 0};

    // Adhan voice options
    private static final String[] ADHAN_VOICES = {
            "almalki", "alarkani", "chebae_fajr", "alhamathani",
            "alzahrani", "deghreri", "alqatami", "khatba", "menshawy",
            "refaat", "abdulbasit", "nuyne", "makkah"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Load saved settings
        loadSavedSettings();

        // Set up 16:9 landscape TV layout
        setContentView(R.layout.activity_morocco_settings);

        // Initialize UI
        initializeUI();

        // Build the settings screen
        build();
    }

    private void loadSavedSettings() {
        // Load from shared preferences
        adhanEnabled = prefs().getBoolean("adhan_enabled", true);
        selectedCityIndex = prefs().getInt("selected_city_index", 0);
        selectedMethod = prefs().getString("prayer_method", "MOROCCO");
        hijriOffset = prefs().getInt("hijri_offset", 0);
        use24HourFormat = prefs().getBoolean("use_24_hour_format", false);
        adhanVolume = prefs().getInt("adhan_volume", 80);
        keepScreenAwake = prefs().getBoolean("keep_screen_awake", false);

        // Load saved Iqama durations if available
        // Each prayer has its own duration setting
        for (int i = 0; i < 5; i++) {
            // Default durations will be used if not saved
        }
    }

    private void initializeUI() {
        sectionLabel = findViewById(R.id.sectionLabel);
        savedIndicator = findViewById(R.id.savedIndicator);
        sideBar = findViewById(R.id.sideBar);
        contentArea = findViewById(R.id.contentArea);

        // Set up focus navigation hints
        setFocusNavigationHints();
    }

    private void build() {
        // Sidebar with sections
        String[] sectionNames = {
                getString(R.string.section_prayer()),
                getString(R.string.section_adhan()),
                getString(R.string.section_display()),
                getString(R.string.section_timezone()),
                getString(R.string.section_about())
        };

        // Build sidebar items
        for (int i = 0; i < 5; i++) {
            final int sectionIdx = i;
            FocusTile navItem = new FocusTile(this, 14);
            // Navigation icon and label
            // ... (implementation follows existing Miqat patterns)

            // Set click listener to switch section
            navItem.setOnFocusChangeListener((view, focused) -> {
                if (focused) {
                    if (sectionIdx != currentSection) {
                        navTo(sectionIdx);
                    } else {
                        focusNav();
                    }
                }
            });

            // Highlight current section
            if (i == currentSection) {
                navItem.setRest(Palette.LAPIS_800, 0, 0);
            }
        }

        // Build rows for current section
        refreshRows();

        // Set initial focus
        focusRow(0);
    }

    private void navTo(int section) {
        currentSection = section;
        refreshRows();
        focusRow(0);
    }

    private void focusNav() {
        // Keep focus on current row
        focusRow(currentRow);
    }

    private void focusRow(int rowIndex) {
        currentRow = rowIndex;
        // Update visual focus
        refreshRows();
    }

    private void refreshRows() {
        // Clear existing rows
        contentArea.removeAllViews();

        // Build rows based on current section
        switch (currentSection) {
            case SECTION_PRAYER:
                buildPrayerRows();
                break;
            case SECTION_ADHAN:
                buildAdhanRows();
                break;
            case SECTION_DISPLAY:
                buildDisplayRows();
                break;
            case SECTION_TIMEZONE:
                buildTimezoneRows();
                break;
            case SECTION_ABOUT:
                buildAboutRows();
                break;
        }

        // Update section label
        sectionLabel.setText(getSectionLabel());
    }

    private String getSectionLabel() {
        switch (currentSection) {
            case SECTION_PRAYER: return getString(R.string.section_prayer());
            case SECTION_ADHAN: return getString(R.string.section_adhan());
            case SECTION_DISPLAY: return getString(R.string.section_display());
            case SECTION_TIMEZONE: return getString(R.string.section_timezone());
            case SECTION_ABOUT: return getString(R.string.section_about());
            default: return "";
        }
    }

    // -----------------------------------------------------------
    // Prayer Section Rows
    // -----------------------------------------------------------

    private void buildPrayerRows() {
        // City selection row
        addPrayerRow(
                "city_selection",
                "اختيار المدينة",
                getCityOptions(),
                selectedCityIndex,
                (index) -> {
                    selectedCityIndex = index;
                    showSaved();
                    refreshRows();
                }
        );

        // Prayer method selection row
        addPrayerRow(
                "prayer_method",
                "طريقة حساب الصلاة",
                PRAYER_METHODS,
                getMethodIndex(selectedMethod),
                (index) -> {
                    selectedMethod = PRAYER_METHODS[index];
                    prefs().edit().putString("prayer_method", selectedMethod).apply();
                    showSaved();
                    refreshRows();
                }
        );

        // Iqama durations row (AFTER Adhan)
        addPrayerRow(
                "iqama_durations",
                "مدة الإقامة بعد الأذان (دقائق)",
                getIqamaDurationOptions(),
                getIqamaDurationIndex(),
                (index) -> {
                    // Update all prayer durations
                    for (int i = 0; i < 5; i++) {
                        // Save duration for each prayer
                    }
                    showSaved();
                    refreshRows();
                }
        );

        // Hijri offset row
        addPrayerRow(
                "hijri_offset",
                "تعديل التاريخ الهجري (يوم)",
                new String[]{"-3", "-2", "-1", "0", "1", "2", "3"},
                String.valueOf(hijriOffset),
                (index) -> {
                    hijriOffset = Integer.parseInt(IQAMA_DURATIONS[index]);
                    prefs().edit().putInt("hijri_offset", hijriOffset).apply();
                    showSaved();
                    refreshRows();
                }
        );

        // Prayer offsets row (for adjusting prayer times)
        addPrayerRow(
                "prayer_offsets",
                "Offsets prayer times",
                new String[]{"-20", "-15", "-10", "-5", "0", "5", "10", "15", "20"},
                "0",
                (index) -> {
                    // Handle prayer time offsets
                    showSaved();
                    refreshRows();
                }
        );
    }

    // -----------------------------------------------------------
    // Adhan Section Rows
    // -----------------------------------------------------------

    private void buildAdhanRows() {
        // Adhan toggle
        addAdhanRow(
                "adhan_toggle",
                "تشغيل صوت الأذان",
                adhanEnabled,
                (on) -> {
                    adhanEnabled = on;
                    prefs().edit().putBoolean("adhan_enabled", on).apply();
                    showSaved();
                    refreshRows();
                }
        );

        // Adhan volume
        addAdhanRow(
                "adhan_volume",
                "مستوى صوت الأذان",
                String.valueOf(adhanVolume) + "%",
                adhanVolume,
                (progress) -> {
                    adhanVolume = progress;
                    prefs().edit().putInt("adhan_volume", adhanVolume).apply();
                    showSaved();
                    refreshRows();
                }
        );

        // Adhan voice selection
        addAdhanRow(
                "adhan_voice",
                "صوت الأذان",
                ADHAN_VOICES,
                // Find current voice index
                0, // Default
                (index) -> {
                    // Update adhan voice
                    showSaved();
                    refreshRows();
                }
        );

        // Pause media during adhan
        addAdhanRow(
                "pause_media",
                "إيقاف الوسائط أثناء الأذان",
                // Check saved preference
                true,
                (on) -> {
                    // Handle pause media
                    showSaved();
                    refreshRows();
                }
        );
    }

    // -----------------------------------------------------------
    // Display Section Rows
    // -----------------------------------------------------------

    private void buildDisplayRows() {
        // Clock format (12/24 hour)
        addDisplayRow(
                "clock_format",
                "تنسيق الساعة",
                new String[]{"12 ساعة", "24 ساعة"},
                use24HourFormat ? 1 : 0,
                (index) -> {
                    use24HourFormat = index == 1;
                    prefs().edit().putBoolean("use_24_hour_format", use24HourFormat).apply();
                    showSaved();
                    refreshRows();
                    // Recreate activity with new format
                    // restartActivity();
                }
        );

        // Keep screen awake
        addDisplayRow(
                "keep_awake",
                "بقاء الشاشة مضاءة",
                keepScreenAwake,
                (on) -> {
                    keepScreenAwake = on;
                    prefs().edit().putBoolean("keep_screen_awake", on).apply();
                    showSaved();
                    refreshRows();
                }
        );

        // Text size
        addDisplayRow(
                "text_size",
                "حجم النص",
                new String[]{"صغير", "متوسط", "كبير", "كبير جداً"},
                2, // Default medium
                (index) -> {
                    // Update text size
                    showSaved();
                    refreshRows();
                }
        );
    }

    // -----------------------------------------------------------
    // Timezone Section Rows
    // -----------------------------------------------------------

    private void buildTimezoneRows() {
        // Timezone selection
        addTimezoneRow(
                "timezone",
                " zona الزمنية",
                new String[]{"Africa/Casablanca", "UTC+1", "UTC+2", "UTC+3"},
                "Africa/Casablanca",
                (index) -> {
                    // Update timezone
                    showSaved();
                    refreshRows();
                }
        );

        // Auto-update
        addTimezoneRow(
                "auto_update",
                "التحديث التلقائي",
                // Check saved preference
                true,
                (on) -> {
                    // Handle auto-update
                    showSaved();
                    refreshRows();
                }
        );
    }

    // -----------------------------------------------------------
    // About Section Rows
    // -----------------------------------------------------------

    private void buildAboutRows() {
        addAboutRow("version", "الإصدار");
        addAboutRow("credits", "credits");
        addAboutRow("changelog", "تغييرات الإصدار");
    }

    // -----------------------------------------------------------
    // Helper Methods for Adding Rows
    // -----------------------------------------------------------

    private void addPrayerRow(String id, String label, String[] options, int selectedIndex, OnSettingChanged listener) {
        FocusTile tile = new FocusTile(this, 36);
        tile.setRest(Palette.LAPIS_800, Palette.LINE_SOFT, 2);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.ipx(24), 0, Ui.ipx(24), 0);

        // Label
        TextView labelView = text(ui400, 24, Palette.PLASTER_100);
        labelView.setText(label);
        labelView.setSingleLine(true);
        labelView.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(labelView, new LinearLayout.LayoutParams(0, -2, 1));

        // Value/selection
        TextView valueView = text(ui400, 24, Palette.GOLD_400);
        valueView.setText(options[selectedIndex]);
        valueView.setSingleLine(true);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(valueView, new LinearLayout.LayoutParams(0, -2, 1));

        // Arrow indicator
        TextView arrowView = text(ui400, 24, Palette.MIST_400);
        arrowView.setText(">>");
        row.addView(arrowView, new LinearLayout.LayoutParams(-2, -2));

        tile.addView(row, new FrameLayout.LayoutParams(-1, -1));

        // Set look and click listener
        tile.setLook(focused -> {
            valueView.setTextColor(focused ? Palette.LAPIS_900 : Palette.GOLD_400);
            labelView.setTextColor(focused ? Palette.LAPIS_900 : Palette.PLASTER_100);
        });

        tile.setOnClickListener(v -> {
            int newIndex = listener.onChanged(selectedIndex);
            // Update UI
            refreshRows();
            showSaved();
        });

        contentArea.addView(tile);
    }

    private void addAdhanRow(String id, String label, boolean on, OnSettingChanged listener) {
        FocusTile tile = new FocusTile(this, 36);
        tile.setRest(Palette.LAPIS_800, Palette.LINE_SOFT, 2);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.ipx(24), 0, Ui.ipx(24), 0);

        // Label
        TextView labelView = text(ui400, 24, Palette.PLASTER_100);
        labelView.setText(label);
        labelView.setSingleLine(true);
        row.addView(labelView, new LinearLayout.LayoutParams(0, -2, 1));

        // Toggle switch
        TextView toggleView = text(ui400, 24, on ? Palette.GREEN_400 : Palette.RED_400);
        toggleView.setText(on ? "مفعل" : "معطّل");
        toggleView.setSingleLine(true);
        row.addView(toggleView, new LinearLayout.LayoutParams(-2, -2));

        tile.addView(row, new FrameLayout.LayoutParams(-1, -1));

        tile.setLook(focused -> {
            toggleView.setTextColor(focused ? Palette.LAPIS_900 : (on ? Palette.GREEN_400 : Palette.RED_400));
        });

        tile.setOnClickListener(v -> {
            boolean newOn = !on;
            listener.onChanged(newIndex -> {
                // Handle toggle
                return 0;
            });
            refreshRows();
            showSaved();
        });

        contentArea.addView(tile);
    }

    private void addDisplayRow(String id, String label, String[] options, int selectedIndex, OnSettingChanged listener) {
        addPrayerRow(id, label, options, selectedIndex, listener);
    }

    private void addTimezoneRow(String id, String label, String[] options, String selectedValue, OnSettingChanged listener) {
        FocusTile tile = new FocusTile(this, 36);
        tile.setRest(Palette.LAPIS_800, Palette.LINE_SOFT, 2);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.ipx(24), 0, Ui.ipx(24), 0);

        TextView labelView = text(ui400, 24, Palette.PLASTER_100);
        labelView.setText(label);
        labelView.setSingleLine(true);
        row.addView(labelView, new LinearLayout.LayoutParams(0, -2, 1));

        TextView valueView = text(ui400, 24, Palette.GOLD_400);
        valueView.setText(selectedValue);
        valueView.setSingleLine(true);
        row.addView(valueView, new LinearLayout.LayoutParams(0, -2, 1));

        TextView arrowView = text(ui400, 24, Palette.MIST_400);
        arrowView.setText(">>");
        row.addView(arrowView, new LinearLayout.LayoutParams(-2, -2));

        tile.addView(row, new FrameLayout.LayoutParams(-1, -1));

        tile.setLook(focused -> {
            valueView.setTextColor(focused ? Palette.LAPIS_900 : Palette.GOLD_400);
        });

        tile.setOnClickListener(v -> {
            listener.onChanged(0);
            refreshRows();
            showSaved();
        });

        contentArea.addView(tile);
    }

    private void addAboutRow(String id, String label) {
        FocusTile tile = new FocusTile(this, 36);
        tile.setRest(0, 0, 0);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.ipx(24), Ui.ipx(16), Ui.ipx(24), Ui.ipx(16));

        TextView labelView = text(ui400, 22, Palette.PLASTER_100);
        labelView.setText(label);
        labelView.setSingleLine(true);
        row.addView(labelView, new LinearLayout.LayoutParams(-1, -2));

        tile.addView(row, new FrameLayout.LayoutParams(-1, -1));

        contentArea.addView(tile);
    }

    // -----------------------------------------------------------
    // Setting ChangeListener Interface
    // -----------------------------------------------------------

    interface OnSettingChanged {
        int onChanged(int currentIndex);
    }

    // -----------------------------------------------------------
    // Save/Show Feedback
    // -----------------------------------------------------------

    private void showSaved() {
        savedIndicator.setAlpha(1f);
        // Animate fade out after delay
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            savedIndicator.animate().alpha(0).setDuration(300);
        }, 1500);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh UI when returning
        refreshRows();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Save any pending changes
    }

    @Override
    public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Return to home or previous screen
            Intent mainIntent = new Intent(Intent.ACTION_MAIN);
            mainIntent.addCategory(Intent.CATEGORY_HOME);
            mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(mainIntent);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            // Select/activate row
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            // Navigate left (within row or to previous section)
            if (currentRow > 0) {
                focusRow(currentRow - 1);
            } else if (currentSection > 0) {
                navTo(currentSection - 1);
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            // Navigate right
            if (currentSection < 4) {
                navTo(currentSection + 1);
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
            // Navigate up (within column)
            if (currentSection > 0) {
                navTo(currentSection - 1);
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            // Navigate down
            if (currentSection < 4) {
                navTo(currentSection + 1);
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
