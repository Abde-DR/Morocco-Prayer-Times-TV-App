package tv.miqat.home;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Random;

/**
 * Mosque-board home layout matching the classic purple starry display:
 * - Top bar: online status dot, centered mosque/city title, 3-line Menu button (☰)
 * - Hero row: Chourouk (left), big HH:MM:SS clock + date + countdown pill (center), Jumu'a (right)
 * - Bottom prayer row: 5 equal cards (Fajr, Dhohr, Asr, Maghrib, Isha) with Iqama offsets (+20, etc.)
 * - Footer bar: continuous scrolling Arabic Hadith & Adhkar ticker (no focus required)
 * - Post-prayer Adhkar overlay card: rotates through authentic adhkar every 15 seconds
 *
 * Pure Android SDK (no AppCompat), Java 17 compatible.
 */
public final class MosqueBoardView extends FrameLayout {

    private static final int COLOR_BG_TOP = Color.parseColor("#120826");
    private static final int COLOR_BG_MID = Color.parseColor("#2E1352");
    private static final int COLOR_BG_BOTTOM = Color.parseColor("#542466");
    private static final int COLOR_CARD_DEFAULT = Color.parseColor("#4D285E");
    private static final int COLOR_CARD_ACTIVE = Color.parseColor("#170C2E");
    private static final int COLOR_CARD_ACTIVE_STROKE = Color.parseColor("#7E57A6");
    private static final int COLOR_CLOCK_CARD = Color.parseColor("#160B2B");
    private static final int COLOR_FOOTER = Color.parseColor("#3B1B4E");
    private static final int COLOR_ONLINE = Color.parseColor("#2EE59D");
    private static final int COLOR_GOLD = Color.parseColor("#F5D07A");
    private static final int COLOR_TEXT_MAIN = Color.WHITE;
    private static final int COLOR_TEXT_DIM = Color.parseColor("#9B93B0");

    private static final long DEFAULT_TICKER_DURATION_MS = 45_000L;
    private static final long DEFAULT_ADHKAR_INTERVAL_MS = 15_000L;

    private static final String[] DEFAULT_TICKER_ITEMS = {
        "قال رسول الله ﷺ: «مَن صلَّى البردَينِ دخلَ الجنَّةَ» (متفق عليه)",
        "قال رسول الله ﷺ: «الطُّهورُ شَطْرُ الإيمانِ، والحمدُ للهِ تملأُ الميزانَ» (رواه مسلم)",
        "قال رسول الله ﷺ: «كَلِمَتانِ خَفِيفَتانِ على اللِّسانِ، ثَقِيلَتانِ في المِيزانِ: سُبْحانَ اللَّهِ وبِحَمْدِهِ، سُبْحانَ اللَّهِ العَظِيمِ» (متفق عليه)",
        "قال رسول الله ﷺ: «الدُّعاءُ لا يُرَدُّ بينَ الأذانِ والإقامةِ» (رواه أبو داود والترمذي)",
        "قال رسول الله ﷺ: «أَقْرَبُ ما يكونُ العبدُ من ربِّهِ وهو ساجدٌ، فأكثرُوا الدُّعاءَ» (رواه مسلم)",
        "قال رسول الله ﷺ: «خَيْرُكم مَن تعلَّمَ القرآنَ وعلَّمَهُ» (رواه البخاري)"
    };

    private static final String[][] DEFAULT_POST_PRAYER_ADHKAR = {
        {"أذكار بعد الصلاة", "أَسْتَغْفِرُ اللهَ، أَسْتَغْفِرُ اللهَ، أَسْتَغْفِرُ اللهَ"},
        {"أذكار بعد الصلاة", "اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ"},
        {"أذكار بعد الصلاة", "لَا إِلَهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ وَلَا مُعْطِيَ لِمَا مَنَعْتَ وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ"},
        {"أذكار بعد الصلاة", "سُبْحَانَ اللهِ (٣٣ مرّة) • الْحَمْدُ لِلَّهِ (٣٣ مرّة) • اللهُ أَكْبَرُ (٣٣ مرّة)"},
        {"أذكار بعد الصلاة", "لَا إِلَهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ"},
        {"آية الكرسي", "﴿اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ...﴾"},
        {"المعوذات", "قراءة سورة الإخلاص، وسورة الفلق، وسورة الناس (مرة بعد كل صلاة، وثلاث مرات بعد الفجر والمغرب)"},
        {"أذكار بعد الصلاة", "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ"}
    };

