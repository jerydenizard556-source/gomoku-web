package com.flashdengames.adtest;

import android.app.Activity;
import android.os.SystemClock;

import com.google.android.libraries.ads.mobile.sdk.MobileAds;
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig;
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback;
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest;
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError;
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError;
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd;
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

/** Native AdMob controller using Google Mobile Ads Next-Gen and UMP.
 *  Host calls public methods from the main thread. Unknown/Premium never request or show ads.
 */
public final class FlashAdsController {
    public interface Listener {
        void onStatus(String status);
        void onPrivacyOptions(boolean required);
    }

    private static final long AD_MAX_AGE_MS = 45 * 60_000L;
    private final Activity activity;
    private final Listener listener;
    private final ConsentInformation consent;
    private final PostMatchAdGate gate;
    private PostMatchAdGate.Entitlement entitlement = PostMatchAdGate.Entitlement.UNKNOWN;
    private InterstitialAd readyAd;
    private long loadedAt = 0;
    private boolean started, consentReady, initializing, initialized, loading, showing, resumed, closed;
    private int generation;

    public FlashAdsController(Activity activity, Listener listener, PostMatchAdGate gate) {
        this.activity = activity;
        this.listener = listener;
        this.gate = gate;
        this.consent = UserMessagingPlatform.getConsentInformation(activity);
    }

    public void startConsentCheck() {
        if (closed || started) return;
        started = true;
        consentReady = false;
        listener.onStatus("Ap verifye konsantman piblisite...");
        try {
            consent.requestConsentInfoUpdate(activity,
                new ConsentRequestParameters.Builder().build(),
                () -> onUi(() -> {
                    if (closed) return;
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity,
                        error -> onUi(() -> {
                            if (closed) return;
                            consentReady = error == null && consent.canRequestAds();
                            publishPrivacyOption();
                            if (consentReady) maybeInitialize();
                            else listener.onStatus("Piblisite bloke: konsantman pa konfime.");
                        }));
                }),
                error -> onUi(() -> {
                    if (closed) return;
                    consentReady = false; // fail closed rather than guessing user's consent
                    publishPrivacyOption();
                    listener.onStatus("Konsantman pa disponib; jwèt la ka kontinye.");
                }));
        } catch (RuntimeException e) {
            consentReady = false;
            listener.onStatus("Konsantman pa disponib; jwèt la ka kontinye.");
        }
    }

    private void onUi(Runnable r) { activity.runOnUiThread(r); }

    private void publishPrivacyOption() {
        listener.onPrivacyOptions(consent.getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED);
    }

    public void showPrivacyOptions() {
        if (closed || !resumed || showing || consent.getPrivacyOptionsRequirementStatus()
                != ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED) return;
        consentReady = false;
        invalidateAd();
        UserMessagingPlatform.showPrivacyOptionsForm(activity, error -> onUi(() -> {
            if (closed) return;
            consentReady = error == null && consent.canRequestAds();
            publishPrivacyOption();
            if (consentReady) maybeInitialize();
        }));
    }

    public void setVerifiedEntitlement(PostMatchAdGate.Entitlement value) {
        if (closed || value == entitlement) return;
        entitlement = value == null ? PostMatchAdGate.Entitlement.UNKNOWN : value;
        invalidateAd();
        gate.resetSession();
        if (entitlement == PostMatchAdGate.Entitlement.FREE) maybeInitialize();
        else listener.onStatus("Piblisite dezaktive pou kont sa a.");
    }

    public void onResume() {
        resumed = true;
        maybeInitialize();
    }
    public void onPause() { resumed = false; }

    private boolean eligible() {
        return !closed && consentReady && consent.canRequestAds()
                && entitlement == PostMatchAdGate.Entitlement.FREE;
    }

    private void invalidateAd() {
        generation++;
        readyAd = null;
        loadedAt = 0;
        loading = false;
    }

    private void maybeInitialize() {
        if (!eligible()) return;
        if (initialized) { preload(); return; }
        if (initializing) return;
        initializing = true;
        final android.content.Context appContext = activity.getApplicationContext();
        new Thread(() -> {
            try {
                MobileAds.initialize(appContext,
                    new InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).build(),
                    status -> onUi(() -> {
                        if (closed) return;
                        initializing = false;
                        initialized = true;
                        preload();
                    }));
            } catch (RuntimeException e) {
                onUi(() -> {
                    if (closed) return;
                    initializing = false;
                    listener.onStatus("SDK piblisite pa disponib; jwèt la kontinye.");
                });
            }
        }, "flash-admob-init").start();
    }

    private boolean adIsFresh(long now) {
        return readyAd != null && now >= loadedAt && now - loadedAt < AD_MAX_AGE_MS;
    }

    public void preload() {
        if (!eligible() || !initialized || loading || showing || !resumed) return;
        if (adIsFresh(SystemClock.elapsedRealtime())) return;
        readyAd = null;
        loading = true;
        final int requestGeneration = generation;
        listener.onStatus("Ap chaje yon anons tès...");
        try {
            InterstitialAd.load(new AdRequest.Builder(BuildConfig.ADMOB_INTERSTITIAL_ID).build(),
                new AdLoadCallback<InterstitialAd>() {
                    @Override public void onAdLoaded(InterstitialAd ad) {
                        onUi(() -> {
                            if (closed || requestGeneration != generation) return;
                            loading = false;
                            if (!eligible()) return;
                            readyAd = ad;
                            loadedAt = SystemClock.elapsedRealtime();
                            listener.onStatus("Anons tès pare.");
                        });
                    }
                    @Override public void onAdFailedToLoad(LoadAdError error) {
                        onUi(() -> {
                            if (closed || requestGeneration != generation) return;
                            loading = false;
                            readyAd = null;
                            // No immediate retry loop. Continue without an ad.
                            listener.onStatus("Pa gen anons disponib; jwèt la kontinye.");
                        });
                    }
                });
        } catch (RuntimeException e) {
            loading = false;
            listener.onStatus("Anons pa disponib; jwèt la kontinye.");
        }
    }

    /** Result is already on screen; call only as the user exits a completed match back to the lobby. */
    public PostMatchAdGate.Decision onCompletedMatchExit(String seriesId, boolean finalResult,
            boolean returnedToLobby, boolean spectator, boolean moneyMatch, boolean rematchPending) {
        final long now = SystemClock.elapsedRealtime();
        boolean displayReady = eligible() && resumed && !showing
                && !activity.isFinishing() && !activity.isDestroyed()
                && activity.hasWindowFocus() && adIsFresh(now);
        PostMatchAdGate.Decision decision = gate.onExit(seriesId, finalResult, returnedToLobby,
                spectator, moneyMatch, rematchPending, entitlement, displayReady, now);
        if (decision != PostMatchAdGate.Decision.SHOW) {
            preload();
            return decision;
        }
        InterstitialAd current = readyAd;
        readyAd = null;
        showing = true;
        try {
            current.setAdEventCallback(new InterstitialAdEventCallback() {
                @Override public void onAdDismissedFullScreenContent() { onUi(() -> finishAd()); }
                @Override public void onAdFailedToShowFullScreenContent(FullScreenContentError error) {
                    onUi(() -> finishAd());
                }
            });
            current.show(activity);
        } catch (RuntimeException e) {
            finishAd();
        }
        return decision;
    }

    private void finishAd() {
        if (closed) return;
        showing = false;
        listener.onStatus("Tounen nan meni an.");
        preload();
    }

    public void close() {
        closed = true;
        resumed = false;
        invalidateAd();
    }
}
