from pathlib import Path
import re, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parent.parent
assets=root/'app/src/main/assets'
js=(assets/'games.js').read_text()
html=(assets/'index.html').read_text()
gradle=(root/'app/build.gradle').read_text()
manifest=(root/'app/src/main/AndroidManifest.xml').read_text()
native=(root/'app/src/main/java/com/flashdengames/app/MainActivity.java').read_text()
assert "applicationId 'com.flashdengames.app'" in gradle
assert 'ca-app-pub-3940256099942544/1033173712' in gradle
assert 'ca-app-pub-5609527390260492' not in gradle
assert 'productionAdsEnabled=false' in (root/'admob-production.properties').read_text()
assert 'connect-src \'none\'' in html
assert not re.search(r'\b(?:fetch|WebSocket|XMLHttpRequest)\s*\(',js)
assert not re.search(r'(?i)tranzak|moncash|natcash|paryaj|payout',js)
assert 'setAllowFileAccess(false)' in native and 'setAllowContentAccess(false)' in native
assert 'return !ENTRY.equals' in native and '403,"Blocked"' in native
assert 'setJavaScriptCanOpenWindowsAutomatically(false)' in native
assert "completedExit',id" in js and 'if(panel.hidden)native' in js
assert 'if(round===total)' in js
assert not re.search(r'function start(?:TempleRun|CarRacing)|MRJTTTBridge',js)
assert manifest.count('android.permission.')==2, 'Unexpected explicit permission'
ET.fromstring(manifest)
for f in re.findall(r'(?:src|href)="([^"]+)"',html): assert (assets/f).exists()
print('PASS: configuration, offline isolation, app identity, ad test IDs, manifest and asset references')
