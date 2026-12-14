package com.example.ui.screens.life

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.export.PetExport
import com.example.core.export.DocumentPreview
import com.example.core.export.PreviewPage
import com.example.core.i18n.*
import com.example.data.life.*
import com.example.domain.care.*
import com.example.domain.life.*
import com.example.domain.model.PetProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale
import java.util.UUID

private enum class LifeTab(val label:String) { ID("identity"), DOC("documents"), EXP("expenses"), FOOD("nutrition"), MEMORY("memories"), ANALYTICS("analytics") }
@Composable private fun lifeText()=LifeText.forLocale(LocalEffectiveLocale.current)
private fun today()=LocalDate.now().toEpochDay()
private fun dayLabel(day:Long,locale:Locale)=LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
private fun money(v:Long,unit:String,locale:Locale)=java.text.NumberFormat.getCurrencyInstance(locale).apply { currency=Currency.getInstance(unit) }.format(LifeMath.majorUnits(v,unit))

@OptIn(ExperimentalLayoutApi::class,ExperimentalMaterial3Api::class)
@Composable fun LifeScreen(pet:PetProfile?,repo:LifeRepository,onBack:()->Unit,initial:String="identity") {
    val text=lifeText()
    var tab by remember(pet?.id) { mutableStateOf(LifeTab.entries.firstOrNull{it.label==initial}?:LifeTab.ID) }
    Scaffold(topBar={TopAppBar(title={Text(pet?.name?:text.getValue("hub"))},navigationIcon={TextButton(onClick=onBack){Text(text.getValue("back"))}})}) { padding ->
        if(pet==null){ Text(LocalAppStrings.current.notSet,Modifier.padding(padding));return@Scaffold }
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp)) {
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){LifeTab.entries.forEach { t->FilterChip(selected=t==tab,onClick={tab=t},label={Text(text.getValue(t.label))}) }}
            key(pet.id,tab) {
                when(tab) {
                    LifeTab.ID -> IdentityPane(pet,repo)
                    LifeTab.DOC -> DocumentsPane(pet,repo)
                    LifeTab.EXP -> RecordsPane(pet,repo,LifeKind.EXPENSE)
                    LifeTab.FOOD -> RecordsPane(pet,repo,LifeKind.NUTRITION)
                    LifeTab.MEMORY -> RecordsPane(pet,repo,LifeKind.MILESTONE)
                    LifeTab.ANALYTICS -> AnalyticsPane(pet,repo)
                }
            }
        }
    }
}

