package com.example.core.location

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.location.*
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import com.example.*
import com.example.data.care.*
import com.example.domain.care.*
import com.example.core.i18n.CareText
import com.example.core.i18n.LocalizationRegistry
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class WalkService : Service(), LocationListener {
    companion object {
        private val _running=MutableStateFlow<String?>(null)
        val running:StateFlow<String?> = _running
    }
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val lock=Mutex()
    private val db get()=(application as PawLifeApplication).container.careDatabase
    private val dao get()=db.walkDao()
    private var activeId:String?=null
    private var watch:Job?=null
    private var text=CareText.forLocale(java.util.Locale.getDefault())
    private val locationManager get()=getSystemService(LocationManager::class.java)
    override fun onBind(intent:Intent?)=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent==null)return START_NOT_STICKY
        val action=intent.action ?: return START_NOT_STICKY
        val id=intent.getStringExtra("id")
        // Foreground promotion is synchronous, before database or permission work.
        if(action=="start" || action=="resume") {
            if(!hasLocation()) { stopSelf();return START_NOT_STICKY }
            try { startForeground(313,notification()) } catch(_:Exception){ stopSelf();return START_NOT_STICKY }
        }
        scope.launch {
            lock.withLock {
                try {
                    text=CareText.forLocale(LocalizationRegistry.localeFor((application as PawLifeApplication).container.settingsRepository.observeSettings().first().language))
                    when(action) {
                        "start" -> {
                            val pet=requireNotNull(intent.getStringExtra("pet"))
                            val existing=dao.unfinished()
                            if(existing!=null) { if(activeId!=existing.id) stopSelf();return@withLock }
                            val now=System.currentTimeMillis()
                            val session=WalkSessionEntity(UUID.randomUUID().toString(),pet,now,now,0,0.0,"ACTIVE",null)
                            dao.create(session)
                            activate(session.id)
                        }
                        "resume" -> {
                            val session=id?.let{dao.session(it)} ?: return@withLock stopSelf()
                            if(session.state=="FINISHED")return@withLock stopSelf()
                            if(activeId==session.id)return@withLock
                            // After a killed process don't invent elapsed tracking time.
                            val savedDuration=session.durationMillis + (session.segmentStartedAt?.let{ start -> (dao.latest(session.id)?.at?.minus(start)?:0L).coerceAtLeast(0L) }?:0L)
                            dao.update(session.copy(state="ACTIVE",durationMillis=savedDuration,segmentStartedAt=System.currentTimeMillis()))
                            activate(session.id)
                        }
                        "pause" -> {
                            val session=id?.let { dao.session(it) } ?: return@withLock
                            if(session.state=="ACTIVE") dao.update(session.copy(state="PAUSED",durationMillis=if(activeId==session.id)elapsed(session) else session.durationMillis,segmentStartedAt=null))
                            stopTracking(); stopSelf()
                        }
                        "finish" -> {
                            val session=id?.let{dao.session(it)} ?: return@withLock
                            finish(session)
                            stopTracking();stopSelf()
                        }
                    }
                } catch(e:CancellationException){throw e} catch(_:Exception) { stopTracking();stopSelf() }
            }
        }
        return START_NOT_STICKY
    }
    private fun elapsed(s:WalkSessionEntity):Long=s.durationMillis+(s.segmentStartedAt?.let{(System.currentTimeMillis()-it).coerceAtLeast(0)}?:0)
    private suspend fun finish(s:WalkSessionEntity) {
        db.withTransaction {
            val current=dao.session(s.id) ?: return@withTransaction
            if(current.state=="FINISHED")return@withTransaction
            val now=System.currentTimeMillis()
            val duration=if(activeId==current.id)elapsed(current) else current.durationMillis + (current.segmentStartedAt?.let{ start -> (dao.latest(current.id)?.at?.minus(start)?:0L).coerceAtLeast(0L) }?:0L)
            dao.update(current.copy(state="FINISHED",segmentStartedAt=null,durationMillis=duration,endedAt=now))
            db.careDao().insertEntry(CareEntryEntity.from(CareEntry(id=current.id,petId=current.petId,kind=CareKind.WALK,title=text.kind(CareKind.WALK),amount=(duration/60000.0).takeIf{it>0},unit=if(duration>0)"min" else "",time=now)))
        }
    }
    private fun hasLocation()=ContextCompat.checkSelfPermission(this,android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(this,android.Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
    @android.annotation.SuppressLint("MissingPermission") // hasLocation() checked before activation
    private fun activate(id:String) {
        activeId=id
        _running.value=id
        watch?.cancel()
        watch=scope.launch { dao.observeSession(id).collect { if(it==null){stopTracking();stopSelf()} } }
        try { val provider=if(ContextCompat.checkSelfPermission(this,android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
            locationManager.requestLocationUpdates(provider,5000L,3f,this,Looper.getMainLooper()) }
        catch(_:Exception){ scope.launch { lock.withLock { dao.session(id)?.let{dao.update(it.copy(state="PAUSED",segmentStartedAt=null))};stopSelf() } } }
        getSystemService(NotificationManager::class.java).notify(313,notification())
    }
    private fun stopTracking() { locationManager.removeUpdates(this);watch?.cancel();watch=null;activeId=null;_running.value=null;stopForeground(STOP_FOREGROUND_REMOVE) }
    override fun onLocationChanged(location:Location) {
        val id=activeId ?: return
        if(!location.hasAccuracy() || location.accuracy>35f || !location.latitude.isFinite() || !location.longitude.isFinite()) return
        scope.launch { try { lock.withLock {
            db.withTransaction {
                val s=dao.session(id)?:return@withTransaction
                if(s.state!="ACTIVE")return@withTransaction
                val last=dao.latest(id)
                if(last!=null && (location.time<=last.at || location.time-last.at<1000))return@withTransaction
                var delta=0.0
                if(last!=null && last.at >= (s.segmentStartedAt?:Long.MAX_VALUE)) {
                    val result=FloatArray(1)
                    Location.distanceBetween(last.lat,last.lon,location.latitude,location.longitude,result)
                    delta=result[0].toDouble()
                    val sec=(location.time-last.at)/1000.0
                    if(delta/sec>12.0)return@withTransaction
                    if(delta<3.0)return@withTransaction
                }
                dao.addPoint(WalkPointEntity(sessionId=id,lat=location.latitude,lon=location.longitude,at=location.time))
                dao.update(s.copy(distanceMeters=s.distanceMeters+delta))
            }
        } } catch(e:CancellationException){throw e}catch(_:Exception){stopTracking();stopSelf()} }
    }
    override fun onProviderEnabled(provider:String) {}
    override fun onProviderDisabled(provider:String) {}
    @Deprecated("legacy callback") override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?) {}
    private fun notification():Notification {
        val nm=getSystemService(NotificationManager::class.java)
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(NotificationChannel("walk_tracking",text.kind(CareKind.WALK),NotificationManager.IMPORTANCE_LOW))
        val open=PendingIntent.getActivity(this,314,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this,"walk_tracking").setSmallIcon(R.drawable.ic_pawlife_logo).setContentTitle(text.kind(CareKind.WALK)).setContentText("GPS").setOngoing(true).setContentIntent(open).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
    }
    override fun onDestroy(){ locationManager.removeUpdates(this);watch?.cancel();_running.value=null;scope.cancel();super.onDestroy() }
}
