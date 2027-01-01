package com.flashdengames.app;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Collections;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/**
 * Android free-play internal test using packaged, pinned Flash UI.
 * The actual Flash game server is used; payment pages and SDK are excluded.
 * No changes to production website or payment APIs; no ad requests in this build.
 */
public final class MainActivity extends Activity {
    private static final int MEDIA = 101, PICK = 102;
    private WebView web;
    private LinearLayout errorPanel;
    private PermissionRequest mediaRequest;
    private ValueCallback<Uri[]> fileCallback;
    private String retryUrl = OriginPolicy.ENTRY;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(9,16,30));
        getWindow().setNavigationBarColor(Color.rgb(9,16,30));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(9,16,30));
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return insets;
            });
        }
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(9,16,30));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        WebView.setWebContentsDebuggingEnabled(false);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return r.isForMainFrame() && !OriginPolicy.entry(r.getUrl().toString());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String url=r.getUrl().toString();
                String file=OriginPolicy.asset(url,r.getMethod());
                if(file!=null){
                    try{
                        InputStream stream=getAssets().open("web/"+file);
                        return new WebResourceResponse(OriginPolicy.mime(file),
                            file.endsWith(".webp")?null:"UTF-8",stream);
                    } catch(java.io.IOException ex){return blocked(404,"Missing asset");}
                }
                // Only read-only membership status, AI eligibility endpoint and public avatar images.
                if(!r.isForMainFrame() && OriginPolicy.remote(url,r.getMethod()))return null;
                return blocked(403,"Blocked");
            }
            @Override public void onPageStarted(WebView v,String url,android.graphics.Bitmap icon) {
                if(OriginPolicy.entry(url)) { retryUrl=url; errorPanel.setVisibility(View.GONE); }
                if(mediaRequest!=null && !OriginPolicy.entry(url)) denyMedia();
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e) {
                if(r.isForMainFrame() && OriginPolicy.entry(r.getUrl().toString())) {
                    android.util.Log.w("FlashPreviewNetwork","Main-frame WebView error code="+e.getErrorCode()+" description="+e.getDescription());
                    showConnectionError(r.getUrl().toString());
                }
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e) {
                if(r.isForMainFrame() && e.getStatusCode()>=500 && OriginPolicy.entry(r.getUrl().toString())) {
                    android.util.Log.w("FlashPreviewNetwork","Main-frame server status="+e.getStatusCode());
                    showConnectionError(r.getUrl().toString());
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                runOnUiThread(() -> requestMedia(r));
            }
            @Override public void onPermissionRequestCanceled(PermissionRequest r) {
                if(mediaRequest==r) mediaRequest=null;
            }
            @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p) {
                if(!OriginPolicy.entry(v.getUrl())) { c.onReceiveValue(null); return true; }
                if(fileCallback!=null) fileCallback.onReceiveValue(null);
                fileCallback=c;
                try {
                    startActivityForResult(p.createIntent(),PICK);
                } catch(ActivityNotFoundException | SecurityException e) {
                    fileCallback.onReceiveValue(null); fileCallback=null;
                    toast("Pa gen selektè fichye disponib.");
                }
                return true;
            }
        });
        root.addView(web,new FrameLayout.LayoutParams(-1,-1));
        errorPanel = new LinearLayout(this);
        errorPanel.setOrientation(LinearLayout.VERTICAL);
        errorPanel.setGravity(Gravity.CENTER);
        errorPanel.setPadding(36,36,36,36);
        errorPanel.setBackgroundColor(Color.rgb(9,16,30));
        TextView msg=new TextView(this);
        msg.setText("Flash pa ka louvri paj sa a. Eseye ankò.");
        msg.setTextColor(Color.WHITE);
        msg.setGravity(Gravity.CENTER);
        msg.setTextSize(18);
        Button retry=new Button(this);
        retry.setText("Eseye ankò");
        retry.setOnClickListener(v->{errorPanel.setVisibility(View.GONE);web.loadUrl(retryUrl);});
        errorPanel.addView(msg,new LinearLayout.LayoutParams(-1,-2));
        errorPanel.addView(retry,new LinearLayout.LayoutParams(-2,-2));
        errorPanel.setVisibility(View.GONE);
        root.addView(errorPanel,new FrameLayout.LayoutParams(-1,-1));
        setContentView(root);
        if(b==null || web.restoreState(b)==null || !OriginPolicy.entry(web.getUrl())) web.loadUrl(OriginPolicy.ENTRY);
    }

    private WebResourceResponse blocked(int status,String reason) {
        return new WebResourceResponse("text/plain","UTF-8",status,reason,
            Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
    }
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    private void showConnectionError(String url) {
        if(OriginPolicy.entry(url)) retryUrl=url;
        errorPanel.setVisibility(View.VISIBLE);
    }
    private void denyMedia() {
        if(mediaRequest!=null){mediaRequest.deny();mediaRequest=null;}
    }
    private void requestMedia(PermissionRequest request) {
        if(isFinishing() || web==null || !OriginPolicy.entry(web.getUrl())
                || !OriginPolicy.origin(request.getOrigin().toString())) { request.deny();return; }
        if(mediaRequest!=null) { request.deny();return; }
        mediaRequest=request;
        List<String> needed=new ArrayList<>();
        for(String resource:request.getResources()) {
            String permission = null;
            if(PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) permission=Manifest.permission.CAMERA;
            if(PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) permission=Manifest.permission.RECORD_AUDIO;
            if(permission!=null && checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED
                    && !needed.contains(permission)) needed.add(permission);
        }
        if(needed.isEmpty()) completeMedia();
        else requestPermissions(needed.toArray(new String[0]),MEDIA);
    }
    private void completeMedia() {
        PermissionRequest r=mediaRequest;
        mediaRequest=null;
        if(r==null)return;
        if(isFinishing() || web==null || !OriginPolicy.entry(web.getUrl())
                || !OriginPolicy.origin(r.getOrigin().toString())) {r.deny();return;}
        List<String> allowed = new ArrayList<>();
        for(String res:r.getResources()) {
            if(PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(res) &&
                    checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED) allowed.add(res);
            else if(PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(res) &&
                    checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) allowed.add(res);
        }
        if(allowed.isEmpty()) r.deny(); else r.grant(allowed.toArray(new String[0]));
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==MEDIA)completeMedia();
    }
    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if(code!=PICK || fileCallback==null)return;
        Uri[] selected = WebChromeClient.FileChooserParams.parseResult(result,data);
        if(selected!=null) {
            List<Uri> safe=new ArrayList<>();
            for(Uri uri:selected)if(uri!=null && "content".equals(uri.getScheme()))safe.add(uri);
            selected=safe.isEmpty()?null:safe.toArray(new Uri[0]);
        }
        fileCallback.onReceiveValue(selected);fileCallback=null;
    }
    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);if(web!=null)web.saveState(b);
    }
    @Override protected void onResume() {super.onResume();if(web!=null)web.onResume();}
    @Override protected void onPause() {if(web!=null)web.onPause();CookieManager.getInstance().flush();super.onPause();}
    @Override public void onBackPressed() {
        // Public Flash screens use in-page navigation, not browser history.
        // Delegate only to the page's own existing Back button on the verified origin.
        final WebView current=web;
        if(current==null || !OriginPolicy.entry(current.getUrl())) { browserBack(); return; }
        current.evaluateJavascript("(function(){var b=document.querySelector('#accountScreen.active #accountBack,#aboutScreen.active #aboutBack,#onlineScreen.active #onlineBack,#waitingRoomScreen.active #waitingBack,#spectatorScreen.active #spectatorBack,#rankingScreen.active #rankingBack,#profileScreen.active #profileBack,#premiumScreen.active #premiumBack,#settingsScreen.active #settingsBack,#robotScreen.active #robotBack,#localScreen.active #localBack,#mrjGamesScreen.active #mrjgBackTop,#championshipScreen.active #championshipBack,#flashSupportScreen.active #flashSupportBack');"
                +"if(document.querySelector('#onlineGameScreen.active'))return true;if(b && b.getClientRects().length){b.click();return true;}return false;})()", value -> {
            if(web!=current || isFinishing() || isDestroyed())return;
            if(!"true".equals(value))browserBack();
        });
    }
    private void browserBack() {
        if(web!=null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        denyMedia();
        if(fileCallback!=null){fileCallback.onReceiveValue(null);fileCallback=null;}
        if(web!=null){web.stopLoading();web.destroy();web=null;}
        super.onDestroy();
    }
}
