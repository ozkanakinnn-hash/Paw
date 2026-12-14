package com.example.ui.screens.care

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.PawLifeApplication
import com.example.core.i18n.CareText
import com.example.core.i18n.LocalEffectiveLocale
import com.example.core.location.WalkService
import com.example.data.care.WalkPointEntity
import com.example.domain.model.PetProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import kotlin.math.cos

@Composable fun WalkPanel(pet:PetProfile) {
    val context=LocalContext.current
    val db=(context.applicationContext as? PawLifeApplication)?.container?.careDatabase ?: return
    val dao=db.walkDao()
    val sessions by remember(dao,pet.id) { dao.observe(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
    val runningId by WalkService.running.collectAsStateWithLifecycle()
    val text=CareText.forLocale(LocalEffectiveLocale.current)
    val locale=LocalEffectiveLocale.current
    val scope=rememberCoroutineScope()
    val current=sessions.firstOrNull{it.state!="FINISHED"}
    var error by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var action by remember { mutableStateOf("start") }
    var target by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(current?.id,runningId){while(current!=null && runningId==current.id){now=System.currentTimeMillis();delay(1000)}}
    fun service(a:String,id:String?) {
        try {
            val i=Intent(context,WalkService::class.java).setAction(a).putExtra("pet",pet.id).putExtra("id",id)
            if(a=="start"||a=="resume")ContextCompat.startForegroundService(context,i) else context.startService(i)
            error=false
        }catch(_:Exception){error=true}
    }
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){result->
        if(result[Manifest.permission.ACCESS_FINE_LOCATION]==true || result[Manifest.permission.ACCESS_COARSE_LOCATION]==true)service(action,target) else error=true
    }
    fun start(a:String,id:String?) {
        action=a;target=id
        if(ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED ||
           ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) service(a,id)
        else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    pendingDelete?.let { id ->
        AlertDialog(onDismissRequest={pendingDelete=null},title={Text(text["confirm"])},
            confirmButton={TextButton(onClick={scope.launch{dao.delete(id,pet.id);selected=null;pendingDelete=null}}){Text(text["delete"])}},
            dismissButton={TextButton(onClick={pendingDelete=null}){Text(text["cancel"])}})
    }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("GPS · ${text.kind(com.example.domain.care.CareKind.WALK)}",style=MaterialTheme.typography.titleMedium)
            Text(text["gpsInfo"],style=MaterialTheme.typography.bodySmall)
            if(current==null) Button(onClick={start("start",null)},enabled=runningId==null){Text(text["start"])}
            else {
                val active=runningId==current.id
                val elapsed=current.durationMillis+if(active)(now-(current.segmentStartedAt?:now)).coerceAtLeast(0) else 0
                Text("${elapsed/60000} min · ${NumberFormat.getNumberInstance(locale).apply{maximumFractionDigits=2}.format(current.distanceMeters/1000)} km")
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    if(active) TextButton(onClick={service("pause",current.id)}){Text(text["pause"])}
                    else TextButton(onClick={start("resume",current.id)},enabled=runningId==null){Text(text["resume"])}
                    TextButton(onClick={service("finish",current.id)}){Text(text["finish"])}
                }
                RoutePreview(current.id)
            }
            sessions.filter{it.state=="FINISHED"}.take(10).forEach{s->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    Text("${s.durationMillis/60000} min · ${NumberFormat.getNumberInstance(locale).apply{maximumFractionDigits=2}.format(s.distanceMeters/1000)} km")
                    TextButton(onClick={selected=if(selected==s.id)null else s.id}){Text(text["history"])}
                }
                if(selected==s.id){ RoutePreview(s.id);TextButton(onClick={pendingDelete=s.id}){Text(text["delete"])} }
            }
            if(error)Text(text["error"],color=MaterialTheme.colorScheme.error)
        }
    }
}
@Composable private fun RoutePreview(id:String) {
    val app=LocalContext.current.applicationContext as? PawLifeApplication ?:return
    val points by remember(app,id) { app.container.careDatabase.walkDao().observePoints(id) }.collectAsStateWithLifecycle(initialValue=emptyList())
    val color=MaterialTheme.colorScheme.primary
    if(points.size<2)return
    Canvas(Modifier.fillMaxWidth().height(150.dp)){
        val lon0=points.first().lon
        val scale=cos(Math.toRadians(points.first().lat))
        fun x(p:WalkPointEntity)=(((p.lon-lon0+540)%360)-180)*scale
        val x0=points.minOf{ x(it) };val x1=points.maxOf{x(it)}
        val y0=points.minOf{it.lat};val y1=points.maxOf{it.lat}
        val span=maxOf(x1-x0,y1-y0,0.000001)
        val dim=minOf(size.width,size.height)*0.85f
        val coords=points.map{Offset(size.width/2+((x(it)-(x0+x1)/2)/span*dim).toFloat(),size.height/2-((it.lat-(y0+y1)/2)/span*dim).toFloat())}
        coords.zipWithNext().forEach{(a,b)->drawLine(color,a,b,strokeWidth=3.dp.toPx())}
        drawCircle(color,5.dp.toPx(),coords.last())
    }
}
