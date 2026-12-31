package com.edensilvestre.maganimedia.fragments;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.Lifecycle;

import com.edensilvestre.maganimedia.R;
import com.edensilvestre.maganimedia.activity.MainActivity;
import com.edensilvestre.maganimedia.utils.AdsManager;
import com.edensilvestre.maganimedia.utils.LocaleHelper;
import com.google.android.material.button.MaterialButton;

public class WebviewFragment extends Fragment implements MenuProvider {
    public View view;
    @SuppressLint("StaticFieldLeak")
    public static WebView mwebView;
    private String URL;
    private ProgressBar progressBar;
    private MaterialButton btnRetry;
    private RelativeLayout relativeLayout;

    private boolean isPageLoaded = false;

    public WebviewFragment() {
        // Required empty public constructor
    }

    public static WebviewFragment newInstance(String url) {
        WebviewFragment fragment = new WebviewFragment();
        Bundle args = new Bundle();
        args.putString("key_url", url);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            URL = getArguments().getString("key_url");
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        view = inflater.inflate(R.layout.fragment_webview, container, false);

        relativeLayout = view.findViewById(R.id.relativeLayout);
        btnRetry = view.findViewById(R.id.btnRetry);
        mwebView = view.findViewById(R.id.webView_main);
        progressBar = view.findViewById(R.id.progressfb);

        // Setup WebView
        mwebView.setWebViewClient(new MyBrowser());
        mwebView.setWebChromeClient(new MyChrome());

        // Configure WebSettings for Desktop Mode
        WebSettings webSettings = mwebView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setDatabaseEnabled(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);
        webSettings.setSupportZoom(true);
        webSettings.setRenderPriority(WebSettings.RenderPriority.HIGH);
        webSettings.setDefaultTextEncodingName("utf-8");
        webSettings.setLoadsImagesAutomatically(true);
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        // Set Desktop User Agent
        String desktopUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36";
        webSettings.setUserAgentString(desktopUserAgent);

        progressBar.setVisibility(View.VISIBLE);

        // Handle back press within WebView
        mwebView.setOnKeyListener((v, keyCode, event) -> {
            if ((keyCode == KeyEvent.KEYCODE_BACK) && mwebView.canGoBack()) {
                mwebView.goBack();
                return true;
            }
            return false;
        });

        btnRetry.setOnClickListener(v -> loadUrlWithConnectionCheck());

        loadUrlWithConnectionCheck();

        return view;
    }

