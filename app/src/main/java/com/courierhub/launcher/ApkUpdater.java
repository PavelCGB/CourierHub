package com.courierhub.launcher;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;

final class ApkUpdater {
 static final int PERMISSION_REQUEST=72;
 private static final long MAX_BYTES=100L*1024*1024;
 private static JSONObject pending;
 private static boolean busy;
 static void start(MainActivity a,JSONObject release){
  if(busy)return;
  if(!a.getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(a).setTitle("Установка обновления")
    .setMessage("Android требует разрешение на установку приложений из Courier Hub. После разрешения вернитесь в приложение.")
    .setPositiveButton("Настройки",(d,w)->{pending=release;try{a.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())),PERMISSION_REQUEST);}catch(Exception e){pending=null;notice(a,"Не удалось открыть настройки установки");}})
    .setNegativeButton("Отмена",null).show();return;
  }
  download(a,release);
 }
 static void permissionResult(MainActivity a){JSONObject r=pending;pending=null;if(r!=null&&a.getPackageManager().canRequestPackageInstalls())download(a,r);}
 static void notice(MainActivity a,String s){if(!a.isFinishing()&&!a.isDestroyed())Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 private static void download(MainActivity a,JSONObject release){
  if(busy)return;busy=true;
  ProgressDialog dialog=new ProgressDialog(a);dialog.setTitle("Courier Hub");dialog.setMessage("Скачивание и проверка обновления…");dialog.setIndeterminate(true);dialog.setCancelable(false);dialog.show();
  new Thread(()->{
   File tmp=new File(a.getCacheDir(),"CourierHub-update-partial.apk"),dest=new File(a.getCacheDir(),"CourierHub-update.apk");
   try{
    JSONObject asset=null;JSONArray assets=release.getJSONArray("assets");
    for(int i=0;i<assets.length();i++){JSONObject x=assets.getJSONObject(i);if("CourierHub.apk".equals(x.getString("name"))){asset=x;break;}}
    if(asset==null||release.optBoolean("draft")||release.optBoolean("prerelease"))throw new IOException("No stable APK");
    long size=asset.getLong("size");String digest=asset.optString("digest","");
    if(size<=0||size>MAX_BYTES||!digest.matches("sha256:[a-fA-F0-9]{64}"))throw new IOException("Missing or invalid integrity metadata");
    URL url=new URL(asset.getString("browser_download_url"));
    if(!"https".equals(url.getProtocol())||!"github.com".equals(url.getHost())||!url.getPath().matches("/PavelCGB/CourierHub/releases/download/v[0-9]+(\\.[0-9]+)*/CourierHub\\.apk"))throw new IOException("Untrusted release URL");
    MessageDigest md=MessageDigest.getInstance("SHA-256");HttpURLConnection conn=connect(url);
    try(InputStream in=conn.getInputStream();OutputStream out=new FileOutputStream(tmp)){
     byte[] b=new byte[8192];int n;long total=0;
     while((n=in.read(b))!=-1){total+=n;if(total>size||total>MAX_BYTES)throw new IOException("APK too large");md.update(b,0,n);out.write(b,0,n);}
     if(total!=size)throw new IOException("Incomplete download");
    }finally{conn.disconnect();}
    StringBuilder hex=new StringBuilder("sha256:");for(byte b:md.digest())hex.append(String.format(Locale.US,"%02x",b&255));
    if(!digest.equalsIgnoreCase(hex.toString()))throw new IOException("Checksum mismatch");
    verify(a,tmp);
    if(dest.exists()&&!dest.delete())throw new IOException("Cannot replace cached APK");
    if(!tmp.renameTo(dest))throw new IOException("Cannot save APK");
    a.runOnUiThread(()->{busy=false;if(a.isFinishing()||a.isDestroyed())return;dialog.dismiss();try{
     Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(Uri.parse("content://com.courierhub.launcher.updates/CourierHub.apk"),"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);a.startActivity(i);
    }catch(Exception e){notice(a,"Не удалось открыть установщик Android");}});
   }catch(Exception e){tmp.delete();a.runOnUiThread(()->{busy=false;if(a.isFinishing()||a.isDestroyed())return;dialog.dismiss();new AlertDialog.Builder(a).setTitle("Не удалось обновить").setMessage("APK недоступен, повреждён или несовместим с подписью установленной версии. Текущая версия сохранена.").setPositiveButton("OK",null).show();});}
  }).start();
 }
 private static HttpURLConnection connect(URL url)throws IOException{
  for(int i=0;i<6;i++){
   String h=url.getHost();if(!"https".equals(url.getProtocol())||url.getUserInfo()!=null||(url.getPort()!=-1&&url.getPort()!=443)||!(h.equals("github.com")||h.equals("release-assets.githubusercontent.com")||h.equals("objects.githubusercontent.com")))throw new IOException("Invalid redirect");
   HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","CourierHub");int code=c.getResponseCode();
   if(code==200)return c;String next=c.getHeaderField("Location");c.disconnect();
   if(code<300||code>=400||next==null)throw new IOException("HTTP "+code);url=new URL(url,next);
  }throw new IOException("Too many redirects");
 }
 @SuppressWarnings("deprecation")
 private static void verify(MainActivity a,File f)throws Exception{
  PackageManager pm=a.getPackageManager();int flag=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
  PackageInfo current=pm.getPackageInfo(a.getPackageName(),flag),next=pm.getPackageArchiveInfo(f.getAbsolutePath(),flag);
  if(next==null||!current.packageName.equals(next.packageName))throw new IOException("Wrong package");
  long oldCode=Build.VERSION.SDK_INT>=28?current.getLongVersionCode():current.versionCode;
  long newCode=Build.VERSION.SDK_INT>=28?next.getLongVersionCode():next.versionCode;
  if(newCode<=oldCode)throw new IOException("Not an upgrade");
  android.content.pm.Signature[] oldSig=Build.VERSION.SDK_INT>=28?current.signingInfo.getApkContentsSigners():current.signatures;
  android.content.pm.Signature[] newSig=Build.VERSION.SDK_INT>=28?next.signingInfo.getApkContentsSigners():next.signatures;
  if(oldSig==null||newSig==null||oldSig.length==0||!new HashSet<>(Arrays.asList(oldSig)).equals(new HashSet<>(Arrays.asList(newSig))))throw new IOException("Signing certificate mismatch");
 }
}
