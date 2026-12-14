import {admin,hash,json,user} from "../_shared/auth.ts";
const pack="com.aistudio.pawlife.plvxrq";
const product="pawlife_pro";
const encoder=new TextEncoder();
function b64(v:Uint8Array){return btoa(String.fromCharCode(...v)).replaceAll("+","-").replaceAll("/","_").replaceAll("=","");}
async function accessToken(){
  const account=JSON.parse(Deno.env.get("PAW_PLAY_SERVICE_ACCOUNT")||"{}");
  const key=account.private_key?.replace(/-----[^-]+-----|\s/g,"");
  if(!key||!account.client_email)throw new Error("Billing unavailable");
  const privateKey=await crypto.subtle.importKey("pkcs8",Uint8Array.from(atob(key),c=>c.charCodeAt(0)),{name:"RSASSA-PKCS1-v1_5",hash:"SHA-256"},false,["sign"]);
  const now=Math.floor(Date.now()/1000);
  const jwt=b64(encoder.encode(JSON.stringify({alg:"RS256",typ:"JWT"})))+"."+b64(encoder.encode(JSON.stringify({iss:account.client_email,scope:"https://www.googleapis.com/auth/androidpublisher",aud:"https://oauth2.googleapis.com/token",iat:now,exp:now+300})));
  const signed=jwt+"."+b64(new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5",privateKey,encoder.encode(jwt))));
  const r=await fetch("https://oauth2.googleapis.com/token",{method:"POST",body:new URLSearchParams({grant_type:"urn:ietf:params:oauth:grant-type:jwt-bearer",assertion:signed})});
  if(!r.ok)throw new Error("Google authentication failed");
  return (await r.json()).access_token as string;
}
Deno.serve(async req=>{
  if(req.method!=="POST")return json({active:false},405);
  try{
    const uid=await user(req);const body=await req.json();const token=body.token;
    if(typeof token!=="string"||token.length<8||token.length>4096)return json({active:false},400);
    const bearer=await accessToken();
    const api="https://androidpublisher.googleapis.com/androidpublisher/v3/applications/"+pack;
    const headers={authorization:"Bearer "+bearer,"content-type":"application/json"};
    const r=await fetch(api+"/purchases/subscriptionsv2/tokens/"+encodeURIComponent(token),{headers});
    if(!r.ok)return json({active:false},400);
    const p=await r.json();
    if(p.externalAccountIdentifiers?.obfuscatedExternalAccountId!==await hash(uid))return json({active:false},403);
    const expiry=Math.max(0,...(p.lineItems||[]).filter((x:Record<string,string>)=>x.productId===product).map((x:Record<string,string>)=>Date.parse(x.expiryTime)||0));
    const active=["SUBSCRIPTION_STATE_ACTIVE","SUBSCRIPTION_STATE_IN_GRACE_PERIOD","SUBSCRIPTION_STATE_CANCELED"].includes(p.subscriptionState)&&expiry>Date.now();
    if(!active)return json({active:false});
    const digest=await hash(token);
    await admin("/rest/v1/paw_purchase_tokens?on_conflict=token_hash","POST",{token_hash:digest,user_id:uid},"resolution=ignore-duplicates,return=minimal");
    const rows=await admin("/rest/v1/paw_purchase_tokens?select=user_id&token_hash=eq."+digest);
    if(rows?.[0]?.user_id!==uid)return json({active:false},403);
    if(p.acknowledgementState!=="ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED"){
      const ack=await fetch(api+"/purchases/subscriptions/"+product+"/tokens/"+encodeURIComponent(token)+":acknowledge",{method:"POST",headers,body:"{}"});
      if(!ack.ok)return json({active:false},502);
    }
    // Store only a short verified lease; refresh on demand via Play restore.
    const lease=new Date(Math.min(expiry,Date.now()+24*3600*1000)).toISOString();
    await admin("/rest/v1/paw_entitlements?on_conflict=user_id","POST",{user_id:uid,expires_at:lease},"resolution=merge-duplicates,return=minimal");
    return json({active:true});
  }catch(_){return json({active:false},503);}
});
