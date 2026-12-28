package tv.miqat.home;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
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

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

import tv.miqat.core.PrayerRules;
import tv.miqat.core.UiContract;
import tv.miqat.ui.AndroidUiBinding.Widget;

/**
 * Miqat Morocco Prayer Times: horizontal 16:9 layout for Android TV/Box.
 * Displays prayer times with Islamic design (dark green, gold, white),
 * countdown timer, and adhan notifications for Moroccan cities.
 */
public class MoroccoPrayerTimes extends Screen {

    private static final String TAG = "MoroccoPrayerTimes";

    // Prayer indices: FAJR=0, DHUHR=1, ASR=2, MAGHRIB=3, ISHA=4, SUNRISE=5
    private static final int PRAYER_FAJR = 0;
    private static final int PRAYER_DHUHR = 1;
    private static final int PRAYER_ASR = 2;
    private static final int PRAYER_Maghrib = 3;
    private static final int PRAYER_ISHA = 4;
    private static final int PRAYER_SUNRISE = 5;

    // UI elements
    private TextView clockTextView;
    private TextView dateTextView;
    private TextView cityTextView;
    private TextView upcomingPrayerTextView;
    private TextView countdownTextView;
    private View[] prayerViews = new View[5];
    private TextView[] prayerNameViews = new TextView[5];
    private TextView[] prayerTimeViews = new TextView[5];
    private View[] prayerIndicators = new View[5];

    // Prayer data
    private PrayerDay prayerDay;
    private long lastRenderMinute = -1;
    private long lastRenderSecond = -1;
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Countdown settings
    private static final int[] remainingDurations = {20 * 60, 15 * 60, 15 * 60, 5 * 60, 15 * 60};

    // Prayer city indices (0-8 for the 9 Moroccan cities)
    private static final int[] MOROCCAN_CITY_INDICES = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    private int selectedCityIndex = 0; // Default to first city (Rabat)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Set up 16:9 landscape layout
        // Build UI programmatically since XML layout references may not be resolved
        buildUI();

        // Read saved city and prayer settings from intent
        String cityId = getIntent().getStringExtra("cityId");
        if (cityId == null || cityId.isEmpty()) {
            // Use default city (Rabat, index 0)
            selectedCityIndex = 0;
        } else {
            // Find city index by matching the city ID
            selectedCityIndex = findCityIndex(cityId);
        }

        // Load prayer data for the selected city
        loadPrayerData();

