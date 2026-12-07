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
import java.net.URL
import java.net.HttpURLConnection

class MainActivity: Activity() {
 private lateinit var input: EditText
 private lateinit var status: TextView
 private lateinit var preview: VideoView
 private var media: Uri? = null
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
 val brand=label("TUDOBOL",30f,lime,true);add(root,brand,0)
 add(root,label("MOBILE  /  "+packageManager.getPackageInfo(packageName,0).versionName,12f,muted,true),2)
 add(root,label("Central de extração",28f,Color.WHITE,true),24)
 add(root,label("Importe, visualize e salve seus vídeos.",15f,muted),4)
 val source=card();add(root,source,20)
 add(source,label("Importar publicação",19f,Color.WHITE,true),0)
 add(source,label("Instagram, X ou link direto de vídeo",13f,muted),4)
 input=EditText(this).apply{hint="Cole o link aqui";setHintTextColor(muted);setTextColor(Color.WHITE);textSize=15f;setSingleLine(false);background=rounded(field,14,border);setPadding(dp(14),dp(12),dp(14),dp(12))}
 add(source,input,14)
 button(source,"Colar link"){val clip=getSystemService(android.content.ClipboardManager::class.java).primaryClip;input.setText(clip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty())}
 button(source,"Extrair vídeo",true){extract()}
 status=label("Compartilhe uma publicação para começar.",14f,muted);add(source,status,12)
 val output=card();add(root,output,14)
 add(output,label("Prévia do vídeo",19f,Color.WHITE,true),0)
 val frame=android.widget.FrameLayout(this).apply{background=rounded(Color.BLACK,18);clipToOutline=true}
 preview=VideoView(this);frame.addView(preview,android.widget.FrameLayout.LayoutParams(-1,-1,android.view.Gravity.CENTER));add(output,frame,12,240)
 button(output,"Baixar na galeria",true){save()}
 button(output,"Compartilhar vídeo"){val u=media;if(u==null||u.scheme!="content")status.text="Baixe o vídeo primeiro.";else startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="video/mp4";putExtra(Intent.EXTRA_STREAM,u);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Compartilhar"))}
 val updater=Updater(this)
 val settings=card();add(root,settings,14);add(settings,label("Aplicativo",19f,Color.WHITE,true),0)
 button(settings,"Verificar atualizações"){updater.check(true)}
 setContentView(scroll);receive(intent);updater.check()
 }
 override fun onNewIntent(i:Intent){super.onNewIntent(i);setIntent(i);receive(i)}
 private fun receive(i:Intent){if(i.action!=Intent.ACTION_SEND)return;val u=i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM);if(u!=null&&i.type?.startsWith("video/")==true){show(u);return};input.setText(i.getStringExtra(Intent.EXTRA_TEXT).orEmpty());extract()}
 private fun show(u:Uri){media=u;preview.setVideoURI(u);preview.setMediaController(MediaController(this).apply{setAnchorView(preview)});preview.start();status.text="Vídeo recebido. Confira a prévia."}
 private fun extract(){val link=Regex("https://[^\\s]+").find(input.text.toString())?.value ?: run{status.text="Link HTTPS não encontrado.";return};status.text="Consultando publicação…";media=null;preview.stopPlayback()
 Thread{try{val c=URL(link).openConnection() as HttpURLConnection;c.connectTimeout=15000;c.readTimeout=15000;c.setRequestProperty("User-Agent","Mozilla/5.0");val type=c.contentType.orEmpty();val code=c.responseCode;if(code !in 200..299)error("HTTP "+code)
 val found=if(type.startsWith("video/"))c.url.toString() else {val html=c.inputStream.bufferedReader().use{it.readText()};findVideo(html) ?: error(if(html.contains("login",true)) "Instagram não disponibilizou o vídeo nesta resposta. Tente compartilhar o arquivo de vídeo diretamente." else "Nenhum endereço de vídeo público encontrado (HTTP "+code+").")};c.disconnect();require(found.startsWith("https://"));runOnUiThread{show(Uri.parse(found))}
 }catch(e:Exception){runOnUiThread{status.text="Extração falhou: "+e.message}}}.start()}
 private fun findVideo(html:String):String? {
 val meta=Regex("""<meta\b[^>]*>""",RegexOption.IGNORE_CASE)
 val attr=Regex("""([\w:-]+)\s*=\s*["']([^"']*)["']""")
 for(tag in meta.findAll(html)){val m=attr.findAll(tag.value).associate{it.groupValues[1].lowercase() to it.groupValues[2]};if((m["property"]?:m["name"]) in listOf("og:video","og:video:url","og:video:secure_url","twitter:player:stream")){val u=m["content"]?.replace("&amp;","&");if(u?.startsWith("https://")==true)return u}}
 val keys=Regex(""""(?:video_url|playback_url|contentUrl)"\s*:\s*("(?:\\.|[^"\\])*")""")
 for(match in keys.findAll(html)){val u=runCatching{org.json.JSONTokener(match.groupValues[1]).nextValue() as String}.getOrNull();if(u?.startsWith("https://")==true)return u}
 return null
 }
 private fun save(){val u=media?:run{status.text="Nenhum vídeo disponível.";return};status.text="Salvando…";Thread{var dest:Uri?=null;try{val values=ContentValues().apply{put(MediaStore.Video.Media.DISPLAY_NAME,"Tudobol_"+System.currentTimeMillis()+".mp4");put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/Tudobol");put(MediaStore.Video.Media.IS_PENDING,1)};val target=contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values)?:error("Galeria indisponível");dest=target;val stream=if(u.scheme=="content")contentResolver.openInputStream(u) else URL(u.toString()).openStream();requireNotNull(stream).use{src->requireNotNull(contentResolver.openOutputStream(target)).use{src.copyTo(it)}};contentResolver.update(target,ContentValues().apply{put(MediaStore.Video.Media.IS_PENDING,0)},null,null);runOnUiThread{media=target;status.text="Salvo na galeria."}}catch(e:Exception){dest?.let{contentResolver.delete(it,null,null)};runOnUiThread{status.text="Erro ao salvar: "+e.message}}}.start()}
}