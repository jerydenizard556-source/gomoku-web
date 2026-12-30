package com.flashdengames.adtest;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.UUID;

/** Diagnostic build only. Simulates state transitions WITHOUT collecting revenue. */
public final class AdTestActivity extends Activity {
    private static final PostMatchAdGate PROCESS_GATE = new PostMatchAdGate();
    private FlashAdsController ads;
    private TextView sdkStatus, state;
    private Button finish, exit, privacy;
    private String series;
    private boolean completed;
    private PostMatchAdGate.Entitlement entitlement = PostMatchAdGate.Entitlement.UNKNOWN;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(Color.rgb(10, 21, 38));
        getWindow().setNavigationBarColor(Color.rgb(10, 21, 38));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(10, 21, 38));
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int p = (int)(getResources().getDisplayMetrics().density * 24);
        panel.setPadding(p, p, p, p);
        scroll.addView(panel);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            scroll.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
        }
        text(panel, "FLASH DEN GAMES", 24, Color.rgb(222, 184, 84));
        text(panel, "AdMob • Tès entegrasyon", 19, Color.WHITE);
        text(panel, "Anons tès Google sèlman. Sa a pa vèsyon piblik jwèt la.", 14, 0xffacbcd0);
        sdkStatus = text(panel, "AdMob poko pare.", 15, 0xffc8d6e9);
        state = text(panel, "Chwazi yon kont pou tès.", 16, 0xffe8edf5);
        Button free = button(panel, "Kont gratis (tès)");
        Button premium = button(panel, "Kont Premium (tès)");
        Button unknown = button(panel, "Estati enkoni (tès)");
        Button start = button(panel, "Kòmanse yon seri tès");
        finish = button(panel, "Fini seri tès la");
        exit = button(panel, "Retounen nan meni an");
        privacy = button(panel, "Paramèt konfidansyalite");
        privacy.setVisibility(View.GONE);
        finish.setEnabled(false);
        exit.setEnabled(false);
        setContentView(scroll);

        ads = new FlashAdsController(this, new FlashAdsController.Listener() {
            @Override public void onStatus(String message) { sdkStatus.setText(message); }
            @Override public void onPrivacyOptions(boolean required) {
                privacy.setVisibility(required ? View.VISIBLE : View.GONE);
            }
        }, PROCESS_GATE);
        free.setOnClickListener(v -> changePlan(PostMatchAdGate.Entitlement.FREE));
        premium.setOnClickListener(v -> changePlan(PostMatchAdGate.Entitlement.PREMIUM));
        unknown.setOnClickListener(v -> changePlan(PostMatchAdGate.Entitlement.UNKNOWN));
        start.setOnClickListener(v -> {
            if (series != null) return;
            series = UUID.randomUUID().toString();
            completed = false;
            finish.setEnabled(true);
            exit.setEnabled(false);
            state.setText("Match tès ap jwe. Okenn piblisite pa dwe parèt.");
            ads.preload();
        });
        finish.setOnClickListener(v -> {
            if (series == null || completed) return;
            completed = true;
            finish.setEnabled(false);
            exit.setEnabled(true);
            state.setText("Rezilta final. Poko gen piblisite jiskaske ou retounen nan meni.");
        });
        exit.setOnClickListener(v -> {
            if (series == null || !completed) return;
            String id = series;
            series = null;
            completed = false;
            finish.setEnabled(false);
            exit.setEnabled(false);
            state.setText("Meni jwèt tès la.");
            PostMatchAdGate.Decision result = ads.onCompletedMatchExit(id,
                    true, true, false, false, false);
            state.setText("Meni jwèt tès la. Règ piblisite: " + result.name());
        });
        privacy.setOnClickListener(v -> ads.showPrivacyOptions());
        ads.startConsentCheck();
    }

    // These manual switches are only for diagnostic testing; never use them for real accounts.
    private void changePlan(PostMatchAdGate.Entitlement plan) {
        if (series != null) {
            state.setText("Fini seri tès la anvan ou chanje kont.");
            return;
        }
        entitlement = plan;
        ads.setVerifiedEntitlement(entitlement);
        state.setText("Kont pou tès: " + entitlement.name());
    }

    private TextView text(LinearLayout panel, String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(0, 0, 0, 16);
        panel.addView(t);
        return t;
    }
    private Button button(LinearLayout panel, String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        panel.addView(b);
        return b;
    }
    @Override protected void onResume() { super.onResume(); if (ads != null) ads.onResume(); }
    @Override protected void onPause() { if (ads != null) ads.onPause(); super.onPause(); }
    @Override protected void onDestroy() { if (ads != null) ads.close(); super.onDestroy(); }
}
