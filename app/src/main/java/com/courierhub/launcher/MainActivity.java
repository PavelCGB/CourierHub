package com.courierhub.launcher;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import android.view.*;
import android.media.AudioManager;
import android.provider.Settings;
import java.util.*;
public class MainActivity extends Activity {
 LinearLayout root; android.content.SharedPreferences prefs;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("hub",0);draw();checkUpdate(false);}
 void draw(){getWindow().setStatusBarColor(0xff101216);getWindow().setNavigationBarColor(0xff101216);
 ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff101216);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(24),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
 label(root,"Courier Hub",32);label(root,"Рабочий экран",16);
 LinearLayout x=card(0xff173b29);label(x,"X5 Курьер",26);btn(x,"Открыть заказы",()->open("courier"));btn(x,"Выбрать приложение X5",()->choose("courier"));
 LinearLayout n=card(0xff20252c);label(n,"Навигация",24);label(n,prefs.getString("navName","Выберите навигатор"),16);btn(n,"Открыть навигатор",()->open("nav"));btn(n,"Выбрать навигатор",()->choose("nav"));
 LinearLayout m=card(0xff29262f);label(m,"Яндекс Музыка",24);btn(m,"Открыть музыку",()->open("music"));LinearLayout controls=new LinearLayout(this);m.addView(controls);btn(controls,"◀",()->media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));btn(controls,"▶ / II",()->media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));btn(controls,"▶▶",()->media(KeyEvent.KEYCODE_MEDIA_NEXT));btn(m,"Выбрать плеер",()->choose("music"));
 btn(root,"Проверить обновления",()->checkUpdate(true));btn(root,"Все приложения",()->choose("launch"));btn(root,"Настройки главного экрана",()->startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));}
 void label(LinearLayout p,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setPadding(0,dp(5),0,dp(5));p.addView(t);}
 LinearLayout card(int c){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(12),dp(16),dp(12));GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(24));l.setBackground(g);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(14);root.addView(l,lp);return l;}
 void btn(LinearLayout p,String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());p.addView(b);}
 void choose(String key){Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> a=getPackageManager().queryIntentActivities(i,0);a.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));ArrayList<ResolveInfo> items=new ArrayList<>();ArrayList<String> names=new ArrayList<>();for(ResolveInfo ri:a){if(!ri.activityInfo.packageName.equals(getPackageName())){items.add(ri);names.add(ri.loadLabel(getPackageManager()).toString());}}new AlertDialog.Builder(this).setTitle("Выберите приложение").setItems(names.toArray(new String[0]),(d,w)->{String pkg=items.get(w).activityInfo.packageName;if(key.equals("launch")){launch(pkg);return;}prefs.edit().putString(key,pkg).putString(key+"Name",names.get(w)).apply();draw();}).show();}
 void open(String key){String pkg=prefs.getString(key,"");if(pkg.isEmpty()){choose(key);return;}launch(pkg);}
 void launch(String pkg){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)startActivity(i);else Toast.makeText(this,"Приложение не найдено",Toast.LENGTH_SHORT).show();}
 void media(int code){AudioManager a=(AudioManager)getSystemService(AUDIO_SERVICE);a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,code));a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,code));}

 void releases(){try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/PavelCGB/CourierHub/releases")));}catch(Exception e){Toast.makeText(this,"Браузер недоступен",Toast.LENGTH_SHORT).show();}}
 void checkUpdate(boolean manual){
 new Thread(()->{
 try{
 java.net.HttpURLConnection conn=(java.net.HttpURLConnection)new java.net.URL("https://api.github.com/repos/PavelCGB/CourierHub/releases/latest").openConnection();
 conn.setConnectTimeout(5000);conn.setReadTimeout(5000);conn.setRequestProperty("Accept","application/vnd.github+json");conn.setRequestProperty("User-Agent","CourierHub");
 try{
 if(conn.getResponseCode()!=200)throw new java.io.IOException("Release unavailable");
 java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=conn.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){buf.write(b,0,n);if(buf.size()>1000000)throw new java.io.IOException("Response too large");}}
 org.json.JSONObject j=new org.json.JSONObject(buf.toString("UTF-8"));String tag=j.getString("tag_name");String local=getPackageManager().getPackageInfo(getPackageName(),0).versionName;
 if(!tag.matches("v?[0-9]+(\\.[0-9]+)*"))throw new java.io.IOException("Invalid version");
 boolean newer=isNewer(tag.replaceFirst("^v",""),local);
 runOnUiThread(()->{if(isFinishing()||isDestroyed())return;if(newer)new AlertDialog.Builder(this).setTitle("Доступно обновление "+tag).setMessage("Откройте официальный выпуск GitHub и установите подписанный APK.").setPositiveButton("Открыть", (d,w)->releases()).setNegativeButton("Позже",null).show();else if(manual)Toast.makeText(this,"Установлена актуальная версия",Toast.LENGTH_SHORT).show();});
 }finally{conn.disconnect();}
 }catch(Exception e){if(manual)runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Проверка обновлений").setMessage("Репозиторий закрытый или недоступен. Откройте выпуски в браузере с вашим аккаунтом GitHub.").setPositiveButton("Открыть GitHub",(d,w)->releases()).setNegativeButton("Отмена",null).show();});}
 }).start();}
 boolean isNewer(String remote,String local){String[] a=remote.split("\\."),b=local.split("\\.");for(int i=0;i<Math.max(a.length,b.length);i++){int x=i<a.length?Integer.parseInt(a[i]):0,y=i<b.length?Integer.parseInt(b[i]):0;if(x!=y)return x>y;}return false;}
}
