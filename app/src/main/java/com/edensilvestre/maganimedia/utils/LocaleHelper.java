package com.edensilvestre.maganimedia.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * Handles automatic device/country language detection, manual language selection,
 * hreflang/lang metadata injection, and hiding the Google Translate top bar in WebViews.
 */
public class LocaleHelper {

    public static final String PREFS_NAME = "app_settings";
    public static final String KEY_LANG_CODE = "pref_lang_code";
    public static final String KEY_HAS_CHOSEN = "has_chosen_language";

    public static final String[] SUPPORTED_CODES = {"es", "en", "pt", "fr", "it", "de", "ja"};
    public static final String[] SUPPORTED_LABELS = {
            "Español (Original)",
            "English",
            "Português",
            "Français",
            "Italiano",
            "Deutsch",
            "日本語 (Japanese)"
    };

    public static String getActiveLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_LANG_CODE, "");
        if (saved != null && !saved.trim().isEmpty()) {
            return saved.trim().toLowerCase(Locale.ROOT);
        }
        String deviceLang = Locale.getDefault().getLanguage();
        return (deviceLang != null && !deviceLang.isEmpty())
                ? deviceLang.toLowerCase(Locale.ROOT)
                : "es";
    }

    public static boolean isTranslationActive(Context context) {
        String lang = getActiveLanguage(context);
        return !"es".equalsIgnoreCase(lang);
    }

    public static void setLanguage(Context context, String langCode) {
        String normalized = (langCode == null || langCode.trim().isEmpty())
                ? "es"
                : langCode.trim().toLowerCase(Locale.ROOT);
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_LANG_CODE, normalized)
                .putBoolean(KEY_HAS_CHOSEN, true)
                .putBoolean("pref_translate_english", "en".equalsIgnoreCase(normalized))
                .apply();

        // Apply native Android app locale (values / values-en)
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(normalized);
        AppCompatDelegate.setApplicationLocales(locales);
    }

    public static int getLanguageIndex(String langCode) {
        if (langCode == null) return 0;
        for (int i = 0; i < SUPPORTED_CODES.length; i++) {
            if (SUPPORTED_CODES[i].equalsIgnoreCase(langCode)) {
                return i;
            }
        }
        return 0;
    }

    public static String wrapWithTranslateUrl(String url, String targetLang) {
        if (url == null || url.isEmpty() || targetLang == null || "es".equalsIgnoreCase(targetLang)) {
            return url;
        }
        String cleanUrl = url;
        if (cleanUrl.contains("translate.goog")) {
            // Update target language if already wrapped
            cleanUrl = cleanUrl.replaceAll("_x_tr_tl=[a-zA-Z-]+", "_x_tr_tl=" + targetLang)
                    .replaceAll("_x_tr_hl=[a-zA-Z-]+", "_x_tr_hl=" + targetLang);
            return cleanUrl;
        }
        if (cleanUrl.contains("maganimedia.blogspot.com")) {
            String proxied = cleanUrl.replace("https://maganimedia.blogspot.com", "https://maganimedia-blogspot-com.translate.goog");
            String sep = proxied.contains("?") ? "&" : "?";
            return proxied + sep + "_x_tr_sl=es&_x_tr_tl=" + targetLang + "&_x_tr_hl=" + targetLang;
        }
        return url;
    }

    /**
     * JavaScript injected into WebViews to:
     * 1. Set html[lang] and hreflang link matching the selected language.
     * 2. Permanently hide Google Translate top bar, frames, and tooltips without stopping translation.
     */
    public static String getHideTranslateBarJs(String targetLang) {
        String lang = (targetLang == null || targetLang.isEmpty()) ? "es" : targetLang;
        return "(function(){"
                + "try{"
                + "document.documentElement.setAttribute('lang','" + lang + "');"
                + "var head=document.head||document.getElementsByTagName('head')[0];"
                + "if(head && !document.getElementById('mgm-hreflang')){"
                + "  var lnk=document.createElement('link');"
                + "  lnk.id='mgm-hreflang';lnk.rel='alternate';lnk.hreflang='" + lang + "';lnk.href=window.location.href;"
                + "  head.appendChild(lnk);"
                + "}"
                + "if(head && !document.getElementById('mgm-hide-gt')){"
                + "  var st=document.createElement('style');"
                + "  st.id='mgm-hide-gt';"
                + "  st.innerHTML='"
                + "    iframe.goog-te-banner-frame,.goog-te-banner-frame,"
                + "    iframe.skiptranslate,.skiptranslate:not(#google_translate_element),"
                + "    .VIpgJd-ZVi9od-ORHb-OEVmcd,.VIpgJd-ZVi9od-aZ2wEe-wOHMyf,"
                + "    .VIpgJd-ZVi9od-l4eHX-hSRGPd,#gt-nvframe,#goog-gt-tt,"
                + "    .goog-tooltip,.goog-tooltip:hover,.goog-te-balloon-frame{"
                + "      display:none!important;visibility:hidden!important;"
                + "      height:0!important;max-height:0!important;opacity:0!important;pointer-events:none!important;"
                + "    }"
                + "    html,body{top:0px!important;margin-top:0px!important;position:static!important;}"
                + "  ';"
                + "  head.appendChild(st);"
                + "}"
                + "function nukeBar(){"
                + "  var sel='iframe.goog-te-banner-frame,.goog-te-banner-frame,.VIpgJd-ZVi9od-ORHb-OEVmcd,#gt-nvframe,#goog-gt-tt';"
                + "  document.querySelectorAll(sel).forEach(function(el){el.style.setProperty('display','none','important');el.style.setProperty('height','0','important');});"
                + "  if(document.body){document.body.style.setProperty('top','0px','important');document.body.style.setProperty('margin-top','0px','important');}"
                + "}"
                + "nukeBar();"
                + "if(!window.__mgmGtObs && document.documentElement){"
                + "  window.__mgmGtObs=new MutationObserver(nukeBar);"
                + "  window.__mgmGtObs.observe(document.documentElement,{childList:true,subtree:true});"
                + "}"
                + "}catch(e){}"
                + "})();";
    }
}
