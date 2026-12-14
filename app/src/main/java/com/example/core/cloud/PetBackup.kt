package com.example.core.cloud

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.db.PawLifeDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Explicit per-pet backups. No account, device preferences or other pets are included. */
class PetBackup(private val context:Context,private val db:PawLifeDatabase) {
    private val tables=listOf("pet_profiles","local_media","care_plans","care_entries","walk_sessions","walk_points","life_records","life_goals","pet_documents","pet_document_chunks")
    private val root get()=File(context.filesDir,"pet_media").apply{mkdirs()}
    private fun rows(sql:SupportSQLiteDatabase,query:String,pet:String,budget:IntArray):JSONArray {
        val result=JSONArray()
        sql.query(query,arrayOf(pet)).use { cursor->
            while(cursor.moveToNext()) {
                val row=JSONObject()
                for(i in 0 until cursor.columnCount) {
                    val v:Any=when(cursor.getType(i)){
                        Cursor.FIELD_TYPE_NULL->JSONObject.NULL
                        Cursor.FIELD_TYPE_INTEGER->cursor.getLong(i)
                        Cursor.FIELD_TYPE_FLOAT->cursor.getDouble(i)
                        Cursor.FIELD_TYPE_BLOB->JSONObject().put("blob",Base64.encodeToString(cursor.getBlob(i),Base64.NO_WRAP))
                        else->cursor.getString(i)
                    }
                    row.put(cursor.getColumnName(i),v)
                }
                budget[0]+=row.toString().toByteArray().size
                require(budget[0]<=BackupCipher.MAX_PLAINTEXT)
                result.put(row)
            }
        }
        return result
    }
    suspend fun export(pet:String,password:CharArray):ByteArray=withContext(Dispatchers.IO){
        val snap=db.withTransaction {
            val sql=db.openHelper.writableDatabase
            val json=JSONObject().put("version",1).put("petId",pet)
            val budget=intArrayOf(0)
            for(table in tables){
                val query=when(table){
                    "pet_profiles"->"SELECT * FROM pet_profiles WHERE id=?"
                    "walk_sessions"->"SELECT * FROM walk_sessions WHERE petId=? AND state='FINISHED'"
                    "walk_points"->"SELECT * FROM walk_points WHERE sessionId IN (SELECT id FROM walk_sessions WHERE petId=? AND state='FINISHED')"
                    "pet_document_chunks"->"SELECT * FROM pet_document_chunks WHERE documentId IN (SELECT id FROM pet_documents WHERE petId=?)"
                    else->"SELECT * FROM $table WHERE petId=?"
                }
                json.put(table,rows(sql,query,pet,budget))
            }
            require(json.getJSONArray("pet_profiles").length()==1)
            val photos=JSONObject()
            val media=json.getJSONArray("local_media")
            for(i in 0 until media.length()){
                val m=media.getJSONObject(i)
                val file=File(m.getString("localFilePath")).canonicalFile
                if(file.parentFile==root.canonicalFile && file.isFile){
                    require(file.length()<=BackupCipher.MAX_PLAINTEXT-budget[0])
                    val encoded=Base64.encodeToString(file.readBytes(),Base64.NO_WRAP)
                    budget[0]+=encoded.length;require(budget[0]<=BackupCipher.MAX_PLAINTEXT)
                    photos.put(m.getString("id"),encoded)
                }
                m.put("localFilePath","")
            }
            for(table in listOf("pet_profiles","care_entries","care_plans")){
                val a=json.getJSONArray(table)
                for(i in 0 until a.length())a.getJSONObject(i).put("photoPath",JSONObject.NULL)
            }
            json.put("photos",photos).toString().toByteArray(Charsets.UTF_8)
        }
        try{BackupCipher.encrypt(snap,password)}finally{snap.fill(0)}
    }

