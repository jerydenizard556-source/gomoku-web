package com.flashdengames.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Private QA: exercise the bundled current Flash UI on an Android WebView.
 * The test never submits credentials, creates an account, enters a match or pays. */
public final class PlaySmokeInstrumentation extends Instrumentation {
    private Activity activity;
    private WebView web;
    private final List<String> passed=new ArrayList<>();
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
    @Override public void onStart() {
        Bundle report=new Bundle();
        int code=Activity.RESULT_CANCELED;
        try {
            Intent intent=new Intent(getTargetContext(),MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity=startActivitySync(intent);
            runOnMainSync(()->web=findWebView(activity.getWindow().getDecorView()));
            require(web!=null,"Android WebView absent");
            // Retry once via the actual native retry button if the first connection fails.
            try {
                await("Landing screen","document.readyState==='complete' && document.querySelector('#landingScreen.active')!==null && document.querySelectorAll('#landingScreen .fp-card').length>=12",45);
            } catch(AssertionError first) {
                runOnMainSync(()->{
                    android.widget.Button retry=findVisibleRetry(activity.getWindow().getDecorView());
                    if(retry!=null)retry.performClick();
                });
                await("Landing screen after retry","document.readyState==='complete' && document.querySelector('#landingScreen.active')!==null && document.querySelectorAll('#landingScreen .fp-card').length>=12",45);
            }
            await("Owned local origin","location.href==='https://mrjerygomoku.vercel.app/index.html'",5);
            await("Mobile layout","innerWidth<=600 && document.documentElement.scrollWidth<=innerWidth+4",10);
            record("Bundled production landing, game catalog and mobile width");
            screenshot("flash-preview-screen.jpg");

            click("#languageButton"); click("#languageMenu [data-lang='en']");
            await("English language","document.querySelector('#currentLanguage').textContent.trim()==='English' && /Your universe/i.test(document.querySelector('#landingScreen h1').textContent)",12);
            // Use the actual language switcher, not a test-only setting.
            click("#languageButton");click("#languageMenu [data-lang='ht']");
            await("Haitian Creole language","document.querySelector('#currentLanguage').textContent.includes('Kreyòl') && /Linivè/i.test(document.querySelector('#landingScreen h1').textContent)",12);
            record("Public language switching EN/HT");

            click("#landingAboutBtn");
            await("About screen",active("aboutScreen"),10);
            nativeBack();
            await("Native back from About",active("landingScreen"),10);
            record("About and Android Back");

            click("#landingRegisterBtn");
            await("Registration form",active("accountScreen")+" && "+visible("#registerPanel")+" && document.querySelector('#registerAdultConfirmed').required===true",10);
            require("true".equals(js("document.querySelector('#registerEmail').type==='email' && document.querySelector('#registerPassword').type==='password'")),"Registration inputs");
            nativeBack();
            await("Native back from registration",active("landingScreen"),10);
            record("Registration and 18+ checkbox present; no submission");

            click("#landingLoginBtn");
            await("Login screen",active("accountScreen")+" && "+visible("#loginPanel"),10);
            require("true".equals(js("document.querySelector('#loginPassword').type==='password'")),"Login password field");
            screenshot("flash-preview-login.jpg");
            click("#forgotPasswordBtn");
            await("Password reset form",visible("#passwordResetPanel")+" && "+visible("#resetEmail"),10);
            click("#resetBackLoginBtn");
            await("Back to login after password reset",visible("#loginPanel"),10);
            nativeBack();
            await("Native back from Login",active("landingScreen"),10);
            record("Login, reset form and Android Back; no credentials or email sent");

            PackageManager pm=getTargetContext().getPackageManager();
            String[] permissions=pm.getPackageInfo(getTargetContext().getPackageName(),PackageManager.GET_PERMISSIONS).requestedPermissions;
            List<String> manifest=Arrays.asList(permissions);
            require(manifest.contains("android.permission.CAMERA")&&manifest.contains("android.permission.RECORD_AUDIO"),"Camera and microphone permission declarations");
            require(getTargetContext().checkSelfPermission("android.permission.CAMERA")!=PackageManager.PERMISSION_GRANTED
                    &&getTargetContext().checkSelfPermission("android.permission.RECORD_AUDIO")!=PackageManager.PERMISSION_GRANTED,
                    "Camera/mic unexpectedly pre-granted");
            await("Secure media API","window.isSecureContext && typeof navigator.mediaDevices.getUserMedia==='function'",10);
            record("Secure media API and declared, non-pregranted camera/mic permissions; no stream started");

            // The test returns to the bundled home page without storing any account data.
            screenshot("flash-preview-final.jpg");
            require("true".equals(js("['walletScreen','flashParyajScreen','tournamentScreen','walletPremiumSubmit','walletPremiumMethod','walletPremiumPlan'].every(id=>!document.getElementById(id))")),"Restricted screens absent");
            record("Financial and external checkout screens absent");
            // Synthetic session and mocked status endpoint ONLY. No real network account or payment.
            require("true".equals(js("(function(){window.qaOldFetch=window.fetch;window.qaStatus={ok:true,premium:true,premium_type:'pro',expires_at:new Date(Date.now()+86400000).toISOString()};window.qaCalls=0;window.fetch=(url,opts)=>{if(url==='https://mr-jery-control-center.onrender.com/premium/my-status'){if(opts.method!=='GET'||opts.headers['X-Account-Token']!=='qa-token-no-production'||opts.redirect!=='error'||opts.credentials!=='omit')throw Error('Invalid membership request');window.qaCalls++;return Promise.resolve({ok:true,json:()=>Promise.resolve(window.qaStatus)});}return window.qaOldFetch(url,opts);};currentPlayerId=1;currentUsername='QA';accountToken='qa-token-no-production';accountConnected=true;showScreen('accountMenuScreen');return true;})()")),"Set isolated membership fixture");
            click("#premiumBtn");
            await("Premium route and active Pro",active("premiumScreen")+" && document.querySelector('#flashPremiumState').dataset.kind==='active' && document.querySelector('#flashPremiumPlan').textContent==='PRO' && window.qaCalls>0",10);
            require("true".equals(js("document.querySelector('#flashPremiumExpiry').textContent.length>10 && !document.querySelector('#flashPremiumDetails').hidden")),"Membership expiry displayed");
            screenshot("flash-preview-premium.jpg");
            js("window.qaStatus={ok:true,premium:false};true");
            click("#flashPremiumRefresh");
            await("Free account","document.querySelector('#flashPremiumState').dataset.kind==='free' && document.querySelector('#flashPremiumDetails').hidden",10);
            js("window.qaStatus={ok:true,premium:true,premium_type:'elite',expires_at:'2001-01-01T00:00:00Z'};true");
            click("#flashPremiumRefresh");
            await("Expired entitlement rejected","document.querySelector('#flashPremiumState').dataset.kind==='error' && document.querySelector('#flashPremiumDetails').hidden",10);
            js("window.qaStatus={ok:true,premium:true,premium_type:'starter',expires_at:new Date(Date.now()+86400000).toISOString()};true");
            click("#flashPremiumRefresh");
            await("Starter active","document.querySelector('#flashPremiumPlan').textContent==='STARTER'",10);
            nativeBack();
            await("Native back from Premium",active("accountMenuScreen"),10);
            js("(function(){accountConnected=false;currentPlayerId=null;currentUsername=null;accountToken=null;window.fetch=window.qaOldFetch;window.flashPremiumReset();showScreen('landingScreen');return true;})()");
            await("Membership cleared on logout","document.querySelector('#flashPremiumBadge').hidden && document.querySelector('#flashPremiumDetails').hidden",10);
            record("Premium read-only navigation, authenticated request shape, active plans, expiry, inactive state, invalid expiry rejection and logout clearing (mocked responses)");
            report.putString("flash_validation","PASS");
            code=Activity.RESULT_OK;
        } catch(Throwable e) {
            Log.e("FlashPreviewQA","Validation stopped",e);
            report.putString("flash_validation","FAIL");
            report.putString("failure",String.valueOf(e));
            try { screenshot("flash-preview-failure.jpg"); } catch(Throwable ignored){}
        } finally {
            report.putString("checks",String.join(" | ",passed));
            report.putString("limitations","No login submission, real match, camera stream, email or financial transaction tested.");
            finish(code,report);
        }
    }
    private void require(boolean ok,String message) { if(!ok)throw new AssertionError(message); }
    private void record(String message){passed.add(message);Log.i("FlashPreviewQA","PASS "+message);}
    private android.widget.Button findVisibleRetry(View v){
        if(v.getVisibility()!=View.VISIBLE)return null;
        if(v instanceof android.widget.Button && ((android.widget.Button)v).getText().toString().equals("Eseye ankò"))return (android.widget.Button)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){android.widget.Button b=findVisibleRetry(g.getChildAt(i));if(b!=null)return b;}}
        return null;
    }
    private WebView findWebView(View v){
        if(v instanceof WebView)return (WebView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){WebView found=findWebView(g.getChildAt(i));if(found!=null)return found;}}
        return null;
    }
    private String active(String id){return "document.querySelector('#"+id+".active')!==null";}
    private String visible(String selector){
        return "(function(){var e=document.querySelector("+org.json.JSONObject.quote(selector)+");return !!(e&&e.getClientRects().length&&getComputedStyle(e).visibility!=='hidden');})()";
    }
    private String js(String expression)throws Exception {
        CountDownLatch latch=new CountDownLatch(1);
        AtomicReference<String> result=new AtomicReference<>();
        runOnMainSync(()->web.evaluateJavascript(expression,s->{result.set(s);latch.countDown();}));
        require(latch.await(7,TimeUnit.SECONDS),"WebView JavaScript response timed out");
        return result.get();
    }
    private void await(String label,String condition,int seconds)throws Exception {
        long until=SystemClock.uptimeMillis()+seconds*1000L;
        do {if("true".equals(js("(function(){try{return Boolean("+condition+");}catch(e){return false;}})()")))return;
            SystemClock.sleep(250);
        }while(SystemClock.uptimeMillis()<until);
        throw new AssertionError(label+" not verified");
    }
    private void click(String selector)throws Exception {
        await("Visible "+selector,visible(selector),10);
        require("true".equals(js("(function(){var e=document.querySelector("+org.json.JSONObject.quote(selector)+");if(!e)return false;e.click();return true;})()")),"Click "+selector);
    }
    private void nativeBack(){runOnMainSync(()->activity.onBackPressed());}
    private void screenshot(String filename)throws Exception {
        Bitmap image=getUiAutomation().takeScreenshot();
        require(image!=null,"Android screenshot unavailable");
        File f=new File(getTargetContext().getFilesDir(),filename);
        try(FileOutputStream out=new FileOutputStream(f)){require(image.compress(Bitmap.CompressFormat.JPEG,90,out),"Screenshot not saved");}
        finally{image.recycle();}
    }
}
