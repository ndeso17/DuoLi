# Phase 1 — Application Analysis: com.duolingo 6.109.5

## Identity
- Package: `com.duolingo`
- Version: `6.109.5` (code 2520)
- Split APK set (`BelajarBahasa_Ori.apks`): base.apk + arm64_v8a + xxhdpi
- 10 DEX files (classes.dex..classes10.dex), heavy Kotlin + Jetpack Compose
- Third-party ad SDKs bundled: Meta audience_network, ByteDance/Pangle, ironSource

## Feature mapping (where each concern lives)

### Hearts / Energy — local model, remote authoritative
- `com.duolingo.core.energy.models.EnergyConfig` — immutable value class:
  - field `a:I` = current energy
  - field `b:I` = max energy
  - field `i:Z` = (current == max)
  - ctor `(IIJJJIJLjava/lang/Integer;)V`
  - ctor computes `i` from `a==b`; also has `b(I)` / `c(I)` copy helpers
- Energy is read by direct field access across ~25 sites (`bwc`, `gjd`,
  `kac0`, `ssz`, `te40`, etc.) — no single getter to hook. Best interception
  point = the ctor (every EnergyConfig instance passes through it).
- `com.duolingo.data.user.User` field `F0:EnergyConfig`, `G0:boolean`
  (`unlimitedEnergyAvailableAsAFreeUser`).
- Server note: lesson start / energy spend is validated server-side. Client
  override only affects local display & gating checks.

### Premium / subscription — local flag + server state
- `com.duolingo.data.user.SubscriberLevel` enum: `GOLD, PREMIUM, FREE, LITE, UNKNOWN`
  - `hasSubscription()Z`: true for GOLD/PREMIUM, false for FREE/LITE/UNKNOWN
  - This is the central gate called by User ctor + serializers + UI.
- `User.D0:SubscriberLevel`, `User.S0/T0` booleans derived from
  `hasSubscription() || z || ...` in ctor (ad-free / super flags).
- Server note: actual paid entitlement is server-side. Client hook fakes the
  local check; backend API calls remain whatever the real account is.

### Ads — local decision layer
- `com.duolingo.data.ads.AdsConfig.c()Z` — returns true if any ad unit enabled.
- `com.duolingo.ads.InterstitialAdScreenHelper$ShowInterstitialResult`
  enum: SHOW_AD / SKIP / INCREMENT_SCREEN.
- SDKs: Meta, Pangle/ByteDance, ironSource. Ad unit config comes from server
  in AdsConfig; hooking `c()` makes local layer think none enabled.

## Feasibility verdict
| Feature | Feasible via runtime hook | How |
|---------|---------------------------|-----|
| Unlimited hearts (local) | Yes | EnergyConfig ctor args |
| Premium unlock (local view) | Yes | SubscriberLevel.hasSubscription() |
| Remove ads (local) | Yes | AdsConfig.c() |
| Server-side account state | **No** | server authoritative; out of scope |

## Reference mods inspected
- `BelajarBahasa_Mod1.apk` = com.duolingo 6.109.7
- `BelajarBahasa_Mod2.apk` = com.duolingo 6.100.3
- Both are different base versions (not injected patch dexes). Their `User`
  class made `S0/T0` non-final to allow field override — confirming the
  field-based strategy; our module instead uses methods to stay version-safe.
