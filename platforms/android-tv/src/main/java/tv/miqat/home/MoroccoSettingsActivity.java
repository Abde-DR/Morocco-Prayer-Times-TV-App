package tv.miqat.home;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Miqat Morocco Settings: simple configuration page for prayer times, adhan, and display.
 * Extends Screen and implements all required abstract methods.
 * Builds UI programmatically without relying on XML layout resources.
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

    // UI elements built programmatically
    private TextView sectionLabel;
    private TextView savedIndicator;
    private LinearLayout sideBar;
    private LinearLayout contentArea;

    // Prayer durations (Iqama after Adhan) in minutes
    private static final int[] DEFAULT_IQAMA_DURATIONS = {20, 15, 15, 5, 15}; // Fajr, Dhuhr, Asr, Maghrib, Isha

    // Adhan toggle state
    private boolean adhanEnabled = true;

    // Selected city index (0-8 for the 9 Moroccan cities)
    private int selectedCityIndex = 0;

    // Selected prayer method
    private String selectedMethod = "MOROCCO"; // Ministry of Endowments method (default)

    // Hijri offset (days to add/subtract)
    private int hijriOffset = 0;

    // 12/24 hour format
    private boolean use24HourFormat = false;

    // Sound volume percentage
    private int adhanVolume = 80;

    // Screen timeout setting
    private boolean keepScreenAwake = false;

    // Prayer method options
    private static final String[] PRAYER_METHODS = {
            "MOROCCO",
            "UMM_AL_QURA",
            "MUSLIM_WORLD_LEAGUE",
            "KARACHI",
            "DUBAI",
            "KUWAIT",
            "QATAR",
            "EGYPTIAN"
    };

    // Iqama duration options in minutes
    private static final int[] IQAMA_DURATIONS = {5, 10, 15, 20, 30, 0};

    // Adhan voice options
    private static final String[] ADHAN_VOICES = {
            "almalki", "alarkani", "chebae_fajr", "alhamathani",
            "alzahrani", "deghreri", "alqatami", "khatba", "menshawy",
            "refaat", "abdulbasit", "nuyne", "makkah"
    };

    // 9 Moroccan cities with Arabic names
    private static final String[] MOROCCAN_CITIES = {
            "الرباط",
            "الدار البيضاء",
            "مراكش",
            "فاس",
            "طنجة",
            "أكادير",
            "مكناس",
            "وجدة",
            "تطوان"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadSharedPreferences();
        build();
    }

    @Override
    public void onTick() {
        refreshUI();
    }

    @Override
    void build() {
        initUI();
        loadSharedPreferences();
        setupFocusNavigation();
    }

    // -----------------------------------------------------------
    // UI Initialization
    // -----------------------------------------------------------

    private void initUI() {
        sectionLabel = new TextView(this);
        sectionLabel.setTextSize(28);
        sectionLabel.setTextColor(Color.parseColor("#D4AF38"));
        sectionLabel.setTypeface(null, Typeface.BOLD);
        sectionLabel.setSingleLine(true);

        savedIndicator = new TextView(this);
        savedIndicator.setText("✓ Saved");
        savedIndicator.setTextSize(18);
        savedIndicator.setTextColor(Color.parseColor("#D4AF38"));
        savedIndicator.setVisibility(View.GONE);

        sideBar = new LinearLayout(this);
        sideBar.setOrientation(LinearLayout.VERTICAL);
        sideBar.setBackgroundColor(Color.parseColor("#2A5B43"));
        sideBar.setPadding(16, 0, 16, 0);

        contentArea = new LinearLayout(this);
        contentArea.setOrientation(LinearLayout.VERTICAL);
        contentArea.setPadding(16, 16, 16, 16);
        contentArea.setBackgroundColor(Color.parseColor("#1A3A2A"));
        contentArea.addView(sectionLabel);
        contentArea.addView(savedIndicator);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setBackgroundColor(Color.parseColor("#1A3A2A"));
        container.addView(sideBar, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        container.addView(contentArea, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 3f));
        setContentView(container);
    }

    // -----------------------------------------------------------
    // Preferences Management
    // -----------------------------------------------------------

    private void loadSharedPreferences() {
        SharedPreferences prefs = getSharedPreferences("miqat_settings", Activity.MODE_PRIVATE);
        adhanEnabled = prefs.getBoolean("adhan_enabled", true);
        selectedCityIndex = prefs.getInt("selected_city_index", 0);
        selectedMethod = prefs.getString("prayer_method", "MOROCCO");
        hijriOffset = prefs.getInt("hijri_offset", 0);
        use24HourFormat = prefs.getBoolean("use_24_hour_format", false);
        adhanVolume = prefs.getInt("adhan_volume", 80);
        keepScreenAwake = prefs.getBoolean("keep_screen_awake", false);
        refreshUI();
    }

    private void setupFocusNavigation() {
        // Focus indicators handled via D-Pad key events
    }

    private void refreshUI() {
        String[] sectionNames = {"صلوات", "أذان", "عرض", "توقيت", "حول"};
        if (sectionLabel != null && currentSection >= 0 && currentSection < sectionNames.length) {
            sectionLabel.setText(sectionNames[currentSection]);
        }
    }

    private String getSelectedCityName() {
        if (selectedCityIndex >= 0 && selectedCityIndex < MOROCCAN_CITIES.length) {
            return MOROCCAN_CITIES[selectedCityIndex];
        }
        return MOROCCAN_CITIES[0];
    }

    private String getMethodName(int index) {
        if (index >= 0 && index < PRAYER_METHODS.length) {
            return PRAYER_METHODS[index];
        }
        return PRAYER_METHODS[0];
    }

    private int getIqamaDuration(int index) {
        if (index >= 0 && index < IQAMA_DURATIONS.length) {
            return IQAMA_DURATIONS[index];
        }
        if (index >= 0 && index < DEFAULT_IQAMA_DURATIONS.length) {
            return DEFAULT_IQAMA_DURATIONS[index];
        }
        return DEFAULT_IQAMA_DURATIONS[0];
    }

    // -----------------------------------------------------------
    // Lifecycle Methods
    // -----------------------------------------------------------

    @Override
    protected void onResume() {
        super.onResume();
        refreshUI();
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            Intent mainIntent = new Intent(Intent.ACTION_MAIN);
            mainIntent.addCategory(Intent.CATEGORY_HOME);
            mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(mainIntent);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            if (currentRow > 0) {
                currentRow--;
                refreshUI();
            } else if (currentSection > 0) {
                currentSection--;
                refreshUI();
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (currentSection < 4) {
                currentSection++;
                refreshUI();
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
            if (currentSection > 0) {
                currentSection--;
                refreshUI();
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (currentSection < 4) {
                currentSection++;
                refreshUI();
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onStop() {
        super.onStop();
    }
}
