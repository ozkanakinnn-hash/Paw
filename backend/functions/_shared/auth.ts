export const base = Deno.env.get("SUPABASE_URL")!;
export const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
export const json = (body: unknown, status = 200) => Response.json(body, {status});
export async function user(req: Request): Promise<string> {
  const authorization=req.headers.get("authorization") || "";
  if(!authorization.startsWith("Bearer "))throw new Error("Unauthorized");
  const r=await fetch(base+"/auth/v1/user",{headers:{apikey:service,authorization}});
  if(!r.ok)throw new Error("Unauthorized");
  const u=await r.json();
  if(typeof u.id!=="string")throw new Error("Unauthorized");
  return u.id;
}
export async function admin(path:string,method="GET",data?:unknown,prefer?:string) {
  const headers:Record<string,string>={apikey:service,authorization:"Bearer "+service,"content-type":"application/json"};
  if(prefer) headers.prefer=prefer;
  const r=await fetch(base+path,{method,headers,body:data===undefined?undefined:JSON.stringify(data)});
  if(!r.ok)throw new Error("Backend request failed");
  const s=await r.text();return s?JSON.parse(s):null;
}
export async function hash(input:string) {
  return Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256",new TextEncoder().encode(input)))).map(x=>x.toString(16).padStart(2,"0")).join("");
}
