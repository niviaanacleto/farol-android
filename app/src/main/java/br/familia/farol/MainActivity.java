package br.familia.farol;

import android.app.Activity;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public final class MainActivity extends Activity {
    void refreshAuth(String js){web.evaluateJavascript(js,null);}
    private Panel panel;
    private WebView web;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        web = new WebView(this);
        web.setFitsSystemWindows(true);
        // O único documento é empacotado no APK. A WebView não tem acesso à rede.
        WebSettings s = web.getSettings();
        s.setAllowContentAccess(false);
        s.setAllowFileAccess(false);
        s.setBlockNetworkLoads(true);
        s.setJavaScriptEnabled(true);
        panel = new Panel(this);
        web.addJavascriptInterface(panel, "FarolAndroid");
        web.addJavascriptInterface(new SafetyPanel(this,panel), "FarolSafety");
        web.setWebViewClient(new LocalPage());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override protected void onResume() {
        super.onResume();
        panel.active = true;
        web.evaluateJavascript("if(window.refreshPanel)refreshPanel()", null);
    }
    @Override protected void onDestroy() {
        if(panel!=null)panel.dispose();
        super.onDestroy();
    }
    @Override protected void onPause() {
        panel.active = false;
        panel.lock();
        web.evaluateJavascript("if(window.resetPanel)resetPanel()", null);
        super.onPause();
    }
    public static final class LocalPage extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return true;
        }
    }
}