    /** Import existing IDs only if user explicitly permits replacement. Roll back SQL on any failure. */
    suspend fun restore(envelope:ByteArray,password:CharArray,replace:Boolean=false,expectedPet:String?=null):String=withContext(Dispatchers.IO){
        val clear=BackupCipher.decrypt(envelope,password)
        val json=try{JSONObject(String(clear,Charsets.UTF_8))}finally{clear.fill(0)}
        require(json.getInt("version")==1)
        val pet=json.getString("petId")
        require(pet.isNotBlank() && pet.length<=128 && (expectedPet==null||expectedPet==pet))
        require(json.getJSONArray("pet_profiles").length()==1)
        val mediaPaths=mutableMapOf<String,String>()
        val created=mutableListOf<File>();val obsolete=mutableListOf<File>()
        try{
            db.withTransaction{
                val sql=db.openHelper.writableDatabase
                val old=sql.query("SELECT id FROM pet_profiles WHERE id=?",arrayOf(pet)).use{it.moveToFirst()}
                require(!old||replace)
                require(!sql.query("SELECT id FROM walk_sessions WHERE petId=? AND state!='FINISHED'",arrayOf(pet)).use{it.moveToFirst()})
                if(old){
                    sql.query("SELECT localFilePath FROM local_media WHERE petId=?",arrayOf(pet)).use{c->while(c.moveToNext())obsolete.add(File(c.getString(0)))}
                    sql.delete("local_media","petId=?",arrayOf(pet))
                    sql.delete("pet_profiles","id=?",arrayOf(pet))
                }
                val docs=json.getJSONArray("pet_documents").ids("id")
                val walks=json.getJSONArray("walk_sessions").ids("id")
                val plans=json.getJSONArray("care_plans").ids("id")
                val photos=json.getJSONObject("photos")
                for(table in tables){
                    val a=json.getJSONArray(table)
                    val columns=mutableSetOf<String>()
                    sql.query("PRAGMA table_info($table)").use{c->while(c.moveToNext())columns.add(c.getString(c.getColumnIndexOrThrow("name")))}
                    for(i in 0 until a.length()){
                        val row=a.getJSONObject(i)
                        when(table){
                            "pet_profiles"->require(row.getString("id")==pet)
                            "walk_points"->require(row.getString("sessionId") in walks)
                            "pet_document_chunks"->require(row.getString("documentId") in docs)
                            else->require(row.getString("petId")==pet)
                        }
                        if(table=="walk_sessions")require(row.getString("state")=="FINISHED")
                        if(table=="care_entries"&&!row.isNull("planId"))require(row.getString("planId") in plans)
                        if(table=="local_media"){
                            val id=row.getString("id")
                            if(!photos.has(id))continue
                            val bytes=Base64.decode(photos.getString(id),Base64.NO_WRAP)
                            require(bytes.size in 3..BackupCipher.MAX_PLAINTEXT && bytes[0]==0xff.toByte()&&bytes[1]==0xd8.toByte()&&bytes[2]==0xff.toByte())
                            val file=File(root,"${UUID.randomUUID()}.jpg");created.add(file);file.writeBytes(bytes)
                            mediaPaths[id]=file.absolutePath
                            row.put("localFilePath",file.absolutePath).put("fileSizeBytes",bytes.size)
                        }
                        // profile is inserted before media; its photo path is patched after all rows.
                        if(table in listOf("pet_profiles","care_entries","care_plans"))row.put("photoPath",JSONObject.NULL)
                        val values=ContentValues()
                        val iterator=row.keys()
                        while(iterator.hasNext()){
                            val col=iterator.next();require(col in columns)
                            if(table=="walk_points"&&col=="id")continue
                            when(val value=row.get(col)){
                                JSONObject.NULL->values.putNull(col)
                                is JSONObject->values.put(col,Base64.decode(value.getString("blob"),Base64.NO_WRAP))
                                is Int->values.put(col,value)
                                is Long->values.put(col,value)
                                is Double->values.put(col,value)
                                is String->values.put(col,value)
                                else->error("Unsupported value")
                            }
                        }
                        require(sql.insert(table,SQLiteDatabase.CONFLICT_ABORT,values)!=-1L)
                    }
                }
                for(table in listOf("pet_profiles","care_entries","care_plans")){
                    val where=if(table=="pet_profiles")"id=?" else "petId=?"
                    sql.query("SELECT id,photoMediaId FROM $table WHERE $where",arrayOf(pet)).use{c->
                        val updates=mutableListOf<Pair<String,String?>>()
                        while(c.moveToNext())updates.add(c.getString(0) to if(c.isNull(1))null else mediaPaths[c.getString(1)])
                        updates.forEach{(id,path)->val v=ContentValues().apply{put("photoPath",path);if(path==null)putNull("photoMediaId")};sql.update(table,SQLiteDatabase.CONFLICT_ABORT,v,"id=?",arrayOf(id))}
                    }
                }
            }
        }catch(e:Exception){created.forEach{it.delete()};throw e}
        obsolete.forEach{if(it.canonicalFile.parentFile==root.canonicalFile)it.delete()}
        pet
    }

    private fun JSONArray.ids(key:String)= (0 until length()).map{getJSONObject(it).getString(key)}.toSet()
}
