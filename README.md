# BelajarBahasa Hook — LSPosed Module

Standalone runtime-instrumentation module for **com.duolingo**. Does **not**
touch the original APK. Hooks install at process load through LSPosed.

## What it does

| Toggle | Hook target | Effect |
|--------|-------------|--------|
| Module enabled | gate | master switch, reads all others |
| Unlimited hearts / energy | `EnergyConfig.<init>` | forces current=max=cap on every construct |
| Premium (super) unlocked | `SubscriberLevel.hasSubscription()` + `User.D0` | reports subscription everywhere |
| Remove ads | `AdsConfig.c()` | ad-enabled check returns false |

Client-side only. Server-authoritative values (account state, purchases) are
unchanged. These hooks change what the **local process believes**, not what the
backend stores.

## Hook targets (verified against com.duolingo 6.109.5)

```
com.duolingo.data.user.SubscriberLevel   ->  hasSubscription()Z
com.duolingo.core.energy.models.EnergyConfig -> <init>(IIJJJIJLjava/lang/Integer;)V
    args[0]=current(a)  args[1]=max(b)
com.duolingo.data.ads.AdsConfig          ->  c()Z
com.duolingo.data.user.User              ->  field D0 (SubscriberLevel)
```

All calls are wrapped in try/catch — a missing class/method (version drift) logs
and skips that hook; the module never crashes the host.

## Build

```bash
cd BelajarBahasaModule
./gradlew assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

Toolchain: AGP 8.7.3, Gradle 8.11.1, compileSdk 36, minSdk 24, JDK 17.

## Install on device

1. Install LSPosed (Magisk/Zygisk or KernelSU) and its manager.
2. `adb install BelajarBahasaHook-debug.apk`
3. LSPosed Manager → Modules → enable **BelajarBahasa Hook**.
4. Scope: **com.duolingo** (pre-declared in `res/values/arrays.xml`).
5. Open the module's launcher icon → set toggles → Save.
6. Force-stop and reopen Duolingo.

## Test / verify

- Launch the module app: all four checkboxes + energy cap field render.
- In LSPosed Manager, scope shows `com.duolingo` only (no other app hooked).
- `adb logcat | grep NIKA/BB` shows:
  - `loaded into com.duolingo proc=com.duolingo`
  - `hearts hook installed (cap=...)`
  - `premium hook: hasSubscription() -> true`
  - `ads hook: AdsConfig.c() -> false`
- Disable module → relaunch → logs say `module disabled, skipping`; app behaves stock.
- Original APK untouched: `sha256sum BelajarBahasa_Ori.apks` unchanged.

## Stability / compatibility notes

- Field `User.D0` is renamed in some versions (observed `F0/G0` present in
  6.109.7). The `setObjectField` is guarded and non-fatal; the reliable
  `hasSubscription()` hook still covers premium gating.
- `EnergyConfig` ctor fires on data reload/network sync. If the app is already
  loaded, hearts refresh on next sync.
- Hooks are package-scoped (`com.duolingo` only), never global.
- Recursive hooks avoided: `hasSubscription` replaced via `returnConstant`
  (no re-entry); ctor hooks only set args/fields.
