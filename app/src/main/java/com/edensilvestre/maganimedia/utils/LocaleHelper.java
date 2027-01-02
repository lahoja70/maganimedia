package com.edensilvestre.maganimedia.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * Handles automatic device/country language detection, strict EN/ES/PT language selection,
 * hreflang/lang metadata injection, and hiding the Google Translate top bar in WebViews.
 */
public class LocaleHelper {

    public static final String PREFS_NAME = "app_settings";
    public static final String KEY_LANG_CODE = "pref_lang_code";
    public static final String KEY_HAS_CHOSEN = "has_chosen_language";
    public static final String KEY_PENDING_RELOAD = "pending_locale_reload";

    public static final String[] SUPPORTED_CODES = {"es", "en", "pt"};
    public static final String[] SUPPORTED_LABELS = {
            "Español (ES)",
            "English (EN)",
            "Português (PT)"
    };

    public static String normalizeSupportedCode(String rawCode) {
        if (rawCode == null) return "es";
        String lower = rawCode.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("pt")) return "pt";
        if (lower.startsWith("en")) return "en";
        if (lower.startsWith("es")) return "es";
        return "en";
    }

    public static String detectDeviceSupportedLanguage() {
        String deviceLang = Locale.getDefault().getLanguage();
        if (deviceLang == null || deviceLang.trim().isEmpty()) {
            return "es";
        }
        return normalizeSupportedCode(deviceLang);
    }

    public static String getActiveLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_LANG_CODE, "");
        if (saved != null && !saved.trim().isEmpty()) {
            return normalizeSupportedCode(saved);
        }
        return detectDeviceSupportedLanguage();
    }

    public static boolean isTranslationActive(Context context) {
        String lang = getActiveLanguage(context);
        return !"es".equalsIgnoreCase(lang);
    }

    public static void setLanguage(Context context, String langCode, boolean markPendingReload) {
        String normalized = normalizeSupportedCode(langCode);
        String prev = getActiveLanguage(context);
        boolean changed = !normalized.equalsIgnoreCase(prev);

        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_LANG_CODE, normalized)
                .putBoolean(KEY_HAS_CHOSEN, true)
                .putBoolean(KEY_PENDING_RELOAD, markPendingReload && changed)
                .apply();

        LocaleListCompat locales = LocaleListCompat.forLanguageTags(normalized);
        AppCompatDelegate.setApplicationLocales(locales);
    }

    public static boolean consumePendingReload(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean pending = prefs.getBoolean(KEY_PENDING_RELOAD, false);
        if (pending) {
            prefs.edit().putBoolean(KEY_PENDING_RELOAD, false).apply();
        }
        return pending;
    }

    public static int getLanguageIndex(String langCode) {
        String normalized = normalizeSupportedCode(langCode);
        for (int i = 0; i < SUPPORTED_CODES.length; i++) {
            if (SUPPORTED_CODES[i].equalsIgnoreCase(normalized)) {
                return i;
            }
        }
        return 0;
    }

    public static String wrapWithTranslateUrl(String url, String targetLang) {
        if (url == null || url.isEmpty()) {
            return url;
        }
        String lang = normalizeSupportedCode(targetLang);
        if ("es".equalsIgnoreCase(lang)) {
            if (url.contains("maganimedia-blogspot-com.translate.goog")) {
                return url.replace("https://maganimedia-blogspot-com.translate.goog", "https://maganimedia.blogspot.com")
                        .replaceAll("([?&])_x_tr_[^&]*", "")
                        .replace("?&", "?")
                        .replace("/&", "/?")
                        .replaceAll("[?&]$", "");
            }
            return url;
        }
        if (url.contains("translate.goog")) {
            return url.replaceAll("_x_tr_tl=[a-zA-Z-]+", "_x_tr_tl=" + lang)
                    .replaceAll("_x_tr_hl=[a-zA-Z-]+", "_x_tr_hl=" + lang);
        }
        if (url.contains("maganimedia.blogspot.com")) {
            String proxied = url.replace("https://maganimedia.blogspot.com", "https://maganimedia-blogspot-com.translate.goog");
            String sep = proxied.contains("?") ? "&" : "?";
            return proxied + sep + "_x_tr_sl=es&_x_tr_tl=" + lang + "&_x_tr_hl=" + lang;
        }
        return url;
    }

    /**
     * JavaScript injected into WebViews to:
     * 1. Set html[lang] and hreflang link matching the selected language.
     * 2. Permanently hide Google Translate top bar, frames, and tooltips without stopping translation.
     */
    public static String getHideTranslateBarJs(String targetLang) {
        String lang = normalizeSupportedCode(targetLang);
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
                + "    .mm-logo-widget,.mm-nav{display:none!important;}"
                + "    .mm-header{position:relative!important;z-index:2000!important;border-bottom:0!important;box-shadow:none!important;overflow:visible!important;}"
                + "    .mm-header-inner{grid-template-columns:1fr!important;min-height:auto!important;padding:6px 0!important;gap:0!important;overflow:visible!important;}"
                + "    .mm-search-wrap{grid-column:1/-1!important;position:relative!important;z-index:2001!important;overflow:visible!important;}"
                + "    .mm-search-results{z-index:2002!important;}"
                + "    .mm-events-section,.mm-events-wrap,.mm-events-stage,.mm-hero-slider{position:relative!important;z-index:1!important;}"
                + "  ';"
                + "  head.appendChild(st);"
                + "}"
                + "function syncHeroVisibility(){"
                + "  var p=(window.location.pathname||'/').replace(/\\/+$/,'')||'/';"
                + "  var isHome=(p==='/'||p==='/index.html')&&p.indexOf('/search/label/')===-1&&p.indexOf('/p/')===-1;"
                + "  document.querySelectorAll('.mm-hero-slider').forEach(function(el){"
                + "    if(isHome){el.style.removeProperty('display');el.style.removeProperty('visibility');el.style.removeProperty('height');}"
                + "    else{el.style.setProperty('display','none','important');el.style.setProperty('visibility','hidden','important');el.style.setProperty('height','0','important');}"
                + "  });"
                + "}"
                + "function nukeBar(){"
                + "  var sel='iframe.goog-te-banner-frame,.goog-te-banner-frame,.VIpgJd-ZVi9od-ORHb-OEVmcd,#gt-nvframe,#goog-gt-tt';"
                + "  document.querySelectorAll(sel).forEach(function(el){el.style.setProperty('display','none','important');el.style.setProperty('height','0','important');});"
                + "  if(document.body){document.body.style.setProperty('top','0px','important');document.body.style.setProperty('margin-top','0px','important');}"
                + "  syncHeroVisibility();"
                + "}"
                + "nukeBar();"
                + "window.addEventListener('popstate',syncHeroVisibility);"
                + "if(!window.__mgmGtObs && document.documentElement){"
                + "  window.__mgmGtObs=new MutationObserver(nukeBar);"
                + "  window.__mgmGtObs.observe(document.documentElement,{childList:true,subtree:true});"
                + "}"
                + "}catch(e){}"
                + "})();";
    }
}
