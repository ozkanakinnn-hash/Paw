package com.example.ui.screens.today

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.brand.BrandConfig
import com.example.core.i18n.CareText
import com.example.core.i18n.DashboardText
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalEffectiveLocale
import com.example.data.care.CareRepository
import com.example.domain.care.*
import com.example.domain.model.AppSettings
import com.example.domain.model.LifeStage
import com.example.domain.model.PetProfile
import com.example.domain.model.PetSex
import com.example.domain.model.PetSpecies
import com.example.domain.util.PetMetricsCalculator
import com.example.ui.components.CenteredMaxWidthColumn
import com.example.ui.components.PetAvatar
import com.example.ui.components.PetSwitcherSheet
import com.example.ui.theme.PawLifeTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

private val Forest = Color(0xFF123826)
private val HeaderWhite = Color(0xFFF9FCF8)
private val HeaderMint = Color(0xFFD8F0D9)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    pets: List<PetProfile>,
    activePet: PetProfile?,
    settings: AppSettings,
    onSelectActivePet: (String) -> Unit,
    onAddPet: () -> Unit,
    onEditPet: (String) -> Unit,
    onViewPetDetails: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    careRepository: CareRepository? = null,
    onOpenCare: (CareKind) -> Unit = {},
    onOpenAllCare: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenDocuments: (() -> Unit)? = null
) {
    val strings=LocalAppStrings.current
    val locale=LocalEffectiveLocale.current
    var showSwitcherSheet by remember { mutableStateOf(false) }
    val now by produceState(System.currentTimeMillis()) {
        while(true){ delay(60_000);value=System.currentTimeMillis() }
    }
    val snapshot=if(activePet!=null && careRepository!=null) key(activePet.id) { rememberSnapshot(careRepository,activePet.id,now) } else null
    var allPets by remember { mutableStateOf(false) }

    CenteredMaxWidthColumn(modifier=modifier.fillMaxSize()) {
        val background=MaterialTheme.colorScheme.background
        LazyColumn(
            modifier=Modifier.fillMaxSize()
                .background(Brush.verticalGradient(0f to Forest,0.40f to background,1f to background))
                .testTag("today_screen"),
            verticalArrangement=Arrangement.spacedBy(10.dp)
        ) {
            item(key="dashboard_header") {
                DashboardHeader(now,onOpenSettings,onOpenCalendar,careRepository!=null)
            }
            item(key="dashboard_pet") {
                Box(Modifier.fillMaxWidth().padding(horizontal=12.dp)) {
                    if(activePet!=null) {
                        ActivePetHeroCard(activePet,pets.size>1,settings,snapshot,
                            {showSwitcherSheet=true},onAddPet,{onEditPet(activePet.id)},
                            {onViewPetDetails(activePet.id)},onOpenCare)
                    }else EmptyHomePetCard(onCreateFirstPet=onAddPet)
                }
            }
            if(activePet!=null&&careRepository!=null&&snapshot!=null) {
                item {
                    DashboardQuickGrid(activePet,onOpenCare,onOpenAllCare,onOpenDocuments,
                        modifier=Modifier.padding(horizontal=12.dp))
                }
                item {
                    DailyCarePanel(snapshot,careRepository,onOpenAllCare,onOpenCalendar,
                        modifier=Modifier.padding(horizontal=12.dp))
                }
                // Retain the previous multi-pet care overview, without crowding the normal dashboard.
                if(pets.size>1) {
                    item {
                        FilterChip(selected=allPets,onClick={allPets=!allPets},
                            label={Text(CareText.forLocale(locale)["all"]+" · "+strings.myPetsTitle)},
                            leadingIcon={Icon(Icons.Outlined.Pets,null)},
                            modifier=Modifier.padding(horizontal=12.dp).testTag("dashboard_all_pets"))
                    }
                    if(allPets) pets.filter{it.id!=activePet.id}.forEach{other->
                        item(key="care_"+other.id) {
                            val otherSnapshot=rememberSnapshot(careRepository,other.id,now)
                            Column(Modifier.padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                Text(other.name,style=MaterialTheme.typography.titleMedium)
                                DailyCarePanel(otherSnapshot,careRepository,
                                    {onSelectActivePet(other.id);onOpenAllCare()},
                                    {onSelectActivePet(other.id);onOpenCalendar()})
                            }
                        }
                    }
                }
            }else{
                // Existing offline/test containers without a care repository retain working profile actions.
                if(activePet!=null) item {
                    Column(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Text(strings.quickActionsTitle,style=MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            FilledTonalButton(onAddPet,modifier=Modifier.testTag("quick_action_add_pet")){Icon(Icons.Rounded.Add,null);Text(strings.addPet)}
                            OutlinedButton({onEditPet(activePet.id)},modifier=Modifier.testTag("quick_action_edit_pet")){Icon(Icons.Rounded.Edit,null);Text(strings.editProfile)}
                            OutlinedButton({onViewPetDetails(activePet.id)},modifier=Modifier.testTag("quick_action_view_pet")){Icon(Icons.Rounded.Info,null);Text(strings.viewDetails)}
                        }
                    }
                }
                item { Box(Modifier.padding(horizontal=12.dp)) { PhaseInfrastructureCard(strings.dailyCareTitle,Icons.Outlined.Spa,strings.dailyCareEmptyTitle,strings.dailyCareEmptyBody,"today_daily_care_empty") } }
                item { Box(Modifier.padding(horizontal=12.dp)) { PhaseInfrastructureCard(strings.upcomingEventsTitle,Icons.Outlined.EventNote,strings.upcomingEventsEmptyTitle,strings.upcomingEventsEmptyBody,"today_upcoming_events_empty") } }
            }
            item {
                // Decorative, noninteractive image; no emoji or baked-in labels.
                Image(painterResource(R.drawable.paw_dashboard_footer),null,
                    Modifier.fillMaxWidth().height(58.dp),alignment=Alignment.BottomCenter,contentScale=ContentScale.Crop)
            }
        }
    }
    if(showSwitcherSheet) PetSwitcherSheet(pets=pets,activePetId=activePet?.id,weightUnit=settings.weightUnit,
        onSelectPet=onSelectActivePet,onAddPet=onAddPet,onDismiss={showSwitcherSheet=false})
}

