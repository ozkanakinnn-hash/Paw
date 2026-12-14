package com.example.core.reminders

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.PawLifeApplication
import com.example.R
import com.example.core.i18n.CareText
import com.example.core.i18n.LocalizationRegistry
import com.example.data.care.CareDeliveryEntity
import com.example.data.local.db.PawLifeDatabase
import com.example.domain.care.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A single rolling inexact alarm, no network, no exact-alarm permission. */
object CareReminders {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private fun alarmIntent(context: Context) = PendingIntent.getBroadcast(context, 42,
        Intent(context, CareReminderReceiver::class.java).setAction("com.example.CARE_DUE"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun enabled(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    fun refresh(context: Context, db: PawLifeDatabase) { scope.launch { try { run(context,db,false) } catch(e:CancellationException){throw e} catch(_:Exception) { /* retry on next app resume or system event */ } } }
    @android.annotation.SuppressLint("MissingPermission") // enabled() above delivery checks POST_NOTIFICATIONS
    suspend fun run(context: Context, db: PawLifeDatabase, deliver: Boolean) = mutex.withLock {
        val manager = context.getSystemService(AlarmManager::class.java)
        manager.cancel(alarmIntent(context))
        if (!enabled(context)) return@withLock
        val now=System.currentTimeMillis()
        val day=CareSchedule.day(now)
        val dao=db.careDao()
        val plans=dao.reminderPlans().map { it.domain() }
        val done=plans.map { it.petId }.distinct().flatMap { id -> dao.entries(id).mapNotNull { it.slot } }.toSet()
        val sent=dao.delivered(now-172800000L).toSet()
        val candidates=CareSchedule.between(plans,day-1,day+62).filter { it.key !in done && it.key !in sent }
        val due=candidates.filter { it.at <= now && it.at >= now-86400000L }
        val language=(context.applicationContext as? PawLifeApplication)?.container?.settingsRepository?.observeSettings()?.first()?.language
        val text=CareText.forLocale(LocalizationRegistry.localeFor(language ?: com.example.domain.model.AppLanguage.SYSTEM))
        // Low stock is opt-in via a user-entered threshold. One alert per low-stock episode.
        val stocks=dao.stockEntries().map{it.domain()}.distinctBy{Triple(it.petId,it.title.trim().lowercase(java.util.Locale.ROOT),it.unit)}
        val notificationManager=context.getSystemService(NotificationManager::class.java)
        for(stock in stocks){
            val threshold=stock.details["threshold"]?.replace(',','.')?.toDoubleOrNull()?.takeIf{it.isFinite()&&it>=0} ?: continue
            val remaining=CareSchedule.stock(dao.entries(stock.petId).map{it.domain()},stock.title,stock.unit)
            val key="stock:"+java.util.UUID.nameUUIDFromBytes((stock.petId+"|"+stock.title.trim().lowercase(java.util.Locale.ROOT)+"|"+stock.unit).toByteArray()).toString()
            if(remaining>threshold){dao.clearDelivery(key);notificationManager.cancel(key.hashCode());continue}
            if(dao.markDelivered(CareDeliveryEntity(key,stock.petId,now))!=-1L){
                val channel="care_STOCK"
                if(Build.VERSION.SDK_INT>=26) notificationManager.createNotificationChannel(NotificationChannel(channel,text.kind(CareKind.STOCK),NotificationManager.IMPORTANCE_DEFAULT))
                val tap=PendingIntent.getActivity(context,key.hashCode(),Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("carePetId",stock.petId),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                notificationManager.notify(key.hashCode(),NotificationCompat.Builder(context,channel).setSmallIcon(R.drawable.ic_pawlife_logo).setContentTitle(text["lowStock"]).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setAutoCancel(true).setContentIntent(tap).build())
            }
        }
        if(deliver) due.forEach { o ->
            if (dao.markDelivered(CareDeliveryEntity(o.key,o.plan.petId,now)) != -1L) {
                val notificationManager=context.getSystemService(NotificationManager::class.java)
                val channel="care_${o.plan.kind.name}"
                if(Build.VERSION.SDK_INT>=26) notificationManager.createNotificationChannel(NotificationChannel(channel,text.kind(o.plan.kind),NotificationManager.IMPORTANCE_DEFAULT))
                val tap=PendingIntent.getActivity(context,o.key.hashCode(),
                    Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra("carePetId",o.plan.petId),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                notificationManager.notify(o.key.hashCode(), NotificationCompat.Builder(context,channel)
                    .setSmallIcon(R.drawable.ic_pawlife_logo).setContentTitle(text.kind(o.plan.kind))
                    .setContentText(text["reminder"]).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setAutoCancel(true).setContentIntent(tap).build())
            }
        }
        dao.pruneDelivered(now-172800000L)
        // Recheck at least daily even if all future plans are beyond the rolling window.
        val next = if(!deliver && due.isNotEmpty()) now+1000L else candidates.firstOrNull { it.at > now }?.at ?: if(plans.isNotEmpty()) now+86400000L else null
        if(next!=null) manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,alarmIntent(context))
    }
}
class CareReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending=goAsync()
        val app=context.applicationContext as? PawLifeApplication
        if(app==null) { pending.finish(); return }
        CoroutineScope(Dispatchers.IO).launch {
            try { CareReminders.run(app,app.container.careDatabase, intent.action=="com.example.CARE_DUE") }
            catch(e:CancellationException){throw e}
            catch(_:Exception){ /* system or database temporarily unavailable */ }
            finally { pending.finish() }
        }
    }
}
