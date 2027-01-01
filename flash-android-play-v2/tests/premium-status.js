/* Android-only, read-only membership. No checkout, payment links or wallet access. */
(function(){
"use strict";
const ENDPOINT="https://mr-jery-control-center.onrender.com/premium/my-status";
const labels={
 fr:{intro:"Consultez votre abonnement Flash.",heading:"Mon abonnement",loading:"Vérification de votre abonnement…",active:"Premium actif",free:"Aucun abonnement actif",error:"Impossible de vérifier l’abonnement. Réessayez.",refresh:"Actualiser",expires:"Valable jusqu’au",back:"Retour",card:"Consulter mon abonnement",loggedout:"Connectez-vous pour consulter votre abonnement."},
 en:{intro:"View your Flash membership.",heading:"My membership",loading:"Checking your membership…",active:"Premium active",free:"No active membership",error:"Could not verify membership. Try again.",refresh:"Refresh",expires:"Valid until",back:"Back",card:"View my membership",loggedout:"Sign in to view your membership."},
 ht:{intro:"Konsilte abònman Flash ou an.",heading:"Abònman mwen",loading:"N ap verifye abònman ou…",active:"Premium aktif",free:"Pa gen abònman aktif",error:"Nou pa rive verifye abònman an. Eseye ankò.",refresh:"Mete ajou",expires:"Valab jiska",back:"Retounen",card:"Gade abònman mwen",loggedout:"Konekte pou gade abònman ou."},
 es:{intro:"Consulta tu suscripción Flash.",heading:"Mi suscripción",loading:"Comprobando tu suscripción…",active:"Premium activo",free:"Sin suscripción activa",error:"No se pudo verificar la suscripción. Inténtalo de nuevo.",refresh:"Actualizar",expires:"Válido hasta",back:"Volver",card:"Consultar mi suscripción",loggedout:"Inicia sesión para consultar tu suscripción."},
 pt:{intro:"Consulte a sua assinatura Flash.",heading:"Minha assinatura",loading:"Verificando sua assinatura…",active:"Premium ativo",free:"Sem assinatura ativa",error:"Não foi possível verificar a assinatura. Tente novamente.",refresh:"Atualizar",expires:"Válido até",back:"Voltar",card:"Consultar minha assinatura",loggedout:"Entre para consultar a sua assinatura."}
};
const PLAN_NAMES={starter:"STARTER",pro:"PRO",elite:"ELITE"};
let state={kind:"loggedout"},owner=null,lastCheck=0,revision=0,controller=null,expiryTimer=null;
const el=id=>document.getElementById(id);
const lang=()=>labels[document.documentElement.lang]?document.documentElement.lang:"fr";
const session=()=>accountConnected&&accountToken&&currentPlayerId!=null?{token:accountToken,id:String(currentPlayerId)}:null;
const same=(a,b)=>!!a&&!!b&&a.token===b.token&&a.id===b.id;
const current=()=>same(owner,session());
const write=(id,value)=>{const node=el(id);if(node&&node.textContent!==value)node.textContent=value;};
function paint(){
 const t=labels[lang()];
 let s=current()?state:{kind:"loggedout"};
 if(s.kind==="active" && s.expiry<=Date.now())s={kind:"free"};
 const isActive=s.kind==="active";
 const info=el("flashPremiumDetails"), badge=el("flashPremiumBadge"),refresh=el("flashPremiumRefresh");
 write("flashPremiumIntro",t.intro);write("flashPremiumHeading",t.heading);
 write("flashPremiumState",t[s.kind]||t.error);write("flashPremiumPlan",isActive?PLAN_NAMES[s.plan]:"");
 write("flashPremiumExpiry",isActive?t.expires+" "+new Intl.DateTimeFormat(lang(),{year:"numeric",month:"long",day:"numeric",hour:"2-digit",minute:"2-digit"}).format(new Date(s.expiry)):"");
 write("flashPremiumRefresh",t.refresh);write("premiumBack","← "+t.back);write("flashPremiumBadge",isActive?"♛ "+PLAN_NAMES[s.plan]:"");
 write("flashPremiumCardStatus",isActive?"♛ "+PLAN_NAMES[s.plan]+" · "+t.active:t.card);
 if(info)info.hidden=!isActive;if(badge)badge.hidden=!isActive;
 if(refresh)refresh.disabled=s.kind==="loading"||!session();
 const st=el("flashPremiumState");if(st)st.dataset.kind=s.kind;
}
function reset(){
 revision++;controller?.abort();controller=null;clearTimeout(expiryTimer);expiryTimer=null;owner=null;lastCheck=0;state={kind:"loggedout"};paint();
}
async function refresh(force=false){
 const identity=session();if(!identity){reset();return;}
 if(same(owner,identity)&&state.kind==="loading"&&!force)return;
 if(!force&&same(owner,identity)&&Date.now()-lastCheck<30000&&state.kind!=="error"){paint();return;}
 revision++;const request=revision;controller?.abort();clearTimeout(expiryTimer);expiryTimer=null;
 const abort=new AbortController();controller=abort;owner=identity;state={kind:"loading"};paint();
 const timeout=setTimeout(()=>abort.abort(),20000);
 try{
  const response=await fetch(ENDPOINT,{method:"GET",headers:{"X-Account-Token":identity.token},credentials:"omit",cache:"no-store",redirect:"error",referrerPolicy:"no-referrer",signal:abort.signal});
  if(!response.ok)throw Error("Membership unavailable");
  const data=await response.json();
  if(request!==revision||!same(identity,session()))return;
  if(data?.ok!==true||typeof data?.premium!=="boolean")throw Error("Invalid membership response");
  if(data.premium===true){
   const plan=String(data.premium_type||"").toLowerCase(),expiry=Date.parse(data.expires_at||"");
   if(!Object.prototype.hasOwnProperty.call(PLAN_NAMES,plan)||!Number.isFinite(expiry)||expiry<=Date.now())throw Error("Invalid active membership");
   state={kind:"active",plan,expiry};expiryTimer=setTimeout(()=>{if(current()){lastCheck=0;refresh(true);}},Math.min(expiry-Date.now()+1000,2147483647));
  }else state={kind:"free"};
  lastCheck=Date.now();
 }catch(e){if(request===revision&&same(identity,session())){state={kind:"error"};lastCheck=0;}}
 finally{clearTimeout(timeout);if(request===revision){controller=null;paint();}}
}
window.flashPremiumRefresh=refresh;
window.flashPremiumReset=reset;
window.flashPremiumPaint=paint;
function open(){if(!session()){showScreen("accountScreen");return;}showScreen("premiumScreen");}
el("premiumTopBtn")?.addEventListener("click",open);
el("premiumBtn")?.addEventListener("click",open);
el("flashPremiumRefresh")?.addEventListener("click",()=>refresh(true));
document.addEventListener("visibilitychange",()=>{if(!document.hidden&&session()&&document.querySelector("#premiumScreen.active,#accountMenuScreen.active"))refresh(true);});
paint();
})();