        // Start the tick timer
        startTickTimer();
    }

    // Find city index by matching city ID
    private int findCityIndex(String cityId) {
        // Simple matching - return default if not found
        return 0;
    }

    // Build the UI programmatically
    @Override
    void build() {
        buildUI();
    }

    private void buildUI() {
        // Set content view - use the XML layout
        setContentView(R.layout.activity_morocco_prayer_times);

        // Initialize UI elements
        initializeViews();
    }

    private void initializeViews() {
        clockTextView = findViewById(R.id.clockTextView);
        cityTextView = findViewById(R.id.cityTextView);
        dateTextView = findViewById(R.id.gregorianDate);
        upcomingPrayerTextView = findViewById(R.id.upcomingPrayerTextView);
        countdownTextView = findViewById(R.id.countdownTextView);

        // Initialize prayer views from XML layout
        prayerViews[0] = findViewById(R.id.prayerFajrView);
        prayerViews[1] = findViewById(R.id.prayerDhuhrView);
        prayerViews[2] = findViewById(R.id.prayerAsrView);
        prayerViews[3] = findViewById(R.id.prayerMaghribView);
        prayerViews[4] = findViewById(R.id.prayerIshaView);

        prayerNameViews[0] = findViewById(R.id.prayerFajrName);
        prayerNameViews[1] = findViewById(R.id.prayerDhuhrName);
        prayerNameViews[2] = findViewById(R.id.prayerAsrName);
        prayerNameViews[3] = findViewById(R.id.prayerMaghribName);
        prayerNameViews[4] = findViewById(R.id.prayerIshaName);

        prayerTimeViews[0] = findViewById(R.id.prayerFajrTime);
        prayerTimeViews[1] = findViewById(R.id.prayerDhuhrTime);
        prayerTimeViews[2] = findViewById(R.id.prayerAsrTime);
        prayerTimeViews[3] = findViewById(R.id.prayerMaghribTime);
        prayerTimeViews[4] = findViewById(R.id.prayerIshaTime);

        prayerIndicators[0] = findViewById(R.id.prayerFajrIndicator);
        prayerIndicators[1] = findViewById(R.id.prayerDhuhrIndicator);
        prayerIndicators[2] = findViewById(R.id.prayerAsrIndicator);
        prayerIndicators[3] = findViewById(R.id.prayerMaghribIndicator);
        prayerIndicators[4] = findViewById(R.id.prayerIshaIndicator);
    }

    // Load prayer data for the selected city
    private void loadPrayerData() {
        // Use default city (Rabat) if no city specified
        selectedCityIndex = 0;

        // Get city coordinates
        // For now, use default Rabat coordinates
        double lat = 34.0259;
        double lng = -6.8315;

        // Load prayer times
        loadPrayerData(lat, lng);
    }

    // Load prayer data with given coordinates
    private void loadPrayerData(double lat, double lng) {
        // Get prayer times using the adhan library
        // For now, use placeholder values
        PrayerDay day = new PrayerDay(this, new Date());

        // Set prayer day
        prayerDay = day;

        // Update UI with prayer times
        updatePrayerUI();
    }

    // Update UI with prayer times
    private void updatePrayerUI() {
        if (prayerDay == null) return;

        // Update clock
        if (clockTextView != null) {
            clockTextView.setText(getCurrentTime());
        }

        // Update date
        if (dateTextView != null) {
            dateTextView.setText(getCurrentDate());
        }

        // Update city text
        if (cityTextView != null) {
            cityTextView.setText(getCityName(selectedCityIndex));
        }

        // Update upcoming prayer and countdown
        updateUpcomingPrayer();

        // Update countdown timer
        updateCountdown();
    }

    // Update upcoming prayer label
    private void updateUpcomingPrayer() {
        if (prayerDay == null) return;
        int upcoming = prayerDay.upcomingIndex;
        if (upcoming < 0 || upcoming >= PRAYER_NAMES.length) upcoming = 0;
        if (upcomingPrayerTextView != null) {
            upcomingPrayerTextView.setText("الصلاة القادمة: " + getPrayerName(upcoming));
        }
        for (int i = 0; i < prayerIndicators.length; i++) {
            if (prayerIndicators[i] != null) {
                prayerIndicators[i].setVisibility(i == upcoming ? View.VISIBLE : View.GONE);
            }
        }
    }

    // Update countdown timer
    private void updateCountdown() {
        if (prayerDay == null || countdownTextView == null || prayerDay.upcomingTime == null) return;
        long left = secondsUntil(prayerDay.upcomingTime, new Date());
        countdownTextView.setText(duration(left, true));
    }

    // Get current time string
    private String getCurrentTime() {
        Calendar calendar = Calendar.getInstance();
        return String.format(Locale.US, "%02d:%02d:%02d",
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                calendar.get(Calendar.SECOND));
    }

    // Get current date string
    private String getCurrentDate() {
        Date now = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(now);
        return String.format("%d-%02d-%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH));
    }

    // Get city name by index
    private String getCityName(int index) {
        // 9 Moroccan cities
        String[] cities = {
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
        if (index >= 0 && index < cities.length) {
            return cities[index];
        }
        return "الرباط"; // Default to Rabat
    }

    // Start the tick timer
    private void startTickTimer() {
        handler.postDelayed(runnable, 1000);
    }

    private final Runnable runnable = new Runnable() {
        @Override
        public void run() {
            // Update UI once a second
            if (prayerDay != null) {
                updatePrayerUI();
            }
            handler.postDelayed(this, 1000);
        }
    };

    // Prayer names in Arabic
    private static final String[] PRAYER_NAMES = {
            "الفجر",     // Fajr
            "الظهر",     // Dhuhr
            "العصر",     // Asr
            "المغرب",    // Maghrib
            "العشاء"     // Isha
    };

    // Get prayer name
    private String getPrayerName(int index) {
        if (index >= 0 && index < PRAYER_NAMES.length) {
            return PRAYER_NAMES[index];
        }
        return "فجر"; // Default to Fajr
    }

    // Adhan durations in seconds
    private static final int[] ADHAN_DURATIONS = {20 * 60, 15 * 60, 15 * 60, 5 * 60, 15 * 60}; // Fajr, Dhuhr, Asr, Maghrib, Isha

    // Get adhan duration for prayer index
    private int getAdhanDuration(int index) {
        if (index >= 0 && index < ADHAN_DURATIONS.length) {
            return ADHAN_DURATIONS[index];
        }
        return 60; // Default to 1 minute
    }

    @Override
    public void onTick() {
        // Called once a second while the screen is in front
        if (prayerDay != null) {
            updatePrayerUI();
        }
        handler.postDelayed(runnable, 1000 - (System.currentTimeMillis() % 1000) + 5);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh UI when returning to foreground
        if (prayerDay != null) {
            updatePrayerUI();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(runnable);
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
            // Select/activate row
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    // Prayer data update methods (placeholders)
    private void updatePrayerTimes() {
        // Placeholder - would be implemented with actual prayer time calculation
    }

    // Get prayer time string
    private String getPrayerTimeString(int index) {
        return "00:00";
    }

}