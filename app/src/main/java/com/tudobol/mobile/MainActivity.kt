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
 override fun onCreate(b: Bundle?) { super.onCreate(b)
 val root=LinearLayout(this).apply { orientation=1; setPadding(24,64,24,24); setBackgroundColor(Color.rgb(17,22,17)) }
 fun label(s:String,size:Float)=TextView(this).apply { text=s; textSize=size; setTextColor(Color.WHITE) }
 root.addView(label("TUDOBOL",32f).apply { setTextColor(lime) })
 root.addView(label("EXTRACTOR • "+packageManager.getPackageInfo(packageName,0).versionName,16f))
 input=EditText(this).apply { hint="Link do Instagram ou X"; setSingleLine(false); setTextColor(Color.WHITE) };root.addView(input)
 status=label("Compartilhe uma publicação para começar.",15f)
 fun button(s:String,action:()->Unit){root.addView(Button(this).apply {text=s;setBackgroundColor(lime);setTextColor(Color.BLACK);setOnClickListener{action()}},LinearLayout.LayoutParams(-1,-2).apply{topMargin=12})}
 button("EXTRAIR"){extract()}
 root.addView(status)
 preview=VideoView(this);root.addView(preview,LinearLayout.LayoutParams(-1,0,1f))
 button("BAIXAR NA GALERIA"){save()}
 button("COMPARTILHAR VÍDEO"){val u=media;if(u==null||u.scheme!="content")status.text="Baixe o vídeo primeiro.";else startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="video/mp4";putExtra(Intent.EXTRA_STREAM,u);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)},"Compartilhar"))}
 val updater=Updater(this)
 button("VERIFICAR ATUALIZAÇÕES"){updater.check(true)}
 setContentView(root);receive(intent);updater.check()
 }
 override fun onNewIntent(i:Intent){super.onNewIntent(i);setIntent(i);receive(i)}
 private fun receive(i:Intent){if(i.action!=Intent.ACTION_SEND)return;val u=i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM);if(u!=null&&i.type?.startsWith("video/")==true){show(u);return};input.setText(i.getStringExtra(Intent.EXTRA_TEXT).orEmpty());extract()}
 private fun show(u:Uri){media=u;preview.setVideoURI(u);preview.setMediaController(MediaController(this).apply{setAnchorView(preview)});preview.start();status.text="Vídeo recebido. Confira a prévia."}
 private fun extract(){val link=Regex("https://[^\\s]+").find(input.text.toString())?.value ?: run{status.text="Link HTTPS não encontrado.";return};status.text="Consultando publicação…";media=null;preview.stopPlayback()
 Thread{try{val c=URL(link).openConnection() as HttpURLConnection;c.connectTimeout=15000;c.readTimeout=15000;c.setRequestProperty("User-Agent","Mozilla/5.0");val type=c.contentType.orEmpty();val code=c.responseCode;if(code !in 200..299)error("HTTP "+code)
 val found=if(type.startsWith("video/"))c.url.toString() else {val html=c.inputStream.bufferedReader().use{it.readText()};Regex("""<meta[^>]+(?:property|name)=["']og:video(?::url|:secure_url)?["'][^>]+content=["']([^"']+)""",RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.replace("&amp;","&") ?: error("A plataforma não expôs um vídeo público (HTTP "+code+").")};c.disconnect();require(found.startsWith("https://"));runOnUiThread{show(Uri.parse(found))}
 }catch(e:Exception){runOnUiThread{status.text="Extração falhou: "+e.message}}}.start()}
 private fun save(){val u=media?:run{status.text="Nenhum vídeo disponível.";return};status.text="Salvando…";Thread{var dest:Uri?=null;try{val values=ContentValues().apply{put(MediaStore.Video.Media.DISPLAY_NAME,"Tudobol_"+System.currentTimeMillis()+".mp4");put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/Tudobol");put(MediaStore.Video.Media.IS_PENDING,1)};val target=contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values)?:error("Galeria indisponível");dest=target;val stream=if(u.scheme=="content")contentResolver.openInputStream(u) else URL(u.toString()).openStream();requireNotNull(stream).use{src->requireNotNull(contentResolver.openOutputStream(target)).use{src.copyTo(it)}};contentResolver.update(target,ContentValues().apply{put(MediaStore.Video.Media.IS_PENDING,0)},null,null);runOnUiThread{media=target;status.text="Salvo na galeria."}}catch(e:Exception){dest?.let{contentResolver.delete(it,null,null)};runOnUiThread{status.text="Erro ao salvar: "+e.message}}}.start()}
}