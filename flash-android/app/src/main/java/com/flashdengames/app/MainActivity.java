package com.flashdengames.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.WindowInsets;
import androidx.webkit.WebViewAssetLoader;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

/** The first internal-test edition deliberately contains only bundled, free, local games.
 * It cannot open the commercial website or use its wallet, accounts, server or payout APIs. */
public final class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String ENTRY = "https://" + HOST + "/assets/index.html";
    private static final PostMatchAdGate PROCESS_GATE = new PostMatchAdGate();
    private WebView web;
    private FlashAdsController ads;
    private boolean active, privacyRequired;
    private String status = "";
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(9, 16, 30));
        getWindow().setNavigationBarColor(Color.rgb(9, 16, 30));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(9,16,30));
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            web.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
        }
        WebSettings w = web.getSettings();
        w.setJavaScriptEnabled(true);
        w.setDomStorageEnabled(true);
        w.setAllowFileAccess(false);
        w.setAllowContentAccess(false);
        w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        w.setJavaScriptCanOpenWindowsAutomatically(false);
        w.setSupportMultipleWindows(false);
        WebView.setWebContentsDebuggingEnabled(false);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !ENTRY.equals(r.getUrl().toString());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("https".equals(u.getScheme()) && HOST.equals(u.getHost())
                        && u.getPort() == -1 && u.getPath() != null && u.getPath().startsWith("/assets/")) {
                    WebResourceResponse response = loader.shouldInterceptRequest(u);
                    if (response != null) return response;
                }
                return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",
                    java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
            }
            @Override public void onPageFinished(WebView v, String url) {
                if (ENTRY.equals(url)) { pushStatus(); }
            }
        });
        ads = new FlashAdsController(this,new FlashAdsController.Listener() {
            @Override public void onStatus(String m) { status=m; pushStatus(); }
            @Override public void onPrivacyOptions(boolean required) { privacyRequired=required; pushStatus(); }
        },PROCESS_GATE);
        // There are no logins, subscriptions or paid accounts in this local test edition.
        // Future connected hosts must replace this with a server-verified entitlement.
        ads.setVerifiedEntitlement(PostMatchAdGate.Entitlement.FREE);
        web.addJavascriptInterface(new LocalGameBridge(),"FlashNative");
        setContentView(web);
        web.loadUrl(ENTRY);
        ads.startConsentCheck();
    }
    private void pushStatus() {
        if (web == null) return;
        String encoded=org.json.JSONObject.quote(status);
        web.evaluateJavascript("window.FlashHost && window.FlashHost.adStatus("+encoded+","+privacyRequired+");",null);
    }
    private boolean trustedLocalPage() { return active && web != null && ENTRY.equals(web.getUrl()); }
    private final class LocalGameBridge {
        @JavascriptInterface public void preload() {
            runOnUiThread(() -> { if (trustedLocalPage()) ads.preload(); });
        }
        @JavascriptInterface public void privacy() {
            runOnUiThread(() -> { if (trustedLocalPage()) ads.showPrivacyOptions(); });
        }
        @JavascriptInterface public void completedExit(String id) {
            if (id == null || !id.matches("[A-Za-z0-9_-]{16,96}")) return;
            runOnUiThread(() -> { if (trustedLocalPage())
                ads.onCompletedMatchExit(id,true,true,false,false,false); });
        }
    }
    @Override protected void onResume() { super.onResume(); active=true; if(web!=null)web.onResume(); if(ads!=null)ads.onResume(); }
    @Override protected void onPause() { active=false; if(ads!=null)ads.onPause(); if(web!=null){web.evaluateJavascript("window.FlashHost && window.FlashHost.pause()",null);web.onPause();} super.onPause(); }
    @Override public void onBackPressed() {
        if(web==null){super.onBackPressed();return;}
        web.evaluateJavascript("window.FlashHost ? window.FlashHost.back() : false",value -> {
            if (!"true".equals(value)) super.onBackPressed();
        });
    }
    @Override protected void onDestroy() {
        if(ads!=null)ads.close();
        if(web!=null){web.removeJavascriptInterface("FlashNative");web.stopLoading();web.destroy();web=null;}
        super.onDestroy();
    }
}
