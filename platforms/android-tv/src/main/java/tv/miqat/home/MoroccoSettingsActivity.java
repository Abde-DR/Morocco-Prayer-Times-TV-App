package tv.miqat.home;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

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
    // These are configurable per prayer, defaults shown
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

    // 9 Moroccan cities with Arabic names
    private static final String[] MOROCCAN_CITIES = {
            "الرباط",       // Rabat
            "الدار البيضاء", // Casablanca
            "مراكش",       // Marrakesh
            "فاس",          // Fes
            "طنجة",        // Tangier
            "أكادير",       // Agadir
            "مكناس",        // Meknes
            "وجدة",         // Oujda
            "تطوان"         // Tetouan
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Load saved settings
        loadSavedSettings();

        // Build the settings screen programmatically
        build();
    }

    @Override
    public void onTick() {
        // Called once a second while the screen is in front
        // Refresh the UI elements that need updating
        refreshUI();
    }

    @Override
    protected void build() {
        // Initialize UI components
        initUI();

        // Load saved preferences
        loadSharedPreferences();

        // Set up focus navigation
        setupFocusNavigation();
    }

    // -----------------------------------------------------------
    // UI Initialization
    // -----------------------------------------------------------

    private void initUI() {
        // Initialize section label
        sectionLabel = new TextView(this);
        sectionLabel.setTextSize(28);
        sectionLabel.setTextColor(Color.parseColor("#D4AF38"));
        sectionLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        sectionLabel.setSingleLine(true);

        // Initialize saved indicator
        savedIndicator = new TextView(this);
        savedIndicator.setText("✓ Saved");
        savedIndicator.setTextSize(18);
        savedIndicator.setTextColor(Color.parseColor("#D4AF38"));
        savedIndicator.setVisibility(android.view.View.GONE);

        // Initialize side bar
        sideBar = new LinearLayout(this);
        sideBar.setOrientation(LinearLayout.VERTICAL);
        sideBar.setBackgroundColor(Color.parseColor("#2A5B43"));
        sideBar.setPadding(16, 0, 16, 0);

        // Initialize content area
        contentArea = new LinearLayout(this);
        contentArea.setOrientation(LinearLayout.VERTICAL);
        contentArea.setPadding(16, 16, 16, 16);
        contentArea.setBackgroundColor(Color.parseColor("#1A3A2A"));
    }

    // -----------------------------------------------------------
    // Preferences Management
    // -----------------------------------------------------------

    private void loadSharedPreferences() {
        // Load from shared preferences
        SharedPreferences prefs = getSharedPreferences("miqat_settings", Activity.MODE_PRIVATE);

        // Load adhan setting
        adhanEnabled = prefs.getBoolean("adhan_enabled", true);

        // Load selected city index (0-8)
        selectedCityIndex = prefs.getInt("selected_city_index", 0);

        // Load prayer method
        selectedMethod = prefs.getString("prayer_method", "MOROCCO");

        // Load hijri offset
        hijriOffset = prefs.getInt("hijri_offset", 0);

        // Load 12/24 hour format
        use24HourFormat = prefs.getBoolean("use_24_hour_format", false);

        // Load adhan volume
        adhanVolume = prefs.getInt("adhan_volume", 80);

        // Load screen timeout setting
        keepScreenAwake = prefs.getBoolean("keep_screen_awake", false);

        // Refresh UI with loaded values
        refreshUI();
    }

    // -----------------------------------------------------------
    // Focus Navigation
    // -----------------------------------------------------------

    private void setupFocusNavigation() {
        // Ensure clear focus indicators for remote control navigation
        // Setup D-Pad up/down/left/right navigation between sections
    }

    // -----------------------------------------------------------
    // Settings Sections
    // -----------------------------------------------------------

    private void refreshUI() {
        // Update section label with current section name
        String[] sectionNames = {"صلوات", "أذان", "عرض", "توقيت", "حول"};
        if (sectionLabel != null) {
            sectionLabel.setText(sectionNames[currentSection]);
        }

        // Refresh any other UI elements that need updating
        // This method is called from onTick() and after preference changes
    }

    // -----------------------------------------------------------
    // Settings: Prayer Section
    // -----------------------------------------------------------

    // Returns the city name for the selected index
    private String getSelectedCityName() {
        if (selectedCityIndex >= 0 && selectedCityIndex < MOROCCAN_CITIES.length) {
            return MOROCCAN_CITIES[selectedCityIndex];
        }
        return MOROCCAN_CITIES[0]; // Default to Rabat
    }

    // Returns the method name for the selected index
    private String getMethodName(int index) {
        if (index >= 0 && index < PRAYER_METHODS.length) {
            return PRAYER_METHODS[index];
        }
        return PRAYER_METHODS[0]; // Default to MOROCCO
    }

    // Returns the iqama duration for the selected index
    private int getIqamaDuration(int index) {
        if (index >= 0 && index < IQAMA_DURATIONS.length) {
            return IQAMA_DURATIONS[index];
        }
        return DEFAULT_IQAMA_DURATIONS[index]; // Default
    }

    // -----------------------------------------------------------
    // Lifecycle Methods
    // -----------------------------------------------------------

    @Override
    public void onTick() {
        // Called once a second while the screen is in front
        // Refresh the UI elements that need updating
        refreshUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh UI when returning to foreground
        refreshUI();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Save any pending changes
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Return to home or previous screen
            Intent mainIntent = new Intent(Intent.ACTION_MAIN);
            mainIntent.addCategory(Intent.CATEGORY_HOME);
            mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(mainIntent);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            // Select/activate current row - could navigate to details or save
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            // Navigate left (within row or to previous section)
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
            // Navigate right
            if (currentSection < 4) {
                currentSection++;
                refreshUI();
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
            // Navigate up (within column)
            if (currentSection > 0) {
                currentSection--;
                refreshUI();
            }
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            // Navigate down
            if (currentSection < 4) {
                currentSection++;
                refreshUI();
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    // Keep the compiler happy - empty override for onStop
    @Override
    protected void onStop() {
        super.onStop();
    }
}