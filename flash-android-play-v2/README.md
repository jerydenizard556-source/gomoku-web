# Flash Den Games — Play internal test v2
App ID `com.flashdengames.app`, versionCode 2, versionName 0.2.0-internal.
The actual Flash production revision is the parent of this branch. The build generator bundles that
revision's existing HTML, games, localization and owner-provided art, not the historical local redesign.
The regular Flash game server remains the backend, including account/online features. The Android edition
does not include wallet, deposit, withdrawal, real-money betting, external premium checkout, or the paid
tournament module. The existing championship area remains. All outbound WebSocket messages are checked
against the free-game protocol; native WebView navigation and requests are restricted. The production site,
Vercel deployment and Render services are unchanged. No ads are requested in this connected internal
build pending server-verified premium/consent integration.
The release bundle is unsigned; the owner must sign it using the original upload key offline, and submit
through the existing internal test. Automated tests do not authenticate against production or conduct a
real match, media session, or payment. They do not constitute Play policy approval.
