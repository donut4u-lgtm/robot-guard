package com.donut4u.robotguard;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.IOException;
import java.util.Locale;

public class GuardActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private WebView web;
    private TextToSpeech tts;
    private SharedPreferences prefs;
    private AudioManager audio;
    private int oldVolume = -1;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        prefs = getSharedPreferences("guard", MODE_PRIVATE);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                tts.setPitch(0.6f);
            }
        });

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "App");

        // Loads the files that are inside the APK
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view,
                                                              WebResourceRequest request) {
                if (!HOST.equals(request.getUrl().getHost())) return null;
                String path = request.getUrl().getPath().substring(1);
                String type = path.endsWith(".html") ? "text/html"
                        : path.endsWith(".js") ? "application/javascript"
                        : path.endsWith(".json") ? "application/json"
                        : "application/octet-stream";
                try {
                    return new WebResourceResponse(type, null, getAssets().open(path));
                } catch (IOException e) {
                    return null;
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> request.grant(
                        new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE}));
            }
        });

        setContentView(web);
        load();
    }

    private void load() {
        boolean teach = getIntent().getBooleanExtra("teach", false);
        web.loadUrl("https://" + HOST + "/guard.html" + (teach ? "?teach" : ""));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        restoreVolume();
        load();
    }

    @Override
    public void onBackPressed() {
        if (getIntent().getBooleanExtra("teach", false)) finish();
        // In guard mode the Back button does nothing
    }

    private void restoreVolume() {
        if (oldVolume >= 0) {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, oldVolume, 0);
            oldVolume = -1;
        }
    }

    @Override
    protected void onDestroy() {
        restoreVolume();
        tts.shutdown();
        web.destroy();
        super.onDestroy();
    }

    // Functions that guard.html can call
    private class Bridge {
        @JavascriptInterface
        public void say(String text) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "robot");
        }

        @JavascriptInterface
        public void loud() {
            if (oldVolume < 0) {
                oldVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            }
            audio.setStreamVolume(AudioManager.STREAM_MUSIC,
                    audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
        }

        @JavascriptInterface
        public boolean checkPin(String pin) {
            return prefs.getString("pin", "").equals(pin);
        }

        @JavascriptInterface
        public void taught() {
            prefs.edit().putBoolean("taught", true).apply();
        }

        @JavascriptInterface
        public void close() {
            runOnUiThread(() -> finish());
        }
    }
}