    private void loadUrlWithConnectionCheck() {
        if (isNetworkAvailable()) {
            if (URL != null) {
                // Ensure URL keeps desktop mode parameter
                String loadUrl = URL;
                if (loadUrl.contains("blogspot.com") && !loadUrl.contains("m=")) {
                    loadUrl = loadUrl.contains("?") ? loadUrl + "&m=0" : loadUrl + "?m=0";
                }
                if (getContext() != null && LocaleHelper.isTranslationActive(requireContext())) {
                    loadUrl = LocaleHelper.wrapWithTranslateUrl(loadUrl, LocaleHelper.getActiveLanguage(requireContext()));
                }
                mwebView.loadUrl(loadUrl);
            }
        } else {
            mwebView.setVisibility(View.GONE);
            relativeLayout.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ActionBar actionBar = getActionBar();
        if (actionBar != null) {
            actionBar.setTitle(getResources().getString(R.string.app_name));
        }

        MenuHost menuHost = requireActivity();
        menuHost.addMenuProvider(this, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    public void updateLayoutBasedOnConnection() {
        if (!isNetworkAvailable()) {
            if (!isPageLoaded) {
                mwebView.setVisibility(View.GONE);
                relativeLayout.setVisibility(View.VISIBLE);
            }
        } else {
            mwebView.setVisibility(View.VISIBLE);
            relativeLayout.setVisibility(View.GONE);
        }
    }

    private boolean isNetworkAvailable() {
        FragmentActivity activity = getActivity();
        if (activity == null) return false;
        ConnectivityManager connectivityManager = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }


    @Override
    public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
        menu.clear();
        menuInflater.inflate(R.menu.menu, menu);
    }

    @Override
    public boolean onMenuItemSelected(@NonNull MenuItem menuItem) {
        if (menuItem.getItemId() == R.id.refresh) {
            AdsManager.getInstance().showInterAdOnClick(getActivity(), type -> {
                if (mwebView != null) {
                    mwebView.reload();
                }
            }, "");
            return true;
        }
        return false;
    }

    private class MyBrowser extends WebViewClient {
        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            super.onPageStarted(view, url, favicon);
            progressBar.setVisibility(View.VISIBLE);
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            progressBar.setVisibility(View.GONE);
            isPageLoaded = true;
            mwebView.setVisibility(View.VISIBLE);
            relativeLayout.setVisibility(View.GONE);
            if (getContext() != null) {
                String lang = LocaleHelper.getActiveLanguage(requireContext());
                view.evaluateJavascript(LocaleHelper.getHideTranslateBarJs(lang), null);
            }
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            super.onReceivedError(view, request, error);
            // Only act on errors for the main page request.
            if (request.isForMainFrame()) {
                isPageLoaded = false; // The page failed to load
                updateLayoutBasedOnConnection();
            }
        }

        @Override
        public void onReceivedSslError(WebView view, final SslErrorHandler handler, SslError error) {
            if (getActivity() == null) {
                handler.cancel();
                return;
            }

            final AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
            String message = "SSL Certificate error.";
            switch (error.getPrimaryError()) {
                case SslError.SSL_UNTRUSTED:
                    message = "The certificate authority is not trusted.";
                    break;
                case SslError.SSL_EXPIRED:
                    message = "The certificate has expired.";
                    break;
                case SslError.SSL_IDMISMATCH:
                    message = "The certificate Hostname mismatch.";
                    break;
                case SslError.SSL_NOTYETVALID:
                    message = "The certificate is not yet valid.";
                    break;
            }
            message += " Do you want to continue anyway?";

            builder.setTitle("SSL Certificate Error");
            builder.setMessage(message);
            builder.setPositiveButton("Continue", (dialog, which) -> handler.proceed());
            builder.setNegativeButton("Cancel", (dialog, which) -> handler.cancel());
            final AlertDialog dialog = builder.create();
            dialog.show();
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return handleUrlLoading(view, request.getUrl().toString());
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleUrlLoading(view, url);
        }

        private boolean handleUrlLoading(WebView view, String url) {
            if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("whatsapp:")
                    || url.startsWith("https://api.whatsapp.com") || url.startsWith("https://web.whatsapp.com")) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setData(Uri.parse(url));
                    startActivity(intent);
                } catch (android.content.ActivityNotFoundException e) {
                    // Handle case where no app can handle the intent
                }
                return true;
            }
            // Enforce desktop mode for Blogger by rewriting ?m=1 to ?m=0
            if (url.contains("?m=1")) {
                url = url.replace("?m=1", "?m=0");
                view.loadUrl(url);
                return true;
            } else if (url.contains("&m=1")) {
                url = url.replace("&m=1", "&m=0");
                view.loadUrl(url);
                return true;
            }
            return false;
        }
    }

    private class MyChrome extends WebChromeClient {
        private View mCustomView;
        private CustomViewCallback mCustomViewCallback;
        private int mOriginalSystemUiVisibility;

        MyChrome() {}

        @SuppressLint("SourceLockedOrientationActivity")
        public void onHideCustomView() {
            FragmentActivity activity = getActivity();
            if (activity == null || mCustomView == null) {
                return;
            }
            ((FrameLayout) activity.getWindow().getDecorView()).removeView(this.mCustomView);
            this.mCustomView = null;
            activity.getWindow().getDecorView().setSystemUiVisibility(this.mOriginalSystemUiVisibility);
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            if (this.mCustomViewCallback != null) {
                this.mCustomViewCallback.onCustomViewHidden();
            }
            this.mCustomViewCallback = null;
        }

        @SuppressLint("SourceLockedOrientationActivity")
        public void onShowCustomView(View paramView, CustomViewCallback paramCustomViewCallback) {
            FragmentActivity activity = getActivity();
            if (activity == null) {
                return;
            }
            if (this.mCustomView != null) {
                onHideCustomView();
                return;
            }
            this.mCustomView = paramView;
            this.mOriginalSystemUiVisibility = activity.getWindow().getDecorView().getSystemUiVisibility();
            activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
            paramView.setBackgroundColor(getResources().getColor(android.R.color.black)); // Use standard black color
            this.mCustomViewCallback = paramCustomViewCallback;
            ((FrameLayout) activity.getWindow().getDecorView()).addView(this.mCustomView, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            activity.getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
        }
    }

    private ActionBar getActionBar() {
        FragmentActivity activity = getActivity();
        if (activity instanceof MainActivity) {
            return ((MainActivity) activity).getSupportActionBar();
        }
        return null;
    }
}
