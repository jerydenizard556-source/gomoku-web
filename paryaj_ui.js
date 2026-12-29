/* Isolated Paryaj test screen. No fake records, no local balance, no real payments. */
(() => {
 const root=document.getElementById('flashParyajScreen'),dialog=document.getElementById('flashParyajDialog'),body=document.getElementById('flashParyajDialogBody'),title=document.getElementById('flashParyajDialogTitle'),notice=document.getElementById('flashParyajNotice');
 let owner=null,sessionOwner=null,enabled=false,records=[],players=[],invite=null,withdrawQuote=null;
 const el=(tag,cls,text)=>{const n=document.createElement(tag);if(cls)n.className=cls;if(text!==undefined)n.textContent=text;return n;};
 const me=()=>accountConnected&&accountToken?String(currentPlayerId):null;
 const sid=()=>accountConnected&&accountToken?accountToken:null;
 function sync(){if(me()!==owner||sid()!==sessionOwner){owner=me();sessionOwner=sid();enabled=false;records=[];players=[];invite=null;withdrawQuote=null;clearBalances();if(dialog.open)dialog.close();if(incoming.open)incoming.close();render();}return !!owner;}
 function clearBalances(){document.getElementById('flashParyajHTG').textContent='— HTG';document.getElementById('flashParyajUSD').textContent='— USD';}
 function send(data){if(!sync())return false;const token=sessionOwner;connectServer(()=>{if(token===sid()&&socket?.readyState===WebSocket.OPEN)socket.send(JSON.stringify(data));});return true;}
 function refresh(){if(!sync())return;send({type:'paryaj_status'});}
 function button(text,fn){const b=el('button','action mild',text);b.type='button';b.addEventListener('click',fn);return b;}
 function render(){
  document.getElementById('flashParyajCreate').disabled=!enabled;
  document.getElementById('flashParyajWithdraw').disabled=!enabled;
  document.getElementById('flashParyajInitial').textContent=(String(currentUsername||'J').trim()[0]||'J').toUpperCase();
  const available=document.getElementById('flashParyajAvailable'),pending=document.getElementById('flashParyajPendingCards'),finished=document.getElementById('flashParyajFinishedCards');
  available.replaceChildren();pending.replaceChildren();finished.replaceChildren();
  if(enabled){for(const p of players.filter(p=>!p.in_game)){const a=el('article','ticket');a.append(el('h3','name',p.username||'Joueur'),el('span','muted','En ligne'),button('Inviter',()=>create(p)));available.append(a);}}
  if(!available.children.length)available.append(el('div','empty',enabled?'Aucun adversaire disponible.':'Paryaj non activé sur ce serveur.'));
  const labels={reserving:'Réservation',held:'Match en cours',settle_pending:'Résultat en vérification',settled:'Terminé',refunded:'Remboursé',rejected:'Refusé',review:'En révision'};
  for(const r of records){const a=el('article','ticket'),t=r.terms||{};const p=players.find(p=>String(p.player_id)===String(r.opponent_id));a.append(el('h3','name',p?.username||('Joueur #'+r.opponent_id)),el('div','state-label',labels[r.status]||'Statut inconnu'),el('div','amount',String(t.stake||'—')+' '+String(t.currency||'')),el('span','muted',(t.game_type==='mopyon'?'Mopyon 3×3':'Gomoku')+' · '+String(t.series_limit||'—')+' manches'));
   if(r.outcome)a.append(el('div','muted',r.outcome==='draw'?'Égalité':r.outcome==='void'?'Annulé':String(r.winner_id)===owner?'Victoire':'Défaite'));
   if(r.commission!==null&&r.commission!==undefined)a.append(el('small','muted','Commission totale : '+r.commission+' '+t.currency));
   (['settled','refunded','rejected'].includes(r.status)?finished:pending).append(a);}
  if(!pending.children.length)pending.append(el('div','empty','Aucun match en cours.'));
  if(!finished.children.length)finished.append(el('div','empty','Aucun match terminé.'));
 }
 function field(form,label,control){const l=el('label','',label);l.append(control);form.append(l);return control;}
 function select(opts){const x=el('select');for(const [v,l] of opts){const o=el('option','',l);o.value=v;x.append(o);}return x;}
 function summarize(t){return `${t.game_type==='mopyon'?'Mopyon 3×3':'Gomoku'} · ${t.series_limit} manches · ${t.duration_minutes} min · ${t.board_size}×${t.board_size} · ${t.stake} ${t.currency} par joueur. Victoire : 10 % du pot. Égalité : 5 % de chaque mise.`;}
 function create(chosen){if(!enabled||!sync())return;title.textContent='Créer un pari (test)';body.replaceChildren();const form=el('form');form.className='paryaj-test-form';const opponent=field(form,'Adversaire',select(players.filter(p=>!p.in_game).map(p=>[String(p.player_id),p.username||'Joueur'])));if(chosen)opponent.value=String(chosen.player_id);
  const game=field(form,'Jeu',select([['gomoku','Gomoku'],['mopyon','Mopyon 3×3']]));const currency=field(form,'Devise',select([['HTG','HTG'],['USD','USD']]));const stake=el('input');stake.type='number';stake.min='0.01';stake.step='0.01';stake.max='100';stake.required=true;field(form,'Mise par joueur',stake);
  currency.onchange=()=>{stake.max=currency.value==='USD'?'5':'100';};const series=field(form,'Manches',select([2,4,6,8,10].map(n=>[n,n])));series.value='10';const duration=field(form,'Temps par joueur',select([3,5,10,15,30].map(n=>[n,n+' min'])));const board=field(form,'Plateau',select([13,15,19,20].map(n=>[n,n+'×'+n])));board.value='15';game.onchange=()=>{board.disabled=game.value==='mopyon';};
  form.append(el('p','muted','10 % du pot sur victoire; 5 % de chaque mise sur égalité. En cas de panne sans résultat vérifié, le match reste en révision.'));
  const box=el('input');box.type='checkbox';box.required=true;field(form,' J’accepte les mises et commissions du match de test.',box);const submit=el('button','action','Envoyer le défi');submit.type='submit';form.append(submit);body.append(form);if(!dialog.open)dialog.showModal();
  form.onsubmit=e=>{e.preventDefault();if(!opponent.value||!box.checked||!enabled)return;submit.disabled=true;send({type:'paryaj_invite',terms_accepted:true,target_player_id:Number(opponent.value),currency:currency.value,stake:stake.value,game_type:game.value,series_limit:Number(series.value),duration_minutes:Number(duration.value),board_size:game.value==='mopyon'?3:Number(board.value)});dialog.close();};
 }
 const incoming=el('dialog','flash-paryaj-incoming');document.body.append(incoming);incoming.addEventListener('cancel',()=>{if(invite){send({type:'paryaj_response',invitation_id:invite.invitation_id,accepted:false});invite=null;}});
 function withdraw(){
  if(!sync()||!enabled)return;
  withdrawQuote=null;title.textContent='Retrait HTG · test';body.replaceChildren();
  const form=el('form','paryaj-test-form');
  const network=field(form,'Réseau',select([['moncash','MonCash'],['natcash','NatCash']]));
  const amount=el('input');amount.type='number';amount.min='25';amount.max='1000';amount.step='1';amount.required=true;
  field(form,'Montant que tu reçois (HTG)',amount);
  form.append(el('p','muted','Numéro de démonstration uniquement. Aucun transfert réel. Les frais seront affichés avant confirmation. Les USD doivent être convertis en HTG avant un retrait.'));
  const submit=el('button','action','Voir les frais');submit.type='submit';form.append(submit);body.append(form);
  form.onsubmit=e=>{e.preventDefault();submit.disabled=true;send({type:'paryaj_withdraw_quote',network:network.value,amount:amount.value});};
  if(!dialog.open)dialog.showModal();
 }
 function showWithdrawalQuote(q){
  if(q.test_only!==true||!dialog.open)return;
  withdrawQuote=q;title.textContent='Vérifier le retrait';body.replaceChildren(
   el('p','',q.network+' · numéro de simulation '+q.receiver),
   el('p','','Montant reçu : '+q.amount+' HTG'),
   el('p','','Frais : '+q.fee+' HTG'),
   el('div','amount','Total débité : '+q.total+' HTG'),
   el('p','muted','Aucun transfert réel. Le devis expire après 5 minutes.')
  );
  const yes=button('Confirmer le retrait test',()=>{if(withdrawQuote!==q)return;yes.disabled=true;send({type:'paryaj_withdraw_confirm',withdrawal_id:q.withdrawal_id,accepted:true});});
  body.append(yes,button('Annuler',()=>{withdrawQuote=null;dialog.close();}));
 }
 function receive(d){if(!sync())return;invite=d;incoming.replaceChildren(el('h2','','Invitation Paryaj · test'),el('p','',String(d.opponent||'Adversaire')),el('p','',summarize(d.terms)),el('p','','Le jeu ne commence qu’après réservation confirmée des deux mises.'));
  const yes=button('Accepter les conditions',()=>{if(invite!==d)return;invite=null;incoming.close();send({type:'paryaj_response',invitation_id:d.invitation_id,accepted:true,terms_accepted:true});});const no=button('Refuser',()=>{if(invite!==d)return;invite=null;incoming.close();send({type:'paryaj_response',invitation_id:d.invitation_id,accepted:false});});incoming.append(yes,no);if(!incoming.open)incoming.showModal();}
 window.flashParyajSocket=function(d){if(!sync())return;if(d.type==='server_config'){enabled=false;clearBalances();render();if(root.classList.contains('active'))refresh();return;}if(d.type==='online_players'){players=d.players||[];render();return;}if(d.type==='paryaj_status_result'){enabled=d.enabled===true&&d.test_only===true;render();notice.textContent=enabled?'Portefeuille test synchronisé avec le serveur.':'Service non activé pour ce compte.';if(enabled){requestOnlinePlayers();send({type:'paryaj_history'});send({type:'paryaj_balance'});}return;}
  if(d.type==='paryaj_balance_result'&&enabled){const b=d.balances||{};for(const c of ['HTG','USD']){const v=String(b[c]??'');document.getElementById('flashParyaj'+c).textContent=/^\d+(\.\d{1,2})?$/.test(v)?v+' '+c:'— '+c;}return;}
  if(d.type==='paryaj_history_result'&&enabled){records=d.records||[];render();return;}
  if(d.type==='paryaj_withdraw_quote_result'&&enabled){showWithdrawalQuote(d.quote);return;}
  if(d.type==='paryaj_withdraw_confirm_result'&&enabled){if(d.withdrawal?.test_only===true){withdrawQuote=null;if(dialog.open){title.textContent='Retrait test';body.replaceChildren(el('p','',d.withdrawal.status==='completed'?'Retrait simulé terminé. Aucun transfert réel.':'Statut : '+d.withdrawal.status));}send({type:'paryaj_balance'});}return;}
  if(d.type==='paryaj_invitation'){receive(d);return;}
  if(d.type==='paryaj_error'||d.type==='paryaj_notice'){notice.textContent=String(d.message||'');if(!root.classList.contains('active')&&d.type==='paryaj_error')alert(notice.textContent);if(enabled&&d.type==='paryaj_notice'){send({type:'paryaj_history'});send({type:'paryaj_balance'});}}
 };
 document.getElementById('flashParyajCreate').onclick=()=>create();document.getElementById('flashParyajRefresh').onclick=refresh;
 document.getElementById('flashParyajWithdraw').onclick=withdraw;
 document.getElementById('flashParyajClose').onclick=()=>dialog.close();document.getElementById('flashParyajBack').onclick=()=>showAccountMenu();
 window.openFlashParyajScreen=()=>{if(!sync()){showScreen('accountScreen');return;}showScreen('flashParyajScreen');notice.textContent='Connexion au service…';refresh();};
 render();
})();
