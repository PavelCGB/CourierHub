package com.courierhub.launcher;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;

public final class Updater {
    private static final String PREFIX="/PavelCGB/CourierHub/releases/download/";
    private static final long LIMIT=100L*1024*1024;
    private static final AtomicBoolean BUSY=new AtomicBoolean();
    private static File file(Context c){return new File(c.getCacheDir(),"courier-update.apk");}
    private static boolean active(Activity a){return !a.isFinishing()&&!a.isDestroyed();}
    private static void error(Activity a,String message){
        if(active(a))new AlertDialog.Builder(a).setTitle("Обновление").setMessage(message).setPositiveButton("OK",null).show();
    }
    static void start(Activity a,JSONObject release){
        if(!active(a))return;
        if(BUSY.get()){Toast.makeText(a,"Обновление уже скачивается",Toast.LENGTH_SHORT).show();return;}
        try{
            String address=null;
            JSONArray assets=release.getJSONArray("assets");
            for(int i=0;i<assets.length();i++){
                JSONObject asset=assets.getJSONObject(i);
                if("CourierHub.apk".equals(asset.getString("name"))){address=asset.getString("browser_download_url");break;}
            }
            if(address==null){error(a,"В релизе пока нет APK.");return;}
            URL url=new URL(address);
            if(!"https".equals(url.getProtocol())||!"github.com".equals(url.getHost())||!url.getPath().startsWith(PREFIX)||!url.getPath().endsWith("/CourierHub.apk"))throw new SecurityException();
            if(!BUSY.compareAndSet(false,true))return;
            AtomicBoolean canceled=new AtomicBoolean();
            ProgressDialog dialog=new ProgressDialog(a);
            dialog.setTitle("Скачивание обновления");
            dialog.setMessage("Подключение к GitHub…");
            dialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
            dialog.setMax(100);
            dialog.setIndeterminate(true);
            dialog.setCancelable(false);
            dialog.setButton(DialogInterface.BUTTON_NEGATIVE,"Отмена",(d,w)->canceled.set(true));
            dialog.show();
            new Thread(()->{
                File target=file(a);
                File part=new File(a.getCacheDir(),"courier-update.part");
                String failure=null;
                try{
                    target.delete();part.delete();
                    HttpURLConnection conn=connect(url);
                    try{
                        long total=conn.getContentLengthLong(), received=0;
                        if(total>LIMIT)throw new IOException("APK слишком большой");
                        int last=-1;
                        try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(part)){
                            byte[] buffer=new byte[16384];int n;
                            while((n=in.read(buffer))!=-1){
                                if(canceled.get())throw new IOException("Отменено");
                                received+=n;if(received>LIMIT)throw new IOException("APK слишком большой");
                                out.write(buffer,0,n);
                                if(total>0){
                                    int percent=(int)Math.min(100,received*100/total);
                                    if(percent!=last){last=percent;a.runOnUiThread(()->{if(active(a)&&dialog.isShowing()){dialog.setIndeterminate(false);dialog.setMessage("Загрузка APK");dialog.setProgress(percent);}});}
                                }
                            }
                        }
                        if(total>0&&received!=total)throw new IOException("Загрузка не завершена");
                    }finally{conn.disconnect();}
                    if(canceled.get())throw new IOException("Отменено");
                    if(!part.renameTo(target))throw new IOException("Не удалось сохранить APK");
                    validate(a,target);
                }catch(Exception e){target.delete();failure=e instanceof SecurityException?e.getMessage():"Не удалось скачать или проверить APK. Попробуйте ещё раз.";}
                finally{part.delete();BUSY.set(false);}
                final String message=failure;
                a.runOnUiThread(()->{
                    if(!active(a))return;
                    if(dialog.isShowing())dialog.dismiss();
                    if(canceled.get())return;
                    if(message!=null)error(a,message);else ready(a);
                });
            },"CourierHub-update").start();
        }catch(Exception e){error(a,"Некорректная ссылка на официальный APK.");}
    }
    private static HttpURLConnection connect(URL u)throws IOException{
        for(int i=0;i<6;i++){
            String host=u.getHost().toLowerCase(Locale.ROOT);
            if(!"https".equals(u.getProtocol())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443)||!(host.equals("github.com")||host.equals("release-assets.githubusercontent.com")||host.equals("objects.githubusercontent.com")||host.equals("github-releases.githubusercontent.com")))throw new IOException("Недопустимый адрес");
            HttpURLConnection c=(HttpURLConnection)u.openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","CourierHub");
            int status=c.getResponseCode();
            if(status==200)return c;
            String next=c.getHeaderField("Location");c.disconnect();
            if(status<300||status>=400||next==null)throw new IOException("HTTP "+status);
            u=new URL(u,next);
        }
        throw new IOException("Слишком много перенаправлений");
    }
    private static long version(PackageInfo p){return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
    private static Signature[] signatures(PackageInfo p){return Build.VERSION.SDK_INT>=28?(p.signingInfo==null?null:p.signingInfo.getApkContentsSigners()):p.signatures;}
    private static void validate(Context c,File f)throws Exception{
        PackageManager pm=c.getPackageManager();
        int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
        PackageInfo local=pm.getPackageInfo(c.getPackageName(),flags);
        PackageInfo remote=pm.getPackageArchiveInfo(f.getAbsolutePath(),flags);
        if(remote==null||!c.getPackageName().equals(remote.packageName))throw new SecurityException("APK не соответствует Courier Hub.");
        if(version(remote)<=version(local))throw new SecurityException("Версия APK не новее установленной.");
        Signature[] old=signatures(local), next=signatures(remote);
        if(old==null||next==null||old.length==0||!new HashSet<>(Arrays.asList(old)).equals(new HashSet<>(Arrays.asList(next))))throw new SecurityException("Подпись APK отличается. Обновление заблокировано; данные приложения сохранены.");
    }
    private static void ready(Activity a){
        new AlertDialog.Builder(a).setTitle("Обновление скачано").setMessage("Подтвердите установку новой версии в системном окне Android.").setPositiveButton("Установить",(d,w)->install(a)).setNegativeButton("Позже",null).show();
    }
    static boolean resumeInstall(Activity a){
        if(!a.getSharedPreferences("updates",0).getBoolean("pending",false))return false;
        a.getSharedPreferences("updates",0).edit().remove("pending").apply();
        if(a.getPackageManager().canRequestPackageInstalls())install(a);
        else error(a,"Установка не разрешена системой. Обновление не установлено.");
        return true;
    }
    private static void install(Activity a){
        try{
            validate(a,file(a));
            if(!a.getPackageManager().canRequestPackageInstalls()){
                a.getSharedPreferences("updates",0).edit().putBoolean("pending",true).apply();
                a.startActivityForResult(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())),82);
                return;
            }
            Uri uri=Uri.parse("content://"+a.getPackageName()+".updates/CourierHub.apk");
            Intent i=new Intent(Intent.ACTION_INSTALL_PACKAGE,uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(i);
        }catch(Exception e){error(a,"Не удалось запустить системную установку. Проверьте подпись и настройки Android.");}
    }
    public static class ApkProvider extends ContentProvider{
        public boolean onCreate(){return true;}
        private File checked(Uri uri){
            if(!("/CourierHub.apk".equals(uri.getPath())))throw new SecurityException();
            return file(getContext());
        }
        public String getType(Uri uri){checked(uri);return "application/vnd.android.package-archive";}
        public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
            if(!"r".equals(mode))throw new SecurityException();
            return ParcelFileDescriptor.open(checked(uri),ParcelFileDescriptor.MODE_READ_ONLY);
        }
        public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
            File f=checked(uri);String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
            MatrixCursor c=new MatrixCursor(cols);Object[] values=new Object[cols.length];
            for(int i=0;i<cols.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))values[i]="CourierHub.apk";else if(OpenableColumns.SIZE.equals(cols[i]))values[i]=f.length();}
            c.addRow(values);return c;
        }
        public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
        public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
        public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    }
}
