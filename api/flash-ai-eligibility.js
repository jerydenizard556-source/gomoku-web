const crypto=require('node:crypto');
const ALLOWED=new Set(['HT','US','CA','DO']);
module.exports=function handler(req,res) {
  res.setHeader('Cache-Control','no-store');
  if(req.method!=='POST')return res.status(405).json({eligible:false});
  const country=String(req.headers['x-vercel-ip-country']||'').toUpperCase();
  const key=(process.env.FLASH_AI_GEO_SECRET||'').trim();
  if(!key||!ALLOWED.has(country))return res.status(200).json({eligible:false});
  let body=req.body;
  if(typeof body==='string'){try{body=JSON.parse(body)}catch{return res.status(400).json({eligible:false});}}
  const accountHash=body?.accountHash,requestId=body?.requestId;
  if(typeof accountHash!=='string'||!/^[a-f0-9]{64}$/.test(accountHash)||typeof requestId!=='string'||!/^[a-f0-9-]{36}$/.test(requestId))return res.status(400).json({eligible:false});
  const exp=Math.floor(Date.now()/1000)+90;
  const content='flash-ai-v1:'+country+':'+exp+':'+accountHash+':'+requestId;
  const signature=crypto.createHmac('sha256',key).update(content).digest('hex');
  return res.status(200).json({eligible:true,proof:country+'.'+exp+'.'+signature});
};