@Composable private fun IdentityPane(pet:PetProfile,repo:LifeRepository) {
    val text=lifeText();val strings=LocalAppStrings.current;val locale=LocalEffectiveLocale.current
    val care=CareText.forLocale(locale);val context=LocalContext.current;val scope=rememberCoroutineScope()
    var contact by remember {mutableStateOf("")}
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val payload=remember(pet.name,pet.species,contact,locale) {PetExport.identityPayload(pet.name,strings.speciesLabel(pet.species),contact)}
    val qr=remember(payload){PetExport.qr(payload)}
    fun execute(block:suspend ()->Unit){scope.launch{busy=true;try{block();status=text.getValue("success")}catch(e:CancellationException){throw e}catch(_:Exception){status=text.getValue("invalid")}finally{busy=false}}}
    val qrSave=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")){uri->
        if(uri!=null)execute {withContext(Dispatchers.IO){requireNotNull(context.contentResolver.openOutputStream(uri)).use { require(qr.compress(Bitmap.CompressFormat.PNG,100,it)) }}}
    }
    val pdfSave=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
        if(uri!=null)execute{
            val entries=repo.care(pet.id)
            val lines=buildList {
                add("PawLife — "+text.getValue("identity"))
                add(pet.name+" · "+strings.speciesLabel(pet.species))
                pet.breed?.let{add(strings.fieldBreed+": "+it)}
                pet.weightKg?.let{add(strings.fieldWeight+": "+it+" kg")}
                pet.microchipNumber?.let{add(strings.fieldMicrochip+": "+it)}
                pet.allergies?.let{add(strings.fieldAllergies+": "+it)}
                pet.chronicConditions?.let{add(strings.fieldChronicConditions+": "+it)}
                pet.veterinarianName?.let{add(strings.sectionVeterinarian+": "+it)}
                pet.specialNotes?.let{add(strings.fieldSpecialNotes+": "+it)}
                add(care["disclaimer"])
                add(care["history"])
                entries.filter{it.kind in setOf(CareKind.VACCINE,CareKind.MEDICATION,CareKind.VET,CareKind.PARASITE,CareKind.HEALTH,CareKind.SYMPTOM,CareKind.WEIGHT)}.forEach { e->
                    add(dayLabel(CareSchedule.day(e.time),locale)+" · "+care.kind(e.kind)+" · "+e.title+" · "+care[if(e.status==CareStatus.DONE)"done" else "skip"])
                    if(e.amount!=null)add("${e.amount} ${e.unit}")
                    if(e.notes.isNotBlank())add(e.notes)
                    e.details.forEach{(k,v)->add("$k: $v")}
                }
            }
            withContext(Dispatchers.IO){PetExport.pdf(lines,requireNotNull(context.contentResolver.openOutputStream(uri)))}
        }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        ElevatedCard(Modifier.fillMaxWidth()) {Column(Modifier.fillMaxWidth().padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Text(pet.name,style=MaterialTheme.typography.headlineMedium);Text(strings.speciesLabel(pet.species))
            Image(qr.asImageBitmap(),contentDescription=text.getValue("identity"),modifier=Modifier.size(200.dp))
        }}
        OutlinedTextField(contact,{contact=it.take(120)},label={Text(text.getValue("contact"))},modifier=Modifier.fillMaxWidth(),singleLine=true)
        Text(text.getValue("privacy"),style=MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick={qrSave.launch("PawLife-ID.png")},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text(text.getValue("qr"))}
        Button(onClick={pdfSave.launch("PawLife-health.pdf")},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text(text.getValue("pdf"))}
        if(status.isNotBlank())Text(status)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun DocumentsPane(pet:PetProfile,repo:LifeRepository){
    val text=lifeText();val locale=LocalEffectiveLocale.current;val context=LocalContext.current;val scope=rememberCoroutineScope()
    val docs by remember(repo,pet.id){repo.documents(pet.id)}.collectAsStateWithLifecycle(initialValue=emptyList())
    var kind by remember{mutableStateOf(DocumentKind.OTHER)}
    var target by remember{mutableStateOf<PetDocumentEntity?>(null)}
    var preview by remember{mutableStateOf<PetDocumentEntity?>(null)}
    var delete by remember{mutableStateOf<PetDocumentEntity?>(null)}
    var busy by remember{mutableStateOf(false)}
    var status by remember{mutableStateOf("")}
    fun execute(block:suspend ()->Unit){scope.launch{busy=true;try{block();status=text.getValue("success")}catch(e:CancellationException){throw e}catch(_:Exception){status=text.getValue("invalid")}finally{busy=false}}}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)execute{
            val name=withContext(Dispatchers.IO){context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0) else null}?:text.getValue("documents")}
            val input=withContext(Dispatchers.IO){requireNotNull(context.contentResolver.openInputStream(uri))}
            repo.importDocument(pet.id,kind,name,input)
        }
    }
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->
        val doc=target;target=null;val uri=result.data?.data
        if(doc!=null && uri!=null)execute{repo.export(pet.id,doc.id,withContext(Dispatchers.IO){requireNotNull(context.contentResolver.openOutputStream(uri))})}
    }
    preview?.let{doc->
        DocumentPreviewPane(doc,repo){preview=null}
        return
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text(text.getValue("locally"));Text(text.getValue("fileLimit"),style=MaterialTheme.typography.bodySmall)
        Text(text.getValue("chooseType"))
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){DocumentKind.entries.forEach{k->FilterChip(kind==k,{kind=k},{Text(text.getValue(k.name))})}}
        Button(onClick={picker.launch(arrayOf("application/pdf","image/jpeg","image/png"))},enabled=!busy){Text(text.getValue("import"))}
        if(docs.isEmpty())Text(text.getValue("empty"))
        docs.forEach{d->ElevatedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){
            Text(d.title,style=MaterialTheme.typography.titleMedium)
            Text(text.getValue(d.kind)+" · "+(d.size/1024+1)+" KB · "+dayLabel(CareSchedule.day(d.createdAt),locale))
            Row{TextButton(enabled=!busy,onClick={preview=d}){Text(text.getValue("preview"))};TextButton(enabled=!busy,onClick={
                target=d
                val extension=when(d.mime){"application/pdf"->".pdf";"image/png"->".png";else->".jpg"}
                exporter.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(d.mime).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,d.title.substringBeforeLast(".").take(100)+extension))
            }){Text(text.getValue("export"))};TextButton(enabled=!busy,onClick={delete=d}){Text(text.getValue("delete"))}}
        }}}
        if(status.isNotBlank())Text(status)
    }
    delete?.let{d->AlertDialog(onDismissRequest={delete=null},title={Text(text.getValue("deleteConfirm"))},confirmButton={TextButton(onClick={delete=null;execute{repo.deleteDocument(pet.id,d.id)}}){Text(text.getValue("delete"))}},dismissButton={TextButton(onClick={delete=null}){Text(text.getValue("cancel"))}})}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun RecordsPane(pet:PetProfile,repo:LifeRepository,kind:LifeKind){
    val text=lifeText();val locale=LocalEffectiveLocale.current;val scope=rememberCoroutineScope()
    val all by remember(repo,pet.id){repo.records(pet.id)}.collectAsStateWithLifecycle(initialValue=emptyList())
    val goals by remember(repo,pet.id){repo.goals(pet.id)}.collectAsStateWithLifecycle(initialValue=emptyList())
    var currency by remember {mutableStateOf(runCatching{Currency.getInstance(locale).currencyCode}.getOrNull()?:"USD")}
    var editor by remember{mutableStateOf<LifeRecordEntity?>(null)}
    var deleting by remember{mutableStateOf<LifeRecordEntity?>(null)}
    var status by remember{mutableStateOf("")}
    var goalRaw by remember(currency){mutableStateOf("")}
    val records=all.filter{it.kind==kind.name}
    fun execute(block:suspend ()->Unit){scope.launch{try{block();status=text.getValue("success")}catch(e:CancellationException){throw e}catch(_:Exception){status=text.getValue("invalid")}}}
    editor?.let{r->
        RecordEditor(r,onCancel={editor=null;status=""},saveStatus=status,onSave={next->execute{repo.save(next);editor=null}})
        return
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        if(kind!=LifeKind.MILESTONE){
            if(kind==LifeKind.EXPENSE){
                val units=listOf(currency,"TRY","USD","EUR","GBP","JPY","KRW","BRL","CAD","AUD").distinct()
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){units.forEach{u->FilterChip(currency==u,{currency=u},{Text(u)})}}
            }
            val unit=if(kind==LifeKind.EXPENSE)currency else "kcal"
            val period=if(kind==LifeKind.EXPENSE)LifeMath.monthDays(today()) else today()..today()
            val filtered=records.filter{it.unit==unit && it.day in period}
            val sum=filtered.sumOf{it.amount}
            val goal=goals.firstOrNull{it.kind==kind.name&&it.unit==unit}
            val label=if(kind==LifeKind.EXPENSE)text.getValue("budget") else text.getValue("goal")
            fun formatted(n:Long)=if(kind==LifeKind.EXPENSE)money(n,unit,locale) else "$n kcal"
            ElevatedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(if(kind==LifeKind.EXPENSE)text.getValue("month") else text.getValue("today"),style=MaterialTheme.typography.titleMedium)
                Text(formatted(sum),style=MaterialTheme.typography.headlineSmall)
                if(goal!=null){Text(label+": "+formatted(goal.amount));LinearProgressIndicator(progress={LifeMath.ratio(sum,goal.amount)},modifier=Modifier.fillMaxWidth())}
                if(kind==LifeKind.NUTRITION)Text(text.getValue("onlyGoal"),style=MaterialTheme.typography.bodySmall)
                OutlinedTextField(goalRaw,{goalRaw=it},label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth())
                Row{TextButton(onClick={execute{
                    val value=if(kind==LifeKind.EXPENSE)LifeMath.minorUnits(goalRaw,unit) else LifeMath.calories(goalRaw)
                    requireNotNull(value);repo.goal(LifeGoalEntity(pet.id,kind.name,unit,value));goalRaw=""
                }}){Text(text.getValue("save"))}
                if(goal!=null)TextButton(onClick={execute{repo.goal(goal.copy(amount=0))}}){Text(text.getValue("clear"))}}
                if(kind==LifeKind.EXPENSE)filtered.groupBy{it.category}.forEach{(cat,items)->Text(text.getValue(cat)+": "+formatted(items.sumOf{it.amount}))}
            }}
        }
        Button(onClick={editor=LifeRecordEntity(UUID.randomUUID().toString(),pet.id,kind.name,ExpenseCategory.OTHER.name,"",0,if(kind==LifeKind.EXPENSE)currency else if(kind==LifeKind.NUTRITION)"kcal" else "",today(),"")},modifier=Modifier.testTag("life_add_record")){Text(CareText.forLocale(locale)["addRecord"])}
        if(records.isEmpty())Text(text.getValue("empty"))
        records.forEach{r->ElevatedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){
            Text(r.title,style=MaterialTheme.typography.titleMedium);Text(dayLabel(r.day,locale))
            if(kind==LifeKind.EXPENSE)Text(text.getValue(r.category)+" · "+money(r.amount,r.unit,locale))
            if(kind==LifeKind.NUTRITION)Text("${r.amount} kcal")
            if(r.notes.isNotBlank())Text(r.notes)
            Row{TextButton(onClick={editor=r}){Text(text.getValue("edit"))};TextButton(onClick={deleting=r}){Text(text.getValue("delete"))}}
        }}}
        if(status.isNotBlank())Text(status)
    }
    deleting?.let{r->AlertDialog(onDismissRequest={deleting=null},title={Text(text.getValue("deleteConfirm"))},confirmButton={TextButton(onClick={deleting=null;execute{repo.delete(r)}}){Text(text.getValue("delete"))}},dismissButton={TextButton(onClick={deleting=null}){Text(text.getValue("cancel"))}})}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun RecordEditor(r:LifeRecordEntity,onCancel:()->Unit,saveStatus:String,onSave:(LifeRecordEntity)->Unit){
    val text=lifeText();val locale=LocalEffectiveLocale.current;val context=LocalContext.current
    val kind=LifeKind.valueOf(r.kind)
    var title by remember{mutableStateOf(r.title)}
    var notes by remember{mutableStateOf(r.notes)}
    var raw by remember{mutableStateOf(if(r.amount==0L)"" else if(kind==LifeKind.EXPENSE)LifeMath.majorUnits(r.amount,r.unit).toPlainString() else r.amount.toString())}
    var category by remember{mutableStateOf(r.category)}
    var day by remember{mutableLongStateOf(r.day)}
    var invalid by remember{mutableStateOf(false)}
    BackHandler(onBack=onCancel)
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        OutlinedTextField(title,{title=it},label={Text(text.getValue("title"))},modifier=Modifier.fillMaxWidth().testTag("life_record_title"))
        if(kind!=LifeKind.MILESTONE)OutlinedTextField(raw,{raw=it},label={Text(if(kind==LifeKind.EXPENSE)text.getValue("amount")+" ("+r.unit+")" else text.getValue("calories"))},singleLine=true,modifier=Modifier.fillMaxWidth())
        if(kind==LifeKind.EXPENSE)FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){ExpenseCategory.entries.forEach{c->FilterChip(c.name==category,{category=c.name},{Text(text.getValue(c.name))})}}
        OutlinedButton(onClick={val d=LocalDate.ofEpochDay(day);DatePickerDialog(context,{_,y,m,dd->day=LocalDate.of(y,m+1,dd).toEpochDay()},d.year,d.monthValue-1,d.dayOfMonth).show()}){Text(dayLabel(day,locale))}
        OutlinedTextField(notes,{notes=it},label={Text(text.getValue("notes"))},modifier=Modifier.fillMaxWidth())
        if(invalid || saveStatus==text.getValue("invalid"))Text(text.getValue("invalid"),color=MaterialTheme.colorScheme.error)
        Row{TextButton(onClick=onCancel){Text(text.getValue("cancel"))};Button(onClick={
            val value=when(kind){LifeKind.EXPENSE->LifeMath.minorUnits(raw,r.unit);LifeKind.NUTRITION->LifeMath.calories(raw);LifeKind.MILESTONE->0L}
            if(value==null||title.isBlank()||title.length>120||notes.length>2000||day>today()){invalid=true;return@Button}
            onSave(r.copy(title=title.trim(),notes=notes.trim(),amount=value,category=category,day=day))
        }){Text(text.getValue("save"))}}
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun AnalyticsPane(pet:PetProfile,repo:LifeRepository){
    val text=lifeText();val locale=LocalEffectiveLocale.current
    val records by remember(repo,pet.id){repo.records(pet.id)}.collectAsStateWithLifecycle(initialValue=emptyList())
    val walks by remember(repo,pet.id){repo.walks(pet.id)}.collectAsStateWithLifecycle(initialValue=emptyList())
    var care by remember{mutableStateOf<List<CareEntry>>(emptyList())}
    LaunchedEffect(repo,pet.id){care=repo.care(pet.id)}
    var days by remember{mutableIntStateOf(7)}
    val range=(today()-days+1)..today()
    val logs=records.filter{it.day in range}
    val completed=care.filter{it.status==CareStatus.DONE && CareSchedule.day(it.time) in range}
    val walk=walks.filter{it.state=="FINISHED" && CareSchedule.day(it.startedAt) in range}
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf(7,30,90,365).forEach{n->FilterChip(days==n,{days=n},{Text("$n "+text.getValue("range"))})}}
        Text(text.getValue("walkDistance")+": "+java.text.NumberFormat.getNumberInstance(locale).format(walk.sumOf{it.distanceMeters}/1000)+" km")
        Text(text.getValue("walkTime")+": "+(walk.sumOf{it.durationMillis}/60000)+" min")
        Text(text.getValue("careCount")+": "+completed.size)
        completed.groupBy{it.kind}.forEach{(k,v)->Text(CareText.forLocale(locale).kind(k)+": "+v.size)}
        logs.filter{it.kind==LifeKind.EXPENSE.name}.groupBy{it.unit}.forEach{(unit,v)->Text(text.getValue("expenses")+": "+money(v.sumOf{it.amount},unit,locale))}
        val nutrition=logs.filter{it.kind==LifeKind.NUTRITION.name}.groupBy{it.day}.mapValues{(_,v)->v.sumOf{it.amount}}
        if(nutrition.isNotEmpty()){
            Text(text.getValue("nutrition")+" · "+nutrition.values.sum()+" kcal")
            val max=nutrition.values.maxOrNull()!!.coerceAtLeast(1)
            val tint=MaterialTheme.colorScheme.primary
            Canvas(Modifier.fillMaxWidth().height(110.dp)){
                val width=size.width/days
                range.forEachIndexed{i,d->val h=size.height*((nutrition[d]?:0L).toFloat()/max);if(h>0)drawRect(tint,topLeft=androidx.compose.ui.geometry.Offset(i*width,size.height-h),size=androidx.compose.ui.geometry.Size(width*0.8f,h))}
            }
            Text(dayLabel(range.first,locale)+" – "+dayLabel(range.last,locale),style=MaterialTheme.typography.bodySmall)
        }else Text(text.getValue("empty"))
    }
}

