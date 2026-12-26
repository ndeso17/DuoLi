package com.nika.belajarbahasa;

import android.content.SharedPreferences;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

/**
 * Runtime hooks for com.duolingo.
 *
 * Everything here is client-side only. No server value is altered; the app
 * talks to Duolingo's backend with its normal requests. These hooks only change
 * what the local process *believes* about hearts/energy, subscription level and
 * ad gating. Anything the server enforces server-side is unaffected.
 */
public class HookEntry implements IXposedHookLoadPackage {

    private static final String TAG = "NIKA/BB";
    private static final String TARGET = "com.duolingo";

    private Config cfg;

    @Override
    public void handleLoadPackage(LoadPackageParam lpparam) {
        if (!TARGET.equals(lpparam.packageName)) return;

        cfg = new Config();
        if (!cfg.moduleEnabled()) {
            log("module disabled, skipping");
            return;
        }

        ClassLoader cl = lpparam.classLoader;
        log("loaded into " + lpparam.packageName + " proc=" + lpparam.processName);

        if (cfg.unlimitedHearts()) hookHearts(cl);
        if (cfg.premium())         hookPremium(cl);
        if (cfg.noAds())           hookAds(cl);
    }

    // ---- Hearts / Energy -------------------------------------------------
    // EnergyConfig(int current, int max, long a, long b, long c, int d, long e,
    //              Integer f)  ->  field a=current, b=max
    private void hookHearts(ClassLoader cl) {
        try {
            XposedHelpers.findAndHookMethod(
                    "com.duolingo.core.energy.models.EnergyConfig",
                    cl,
                    "<init>",
                    int.class, int.class, long.class, long.class,
                    long.class, int.class, long.class, Integer.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam p) {
                            int cap = cfg.energyCap();
                            p.args[0] = cap; // current
                            p.args[1] = cap; // max
                        }
                    });
            log("hearts hook installed (cap=" + cfg.energyCap() + ")");
        } catch (Throwable t) {
            log("hearts hook failed: " + t);
        }
    }

    // ---- Premium / subscription -----------------------------------------
    private void hookPremium(ClassLoader cl) {
        try {
            // hasSubscription() is the single gate most super-only UI uses.
            XposedHelpers.findAndHookMethod(
                    "com.duolingo.data.user.SubscriberLevel",
                    cl, "hasSubscription",
                    XC_MethodReplacement.returnConstant(Boolean.TRUE));
            log("premium hook: hasSubscription() -> true");
        } catch (Throwable t) {
            log("premium hook failed: " + t);
        }

        // Force the User's stored subscription level to GOLD right after it is
        // built, so direct field reads (not just hasSubscription callers) see it.
        try {
            Class<?> userCls = XposedHelpers.findClass("com.duolingo.data.user.User", cl);
            Class<?> lvlCls  = XposedHelpers.findClass("com.duolingo.data.user.SubscriberLevel", cl);
            final Object gold = XposedHelpers.getStaticObjectField(lvlCls, "GOLD");

            XposedBridge.hookAllConstructors(userCls, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        XposedHelpers.setObjectField(p.thisObject, "D0", gold);
                    } catch (Throwable ignored) {}
                }
            });
            log("premium hook: User.D0 -> GOLD on construct");
        } catch (Throwable t) {
            log("premium field hook failed (non-fatal): " + t);
        }
    }

    // ---- Ads -------------------------------------------------------------
    // AdsConfig.c() returns true when at least one ad unit is enabled.
    private void hookAds(ClassLoader cl) {
        try {
            XposedHelpers.findAndHookMethod(
                    "com.duolingo.data.ads.AdsConfig",
                    cl, "c",
                    XC_MethodReplacement.returnConstant(Boolean.FALSE));
            log("ads hook: AdsConfig.c() -> false");
        } catch (Throwable t) {
            log("ads hook failed: " + t);
        }
    }

    private static void log(String m) {
        XposedBridge.log(TAG + ": " + m);
    }
}
