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
 void draw(){
 getWindow().setStatusBarColor(0xff101216);getWindow().setNavigationBarColor(0xff101216);
 ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff101216);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(20),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
 LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);root.addView(header);LinearLayout titles=new LinearLayout(this);titles.setOrientation(1);header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));label(titles,"Courier Hub",30);label(titles,"Твой рабочий экран",14);pill(header,"⚙",0xff25282e,Color.WHITE,()->settings(),false);
 LinearLayout x=card(0xff173b29);heading(x,"X5","X5 Курьер","Работа с заказами",0xffa2e77d);pill(x,"Открыть заказы",0xffa2e77d,0xff142a1b,()->open("courier"),true);
 LinearLayout n=card(0xff20252c);heading(n,"➤","Навигация",prefs.getString("navName","Выберите навигатор"),0xffffda54);
 View map=new View(this){protected void onDraw(android.graphics.Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(0xff303c38);canvas.drawRoundRect(0,0,w,h,dp(16),dp(16),p);canvas.save();android.graphics.Path clip=new android.graphics.Path();clip.addRoundRect(0,0,w,h,dp(16),dp(16),android.graphics.Path.Direction.CW);canvas.clipPath(clip);p.setColor(0xff505b56);p.setStrokeWidth(dp(8));for(int i=0;i<6;i++)canvas.drawLine(w*i/5,0,w*i/5-dp(24),h,p);for(int i=0;i<3;i++)canvas.drawLine(0,h*i/2,w,h*i/2-dp(12),p);p.setColor(0xff8ab4ff);p.setStrokeWidth(dp(5));p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);android.graphics.Path route=new android.graphics.Path();route.moveTo(w*.14f,h*.8f);route.lineTo(w*.24f,h*.5f);route.lineTo(w*.64f,h*.45f);route.lineTo(w*.72f,h*.15f);canvas.drawPath(route,p);p.setStyle(android.graphics.Paint.Style.FILL);canvas.drawCircle(w*.14f,h*.8f,dp(6),p);p.setColor(0xffffda54);canvas.drawCircle(w*.72f,h*.15f,dp(6),p);canvas.restore();}};n.addView(map,new LinearLayout.LayoutParams(-1,dp(100)));map.setContentDescription("Схематичная карта. Открыть навигатор");map.setOnClickListener(v->open("nav"));pill(n,"Открыть навигатор",0xff344052,Color.WHITE,()->open("nav"),true);
 LinearLayout m=card(0xff29262f);heading(m,"♫","Яндекс Музыка","Управление активным плеером",0xffffdb4d);LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);m.addView(controls);pill(controls,"|◀",0xff393640,Color.WHITE,()->media(KeyEvent.KEYCODE_MEDIA_PREVIOUS),false);pill(controls,"▶ / II",0xffffdb4d,0xff161616,()->media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),false);pill(controls,"▶|",0xff393640,Color.WHITE,()->media(KeyEvent.KEYCODE_MEDIA_NEXT),false);pill(m,"Открыть музыку",0xff393640,Color.WHITE,()->open("music"),true);
 LinearLayout dock=new LinearLayout(this);dock.setGravity(Gravity.CENTER);root.addView(dock);pill(dock,"☎",0xff252930,Color.WHITE,()->safeIntent(new Intent(Intent.ACTION_DIAL)),false);pill(dock,"▤",0xff252930,Color.WHITE,()->safeIntent(new Intent(Intent.ACTION_SENDTO,android.net.Uri.parse("sms:"))),false);pill(dock,"▣",0xff252930,Color.WHITE,()->safeIntent(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),false);pill(dock,"▦",0xff252930,Color.WHITE,()->choose("launch"),false);
 }
 void safeIntent(Intent i){try{startActivity(i);}catch(Exception e){Toast.makeText(this,"Приложение недоступно",Toast.LENGTH_SHORT).show();}}
 void settings(){String[] a={"Выбрать X5 Курьер","Выбрать навигатор","Выбрать музыку","Проверить обновления","Настройки главного экрана"};new AlertDialog.Builder(this).setTitle("Настройки").setItems(a,(d,w)->{switch(w){case 0:choose("courier");break;case 1:choose("nav");break;case 2:choose("music");break;case 3:checkUpdate(true);break;case 4:safeIntent(new Intent(Settings.ACTION_HOME_SETTINGS));}}).show();}
 void heading(LinearLayout p,String symbol,String title,String sub,int accent){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);p.addView(row);TextView icon=new TextView(this);icon.setText(symbol);icon.setTextSize(22);icon.setTextColor(0xff161616);icon.setGravity(Gravity.CENTER);icon.setBackground(bg(accent,16));row.addView(icon,new LinearLayout.LayoutParams(dp(48),dp(48)));LinearLayout t=new LinearLayout(this);t.setOrientation(1);t.setPadding(dp(12),0,0,dp(8));row.addView(t,new LinearLayout.LayoutParams(0,-2,1));label(t,title,20);label(t,sub,13);}
 GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 void pill(LinearLayout p,String s,int color,int fg,Runnable r,boolean wide){TextView b=new TextView(this);b.setText(s);b.setTextColor(fg);b.setTextSize(16);b.setGravity(Gravity.CENTER);b.setPadding(dp(10),dp(10),dp(10),dp(10));b.setBackground(bg(color,wide?18:24));b.setMinimumHeight(dp(48));b.setOnClickListener(v->r.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(wide?-1:dp(60),-2);lp.setMargins(dp(4),dp(8),dp(4),0);p.addView(b,lp);}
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
 runOnUiThread(()->{if(isFinishing()||isDestroyed())return;if(newer)new AlertDialog.Builder(this).setTitle("Доступно обновление "+tag).setMessage("Откройте официальный выпуск GitHub и установите подписанный APK.").setPositiveButton("Обновить", (d,w)->downloadRelease(j)).setNegativeButton("Позже",null).show();else if(manual)Toast.makeText(this,"Установлена актуальная версия",Toast.LENGTH_SHORT).show();});
 }finally{conn.disconnect();}
 }catch(Exception e){if(manual)runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Проверка обновлений").setMessage("Репозиторий закрытый или недоступен. Откройте выпуски в браузере с вашим аккаунтом GitHub.").setPositiveButton("Открыть GitHub",(d,w)->releases()).setNegativeButton("Отмена",null).show();});}
 }).start();}
 boolean isNewer(String remote,String local){String[] a=remote.split("\\."),b=local.split("\\.");for(int i=0;i<Math.max(a.length,b.length);i++){int x=i<a.length?Integer.parseInt(a[i]):0,y=i<b.length?Integer.parseInt(b[i]):0;if(x!=y)return x>y;}return false;}

 void downloadRelease(org.json.JSONObject j){try{org.json.JSONArray assets=j.getJSONArray("assets");for(int i=0;i<assets.length();i++){org.json.JSONObject a=assets.getJSONObject(i);if(!a.getString("name").equals("CourierHub.apk"))continue;String u=a.getString("browser_download_url");android.net.Uri uri=android.net.Uri.parse(u);if(!"https".equals(uri.getScheme())||!"github.com".equals(uri.getHost())||!uri.getPath().startsWith("/PavelCGB/CourierHub/releases/download/"))throw new SecurityException();safeIntent(new Intent(Intent.ACTION_VIEW,uri));return;}releases();}catch(Exception e){releases();}}
}
