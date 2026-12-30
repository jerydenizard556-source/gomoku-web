# Flash Den Games — Native AdMob integration, test stage

**Status: Android SDK diagnostic project; not the public Android version of Flash Den Games.**
This directory is isolated from the production website. It must not be published as a game or a Play Store release. The diagnostic host simulates the match lifecycle so the SDK can be tested without touching player accounts, ratings, wallet, payouts or matches.

## Owner-provided settings

Registered app: Flash Den Games (Android). The standard interstitial unit is `Flash_Apres_Match_Standard`. The actual AdMob app and standard ad unit identifiers are stored in `admob-production.properties`. These are publisher identifiers, not API credentials. The earlier partner-bidding unit is not used.

Production ads are **disabled**. The debug-only application uses Google's official sample app ID and interstitial test ID. Use test ads only until the native app and account are approved. The test application ID `com.flashdengames.adtest` is intentionally separate from the final Play package ID, which has not been chosen.

## Build and run the diagnostic host

1. Install Android Studio and Android SDK Platform 36, using a full JDK 17 and Gradle 8.13. Open this directory as a Gradle project and sync.
2. Select the debug variant and run it on an emulator or Android device with Google Play services. Alternatively, with Gradle 8.13 installed run `gradle :app:assembleDebug`.
3. The first launch checks consent. For the diagnostic host only, select **Kont gratis (tès)** and wait for a test ad. Simulate two complete series and return to the lobby after each. No ad should load or show for a Premium or unknown account. No network/ad failure may obstruct the game.
4. Use `sh tests/run.sh` to execute the pure Java rules tests independently of Android.

The native project uses GMA Next-Gen SDK 1.7.0 and UMP 4.0.0. No release build variant is enabled. No actual store publishing, revenue impression, SDK runtime/Gradle build or device testing is claimed.

## Approved placement and conservative default frequency

- One interstitial **at most every two completed match series**, with at least 120 seconds between opportunities. This is a provisional default chosen to avoid disrupting play.
- Show only when the player explicitly returns to the lobby after reading the final result. Never in the middle of a round, at a rematch prompt, while a series has remaining rounds, for spectators, or in a money match.
- If consent, ad readiness, foreground status or Premium entitlement is uncertain, skip the visual placement and return to the lobby immediately. Failed or stale ads do not pause or interrupt matches.
- Premium players do not receive ads; unknown entitlement also blocks ad requests and placement.
- Manual entitlement buttons in the diagnostic activity are **test-only** and must not be part of the real app. The production host must use trusted server-verified subscription status.
- UMP consent is refreshed on launch. The ad SDK is initialized only when consent permits requests and the verified account is free. A user-accessible privacy options control is displayed when UMP requires it.

## Integration into the real app (remaining work)

The existing web project runs in the browser and has no Android application project. Do not point a store distribution at the unmodified public website or use this diagnostic host as the production app.

1. Create the real Android app and choose its permanent application ID; import the controller and pure policy classes, not the diagnostic Activity. Package only the store-compatible game and account functionality. Preserve current production web functionality separately.
2. On Android, use the authenticated server's verified match-series state. The existing web UI consumes `data.series_complete` and `onlineGameOver`; the Android integration needs an equivalent trusted final-series identifier and state. Wait until the player explicitly leaves the completed series and the lobby is rendered before calling `onCompletedMatchExit`. Do not call the controller automatically in network state updates, on every round, on abandonment of an unfinished series, or on replay.
3. Wire `setVerifiedEntitlement` to server-verified Play Billing purchase/subscription entitlement; verify purchases on the backend before granting Premium. Never infer Premium from client-side UI, manual switches, or a locally editable preference. On logout, account change, expiration or failed validation, set UNKNOWN until resolved. Call lifecycle methods, privacy entry point and close on host destruction.
4. Remove access to real-money betting, stakes, cash wallets used for betting, payout and associated links/flows from the Android distribution, including server-side authorization. Review all tournament and championship flows for paid entry or cash-prize mechanics. Do not bypass store review by hiding controls or linking out. For digital Premium purchases in the Play version, implement compliant Play Billing; no direct alternative checkout unless an applicable Google program specifically permits it.
5. Configure AdMob Privacy & messaging, create/publish the privacy policy and data safety declaration, set up app-ads.txt ownership verification on the store's listed developer website, and resolve app readiness/payment requirements. Test on-device with test ads, including denied consent and Premium, before enabling the real IDs in a reviewed signed release.
6. Link the app's supported store listing in AdMob and complete the required Google Play publishing and AdMob review. Only after readiness and a documented release review should the actual standard unit be activated.

## Upstream references

- https://developers.google.com/admob/android/next-gen/quick-start
- https://developers.google.com/admob/android/next-gen/interstitial/single-load
- https://developers.google.com/admob/android/privacy
- https://developer.android.com/build/releases/agp-8-13-0-release-notes
- https://support.google.com/googleplay/android-developer/answer/9877032
- https://support.google.com/googleplay/android-developer/answer/9858738

## Verification completed

The pure Java post-match policy tests cover 21 assertions (including unfinished games, non-lobby transitions, spectators, cash matches, rematch, unknown/Premium, duplicates, no-ad cases, rate limit and account resets). The Android SDK isn't installed in the current executor, so native compilation and real-device ad testing remain open. The code follows the currently documented Next-Gen SDK APIs; successful mobile build must still be verified.
