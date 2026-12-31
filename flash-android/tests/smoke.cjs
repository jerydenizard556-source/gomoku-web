const assert=require('node:assert/strict');
const {chromium}=require('playwright');
const http=require('node:http'),fs=require('node:fs'),path=require('node:path');
const root=path.join(__dirname,'../app/src/main/assets');
(async()=>{
  const server=http.createServer((req,res)=>{
    const f=path.join(root,req.url==='/'?'index.html':req.url.replace(/^\//,''));
    if(!f.startsWith(root+path.sep)||!fs.existsSync(f)){res.writeHead(404);res.end();return;}
    res.setHeader('Content-Type',f.endsWith('.js')?'application/javascript':f.endsWith('.css')?'text/css':'text/html');res.end(fs.readFileSync(f));
  }).listen(0,'127.0.0.1');
  await new Promise(r=>server.once('listening',r));
  const browser=await chromium.launch({headless:true,executablePath:process.env.CHROMIUM_PATH||undefined,args:['--no-sandbox']});
  try{
    const page=await browser.newPage({viewport:{width:390,height:844},isMobile:true,hasTouch:true,deviceScaleFactor:1});
    const errors=[];
    page.on('pageerror',e=>errors.push(e.message));page.on('dialog',d=>d.accept());
    await page.addInitScript(()=>{window.adExits=[];window.FlashNative={preload(){},privacy(){},completedExit(id){window.adExits.push(id);}}});
    await page.goto('http://127.0.0.1:'+server.address().port+'/');
    await page.waitForSelector('#card-gomoku');
    assert.equal(await page.locator('.native-card').count(),12);
    await page.screenshot({path:process.env.SMOKE_SCREENSHOT||'/tmp/flash-android-home.png',fullPage:true});
    for(const key of ['gomoku','morpion','chess','checkers','align','ludo','numbers','memory','sudoku','blocks','quiz','snake']){
      await page.locator('#card-'+key).click();await page.waitForSelector('#mrjgPlayArea:not([hidden])');
      assert.equal(await page.locator('#mrjgPlayArea h2').count(),1,key);
      await page.locator('#mrjgRouteBack').click();await page.waitForSelector('#home:not([hidden])');
    }
    assert.equal(await page.evaluate(()=>adExits.length),0,'unfinished games produced an ad');
    await page.locator('#card-morpion').click();
    await page.locator('#duelMode').selectOption('local');
    await page.locator('#duelCount').selectOption('2');
    for(let round=1;round<=2;round++){
      for(const i of [0,3,1,4,2])await page.locator('#duelBoard button').nth(i).click();
      if(round===1){assert.equal(await page.locator('#duelNext').isVisible(),true);await page.locator('#duelNext').click();}
    }
    assert.equal(await page.locator('#duelS1').innerText(),'2');
    assert.equal(await page.evaluate(()=>adExits.length),0,'ad before exit');
    await page.locator('#mrjgRouteBack').click();
    await page.waitForFunction(()=>adExits.length===1);
    await page.locator('#card-gomoku').click();
    await page.locator('#duelMode').selectOption('local');
    assert.equal(await page.locator('#duelBoard button').count(),225);
    for(const i of [0,15,1,16,2,17,3,18,4])await page.locator('#duelBoard button').nth(i).click();
    assert.equal(await page.locator('#duelS1').innerText(),'1');
    await page.screenshot({path:'/tmp/flash-android-duel.png',fullPage:true});
    await page.locator('#mrjgRouteBack').click();
    await page.locator('#lang').selectOption('ht');
    assert.equal(await page.locator('[data-label=welcome]').innerText(),'Pare pou jwe?');
    const overflow=await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth+1);assert.equal(overflow,false,'horizontal overflow');
    assert.deepEqual(errors,[]);
    console.log('PASS: all 12 games open; two completed Morpion rounds; Gomoku five-in-a-row; ad exit guard; locale; no horizontal overflow or JS errors');
  }finally{await browser.close();server.close();}
})().catch(e=>{console.error(e);process.exit(1);});
