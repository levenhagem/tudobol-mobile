package com.tudobol.mobile

import android.widget.Toast
import android.app.*
import android.content.*
import android.net.Uri
import android.provider.Settings
import android.os.Environment
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection

class Updater(private val activity: Activity) {
 private var checking=false
 fun check(manual:Boolean=false) {
 if(checking)return
 checking=true
 Thread {
 try {
 val c=URL("https://api.github.com/repos/levenhagem/tudobol-mobile/releases/latest").openConnection() as HttpURLConnection
 c.connectTimeout=15000;c.readTimeout=15000;c.setRequestProperty("Accept","application/vnd.github+json")
 val release=try { JSONObject(c.inputStream.bufferedReader().use{it.readText()}) } finally { c.disconnect() }
 val tag=release.getString("tag_name")
 val code=tag.removePrefix("build-").toLong()
 val installed=activity.packageManager.getPackageInfo(activity.packageName,0).longVersionCode
 val assets=release.getJSONArray("assets")
 var url=""
 for(i in 0 until assets.length()){val a=assets.getJSONObject(i);if(a.getString("name")=="Tudobol.apk")url=a.getString("browser_download_url")}
 val download=url
 activity.runOnUiThread {
 checking=false
 if(activity.isFinishing||activity.isDestroyed)return@runOnUiThread
 if(code>installed && download.startsWith("https://github.com/levenhagem/tudobol-mobile/releases/download/")){
 AlertDialog.Builder(activity).setTitle("Nova atualização disponível").setMessage(release.optString("name",tag)+"\n\n"+release.optString("body","")).setPositiveButton("Atualizar agora"){_,_->install(download)}.setNegativeButton("Mais tarde",null).show()
 }else if(manual)Toast.makeText(activity,"Você está na versão mais recente.",Toast.LENGTH_LONG).show()
 }
 }catch(e:Exception){activity.runOnUiThread{checking=false;if(manual)Toast.makeText(activity,"Não foi possível verificar: "+e.message,Toast.LENGTH_LONG).show()}}
 }.start()
 }
 private fun install(url:String){
 if(!activity.packageManager.canRequestPackageInstalls()){
 AlertDialog.Builder(activity).setTitle("Permissão de instalação").setMessage("Autorize o Tudobol a instalar atualizações. Depois volte e toque em Verificar atualizações novamente.").setPositiveButton("Autorizar"){_,_->activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.packageName)))}.setNegativeButton("Cancelar",null).show();return
 }
 try{
 val dm=activity.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
 val req=DownloadManager.Request(Uri.parse(url)).setTitle("Atualização Tudobol").setMimeType("application/vnd.android.package-archive").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setDestinationInExternalFilesDir(activity,Environment.DIRECTORY_DOWNLOADS,"Tudobol-"+System.currentTimeMillis()+".apk")
 val id=dm.enqueue(req)
 val progress=ProgressDialog(activity).apply{setMessage("Baixando atualização…");setCancelable(false);show()}
 Thread{
 try{
 var done=false
 while(!done){
 Thread.sleep(700)
 dm.query(DownloadManager.Query().setFilterById(id)).use{q->
 if(!q.moveToFirst())error("Download indisponível")
 when(q.getInt(q.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))){
 DownloadManager.STATUS_FAILED->error("Falha no download")
 DownloadManager.STATUS_SUCCESSFUL->{done=true;val uri=dm.getUriForDownloadedFile(id)?:error("APK indisponível");activity.runOnUiThread{if(!activity.isFinishing&&!activity.isDestroyed){progress.dismiss();try{activity.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(e:Exception){Toast.makeText(activity,"Abra o APK pela notificação de download.",Toast.LENGTH_LONG).show()}}}}
 }
 }
 }
 }catch(e:Exception){activity.runOnUiThread{if(!activity.isFinishing&&!activity.isDestroyed){progress.dismiss();Toast.makeText(activity,e.message,Toast.LENGTH_LONG).show()}}}
 }.start()
 }catch(e:Exception){Toast.makeText(activity,e.message,Toast.LENGTH_LONG).show()}
 }
}