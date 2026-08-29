package com.animusai.app

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animusai.app.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

private val Pink=Color(0xFFFF6FCF);private val Blue=Color(0xFF6C8CFF);private val Navy=Color(0xFF080C1C);private val Glass=Color.White.copy(.09f)

class MainActivity:ComponentActivity(){override fun onCreate(b:Bundle?){super.onCreate(b);setContent{AniMusAI()}}}

class MainVM(app:Application):AndroidViewModel(app){
    private val dao=AppDatabase.get(app).songs()
    val all=dao.all().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val favorites=dao.favorites().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val funk=dao.genre("Funk").stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val rap=dao.genre("Iranian Rap").stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val noCover=dao.cover(false).stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val cover=dao.cover(true).stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val duplicates=dao.duplicates().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val versions=dao.versions().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val longest=dao.longest().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val shortest=dao.shortest().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val newest=dao.newest().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    val oldest=dao.oldest().stateIn(viewModelScope,SharingStarted.WhileSubscribed(5000),emptyList())
    var status by mutableStateOf("آماده");var scanning by mutableStateOf(false)
    fun scan()=viewModelScope.launch{scanning=true;status="در حال اسکن...";val n=MusicScanner(getApplication(),dao).scan();status="$n آهنگ بررسی شد";scanning=false}
    fun fav(s:SongEntity)=viewModelScope.launch{dao.favorite(s.id,!s.favorite)}
}
@Composable fun AniMusAI(vm:MainVM=viewModel()){
    val c=LocalContext.current
    val perm=if(Build.VERSION.SDK_INT>=33)Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var ok by remember{mutableStateOf(ContextCompat.checkSelfPermission(c,perm)==PackageManager.PERMISSION_GRANTED)}
    val request= androidx.activity.compose.rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ok=it;if(it)vm.scan()}
    if(!ok) Permission{request.launch(perm)} else Main(vm)
}
@Composable fun Permission(go:()->Unit){Bg{Column(Modifier.fillMaxSize().padding(24.dp),Arrangement.Center,Alignment.CenterHorizontally){
    Text("AniMusAI",color=Color.White,style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.Bold);Text("Music • Anime • AI",color=Pink)
    Spacer(Modifier.height(22.dp));Text("برای اسکن موسیقی، دسترسی به فایل‌های صوتی لازم است.",color=Color.White.copy(.8f))
    Spacer(Modifier.height(16.dp));Button(go){Text("اجازه دسترسی")}
}}}
@Composable fun Main(vm:MainVM){
    var page by remember{mutableStateOf("home")}
    val list=when(page){
        "favorites"->vm.favorites;"funk"->vm.funk;"rap"->vm.rap;"nocover"->vm.noCover;"cover"->vm.cover
        "duplicates"->vm.duplicates;"versions"->vm.versions;"longest"->vm.longest;"shortest"->vm.shortest
        "newest"->vm.newest;"oldest"->vm.oldest;else->vm.all}.collectAsState()
    Scaffold(containerColor=Color.Transparent,bottomBar={NavigationBar(containerColor=Color(0xFF090C18).copy(.97f)){
        Nav("home","خانه",Icons.Default.Home,page){page=it};Nav("all","همه",Icons.Default.MusicNote,page){page=it}
        Nav("funk","Funk",Icons.Default.AutoAwesome,page){page=it};Nav("favorites","دلخواه",Icons.Default.Favorite,page){page=it}
    }}){pad->Bg{Column(Modifier.fillMaxSize().padding(pad).padding(14.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()){Column(Modifier.weight(1f)){
            Text("AniMusAI",color=Color.White,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
            Text(vm.status,color=Pink,style=MaterialTheme.typography.labelMedium)}
            if(vm.scanning)CircularProgressIndicator(Modifier.size(28.dp),color=Pink) else IconButton(vm::scan){Icon(Icons.Default.Refresh,null,tint=Color.White)}
        };Spacer(Modifier.height(10.dp))
        if(page=="home")Home(vm){page=it}else Songs(list,vm)
    }}}}
@Composable fun Home(vm:MainVM,go:(String)->Unit){
    val a by vm.all.collectAsState();val f by vm.funk.collectAsState();val d by vm.duplicates.collectAsState()
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        Card(colors=CardDefaults.cardColors(Glass),shape=RoundedCornerShape(24.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){
            Text("کتابخانه",color=Color.White,style=MaterialTheme.typography.titleLarge);Text("${a.size} آهنگ",color=Color.White.copy(.8f));Text("Funk: ${f.size} • تکراری احتمالی: ${d.size}",color=Pink)}}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Tile("همه","${a.size}",Icons.Default.MusicNote){go("all")};Tile("Funk","${f.size}",Icons.Default.AutoAwesome){go("funk")}}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Tile("تکراری","${d.size}",Icons.Default.ContentCopy){go("duplicates")};Tile("بدون کاور","",Icons.Default.ImageNotSupported){go("nocover")}}
        Card(colors=CardDefaults.cardColors(Glass),shape=RoundedCornerShape(24.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){
            Text("مرتب‌سازی و ابزارها",color=Color.White);Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){AssistChip({go("longest")},{Text("طولانی")});AssistChip({go("newest")},{Text("جدید")});AssistChip({go("versions")},{Text("نسخه‌ها")})}
        }}
        Card(colors=CardDefaults.cardColors(Glass),shape=RoundedCornerShape(24.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(14.dp)){
            Text("Funk Finder",color=Color.White);Text("هسته پیشنهاددهی آماده است؛ داده ترند واقعی نیاز به سرویس آنلاین/API دارد و در این نسخه داده جعلی تولید نمی‌شود.",color=Color.White.copy(.7f))
        }}
    }
}
@Composable fun Songs(songs:List<SongEntity>,vm:MainVM){
    var q by remember{mutableStateOf("")};val filtered=songs.filter{"${it.title} ${it.artist} ${it.album}".contains(q,true)}
    OutlinedTextField(q,{q=it},Modifier.fillMaxWidth(),singleLine=true,label={Text("جستجو")});Spacer(Modifier.height(8.dp))
    LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(filtered,key={it.id}){s->Card(colors=CardDefaults.cardColors(Glass),shape=RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(50.dp).background(Brush.linearGradient(listOf(Blue.copy(.6f),Pink.copy(.5f))),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Text("♫",color=Color.White)}
            Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(s.title,color=Color.White,maxLines=1);Text(s.artist,color=Color.White.copy(.65f),maxLines=1);Text("${time(s.duration)} • ${s.version} • ${s.genre}",color=Pink,style=MaterialTheme.typography.labelSmall)}
            IconButton({vm.fav(s)}){Icon(if(s.favorite)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(s.favorite)Pink else Color.White)}
        }}}}
}
@Composable fun Tile(t:String,v:String,icon:androidx.compose.ui.graphics.vector.ImageVector,go:()->Unit){Card(Modifier.weight(1f).clickable{go()},colors=CardDefaults.cardColors(Glass),shape=RoundedCornerShape(20.dp)){Column(Modifier.padding(14.dp)){Icon(icon,null,tint=Pink);Text(t,color=Color.White);Text(v,color=Blue)}}}
@Composable fun Nav(r:String,l:String,i:androidx.compose.ui.graphics.vector.ImageVector,s:String,go:(String)->Unit){NavigationBarItem(s==r,{go(r)},{Icon(i,null)},{Text(l)})}
@Composable fun Bg(content:@Composable BoxScope.()->Unit){Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF05060B),Navy,Color(0xFF180D1F),Color(0xFF070812)))),content=content)}
fun time(ms:Long):String{val s=ms/1000;return "%d:%02d".format(s/60,s%60)}
