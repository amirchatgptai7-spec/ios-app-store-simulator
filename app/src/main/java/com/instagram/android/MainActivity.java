package com.instagram.android;

import android.app.Activity;
import android.os.Bundle;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

public class MainActivity extends Activity {
  private FrameLayout root;
  private WebView web;
  private ImageView offline;
  private boolean pageFailed = false;
  private boolean receiverRegistered = false;
  private static final String HOME = "https://www.instagram.com/";

  private final BroadcastReceiver networkReceiver = new BroadcastReceiver() {
    @Override public void onReceive(Context context, Intent intent) {
      if (connected() && pageFailed) {
        pageFailed = false;
        offline.setVisibility(View.GONE);
        web.setVisibility(View.VISIBLE);
        web.loadUrl(HOME);
      }
    }
  };

  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    immersive();
    root = new FrameLayout(this);
    root.setBackgroundColor(Color.BLACK);
    setContentView(root);

    offline = new ImageView(this);
    offline.setImageResource(R.drawable.offline_screen);
    offline.setScaleType(ImageView.ScaleType.FIT_XY);
    offline.setVisibility(View.GONE);
    root.addView(offline, new FrameLayout.LayoutParams(-1, -1));

    web = new WebView(this);
    web.setBackgroundColor(Color.BLACK);
    WebSettings settings = web.getSettings();
    settings.setJavaScriptEnabled(true);
    settings.setDomStorageEnabled(true);
    settings.setDatabaseEnabled(true);
    settings.setLoadsImagesAutomatically(true);
    settings.setJavaScriptCanOpenWindowsAutomatically(true);
    settings.setSupportMultipleWindows(false);
    settings.setSupportZoom(false);
    settings.setBuiltInZoomControls(false);
    settings.setDisplayZoomControls(false);
    settings.setCacheMode(WebSettings.LOAD_DEFAULT);

    CookieManager cookies = CookieManager.getInstance();
    cookies.setAcceptCookie(true);
    if (android.os.Build.VERSION.SDK_INT >= 21) cookies.setAcceptThirdPartyCookies(web, true);

    web.setLongClickable(true);
    web.setOnLongClickListener(v -> true);
    web.setHapticFeedbackEnabled(false);
    web.setWebChromeClient(new WebChromeClient());
    web.setWebViewClient(new WebViewClient() {
      @Override public void onPageFinished(WebView view, String url) {
        injectNoContextMenu();
        if (url != null && url.startsWith("https://www.instagram.com")) {
          pageFailed = false;
          offline.setVisibility(View.GONE);
          web.setVisibility(View.VISIBLE);
        }
      }
      @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
        if (request != null && request.isForMainFrame()) showOffline();
      }
      @SuppressWarnings("deprecation")
      @Override public void onReceivedError(WebView view, int code, String description, String failingUrl) {
        if (android.os.Build.VERSION.SDK_INT < 23 && failingUrl != null && failingUrl.equals(view.getUrl())) showOffline();
      }
    });
    root.addView(web, new FrameLayout.LayoutParams(-1, -1));

    registerReceiver(networkReceiver, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
    receiverRegistered = true;
    if (connected()) web.loadUrl(HOME); else showOffline();
  }

  private void injectNoContextMenu() {
    if (android.os.Build.VERSION.SDK_INT >= 19) {
      web.evaluateJavascript("(function(){document.addEventListener('contextmenu',function(e){e.preventDefault();return false;},true);})();", null);
    }
  }

  private boolean connected() {
    try {
      ConnectivityManager manager = (ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
      NetworkInfo info = manager.getActiveNetworkInfo();
      return info != null && info.isConnected();
    } catch (Exception error) { return false; }
  }

  private void showOffline() {
    pageFailed = true;
    web.setVisibility(View.GONE);
    offline.setVisibility(View.VISIBLE);
  }

  private void immersive() {
    getWindow().setStatusBarColor(Color.BLACK);
    getWindow().setNavigationBarColor(Color.BLACK);
    getWindow().getDecorView().setSystemUiVisibility(
      View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
      View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
      View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    );
  }

  @Override public void onWindowFocusChanged(boolean focused) {
    super.onWindowFocusChanged(focused);
    if (focused) immersive();
  }

  @Override public void onBackPressed() {
    if (pageFailed) {
      if (connected()) {
        pageFailed = false;
        offline.setVisibility(View.GONE);
        web.setVisibility(View.VISIBLE);
        web.loadUrl(HOME);
      }
      return;
    }
    if (web.canGoBack()) web.goBack(); else super.onBackPressed();
  }

  @Override protected void onDestroy() {
    if (receiverRegistered) {
      try { unregisterReceiver(networkReceiver); } catch (Exception ignored) {}
    }
    if (web != null) { web.stopLoading(); web.destroy(); }
    super.onDestroy();
  }
}