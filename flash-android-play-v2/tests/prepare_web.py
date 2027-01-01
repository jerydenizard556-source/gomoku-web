"""Derive the Android free-play UI from the pinned Flash production source.
No production modifications; Premium is read-only and payment features are absent.
"""
import argparse, pathlib, re, shutil
from html.parser import HTMLParser

REMOVED_IDS={
 "walletTopBtn","dashboardBetCard","dashboardTournamentCard","walletBtn",
 "flashParyajScreen","walletScreen","tournamentScreen","flash-paryaj-public-script",
 "tranzakCardModal","fxTournamentTile","fxPrizeTile",
}
class StripFinancialUI(HTMLParser):
 def __init__(self,s):
  super().__init__(convert_charrefs=False);self.s=s;self.pos=[0]
  for x in s.splitlines(keepends=True):self.pos.append(self.pos[-1]+len(x))
  self.stack=[];self.spans=[];self.seen=set()
 def index_offset(self):
  l,c=self.getpos();return self.pos[l-1]+c
 def handle_starttag(self,tag,attrs):
  a=dict(attrs);i=a.get("id","");start=self.index_offset()
  remove=(i in REMOVED_IDS or "dash-balance-card" in (a.get("class") or "").split() or
          (tag=="button" and "peman" in (a.get("data-flash-chat-prompt") or "").lower()) or
          (tag=="option" and a.get("value")=="payment"))
  if i in REMOVED_IDS:self.seen.add(i)
  if tag not in {"area","base","br","col","embed","hr","img","input","link","meta","param","source","track","wbr"}:
   self.stack.append((tag,start,remove))
  elif remove:self.spans.append((start,start+len(self.get_starttag_text())))
 def handle_startendtag(self,tag,attrs):pass
 def handle_endtag(self,tag):
  for j in range(len(self.stack)-1,-1,-1):
   if self.stack[j][0]!=tag:continue
   _,start,remove=self.stack[j];del self.stack[j:]
   if remove:self.spans.append((start,self.s.index(">",self.index_offset())+1))
   break
 def result(self):
  self.feed(self.s)
  assert {"walletScreen","tournamentScreen","flashParyajScreen","flash-paryaj-public-script","tranzakCardModal"}<=self.seen
  s=self.s
  merged=[]
  for start,end in sorted(self.spans):
   if merged and start<=merged[-1][1]:merged[-1]=(merged[-1][0],max(end,merged[-1][1]))
   else:merged.append((start,end))
  for a,b in reversed(merged):s=s[:a]+s[b:]
  return s

def once(s,old,new):
 assert s.count(old)==1, f"Expected exactly one match: {old[:100]}"
 return s.replace(old,new,1)