    private final TextView titleView;
    private final TextView statusTextView;
    private final View statusDot;
    private final TextView clockHoursMinutes;
    private final TextView clockSeconds;
    private final TextView dateView;
    private final TextView countdownView;
    private final TextView chouroukTimeView;
    private final TextView jumuahTimeView;
    private final FrameLayout footerContainer;
    private final TextView tickerTextView;
    private final View menuButton;

    private final LinearLayout[] prayerCards = new LinearLayout[5];
    private final TextView[] prayerNames = new TextView[5];
    private final TextView[] prayerTimes = new TextView[5];
    private final TextView[] prayerIqamas = new TextView[5];

    // Scrolling ticker state
    private ObjectAnimator tickerAnimator;
    private boolean tickerEnabled = true;
    private long tickerDurationMs = DEFAULT_TICKER_DURATION_MS;
    private String[] tickerItems = DEFAULT_TICKER_ITEMS;

    // Post-prayer Adhkar overlay state
    private final LinearLayout adhkarOverlay;
    private final TextView adhkarTitleView;
    private final TextView adhkarBodyView;
    private final TextView adhkarCounterView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String[][] adhkarItems = DEFAULT_POST_PRAYER_ADHKAR;
    private int adhkarIndex = 0;
    private long adhkarIntervalMs = DEFAULT_ADHKAR_INTERVAL_MS;
    private boolean adhkarActive = false;

    private final Runnable rotateAdhkarTask = new Runnable() {
        @Override
        public void run() {
            if (!adhkarActive || adhkarItems.length == 0) return;
            adhkarIndex = (adhkarIndex + 1) % adhkarItems.length;
            showCurrentAdhkar();
            handler.postDelayed(this, adhkarIntervalMs);
        }
    };

    private final Runnable stopAdhkarTask = this::stopAdhkarMode;

