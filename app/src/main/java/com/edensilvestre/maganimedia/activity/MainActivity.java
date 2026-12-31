package com.edensilvestre.maganimedia.activity;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.edensilvestre.maganimedia.BuildConfig;
import com.edensilvestre.maganimedia.R;
import com.edensilvestre.maganimedia.fragments.AboutFragment;
import com.edensilvestre.maganimedia.fragments.FeedFragment;
import com.edensilvestre.maganimedia.fragments.PrivacyFragment;
import com.edensilvestre.maganimedia.fragments.WebviewFragment;
import com.edensilvestre.maganimedia.utils.AdsManager;
import com.edensilvestre.maganimedia.utils.LocaleHelper;
import com.google.android.material.navigation.NavigationView;

import java.util.Locale;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {
    private RelativeLayout no_internet;
    private Button Retrybtn;
    MyApplication myApplication;
    FrameLayout adContainerView;
    AdsManager.InterAdListener interAdListener;
    AdsManager adsManager;
    NavigationView navigationView;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setTitle(getResources().getString(R.string.app_name));
        adsManager = AdsManager.getInstance();

        DrawerLayout drawer = findViewById(R.id.drawer_layout);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawer, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawer.addDrawerListener(toggle);
        toggle.syncState();
        navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);
        navigationView.setCheckedItem(R.id.nav_item_1);
        no_internet = findViewById(R.id.no_internet);
        Retrybtn = findViewById(R.id.Retrybtn);
        adContainerView = findViewById(R.id.adContainerView);
        checkConnection();
        myApplication = MyApplication.getInstance();

        if (savedInstanceState == null) {
            displaySelectedFragment(FeedFragment.newInstance(""));
        }

        Retrybtn.setOnClickListener(v -> {
            checkConnection();
            if (no_internet.getVisibility() == View.GONE) {
                displaySelectedFragment(FeedFragment.newInstance(""));
            }
        });

        adsManager.loadInterAd(this);
        setAdsListener();
        checkDeviceLanguageOnFirstLaunch();

        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawer.isDrawerOpen(GravityCompat.START)) {
                    drawer.closeDrawer(GravityCompat.START);
                } else if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                    getSupportFragmentManager().popBackStack();
                } else {
                    openQuitDialog();
                }
            }
        });
    }

    public String getFormattedUrl(int stringResId) {
        String url = getResources().getString(stringResId);
        return getFormattedUrl(url);
    }

    public String getFormattedUrl(String url) {
        if (url != null && LocaleHelper.isTranslationActive(this)) {
            return LocaleHelper.wrapWithTranslateUrl(url, LocaleHelper.getActiveLanguage(this));
        }
        return url;
    }

    public void openWebFallback(String url) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, WebviewFragment.newInstance(url))
                .addToBackStack("web_fallback")
                .commit();
    }

    public void openAboutScreen() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new AboutFragment())
                .addToBackStack("about")
                .commit();
    }

    public void openPrivacyScreen() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new PrivacyFragment())
                .addToBackStack("privacy")
                .commit();
    }

    private void checkDeviceLanguageOnFirstLaunch() {
        SharedPreferences prefs = getSharedPreferences(LocaleHelper.PREFS_NAME, MODE_PRIVATE);
        boolean hasChosenLanguage = prefs.getBoolean(LocaleHelper.KEY_HAS_CHOSEN, false);
        if (!hasChosenLanguage) {
            String deviceLang = Locale.getDefault().getLanguage();
            if (deviceLang != null && !"es".equalsIgnoreCase(deviceLang)) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.lang_dialog_title)
                        .setMessage(R.string.lang_dialog_message)
                        .setIcon(R.mipmap.ic_launcher)
                        .setCancelable(false)
                        .setPositiveButton(R.string.lang_dialog_positive, (dialog, which) -> {
                            LocaleHelper.setLanguage(this, deviceLang);
                            openWebFallback(getFormattedUrl(R.string.web_link_home));
                        })
                        .setNegativeButton(R.string.lang_dialog_negative, (dialog, which) -> {
                            LocaleHelper.setLanguage(this, "es");
                        })
                        .show();
            } else {
                LocaleHelper.setLanguage(this, "es");
            }
        }
    }

    private void showLanguageSelectionDialog() {
        String currentLang = LocaleHelper.getActiveLanguage(this);
        int checkedItem = LocaleHelper.getLanguageIndex(currentLang);

        new AlertDialog.Builder(this)
                .setTitle(R.string.lang_select_title)
                .setIcon(R.drawable.ic_language)
                .setSingleChoiceItems(LocaleHelper.SUPPORTED_LABELS, checkedItem, (dialog, which) -> {
                    String selectedCode = LocaleHelper.SUPPORTED_CODES[which];
                    LocaleHelper.setLanguage(this, selectedCode);
                    dialog.dismiss();
                    if (!"es".equalsIgnoreCase(selectedCode)) {
                        openWebFallback(getFormattedUrl(R.string.web_link_home));
                    } else {
                        clearBackStack();
                        displaySelectedFragment(FeedFragment.newInstance(""));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem menuItem) {
        int id = menuItem.getItemId();
        if (id == R.id.nav_item_1) {
            adsManager.showInterAdOnClick(this, interAdListener, "nav_item_1");
        } else if (id == R.id.nav_item_2) {
            adsManager.showInterAdOnClick(this, interAdListener, "nav_item_2");
        } else if (id == R.id.nav_item_3) {
            adsManager.showInterAdOnClick(this, interAdListener, "nav_item_3");
        } else if (id == R.id.nav_item_4) {
            adsManager.showInterAdOnClick(this, interAdListener, "nav_item_4");
        } else if (id == R.id.nav_item_language) {
            showLanguageSelectionDialog();
        } else if (id == R.id.nav_item_5) {
            adsManager.showInterAdOnClick(this, interAdListener, "nav_item_5");
        } else if (id == R.id.nav_item_6) {
            adsManager.showInterAdOnClick(this, interAdListener, "nav_item_6");
        } else if (id == R.id.nav_item_7) {
            adsManager.showInterAdOnClick(this, interAdListener, "nav_item_7");
        } else if (id == R.id.nav_item_8) {
            adsManager.showInterAdOnClick(this, interAdListener, "nav_item_8");
        } else if (id == R.id.nav_item_9) {
            finish();
        }
        DrawerLayout drawer = findViewById(R.id.drawer_layout);
        drawer.closeDrawer(GravityCompat.START);
        return true;
    }

    void setAdsListener() {
        interAdListener = type -> {
            switch (type) {
                case "nav_item_1":
                    clearBackStack();
                    displaySelectedFragment(FeedFragment.newInstance(""));
                    break;
                case "nav_item_2":
                    clearBackStack();
                    displaySelectedFragment(FeedFragment.newInstance("ANIME"));
                    break;
                case "nav_item_3":
                    clearBackStack();
                    displaySelectedFragment(FeedFragment.newInstance("Manga"));
                    break;
                case "nav_item_4":
                    clearBackStack();
                    displaySelectedFragment(FeedFragment.newInstance("Peliculas"));
                    break;
                case "nav_item_5":
                    Uri uri = Uri.parse("market://details?id=" + getApplication().getPackageName());
                    Intent goToMarket = new Intent(Intent.ACTION_VIEW, uri);
                    goToMarket.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY |
                            Intent.FLAG_ACTIVITY_NEW_DOCUMENT |
                            Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                    try {
                        startActivity(goToMarket);
                    } catch (ActivityNotFoundException e) {
                        startActivity(new Intent(Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/apps/details?id=" + getApplication().getPackageName())));
                    }
                    break;
                case "nav_item_6":
                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("text/plain");
                    shareIntent.putExtra(Intent.EXTRA_SUBJECT, getResources().getString(R.string.app_name));
                    String shareMessage = "Let me recommend you this application\n\n"
                            + "https://play.google.com/store/apps/details?id=" + BuildConfig.APPLICATION_ID;
                    shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
                    startActivity(Intent.createChooser(shareIntent, getString(R.string.btn_share)));
                    break;
                case "nav_item_7":
                    displaySelectedFragment(new PrivacyFragment());
                    break;
                case "nav_item_8":
                    displaySelectedFragment(new AboutFragment());
                    break;
            }
        };
    }

    public void openQuitDialog() {
        AlertDialog.Builder alert = new AlertDialog.Builder(MainActivity.this);
        alert.setTitle(R.string.app_name);
        alert.setIcon(R.mipmap.ic_launcher);
        alert.setMessage(getString(R.string.sure_quit));

        alert.setPositiveButton(R.string.exit, (DialogInterface dialog, int whichButton) -> finish());
        alert.setNegativeButton(getString(R.string.cancel), (DialogInterface dialog, int which) -> {});
        alert.show();
    }

    private void clearBackStack() {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
    }

    private void displaySelectedFragment(Fragment fragment) {
        FragmentTransaction fragmentTransaction = getSupportFragmentManager().beginTransaction();
        fragmentTransaction.replace(R.id.fragment_container, fragment);
        fragmentTransaction.commit();
    }

    public void checkConnection() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm != null ? cm.getActiveNetworkInfo() : null;
        if (activeNetwork != null && activeNetwork.isConnected()) {
            no_internet.setVisibility(View.GONE);
        } else {
            no_internet.setVisibility(View.VISIBLE);
        }
    }

    private void updateAds() {
        adsManager.showBannerAd(this, adContainerView);
    }

    @Override
    protected void onPause() {
        super.onPause();
        adsManager.destroyBannerAds();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateAds();
    }

    @Override
    protected void onDestroy() {
        adsManager.destroyInterAds();
        super.onDestroy();
    }
}
