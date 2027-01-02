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
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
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
    private WebView mwebView;
    private String URL;
    private ProgressBar progressBar;
    private MaterialButton btnRetry;
    private RelativeLayout relativeLayout;
    private TextView navPillHome, navPillAnime, navPillManga, navPillNews, navPillContact;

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

        mwebView.setWebViewClient(new MyBrowser());
        mwebView.setWebChromeClient(new MyChrome());

        // Configure WebSettings for the responsive mobile Blogger template
        WebSettings webSettings = mwebView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setDatabaseEnabled(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);
        webSettings.setSupportZoom(true);
        webSettings.setDefaultTextEncodingName("utf-8");
        webSettings.setLoadsImagesAutomatically(true);
        webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        webSettings.setMediaPlaybackRequiresUserGesture(false);

        progressBar.setVisibility(View.VISIBLE);

        btnRetry.setOnClickListener(v -> loadUrlWithConnectionCheck());

        ImageView nativeLogo = view.findViewById(R.id.native_mm_logo);
        navPillHome = view.findViewById(R.id.nav_pill_home);
        navPillAnime = view.findViewById(R.id.nav_pill_anime);
        navPillManga = view.findViewById(R.id.nav_pill_manga);
        navPillNews = view.findViewById(R.id.nav_pill_news);
        navPillContact = view.findViewById(R.id.nav_pill_contact);

        if (nativeLogo != null) {
            nativeLogo.setOnClickListener(v -> navigateToSection("https://maganimedia.blogspot.com/?m=0"));
        }
        if (navPillHome != null) {
            navPillHome.setOnClickListener(v -> navigateToSection("https://maganimedia.blogspot.com/?m=0"));
        }
        if (navPillAnime != null) {
            navPillAnime.setOnClickListener(v -> navigateToSection("https://maganimedia.blogspot.com/search/label/ANIME?m=0"));
        }
        if (navPillManga != null) {
            navPillManga.setOnClickListener(v -> navigateToSection("https://maganimedia.blogspot.com/search/label/Manga?m=0"));
        }
        if (navPillNews != null) {
            navPillNews.setOnClickListener(v -> navigateToSection("https://maganimedia.blogspot.com/search/label/News?m=0"));
        }
        if (navPillContact != null) {
            navPillContact.setOnClickListener(v -> navigateToSection("https://maganimedia.blogspot.com/p/contact.html?m=0"));
        }

        updateActiveNavPill(URL);
        loadUrlWithConnectionCheck();

        return view;
    }

    public boolean canGoBack() {
        return mwebView != null && mwebView.canGoBack();
    }

    public void goBack() {
        if (mwebView != null && mwebView.canGoBack()) {
            mwebView.goBack();
        }
    }

    private void navigateToSection(String rawUrl) {
        URL = rawUrl;
        updateActiveNavPill(rawUrl);
        loadUrlWithConnectionCheck();
    }

    private void updateActiveNavPill(String url) {
        if (navPillHome == null || navPillAnime == null || navPillManga == null
                || navPillNews == null || navPillContact == null) {
            return;
        }
        int normal = R.drawable.bg_mm_nav_pill;
        int active = R.drawable.bg_mm_nav_pill_active;
        navPillHome.setBackgroundResource(normal);
        navPillAnime.setBackgroundResource(normal);
        navPillManga.setBackgroundResource(normal);
        navPillNews.setBackgroundResource(normal);
        navPillContact.setBackgroundResource(normal);

        String lower = url == null ? "" : url.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("/search/label/anime")) {
            navPillAnime.setBackgroundResource(active);
        } else if (lower.contains("/search/label/manga")) {
            navPillManga.setBackgroundResource(active);
        } else if (lower.contains("/search/label/news") || lower.contains("/search/label/noticias")) {
            navPillNews.setBackgroundResource(active);
        } else if (lower.contains("/p/contact")) {
            navPillContact.setBackgroundResource(active);
        } else {
            navPillHome.setBackgroundResource(active);
        }
    }

    private void loadUrlWithConnectionCheck() {
        if (isNetworkAvailable()) {
            if (URL != null) {
                String loadUrl = ensureBloggerTemplateMode(URL);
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

    private String ensureBloggerTemplateMode(String url) {
        if (url != null
                && (url.contains("blogspot.com") || url.contains("maganimedia-blogspot-com.translate.goog"))
                && !url.contains("?m=") && !url.contains("&m=")) {
            return url.contains("?") ? url + "&m=0" : url + "?m=0";
        }
        return url;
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
        NetworkInfo activeNetworkInfo = connectivityManager != null ? connectivityManager.getActiveNetworkInfo() : null;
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

    @Override
    public void onDestroyView() {
        if (mwebView != null) {
            mwebView.destroy();
            mwebView = null;
        }
        super.onDestroyView();
    }

    private class MyBrowser extends WebViewClient {
        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            super.onPageStarted(view, url, favicon);
            if (progressBar != null) {
                progressBar.setVisibility(View.VISIBLE);
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            if (progressBar != null) {
                progressBar.setVisibility(View.GONE);
            }
            isPageLoaded = true;
            if (mwebView != null) {
                mwebView.setVisibility(View.VISIBLE);
            }
            if (relativeLayout != null) {
                relativeLayout.setVisibility(View.GONE);
            }
            updateActiveNavPill(url);
            if (getContext() != null) {
                String lang = LocaleHelper.getActiveLanguage(requireContext());
                view.evaluateJavascript(LocaleHelper.getHideTranslateBarJs(lang), null);
            }
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            super.onReceivedError(view, request, error);
            if (request.isForMainFrame()) {
                isPageLoaded = false;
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
            return handleUrlLoading(view, request.getUrl().toString(), request.isForMainFrame());
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleUrlLoading(view, url, true);
        }

        private boolean handleUrlLoading(WebView view, String url, boolean isMainFrame) {
            if (url == null) return false;

            if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("whatsapp:")
                    || url.startsWith("https://api.whatsapp.com") || url.startsWith("https://web.whatsapp.com")
                    || (isMainFrame && (url.contains("facebook.com/sharer") || url.contains("twitter.com/intent")))) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(intent);
                } catch (android.content.ActivityNotFoundException ignored) {
                }
                return true;
            }

            if (!isMainFrame) {
                return false;
            }

            // Preserve custom Blogger responsive template (?m=0)
            if (url.contains("?m=1") || url.contains("&m=1")) {
                String fixed = url.replace("?m=1", "?m=0").replace("&m=1", "&m=0");
                if (getContext() != null && LocaleHelper.isTranslationActive(requireContext())) {
                    fixed = LocaleHelper.wrapWithTranslateUrl(fixed, LocaleHelper.getActiveLanguage(requireContext()));
                }
                view.loadUrl(fixed);
                return true;
            }

            // Keep selected EN/PT translation and ?m=0 responsive skin active when clicking blog links
            if (getContext() != null && LocaleHelper.isTranslationActive(requireContext())
                    && (url.contains("maganimedia.blogspot.com")
                    || (url.contains("maganimedia-blogspot-com.translate.goog") && !url.contains("?m=") && !url.contains("&m=")))) {
                String translated = LocaleHelper.wrapWithTranslateUrl(
                        ensureBloggerTemplateMode(url),
                        LocaleHelper.getActiveLanguage(requireContext()));
                view.loadUrl(translated);
                return true;
            }

            if (url.contains("maganimedia.blogspot.com")
                    && !url.contains("/feeds/")
                    && !url.contains("?m=") && !url.contains("&m=")) {
                view.loadUrl(ensureBloggerTemplateMode(url));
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
            paramView.setBackgroundColor(ContextCompat.getColor(activity, android.R.color.black));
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
