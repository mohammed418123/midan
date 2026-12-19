const answer=(data:unknown,status=200)=>Response.json(data,{status,headers:{"Cache-Control":"no-store"}});
Deno.serve(async req=>{
 if(req.method!=="POST")return answer({},405);
 try{
 if(Number(req.headers.get("content-length"))>4200000)return answer({},413);
 const {ticket,op,body}=await req.json();
 if(typeof ticket!=="string"||!/^[a-f0-9]{64}$/.test(ticket))return answer({},401);
 const auth=await fetch(Deno.env.get("SUPABASE_URL")+"/rest/v1/rpc/field_api",{method:"POST",headers:{"Content-Type":"application/json",apikey:Deno.env.get("SUPABASE_ANON_KEY")!},body:JSON.stringify({ticket,op:"login",body:{}})});
 if(!auth.ok)return answer({},401);
 const user=await auth.json();
 if(!["check","submit"].includes(op))return answer({},400);
 const endpoint=Deno.env.get("MIDAN_TEST_ENDPOINT"),secret=Deno.env.get("MIDAN_TEST_SECRET");
 if(!endpoint||!endpoint.startsWith("https://")||!secret)return answer({ready:false,state:"unconfigured"});
 if(op==="submit"&&(!body?.uuid||!["receipt","deposit","clearance","expense","visit","pending_deposit"].includes(body.kind)))return answer({},400);
 const result=await fetch(endpoint,{method:"POST",redirect:"error",signal:AbortSignal.timeout(18000),headers:{"Content-Type":"application/json",Authorization:"Bearer "+secret},body:JSON.stringify({employee:user.id,op,body})});
 if(!result.ok)return answer({ready:false,state:"unavailable"});
 const r=await result.json();
 if(r.environment!=="odoo_test"||r.employee!==user.id)return answer({},502);
 if(op==="check")return answer({ready:r.ready===true});
 if(r.uuid!==body.uuid||!Number.isSafeInteger(r.odoo_id)||r.odoo_id<=0||r.state!=="draft")return answer({},502);
 return answer({uuid:r.uuid,odoo_id:r.odoo_id,state:"draft"});
 }catch{return answer({ready:false},503)}
});
