package com.lipt.gagyebu;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** PC와 같은 웹 가계부를 띄우고, 결제 알림에서 받은 내용을 넘겨줍니다. */
public class MainActivity extends Activity {
    static final String URL = "https://lipt-git.github.io/gagyebu/";
    static final String HOST = "lipt-git.github.io";

    WebView web;
    volatile String pending;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        if (cm == null || cm.getActiveNetwork() == null) s.setCacheMode(WebSettings.LOAD_CACHE_ELSE_NETWORK);
        web.addJavascriptInterface(new Bridge(), "AndroidBridge");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (HOST.equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }
        });
        take(getIntent());
        if (saved != null) web.restoreState(saved);
        if (web.getUrl() == null) web.loadUrl(URL);
    }

    void take(Intent i) {
        if (i == null) return;
        String p = i.getStringExtra("pay");
        if (p != null) { pending = p; i.removeExtra("pay"); }
    }

    void js(String code) {
        web.evaluateJavascript(code, null);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        take(i);
        js("window.gagyebuCheckPending&&gagyebuCheckPending()");
    }

    @Override
    protected void onResume() {
        super.onResume();
        js("window.gagyebuRefreshPhone&&gagyebuRefreshPhone()");
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        js("window.gagyebuRefreshPhone&&gagyebuRefreshPhone()");
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    boolean granted(String p) {
        return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
    }

    class Bridge {
        @JavascriptInterface
        public String takePending() {
            String p = pending;
            pending = null;
            return p == null ? "" : p;
        }

        @JavascriptInterface
        public String status() {
            try {
                JSONObject o = new JSONObject();
                o.put("sms", granted(Manifest.permission.RECEIVE_SMS));
                o.put("post", Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS));
                String l = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
                o.put("listener", l != null && l.contains(getPackageName()));
                return o.toString();
            } catch (Exception e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void requestPerms() {
            runOnUiThread(() -> {
                List<String> l = new ArrayList<>();
                l.add(Manifest.permission.RECEIVE_SMS);
                if (Build.VERSION.SDK_INT >= 33) l.add(Manifest.permission.POST_NOTIFICATIONS);
                requestPermissions(l.toArray(new String[0]), 1);
            });
        }

        @JavascriptInterface
        public void openNotiAccess() {
            runOnUiThread(() -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        }

        @JavascriptInterface
        public void openAppInfo() {
            runOnUiThread(() -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()))));
        }

        @JavascriptInterface
        public void test() {
            String now = new SimpleDateFormat("MM/dd HH:mm", Locale.KOREA).format(new Date());
            String sms = "[Web발신]\n테스트카드(1234)승인\n홍*동\n12,300원 일시불\n" + now + "\n스타벅스 테스트점\n누적100,000원";
            Notifier.handle(MainActivity.this, sms, System.currentTimeMillis(), false);
        }
    }
}
