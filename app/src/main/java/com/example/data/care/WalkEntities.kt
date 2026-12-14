package com.example.data.care

import androidx.room.*
import com.example.data.local.entity.PetProfileEntity
import kotlinx.coroutines.flow.Flow

@Entity(tableName="walk_sessions",foreignKeys=[ForeignKey(entity=PetProfileEntity::class,parentColumns=["id"],childColumns=["petId"],onDelete=ForeignKey.CASCADE)],indices=[Index("petId")])
data class WalkSessionEntity(@PrimaryKey val id:String,val petId:String,val startedAt:Long,val segmentStartedAt:Long?,val durationMillis:Long,val distanceMeters:Double,val state:String,val endedAt:Long?)
@Entity(tableName="walk_points",foreignKeys=[ForeignKey(entity=WalkSessionEntity::class,parentColumns=["id"],childColumns=["sessionId"],onDelete=ForeignKey.CASCADE)],indices=[Index("sessionId")])
data class WalkPointEntity(@PrimaryKey(autoGenerate=true) val id:Long=0,val sessionId:String,val lat:Double,val lon:Double,val at:Long)
@Dao
interface WalkDao {
    @Query("SELECT * FROM walk_sessions WHERE petId=:petId ORDER BY startedAt DESC") fun observe(petId:String):Flow<List<WalkSessionEntity>>
    @Query("SELECT * FROM walk_sessions WHERE id=:id") fun observeSession(id:String):Flow<WalkSessionEntity?>
    @Query("SELECT * FROM walk_sessions WHERE id=:id") suspend fun session(id:String):WalkSessionEntity?
    @Query("SELECT * FROM walk_sessions WHERE state!='FINISHED' LIMIT 1") suspend fun unfinished():WalkSessionEntity?
    @Query("SELECT * FROM walk_points WHERE sessionId=:id ORDER BY id") fun observePoints(id:String):Flow<List<WalkPointEntity>>
    @Query("SELECT * FROM walk_points WHERE sessionId=:id ORDER BY id DESC LIMIT 1") suspend fun latest(id:String):WalkPointEntity?
    @Insert suspend fun create(session:WalkSessionEntity)
    @Update suspend fun update(session:WalkSessionEntity)
    @Insert suspend fun addPoint(point:WalkPointEntity)
    @Query("DELETE FROM walk_sessions WHERE id=:id AND petId=:petId AND state='FINISHED'") suspend fun delete(id:String,petId:String)
}
