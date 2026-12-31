import http.server, threading, pathlib, sys, os
from playwright.sync_api import sync_playwright
root=pathlib.Path(sys.argv[1]).resolve()
class Handler(http.server.SimpleHTTPRequestHandler):
 def __init__(self,*a,**kw):super().__init__(*a,directory=str(root),**kw)
 def log_message(self,*a):pass
server=http.server.ThreadingHTTPServer(('127.0.0.1',0),Handler)
threading.Thread(target=server.serve_forever,daemon=True).start()
with sync_playwright() as p:
 args={"headless":True,"args":["--no-sandbox"]}
 if os.environ.get("CHROMIUM_PATH"):args["executable_path"]=os.environ["CHROMIUM_PATH"]
 browser=p.chromium.launch(**args)
 page=browser.new_page(viewport={"width":390,"height":844},is_mobile=True,has_touch=True,device_scale_factor=1)
 errors=[]
 page.on('pageerror',lambda e:errors.append(str(e)))
 # Keep this deterministic: no external requests, real account changes or gameplay on production.
 def route(r):
  if r.request.url.startswith(f'http://127.0.0.1:{server.server_port}/'):r.continue_()
  else:r.abort()
 page.route("**/*",route)
 # Simulate transport only for UI navigation checks: no requests to production.
 page.add_init_script("""class MockSocket extends EventTarget {static CONNECTING=0;static OPEN=1;static CLOSING=2;static CLOSED=3;constructor(){super();this.readyState=1;setTimeout(()=>this.onopen?.({}),10)}send(s){window.__qaSent=(window.__qaSent||[]).concat(JSON.parse(s).type)}close(){this.readyState=3}}window.WebSocket=MockSocket;""")
 page.goto(f"http://127.0.0.1:{server.server_port}/index.html",wait_until="load")
 page.locator('#landingScreen.active').wait_for(state='visible')
 assert page.locator('#landingScreen .fp-card').count()==13
 assert page.evaluate("document.documentElement.scrollWidth<=innerWidth+4")
 page.screenshot(path=str(root.parent.parent.parent/"landing-qa.png"),full_page=True)
 page.locator('#languageButton').click();page.locator('#languageMenu [data-lang=en]').click()
 assert "Your universe" in page.locator('#landingScreen h1').inner_text()
 page.locator('#languageButton').click();page.locator('#languageMenu [data-lang=ht]').click()
 page.locator('#landingLoginBtn').click();page.locator('#loginPanel').wait_for(state='visible')
 page.locator('#forgotPasswordBtn').click();page.locator('#passwordResetPanel').wait_for(state='visible')
 page.locator('#resetBackLoginBtn').click();page.locator('#accountBack').click()
 page.locator('#landingRegisterBtn').click()
 assert page.locator('#registerAdultConfirmed').get_attribute('required') is not None
 page.locator('#accountBack').click()
 # Set in-page UI state only, never authenticate against the server.
 page.evaluate("accountConnected=true;currentUsername='Flash QA';currentPlayerId=999999;accountToken='local-qa';showAccountMenu();")
 page.locator('#accountMenuScreen.active').wait_for(state='visible')
 for forbidden in ['walletScreen','premiumScreen','flashParyajScreen','tournamentScreen','walletBtn','premiumBtn','dashboardBetCard','dashboardTournamentCard','dashboardDepositUsd','dashboardDepositHtg']:
  assert page.locator('#'+forbidden).count()==0, forbidden
 page.screenshot(path=str(root.parent.parent.parent/"dashboard-qa.png"),full_page=True)
 for forbidden in ['walletScreen','premiumScreen','flashParyajScreen','tournamentScreen']:
  assert page.evaluate("(id)=>{showScreen(id);return document.querySelector('.screen.active').id}",forbidden)=='accountMenuScreen'
 assert page.evaluate("""()=>{const sent=[];let g=flashPlayGuardSocket({send:s=>sent.push(JSON.parse(s).type)});g.send(JSON.stringify({type:'find_match',duration_minutes:5}));try{g.send(JSON.stringify({type:'paryaj_create',stake:5}));return false}catch(e){}try{g.send(JSON.stringify({type:'find_match',stake:5}));return false}catch(e){}return sent.join(',')==='find_match'}""")
 assert page.evaluate("walletRequest().then(()=>false,()=>true)")
 page.locator('#dashboardRobotCard').click();page.locator('#robotScreen.active').wait_for(state='visible')
 page.locator('#robotBack').click()
 page.locator('#dashboardGamesHubCard').click();page.locator('#mrjGamesScreen.active').wait_for(state='visible')
 print('Browser UI checks passed: 13-game landing, language, login/reset/register, dashboard, Robot, catalog and financial isolation.')
 if errors:raise AssertionError(errors)
 browser.close()
server.shutdown()
