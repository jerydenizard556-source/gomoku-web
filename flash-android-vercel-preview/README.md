# Flash Den Games — private connected Vercel preview
This separate Android validation build directly loads the owner's live deployment at
https://mrjerygomoku.vercel.app/ with no rewrite of its UI, assets, games, accounts,
or server. It uses an isolated preview app ID (com.flashdengames.app.preview) and
does not replace the existing Play internal test. Only the debug APK is built.
Camera and microphone permissions are scoped to the two verified Flash domains and
requested at runtime. Profile/image file selection uses Android's document picker.
External HTTPS pages open in the system browser. No persistent native JavaScript bridge or
ad requests; the existing test AdMob code is kept in the other project.

The live website includes a checkout/payment wallet and currently inactive betting
UI. This project is for private engineering/QA, not Google Play distribution.
Do not promote, upload or list it as a Play release without resolving Google Play
payments/real-money gaming policy, audience/account/declarations, ads consent,
and real-device functional and security testing. No Play submission is automated.
There is no guarantee external checkout callbacks work in WebView; verify on a
private test environment without real transactions. No payment tests are automated.
Production web code and services are deliberately untouched.

## Android public UI validation
The Activity delegates Android Back from the public login/registration and About
screens to Flash's existing page controls (no deployment or UI markup changes).
The private instrumentation exercises the real HTTPS public home and catalog,
mobile viewport, language controls, About, registration/18+ field, login and
password-reset navigation on an Android emulator. It checks declared camera/mic
permissions and secure media API availability, but does not start media streams.
It does not submit credentials, send password-reset mail, create accounts,
join matches, or execute payment. The workflow reports explicit failure if
an emulator is unavailable. Production accounts and services remain unchanged.
