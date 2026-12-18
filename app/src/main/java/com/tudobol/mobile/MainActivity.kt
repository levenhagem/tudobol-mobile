package com.tudobol.mobile
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.ContentValues
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import android.widget.*
import android.view.View
import android.media.*
import java.io.File
import java.net.URL
import java.net.HttpURLConnection

class MainActivity: Activity() {
 private var project = "Tudobol"
 private var bundledEditor = false
 private var editorFileCallback: android.webkit.ValueCallback<Array<Uri>>? = null
 private lateinit var input: EditText
 private lateinit var status: TextView
 private lateinit var preview: VideoView
 private var media: Uri? = null
 private var mediaHeaders: Map<String,String> = emptyMap()
 private val lime = Color.rgb(198,255,0)
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun rounded(color:Int,r:Int,stroke:Int=0)=android.graphics.drawable.GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat();if(stroke!=0)setStroke(dp(1),stroke)}
 override fun onCreate(b: Bundle?) { super.onCreate(b)
 val bg=Color.rgb(17,20,17);val panel=Color.rgb(25,30,25);val field=Color.rgb(35,41,35);val border=Color.rgb(53,61,53);val muted=Color.rgb(174,183,172)
 window.statusBarColor=bg;window.navigationBarColor=bg
 val scroll=ScrollView(this).apply{setBackgroundColor(bg);isFillViewport=true}
 val root=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(28),dp(18),dp(24))}
 scroll.addView(root)
 fun label(s:String,size:Float,color:Int=Color.WHITE,bold:Boolean=false)=TextView(this).apply{text=s;textSize=size;setTextColor(color);typeface=android.graphics.Typeface.create("sans-serif",if(bold)1 else 0)}
 fun add(parent:LinearLayout,v:View,margin:Int=8,height:Int=-2){parent.addView(v,LinearLayout.LayoutParams(-1,if(height<0)height else dp(height)).apply{topMargin=dp(margin)})}
 fun card():LinearLayout=LinearLayout(this).apply{orientation=1;background=rounded(panel,26,border);setPadding(dp(16),dp(16),dp(16),dp(16))}
 fun button(parent:LinearLayout,s:String,primary:Boolean=false,action:()->Unit){add(parent,Button(this).apply{text=s;isAllCaps=false;textSize=15f;typeface=android.graphics.Typeface.DEFAULT_BOLD;setTextColor(if(primary)Color.BLACK else Color.WHITE);background=rounded(if(primary)lime else field,14,if(primary)0 else border);setPadding(dp(12),0,dp(12),0);setOnClickListener{action()}},10,50)}
 val brand=label("TUDIO",30f,lime,true);add(root,brand,0)
 val tabs=LinearLayout(this).apply{orientation=0};add(root,tabs,12)
 val tabButtons=mutableListOf<Button>()
 for(name in listOf("Tudobol","TudoPOP","Desastudio")){val b=Button(this).apply{text=name;isAllCaps=false;textSize=12f};tabs.addView(b,LinearLayout.LayoutParams(0,dp(48),1f));tabButtons.add(b)}
 add(root,label("MOBILE  /  "+packageManager.getPackageInfo(packageName,0).versionName,12f,muted,true),2)
 add(root,label("Central de extração",28f,Color.WHITE,true),24)
 add(root,label("Importe, visualize e salve seus vídeos.",15f,muted),4)
 val source=card();add(root,source,20)
 add(source,label("Importar publicação",19f,Color.WHITE,true),0)
 add(source,label("TikTok, Instagram, X ou link direto de vídeo",13f,muted),4)
 input=EditText(this).apply{hint="Cole o link aqui";setHintTextColor(muted);setTextColor(Color.WHITE);textSize=15f;setSingleLine(false);background=rounded(field,14,border);setPadding(dp(14),dp(12),dp(14),dp(12))}
 add(source,input,14)
 button(source,"Colar link"){val clip=getSystemService(android.content.ClipboardManager::class.java).primaryClip;input.setText(clip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty())}
 button(source,"Enviar tweet ao Studio",true){sendTweet()}
 button(source,"Extrair vídeo"){extract()}
 button(source,"Extração assistida"){assisted()}
 status=label("Compartilhe uma publicação para começar.",14f,muted);add(source,status,12)
 val output=card();add(root,output,14)
 add(output,label("Prévia do vídeo",19f,Color.WHITE,true),0)
 val frame=android.widget.FrameLayout(this).apply{background=rounded(Color.BLACK,18);clipToOutline=true}
 preview=VideoView(this);frame.addView(preview,android.widget.FrameLayout.LayoutParams(-1,-1,android.view.Gravity.CENTER));add(output,frame,12,240)
 val destinations=Spinner(this)
 destinations.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("Cortalizando · Novelas","Memes"))
 destination=destinations
 add(output,destinations,12,48)
 val editorPrefs=getSharedPreferences("tudio_editor",MODE_PRIVATE)
 bundledEditor=editorPrefs.getBoolean("bundled_v2",false)
 val localSwitch=CheckBox(this).apply{
  text="Editor integrado (experimental)"
  setTextColor(Color.WHITE)
  isChecked=bundledEditor
  setOnCheckedChangeListener{_,checked->bundledEditor=checked;editorPrefs.edit().putBoolean("bundled_v2",checked).apply()}
 }
 add(output,localSwitch,8)
 add(output,label("O editor web é o padrão.",12f,muted),2)
 button(output,"Enviar ao editor",true){openEditor()}
 button(source,"Escolher vídeo da galeria"){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="video/*"},734)}
 button(output,"Baixar na galeria"){save()}
 button(output,"Compartilhar vídeo"){
  val source=media
  if(source==null) status.text="Nenhum vídeo disponível."
  else if(source.scheme=="content") shareMedia(source,"video/mp4")
  else save(share=true)
 }
 val reddit=card();add(root,reddit,14)
 add(reddit,label("Desastudio • Reddit",19f,Color.WHITE,true),0)
 val redditUrl=EditText(this).apply{hint="Link da publicação";setTextColor(Color.WHITE)};add(reddit,redditUrl)
 val title=EditText(this).apply{hint="Título do relato";setTextColor(Color.WHITE)};add(reddit,title)
 val story=EditText(this).apply{hint="Cole o relato completo";setTextColor(Color.WHITE);minLines=5};add(reddit,story)
 button(reddit,"Abrir publicação no Reddit"){val u=Uri.parse(redditUrl.text.toString());if(u.scheme=="https"&&(u.host=="reddit.com"||u.host.orEmpty().endsWith(".reddit.com")||u.host=="redd.it"))startActivity(Intent(Intent.ACTION_VIEW,u))else Toast.makeText(this,"Link do Reddit inválido",Toast.LENGTH_SHORT).show()}
 button(reddit,"Copiar relato para o Studio",true){val value=title.text.toString()+"\n\n"+story.text.toString();getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Desastudio",value));Toast.makeText(this,"Relato copiado",Toast.LENGTH_SHORT).show()}
 reddit.visibility=View.GONE
 tabButtons.forEachIndexed{i,b->b.setOnClickListener{project=listOf("Tudobol","TudoPOP","Desastudio")[i];val isReddit=i==2;source.visibility=if(isReddit)View.GONE else View.VISIBLE;output.visibility=if(isReddit)View.GONE else View.VISIBLE;reddit.visibility=if(isReddit)View.VISIBLE else View.GONE;brand.setTextColor(if(i==1)Color.rgb(168,85,247) else if(isReddit)Color.WHITE else lime);tabButtons.forEachIndexed{j,t->t.alpha=if(i==j)1f else .55f};if(!isReddit){preview.stopPlayback();media=null;mediaHeaders=emptyMap();input.setText("");status.text="Compartilhe uma publicação para começar."}}}
 tabButtons.forEachIndexed{i,b->b.alpha=if(i==0)1f else .55f}
 val updater=Updater(this)
 val settings=card();add(root,settings,14);add(settings,label("Aplicativo",19f,Color.WHITE,true),0)
 button(settings,"Verificar atualizações"){updater.check(true)}
 setContentView(scroll);receive(intent);updater.check()
 }
 override fun onNewIntent(i:Intent){super.onNewIntent(i);setIntent(i);receive(i)}
 private fun receive(i:Intent){if(i.action!=Intent.ACTION_SEND)return;val u=i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM);if(u!=null&&i.type?.startsWith("video/")==true){if(u.scheme=="content"){input.setText("");mediaHeaders=emptyMap();show(u)};return};val shared=i.getStringExtra(Intent.EXTRA_TEXT).orEmpty();val reddit=Regex("https://[^\\s]+").findAll(shared).map{it.value}.firstOrNull{val h=Uri.parse(it).host.orEmpty().lowercase();h=="reddit.com"||h.endsWith(".reddit.com")||h=="redd.it"};if(reddit!=null){readReddit(reddit);return};input.setText(shared);if(tweetLink()!=null)sendTweet() else extract()}
 private fun readReddit(link:String){
 val web=android.webkit.WebView(this)
 val dialog=android.app.Dialog(this)
 val layout=LinearLayout(this).apply{orientation=1}
 val note=TextView(this).apply{text="Lendo título e relato do Reddit…";setPadding(dp(12),dp(12),dp(12),dp(12))}
 layout.addView(note);layout.addView(web,LinearLayout.LayoutParams(-1,0,1f))
 val retry=Button(this).apply{text="Ler texto novamente"};layout.addView(retry)
 dialog.setContentView(layout)
 web.settings.javaScriptEnabled=true;web.settings.domStorageEnabled=true;web.settings.allowFileAccess=false;web.settings.allowContentAccess=false
 var done=false
 val handler=android.os.Handler(android.os.Looper.getMainLooper())
 fun read(attempt:Int){
 if(done||!dialog.isShowing)return
 val host=Uri.parse(web.url.orEmpty()).host.orEmpty()
 if(host!="reddit.com"&&!host.endsWith(".reddit.com"))return
 web.evaluateJavascript("""(function(){const p=document.querySelector('shreddit-post');const t=p?.getAttribute('post-title')||p?.querySelector('h1')?.innerText||document.querySelector('h1')?.innerText;const b=p?.querySelector('[slot="text-body"]')||p?.querySelector('[id$="-post-rtjson-content"]');return JSON.stringify({title:t||'',text:b?.innerText||''})})()"""){raw->
 if(!done&&dialog.isShowing){
 val obj=runCatching{org.json.JSONObject(org.json.JSONTokener(raw).nextValue() as String)}.getOrNull()
 val title=obj?.optString("title").orEmpty().trim();val body=obj?.optString("text").orEmpty().trim()
 if(title.isNotBlank()&&body.isNotBlank()){done=true;val fragment="title="+Uri.encode(title)+"&text="+Uri.encode(body);val target=Uri.parse("https://desastudio.vercel.app/#"+fragment);dialog.dismiss();startActivity(Intent(Intent.ACTION_VIEW,target).apply{putExtra(android.provider.Browser.EXTRA_APPLICATION_ID,packageName+".desastudio");putExtra(android.provider.Browser.EXTRA_CREATE_NEW_TAB,false)})}
 else if(attempt<12)handler.postDelayed({read(attempt+1)},1000) else note.text="Texto não encontrado. Se a página exigir login, entre e toque em Ler texto novamente."
 }}
 }
 retry.setOnClickListener{read(0)}
 web.webViewClient=object:android.webkit.WebViewClient(){
 override fun shouldOverrideUrlLoading(view:android.webkit.WebView?,request:android.webkit.WebResourceRequest?):Boolean{val u=request?.url?:return true;val h=u.host.orEmpty();return u.scheme!="https"||(h!="reddit.com"&&!h.endsWith(".reddit.com")&&h!="redd.it")}
 override fun onPageFinished(view:android.webkit.WebView?,url:String?){read(0)}
 }
 dialog.setOnDismissListener{done=true;handler.removeCallbacksAndMessages(null);web.stopLoading();web.destroy()}
 dialog.show();dialog.window?.setLayout(-1,-1);web.loadUrl(Uri.parse(link).buildUpon().clearQuery().fragment(null).build().toString())
 }
 private fun tweetLink():String? {val raw=Regex("https://[^\\s]+").find(input.text.toString())?.value?:return null;val u=Uri.parse(raw);if(u.host?.lowercase() !in listOf("x.com","www.x.com","twitter.com","www.twitter.com","mobile.twitter.com"))return null;val id=Regex("/status/(\\d+)").find(u.path.orEmpty())?.groupValues?.get(1)?:return null;return "https://x.com/i/status/"+id}
 private fun sendTweet(){val link=tweetLink()?:run{status.text="Compartilhe um tweet válido do X.";return};val target=Uri.parse(if(project=="TudoPOP")"https://tudopop.vercel.app/" else "https://tudobol.vercel.app/memes/").buildUpon().appendQueryParameter("tweet",link).build();startActivity(Intent(Intent.ACTION_VIEW,target));status.text="Tweet encaminhado ao editor "+project+"."}
 private fun show(u:Uri){media=u;preview.setVideoURI(u,mediaHeaders);preview.setOnErrorListener{_,what,extra->status.text="Falha na reprodução (código "+what+"/"+extra+"). O endereço pode estar expirado ou conter apenas uma faixa.";true};preview.setMediaController(MediaController(this).apply{setAnchorView(preview)});preview.start();status.text="Vídeo recebido. Confira a prévia."}
 private fun extract(){val link=Regex("https://[^\\s]+").find(input.text.toString())?.value ?: run{status.text="Link HTTPS não encontrado.";return};chooseDestination(link)
 val h=Uri.parse(link).host.orEmpty().lowercase()
 if(h=="tiktok.com"||h.endsWith(".tiktok.com")){assisted();return}
 status.text="Consultando publicação…";mediaHeaders=emptyMap();media=null;preview.stopPlayback()
 Thread{try{val c=URL(link).openConnection() as HttpURLConnection;c.connectTimeout=15000;c.readTimeout=15000;c.setRequestProperty("User-Agent","Mozilla/5.0");val type=c.contentType.orEmpty();val code=c.responseCode;if(code !in 200..299)error("HTTP "+code)
 val found=if(type.startsWith("video/"))c.url.toString() else {val html=c.inputStream.bufferedReader().use{it.readText()};findVideo(html) ?: error(if(html.contains("login",true)) "Instagram não disponibilizou o vídeo nesta resposta. Tente compartilhar o arquivo de vídeo diretamente." else "Nenhum endereço de vídeo público encontrado (HTTP "+code+").")};c.disconnect();require(found.startsWith("https://"));runOnUiThread{mediaHeaders=mapOf("Referer" to link,"User-Agent" to "Mozilla/5.0");prepareMedia(found)}
 }catch(e:Exception){runOnUiThread{status.text="Extração direta falhou: "+e.message;android.app.AlertDialog.Builder(this).setTitle("Extração assistida").setMessage("Abrir a publicação no navegador interno?").setPositiveButton("Abrir"){_,_->assisted()}.setNegativeButton("Cancelar",null).show()}}}.start()}
 private fun assisted(){
 val link=Regex("https://[^\\s]+").find(input.text.toString())?.value ?: return
 val uri=Uri.parse(link);val host=uri.host.orEmpty().lowercase()
 chooseDestination(link)
 if(host!="tiktok.com"&&!host.endsWith(".tiktok.com")&&host!="instagram.com"&&!host.endsWith(".instagram.com")&&host!="x.com"&&host!="twitter.com"&&host!="www.x.com"&&host!="www.twitter.com"){status.text="Modo assistido disponível para TikTok, Instagram e X.";return}
 val web=android.webkit.WebView(this)
 val layout=LinearLayout(this).apply{orientation=1;setBackgroundColor(Color.rgb(17,20,17))}
 val note=TextView(this).apply{text="Abra a publicação e toque em Detectar vídeo e áudio. Pode deixar no mudo.";setTextColor(Color.WHITE);setPadding(dp(12),dp(12),dp(12),dp(12))}
 layout.addView(note)
 layout.addView(web,LinearLayout.LayoutParams(-1,0,1f))
 val use=Button(this).apply{text="Detectar vídeo e áudio"}
 layout.addView(use)
 val dialog=android.app.Dialog(this);dialog.setContentView(layout);dialog.window?.setLayout(-1,-1)
 val sources=linkedMapOf<String,Map<String,String>>()
 val working=java.util.concurrent.atomic.AtomicBoolean(false)
 val alive=java.util.concurrent.atomic.AtomicBoolean(true)
 var candidate:String?=null
 val mp4Count=java.util.concurrent.atomic.AtomicInteger()
 val partialCount=java.util.concurrent.atomic.AtomicInteger()
 val manifestCount=java.util.concurrent.atomic.AtomicInteger()
 val requestCount=java.util.concurrent.atomic.AtomicInteger()
 val ranges=java.util.concurrent.ConcurrentHashMap<String,java.util.concurrent.ConcurrentSkipListSet<String>>()
 fun rangeReport():String=ranges.entries.sortedBy{it.key}.mapIndexed{i,e->"Faixa "+(i+1)+": "+e.value.take(40).joinToString(",")}.joinToString(" | ")

 fun offer(url:String,headers:Map<String,String> = emptyMap()){runOnUiThread{if(dialog.isShowing && trustedMedia(Uri.parse(url))){
 if(sources.size<32 && url !in sources)sources[url]=headers.filterKeys{it.lowercase() in listOf("referer","user-agent","origin","accept")}
 if(working.get())return@runOnUiThread
 if(candidate==null)candidate=url;note.text="Mídia encontrada. Toque em Detectar vídeo e áudio, mesmo no mudo.";use.isEnabled=true}}}
 web.settings.userAgentString="Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
 web.settings.useWideViewPort=true;web.settings.loadWithOverviewMode=true;web.settings.mediaPlaybackRequiresUserGesture=false
 web.settings.javaScriptEnabled=true;web.settings.domStorageEnabled=true;web.settings.allowFileAccess=false;web.settings.allowContentAccess=false
 android.webkit.CookieManager.getInstance().setAcceptCookie(true)
 web.webViewClient=object:android.webkit.WebViewClient(){
 override fun shouldOverrideUrlLoading(view:android.webkit.WebView?,request:android.webkit.WebResourceRequest?):Boolean{
 val target=request?.url?:return false
 if(target.scheme=="http"||target.scheme=="https")return false
 if(target.scheme=="intent"||target.scheme=="instagram"){
 note.text="Use Detectar vídeo e áudio nesta página. Não é necessário ativar o som."
 return true
 }
 return true
 }

 override fun shouldInterceptRequest(view:android.webkit.WebView?,request:android.webkit.WebResourceRequest?):android.webkit.WebResourceResponse?{
 val u=request?.url
 if(u!=null){requestCount.incrementAndGet();val p=u.path.orEmpty().lowercase();if(p.endsWith(".mp4")){mp4Count.incrementAndGet();val start=u.getQueryParameter("bytestart");val end=u.getQueryParameter("byteend");if(start?.toLongOrNull()!=null&&end?.toLongOrNull()!=null){val key=u.host.orEmpty()+u.path.orEmpty();if(ranges.size<32||ranges.containsKey(key)){val set=ranges.computeIfAbsent(key){java.util.concurrent.ConcurrentSkipListSet<String>()};if(set.size<100)set.add(start+"-"+end)}};if(u.queryParameterNames.any{it.lowercase() in setOf("bytestart","byteend","range")})partialCount.incrementAndGet()};if(p.endsWith(".mpd")||p.endsWith(".m3u8")||p.endsWith(".m4s"))manifestCount.incrementAndGet()}
 if(u!=null && u.scheme=="https" && request.method=="GET"){
 val h=u.host.orEmpty().lowercase()
 val path=u.path.orEmpty()
 val ig=h.endsWith(".cdninstagram.com")||h.endsWith(".fbcdn.net")
 if(trustedMedia(u) && (u.getQueryParameter("mime_type")?.startsWith("audio")==true||path.endsWith(".mp4",true)||path.endsWith(".m4a",true)||path.endsWith(".aac",true)||!ig&&(path.contains("/video/tos")||path.contains("/aweme/v1/play")||u.getQueryParameter("mime_type")?.startsWith("video")==true))){
 val parts=u.encodedQuery?.split("&")?.filterNot{it.substringBefore("=").lowercase() in setOf("bytestart","byteend","range")}
 offer(if(ig)u.buildUpon().encodedQuery(parts?.joinToString("&")?.ifEmpty{null}).build().toString() else u.toString(),request.requestHeaders)
 }
 }
 return null
 }
 }
 val report42=java.util.concurrent.CopyOnWriteArrayList<String>()
 val diagnostics=Button(this).apply{text="Copiar diagnóstico";setOnClickListener{web.evaluateJavascript("""JSON.stringify({videos:document.querySelectorAll("video").length,blob:Array.from(document.querySelectorAll("video")).filter(v=>(v.currentSrc||v.src||"").startsWith("blob:")).length,https:Array.from(document.querySelectorAll("video")).filter(v=>(v.currentSrc||v.src||"").startsWith("https:")).length,login:!!document.querySelector("input[type=password]"),ready:document.readyState})"""){raw->val report="Tudio "+packageManager.getPackageInfo(packageName,0).versionName+" | "+report42.joinToString(" | ")+" | requisições="+requestCount.get()+", MP4="+mp4Count.get()+", endereços de mídia="+sources.size+", parciais="+partialCount.get()+", streaming="+manifestCount.get()+", candidato="+(candidate!=null)+", página="+raw+", intervalos="+rangeReport();val clipboard=getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager;clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Diagnóstico Tudobol",report));note.text=report}}};layout.addView(diagnostics)
 val reload=Button(this).apply{text="Recarregar publicação";setOnClickListener{if(!working.get()){sources.clear();candidate=null;web.reload()}}};layout.addView(reload)
 use.setOnClickListener{
  if(!working.compareAndSet(false,true))return@setOnClickListener
  use.isEnabled=false
  note.text="Conferindo o vídeo e o áudio. Mantenha esta tela aberta…"
  web.evaluateJavascript("""(()=>{
    const v=Array.from(document.querySelectorAll('video')).find(v=>{
     const r=v.getBoundingClientRect();return r.bottom>0&&r.top<innerHeight&&r.width>0&&r.height>0
    });
    if(v?.paused){v.muted=true;v.playsInline=true;v.play().catch(()=>{})}
  })()""",null)
  web.postDelayed({
   if(!alive.get())return@postDelayed
   web.evaluateJavascript("""(()=>{
 const list=Array.from(document.querySelectorAll("video")).filter(v=>{
  const r=v.getBoundingClientRect();return r.bottom>0&&r.top<innerHeight&&r.width>0&&r.height>0
 });
 const v=list.find(v=>!v.paused)||list[0];
 const urls=new Set();
 const add=u=>{if(typeof u==="string"&&u.startsWith("https://")&&u.length<12000&&urls.size<24)urls.add(u)};
 const audio=[],video=[];
 const source=v?.currentSrc||v?.src;
 add(source);
 v?.querySelectorAll("source").forEach(s=>add(s.src));
 const root=v?.closest("article")||document;
 root.querySelectorAll("audio,audio source").forEach(a=>add(a.currentSrc||a.src));
 for(const m of document.querySelectorAll('meta[property="og:video"],meta[property="og:video:secure_url"],meta[property="og:audio"]'))add(m.content);
 const path=location.pathname.split("/");
 try{
  const data=JSON.parse(document.getElementById("__UNIVERSAL_DATA_FOR_REHYDRATION__").textContent);
  const item=data.__DEFAULT_SCOPE__["webapp.video-detail"].itemInfo.itemStruct;
  if(path.includes(String(item.id))){
   const links=p=>typeof p==="string"?add(p):(p?.UrlList||p?.urlList||[]).forEach(add);
   links(item.video.playAddr);
   links(item.video.downloadAddr);
   for(const b of item.video.bitrateInfo||[])links(b.PlayAddr)
  }
 }catch{}
 const code=["reel","reels","p","tv"].includes(path[1])&&path[2];
 if(code&&location.hostname.endsWith("instagram.com")){
  let remaining=18000;
  const inspect=(node,depth)=>{
   if(!node||typeof node!=="object"||depth>26||--remaining<0)return;
   if(node.code===code||node.shortcode===code){
    add(node.video_url);
    const xml=node.video_dash_manifest||node.dash_info?.video_dash_manifest;
    if(typeof xml==="string"){
     const doc=new DOMParser().parseFromString(xml,"application/xml");
     for(const rep of doc.getElementsByTagNameNS("*","Representation")){
      const type=rep.getAttribute("mimeType")||rep.parentElement.getAttribute("mimeType")||rep.parentElement.getAttribute("contentType")||"";
      const url=rep.getElementsByTagNameNS("*","BaseURL")[0]?.textContent?.trim();
      if(url)(type.startsWith("audio")?audio:video).push([Number(rep.getAttribute("bandwidth")),url])
     }
    }
    audio.sort((a,b)=>b[0]-a[0]).slice(0,2).forEach(a=>add(a[1]));
    video.sort((a,b)=>b[0]-a[0]).slice(0,3).forEach(a=>add(a[1]));
    for(const x of node.video_versions||[])add(x.url);
    return
   }
   for(const val of Object.values(node))if(remaining>0)inspect(val,depth+1)
  };
  for(const s of document.querySelectorAll('script[type="application/json"]')){
   const t=s.textContent;
   if(t.includes(code)&&t.length<9000000)try{inspect(JSON.parse(t),0)}catch{}
  }
 }
 const login=!!document.querySelector('input[type=password],form[action*="login"]');
 if(v)performance.getEntriesByType("resource").slice(-160).reverse().forEach(e=>{
   if(/[.](mp4|m4a)([?]|$)|mime_type=(audio|video)|[/]video[/]tos|[/]aweme[/]v1[/]play/i.test(e.name))add(e.name)
 });
 let parts=0;
 try{parts=window.tudioParts?.(v)||0}catch{}
 const local=!v?.mediaKeys&&source?.startsWith("blob:"+location.origin+"/");
 const mode=local?(window.tudioMode?.(source)||"local"):"rede";
 return {urls:[...urls],duration:v?.duration||0,login,visible:!!v,parts,mode,
  localUrl:local&&mode==="local"&&!parts?source:"",
  buffered:v?.buffered.length?v.buffered.end(v.buffered.length-1):0};
})()
"""){raw->
   if(!alive.get())return@evaluateJavascript
   val player=runCatching{org.json.JSONObject(raw)}.getOrNull()
   val duration=((player?.optDouble("duration",0.0)?:0.0)*1000000).toLong()
   val urls=player?.optJSONArray("urls")?:org.json.JSONArray()
   val found=(0 until urls.length()).map{urls.optString(it)}
   val login=player?.optBoolean("login")==true
   val visible=player?.optBoolean("visible")==true
   val observed=if(login && !visible)emptyList() else listOfNotNull(candidate)+sources.keys.toList().asReversed()
   val count=(player?.optInt("parts",0)?:0).coerceIn(0,4)
   val mode=player?.optString("mode").orEmpty()
   val buffered=player?.optDouble("buffered",0.0)?:0.0
   val localBlob=player?.optString("localUrl").orEmpty()
   val origin=Uri.parse(web.url.orEmpty())
   val pieces=(0 until count).map{"buffer:"+it}+listOfNotNull(localBlob.takeIf{
    it.startsWith("blob:https://"+origin.host+"/") && it.length<512
   })
   val choices=pieces+(found+observed).mapNotNull{url->
    val u=Uri.parse(url)
    if(!trustedMedia(u))return@mapNotNull null
    val h=u.host.orEmpty()
    if(h.endsWith(".cdninstagram.com")||h.endsWith(".fbcdn.net")){
     val query=u.encodedQuery?.split("&")?.filterNot{it.substringBefore("=").lowercase() in setOf("bytestart","byteend","range")}?.joinToString("&")
     u.buildUpon().encodedQuery(query?.ifEmpty{null}).build().toString()
    }else url
   }.distinct().sortedByDescending{it.contains(".m4a",true)||it.contains("mime_type=audio",true)}.take(16)
   report42.clear()
   report42.add("fonte="+mode+", carregado="+(buffered*1000).toLong()+"ms, player="+duration/1000+"ms, blocos="+count+", opções="+choices.size+", login="+login)
   if(choices.isEmpty()){
    working.set(false);use.isEnabled=true
    note.text=if(mode=="stream")"O vídeo ainda está em partes. Deixe carregar até o fim e toque em Detectar novamente." else if(login)"A plataforma pede login. Entre pela página oficial ou escolha o arquivo na galeria." else "Nenhuma mídia disponível. Abra o post individual e tente novamente no mudo."
    return@evaluateJavascript
   }
   val userAgent=web.settings.userAgentString
   val from=if(host=="tiktok.com"||host.endsWith(".tiktok.com"))"https://www.tiktok.com/" else if(host.endsWith("instagram.com"))"https://www.instagram.com/" else "https://x.com/"
   val requests=choices.associateWith{url->
    val h=mutableMapOf("User-Agent" to userAgent,"Referer" to from)
    sources[url]?.forEach{(key,value)->if(key.lowercase() in listOf("user-agent","referer","origin","accept"))h[key]=value}
    h.toMap()
   }
   Thread{
    val temp=mutableListOf<File>()
    var keep:File?=null
    var denied=false
    try{
     var movie:TrackFile?=null
     val sounds=mutableListOf<TrackFile>()
     var bytes=0L
     for((url,headers) in requests){
      if(!alive.get())return@Thread
      if(bytes>200L*1024*1024)break
      val target=File.createTempFile("tudio_import_",".mp4",cacheDir)
      temp.add(target)
      val track=try{
       if(url.startsWith("buffer:") || url.startsWith("blob:")){
        check(readInPlayer(web,url,target,alive))
       }else if(from.contains("tiktok.com")){
        if(!readInPlayer(web,url,target,alive))downloadTrack(url,target,headers){alive.get()}
       }else{
        try{downloadTrack(url,target,headers){alive.get()}}
        catch(e:Exception){if(!from.contains("instagram.com") || !readInPlayer(web,url,target,alive))throw e}
       }
       inspect(target)
      }catch(e:Exception){
       report42.add("tentativa "+temp.size+" "+(if(e.message?.startsWith("HTTP ")==true)e.message else e.javaClass.simpleName)+" bytes="+target.length())
       if(e.message=="HTTP 403")denied=true
       continue
      }finally{bytes+=target.length()}
      report42.add("arquivo "+temp.size+" vídeo="+track.video/1000+"ms áudio="+track.audio/1000+"ms")
      if(track.video>0 && (duration==0L || kotlin.math.abs(track.video-duration)<=350000L)){
       if(track.audio>0){keep=target;break}
       if(movie==null)movie=track
      }else if(track.video==0L && track.audio>0)sounds.add(track)
      val v=movie
      if(v!=null){
       val sound=sounds.minByOrNull{kotlin.math.abs(it.audio-v.video)}
       if(sound!=null && kotlin.math.abs(sound.audio-v.video)<=250000L){
        runOnUiThread{note.text="Unindo vídeo e áudio…"}
        val mixed=try{combine(v,sound)}catch(e:Exception){
         report42.add("união: "+e.javaClass.simpleName);sounds.remove(sound);continue
        }
        keep=mixed
        report42.add("união verificada")
        temp.add(mixed)
        break
       }
      }
     }
     val silent=movie?.file
     if(keep==null && silent!=null){
      keep=silent
      runOnUiThread{
       if(!alive.get()){silent.delete();return@runOnUiThread}
       android.app.AlertDialog.Builder(this).setTitle("Áudio não encontrado")
        .setMessage("Ainda não consegui validar uma faixa compatível. Deixe o vídeo carregar até o fim e tente novamente. Se persistir, use Copiar diagnóstico.")
        .setPositiveButton("Tentar novamente"){_,_->silent.delete();working.set(false);use.isEnabled=true;use.performClick()}
        .setNegativeButton("Usar sem áudio"){_,_->dialog.dismiss();mediaHeaders=emptyMap();show(Uri.fromFile(silent));status.text="Vídeo importado sem áudio."}
        .setOnCancelListener{silent.delete();working.set(false);use.isEnabled=true}.show()
      }
      return@Thread
     }
     val result=keep
     if(result==null)error(when{
      login->"A plataforma pede login. Entre na página oficial ou importe pela galeria."
      mode=="stream" && buffered+0.25<duration/1000000.0->"Carregamento parcial. Deixe o vídeo chegar ao fim e toque em Detectar novamente."
      denied->"A plataforma recusou o acesso (403). Reabra o post no Tudio ou escolha o vídeo salvo na galeria."
      else->"Não encontrei o vídeo completo. Tente novamente com o post aberto ou importe pela galeria."
     })
     runOnUiThread{
      if(!alive.get()){result.delete();return@runOnUiThread}
      dialog.dismiss()
      mediaHeaders=emptyMap()
      show(Uri.fromFile(result))
      status.text="Vídeo com áudio. Confira a prévia antes de enviar."
     }
    }catch(e:Exception){
     runOnUiThread{
      working.set(false);use.isEnabled=true
      note.text=if(e is IllegalStateException && (e.message?.length?:0)>25)e.message else "Não consegui unir as faixas. Tente novamente no mudo."
     }
    }finally{temp.filter{it!=keep}.forEach{it.delete()}}
   }.start()
   }
  },1800L)
 }
 dialog.setOnDismissListener{alive.set(false);android.webkit.CookieManager.getInstance().flush();web.stopLoading();web.destroy()}
 if(androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT)){
  androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web,"""(()=>{
 if(window!==top||!window.MediaSource||!window.SourceBuffer||window.tudioParts)return;
 const files=new Map();
 let held=0;
 const refs=new Map(),saved=new WeakMap(),fifo=[];
 let used=0;
 const create=URL.createObjectURL,append=SourceBuffer.prototype.appendBuffer;
 URL.createObjectURL=function(obj){
  const url=create.apply(this,arguments);
  if(obj instanceof Blob && obj.size>0 && obj.size<=50331648 && (!obj.type||/^(video[/]|application[/]octet-stream)/i.test(obj.type))){
   files.set(url,obj);held+=obj.size;
   while(held>50331648||files.size>6){
    const oldest=files.keys().next().value;
    held-=files.get(oldest).size;files.delete(oldest)
   }
  }
  if(obj instanceof MediaSource){
   refs.set(url,obj);
   if(refs.size>20)refs.delete(refs.keys().next().value);
  }
  return url
 };
 SourceBuffer.prototype.appendBuffer=function(input){
  const result=append.apply(this,arguments);
  try{
   let track=saved.get(this);
   if(!track){track={parts:[],lost:false};saved.set(this,track)}
   if(track.lost)return result;
   const bytes=ArrayBuffer.isView(input)?new Uint8Array(input.buffer,input.byteOffset,input.byteLength):new Uint8Array(input);
   if(bytes.length>33554432){track.lost=true;return result}
   if(bytes.length>8&&String.fromCharCode(...bytes.subarray(4,8))==="ftyp"&&track.parts.length){track.lost=true;return result}
   if(!track.parts.length)fifo.push(track);
   track.parts.push(bytes.slice());used+=bytes.length;
   while(used>50331648&&fifo.length){
    const old=fifo.shift();old.lost=true;
    for(const chunk of old.parts)used-=chunk.length;
    old.parts=[];
   }
  }catch{}
  return result
 };
 window.tudioMode=src=>files.has(src)?"arquivo":refs.has(src)?"stream":"local";
 window.tudioParts=v=>{
  window.tudioSnapshot=[];
  if(!v||v.mediaKeys||!Number.isFinite(v.duration)||!v.duration)return 0;
  const src=v.currentSrc||v.src;
  const file=files.get(src);
  if(file){window.tudioSnapshot.push(file);return 1}
  const media=refs.get(src);
  if(!media)return 0;
  for(const buf of Array.from(media.sourceBuffers)){
   const t=saved.get(buf),r=buf.buffered;
   if(!t||t.lost||!t.parts.length||buf.updating||!r.length||r.start(0)>.15||r.end(r.length-1)<v.duration-.25)continue;
   if(Array.from({length:r.length-1},(_,i)=>r.start(i+1)-r.end(i)).some(g=>g>.15))continue;
   const blob=new Blob(t.parts,{type:"video/mp4"});
   window.tudioSnapshot.push(blob);
  }
  return window.tudioSnapshot.length;
 }
})()
""",setOf("https://www.instagram.com","https://instagram.com","https://www.tiktok.com","https://m.tiktok.com","https://tiktok.com"))
 }
 dialog.show();dialog.window?.setLayout(-1,-1);web.loadUrl(if(host.endsWith("instagram.com")) uri.buildUpon().clearQuery().fragment(null).build().toString() else link)
 }
 private data class TrackFile(val file:File,val video:Long,val audio:Long)
 private fun inspect(file:File):TrackFile{
  val ex=MediaExtractor()
  try{
   ex.setDataSource(file.absolutePath)
   var video=0L
   var audio=0L
   for(i in 0 until ex.trackCount){
    val f=ex.getTrackFormat(i)
    val mime=f.getString(MediaFormat.KEY_MIME).orEmpty()
    var time=if(f.containsKey(MediaFormat.KEY_DURATION)) f.getLong(MediaFormat.KEY_DURATION) else 0L
    ex.selectTrack(i)
    // AAC can carry a negative presentation timestamp for encoder priming.
    val valid=ex.sampleSize>0 && ex.sampleTrackIndex==i
    if(valid && time<=0L){
     val start=ex.sampleTime
     var last=start
     var step=0L
     while(ex.advance()){
      val t=ex.sampleTime
      if(t>last){step=t-last;last=t}
     }
     time=last-start+step
     ex.seekTo(0L,MediaExtractor.SEEK_TO_CLOSEST_SYNC)
    }
    ex.unselectTrack(i)
    if(valid && mime.startsWith("video/"))video=maxOf(video,time)
    if(valid && mime.startsWith("audio/"))audio=maxOf(audio,time)
   }
   return TrackFile(file,video,audio)
  }finally{ex.release()}
 }
 private fun combine(movie:TrackFile,sound:TrackFile):File{
  val output=File.createTempFile("tudio_mix_",".mp4",cacheDir)
  val v=MediaExtractor()
  val a=MediaExtractor()
  try{
   v.setDataSource(movie.file.absolutePath)
   a.setDataSource(sound.file.absolutePath)
   fun select(e:MediaExtractor,type:String):MediaFormat{
    val i=(0 until e.trackCount).first{e.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith(type)}
    e.selectTrack(i)
    return e.getTrackFormat(i)
   }
   val vf=select(v,"video/")
   val af=select(a,"audio/")
   val mux=MediaMuxer(output.absolutePath,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
   try{
    if(vf.containsKey(MediaFormat.KEY_ROTATION))mux.setOrientationHint(vf.getInteger(MediaFormat.KEY_ROTATION))
    val vi=mux.addTrack(vf)
    val ai=mux.addTrack(af)
    mux.start()
    val info=MediaCodec.BufferInfo()
    var bytes=java.nio.ByteBuffer.allocateDirect(1024*1024)
    val origin=minOf(v.sampleTime,a.sampleTime)
    while(v.sampleSize>=0 || a.sampleSize>=0){
     val video=a.sampleSize<0 || (v.sampleSize>=0 && v.sampleTime<=a.sampleTime)
     val ex=if(video)v else a
     require(ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED==0)
     require(ex.sampleSize in 1L..32L*1024*1024)
     if(ex.sampleSize>bytes.capacity())bytes=java.nio.ByteBuffer.allocateDirect(ex.sampleSize.toInt())
     bytes.clear()
     val n=ex.readSampleData(bytes,0)
     require(n>0)
     val flags=if(ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC!=0)MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
     info.set(0,n,ex.sampleTime-origin,flags)
     mux.writeSampleData(if(video)vi else ai,bytes,info)
     ex.advance()
    }
    mux.stop()
   }finally{mux.release()}
   val check=inspect(output)
   require(check.video>0 && check.audio>0 && kotlin.math.abs(check.video-movie.video)<350000 && kotlin.math.abs(check.audio-sound.audio)<350000)
   return output
  }catch(e:Exception){output.delete();throw e}finally{v.release();a.release()}
 }
 private fun trustedMedia(u:Uri):Boolean{
  val h=u.host.orEmpty().lowercase()
  return u.scheme=="https" && u.userInfo==null && u.port in listOf(-1,443) &&
   listOf("cdninstagram.com","fbcdn.net","video.twimg.com","tiktok.com","tiktokcdn.com","tiktokcdn-us.com","tiktokcdn-eu.com","tiktokcdn-us.net","tiktokcdn-eu.net","tiktokv.com","tiktokv.us","byteoversea.com","ibytedtos.com","muscdn.com").any{h==it || h.endsWith("."+it)}
 }
 private fun downloadTrack(src:String,file:File,headers:Map<String,String>,active:()->Boolean){
  var address=src
  var redirects=0
  val limit=150L*1024*1024
  var total=0L
  var size=-1L
  file.outputStream().use{out->
   for(part in 0 until 96){
    check(active())
    val u=Uri.parse(address)
    require(trustedMedia(u))
    val c=URL(address).openConnection() as HttpURLConnection
    try{
     c.instanceFollowRedirects=false
     c.connectTimeout=9000;c.readTimeout=15000
     headers.forEach{(k,v)->c.setRequestProperty(k,v)}
     c.setRequestProperty("Accept-Encoding","identity")
     c.setRequestProperty("Range","bytes="+total+"-")
     val code=c.responseCode
     if(code in listOf(301,302,303,307,308)){
      require(++redirects<=5)
      address=URL(c.url,c.getHeaderField("Location")?:error("Redirecionamento inválido")).toString()
      continue
     }
     if(code!=200 && code!=206)error("HTTP "+code)
     require(code==206 || total==0L)
     val end=if(code==206){
      val m=Regex("""bytes (\d+)-(\d+)/(\d+)""",RegexOption.IGNORE_CASE).matchEntire(c.getHeaderField("Content-Range").orEmpty())?:error("Intervalo incompleto")
      val (start,last,len)=m.destructured
      require(start.toLong()==total && (size<0 || size==len.toLong()))
      size=len.toLong()
      (last.toLong()+1).also{require(it>total && it<=size)}
     }else{size=c.contentLengthLong;size}
     if(size>limit)error("Vídeo acima de 150 MB")
     c.inputStream.use{stream->
      val b=ByteArray(65536)
      while(true){
       val n=stream.read(b)
       if(n<0)break
       total+=n
       require(active() && total<=limit)
       out.write(b,0,n)
      }
     }
     require(total>0 && (end<0 || end==total))
     if(size<0 || total==size)return
    }finally{c.disconnect()}
   }
  }
  error("Download incompleto")
 }
 // Read a playable URL using the original WebView session. No JS interface
 // and no session credentials are copied to the app's network client.
 private fun readInPlayer(web:android.webkit.WebView,url:String,out:File,alive:java.util.concurrent.atomic.AtomicBoolean):Boolean{
  val id="tudio"+java.util.UUID.randomUUID().toString().replace("-","")
  fun js(script:String):String{
   val value=java.util.concurrent.CompletableFuture<String>()
   runOnUiThread{
    val page=Uri.parse(web.url.orEmpty())
    val h=page.host.orEmpty()
    if(!alive.get()||page.scheme!="https"||!(h=="tiktok.com"||h.endsWith(".tiktok.com")||h=="instagram.com"||h.endsWith(".instagram.com")))value.complete("null")
    else web.evaluateJavascript(script){value.complete(it)}
   }
   return value.get(5,java.util.concurrent.TimeUnit.SECONDS)
  }
  return try{
   js("""(()=>{
    const o=window.$id={state:0};
    const resource=${org.json.JSONObject.quote(url)};
    if(resource.startsWith("blob:")){
     if(!resource.startsWith("blob:"+location.origin+"/")){o.state=-1;return}
     fetch(resource).then(async response=>{
      if(!response.ok)throw Error();
      const blob=await response.blob();
      if(!blob.size||blob.size>157286400)throw Error();
      o.data=new Uint8Array(await blob.arrayBuffer());o.state=o.data.length
     }).catch(()=>o.state=-1);
     return
    }
    if(resource.startsWith("buffer:")){
     const blob=window.tudioSnapshot?.[Number(resource.slice(7))];
     if(!(blob instanceof Blob)||!blob.size||blob.size>50331648){o.state=-1;return}
     blob.arrayBuffer().then(b=>{o.data=new Uint8Array(b);o.state=o.data.length}).catch(()=>o.state=-1);
     return
    }
    const request=credentials=>fetch(resource,{credentials,referrerPolicy:"strict-origin-when-cross-origin"});
    request("include").catch(()=>request("same-origin")).then(async r=>{
     if(!r.ok||Number(r.headers.get("Content-Length"))>157286400)throw Error();
     const a=new Uint8Array(await r.arrayBuffer());
     if(!a.length||a.length>157286400)throw Error();
     if(r.status===206&&r.headers.get('Content-Range')!=='bytes 0-'+(a.length-1)+'/'+a.length)throw Error();
     o.data=a;o.state=a.length;
    }).catch(()=>o.state=-1);
   })()""")
   var length=0
   val deadline=android.os.SystemClock.elapsedRealtime()+20000
   while(length==0 && alive.get() && android.os.SystemClock.elapsedRealtime()<deadline){
    Thread.sleep(120)
    length=js("window.$id?.state").toIntOrNull()?:-1
   }
   require(length in 1..157286400)
   out.outputStream().use{dest->
    var pos=0
    while(pos<length){
     val end=minOf(length,pos+196608)
     val raw=js("""(()=>{const a=window.$id.data.subarray($pos,$end);let s='';for(let i=0;i<a.length;i+=8192)s+=String.fromCharCode(...a.subarray(i,i+8192));return btoa(s)})()""")
     val data=android.util.Base64.decode(org.json.JSONTokener(raw).nextValue() as String,android.util.Base64.DEFAULT)
     require(data.size==end-pos)
     dest.write(data);pos=end
    }
   }
   true
  }catch(e:Exception){false}finally{runOnUiThread{if(alive.get())web.evaluateJavascript("delete window.$id",null)}}
 }

 private fun prepareMedia(url:String){
 status.text="Validando arquivo de vídeo…"
 val headers=mediaHeaders.toMap()
 Thread{
 var file:java.io.File?=null
 var connection:HttpURLConnection?=null
 try{
 val c=URL(url).openConnection() as HttpURLConnection;connection=c
 c.connectTimeout=15000;c.readTimeout=30000
 headers.forEach{(k,v)->c.setRequestProperty(k,v)}
 val code=c.responseCode
 if(code!=200 && !(code==206 && c.getHeaderField("Content-Range")=="bytes 0-"+(c.contentLengthLong-1)+"/"+c.contentLengthLong && c.contentLengthLong>0))error("Servidor retornou HTTP "+code)
 val mime=c.contentType.orEmpty()
 if(!mime.startsWith("video/")&&!mime.startsWith("application/octet-stream"))error("Resposta não é vídeo: "+mime)
 val limit=150L*1024*1024
 if(c.contentLengthLong>limit)error("Vídeo acima de 150 MB")
 val target=java.io.File.createTempFile("tudobol_",".mp4",cacheDir);file=target
 c.inputStream.use{src->target.outputStream().use{dst->val buffer=ByteArray(65536);var total=0L;while(true){val n=src.read(buffer);if(n<0)break;total+=n;if(total>limit)error("Vídeo acima de 150 MB");dst.write(buffer,0,n)}}}
 if(target.length()==0L||(c.contentLengthLong>=0&&target.length()!=c.contentLengthLong))error("Download incompleto")
 val tracks=inspect(target)
 if(tracks.video<=0)error("Arquivo sem faixa de vídeo.")
 val h=Uri.parse(headers["Referer"].orEmpty()).host.orEmpty()
 if(tracks.audio<=0 && (h=="instagram.com"||h.endsWith(".instagram.com")))error("O Instagram separou o áudio.")
 runOnUiThread{mediaHeaders=emptyMap();show(Uri.fromFile(target));status.text="Arquivo validado. Confira a prévia e toque em Enviar ao editor."}
 }catch(e:Exception){file?.delete();runOnUiThread{status.text="Validação falhou: "+e.message
 val host=Uri.parse(headers["Referer"].orEmpty()).host.orEmpty()
 if(!isFinishing && !isDestroyed && (host=="instagram.com"||host.endsWith(".instagram.com")))assisted()}}finally{connection?.disconnect()}
 }.start()
 }
 private lateinit var destination: Spinner
 private fun chooseDestination(url:String){
  val h=Uri.parse(url).host.orEmpty().lowercase()
  if(h=="instagram.com"||h.endsWith(".instagram.com")) destination.setSelection(0)
  if(h=="tiktok.com"||h.endsWith(".tiktok.com")) destination.setSelection(0)
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data)
  if(requestCode==735){
   val callback=editorFileCallback;editorFileCallback=null
   callback?.onReceiveValue(android.webkit.WebChromeClient.FileChooserParams.parseResult(resultCode,data))
   return
  }
  if(requestCode==734 && resultCode==Activity.RESULT_OK) data?.data?.let{u->
   if(u.scheme=="content"){mediaHeaders=emptyMap();show(u)}
  }
 }
 private fun openEditor(){
  val source=media
  if(source==null || source.scheme !in listOf("file","content")){status.text="Escolha um vídeo ou extraia uma publicação primeiro.";return}
  preview.pause()
  val base="https://cortalizando-memes.vercel.app/"
  val page=base+if(destination.selectedItemPosition==1)"memes/" else "cortalizando/"
  val path=base+"tudio-local-"+java.util.UUID.randomUUID()
  val local=bundledEditor
  fun trustedEditor(u:Uri)=u.scheme=="https" && u.host=="cortalizando-memes.vercel.app" && u.userInfo==null && u.port in listOf(-1,443)
  val packed=mapOf(
   "/cortalizando/" to Pair("cortalizando/index.html","text/html"),
   "/cortalizando/index.html" to Pair("cortalizando/index.html","text/html"),
   "/memes/" to Pair("memes/index.html","text/html"),
   "/memes/index.html" to Pair("memes/index.html","text/html"),
   "/shared-header.css" to Pair("shared-header.css","text/css"),
   "/export.js" to Pair("export.js","application/javascript"),
   "/mlabs.js" to Pair("mlabs.js","application/javascript"),
   "/mediabunny.min.mjs" to Pair("mediabunny.min.mjs","application/javascript")
  )
  val dialog=android.app.Dialog(this,android.R.style.Theme_Material_NoActionBar)
  val box=LinearLayout(this).apply{orientation=1}
  val web=android.webkit.WebView(this)
  val back=Button(this).apply{text="Voltar";setOnClickListener{if(web.canGoBack())web.goBack() else dialog.dismiss()}}
  box.addView(back)
  if(local)box.addView(TextView(this).apply{text="Tudio • Editor integrado";setPadding(dp(12),dp(4),dp(12),dp(4))})
  box.addView(web,LinearLayout.LayoutParams(-1,0,1f))
  dialog.setContentView(box)
  web.settings.apply{javaScriptEnabled=true;domStorageEnabled=true;allowFileAccess=false;allowContentAccess=false}
  // Keep the original online mode available. The bundled mode uses the
  // same HTTPS origin for local static assets and genuine server API calls.
  web.settings.mediaPlaybackRequiresUserGesture=false
  web.settings.setSupportMultipleWindows(true)
  var popupDialog:android.app.Dialog?=null
  web.webChromeClient=object:android.webkit.WebChromeClient(){
   override fun onShowFileChooser(view:android.webkit.WebView,callback:android.webkit.ValueCallback<Array<Uri>>,params:android.webkit.WebChromeClient.FileChooserParams):Boolean{
    if(!trustedEditor(Uri.parse(view.url.orEmpty()))){callback.onReceiveValue(null);return true}
    editorFileCallback?.onReceiveValue(null)
    editorFileCallback=callback
    try{startActivityForResult(params.createIntent(),735)}
    catch(e:Exception){editorFileCallback=null;callback.onReceiveValue(null);Toast.makeText(this@MainActivity,"Não foi possível abrir os arquivos.",Toast.LENGTH_SHORT).show()}
    return true
   }
   override fun onCreateWindow(view:android.webkit.WebView,isDialog:Boolean,isUserGesture:Boolean,resultMsg:android.os.Message):Boolean{
    if(!isUserGesture || !trustedEditor(Uri.parse(view.url.orEmpty())) || popupDialog!=null)return false
    val popup=android.app.Dialog(this@MainActivity,android.R.style.Theme_Material_NoActionBar)
    val child=android.webkit.WebView(this@MainActivity)
    child.settings.apply{javaScriptEnabled=true;domStorageEnabled=true;allowFileAccess=false;allowContentAccess=false;setSupportMultipleWindows(false)}
    child.webViewClient=object:android.webkit.WebViewClient(){
     override fun shouldOverrideUrlLoading(view:android.webkit.WebView,request:android.webkit.WebResourceRequest):Boolean{
      val u=request.url
      if(trustedEditor(u))return false
      if(u.scheme=="https" && u.userInfo==null && u.port in listOf(-1,443) &&
         u.host in setOf("mcp.mlabs.io","appsocial.mlabs.io","accounts.mlabs.io")) return false
      if(request.isForMainFrame && request.hasGesture() && u.scheme=="https")runCatching{startActivity(Intent(Intent.ACTION_VIEW,u))}
      return true
     }
    }
    child.webChromeClient=object:android.webkit.WebChromeClient(){
     override fun onCloseWindow(window:android.webkit.WebView){popup.dismiss()}
    }
    val panel=LinearLayout(this@MainActivity).apply{orientation=1}
    panel.addView(Button(this@MainActivity).apply{text="Voltar ao editor";setOnClickListener{popup.dismiss()}})
    panel.addView(child,LinearLayout.LayoutParams(-1,0,1f))
    popup.setContentView(panel)
    popupDialog=popup
    popup.setOnDismissListener{
     popupDialog=null
     android.webkit.CookieManager.getInstance().flush()
     child.stopLoading();panel.removeView(child);child.destroy()
     if(dialog.isShowing && trustedEditor(Uri.parse(web.url.orEmpty())))web.evaluateJavascript("window.dispatchEvent(new Event('focus'))",null)
    }
    val transport=resultMsg.obj as android.webkit.WebView.WebViewTransport
    transport.webView=child
    resultMsg.sendToTarget()
    popup.show();popup.window?.setLayout(-1,-1)
    return true
   }
  }
  web.addJavascriptInterface(object {
   @android.webkit.JavascriptInterface
   fun transfer(url:String,name:String,share:Boolean){
    if(!url.startsWith("blob:"+base) || url.length>=600)return
    runOnUiThread{
     if(dialog.isShowing && trustedEditor(Uri.parse(web.url.orEmpty())))
      saveEditorBlob(web,url,name,dialog,share)
    }
   }
  },"TudioAndroidFiles")
  web.setDownloadListener{url,_,disposition,mime,_->
   if(trustedEditor(Uri.parse(web.url.orEmpty())) && url.startsWith("blob:https://cortalizando-memes.vercel.app/") && url.length<600){
    saveEditorBlob(web,url,android.webkit.URLUtil.guessFileName(url,disposition,mime),dialog)
   }else Toast.makeText(this,"Abra um arquivo MP4 ou imagem exportada pelo editor.",Toast.LENGTH_SHORT).show()
  }
  var started=false
  web.webViewClient=object:android.webkit.WebViewClient(){
   override fun shouldOverrideUrlLoading(view:android.webkit.WebView,request:android.webkit.WebResourceRequest):Boolean{
    val u=request.url
    if(trustedEditor(u))return false
    if(request.isForMainFrame && u.scheme=="https" && request.hasGesture())runCatching{startActivity(Intent(Intent.ACTION_VIEW,u))}
    return true
   }
   override fun shouldInterceptRequest(view:android.webkit.WebView,request:android.webkit.WebResourceRequest):android.webkit.WebResourceResponse?{
    if(request.method!="GET" || !trustedEditor(request.url))return null
    if(local){
     val asset=packed[request.url.path]
     if(asset!=null){
      return try{
       val stream=assets.open("editor/"+asset.first)
       android.webkit.WebResourceResponse(asset.second,"utf-8",200,"OK",mapOf("Cache-Control" to "no-store","X-Content-Type-Options" to "nosniff"),stream)
      }catch(e:Exception){android.webkit.WebResourceResponse("text/plain","utf-8",503,"Unavailable",emptyMap(),java.io.ByteArrayInputStream("Editor integrado indisponível. Desmarque o modo experimental.".toByteArray()))}
     }
    }
    if(request.url.toString()!=path)return null
    return try{
     val stream=contentResolver.openInputStream(source)?:error("Arquivo indisponível")
     android.webkit.WebResourceResponse("video/mp4",null,200,"OK",mapOf("Cache-Control" to "no-store","Cross-Origin-Resource-Policy" to "same-origin"),stream)
    }catch(e:Exception){android.webkit.WebResourceResponse("text/plain","utf-8",404,"Unavailable",emptyMap(),null)}
   }
   override fun onPageFinished(view:android.webkit.WebView,url:String){
    if(started || url!=page || view.url!=page)return
    started=true
    view.evaluateJavascript("""
     (async()=>{
      if(location.href!='$page')return;
      document.addEventListener('click', event=>{
        const link=event.target.closest?.('a[download]');
        if(!link?.href.startsWith('blob:'+location.origin+'/'))return;
        event.preventDefault();
        TudioAndroidFiles.transfer(link.href,link.download,false);
      },true);
      const pendingShares=new Map();
      window.tudioEditorShareResult=(url,ok)=>{
        const finish=pendingShares.get(url);
        if(finish)finish(ok);
      };
      Object.defineProperty(navigator,'canShare',{configurable:true,value: data=>data?.files?.length===1});
      Object.defineProperty(navigator,'share',{configurable:true,value: async data=>{
        const file=data?.files?.[0];
        if(!file)throw new Error('Nenhum arquivo para compartilhar');
        const url=URL.createObjectURL(file);
        await new Promise((resolve,reject)=>{
          const finish=ok=>{
            clearTimeout(timer);
            pendingShares.delete(url);
            URL.revokeObjectURL(url);
            if(ok)resolve();
            else reject(new Error('Não foi possível preparar o compartilhamento.'));
          };
          const timer=setTimeout(()=>finish(false),180000);
          pendingShares.set(url,finish);
          TudioAndroidFiles.transfer(url,file.name,true);
        });
      }});
      const field=document.getElementById('file'),video=document.getElementById('v');
      const note=document.createElement('div');
      note.style.cssText='position:fixed;top:12px;left:5%;width:90%;z-index:99999;padding:12px;background:#202620;color:#c6ff00;border-radius:16px';
      document.body.append(note);note.textContent='Importando vídeo do Tudio…';
      try{
       const res=await fetch('$path',{cache:'no-store',credentials:'omit',redirect:'error'});
       if(!res.ok)throw Error();
       const blob=await res.blob();
       if(!blob.size)throw Error();
       const dt=new DataTransfer();
       dt.items.add(new File([blob],'Tudio.mp4',{type:blob.type}));
       field.files=dt.files;
       await new Promise((ok,fail)=>{
        const timer=setTimeout(fail,30000);
        video.addEventListener('loadeddata',()=>{clearTimeout(timer);ok()},{once:true});
        video.addEventListener('error',fail,{once:true});
        field.dispatchEvent(new Event('change',{bubbles:true}));
       });
       note.remove();document.getElementById('c')?.scrollIntoView({block:'center'});
      }catch(e){note.textContent='Não foi possível abrir este vídeo. Volte à prévia e escolha um MP4 compatível.';setTimeout(()=>note.remove(),7000)}
     })()
    """.trimIndent(),null)
   }
  }
  dialog.setOnDismissListener{
   popupDialog?.dismiss()
   editorFileCallback?.onReceiveValue(null);editorFileCallback=null
   web.stopLoading();box.removeView(web);web.destroy()
  }
  dialog.show();web.loadUrl(page)
 }

 // WebView has no native blob download implementation. Copy only an
 // explicitly requested editor download into the Android Downloads folder.
 private fun saveEditorBlob(web:android.webkit.WebView,url:String,name:String,dialog:android.app.Dialog,share:Boolean=false){
  val id="tudioExport"+java.util.UUID.randomUUID().toString().replace("-","")
  fun js(script:String):String{
   val result=java.util.concurrent.CompletableFuture<String>()
   runOnUiThread{
    val u=Uri.parse(web.url.orEmpty())
    if(!dialog.isShowing || u.scheme!="https" || u.host!="cortalizando-memes.vercel.app" || u.port !in listOf(-1,443))result.complete("null")
    else web.evaluateJavascript(script){result.complete(it)}
   }
   return result.get(10,java.util.concurrent.TimeUnit.SECONDS)
  }
  fun shareResult(ok:Boolean){
   if(share && dialog.isShowing && Uri.parse(web.url.orEmpty()).host=="cortalizando-memes.vercel.app")
    web.evaluateJavascript("window.tudioEditorShareResult?.("+org.json.JSONObject.quote(url)+","+ok+")",null)
  }
  Toast.makeText(this,"Salvando exportação…",Toast.LENGTH_SHORT).show()
  Thread{
   var target:Uri?=null
   try{
    js("""(()=>{const o=window.$id={size:0};fetch(${org.json.JSONObject.quote(url)}).then(r=>r.blob()).then(b=>{if(!b.size||b.size>314572800||!['video/mp4','image/jpeg','image/png','video/webm'].includes(b.type.split(';')[0]))throw Error();o.blob=b;o.type=b.type.split(';')[0];o.size=b.size}).catch(()=>o.size=-1)})()""")
    var size=0
    val until=android.os.SystemClock.elapsedRealtime()+30000
    while(size==0&&android.os.SystemClock.elapsedRealtime()<until){
     Thread.sleep(100)
     size=js("window.$id?.size").toIntOrNull()?:-1
    }
    require(size in 1..314572800)
    val kind=org.json.JSONTokener(js("window.$id.type")).nextValue() as String
    val extension=when(kind){"video/mp4"->".mp4";"video/webm"->".webm";"image/jpeg"->".jpg";"image/png"->".png";else->error("Formato não suportado")}
    val safe=name.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"),"_").take(70).ifBlank{"Tudio_"+System.currentTimeMillis()}+extension
    val item=contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,ContentValues().apply{
     put(MediaStore.Downloads.DISPLAY_NAME,safe)
     put(MediaStore.Downloads.MIME_TYPE,kind)
     put(MediaStore.Downloads.RELATIVE_PATH,"Download/Tudio")
     put(MediaStore.Downloads.IS_PENDING,1)
    })?:error("Pasta de downloads indisponível")
    target=item
    requireNotNull(contentResolver.openOutputStream(item)).use{out->
     var pos=0
     while(pos<size){
      val end=minOf(pos+196608,size)
      js("""(()=>{const o=window.$id;o.part=null;o.blob.slice($pos,$end).arrayBuffer().then(buf=>{const bytes=new Uint8Array(buf);let st='';for(let i=0;i<bytes.length;i+=8192)st+=String.fromCharCode(...bytes.subarray(i,i+8192));o.part=btoa(st)}).catch(()=>o.part=false)})()""")
      var raw="null"
      val deadline=android.os.SystemClock.elapsedRealtime()+10000
      while(raw=="null"&&android.os.SystemClock.elapsedRealtime()<deadline){Thread.sleep(30);raw=js("window.$id?.part")}
      val encoded=org.json.JSONTokener(raw).nextValue() as String
      val data=android.util.Base64.decode(encoded,android.util.Base64.DEFAULT)
      require(data.size==end-pos)
      out.write(data);pos=end
     }
    }
    contentResolver.update(item,ContentValues().apply{put(MediaStore.Downloads.IS_PENDING,0)},null,null)
    target=null
    runOnUiThread{
     if(share){
      runCatching{shareMedia(item,kind)}.onSuccess{shareResult(true)}.onFailure{shareResult(false)}
     }
     else Toast.makeText(this,"Arquivo salvo em Downloads/Tudio",Toast.LENGTH_LONG).show()
    }
   }catch(e:Exception){
    target?.let{contentResolver.delete(it,null,null)}
    runOnUiThread{shareResult(false);Toast.makeText(this,"Não foi possível salvar a exportação.",Toast.LENGTH_LONG).show()}
   }finally{runOnUiThread{if(dialog.isShowing && Uri.parse(web.url.orEmpty()).host=="cortalizando-memes.vercel.app")web.evaluateJavascript("delete window.$id",null)}}
  }.start()
 }

 private fun findVideo(html:String):String? {
 val meta=Regex("""<meta\b[^>]*>""",RegexOption.IGNORE_CASE)
 val attr=Regex("""([\w:-]+)\s*=\s*["']([^"']*)["']""")
 for(tag in meta.findAll(html)){val m=attr.findAll(tag.value).associate{it.groupValues[1].lowercase() to it.groupValues[2]};if((m["property"]?:m["name"]) in listOf("og:video","og:video:url","og:video:secure_url","twitter:player:stream")){val u=m["content"]?.replace("&amp;","&");if(u?.startsWith("https://")==true)return u}}
 val keys=Regex(""""(?:playAddr|downloadAddr|video_url|playback_url|contentUrl)"\s*:\s*("(?:\\.|[^"\\])*")""")
 for(match in keys.findAll(html)){val u=runCatching{org.json.JSONTokener(match.groupValues[1]).nextValue() as String}.getOrNull();if(u?.startsWith("https://")==true)return u}
 return null
 }
 private fun shareMedia(uri:Uri, mime:String){
  val send=Intent(Intent.ACTION_SEND).apply{
   type=mime
   putExtra(Intent.EXTRA_STREAM,uri)
   clipData=android.content.ClipData.newUri(contentResolver,"Tudio",uri)
   addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
  startActivity(Intent.createChooser(send,"Compartilhar"))
 }
 private fun save(share:Boolean=false){val u=media?:run{status.text="Nenhum vídeo disponível.";return};status.text="Salvando…";Thread{var dest:Uri?=null;try{val values=ContentValues().apply{put(MediaStore.Video.Media.DISPLAY_NAME,"Tudobol_"+System.currentTimeMillis()+".mp4");put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/Tudobol");put(MediaStore.Video.Media.IS_PENDING,1)};val target=contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values)?:error("Galeria indisponível");dest=target;val stream=if(u.scheme=="content"||u.scheme=="file")contentResolver.openInputStream(u) else URL(u.toString()).openConnection().apply{connectTimeout=15000;readTimeout=30000;mediaHeaders.forEach{(k,v)->setRequestProperty(k,v)}}.getInputStream();requireNotNull(stream).use{src->requireNotNull(contentResolver.openOutputStream(target)).use{src.copyTo(it)}};contentResolver.update(target,ContentValues().apply{put(MediaStore.Video.Media.IS_PENDING,0)},null,null);runOnUiThread{media=target;status.text="Salvo na galeria.";if(share)shareMedia(target,"video/mp4")}}catch(e:Exception){dest?.let{contentResolver.delete(it,null,null)};runOnUiThread{status.text="Erro ao salvar: "+e.message}}}.start()}
}