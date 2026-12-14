package com.example.ui.screens.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.cloud.*
import com.example.core.i18n.*
import com.example.domain.model.PetProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun Context.activity():Activity?=when(this){is Activity->this;is ContextWrapper->baseContext.activity();else->null}

@OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
@Composable fun CloudScreen(pets:List<PetProfile>,backup:PetBackup,cloud:PawCloud,onBack:()->Unit,onRestored:(String)->Unit){
    val t=CloudText.forLocale(LocalEffectiveLocale.current)
    val strings=LocalAppStrings.current
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var selectedId by remember{mutableStateOf(pets.firstOrNull()?.id)}
    var password by remember{mutableStateOf("")}
    var replace by remember{mutableStateOf(false)}
    var email by remember{mutableStateOf("")};var accountPassword by remember{mutableStateOf("")}
    var session by remember{mutableStateOf<CloudSession?>(null)}
    var snapshots by remember{mutableStateOf<List<CloudPet>>(emptyList())}
    var selectedRemote by remember{mutableStateOf<CloudPet?>(null)}
    var members by remember{mutableStateOf<List<CloudMember>>(emptyList())}
    var memberId by remember{mutableStateOf("")}
    var role by remember{mutableStateOf("viewer")}
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var confirmDelete by remember{mutableStateOf(false)}
    var confirmRemove by remember{mutableStateOf(false)}
    val selected=selectedId?.let{id->pets.firstOrNull{it.id==id}}
    val validPass=password.length in 12..128
    fun run(success:String="done",block:suspend()->Unit){
        if(busy)return
        scope.launch{busy=true;status="";try{block();status=t.getValue(success)}catch(e:CancellationException){throw e}catch(_:Exception){status=t.getValue("error")}finally{busy=false}}
    }
    suspend fun export(id:String):ByteArray{
        val chars=password.toCharArray()
        return try{backup.export(id,chars)}finally{chars.fill('\u0000')}
    }
    suspend fun restore(bytes:ByteArray,expected:String?=null){
        val chars=password.toCharArray()
        try{val id=backup.restore(bytes,chars,replace,expected);onRestored(id);selectedId=id}finally{chars.fill('\u0000')}
    }
    val fileSave=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        if(uri!=null&&selected!=null)run{
            val bytes=export(selected.id)
            withContext(Dispatchers.IO){requireNotNull(context.contentResolver.openOutputStream(uri)).use{it.write(bytes)}}
        }
    }
    val fileLoad=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)run{
            val bytes=withContext(Dispatchers.IO){
                requireNotNull(context.contentResolver.openInputStream(uri)).use{input->
                    val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(16384)
                    while(true){val n=input.read(buffer);if(n<0)break;out.write(buffer,0,n);require(out.size()<=BackupCipher.MAX_ENVELOPE)}
                    out.toByteArray()
                }
            }
            restore(bytes)
        }
    }
    Scaffold(topBar={TopAppBar(title={Text(t.getValue("title"))},navigationIcon={TextButton(onClick=onBack){Text(strings.back)}})}){padding->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text(t.getValue("local"),style=MaterialTheme.typography.headlineSmall)
            Text(t.getValue("choose"),style=MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){pets.forEach{p->FilterChip(selectedId==p.id,{selectedId=p.id},{Text(p.name)})}}
            OutlinedTextField(password,{password=it.take(128)},label={Text(t.getValue("pass"))},visualTransformation=PasswordVisualTransformation(),singleLine=true,enabled=!busy,modifier=Modifier.fillMaxWidth())
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(replace,{replace=it},enabled=!busy);Text(t.getValue("replace"),modifier=Modifier.weight(1f))}
            Button(onClick={fileSave.launch("PawLife-backup.paw")},enabled=selected!=null&&validPass&&!busy,modifier=Modifier.fillMaxWidth()){Text(t.getValue("export"))}
            OutlinedButton(onClick={fileLoad.launch(arrayOf("application/octet-stream","*/*"))},enabled=validPass&&!busy,modifier=Modifier.fillMaxWidth()){Text(t.getValue("import"))}
            HorizontalDivider()
            Text(t.getValue("cloud"),style=MaterialTheme.typography.headlineSmall)
            if(!cloud.configured)Text(t.getValue("config"))
            else {
                val s=session
                if(s==null){
                    OutlinedTextField(email,{email=it},label={Text(t.getValue("email"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(accountPassword,{accountPassword=it},label={Text(t.getValue("password"))},visualTransformation=PasswordVisualTransformation(),singleLine=true,modifier=Modifier.fillMaxWidth())
                    Button(onClick={run{session=cloud.signIn(email.trim(),accountPassword);accountPassword="";snapshots=cloud.list(requireNotNull(session))}},enabled=!busy&&email.isNotBlank()&&accountPassword.isNotBlank()){Text(t.getValue("login"))}
                    OutlinedButton(onClick={run("confirm"){cloud.signUp(email.trim(),accountPassword);accountPassword=""}},enabled=!busy&&email.isNotBlank()&&accountPassword.length>=8){Text(t.getValue("signup"))}
                }else{
                    Text(t.getValue("userId"),style=MaterialTheme.typography.labelLarge)
                    SelectionContainer{Text(s.userId)}
                    TextButton(onClick={run{try{cloud.signOut(s)}finally{session=null;snapshots=emptyList();selectedRemote=null;members=emptyList();password=""}}},enabled=!busy){Text(t.getValue("signout"))}
                    Text(t.getValue("shareWarning"),style=MaterialTheme.typography.bodySmall)
                    ProPanel(cloud,s,t,busy)
                    OutlinedButton(onClick={run{snapshots=cloud.list(s);selectedRemote=null;members=emptyList()}},enabled=!busy){Text(t.getValue("refresh"))}
                    Text(t.getValue("shared"),style=MaterialTheme.typography.titleLarge)
                    snapshots.forEach{p->
                        val name=pets.firstOrNull{it.id==p.petId}?.name?:p.petId
                        FilterChip(selectedRemote==p,{run{selectedRemote=p;members=cloud.members(s,p)}},{Text("$name · v${p.revision}")})
                    }
                    val remote=selectedRemote
                    Button(enabled=!busy&&validPass&&selected!=null&&(remote==null||remote.petId==selected.id),onClick={run{
                        val id=requireNotNull(selected).id
                        val uploaded=cloud.put(s,remote,id,export(id))
                        snapshots=cloud.list(s);selectedRemote=uploaded
                    }},modifier=Modifier.fillMaxWidth()){Text(t.getValue("publish"))}
                    if(remote!=null){
                        OutlinedButton(onClick={run{restore(cloud.get(s,remote),remote.petId)}},enabled=!busy&&validPass){Text(t.getValue("download"))}
                        if(remote.ownerId==s.userId){
                            OutlinedTextField(memberId,{memberId=it},label={Text(t.getValue("member"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                FilterChip(role=="viewer",{role="viewer"},{Text(t.getValue("viewer"))})
                                FilterChip(role=="editor",{role="editor"},{Text(t.getValue("editor"))})
                            }
                            Button(onClick={run{cloud.grant(s,remote,memberId.trim(),role);members=cloud.members(s,remote);memberId=""}},enabled=!busy&&memberId.isNotBlank()){Text(t.getValue("grant"))}
                            members.forEach{m->Column{SelectionContainer{Text(m.id)};Text(t.getValue(m.role));TextButton(onClick={run{cloud.revoke(s,remote,m.id);members=cloud.members(s,remote)}},enabled=!busy){Text(t.getValue("revoke"))}}}
                            TextButton(onClick={confirmRemove=true},enabled=!busy){Text(t.getValue("remove"),color=MaterialTheme.colorScheme.error)}
                        }
                    }
                    TextButton(onClick={confirmDelete=true},enabled=!busy){Text(t.getValue("deleteAccount"),color=MaterialTheme.colorScheme.error)}
                }
            }
            if(busy)LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
            if(status.isNotBlank())Text(status,style=MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(24.dp))
        }
    }
    if(confirmDelete)AlertDialog(onDismissRequest={confirmDelete=false},title={Text(t.getValue("deleteAccount"))},text={Text(t.getValue("deleteWarning"))},confirmButton={TextButton(onClick={confirmDelete=false;val s=session;if(s!=null)run{cloud.deleteAccount(s);session=null;snapshots=emptyList();selectedRemote=null;members=emptyList();password=""}}){Text(strings.delete)}},dismissButton={TextButton(onClick={confirmDelete=false}){Text(strings.cancel)}})
    if(confirmRemove)AlertDialog(onDismissRequest={confirmRemove=false},title={Text(t.getValue("remove"))},confirmButton={TextButton(onClick={confirmRemove=false;val s=session;val r=selectedRemote;if(s!=null&&r!=null)run{cloud.remove(s,r);snapshots=cloud.list(s);selectedRemote=null;members=emptyList()}}){Text(strings.delete)}},dismissButton={TextButton(onClick={confirmRemove=false}){Text(strings.cancel)}})
}
@Composable private fun ProPanel(cloud:PawCloud,session:CloudSession,t:Map<String,String>,busy:Boolean){
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val billing=remember(cloud,session){PawBilling(context,cloud,scope,session)}
    DisposableEffect(billing){billing.connect();onDispose{billing.close()}}
    val state by billing.ui.collectAsStateWithLifecycle()
    Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(t.getValue("pro"),style=MaterialTheme.typography.titleLarge)
            state.price?.let{Text(it,style=MaterialTheme.typography.headlineSmall)}
            if(state.message.isNotBlank())Text(t[state.message]?:t.getValue("unavailable"))
            Button(onClick={context.activity()?.let{billing.launch(it)}},enabled=!busy&&state.ready&&!state.active&&context.activity()!=null){Text(t.getValue("buy"))}
            OutlinedButton(onClick={billing.restore()},enabled=!busy){Text(t.getValue("restore"))}
        }
    }
}