CSP="default-src 'none'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob: https://images.unsplash.com; media-src 'self' blob: data:; font-src 'self' data:; connect-src wss://gomoku-server-5h60.onrender.com https://mrjerygomoku.vercel.app/api/flash-ai-eligibility https://mr-jery-control-center.onrender.com/premium/my-status; object-src 'none'; base-uri 'none'; form-action 'none'; frame-src 'none'; worker-src 'none'"
GUARD="""// Free-play Android edition: restrict the protocol to known ordinary game/account actions.
const flashPlayActions=new Set('camera_join camera_leave camera_signal cancel_match change_username chat create find_match invite_player invite_response join leaderboard leave_match live_matches login logout_session match_history move online_players password_reset_confirm password_reset_request reconnect register rematch_request rematch_response reset restore_session room_reaction stop_watching support_age_confirm support_ai_chat support_ai_status support_history support_submit undo_request undo_response update_avatar voice_join voice_leave voice_mute voice_signal watch mopyon_live_matches mopyon_watch championship_list championship_detail championship_chat_history championship_join championship_launch championship_chat championship_match_start championship_create'.split(' '));
function flashPlayGuardSocket(s){
 const send=s.send.bind(s);
 s.send=function(raw){
  let m;try{m=JSON.parse(raw);}catch(e){throw new Error('Unsupported game request');}
  if(!m||!flashPlayActions.has(m.type)||Object.keys(m).some(k=>/stake|wager|bet_|paryaj|payment|payout|withdraw|deposit|commission|entry_fee|prize|currency/i.test(k)))
    throw new Error('This action is unavailable in Flash Den Games for Android.');
  return send(raw);
 };
 return s;
}
"""
def prepare(root,out,check_assets=True):
 s=(root/'index.html').read_text()
 # Replace original Premium purchase surface in full, before stripping financial UI.
 a=s.index('<section id="premiumScreen"');b=s.index('</section>',a)+len('</section>')
 s=s[:a]+'''<section id="premiumScreen" class="screen premium-page">
 <div class="premium-heading">
  <span class="premium-crown" aria-hidden="true">♛</span>
  <p class="premium-kicker">FLASH MEMBERSHIP</p>
  <h1>Flash <em>Premium</em></h1>
  <p class="premium-intro" id="flashPremiumIntro" data-i18n="premiumReadOnlyIntro"></p>
 </div>
 <div class="premium-checkout wallet-box flash-premium-membership">
  <h2 id="flashPremiumHeading" data-i18n="premiumReadOnlyHeading"></h2>
  <p id="flashPremiumState" role="status" aria-live="polite" data-i18n="premiumReadOnlyState"></p>
  <div id="flashPremiumDetails" hidden><strong id="flashPremiumPlan"></strong><p id="flashPremiumExpiry" data-i18n="premiumReadOnlyExpiry"></p></div>
  <button id="flashPremiumRefresh" class="primary-pay premium-submit" type="button" data-i18n="premiumReadOnlyRefresh"></button>
 </div>
 <button class="back-button" id="premiumBack" type="button" data-i18n="premiumReadOnlyBack">←</button>
 </section>
 <style>
 #flashPremiumDetails[hidden],#flashPremiumBadge[hidden]{display:none!important}
 .flash-premium-membership #flashPremiumState{font-size:15px;color:#c8d4e3;margin:18px 0}
 .flash-premium-membership #flashPremiumState[data-kind="active"]{color:#86efac}
 .flash-premium-membership #flashPremiumState[data-kind="error"]{color:#fca5a5}
 #flashPremiumPlan{font-size:30px;letter-spacing:2px;color:#f4d57e}
 #flashPremiumExpiry{font-size:14px;color:#c8d4e3}
 #flashPremiumBadge{color:#f4d57e;font-size:11px;letter-spacing:.4px;font-weight:800}
 </style>'''+s[b:]
 s=once(s,'<small>Chwazi oswa jere abònman Premium ou.</small>','<small id="flashPremiumCardStatus" data-i18n="premiumReadOnlyCard">Premium</small>')
 s=once(s,'<small id="dashboardLevel">Niveau 1</small>','<small id="dashboardLevel">Niveau 1</small><small id="flashPremiumBadge" hidden></small>')
 s=StripFinancialUI(s).result()
 # Remove original top click listener; new isolated membership JS owns both entry points.
 a=s.index("document.getElementById('premiumTopBtn')?.addEventListener")
 b=s.index("document.getElementById('premiumBack')",a)
 s=s[:a]+s[b:]
 s=once(s,'function updateAccountDisplay() {','function updateAccountDisplay() {\n    if(!accountConnected)window.flashPremiumReset?.();')
 s=once(s,'target.classList.add("active");','target.classList.add("active");\n        if(id==="premiumScreen")window.flashPremiumRefresh?.(true);\n        else if(id==="accountMenuScreen")window.flashPremiumRefresh?.();')
 anchor="window.FlashGameI18n?.setLanguage(lang);"
 s=once(s,anchor,anchor+"window.flashPremiumPaint?.();")

 # The pinned source references a missing legacy SVG; use the existing owner-supplied hero.
 if not (root/'assets/gomoku-arena-hero.svg').is_file():s=s.replace('/assets/gomoku-arena-hero.svg','/flash-hero.webp')
 s=once(s,'<head>','<head>\n<meta http-equiv="Content-Security-Policy" content="'+CSP+'">')
 s=once(s,'const WALLET_API_URL = "https://mr-jery-wallet.onrender.com";',GUARD)
 # The direct Challenge card previously led to Wallet; use the existing free-game invitation flow.
 s=once(s,"document.getElementById('dashboardChallengeCard')?.addEventListener('click',openWalletFromDashboard);","document.getElementById('dashboardChallengeCard')?.addEventListener('click',()=>document.getElementById('accountOnlineBtn')?.click());")
 s=once(s,'function showScreen(id) {','''function showScreen(id) {
    if(["walletScreen","flashParyajScreen","tournamentScreen"].includes(id)) id=accountConnected?"accountMenuScreen":"landingScreen";''')
 s=once(s,'socket = new WebSocket(SERVER_URL);','socket = flashPlayGuardSocket(new WebSocket(SERVER_URL));')
 # Completely remove the original Wallet API, Tranzak SDK and checkout implementation.
 a=s.index('/* ==================================================\n   Flash Wallet')
 b=s.index('/* ==================================================\n   LANDING / LANGUAGE',a)
 s=s[:a]+'''/* Android free-play edition: no financial API or checkout. */
async function walletRequest(){throw new Error("Unavailable in the Android free-play edition.");}
'''+s[b:]
 s=once(s,'function tournamentSend(type,payload={}) {','function tournamentSend(type,payload={}) {return false;\n/* Disabled in this free-play build. */')
 # Don't run payment-related tournament initialization when the server advertises its mode.
 s=once(s,'if (data.type === "server_config") { tournamentTestMode=String(data.gomoku_mode||"live").toLowerCase()==="test"; applyTournamentModeUI(); if(tournamentTestMode)updateTournamentCreationFeePreview(); return; }','if (data.type === "server_config") { return; }')
 # Refuse paid or financial tournament events, including unsolicited or old sessions.
 marker='if (data.type === "match_history_result")'
 s=once(s,marker,'''if(typeof data.type==="string" && /^(?:tournament_|paryaj_|bet_|wallet_|payment_)/i.test(data.type)) return;
                if(data.stake_amount||data.wager_amount||data.bet_id||data.paryaj_id||data.payment_url) return;
                '''+marker)
 s=once(s,'window.location.assign(result.payment_url);','throw new Error("Payments are unavailable in this edition.");') if s.count('window.location.assign(result.payment_url);')==1 else s.replace('window.location.assign(result.payment_url);','throw new Error("Payments are unavailable in this edition.");')
 # Remove payment call sites from DOM and ensure accidental actions cannot navigate.
 assert 'https://mr-jery-wallet.onrender.com' not in s
 assert 'api.tranzak.co/js' not in s
 assert 'id="premiumScreen"' in s and 'id="premiumTopBtn"' in s and 'id="premiumBtn"' in s
 for identifier in ['walletPremiumPlan','walletPremiumMethod','walletPremiumProof','walletPremiumSubmit','walletPremiumPreview']:
  assert not re.search(r'\bid=["\x27]'+identifier+r'["\x27]',s)
 assert 'data-premium-plan' not in s
 s=once(s,'</body>','<script src="/premium-status.js"></script></body>')
 for i in REMOVED_IDS:assert not re.search(r'\bid=["\']'+re.escape(i)+r'["\']',s)
 assert not re.search(r'id=["\']dashboardDeposit',s)
 assert 'flashPlayGuardSocket(new WebSocket(SERVER_URL))' in s
 out.mkdir(parents=True,exist_ok=True)
 (out/'index.html').write_text(s)
 shutil.copyfile(pathlib.Path(__file__).with_name('premium-status.js'),out/'premium-status.js')
 for name in ('games.js','games.css','flash-universe.css','flash-localization-v2.js'):
  shutil.copyfile(root/name,out/name)
 # Bundle the owner's original referenced artwork, never substitute new graphics.
 names=(['assets/gomoku-arena-hero.svg'] if (root/'assets/gomoku-arena-hero.svg').is_file() else [])+['flash-'+x+'.webp' for x in ['hero','online','friend','challenge','championship','spectator','robot','ranking','games']]
 for name in names:
  if not (root/name).is_file():
   if check_assets:raise FileNotFoundError(name)
   continue
  (out/name).parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(root/name,out/name)
 print("Generated Flash Den Games Android web UI from repository assets.")
if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('source',type=pathlib.Path);p.add_argument('output',type=pathlib.Path);p.add_argument('--allow-missing-art',action='store_true');a=p.parse_args()
 prepare(a.source,a.output,not a.allow_missing_art)
