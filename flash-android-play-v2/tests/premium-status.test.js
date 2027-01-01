const vm=require("node:vm"),fs=require("node:fs"),assert=require("node:assert/strict");
const code=fs.readFileSync(__dirname+"/premium-status.js","utf8");
const elems=new Map();
const element=id=>{if(!elems.has(id))elems.set(id,{textContent:"",hidden:true,disabled:false,dataset:{},addEventListener(){}});return elems.get(id);};
const doc={documentElement:{lang:"ht"},getElementById:element,addEventListener(){},querySelector:()=>null};
const calls=[];
const ctx={document:doc,window:{},accountConnected:true,accountToken:"token-a",currentPlayerId:1,Date,Intl,AbortController,setTimeout:()=>1,clearTimeout:()=>{},fetch:(url,opts)=>new Promise((resolve,reject)=>calls.push({url,opts,resolve,reject})),showScreen(){}};
vm.createContext(ctx);vm.runInContext(code,ctx);
const respond=(call,data)=>call.resolve({ok:true,json:async()=>data});
(async()=>{
 let p=ctx.window.flashPremiumRefresh(true);assert.equal(calls[0].url,"https://mr-jery-control-center.onrender.com/premium/my-status");assert.equal(calls[0].opts.headers["X-Account-Token"],"token-a");assert.equal(calls[0].opts.redirect,"error");assert.equal(calls[0].opts.credentials,"omit");assert.equal(calls[0].opts.method,"GET");
 const later=new Date(Date.now()+86400000).toISOString();respond(calls[0],{ok:true,premium:true,premium_type:"pro",expires_at:later});
 await p;assert.equal(element("flashPremiumPlan").textContent,"PRO");assert.equal(element("flashPremiumBadge").hidden,false);assert.equal(element("flashPremiumState").textContent,"Premium aktif");
 for(const language of ["fr","en","es","pt","ht"]){doc.documentElement.lang=language;ctx.window.flashPremiumPaint();assert.ok(element("flashPremiumState").textContent);assert.ok(element("flashPremiumExpiry").textContent);}
 p=ctx.window.flashPremiumRefresh(true);respond(calls[1],{ok:true,premium:false});await p;assert.equal(element("flashPremiumState").dataset.kind,"free");assert.equal(element("flashPremiumDetails").hidden,true);
 p=ctx.window.flashPremiumRefresh(true);respond(calls[2],{ok:true,premium:true,premium_type:"invalid",expires_at:later});await p;assert.equal(element("flashPremiumState").dataset.kind,"error");
 p=ctx.window.flashPremiumRefresh(true);respond(calls[3],{ok:true,premium:true,premium_type:"elite",expires_at:"2000-01-01T00:00:00Z"});await p;assert.equal(element("flashPremiumState").dataset.kind,"error");
 const old=ctx.window.flashPremiumRefresh(true);ctx.currentPlayerId=2;ctx.accountToken="token-b";p=ctx.window.flashPremiumRefresh(true);respond(calls[5],{ok:true,premium:true,premium_type:"starter",expires_at:later});await p;respond(calls[4],{ok:true,premium:true,premium_type:"elite",expires_at:later});await old;assert.equal(element("flashPremiumPlan").textContent,"STARTER");
 p=ctx.window.flashPremiumRefresh(true);ctx.accountConnected=false;ctx.accountToken=null;ctx.window.flashPremiumReset();respond(calls[6],{ok:true,premium:true,premium_type:"elite",expires_at:later});await p;assert.equal(element("flashPremiumBadge").hidden,true);assert.equal(element("flashPremiumDetails").hidden,true);
 console.log("Premium status tests passed: authenticated read-only request, 5 locales, active/free/error, expired plan, concurrent account switch, logout.");
})().catch(e=>{console.error(e);process.exitCode=1;});