@Composable private fun DocumentPreviewPane(doc:PetDocumentEntity,repo:LifeRepository,onClose:()->Unit){
    val context=LocalContext.current;val text=lifeText();val care=CareText.forLocale(LocalEffectiveLocale.current)
    var index by remember(doc.id){mutableIntStateOf(0)}
    var result by remember(doc.id){mutableStateOf<PreviewPage?>(null)}
    var error by remember{mutableStateOf(false)}
    BackHandler(onBack=onClose)
    LaunchedEffect(doc.id,index){
        error=false;result=null
        try{result=DocumentPreview.render(context,repo,doc,index)}
        catch(e:CancellationException){throw e}catch(_:Exception){error=true}
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        TextButton(onClick=onClose){Text(text.getValue("back"))}
        Text(doc.title,style=MaterialTheme.typography.titleLarge)
        val page=result
        if(error)Text(text.getValue("invalid")) else if(page==null)CircularProgressIndicator()
        else{
            Image(page.image.asImageBitmap(),contentDescription=doc.title,modifier=Modifier.fillMaxWidth().heightIn(max=650.dp))
            if(page.pages>1)Row(verticalAlignment=Alignment.CenterVertically){
                TextButton(enabled=page.page>0,onClick={index=page.page-1}){Text(care["previous"])}
                Text("${page.page+1} / ${page.pages}")
                TextButton(enabled=page.page+1<page.pages,onClick={index=page.page+1}){Text(care["next"])}
            }
        }
    }
}
