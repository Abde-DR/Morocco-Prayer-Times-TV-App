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
    private final Runnable renderRunnable = this::render;

    // Countdown settings
    private static final int[] ADHAN_DURATIONS = {20 * 60, 15 * 60, 15 * 60, 5 * 60, 15 * 60}; // Fajr, Dhuhr, Asr, Maghrib, Isha in seconds
    private int[] remainingDurations = {20 * 60, 15 * 60, 15 * 60, 5 * 60, 15 * 60};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Set up 16:9 landscape layout
        setContentView(R.layout.activity_morocco_prayer_times);

        // Initialize UI elements
        initializeViews();

        // Read saved city and prayer settings
        String cityId = getIntent().getStringExtra("cityId");
        if (cityId == null || cityId.isEmpty()) {
            cityId = Prefs.getDefaultCity(this); // Use default or first Moroccan city
        }

        // Load prayer data for the selected city
        loadPrayerData(cityId);

        // Start the tick timer
        startTickTimer();
    }

    private void initializeViews() {
        clockTextView = findViewById(R.id.clockTextView);
        dateTextView = findViewById(R.id.dateTextView);
        cityTextView = findViewById(R.id.cityTextView);
        upcomingPrayerTextView = findViewById(R.id.upcomingPrayerTextView);
        countdownTextView = findViewById(R.id.countdownTextView);

        // Initialize prayer views
        int[] prayerViewIds = {
                R.id.prayerFajrView,
                R.id.prayerDhuhrView,
                R.id.prayerAsrView,
                R.id.prayerMaghribView,
                R.id.prayerIshaView
        };
        int[] prayerNameIds = {
                R.id.prayerFajrName,
                R.id.prayerDhuhrName,
                R.id.prayerAsrName,
                R.id.prayerMaghribName,
                R.id.prayerIshaName
        };
        int[] prayerTimeIds = {
                R.id.prayerFajrTime,
                R.id.prayerDhuhrTime,
                R.id.prayerAsrTime,
                R.id.prayerMaghribTime,
                R.id.prayerIshaTime
        };
        int[] prayerIndicatorIds = {
                R.id.prayerFajrIndicator,
                R.id.prayerDhuhrIndicator,
                R.id.prayerAsrIndicator,
                R.id.prayerMaghribIndicator,
                R.id.prayerIshaIndicator
        };

        for (int i = 0; i < 5; i++) {
            prayerViews[i] = findViewById(prayerViewIds[i]);
            prayerNameViews[i] = findViewById(prayerNameIds[i]);
            prayerTimeViews[i] = findViewById(prayerTimeIds[i]);
            prayerIndicators[i] = findViewById(prayerIndicatorIds[i]);
        }
    }

    private void loadPrayerData(String cityId) {
        // Get city coordinates from the catalog
        Prefs.City city = Prefs.city(this);
        if (city == null || !city.id.equals(cityId)) {
            // Find the city in the catalog
            city = findCity(cityId);
        }

        if (city != null) {
            // Set the city text
            cityTextView.setText(city.ar);

            // Calculate prayer times
            Coordinates coordinates = new Coordinates(city.lat, city.lng);
            Date now = new Date();
            PrayerDay day = new PrayerDay(this, now, coordinates);

            // Update the prayer day
            prayerDay = day;

            // Render the UI
            renderUI(day);
        }
    }

    private Prefs.City findCity(String cityId) {
        // Search through available cities
        Prefs.City[] cities = Prefs.CITIES;
        for (Prefs.City city : cities) {
            if (city.id.equals(cityId)) {
                return city;
            }
        }
        // Return first Moroccan city as fallback
        return Prefs.CITIES[0];
    }

    private void renderUI(PrayerDay day) {
        if (day == null) return;

        // Update clock
        renderClock();

        // Update date (Gregorian and Hijri)
        renderDate(day);

        // Update prayer times
        renderPrayerTimes(day);

        // Update upcoming prayer and countdown
        renderUpcomingAndCountdown(day);
    }

    private void renderClock() {
        Date now = new Date();
        String timeString = String.format(Locale.getDefault(),
                "%02d:%02d:%02d",
                now.getHours(),
                now.getMinutes(),
                now.getSeconds());
        clockTextView.setText(timeString);
    }

    private void renderDate(PrayerDay day) {
        if (day == null) return;

        // Get Gregorian date
        GregorianCalendar gregorian = new GregorianCalendar();
        String gregorianString = String.format(Locale.getDefault(),
                "%04d-%02d-%02d",
                gregorian.get(Calendar.YEAR),
                gregorian.get(Calendar.MONTH) + 1,
                gregorian.get(Calendar.DAY_OF_MONTH));

        // Get Hijri date
        Thread hijriThread = new Thread(() -> {
            try {
                TimeZone tz = TimeZone.getTimeZone("Africa/Casablanca");
                IslamicCalendar hijri = new IslamicCalendar(tz);
                hijri.setTimeInMillis(day.getTime().getTime());
                // Apply hijri offset if set
                int offset = Prefs.hijriOffset(this);
                if (offset != 0) {
                    hijri.add(Calendar.DAY_OF_MONTH, offset);
                }
                String hijriString = String.format(Locale.getDefault(),
                        "%04d-%02d-%02d",
                        hijri.get(IslamicCalendar.YEAR),
                        hijri.get(IslamicCalendar.MONTH),
                        hijri.get(Calendar.DAY_OF_MONTH));

                // Update UI on main thread
                runOnUiThread(() -> dateTextView.setText(
                        String.format(Locale.getDefault(), "%s · %s", gregorianString, hijriString)));
            } catch (Exception e) {
                Log.e(TAG, "Error rendering Hijri date", e);
                runOnUiThread(() -> dateTextView.setText(gregorianString));
            }
        });
        hijriThread.start();
    }

    private void renderPrayerTimes(PrayerDay day) {
        if (day == null) return;

        // Get prayer times
        Date[] times = day.times;

        // Prayer names in Arabic
        String[] prayerNames = {
                getString(R.string.prayer_fajr),
                getString(R.string.prayer_dhuhr),
                getString(R.string.prayer_asr),
                getString(R.string.prayer_maghrib),
                getString(R.string.prayer_isha)
        };

        for (int i = 0; i < 5; i++) {
            if (times[i] != null) {
                // Format prayer time
                String timeString = String.format(Locale.getDefault(),
                        "%02d:%02d",
                        times[i].getHours(),
                        times[i].getMinutes());

                prayerNameViews[i].setText(prayerNames[i]);
                prayerTimeViews[i].setText(timeString);

                // Update visibility
                prayerViews[i].setVisibility(View.VISIBLE);

                // Highlight the upcoming prayer
                if (i == day.upcomingIndex) {
                    // Highlight with gold color
                    prayerViews[i].setBackgroundResource(R.drawable.shape_prayer_highlighted);
                } else {
                    prayerViews[i].setBackgroundResource(R.drawable.shape_prayer_normal);
                }
            } else {
                prayerViews[i].setVisibility(View.GONE);
            }
        }
    }

    private void renderUpcomingAndCountdown(PrayerDay day) {
        if (day == null) return;

        // Get the upcoming prayer
        int upcomingIndex = day.upcomingIndex;
        Date upcomingTime = day.upcomingTime;

        // Update upcoming prayer text
        String upcomingName = getUpcomingPrayerName(upcomingIndex);
        upcomingPrayerTextView.setText(upcomingName);

        // Calculate countdown
        long nowMs = System.currentTimeMillis();
        long timeUntil = upcomingTime.getTime() - nowMs;

        if (timeUntil > 0) {
            // Convert to hours, minutes, seconds
            long hours = timeUntil / 3600000;
            long minutes = (timeUntil % 3600000) / 60000;
            long seconds = (timeUntil % 60000) / 1000;

            countdownTextView.setText(String.format(Locale.getDefault(),
                    "%02d:%02d:%02d", hours, minutes, seconds));

            // Check if adhan notification should be shown
            checkAdhanNotification(upcomingIndex, timeUntil);
        } else {
            // Prayer time has arrived
            countdownTextView.setText("00:00:00");
            showAdhanArrived(upcomingIndex);
        }
    }

    private String getUpcomingPrayerName(int index) {
        switch (index) {
            case PrayerRules.INSTANCE.previousPrayer(0): // FAJR
                return getString(R.string.prayer_fajr);
            case PrayerRules.INSTANCE.previousPrayer(1): // DHUHR
                return getString(R.string.prayer_dhuhr);
            case PrayerRules.INSTANCE.previousPrayer(2): // ASR
                return getString(R.string.prayer_asr);
            case PrayerRules.INSTANCE.previousPrayer(3): // MAGHRIB
                return getString(R.string.prayer_maghrib);
            case PrayerRules.INSTANCE.previousPrayer(4): // ISHA
                return getString(R.string.prayer_isha);
            default:
                return getString(R.string.prayer_fajr);
        }
    }

    private void checkAdhanNotification(int prayerIndex, long timeUntil) {
        // Check if we should show adhan notification based on configured durations
        // Fajr: 20 min before, Dhuhr: 15 min before, Asr: 15 min before, Maghrib: 5 min before, Isha: 15 min before
        int adhanDuration = ADHAN_DURATIONS[prayerIndex];
        long adhanTime = adhanDuration * 1000;

        if (timeUntil <= adhanTime && timeUntil > 0) {
            // Show adhan notification
            showAdhanNotification(prayerIndex);
        }
    }

    private void showAdhanNotification(int prayerIndex) {
        // Show notification that prayer time has entered
        String prayerName = getString(getAdhan prayerIndex string resource);
        // This would use the Android notification system
        // For now, just log it
        Log.d(TAG, "Adhan time for prayer: " + prayerName);
    }

    private void showAdhanArrived(int prayerIndex) {
        // Show message that prayer time has arrived
        String prayerName = getUpcomingPrayerName(prayerIndex);
        upcomingPrayerTextView.setText(getString(R.string.prayer_time_arrived, prayerName));

        // Play adhan sound if enabled
        playAdhanSound(prayerIndex);
    }

    private void playAdhanSound(int prayerIndex) {
        // Play the adhan sound for the specified prayer
        // This would use the Android media player
        // For now, just log it
        Log.d(TAG, "Playing adhan for prayer index: " + prayerIndex);
    }

    private void startTickTimer() {
        // Run render every second
        handler.postDelayed(renderRunnable, 1000);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-render when app resumes
        renderUI(prayerDay);
        startTickTimer();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(renderRunnable);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Return home or close app
            Intent startMain = new Intent(Intent.ACTION_MAIN);
            startMain.addCategory(Intent.CATEGORY_HOME);
            startMain.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(startMain);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            // Toggle between prayers or settings
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