    public MosqueBoardView(Context context, Runnable onMenuClick) {
        super(context);
        setWillNotDraw(false);
        setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        // Starry purple gradient background
        addView(new StarryBackgroundView(context),
                new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(root);

        // 1. Top bar
        FrameLayout topBar = new FrameLayout(context);
        int padH = dp(28);
        int padV = dp(16);
        topBar.setPadding(padH, padV, padH, dp(4));
        root.addView(topBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // Left: Online status dot + label
        LinearLayout statusGroup = new LinearLayout(context);
        statusGroup.setOrientation(LinearLayout.HORIZONTAL);
        statusGroup.setGravity(Gravity.CENTER_VERTICAL);
        statusDot = new View(context);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(COLOR_ONLINE);
        statusDot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(10), dp(10));
        dotLp.rightMargin = dp(8);
        statusGroup.addView(statusDot, dotLp);

        statusTextView = makeText(context, 15, COLOR_TEXT_MAIN, false);
        statusTextView.setText("متصل");
        statusGroup.addView(statusTextView);
        topBar.addView(statusGroup, new FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.START | Gravity.CENTER_VERTICAL));

        // Center: Mosque / City Title
        titleView = makeText(context, 24, COLOR_TEXT_MAIN, true);
        titleView.setText("مواقيت الصلاة");
        titleView.setGravity(Gravity.CENTER);
        topBar.addView(titleView, new FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        // Right: 3-line Hamburger Menu button (☰) for easy access to Settings
        menuButton = buildMenuButton(context, onMenuClick);
        topBar.addView(menuButton, new FrameLayout.LayoutParams(
                dp(48), dp(48), Gravity.END | Gravity.CENTER_VERTICAL));

        // 2. Hero section (Chourouk | Big Clock + Date + Countdown | Jumu'a)
        LinearLayout heroRow = new LinearLayout(context);
        heroRow.setOrientation(LinearLayout.HORIZONTAL);
        heroRow.setGravity(Gravity.CENTER_VERTICAL);
        heroRow.setPadding(padH, dp(8), padH, dp(16));
        root.addView(heroRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        // Left: Chourouk
        LinearLayout chouroukBox = buildSidePrayerBox(context, "الشروق");
        chouroukTimeView = (TextView) chouroukBox.getChildAt(1);
        heroRow.addView(chouroukBox, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        // Center: Clock Card + Countdown pill
        LinearLayout centerGroup = new LinearLayout(context);
        centerGroup.setOrientation(LinearLayout.VERTICAL);
        centerGroup.setGravity(Gravity.CENTER_HORIZONTAL);
        heroRow.addView(centerGroup, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2.0f));

        LinearLayout clockCard = new LinearLayout(context);
        clockCard.setOrientation(LinearLayout.VERTICAL);
        clockCard.setGravity(Gravity.CENTER);
        clockCard.setPadding(dp(36), dp(14), dp(36), dp(14));
        clockCard.setBackground(roundRect(COLOR_CLOCK_CARD, dp(18), Color.TRANSPARENT, 0));

        LinearLayout timeLine = new LinearLayout(context);
        timeLine.setOrientation(LinearLayout.HORIZONTAL);
        timeLine.setGravity(Gravity.CENTER);
        clockHoursMinutes = makeText(context, 72, COLOR_TEXT_MAIN, true);
        clockHoursMinutes.setText("00:00");
        clockHoursMinutes.setIncludeFontPadding(false);
        clockSeconds = makeText(context, 56, COLOR_TEXT_DIM, true);
        clockSeconds.setText(":00");
        clockSeconds.setIncludeFontPadding(false);
        timeLine.addView(clockHoursMinutes);
        timeLine.addView(clockSeconds);
        clockCard.addView(timeLine);

        dateView = makeText(context, 18, COLOR_TEXT_MAIN, true);
        dateView.setPadding(0, dp(4), 0, 0);
        dateView.setGravity(Gravity.CENTER);
        clockCard.addView(dateView);

        centerGroup.addView(clockCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        countdownView = makeText(context, 17, COLOR_TEXT_MAIN, true);
        countdownView.setPadding(dp(22), dp(8), dp(22), dp(8));
        countdownView.setBackground(roundRect(COLOR_CLOCK_CARD, dp(12), Color.TRANSPARENT, 0));
        LinearLayout.LayoutParams cdLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cdLp.topMargin = dp(-6);
        centerGroup.addView(countdownView, cdLp);

        // Right: Jumu'a
        LinearLayout jumuahBox = buildSidePrayerBox(context, "الجمعة");
        jumuahTimeView = (TextView) jumuahBox.getChildAt(1);
        heroRow.addView(jumuahBox, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        // 3. Prayer row (5 equal cards)
        LinearLayout cardsRow = new LinearLayout(context);
        cardsRow.setOrientation(LinearLayout.HORIZONTAL);
        cardsRow.setPadding(dp(24), dp(4), dp(24), dp(20));
        root.addView(cardsRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        String[] defaultNames = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
        String[] defaultIqamas = {"+20", "+15", "+15", "+5", "+15"};
        for (int i = 0; i < 5; i++) {
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setPadding(dp(12), dp(18), dp(12), dp(18));
            card.setBackground(roundRect(COLOR_CARD_DEFAULT, dp(16), Color.TRANSPARENT, 0));

            TextView nameTv = makeText(context, 20, COLOR_TEXT_MAIN, false);
            nameTv.setText(defaultNames[i]);
            nameTv.setGravity(Gravity.CENTER);

            TextView timeTv = makeText(context, 38, COLOR_TEXT_MAIN, true);
            timeTv.setText("--:--");
            timeTv.setGravity(Gravity.CENTER);
            timeTv.setIncludeFontPadding(false);
            timeTv.setPadding(0, dp(4), 0, dp(4));

            TextView iqamaTv = makeText(context, 18, COLOR_TEXT_MAIN, true);
            iqamaTv.setText(defaultIqamas[i]);
            iqamaTv.setGravity(Gravity.CENTER);

            card.addView(nameTv);
            card.addView(timeTv);
            card.addView(iqamaTv);

            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            cardLp.leftMargin = dp(8);
            cardLp.rightMargin = dp(8);
            cardsRow.addView(card, cardLp);

            prayerCards[i] = card;
            prayerNames[i] = nameTv;
            prayerTimes[i] = timeTv;
            prayerIqamas[i] = iqamaTv;
        }

        // 4. Footer bar with continuous scrolling Hadith & Adhkar ticker
        footerContainer = new FrameLayout(context);
        footerContainer.setBackgroundColor(COLOR_FOOTER);
        footerContainer.setClipChildren(true);
        footerContainer.setPadding(0, dp(12), 0, dp(12));
        root.addView(footerContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        tickerTextView = makeText(context, 17, COLOR_GOLD, true);
        tickerTextView.setSingleLine(true);
        tickerTextView.setMaxLines(1);
        tickerTextView.setTextDirection(View.TEXT_DIRECTION_RTL);
        tickerTextView.setText(buildTickerLine(tickerItems));
        footerContainer.addView(tickerTextView, new FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Gravity.START));

        footerContainer.post(this::restartTicker);

        // 5. Post-prayer Adhkar overlay (hidden until startAdhkarMode() is called)
        adhkarOverlay = new LinearLayout(context);
        adhkarOverlay.setOrientation(LinearLayout.VERTICAL);
        adhkarOverlay.setGravity(Gravity.CENTER);
        adhkarOverlay.setPadding(dp(44), dp(32), dp(44), dp(32));
        adhkarOverlay.setBackground(roundRect(Color.parseColor("#EC160B2B"), dp(24), COLOR_GOLD, dp(2)));
        adhkarOverlay.setVisibility(View.GONE);

        adhkarTitleView = makeText(context, 24, COLOR_GOLD, true);
        adhkarTitleView.setGravity(Gravity.CENTER);
        adhkarTitleView.setPadding(0, 0, 0, dp(18));

        adhkarBodyView = makeText(context, 30, COLOR_TEXT_MAIN, true);
        adhkarBodyView.setGravity(Gravity.CENTER);
        adhkarBodyView.setLineSpacing(dp(8), 1.15f);
        adhkarBodyView.setTextDirection(View.TEXT_DIRECTION_RTL);

        adhkarCounterView = makeText(context, 15, COLOR_TEXT_DIM, false);
        adhkarCounterView.setGravity(Gravity.CENTER);
        adhkarCounterView.setPadding(0, dp(20), 0, 0);

        adhkarOverlay.addView(adhkarTitleView);
        adhkarOverlay.addView(adhkarBodyView);
        adhkarOverlay.addView(adhkarCounterView);

        LayoutParams overlayLp = new LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        overlayLp.setMargins(dp(72), dp(64), dp(72), dp(64));
        addView(adhkarOverlay, overlayLp);
    }

    public View getMenuButton() {
        return menuButton;
    }

    public void setHeader(String title, String statusLabel, boolean isOnline) {
        titleView.setText(title);
        statusTextView.setText(statusLabel);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(isOnline ? COLOR_ONLINE : Color.parseColor("#FF6B6B"));
        statusDot.setBackground(dotBg);
    }

    public void setClock(String hhMm, String ss, String dateText, String countdownText) {
        clockHoursMinutes.setText(hhMm);
        clockSeconds.setText(":" + ss);
        dateView.setText(dateText);
        countdownView.setText(countdownText);
    }

    public void setSideTimes(String chourouk, String jumuah) {
        chouroukTimeView.setText(chourouk);
        jumuahTimeView.setText(jumuah);
    }

    public void setPrayers(String[] names, String[] times, String[] iqamas, int nextPrayerIndex) {
        for (int i = 0; i < 5; i++) {
            if (names != null && i < names.length) prayerNames[i].setText(names[i]);
            if (times != null && i < times.length) prayerTimes[i].setText(times[i]);
            if (iqamas != null && i < iqamas.length) prayerIqamas[i].setText(iqamas[i]);
            boolean active = (i == nextPrayerIndex);
            prayerCards[i].setBackground(roundRect(
                    active ? COLOR_CARD_ACTIVE : COLOR_CARD_DEFAULT,
                    dp(16),
                    active ? COLOR_CARD_ACTIVE_STROKE : Color.TRANSPARENT,
                    active ? dp(2) : 0));
        }
    }

    public void setFooterText(String text) {
        setTickerMessages(new String[]{text});
    }

    public void setTickerEnabled(boolean enabled) {
        this.tickerEnabled = enabled;
        footerContainer.setVisibility(enabled ? View.VISIBLE : View.GONE);
        if (enabled) {
            footerContainer.post(this::restartTicker);
        } else {
            stopTicker();
        }
    }

    public void setTickerMessages(String[] messages) {
        if (messages == null || messages.length == 0) {
            this.tickerItems = DEFAULT_TICKER_ITEMS;
        } else {
            this.tickerItems = messages;
        }
        tickerTextView.setText(buildTickerLine(this.tickerItems));
        footerContainer.post(this::restartTicker);
    }

    public void setTickerSpeedMs(long durationMs) {
        this.tickerDurationMs = Math.max(8_000L, durationMs);
        footerContainer.post(this::restartTicker);
    }

    public void setAdhkarItems(String[][] items) {
        if (items != null && items.length > 0) {
            this.adhkarItems = items;
            this.adhkarIndex = 0;
            if (adhkarActive) showCurrentAdhkar();
        }
    }

    /** Starts rotating post-prayer adhkar continuously until stopAdhkarMode() is called. */
    public void startAdhkarMode() {
        startAdhkarMode(0);
    }

    /**
     * Shows the post-prayer adhkar overlay rotating every 15 seconds.
     *
     * @param durationMinutes auto-hide after this many minutes (0 = stay visible until stopped)
     */
    public void startAdhkarMode(int durationMinutes) {
        if (adhkarItems.length == 0) return;
        adhkarActive = true;
        adhkarIndex = 0;
        showCurrentAdhkar();
        adhkarOverlay.setVisibility(View.VISIBLE);
        adhkarOverlay.setAlpha(0f);
        adhkarOverlay.animate().alpha(1f).setDuration(400).start();

        handler.removeCallbacks(rotateAdhkarTask);
        handler.removeCallbacks(stopAdhkarTask);
        handler.postDelayed(rotateAdhkarTask, adhkarIntervalMs);
        if (durationMinutes > 0) {
            handler.postDelayed(stopAdhkarTask, durationMinutes * 60_000L);
        }
    }

    public void stopAdhkarMode() {
        adhkarActive = false;
        handler.removeCallbacks(rotateAdhkarTask);
        handler.removeCallbacks(stopAdhkarTask);
        adhkarOverlay.animate().alpha(0f).setDuration(300)
                .withEndAction(() -> {
                    if (!adhkarActive) adhkarOverlay.setVisibility(View.GONE);
                }).start();
    }

    public boolean isAdhkarMode() {
        return adhkarActive;
    }

    private void showCurrentAdhkar() {
        String[] entry = adhkarItems[adhkarIndex];
        adhkarTitleView.setText(entry[0]);
        adhkarBodyView.setText(entry[1]);
        adhkarCounterView.setText((adhkarIndex + 1) + " / " + adhkarItems.length);
    }

    private void restartTicker() {
        stopTicker();
        if (!tickerEnabled || footerContainer.getWidth() == 0) return;

        tickerTextView.measure(
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        float textWidth = tickerTextView.getMeasuredWidth();
        float containerWidth = footerContainer.getWidth();
        if (textWidth <= 0) return;

        // Scroll Arabic text smoothly from right edge to past left edge
        tickerAnimator = ObjectAnimator.ofFloat(
                tickerTextView,
                View.TRANSLATION_X,
                containerWidth,
                -textWidth);
        tickerAnimator.setDuration(tickerDurationMs);
        tickerAnimator.setInterpolator(new LinearInterpolator());
        tickerAnimator.setRepeatCount(ValueAnimator.INFINITE);
        tickerAnimator.setRepeatMode(ValueAnimator.RESTART);
        tickerAnimator.start();
    }

    private void stopTicker() {
        if (tickerAnimator != null) {
            tickerAnimator.cancel();
            tickerAnimator = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopTicker();
        handler.removeCallbacksAndMessages(null);
        super.onDetachedFromWindow();
    }

    private String buildTickerLine(String[] items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.length; i++) {
            if (i > 0) sb.append("     ✦     ");
            sb.append(items[i]);
        }
        return sb.toString();
    }

    private LinearLayout buildSidePrayerBox(Context context, String label) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView name = makeText(context, 22, COLOR_TEXT_MAIN, true);
        name.setText(label);
        name.setGravity(Gravity.CENTER);
        TextView time = makeText(context, 34, COLOR_TEXT_MAIN, true);
        time.setText("--:--");
        time.setGravity(Gravity.CENTER);
        time.setPadding(0, dp(4), 0, 0);
        box.addView(name);
        box.addView(time);
        return box;
    }

    private View buildMenuButton(Context context, Runnable onMenuClick) {
        LinearLayout btn = new LinearLayout(context);
        btn.setOrientation(LinearLayout.VERTICAL);
        btn.setGravity(Gravity.CENTER);
        btn.setFocusable(true);
        btn.setClickable(true);
        btn.setContentDescription("الإعدادات");
        btn.setBackground(roundRect(Color.TRANSPARENT, dp(10), Color.TRANSPARENT, 0));

        for (int i = 0; i < 3; i++) {
            View bar = new View(context);
            bar.setBackground(roundRect(COLOR_TEXT_MAIN, dp(2), Color.TRANSPARENT, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(26), dp(3));
            if (i < 2) lp.bottomMargin = dp(5);
            btn.addView(bar, lp);
        }

        btn.setOnFocusChangeListener((v, hasFocus) -> v.setBackground(roundRect(
                hasFocus ? Color.parseColor("#55FFFFFF") : Color.TRANSPARENT,
                dp(10),
                hasFocus ? COLOR_TEXT_MAIN : Color.TRANSPARENT,
                hasFocus ? dp(2) : 0)));

        btn.setOnClickListener(v -> {
            if (onMenuClick != null) onMenuClick.run();
        });
        return btn;
    }

    private TextView makeText(Context context, int sp, int color, boolean bold) {
        TextView tv = new TextView(context);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return tv;
    }

    private GradientDrawable roundRect(int fill, int radiusPx, int strokeColor, int strokePx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    private static final class StarryBackgroundView extends View {
        private final Paint bgPaint = new Paint();
        private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float[][] stars;

        StarryBackgroundView(Context context) {
            super(context);
            starPaint.setColor(Color.WHITE);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            bgPaint.setShader(new LinearGradient(
                    0, 0, 0, h,
                    new int[]{COLOR_BG_TOP, COLOR_BG_MID, COLOR_BG_BOTTOM},
                    new float[]{0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP));

            Random rnd = new Random(1448);
            stars = new float[28][4];
            for (int i = 0; i < stars.length; i++) {
                stars[i][0] = rnd.nextFloat() * w;
                stars[i][1] = rnd.nextFloat() * (h * 0.85f);
                stars[i][2] = 1.5f + rnd.nextFloat() * 2.5f;
                stars[i][3] = 80f + rnd.nextFloat() * 140f;
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawRect(0, 0, getWidth(), getHeight(), bgPaint);
            if (stars == null) return;
            for (float[] s : stars) {
                starPaint.setAlpha((int) s[3]);
                canvas.drawCircle(s[0], s[1], s[2], starPaint);
            }
        }
    }
}