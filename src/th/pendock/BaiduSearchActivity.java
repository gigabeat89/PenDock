package th.pendock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class BaiduSearchActivity extends Activity {
    private static final String SEARCH_HOST = "graph.baidu.com";
    private static final String SEARCH_URL = "https://" + SEARCH_HOST + "/pcpage/index";

    private WebView browser;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(Appearance.localize(base));
    }

    @Override protected void onCreate(Bundle state) {
        setTheme(Appearance.isDark(this) ? R.style.AppThemeDark : R.style.AppTheme);
        super.onCreate(state);
        Uri crop = getIntent().getData();
        if (crop == null) {
            finish();
            return;
        }

        Appearance.Palette colors = Ui.colors(this);
        LinearLayout body = Ui.column(this);
        body.setBackgroundColor(colors.background);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        int touch = Ui.dp(this, 48);
        header.addView(Ui.iconAction(this, R.drawable.ic_back, R.string.back, this::finish),
                new LinearLayout.LayoutParams(touch, touch));
        TextView hint = Ui.text(this, getString(R.string.circle_baidu_hint), 14, colors.text, false);
        header.addView(hint, new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(header, new LinearLayout.LayoutParams(-1, -2));

        try {
            browser = new WebView(this);
        } catch (RuntimeException unavailable) {
            showUnavailable();
            finish();
            return;
        }
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);
        browser.getSettings().setAllowFileAccess(false);
        browser.getSettings().setUseWideViewPort(true);
        browser.getSettings().setLoadWithOverviewMode(true);
        browser.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (!request.isForMainFrame() || isSearchPage(uri)) return false;
                if (request.hasGesture() && "https".equals(uri.getScheme())) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (ActivityNotFoundException unavailable) {
                        showUnavailable();
                    }
                }
                return true;
            }

            @Override public void onReceivedError(WebView view, WebResourceRequest request,
                    WebResourceError error) {
                if (request.isForMainFrame()) showUnavailable();
            }
        });
        browser.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> result,
                    FileChooserParams params) {
                String page = view.getUrl();
                if (page == null || !isSearchPage(Uri.parse(page))
                        || params.getMode() != FileChooserParams.MODE_OPEN || params.isCaptureEnabled()) {
                    result.onReceiveValue(null);
                    return true;
                }
                new AlertDialog.Builder(BaiduSearchActivity.this)
                        .setTitle(R.string.circle_action_baidu)
                        .setMessage(R.string.circle_baidu_confirm)
                        .setPositiveButton(R.string.circle_baidu_upload,
                                (dialog, button) -> result.onReceiveValue(
                                        page.equals(view.getUrl()) ? new Uri[] {crop} : null))
                        .setNegativeButton(R.string.cancel, (dialog, button) -> result.onReceiveValue(null))
                        .setOnCancelListener(dialog -> result.onReceiveValue(null))
                        .show();
                return true;
            }
        });
        body.addView(browser, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(body);
        browser.loadUrl(SEARCH_URL);
    }

    private static boolean isSearchPage(Uri uri) {
        return "https".equals(uri.getScheme()) && SEARCH_HOST.equals(uri.getHost());
    }

    private void showUnavailable() {
        Toast.makeText(this, R.string.circle_baidu_unavailable, Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        if (browser != null) {
            ((LinearLayout) browser.getParent()).removeView(browser);
            browser.destroy();
        }
        super.onDestroy();
    }
}
