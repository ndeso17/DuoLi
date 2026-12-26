package com.nika.belajarbahasa;

import android.content.SharedPreferences;

import de.robv.android.xposed.XSharedPreferences;

/** Reads hook toggles from the module's own preferences (written by SettingsActivity). */
public class Config {

    private final SharedPreferences sp;

    public Config() {
        XSharedPreferences x = new XSharedPreferences(BuildConfig.APPLICATION_ID, SettingsActivity.PREFS);
        x.makeWorldReadable();
        x.reload();
        this.sp = x;
    }

    boolean moduleEnabled() { return sp.getBoolean(SettingsActivity.KEY_ENABLED, true); }
    boolean unlimitedHearts(){ return sp.getBoolean(SettingsActivity.KEY_HEARTS, true); }
    boolean premium()       { return sp.getBoolean(SettingsActivity.KEY_PREMIUM, true); }
    boolean noAds()         { return sp.getBoolean(SettingsActivity.KEY_NOADS, true); }
    int energyCap()         { return sp.getInt(SettingsActivity.KEY_CAP, 9999); }
}
