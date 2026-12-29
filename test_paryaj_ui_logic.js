const fs=require('fs'),vm=require('vm'),assert=require('assert');
class Element {
 constructor(tag='div'){this.tag=tag;this.children=[];this.open=false;this.disabled=false;this.classList={contains:()=>true};this.listeners={};this.value='';this.checked=false;this.textContent='';}
 append(...nodes){this.children.push(...nodes);if(this.tag==='select'&&!this.value&&nodes[0])this.value=nodes[0].value;}
 replaceChildren(...nodes){this.children=[...nodes]}
 addEventListener(t,fn){this.listeners[t]=fn}
 showModal(){this.open=true} close(){this.open=false}
 click(){this.onclick?.();this.listeners.click?.()}
}
let els={};const document={getElementById:id=>els[id]??(els[id]=new Element()),createElement:tag=>new Element(tag),body:new Element('body')};let messages=[];
let ctx={document,accountConnected:true,accountToken:'test',currentPlayerId:1,currentUsername:'Tester',WebSocket:{OPEN:1},socket:{readyState:1,send:raw=>messages.push(JSON.parse(raw))},connectServer:cb=>cb(),window:{},requestOnlinePlayers:()=>{},showScreen:()=>{},showAccountMenu:()=>{},alert:()=>{},console};vm.createContext(ctx);vm.runInContext(fs.readFileSync('paryaj_ui.js','utf8'),ctx);let w=ctx.window;let get=id=>document.getElementById(id),receive=d=>w.flashParyajSocket(d);
assert(get('flashParyajCreate').disabled);w.openFlashParyajScreen();assert.equal(messages.at(-1).type,'paryaj_status');
receive({type:'paryaj_status_result',test_only:true,enabled:true});assert(!get('flashParyajCreate').disabled);
receive({type:'paryaj_balance_result',balances:{HTG:'100.00',USD:'5.00'}});assert.equal(get('flashParyajHTG').textContent,'100.00 HTG');
receive({type:'online_players',players:[{player_id:2,username:'Test 2',in_game:false}]});
get('flashParyajCreate').click();let form=get('flashParyajDialogBody').children[0];let inputs=form.children.filter(x=>x.tag==='label').map(x=>x.children[0]);inputs[3].value='100';inputs[7].checked=true;form.onsubmit({preventDefault(){}});assert.equal(messages.at(-1).type,'paryaj_invite');assert.equal(messages.at(-1).stake,'100');assert.equal(messages.at(-1).terms_accepted,true);
receive({type:'paryaj_invitation',invitation_id:'test',opponent:'Test 2',terms:{game_type:'gomoku',series_limit:10,duration_minutes:5,board_size:15,stake:'100',currency:'HTG'}});let incoming=document.body.children[0];incoming.children.at(-2).click();assert.equal(messages.at(-1).type,'paryaj_response');assert.equal(messages.at(-1).terms_accepted,true);
get('flashParyajWithdraw').click();form=get('flashParyajDialogBody').children[0];form.children[1].children[0].value='25';form.onsubmit({preventDefault(){}});assert.equal(messages.at(-1).type,'paryaj_withdraw_quote');
receive({type:'paryaj_withdraw_quote_result',quote:{test_only:true,network:'moncash',receiver:'50937000000',amount:'25',fee:'0.88',total:'25.88',withdrawal_id:'quote'}});assert(get('flashParyajDialogBody').children.some(x=>x.textContent==='Total débité : 25.88 HTG'));get('flashParyajDialogBody').children.at(-2).click();assert.equal(messages.at(-1).type,'paryaj_withdraw_confirm');assert.equal(messages.at(-1).accepted,true);
receive({type:'paryaj_withdraw_confirm_result',withdrawal:{test_only:true,status:'completed'}});assert.equal(get('flashParyajDialogBody').children[0].textContent,'Retrait simulé terminé. Aucun transfert réel.');
receive({type:'paryaj_history_result',records:[{match_id:'m1',opponent_id:2,terms:{stake:'100',currency:'HTG',game_type:'gomoku',series_limit:10},status:'settled',outcome:'draw',winner_id:null,commission:'10'}]});assert(get('flashParyajFinishedCards').children[0].children.some(x=>x.textContent==='Égalité'));
ctx.currentPlayerId=3;ctx.accountToken='other';w.openFlashParyajScreen();assert(get('flashParyajCreate').disabled);assert.equal(get('flashParyajHTG').textContent,'— HTG');
console.log('UI logic test passed: access gate, account reset, balance, challenge consent, incoming challenge, payout quote/confirmation, history. Mock DOM only; not a browser test.');