@Composable private fun rememberSnapshot(repo:CareRepository,petId:String,now:Long):DashboardSnapshot{
    val plans by remember(repo,petId){repo.plans(petId)}.collectAsStateWithLifecycle(initialValue=emptyList())
    val entries by remember(repo,petId){repo.entries(petId)}.collectAsStateWithLifecycle(initialValue=emptyList())
    return remember(petId,plans,entries,now){DashboardSnapshot.from(petId,plans,entries,now)}
}
@Composable
private fun DashboardHeader(now:Long,onOpenSettings:()->Unit,onOpenCalendar:()->Unit,calendarAvailable:Boolean) {
    val strings=LocalAppStrings.current
    val locale=LocalEffectiveLocale.current
    val hour=Calendar.getInstance().apply{timeInMillis=now}.get(Calendar.HOUR_OF_DAY)
    val greeting=when(hour){in 5..11->strings.greetingMorning;in 12..16->strings.greetingAfternoon;in 17..21->strings.greetingEvening;else->strings.greetingNight}
    val date=remember(now,locale){DateFormat.getDateInstance(DateFormat.FULL,locale).format(Date(now))}
    Box(Modifier.fillMaxWidth().background(Forest)){
        Image(painterResource(R.drawable.paw_dashboard_header),null,Modifier.matchParentSize(),
            alignment=Alignment.TopEnd,contentScale=ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(0f to Forest.copy(alpha=.55f),.52f to Color.Transparent,1f to Forest.copy(alpha=.10f))))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Transparent,.48f to Color.Transparent,1f to Forest)))
        Column(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=8.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Surface(shape=RoundedCornerShape(14.dp),color=HeaderMint,modifier=Modifier.size(46.dp)){
                    Box(contentAlignment=Alignment.Center){Image(painterResource(BrandConfig.logoRes),null,Modifier.size(32.dp))}
                }
                Column(Modifier.weight(1f)){
                    Text(BrandConfig.brandName,style=MaterialTheme.typography.headlineSmall.copy(fontWeight=FontWeight.Bold),color=HeaderWhite,maxLines=1)
                    Text(strings.tagline,style=MaterialTheme.typography.labelSmall,color=HeaderWhite.copy(alpha=.92f),maxLines=2,overflow=TextOverflow.Ellipsis)
                }
                if(calendarAvailable) HeaderAction(Icons.Outlined.NotificationsNone,strings.upcomingEventsTitle,"today_notifications_button",onOpenCalendar)
                HeaderAction(Icons.Outlined.Settings,strings.settingsTitle,"today_settings_button",onOpenSettings)
            }
            Spacer(Modifier.height(30.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Icon(if(hour in 5..16) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay,null,tint=HeaderMint,modifier=Modifier.size(30.dp))
                Column(Modifier.weight(1f)){
                    Text(greeting,style=MaterialTheme.typography.headlineMedium.copy(fontWeight=FontWeight.Bold),color=HeaderWhite,maxLines=2,overflow=TextOverflow.Ellipsis)
                    Text(date,style=MaterialTheme.typography.bodyMedium,color=HeaderWhite.copy(alpha=.94f))
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
@Composable private fun HeaderAction(icon:ImageVector,label:String,tag:String,onClick:()->Unit){
    Surface(color=Forest.copy(alpha=.74f),shape=RoundedCornerShape(14.dp),
        border=androidx.compose.foundation.BorderStroke(1.dp,HeaderMint.copy(alpha=.35f))){
        IconButton(onClick,modifier=Modifier.size(48.dp).testTag(tag)){Icon(icon,label,tint=HeaderWhite,modifier=Modifier.size(24.dp))}
    }
}

@Composable
private fun ActivePetHeroCard(pet:PetProfile,hasMultiplePets:Boolean,settings:AppSettings,snapshot:DashboardSnapshot?,
    onSwitchClick:()->Unit,onAddPetClick:()->Unit,onEdit:()->Unit,onCardClick:()->Unit,onOpenCare:(CareKind)->Unit) {
    val strings=LocalAppStrings.current
    val locale=LocalEffectiveLocale.current
    val d=DashboardText.forLocale(locale)
    val care=CareText.forLocale(locale)
    val age=remember(pet.birthDateEpochMillis,pet.estimatedAgeMonths){PetMetricsCalculator.calculateAge(pet.birthDateEpochMillis,pet.estimatedAgeMonths)}
    val stage=remember(pet.species,age){PetMetricsCalculator.resolveLifeStage(pet.species,age)}
    val weight=PetMetricsCalculator.formatWeight(snapshot?.latestWeightKg?:pet.weightKg,settings.weightUnit)
    ElevatedCard(Modifier.fillMaxWidth().testTag("active_pet_card"),shape=RoundedCornerShape(24.dp),
        colors=CardDefaults.elevatedCardColors(containerColor=MaterialTheme.colorScheme.surface),
        elevation=CardDefaults.elevatedCardElevation(defaultElevation=5.dp)){
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            val largeText=LocalDensity.current.fontScale>1.25f
            if(largeText) Text(pet.name,style=MaterialTheme.typography.titleLarge,modifier=Modifier.fillMaxWidth().testTag("active_pet_name"),
                maxLines=3,overflow=TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
                Box {
                    if(!pet.photoPath.isNullOrBlank()) PetAvatar(pet.species,pet.photoPath,pet.name,Modifier.clickable(onClick=onEdit),size=86.dp,cornerRadius=19.dp)
                    else Surface(onClick=onEdit,modifier=Modifier.size(86.dp),shape=RoundedCornerShape(19.dp),
                        color=MaterialTheme.colorScheme.primaryContainer){
                        Box(contentAlignment=Alignment.Center){Icon(Icons.Outlined.Pets,strings.editProfile,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(41.dp))}
                    }
                    Box(Modifier.align(Alignment.BottomEnd).size(48.dp).testTag("active_pet_photo_edit").clickable(onClick=onEdit),
                        contentAlignment=Alignment.BottomEnd){
                        Surface(shape=CircleShape,color=MaterialTheme.colorScheme.primary,modifier=Modifier.size(28.dp),
                            border=androidx.compose.foundation.BorderStroke(2.dp,MaterialTheme.colorScheme.surface)){
                            Box(contentAlignment=Alignment.Center){Icon(Icons.Outlined.PhotoCamera,strings.editProfile,tint=MaterialTheme.colorScheme.onPrimary,modifier=Modifier.size(16.dp))}
                        }
                    }
                }
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        if(!largeText) Text(pet.name,style=MaterialTheme.typography.headlineSmall.copy(fontWeight=FontWeight.Bold),
                            modifier=Modifier.weight(1f,fill=false).testTag("active_pet_name"),maxLines=2,overflow=TextOverflow.Ellipsis)
                        if(pet.sex!=PetSex.UNKNOWN) Icon(if(pet.sex==PetSex.MALE)Icons.Outlined.Male else Icons.Outlined.Female,null,
                            tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(18.dp))
                    }
                    Text(listOfNotNull(strings.speciesLabel(pet.species),age?.let{strings.formatAge(it)},weight).joinToString(" · "),
                        style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    if(stage!=LifeStage.UNKNOWN) Surface(color=MaterialTheme.colorScheme.primaryContainer,shape=RoundedCornerShape(50)){
                        Text(strings.lifeStageLabel(stage),Modifier.padding(horizontal=9.dp,vertical=3.dp),
                            style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    // Profile button opens details; photo editing and multiple pets are separate actions.
                    TextButton(onClick=onCardClick,contentPadding=PaddingValues(0.dp),modifier=Modifier.heightIn(min=48.dp)){
                        Text(strings.navProfile,style=MaterialTheme.typography.labelLarge)
                        Icon(Icons.Outlined.ChevronRight,null,Modifier.size(18.dp))
                    }
                }
                Column(horizontalAlignment=Alignment.CenterHorizontally){
                    if(hasMultiplePets) IconButton(onClick=onSwitchClick,modifier=Modifier.testTag("active_pet_switch_button")){Icon(Icons.Outlined.SwapHoriz,strings.switchPet)}
                    IconButton(onClick=onAddPetClick,modifier=Modifier.testTag("active_pet_add_button")){Icon(Icons.Outlined.Add,strings.addPet)}
                }
            }
            if(snapshot!=null){
                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                val metrics=listOf(
                    Triple(CareKind.VACCINE,Icons.Outlined.Vaccines,care.kind(CareKind.VACCINE)),
                    Triple(CareKind.MEDICATION,Icons.Outlined.Medication,care.kind(CareKind.MEDICATION)),
                    Triple(CareKind.VET,Icons.Outlined.MedicalServices,care.kind(CareKind.VET)),
                    Triple(CareKind.WEIGHT,Icons.Outlined.MonitorWeight,care.kind(CareKind.WEIGHT))).filter{it.first!=CareKind.WEIGHT||pet.species!=PetSpecies.FISH}
                BoxWithConstraints {
                    val compact=maxWidth<300.dp||LocalDensity.current.fontScale>1.25f
                    Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
                        metrics.chunked(if(compact)2 else 4).forEach{ group ->
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)){
                                group.forEach{(kind,icon,label)->
                                    val next=snapshot.next[kind]
                                    val value=if(kind==CareKind.WEIGHT)weight?:strings.notSet else next?.let{
                                        if(it.day==snapshot.day)d.dueToday else "${it.day-snapshot.day} ${d.day}"
                                    }?:d.noPlan
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(onClick={onOpenCare(kind)})
                                        .heightIn(min=58.dp).padding(vertical=3.dp),horizontalAlignment=Alignment.CenterHorizontally,
                                        verticalArrangement=Arrangement.Center){
                                        Icon(icon,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(21.dp))
                                        Text(label,style=MaterialTheme.typography.labelSmall,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
                                        Text(value,style=MaterialTheme.typography.labelSmall.copy(fontWeight=FontWeight.SemiBold),
                                            color=MaterialTheme.colorScheme.primary,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QuickAction(val label:String,val icon:ImageVector,val tag:String,val accent:Boolean=false,val action:()->Unit)

@Composable
private fun DashboardQuickGrid(pet:PetProfile,onOpenCare:(CareKind)->Unit,onOpenAllCare:()->Unit,onOpenDocuments:(()->Unit)?,modifier:Modifier=Modifier){
    val locale=LocalEffectiveLocale.current
    val d=DashboardText.forLocale(locale)
    val care=CareText.forLocale(locale)
    val actions=buildList {
        add(QuickAction(care.kind(CareKind.VACCINE),Icons.Outlined.Vaccines,"home_vaccine"){onOpenCare(CareKind.VACCINE)})
        add(QuickAction(care.kind(CareKind.MEDICATION),Icons.Outlined.Medication,"home_medication",true){onOpenCare(CareKind.MEDICATION)})
        add(QuickAction(d.appointment,Icons.Outlined.CalendarMonth,"home_vet"){onOpenCare(CareKind.VET)})
        add(QuickAction(d.nutrition,Icons.Outlined.Restaurant,"home_food",true){onOpenCare(CareKind.FOOD)})
        if(pet.species!=PetSpecies.FISH)add(QuickAction(care.kind(CareKind.WEIGHT),Icons.Outlined.MonitorWeight,"home_weight"){onOpenCare(CareKind.WEIGHT)})
        add(QuickAction(care.kind(CareKind.HEALTH),Icons.Outlined.FavoriteBorder,"home_health",true){onOpenCare(CareKind.HEALTH)})
        if(onOpenDocuments!=null)add(QuickAction(d.documents,Icons.Outlined.FolderOpen,"home_documents",action=onOpenDocuments))
        add(QuickAction(d.more,Icons.Outlined.Apps,"home_more",action=onOpenAllCare))
    }
    BoxWithConstraints(modifier.fillMaxWidth()){
        val columns=if(maxWidth<300.dp||LocalDensity.current.fontScale>1.25f)2 else 4
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            actions.chunked(columns).forEach{row->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    row.forEach{a->
                        val tint=if(a.accent)MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        ElevatedCard(onClick=a.action,modifier=Modifier.weight(1f).testTag(a.tag),
                            shape=RoundedCornerShape(18.dp),colors=CardDefaults.elevatedCardColors(containerColor=MaterialTheme.colorScheme.surface),
                            elevation=CardDefaults.elevatedCardElevation(defaultElevation=2.dp)){
                            Column(Modifier.fillMaxWidth().heightIn(min=78.dp).padding(horizontal=4.dp,vertical=8.dp),
                                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                                Icon(a.icon,null,tint=tint,modifier=Modifier.size(29.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(a.label,style=MaterialTheme.typography.labelMedium.copy(fontWeight=FontWeight.SemiBold),
                                    textAlign=TextAlign.Center,maxLines=3,overflow=TextOverflow.Ellipsis)
                            }
                        }
                    }
                    repeat(columns-row.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }
}

@Composable
private fun DailyCarePanel(snapshot:DashboardSnapshot,repo:CareRepository,onOpenAllCare:()->Unit,onOpenCalendar:()->Unit,modifier:Modifier=Modifier){
    val strings=LocalAppStrings.current
    val locale=LocalEffectiveLocale.current
    val care=CareText.forLocale(locale)
    val d=DashboardText.forLocale(locale)
    val scope=rememberCoroutineScope()
    var error by remember { mutableStateOf(false) }
    val done=snapshot.completed
    val total=snapshot.today.size
    Column(modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
            Icon(Icons.Outlined.EventNote,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(25.dp))
            Text(strings.dailyCareTitle,style=MaterialTheme.typography.titleLarge.copy(fontWeight=FontWeight.Bold),modifier=Modifier.weight(1f))
            TextButton(onClick=onOpenCalendar){Text(d.seeAll,style=MaterialTheme.typography.labelMedium);Icon(Icons.Outlined.ChevronRight,null,Modifier.size(18.dp))}
        }
        ElevatedCard(Modifier.fillMaxWidth().testTag("home_daily_care"),shape=RoundedCornerShape(22.dp),
            colors=CardDefaults.elevatedCardColors(containerColor=MaterialTheme.colorScheme.surface),
            elevation=CardDefaults.elevatedCardElevation(defaultElevation=2.dp)){
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Box(Modifier.size(72.dp),contentAlignment=Alignment.Center){
                        CircularProgressIndicator(progress={if(total==0)0f else done.toFloat()/total},modifier=Modifier.fillMaxSize(),
                            strokeWidth=8.dp,color=MaterialTheme.colorScheme.primary,trackColor=MaterialTheme.colorScheme.primaryContainer)
                        Column(horizontalAlignment=Alignment.CenterHorizontally){
                            Icon(Icons.Outlined.Pets,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(20.dp))
                            Text("$done/$total",style=MaterialTheme.typography.titleMedium.copy(fontWeight=FontWeight.Bold))
                        }
                    }
                    Column(Modifier.weight(1f)){
                        Text(d.tasks,style=MaterialTheme.typography.titleMedium)
                        Text(if(total==0)d.noTasks else d.completed(done,total),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        if(total==0) TextButton(onClick=onOpenAllCare,contentPadding=PaddingValues(0.dp)){Text(care["plans"])}
                    }
                }
                if(total>0){
                    HorizontalDivider(Modifier.padding(vertical=5.dp),color=MaterialTheme.colorScheme.outlineVariant)
                    snapshot.today.take(4).forEach{task->
                        val record=snapshot.statuses[task.key]
                        val doneTask=record?.status==CareStatus.DONE
                        val skipped=record?.status==CareStatus.SKIPPED
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                            // Only complete or undo real tasks; skipped tasks are visibly distinct.
                            Checkbox(checked=doneTask,enabled=!skipped,onCheckedChange={checked->
                                scope.launch {try{
                                    if(checked&&record==null)repo.complete(task,CareStatus.DONE)
                                    else if(!checked&&record!=null)repo.delete(record)
                                    error=false
                                }catch(e:CancellationException){throw e}catch(_:Exception){error=true}}
                            },modifier=Modifier.testTag("dashboard_task_${task.key}"))
                            Column(Modifier.weight(1f)){
                                Text(task.plan.title,style=MaterialTheme.typography.bodyMedium,maxLines=2,overflow=TextOverflow.Ellipsis)
                                if(skipped)Text(care["skip"],style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if(skipped) TextButton(onClick={scope.launch{try{record?.let{repo.delete(it)};error=false}catch(e:CancellationException){throw e}catch(_:Exception){error=true}}}){Text(care["undo"])}
                        }
                    }
                    if(total>4)TextButton(onClick=onOpenCalendar){Text(d.seeAll)}
                }
                if(error)Text(care["error"],color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun EmptyHomePetCard(onCreateFirstPet: () -> Unit) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(PawLifeTokens.RadiusCardLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = PawLifeTokens.CardElevationSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_home_pet_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PawLifeTokens.SpaceLG),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_pets_hero),
                contentDescription = strings.noPetHomeTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(PawLifeTokens.RadiusCard))
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
            Text(
                text = strings.noPetHomeTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceXS))
            Text(
                text = strings.noPetHomeBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(PawLifeTokens.SpaceMD))
            Button(
                onClick = onCreateFirstPet,
                shape = RoundedCornerShape(PawLifeTokens.RadiusButton),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PawLifeTokens.MinTouchTarget)
                    .testTag("empty_home_create_pet_button")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(PawLifeTokens.SpaceXS))
                Text(text = strings.createFirstPet)
            }
        }
    }
}

@Composable
private fun PhaseInfrastructureCard(
    sectionTitle: String,
    icon: ImageVector,
    emptyTitle: String,
    emptyBody: String,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(PawLifeTokens.SpaceXS)) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Card(
            shape = RoundedCornerShape(PawLifeTokens.RadiusCard),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(PawLifeTokens.SpaceMD),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(PawLifeTokens.SpaceMD))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = emptyTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = emptyBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
