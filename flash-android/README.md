# Flash Den Games — Android internal-test edition
Application ID: `com.flashdengames.app` • version `0.1.0-internal`.

This is the first free, standalone Android test implementation, on a separate branch. The production website and server remain unchanged. The native Activity bundles local game assets instead of opening the production site, with HTTPS asset loading and outbound web requests blocked. The project contains local Gomoku and Morpion series (2/4/6/8/10 rounds, bot or two players on one device), plus 10 local games adapted from the owner's existing Flash game source. The interface uses the navy/gold Flash identity and the existing localization module; the quiz bank and some inherited dynamic texts still need a complete multilingual audit. Chess uses the inherited simplified rules. The new local edition does not claim that it has the full online feature set.

## Ads
The project uses the existing native AdMob controller, UMP consent and the pure Java policy. Both build variants use Google sample IDs: no live publisher revenue is collected. The actual new AdMob IDs are stored separately in `admob-production.properties` (disabled). Because this local edition has no accounts or purchases, it is a free test guest edition. Future connected accounts must have server-verified entitlements; Premium and unknown status must never request/show ads. The existing controller is invoked after two fully completed local Gomoku/Morpion series, only on the explicit return to the games hub; at least 120 seconds between display attempts. An unavailable ad never blocks a game. No banner or rewarded ad was added, per the owner's decision to add those later.

## Build verification
GitHub Actions workflow **Flash Android internal validation** on branch `android-flash-internal` runs the release-independent checks, mobile Chromium smoke tests, Gradle debug APK and release bundle builds. It has read-only repository permissions. The debug APK is for direct device installation, not store publishing. The release AAB is unsigned and for build verification, not yet suitable for Play Console. Build locally using Android Studio / SDK 36 / JDK 17 / Gradle 8.13:
```
sh tests/run-policy.sh
python3 tests/check-assets.py
gradle :app:assembleDebug :app:bundleRelease
```
The local container has no Android SDK or working Chromium executable, so local Android compilation, UI smoke testing and real-device checks are not claimed. The standalone Java policy test and static asset validation have passed.

## Before Play internal / closed testing
- Verify package ID matches the exact one entered in Play Console, and build and install the debug APK on a physical Android phone.
- Resolve any workflow/test failures; perform actual gameplay, back navigation, language and accessibility checks on devices; improve offline UI and inherited games as needed.
- Choose and protect the owner's permanent upload key; sign the release AAB with that key. Do not commit the keystore, passphrase or credentials. Do not upload the unsigned bundle or debug APK to Play.
- Determine desired initial scope with owner: local-only tests versus a connected safe Android release. Online matches, invitations, rankings, tournaments, championship, video/voice, comments, login, archives and Premium are not present in this internal edition. They require a separate store-compliant server/API scope, verified entitlement and moderation. Do not route Android users into the unmodified commercial website or its payment/betting flows. Existing web functionality remains unchanged.
- Keep real-money bets, cash-wallet funding, withdrawals and linked flows out of the store-compatible edition, including server-side enforcement before connected features are added.
- Determine target audience, review actual data collection, privacy policy, UMP and app-ads.txt, store disclosures, Play Billing for digital goods and export/developer-policy declarations. Complete the listing and valid account/app readiness review before real ads.
- Run the internal test first, then a genuine closed test with the required number of opted-in test participants and duration. Do not request production until the final release meets all actual policies.

References: https://developer.android.com/develop/ui/views/layout/webapps/load-local-content ; https://developers.google.com/admob/android/next-gen/interstitial ; https://support.google.com/googleplay/android-developer/answer/14151465
