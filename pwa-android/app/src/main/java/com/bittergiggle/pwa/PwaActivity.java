package com.bittergiggle.pwa;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.URLUtil;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;

public final class PwaActivity extends Activity {
    private static final String START_URL = "https://768ull.github.io/Bittergiggle3/";
    private static final String STATE_LANDSCAPE = "pwa_manual_landscape";

    private static final String PAUSE_MEDIA_SCRIPT =
            "(function(){"
            + "var media=Array.prototype.slice.call(document.querySelectorAll('audio,video'));"
            + "window.__bittergigglePwaWasPlaying=media"
            + ".filter(function(item){return !item.paused&&!item.ended;})"
            + ".map(function(item){return item.id;}).filter(Boolean);"
            + "media.forEach(function(item){try{item.pause();}catch(error){}});"
            + "})();";

    private static final String RESUME_MEDIA_SCRIPT =
            "(function(){"
            + "var ids=window.__bittergigglePwaWasPlaying||[];"
            + "window.__bittergigglePwaWasPlaying=[];"
            + "ids.forEach(function(id){"
            + "var item=document.getElementById(id);"
            + "if(item){var result=item.play();"
            + "if(result&&result.catch){result.catch(function(){});}}"
            + "});"
            + "})();";

    private WebView webView;
    private LinearLayout rootLayout;
    private Button orientationButton;
    private boolean manualLandscape;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        manualLandscape = savedInstanceState != null
                && savedInstanceState.getBoolean(STATE_LANDSCAPE, false);
        setRequestedOrientation(manualLandscape
                ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().getDecorView().setBackgroundColor(Color.BLACK);
        applyImmersiveMode();

        // O controle de orientação fica numa barra nativa do aplicativo,
        // fora do WebView. Não é uma bolha sobreposta ao conteúdo da página.
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.BLACK);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.BLACK);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setTextZoom(100);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
            WebSettingsCompat.setSafeBrowsingEnabled(settings, true);
        }

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimeType, long contentLength) {
                try {
                    DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                    String cookie = CookieManager.getInstance().getCookie(url);
                    if (cookie != null && !cookie.isEmpty()) {
                        request.addRequestHeader("Cookie", cookie);
                    }
                    if (userAgent != null && !userAgent.isEmpty()) {
                        request.addRequestHeader("User-Agent", userAgent);
                    }
                    request.setMimeType(mimeType);
                    String filename = URLUtil.guessFileName(url, contentDisposition, mimeType);
                    request.setTitle(filename);
                    request.setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    request.setDestinationInExternalPublicDir(
                            Environment.DIRECTORY_DOWNLOADS, filename);
                    DownloadManager manager =
                            (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                    if (manager != null) manager.enqueue(request);
                } catch (RuntimeException exception) {
                    Toast.makeText(PwaActivity.this,
                            "Não foi possível iniciar o download.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        addManualOrientationButton();
        rootLayout.addView(webView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(rootLayout);

        if (savedInstanceState == null) {
            webView.loadUrl(START_URL);
        } else {
            webView.restoreState(savedInstanceState);
        }
    }

    private void addManualOrientationButton() {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        toolbar.setPadding(dp(8), dp(3), dp(10), dp(3));
        toolbar.setBackgroundColor(Color.BLACK);

        orientationButton = new Button(this);
        updateOrientationButtonLabel();
        orientationButton.setAllCaps(false);
        orientationButton.setTextColor(Color.WHITE);
        orientationButton.setTextSize(25f);
        orientationButton.setTypeface(Typeface.DEFAULT_BOLD);
        orientationButton.setGravity(Gravity.CENTER);
        orientationButton.setIncludeFontPadding(false);
        orientationButton.setMinWidth(0);
        orientationButton.setMinHeight(0);
        orientationButton.setPadding(0, 0, 0, 0);
        orientationButton.setElevation(dp(1));

        // Botão nativo circular que segue a aparência dos controles escuros
        // do Bittergiggle, sem o estilo retangular padrão do Android.
        GradientDrawable buttonShape = new GradientDrawable();
        buttonShape.setShape(GradientDrawable.OVAL);
        buttonShape.setColor(Color.rgb(35, 35, 35));
        buttonShape.setStroke(dp(2), Color.rgb(94, 94, 94));
        orientationButton.setBackground(buttonShape);

        orientationButton.setContentDescription(
                "Virar a tela manualmente para paisagem");
        orientationButton.setOnClickListener(view -> toggleManualOrientation());

        toolbar.addView(orientationButton, new LinearLayout.LayoutParams(dp(46), dp(46)));
        rootLayout.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
    }

    private void toggleManualOrientation() {
        manualLandscape = !manualLandscape;
        setRequestedOrientation(manualLandscape
                ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        updateOrientationButtonLabel();
    }

    private void updateOrientationButtonLabel() {
        if (orientationButton == null) return;
        orientationButton.setText("↻");
        orientationButton.setContentDescription(manualLandscape
                ? "Virar a tela manualmente para retrato"
                : "Virar a tela manualmente para paisagem");
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void applyImmersiveMode() {
        View decor = getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.statusBars()
                        | WindowInsets.Type.navigationBars());
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
            decor.setSystemUiVisibility(flags);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveMode();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.postDelayed(() ->
                    webView.evaluateJavascript(RESUME_MEDIA_SCRIPT, null), 250L);
        }
        applyImmersiveMode();
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.evaluateJavascript(PAUSE_MEDIA_SCRIPT, null);
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(STATE_LANDSCAPE, manualLandscape);
        if (webView != null) webView.saveState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
