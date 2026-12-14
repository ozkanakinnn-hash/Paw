package com.example.core.cloud

import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

data class CloudSession(val userId:String,val token:String)
data class CloudPet(val ownerId:String,val petId:String,val revision:Long)
data class CloudMember(val id:String,val role:String)

class PawCloud(private val endpoint:String=BuildConfig.PAW_CLOUD_URL,private val publicKey:String=BuildConfig.PAW_CLOUD_KEY) {
    val configured: Boolean get() = endpoint.matches(Regex("https://[a-z0-9-]+\\.supabase\\.co")) && publicKey.isNotBlank()
    suspend fun signIn(email:String,password:String):CloudSession{
        val r=JSONObject(request("POST","/auth/v1/token?grant_type=password",JSONObject().put("email",email).put("password",password),null))
        return CloudSession(r.getJSONObject("user").getString("id"),r.getString("access_token"))
    }
    suspend fun signUp(email:String,password:String) { request("POST","/auth/v1/signup",JSONObject().put("email",email).put("password",password),null) }
    suspend fun signOut(session:CloudSession){ request("POST","/auth/v1/logout",null,session) }
    suspend fun deleteAccount(session:CloudSession){request("POST","/functions/v1/paw-account-delete",JSONObject(),session)}
    suspend fun list(session:CloudSession):List<CloudPet>{
        val a=JSONArray(request("GET","/rest/v1/paw_snapshots?select=owner_id,pet_id,revision&order=updated_at.desc&limit=100",null,session))
        return (0 until a.length()).map{a.getJSONObject(it).let{r->CloudPet(r.getString("owner_id"),r.getString("pet_id"),r.getLong("revision"))}}
    }
    suspend fun put(session:CloudSession,pet:CloudPet?,petId:String,encrypted:ByteArray):CloudPet{
        require(encrypted.size<=BackupCipher.MAX_ENVELOPE)
        val data=JSONObject().put("ciphertext",Base64.encodeToString(encrypted,Base64.NO_WRAP))
        val response=if(pet==null){
            data.put("owner_id",session.userId).put("pet_id",petId).put("revision",1)
            request("POST","/rest/v1/paw_snapshots",data,session,true)
        }else{
            require(pet.petId==petId)
            data.put("revision",pet.revision+1)
            request("PATCH","/rest/v1/paw_snapshots?owner_id=eq.${enc(pet.ownerId)}&pet_id=eq.${enc(petId)}&revision=eq.${pet.revision}",data,session,true)
        }
        val a=JSONArray(response);require(a.length()==1){"Revision changed or access denied"}
        val row=a.getJSONObject(0)
        return CloudPet(row.getString("owner_id"),row.getString("pet_id"),row.getLong("revision"))
    }
    suspend fun get(session:CloudSession,pet:CloudPet):ByteArray{
        val a=JSONArray(request("GET","/rest/v1/paw_snapshots?select=ciphertext&owner_id=eq.${enc(pet.ownerId)}&pet_id=eq.${enc(pet.petId)}&revision=eq.${pet.revision}",null,session))
        require(a.length()==1)
        return Base64.decode(a.getJSONObject(0).getString("ciphertext"),Base64.NO_WRAP).also{require(it.size<=BackupCipher.MAX_ENVELOPE)}
    }
    suspend fun members(session:CloudSession,pet:CloudPet):List<CloudMember>{
        val a=JSONArray(request("GET","/rest/v1/paw_members?select=member_id,role&owner_id=eq.${enc(pet.ownerId)}&pet_id=eq.${enc(pet.petId)}",null,session))
        return (0 until a.length()).map{a.getJSONObject(it).let{r->CloudMember(r.getString("member_id"),r.getString("role"))}}
    }
    suspend fun grant(session:CloudSession,pet:CloudPet,member:String,role:String){
        require(pet.ownerId==session.userId && member!=session.userId && role in listOf("viewer","editor"))
        java.util.UUID.fromString(member)
        if(members(session,pet).any{it.id==member}) request("PATCH","/rest/v1/paw_members?owner_id=eq.${enc(pet.ownerId)}&pet_id=eq.${enc(pet.petId)}&member_id=eq.${enc(member)}",JSONObject().put("role",role),session)
        else request("POST","/rest/v1/paw_members",JSONObject().put("owner_id",pet.ownerId).put("pet_id",pet.petId).put("member_id",member).put("role",role),session)
    }
    suspend fun revoke(session:CloudSession,pet:CloudPet,member:String){
        request("DELETE","/rest/v1/paw_members?owner_id=eq.${enc(pet.ownerId)}&pet_id=eq.${enc(pet.petId)}&member_id=eq.${enc(member)}",null,session)
    }
    suspend fun remove(session:CloudSession,pet:CloudPet){
        request("DELETE","/rest/v1/paw_snapshots?owner_id=eq.${enc(pet.ownerId)}&pet_id=eq.${enc(pet.petId)}",null,session)
    }
    suspend fun entitlement(session:CloudSession):Boolean{
        val a=JSONArray(request("GET","/rest/v1/paw_entitlements?select=expires_at",null,session))
        return a.length()==1 && java.time.Instant.parse(a.getJSONObject(0).getString("expires_at")).isAfter(java.time.Instant.now())
    }
    suspend fun verifyPurchase(session:CloudSession,token:String):Boolean{
        return JSONObject(request("POST","/functions/v1/paw-billing-verify",JSONObject().put("token",token),session)).optBoolean("active")
    }
    private fun enc(v:String)=URLEncoder.encode(v,"UTF-8")
    private suspend fun request(method:String,path:String,body:JSONObject?,session:CloudSession?,returnRows:Boolean=false,merge:Boolean=false):String=withContext(Dispatchers.IO){
        require(configured)
        val c=URL(endpoint+path).openConnection() as HttpURLConnection
        try{
            c.requestMethod=method;c.instanceFollowRedirects=false;c.connectTimeout=20000;c.readTimeout=45000
            c.setRequestProperty("apikey",publicKey)
            if(session!=null)c.setRequestProperty("Authorization","Bearer ${session.token}")
            if(returnRows)c.setRequestProperty("Prefer","return=representation")
            if(merge)c.setRequestProperty("Prefer","resolution=merge-duplicates,return=minimal")
            if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray())}}
            require(c.responseCode in 200..299){"Request failed (${c.responseCode})"}
            c.inputStream.use{input->
                val out=java.io.ByteArrayOutputStream();val buf=ByteArray(16384)
                while(true){val n=input.read(buf);if(n==-1)break;out.write(buf,0,n);require(out.size()<=12_000_000)}
                out.toString("UTF-8")
            }
        }finally{c.disconnect()}
    }
    companion object{
        fun accountHash(id:String):String=MessageDigest.getInstance("SHA-256").digest(id.toByteArray()).joinToString(""){ "%02x".format(it.toInt() and 255) }
    }
}
