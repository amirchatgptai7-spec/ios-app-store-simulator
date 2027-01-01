package com.instagram.android;

import android.app.Activity;
import android.os.Bundle;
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
  private FrameLayout root; private WebView web; private ImageView offline; private boolean showingOffline=false;
  private static final String HOME="https://www.instagram.com/";
  @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(Color.BLACK); getWindow().setNavigationBarColor(Color.BLACK); immersive();
    root=new FrameLayout(this); root.setBackgroundColor(Color.BLACK); setContentView(root);
    offline=new ImageView(this); offline.setImageResource(R.drawable.offline_screen); offline.setScaleType(ImageView.ScaleType.CENTER_CROP); offline.setVisibility(View.GONE); root.addView(offline,new FrameLayout.LayoutParams(-1,-1));
    web=new WebView(this); web.setBackgroundColor(Color.BLACK); WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true); s.setLoadsImagesAutomatically(true); s.setJavaScriptCanOpenWindowsAutomatically(true); s.setSupportMultipleWindows(false); s.setCacheMode(WebSettings.LOAD_DEFAULT); s.setMediaPlaybackRequiresUserGesture(true); s.setUserAgentString(s.getUserAgentString());
    CookieManager cm=CookieManager.getInstance(); cm.setAcceptCookie(true); if(android.os.Build.VERSION.SDK_INT>=21) cm.setAcceptThirdPartyCookies(web,true);
    web.setLongClickable(true); web.setOnLongClickListener(v -> true); web.setHapticFeedbackEnabled(false);
    web.setWebChromeClient(new WebChromeClient()); web.setWebViewClient(new WebViewClient(){
      @Override public void onPageStarted(WebView v,String u,android.graphics.Bitmap f){ if(!showingOffline) web.setVisibility(View.VISIBLE); }
      @Override public void onPageFinished(WebView v,String u){ injectNoLongPress(); }
      @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e){ if(r.isForMainFrame()) showOffline(); }
      @SuppressWarnings("deprecation") @Override public void onReceivedError(WebView v,int code,String desc,String url){ if(android.os.Build.VERSION.SDK_INT<23 && url!=null && url.equals(v.getUrl())) showOffline(); }
    });
    root.addView(web,new FrameLayout.LayoutParams(-1,-1)); if(!connected()) showOffline(); else web.loadUrl(HOME);
  }
  private void injectNoLongPress(){ if(android.os.Build.VERSION.SDK_INT>=19) web.evaluateJavascript("(function(){var s=document.createElement('style');s.innerHTML='*{-webkit-touch-callout:none!important;-webkit-user-select:none!important;user-select:none!important}';document.documentElement.appendChild(s);document.addEventListener('contextmenu',function(e){e.preventDefault();return false},true);document.addEventListener('selectstart',function(e){e.preventDefault()},true);})();",null); }
  private boolean connected(){try{ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE); NetworkInfo n=cm.getActiveNetworkInfo(); return n!=null&&n.isConnected();}catch(Exception e){return true;}}
  private void showOffline(){showingOffline=true; web.setVisibility(View.GONE); offline.setVisibility(View.VISIBLE);}
  private void immersive(){getWindow().getDecorView().setSystemUiVisibility( View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);}
  @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)immersive();}
  @Override public void onBackPressed(){if(offline.getVisibility()==View.VISIBLE){if(connected()){showingOffline=false;offline.setVisibility(View.GONE);web.setVisibility(View.VISIBLE);web.loadUrl(HOME);}return;} if(web.canGoBack())web.goBack(); else super.onBackPressed();}
  @Override protected void onDestroy(){if(web!=null){web.stopLoading();web.destroy();}super.onDestroy();}
}
