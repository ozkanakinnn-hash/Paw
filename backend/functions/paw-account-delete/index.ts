import {admin,json,user} from "../_shared/auth.ts";
Deno.serve(async req=>{
  if(req.method!=="POST")return json({deleted:false},405);
  try{
    const id=await user(req);
    await admin("/auth/v1/admin/users/"+encodeURIComponent(id),"DELETE");
    return json({deleted:true});
  }catch(_){return json({deleted:false},403);}
});
