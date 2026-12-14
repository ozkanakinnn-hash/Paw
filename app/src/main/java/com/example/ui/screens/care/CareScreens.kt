package com.example.ui.screens.care

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.PetAvatar
import com.example.core.i18n.LocalAppStrings
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.CareText
import com.example.core.i18n.LocalEffectiveLocale
import com.example.core.reminders.CareReminders
import com.example.PawLifeApplication
import com.example.data.care.CareRepository
import com.example.domain.care.*
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSpecies
import com.example.domain.model.WeightUnit
import com.example.domain.util.PetMetricsCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable private fun careText() = CareText.forLocale(LocalEffectiveLocale.current)
private fun dateLabel(day: Long, locale: Locale): String = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
private fun timeLabel(minute: Int, locale: Locale): String = LocalTime.of(minute/60, minute%60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
private fun instantLabel(time: Long,locale: Locale): String = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM,FormatStyle.SHORT).withLocale(locale))
private fun nowMinute(): Int = LocalTime.now().let { it.hour*60+it.minute }
private fun allowed(pet: PetProfile): List<CareKind> = CareKind.entries.filter {
    when(it) {
        CareKind.WALK -> pet.species in listOf(PetSpecies.DOG,PetSpecies.OTHER)
        CareKind.GROOMING, CareKind.PLAY, CareKind.WEIGHT -> pet.species != PetSpecies.FISH
        else -> true
    }
}
private fun careIcon(kind: CareKind): ImageVector = when(kind) {
    CareKind.VACCINE -> Icons.Outlined.Vaccines
    CareKind.MEDICATION -> Icons.Outlined.Medication
    CareKind.VET -> Icons.Outlined.MedicalServices
    CareKind.WEIGHT -> Icons.Outlined.MonitorWeight
    CareKind.FOOD -> Icons.Outlined.Restaurant
    CareKind.WATER -> Icons.Outlined.WaterDrop
    CareKind.WALK -> Icons.Outlined.DirectionsWalk
    CareKind.GROOMING -> Icons.Outlined.Spa
    else -> Icons.Outlined.Pets
}
@Composable private fun CareGlyph(kind: CareKind) {
    Surface(shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.primaryContainer) {
        Box(Modifier.size(44.dp),contentAlignment=Alignment.Center) {
            Icon(careIcon(kind),null,tint=MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
@Composable private fun EmptyPet(modifier: Modifier=Modifier) {
    Box(modifier.fillMaxSize().padding(20.dp)) { Text(careText()["noPet"]) }
}
@Composable fun CareHub(pet: PetProfile?, repository: CareRepository, modifier: Modifier=Modifier,initialKind:CareKind=CareKind.VACCINE) {
    if(pet==null) { EmptyPet(modifier); return }
    key(pet.id,initialKind) { CareHubContent(pet, repository, modifier,initialKind) }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun CareHubContent(pet: PetProfile, repository: CareRepository, modifier: Modifier,initialKind:CareKind) {
    val text=careText()
    val locale=LocalEffectiveLocale.current
    val plans by remember(repository,pet.id) { repository.plans(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
    val entries by remember(repository,pet.id) { repository.entries(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
    var kind by remember(initialKind,pet.species) { mutableStateOf(initialKind.takeIf{it in allowed(pet)}?:CareKind.VACCINE) }
    var editPlan by remember { mutableStateOf<CarePlan?>(null) }
    var editEntry by remember { mutableStateOf<CareEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<CareEntry?>(null) }
    var pendingArchive by remember { mutableStateOf<CarePlan?>(null) }
    var error by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    fun operation(block: suspend () -> Unit) { scope.launch { try { block(); error=false } catch(e:CancellationException){throw e} catch(_:Exception){error=true} } }
    var photoTarget by remember { mutableStateOf<Pair<String,Boolean>?>(null) }
    val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri->
        val target=photoTarget
        if(uri!=null && target!=null) operation { repository.attachPhoto(pet.id,target.first,target.second,uri) }
        photoTarget=null
    }
    fun choosePhoto(id:String,isPlan:Boolean){
        photoTarget=id to isPlan
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    editPlan?.let { p ->
        CareEditor(plan=p,entry=null,modifier=modifier,saveError=error,onDismiss={editPlan=null;error=false},onPlan={ value->operation { repository.save(value);editPlan=null } },onEntry={})
        return
    }
    editEntry?.let { e ->
        CareEditor(plan=null,entry=e,modifier=modifier,saveError=error,onDismiss={editEntry=null;error=false},onPlan={},onEntry={value->operation { if(repository.record(value)) { editEntry=null;error=false } else error=true }})
        return
    }
    LazyColumn(modifier.fillMaxSize().testTag("care_hub"), contentPadding=PaddingValues(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            ElevatedCard(Modifier.fillMaxWidth(),shape=androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                colors=CardDefaults.elevatedCardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)){
                Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    PetAvatar(pet.species,pet.photoPath,pet.name,size=56.dp,cornerRadius=16.dp)
                    Column(Modifier.weight(1f)){
                        Text(LocalAppStrings.current.navHealth,style=MaterialTheme.typography.headlineSmall)
                        Text(pet.name,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(horizontalAlignment=Alignment.CenterHorizontally){
                        Icon(Icons.Outlined.FavoriteBorder,null,tint=MaterialTheme.colorScheme.primary)
                        Text(entries.size.toString(),style=MaterialTheme.typography.titleMedium)
                        Text(text["history"],style=MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val featured=listOf(CareKind.VACCINE,CareKind.MEDICATION,CareKind.VET,CareKind.WEIGHT).filter{it in allowed(pet)}
            featured.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    pair.forEach { k ->
                        OutlinedCard(onClick={kind=k},modifier=Modifier.weight(1f),colors=CardDefaults.outlinedCardColors(containerColor=if(kind==k)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                Icon(careIcon(k),null,tint=MaterialTheme.colorScheme.primary)
                                Text(text.kind(k),style=MaterialTheme.typography.titleSmall,modifier=Modifier.weight(1f))
                            }
                        }
                    }
                    if(pair.size==1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                allowed(pet).filterNot{it in featured}.forEach { k -> FilterChip(selected=kind==k,onClick={kind=k},label={Text(text.kind(k))}) }
            }
            Text(text["disclaimer"],style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)

        }
        item {
            Text(text.kind(kind),style=MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if(kind.schedulable) Button(onClick={editPlan=CarePlan(petId=pet.id,kind=kind,title="",startDay=CareSchedule.day(System.currentTimeMillis()),minute=nowMinute())}) { Text(text["addPlan"]) }
                OutlinedButton(onClick={editEntry=CareEntry(petId=pet.id,kind=kind,title="",time=System.currentTimeMillis())}) { Text(text["addRecord"]) }
            }
            if(error) Text(text["error"],color=MaterialTheme.colorScheme.error)
        }
        if(kind==CareKind.WALK) item { WalkPanel(pet) }
        if(kind==CareKind.STOCK) {
            val stocks=entries.filter { it.kind==CareKind.STOCK }.distinctBy { it.title.trim().lowercase() to it.unit }
            items(stocks) { log -> ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
                Text(log.title,style=MaterialTheme.typography.titleMedium)
                val remaining=CareSchedule.stock(entries,log.title,log.unit)
                Text("${text["stockLeft"]}: ${number(remaining,locale)} ${log.unit}")
                if(log.details["threshold"]?.replace(',','.')?.toDoubleOrNull()?.let{remaining<=it}==true) Text(text["lowStock"],color=MaterialTheme.colorScheme.error)
                CareSchedule.stockDays(entries,log.title,log.unit,System.currentTimeMillis())?.let { Text("${text["estimate"]}: ${number(it,locale)}") }
            } } }
        }
        if(kind.schedulable) {
            item { Text(text["plans"],style=MaterialTheme.typography.titleMedium) }
            val filtered=plans.filter { !it.archived && it.kind==kind }
            if(filtered.isEmpty()) item { Text(text["empty"],color=MaterialTheme.colorScheme.onSurfaceVariant) }
            items(filtered,key={it.id}) { p ->
                ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                    Text(p.title,fontWeight=FontWeight.SemiBold)
                    Text("${dateLabel(p.startDay,locale)} · ${timeLabel(p.minute,locale)} · ${text[p.repeat.name.lowercase()]}")
                    p.amount?.let { Text("${number(it,locale)} ${p.unit}") }
                    p.details.forEach { (k,v)->if(v.isNotBlank())Text("${text[k]}: $v") }
                    if(p.notes.isNotBlank()) Text(p.notes)
                    if(p.kind in listOf(CareKind.VACCINE,CareKind.MEDICATION,CareKind.PARASITE,CareKind.VET)){
                        p.photoPath?.let{AsyncImage(model=it,contentDescription=text["photo"],modifier=Modifier.fillMaxWidth().height(110.dp),contentScale=ContentScale.Fit)}
                        Row {TextButton(onClick={choosePhoto(p.id,true)}){Text(text["photo"])}
                            if(p.photoMediaId!=null)TextButton(onClick={operation{repository.attachPhoto(pet.id,p.id,true,null)}}){Text(text["removePhoto"])}}
                    }
                    Row { TextButton(onClick={editPlan=p}) { Text(text["edit"]) }; TextButton(onClick={pendingArchive=p}) { Text(text["delete"]) } }
                } }
            }
        }
        item { Text(text["history"],style=MaterialTheme.typography.titleMedium) }
        val filteredEntries=entries.filter { it.kind==kind }
        if(filteredEntries.isEmpty()) item { Text(text["empty"],color=MaterialTheme.colorScheme.onSurfaceVariant) }
        items(filteredEntries,key={it.id}) { e ->
            ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                Text(e.title,fontWeight=FontWeight.SemiBold)
                Text(instantLabel(e.time,locale),style=MaterialTheme.typography.bodySmall)
                e.amount?.let { Text("${number(it,locale)} ${e.unit}") }
                e.details.forEach { (k,v)->if(v.isNotBlank())Text("${text[k]}: $v") }
                if(e.notes.isNotBlank()) Text(e.notes)
                if(e.kind in listOf(CareKind.VACCINE,CareKind.MEDICATION,CareKind.PARASITE,CareKind.VET,CareKind.HEALTH,CareKind.SYMPTOM)){
                    e.photoPath?.let{AsyncImage(model=it,contentDescription=text["photo"],modifier=Modifier.fillMaxWidth().height(110.dp),contentScale=ContentScale.Fit)}
                    Row {TextButton(onClick={choosePhoto(e.id,false)}){Text(text["photo"])}
                        if(e.photoMediaId!=null)TextButton(onClick={operation{repository.attachPhoto(pet.id,e.id,false,null)}}){Text(text["removePhoto"])}}
                }
                Text(text[if(e.status==CareStatus.DONE)"done" else "skip"],color=MaterialTheme.colorScheme.primary)
                Row { TextButton(onClick={editEntry=e}) { Text(text["edit"]) }; TextButton(onClick={pendingDelete=e}) { Text(text["delete"]) } }
            } }
        }
    }
    pendingDelete?.let { e -> ConfirmDelete({pendingDelete=null}) { operation { repository.delete(e);pendingDelete=null } } }
    pendingArchive?.let { p -> ConfirmDelete({pendingArchive=null}) { operation { repository.archive(p);pendingArchive=null } } }
}
@Composable private fun ConfirmDelete(onDismiss:()->Unit,onConfirm:()->Unit) {
    val text=careText()
    AlertDialog(onDismissRequest=onDismiss,title={Text(text["confirm"])},confirmButton={TextButton(onClick=onConfirm){Text(text["delete"])}},dismissButton={TextButton(onClick=onDismiss){Text(text["cancel"])}})
}
private fun number(v:Double,locale:Locale):String = java.text.NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits=3 }.format(v)
private fun parseAmount(raw:String):Double? = raw.trim().replace(',','.').toDoubleOrNull()?.takeIf { it.isFinite() && it>0 }
private fun defaultUnit(kind:CareKind):String=when(kind){CareKind.FOOD,CareKind.STOCK->"g";CareKind.WATER->"ml";CareKind.WEIGHT->"kg";CareKind.WALK,CareKind.PLAY,CareKind.SLEEP->"min";else->""}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun CareEditor(plan: CarePlan?, entry: CareEntry?, modifier:Modifier, saveError:Boolean, onDismiss:()->Unit,onPlan:(CarePlan)->Unit,onEntry:(CareEntry)->Unit) {
    val text=careText()
    val locale=LocalEffectiveLocale.current
    val context=LocalContext.current
    val kind=plan?.kind ?: requireNotNull(entry).kind
    var title by remember { mutableStateOf(plan?.title ?: entry?.title.orEmpty()) }
    var amount by remember { mutableStateOf((plan?.amount ?: entry?.amount)?.toString().orEmpty()) }
    var unit by remember { mutableStateOf((plan?.unit ?: entry?.unit.orEmpty()).ifBlank { defaultUnit(kind) }) }
    var notes by remember { mutableStateOf(plan?.notes ?: entry?.notes.orEmpty()) }
    var day by remember { mutableLongStateOf(plan?.startDay ?: CareSchedule.day(requireNotNull(entry).time)) }
    var minute by remember { mutableIntStateOf(plan?.minute ?: Instant.ofEpochMilli(requireNotNull(entry).time).atZone(ZoneId.systemDefault()).let { it.hour*60+it.minute }) }
    var repeat by remember { mutableStateOf(plan?.repeat ?: RepeatRule.ONCE) }
    var end by remember { mutableStateOf(plan?.endDay) }
    var reminder by remember { mutableStateOf(plan?.reminder ?: false) }
    var invalid by remember { mutableStateOf(false) }
    var interval by remember { mutableStateOf((plan?.intervalDays?:1).toString()) }
    var details by remember { mutableStateOf(plan?.details ?: entry?.details ?: emptyMap()) }
    val detailFields=when(kind){
        CareKind.VACCINE,CareKind.PARASITE -> listOf("provider","reference","method")
        CareKind.MEDICATION -> listOf("provider","method","reference")
        CareKind.VET -> listOf("provider","contact","address","reason")
        CareKind.HEALTH -> listOf("provider","reason")
        CareKind.SYMPTOM -> listOf("severity","reason")
        CareKind.WATER,CareKind.WEIGHT,CareKind.WALK,CareKind.PLAY -> listOf("goal")
        CareKind.STOCK -> listOf("threshold")
        else -> emptyList()
    }
    var status by remember { mutableStateOf(entry?.status ?: CareStatus.DONE) }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if(granted) { val app=context.applicationContext as? PawLifeApplication; if(app!=null) CareReminders.refresh(app,app.container.careDatabase) } }
    fun pickDate(initial:Long,change:(Long)->Unit) {
        val d=LocalDate.ofEpochDay(initial)
        DatePickerDialog(context,{ _,y,m,dd -> change(LocalDate.of(y,m+1,dd).toEpochDay()) },d.year,d.monthValue-1,d.dayOfMonth).show()
    }
    BackHandler(onBack=onDismiss)
    Column(modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(text.kind(kind),style=MaterialTheme.typography.headlineSmall)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(title,{title=it},label={Text(text["title"])},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("care_editor_title"))
            if(kind.quantity) {
                OutlinedTextField(amount,{amount=it},label={Text(text["amount"])},singleLine=true,modifier=Modifier.fillMaxWidth())
                if(kind==CareKind.WEIGHT) {
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) { listOf("kg","lb").forEach { u->FilterChip(selected=unit==u,onClick={unit=u},label={Text(u)}) } }
                } else OutlinedTextField(unit,{unit=it},label={Text(text["unit"])},singleLine=true,modifier=Modifier.fillMaxWidth())
            }
            detailFields.forEach { field ->
                OutlinedTextField(details[field].orEmpty(),{details=details+(field to it)},label={Text(text[field])},modifier=Modifier.fillMaxWidth())
            }
            OutlinedTextField(notes,{notes=it},label={Text(text["notes"])},modifier=Modifier.fillMaxWidth())
            OutlinedButton(onClick={pickDate(day){day=it}}){Text("${text["date"]}: ${dateLabel(day,locale)}")}
            OutlinedButton(onClick={TimePickerDialog(context,{_,h,m->minute=h*60+m},minute/60,minute%60,true).show()}){Text("${text["time"]}: ${timeLabel(minute,locale)}")}
            if(plan!=null) {
                Text(text["repeat"])
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    RepeatRule.entries.forEach { r->FilterChip(selected=repeat==r,onClick={repeat=r},label={Text(text[r.name.lowercase()])}) }
                }
                if(repeat==RepeatRule.INTERVAL) OutlinedTextField(interval,{interval=it},label={Text(text["intervalDays"])},singleLine=true)
                if(repeat!=RepeatRule.ONCE) {
                    OutlinedButton(onClick={pickDate(end?:day){end=it}}){Text(end?.let{dateLabel(it,locale)}?:text["end"])}
                    if(end!=null) TextButton(onClick={end=null}){Text(text["undo"])}
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
                    Text(text["reminder"],Modifier.weight(1f))
                    Switch(checked=reminder,onCheckedChange={ reminder=it
                        if(it && Build.VERSION.SDK_INT>=33 && !CareReminders.enabled(context)) permission.launch(Manifest.permission.POST_NOTIFICATIONS) })
                }
                if(reminder) Text(text["approximate"],style=MaterialTheme.typography.bodySmall)
            } else if(entry?.planId!=null) {
                Row { FilterChip(status==CareStatus.DONE,{status=CareStatus.DONE},{Text(text["done"])}); Spacer(Modifier.width(6.dp));FilterChip(status==CareStatus.SKIPPED,{status=CareStatus.SKIPPED},{Text(text["skip"])}) }
            }
            if(invalid) Text(text["invalid"],color=MaterialTheme.colorScheme.error)
            if(saveError) Text(text["error"],color=MaterialTheme.colorScheme.error)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
            TextButton(onClick=onDismiss){Text(text["cancel"])}
            Button(onClick={
        val a=parseAmount(amount)
        if(details.values.any{it.length>300} || (kind==CareKind.STOCK && !details["threshold"].isNullOrBlank() && details["threshold"]?.replace(',','.')?.toDoubleOrNull()?.let{it.isFinite()&&it>=0}!=true) || (repeat==RepeatRule.INTERVAL && (interval.toIntOrNull()?:0) !in 1..365) || title.isBlank()||title.length>120||notes.length>2000||unit.length>30||(amount.isNotBlank() && (a==null||unit.isBlank())) ||
            (kind in listOf(CareKind.STOCK,CareKind.WEIGHT) && a==null) || (repeat!=RepeatRule.ONCE && end!=null && end!!<day)) {invalid=true;return@Button}
        val value=if(kind==CareKind.WEIGHT && unit=="lb") a?.div(2.2046226218) else a
        val canonicalUnit=if(kind==CareKind.WEIGHT) "kg" else if(value==null) "" else unit.trim()
        if(plan!=null) onPlan(plan.copy(title=title.trim(),amount=value,unit=canonicalUnit,notes=notes.trim(),startDay=day,minute=minute, repeat=repeat,endDay=if(repeat==RepeatRule.ONCE)null else end,reminder=reminder,intervalDays=if(repeat==RepeatRule.INTERVAL)interval.toIntOrNull()?:1 else 1,details=details.filterValues{it.isNotBlank()}))
        else if(entry!=null) onEntry(entry.copy(title=title.trim(),amount=value,unit=canonicalUnit,notes=notes.trim(),time=LocalDate.ofEpochDay(day).atTime(minute/60,minute%60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),status=status,details=details.filterValues{it.isNotBlank()}))
            }){Text(text["save"])}
        }
    }
}

@Composable fun CareToday(pet:PetProfile,repo:CareRepository,pets:List<PetProfile> = listOf(pet),weightUnit:WeightUnit=WeightUnit.KG,onOpen:()->Unit) {
    val text=careText()
    var all by remember { mutableStateOf(false) }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
        if(pets.size>1) FilterChip(all,{all=!all},{Text(text["all"])})
        (if(all)pets else listOf(pet)).forEach { selected->
            if(all)Text(selected.name,style=MaterialTheme.typography.titleMedium)
            PetCareToday(selected,repo,weightUnit,onOpen)
        }
    }
}
@Composable private fun PetCareToday(pet:PetProfile,repo:CareRepository,weightUnit:WeightUnit,onOpen:()->Unit) {
    key(pet.id) {
        val plans by remember(repo,pet.id) { repo.plans(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
        val entries by remember(repo,pet.id) { repo.entries(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
        val now=System.currentTimeMillis()
        val day=CareSchedule.day(now)
        val today=CareSchedule.between(plans,day,day)
        val completed=entries.filter{it.status==CareStatus.DONE}.mapNotNull{it.slot}.toSet()
        val text=careText()
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(LocalAppStrings.current.dailyCareTitle,style=MaterialTheme.typography.titleLarge)
            if(today.isNotEmpty()) {
                val n=today.count{it.key in completed}
                Text("$n / ${today.size}")
                LinearProgressIndicator(progress={n.toFloat()/today.size},modifier=Modifier.fillMaxWidth())
            }
            OccurrenceList(today,entries,repo)
            val upcoming=CareSchedule.between(plans,day+1,day+14).take(3)
            val lastWeight=entries.firstOrNull{it.kind==CareKind.WEIGHT && it.status==CareStatus.DONE && it.amount!=null}
            if(lastWeight!=null) Text("${text.kind(CareKind.WEIGHT)}: ${PetMetricsCalculator.formatWeight(lastWeight.amount,weightUnit)}")
            Text(text["upcoming"],style=MaterialTheme.typography.titleMedium)
            if(upcoming.isEmpty()) Text(text["empty"])
            upcoming.forEach { o->OutlinedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    CareGlyph(o.plan.kind)
                    Column { Text(o.plan.title,style=MaterialTheme.typography.titleMedium); Text(dateLabel(o.day,LocalEffectiveLocale.current),style=MaterialTheme.typography.bodyMedium) }
                }
            } }
            OutlinedButton(onClick=onOpen){Text(text["plans"])}
        }
    }
}
@Composable private fun OccurrenceList(tasks:List<CareOccurrence>,entries:List<CareEntry>,repo:CareRepository) {
    val text=careText()
    val locale=LocalEffectiveLocale.current
    val scope=rememberCoroutineScope()
    var error by remember { mutableStateOf(false) }
    if(tasks.isEmpty()) Text(text["empty"],color=MaterialTheme.colorScheme.onSurfaceVariant)
    tasks.forEach { o->
        val log=entries.firstOrNull{it.slot==o.key}
        OutlinedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                CareGlyph(o.plan.kind)
                Column(Modifier.weight(1f)) {
                    Text(o.plan.title,style=MaterialTheme.typography.titleMedium)
                    Text("${text.kind(o.plan.kind)} · ${timeLabel(o.plan.minute,locale)}",style=MaterialTheme.typography.bodySmall)
                }
                if(log?.status==CareStatus.DONE) Icon(Icons.Outlined.CheckCircle,null,tint=MaterialTheme.colorScheme.primary)
            }
            o.plan.amount?.let{Text("${number(it,locale)} ${o.plan.unit}")}
            if(log!=null) Text(text[if(log.status==CareStatus.DONE)"done" else "skip"])
            else if(o.at<System.currentTimeMillis()) Text(text["overdue"],color=MaterialTheme.colorScheme.error)
            Row {
                if(log==null) {
                    TextButton(onClick={scope.launch { try { repo.complete(o,CareStatus.DONE);error=false } catch(e:CancellationException){throw e}catch(_:Exception){error=true} }}){Text(text["done"])}
                    TextButton(onClick={scope.launch { try { repo.complete(o,CareStatus.SKIPPED);error=false } catch(e:CancellationException){throw e}catch(_:Exception){error=true} }}){Text(text["skip"])}
                } else TextButton(onClick={scope.launch { try {repo.delete(log);error=false}catch(e:CancellationException){throw e}catch(_:Exception){error=true} }}){Text(text["undo"])}
            }
        } }
    }
    if(error) Text(text["error"],color=MaterialTheme.colorScheme.error)
}
@OptIn(ExperimentalLayoutApi::class)
@Composable fun CareCalendar(pet:PetProfile?, repo:CareRepository, modifier:Modifier=Modifier) {
    if(pet==null){EmptyPet(modifier);return}
    key(pet.id) {
        val plans by remember(repo,pet.id) { repo.plans(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
        val entries by remember(repo,pet.id) { repo.entries(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
        val locale=LocalEffectiveLocale.current
        val text=careText()
        var day by remember { mutableLongStateOf(CareSchedule.day(System.currentTimeMillis())) }
        var filter by remember { mutableStateOf<CareKind?>(null) }
        val selected=LocalDate.ofEpochDay(day)
        val month=YearMonth.from(selected)
        val first=month.atDay(1)
        val offset=first.dayOfWeek.value-1
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(pet.name,style=MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                TextButton(onClick={day=selected.minusMonths(1).toEpochDay()}){Text("‹")}
                Text(month.format(DateTimeFormatter.ofPattern("LLLL yyyy",locale)),modifier=Modifier.padding(top=12.dp),fontWeight=FontWeight.Bold)
                TextButton(onClick={day=selected.plusMonths(1).toEpochDay()}){Text("›")}
            }
            Row { (1..7).forEach{Text(DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.NARROW,locale),Modifier.weight(1f))} }
            (0..5).forEach { week -> Row {
                (0..6).forEach { col ->
                    val n=week*7+col-offset+1
                    if(n in 1..month.lengthOfMonth()) {
                        val d=month.atDay(n).toEpochDay()
                        val count=plans.count { CareSchedule.occurrence(it,d)!=null }
                        TextButton(onClick={day=d},modifier=Modifier.weight(1f),contentPadding=PaddingValues(0.dp),colors=ButtonDefaults.textButtonColors(containerColor=if(day==d)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)) {
                            Text(if(count>0)"$n •" else "$n")
                        }
                    } else Spacer(Modifier.weight(1f))
                }
            } }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){TextButton(onClick={day--}){Text(text["previous"])};TextButton(onClick={day=CareSchedule.day(System.currentTimeMillis())}){Text(text["today"])};TextButton(onClick={day++}){Text(text["next"])}}
            Text(dateLabel(day,locale),style=MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                FilterChip(filter==null,{filter=null},{Text(text["all"])})
                plans.map{it.kind}.distinct().forEach{k->FilterChip(filter==k,{filter=k},{Text(text.kind(k))})}
            }
            OccurrenceList(CareSchedule.between(plans.filter{filter==null||it.kind==filter},day,day),entries,repo)
            Text(text["history"],style=MaterialTheme.typography.titleMedium)
            entries.filter{CareSchedule.day(it.time)==day && (filter==null||it.kind==filter)}.forEach{Text("${text.kind(it.kind)} · ${it.title}")}
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable fun CareInsights(pet:PetProfile?,repo:CareRepository,modifier:Modifier=Modifier,weightUnit:WeightUnit=WeightUnit.KG) {
    if(pet==null){EmptyPet(modifier);return}
    key(pet.id) {
        val entries by remember(repo,pet.id) { repo.entries(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
        val plans by remember(repo,pet.id) { repo.plans(pet.id) }.collectAsStateWithLifecycle(initialValue=emptyList())
        val text=careText();val locale=LocalEffectiveLocale.current
        var range by remember { mutableIntStateOf(7) }
        val today=CareSchedule.day(System.currentTimeMillis())
        val from=today-range+1
        val relevant=entries.filter{CareSchedule.day(it.time) in from..today}
        val tasks=CareSchedule.between(plans,from,today).filter{it.at<=System.currentTimeMillis()}
        val completed=entries.filter{it.status==CareStatus.DONE}.mapNotNull{it.slot}.toSet()
        val accent=MaterialTheme.colorScheme.primary
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(pet.name,style=MaterialTheme.typography.headlineMedium)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) { listOf(7,30,90,365).forEach{n->FilterChip(range==n,{range=n},{Text("$n ${text["days"]}")})} }
            if(tasks.isNotEmpty()) {
                val count=tasks.count{it.key in completed}
                Text("${text["done"]}: $count / ${tasks.size}")
                LinearProgressIndicator(progress={count.toFloat()/tasks.size},modifier=Modifier.fillMaxWidth())
            }
            if(relevant.isEmpty()) Text(text["empty"])
            CareKind.entries.forEach { k ->
                val logs=relevant.filter{it.kind==k && it.status==CareStatus.DONE}
                if(logs.isNotEmpty()) ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                    Text(text.kind(k),style=MaterialTheme.typography.titleMedium)
                    Text("${logs.size} ${text["records"]}")
                    if(k==CareKind.WEIGHT) {
                        val points=logs.filter{it.amount!=null}.sortedBy{it.time}
                        points.lastOrNull()?.let{Text(PetMetricsCalculator.formatWeight(it.amount,weightUnit).orEmpty())}
                        if(points.size>1) {
                            val min=points.minOf{it.amount!!};val max=points.maxOf{it.amount!!}
                            Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                                val coords=points.mapIndexed { i,e->Offset(size.width*i/(points.size-1),size.height*(0.9f-0.8f*((e.amount!!-min)/(max-min).coerceAtLeast(0.001)).toFloat())) }
                                coords.zipWithNext().forEach{(a,b)->drawLine(accent,a,b,strokeWidth=3.dp.toPx())}
                                coords.forEach{drawCircle(accent,4.dp.toPx(),it)}
                            }
                            Text("${PetMetricsCalculator.formatWeight(min,weightUnit)} – ${PetMetricsCalculator.formatWeight(max,weightUnit)}")
                        }
                    } else if(k.quantity) logs.filter{it.amount!=null}.groupBy{it.unit}.forEach{(unit,records)->Text("${number(records.sumOf{it.amount!!},locale)} $unit")}
                } }
            }
        }
    }
}

@Composable fun NotificationSettings() {
    val context=LocalContext.current
    val text=careText()
    val app=context.applicationContext as? PawLifeApplication ?:return
    var allowed by remember { mutableStateOf(CareReminders.enabled(context)) }
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        allowed=CareReminders.enabled(context)
        CareReminders.refresh(app,app.container.careDatabase)
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed=CareReminders.enabled(context)
        CareReminders.refresh(app,app.container.careDatabase)
    }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(text["notifications"],style=MaterialTheme.typography.titleMedium)
            Text(text["approximate"],style=MaterialTheme.typography.bodySmall)
            if(!allowed && Build.VERSION.SDK_INT>=33) TextButton(onClick={permission.launch(Manifest.permission.POST_NOTIFICATIONS)}) { Text(text["permission"]) }
            OutlinedButton(onClick={
                val intent=if(Build.VERSION.SDK_INT>=26) android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,context.packageName)
                else android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+context.packageName))
                launcher.launch(intent)
            }) { Text(text["notifications"]) }
        }
    }
}
