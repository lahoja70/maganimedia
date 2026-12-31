package com.edensilvestre.maganimedia.activity;

import android.app.Application;

import com.edensilvestre.maganimedia.utils.Config;
import com.google.android.gms.ads.MobileAds;
import com.onesignal.OneSignal;

public class MyApplication extends Application {

    private static MyApplication mInstance;

    public MyApplication() {
        mInstance = this;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        mInstance = this;

        if (Config.isAdsEnabled) {
            MobileAds.initialize(this, initializationStatus -> {});
        }
        OneSignal.initWithContext(this, Config.ONESIGNAL_APP_ID);
    }

    public static synchronized MyApplication getInstance() {
        return mInstance;
    }
}
