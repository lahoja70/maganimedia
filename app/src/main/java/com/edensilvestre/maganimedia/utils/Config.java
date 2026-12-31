package com.edensilvestre.maganimedia.utils;

public class Config {

    public static boolean isAdsEnabled = true; // REPLACE true TO false IF YOU WANT TO TURN OFF ADS

    // Google AdMob official test IDs - replace with your real AdMob IDs before production release
    public static String ADMOB_SMALL_BANNER_AD_ID = "ca-app-pub-3940256099942544/6300978111";
    public static String ADMOB_INTER_AD_ID = "ca-app-pub-3940256099942544/1033173712";

    public static int SHOW_INTER_ON_CLICKS = 3;

    public static String ONESIGNAL_APP_ID = "a92c15c0-1702-4c4a-b6be-e78b5f9c703c";

    // Blogger RSS/Atom feed endpoints (no Blogger API v3 required)
    public static final String BLOG_BASE_URL = "https://maganimedia.blogspot.com";
    public static final String RSS_POSTS_URL = BLOG_BASE_URL + "/feeds/posts/default";
    public static final String RSS_COMMENTS_URL = BLOG_BASE_URL + "/feeds/comments/default?alt=rss&max-results=5";
}
