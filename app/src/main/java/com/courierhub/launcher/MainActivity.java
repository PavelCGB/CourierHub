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
 android.media.session.MediaController controller;
 ImageView art; TextView trackTitle,artist,times,playButton; SeekBar seek; long duration; boolean seeking; Handler handler=new Handler(Looper.getMainLooper());
 Runnable tick=new Runnable(){public void run(){refreshMedia();handler.postDelayed(this,1000);}};
 @Override protected void onStart(){super.onStart();handler.removeCallbacks(tick);if(!prefs.getBoolean("media_suspended",false))handler.post(tick);}
 @Override protected void onStop(){handler.removeCallbacks(tick);super.onStop();}
 LinearLayout root; android.content.SharedPreferences prefs;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("hub",0);draw();if(!prefs.getBoolean("exit_pending",false)){MediaAccess.resume(this);handlePanelIntent(getIntent());}}
 void draw(){
 getWindow().setStatusBarColor(0xff101216);getWindow().setNavigationBarColor(0xff101216);
 ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff101216);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(20),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
 LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);root.addView(header);LinearLayout titles=new LinearLayout(this);titles.setOrientation(1);header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));label(titles,"Courier Hub Test",30);label(titles,"Твой рабочий экран",14);pill(header,"⚙",0xff25282e,Color.WHITE,()->settings(),false);
 if(!isHome()){LinearLayout setup=card(0xff202c42);label(setup,"Главный экран Samsung",18);pill(setup,"Сделать Courier Hub лаунчером",0xff83afff,0xff142339,()->requestHome(),true);}
 LinearLayout x=card(0xff173b29);heading(x,"X5","X5 Курьер","Работа с заказами",0xffa2e77d);pill(x,"Открыть заказы",0xffa2e77d,0xff142a1b,()->open("courier"),true);
 LinearLayout n=card(0xff20252c);heading(n,"➤","Навигация",prefs.getString("navName","Выберите навигатор"),0xffffda54);
 pill(n,"Открыть навигатор",0xff344052,Color.WHITE,()->open("nav"),true);
 pill(n,"Навигатор + панель Hub",0xff344052,Color.WHITE,()->openOverlay(),true);
 pill(n,"Настроить размер панели",0xff344052,Color.WHITE,()->panelSettings(),true);
 pill(n,"Выйти в стандартный интерфейс",0xff3d3035,Color.WHITE,()->exitDialog(),true);
 LinearLayout m=card(0xff29262f);heading(m,"♫","Яндекс Музыка","Текущий трек",0xffffdb4d);
 LinearLayout info=new LinearLayout(this);info.setGravity(Gravity.CENTER_VERTICAL);m.addView(info);
 art=new ImageView(this);art.setScaleType(ImageView.ScaleType.CENTER_CROP);art.setBackground(bg(0xff393640,16));art.setClipToOutline(true);info.addView(art,new LinearLayout.LayoutParams(dp(76),dp(76)));
 LinearLayout meta=new LinearLayout(this);meta.setOrientation(1);meta.setPadding(dp(12),0,0,0);info.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
 trackTitle=new TextView(this);trackTitle.setTextColor(Color.WHITE);trackTitle.setTextSize(17);meta.addView(trackTitle);artist=new TextView(this);artist.setTextColor(0xffb7b2c2);meta.addView(artist);
 seek=new SeekBar(this);seek.setMax(1000);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffffdb4d));m.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){seeking=true;}public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&duration>0)controller.getTransportControls().seekTo(duration*s.getProgress()/1000);seeking=false;}});
 times=new TextView(this);times.setTextColor(0xffb7b2c2);m.addView(times);
 LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);m.addView(controls);musicButton(controls,"⏮",false,()->media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));playButton=musicButton(controls,"▶",true,()->media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));musicButton(controls,"⏭",false,()->media(KeyEvent.KEYCODE_MEDIA_NEXT));pill(m,"Открыть музыку",0xff393640,Color.WHITE,()->open("music"),true);
 pill(m,"Подключить музыкальную карточку",0xff393640,Color.WHITE,()->safeIntent(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)),true);
 refreshMedia();
 LinearLayout dock=new LinearLayout(this);dock.setGravity(Gravity.CENTER);root.addView(dock);pill(dock,"☎",0xff252930,Color.WHITE,()->safeIntent(new Intent(Intent.ACTION_DIAL)),false);pill(dock,"▤",0xff252930,Color.WHITE,()->safeIntent(new Intent(Intent.ACTION_SENDTO,android.net.Uri.parse("sms:"))),false);pill(dock,"▣",0xff252930,Color.WHITE,()->safeIntent(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),false);pill(dock,"▦",0xff252930,Color.WHITE,()->appDrawer(),false);
 }
 void safeIntent(Intent i){try{startActivity(i);}catch(Exception e){Toast.makeText(this,"Приложение недоступно",Toast.LENGTH_SHORT).show();}}
 void settings(){String[] a={"Выбрать X5 Курьер","Выбрать навигатор","Выбрать музыку","Проверить обновления","Настройки главного экрана","Размер и свайпы панели","Выйти в стандартный интерфейс"};new AlertDialog.Builder(this).setTitle("Настройки").setItems(a,(d,w)->{switch(w){case 0:choose("courier");break;case 1:choose("nav");break;case 2:choose("music");break;case 3:Toast.makeText(this,"Тестовая версия: автообновления отключены",Toast.LENGTH_SHORT).show();break;case 4:requestHome();break;case 5:panelSettings();break;case 6:exitDialog();}}).show();}

 void handlePanelIntent(Intent i){if(i!=null&&"com.courierhub.PANEL_SETTINGS".equals(i.getAction())){i.setAction(null);panelSettings();}}
 void panelSettings(){
  LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(20),dp(10),dp(20),dp(10));
  TextView width=new TextView(this);width.setTextColor(Color.WHITE);body.addView(width);SeekBar w=new SeekBar(this);w.setMax(96);w.setProgress(Math.max(0,Math.min(96,prefs.getInt("music_width",100)-64)));body.addView(w);
  TextView preview=new TextView(this);preview.setText("♫  ←  →");preview.setGravity(Gravity.CENTER);preview.setTextColor(0xffffdb4d);preview.setBackground(bg(0xff393640,14));body.addView(preview,new LinearLayout.LayoutParams(dp(100),dp(44)));
  TextView sensitivity=new TextView(this);sensitivity.setTextColor(Color.WHITE);body.addView(sensitivity);SeekBar s=new SeekBar(this);s.setMax(24);s.setProgress(Math.max(0,Math.min(24,prefs.getInt("swipe_threshold",24)-16)));body.addView(s);
  Runnable update=()->{int value=64+w.getProgress();width.setText("Ширина музыкальной зоны: "+value+" dp");preview.getLayoutParams().width=dp(value);preview.requestLayout();sensitivity.setText("Минимальный свайп: "+(16+s.getProgress())+" dp");};
  SeekBar.OnSeekBarChangeListener change=new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int v,boolean user){update.run();}};w.setOnSeekBarChangeListener(change);s.setOnSeekBarChangeListener(change);update.run();
  label(body,"Ширина ограничивается размером экрана. Настройки применяются к открытой панели.",13);
  new AlertDialog.Builder(this).setTitle("Размер и свайпы панели").setView(body).setPositiveButton("Сохранить",(d,k)->prefs.edit().putInt("music_width",64+w.getProgress()).putInt("swipe_threshold",16+s.getProgress()).apply()).setNeutralButton("Выход из Hub",(d,k)->exitDialog()).setNegativeButton("Отмена",null).show();
 }
 void exitDialog(){new AlertDialog.Builder(this).setTitle("Выйти из Courier Hub?").setMessage("Плавающая панель и управление музыкой будут остановлены. Если Hub выбран домашним экраном, Android предложит выбрать стандартный лаунчер (на Samsung — One UI Home). Другие приложения останутся открытыми.").setPositiveButton("Выйти",(d,w)->exitHub()).setNegativeButton("Отмена",null).show();}
 boolean courierHome(){Intent h=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);ResolveInfo ri=getPackageManager().resolveActivity(h,PackageManager.MATCH_DEFAULT_ONLY);return isHome()||(ri!=null&&ri.activityInfo!=null&&ri.activityInfo.packageName.startsWith("com.courierhub.launcher"));}
 void exitHub(){stopService(new Intent(this,HubOverlay.class));handler.removeCallbacks(tick);MediaAccess.suspend(this);
  if(courierHome()){prefs.edit().putBoolean("exit_pending",true).apply();try{startActivityForResult(new Intent(Settings.ACTION_HOME_SETTINGS),83);return;}catch(RuntimeException e){prefs.edit().remove("exit_pending").apply();Toast.makeText(this,"Откройте настройки домашнего экрана Android",Toast.LENGTH_LONG).show();finishAndRemoveTask();return;}}
  finishExit();
 }
 void finishExit(){prefs.edit().remove("exit_pending").apply();if(courierHome()){Toast.makeText(this,"Панель остановлена. Для выхода выберите другой домашний экран.",Toast.LENGTH_LONG).show();return;}Intent h=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(h);}catch(RuntimeException ignored){}finishAndRemoveTask();}

 void heading(LinearLayout p,String symbol,String title,String sub,int accent){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);p.addView(row);TextView icon=new TextView(this);icon.setText(symbol);icon.setTextSize(22);icon.setTextColor(0xff161616);icon.setGravity(Gravity.CENTER);icon.setBackground(bg(accent,16));row.addView(icon,new LinearLayout.LayoutParams(dp(48),dp(48)));LinearLayout t=new LinearLayout(this);t.setOrientation(1);t.setPadding(dp(12),0,0,dp(8));row.addView(t,new LinearLayout.LayoutParams(0,-2,1));label(t,title,20);label(t,sub,13);}
 GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 void pill(LinearLayout p,String s,int color,int fg,Runnable r,boolean wide){TextView b=new TextView(this);b.setText(s);b.setTextColor(fg);b.setTextSize(16);b.setGravity(Gravity.CENTER);b.setPadding(dp(10),dp(10),dp(10),dp(10));b.setBackground(bg(color,wide?18:24));b.setMinimumHeight(dp(48));b.setOnClickListener(v->r.run());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(wide?-1:dp(60),-2);lp.setMargins(dp(4),dp(8),dp(4),0);p.addView(b,lp);}
 void label(LinearLayout p,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setPadding(0,dp(5),0,dp(5));p.addView(t);}
 LinearLayout card(int c){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(12),dp(16),dp(12));GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(24));l.setBackground(g);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(14);root.addView(l,lp);return l;}
 void btn(LinearLayout p,String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());p.addView(b);}
 void choose(String key){Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> a=getPackageManager().queryIntentActivities(i,0);a.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));ArrayList<ResolveInfo> items=new ArrayList<>();ArrayList<String> names=new ArrayList<>();for(ResolveInfo ri:a){if(!ri.activityInfo.packageName.equals(getPackageName())){items.add(ri);names.add(ri.loadLabel(getPackageManager()).toString());}}new AlertDialog.Builder(this).setTitle("Выберите приложение").setItems(names.toArray(new String[0]),(d,w)->{String pkg=items.get(w).activityInfo.packageName;if(key.equals("launch")){launch(pkg);return;}prefs.edit().putString(key,pkg).putString(key+"Name",names.get(w)).apply();draw();}).show();}
 void open(String key){String pkg=prefs.getString(key,"music".equals(key)?"ru.yandex.music":"");if(pkg.isEmpty()){choose(key);return;}launch(pkg);}
 void launch(String pkg){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)safeIntent(i);else Toast.makeText(this,"Приложение не найдено",Toast.LENGTH_SHORT).show();}
 void media(int code){if(!MusicBridge.send(this,code)){Toast.makeText(this,MusicBridge.permitted(this)?"Откройте Яндекс Музыку и запустите трек":"Подключите музыкальную карточку в настройках",Toast.LENGTH_SHORT).show();}}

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
 runOnUiThread(()->{if(isFinishing()||isDestroyed())return;if(newer)new AlertDialog.Builder(this).setTitle("Доступно обновление "+tag).setMessage("Скачайте новую версию прямо в Courier Hub. После загрузки подтвердите установку Android.").setPositiveButton("Обновить", (d,w)->downloadRelease(j)).setNegativeButton("Позже",null).show();else if(manual)Toast.makeText(this,"Установлена актуальная версия",Toast.LENGTH_SHORT).show();});
 }finally{conn.disconnect();}
 }catch(Exception e){if(manual)runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Проверка обновлений").setMessage("Не удалось получить стабильный релиз GitHub. Проверьте интернет или повторите позже.").setPositiveButton("OK",null).show();});}
 }).start();}
 boolean isNewer(String remote,String local){String[] a=remote.split("\\."),b=local.split("\\.");for(int i=0;i<Math.max(a.length,b.length);i++){int x=i<a.length?Integer.parseInt(a[i]):0,y=i<b.length?Integer.parseInt(b[i]):0;if(x!=y)return x>y;}return false;}

 void downloadRelease(org.json.JSONObject j){Updater.start(this,j);}

 void openOverlay(){String pkg=prefs.getString("nav","");if(pkg.isEmpty()){choose("nav");return;}if(!Settings.canDrawOverlays(this)){new AlertDialog.Builder(this).setTitle("Плавающая панель").setMessage("Разрешите Courier Hub отображаться поверх других приложений, затем вернитесь и снова нажмите кнопку. Панель можно закрыть долгим нажатием на три точки. Используйте её только на остановке.").setPositiveButton("Настройки",(d,w)->safeIntent(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())))).setNegativeButton("Отмена",null).show();return;}try{MediaAccess.resume(this);handler.removeCallbacks(tick);handler.post(tick);startForegroundService(new Intent(this,HubOverlay.class));open("nav");}catch(RuntimeException e){Toast.makeText(this,"Не удалось запустить панель",Toast.LENGTH_SHORT).show();}}
 void refreshMedia(){if(trackTitle==null)return;controller=MusicBridge.find(this);
 if(controller==null){trackTitle.setText(MusicBridge.title(this,null));artist.setText(MusicBridge.permitted(this)?"Откройте музыку и запустите трек":"Подключите доступ к уведомлениям");art.setImageDrawable(MusicBridge.artwork(this,null));seek.setEnabled(false);if(!seeking)seek.setProgress(0);times.setText("");playButton.setText("▶");return;}
 android.media.MediaMetadata md=controller.getMetadata();android.media.session.PlaybackState state=controller.getPlaybackState();duration=md==null?0:md.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION);trackTitle.setText(MusicBridge.title(this,md));artist.setText(MusicBridge.artist(this,md));art.setImageDrawable(MusicBridge.artwork(this,md));boolean playing=state!=null&&state.getState()==android.media.session.PlaybackState.STATE_PLAYING;playButton.setText(playing?"Ⅱ":"▶");long pos=state==null?0:state.getPosition();if(playing&&state.getLastPositionUpdateTime()>0)pos+=(long)((SystemClock.elapsedRealtime()-state.getLastPositionUpdateTime())*state.getPlaybackSpeed());pos=Math.max(0,Math.min(pos,Math.max(0,duration)));seek.setEnabled(duration>0&&state!=null&&(state.getActions()&android.media.session.PlaybackState.ACTION_SEEK_TO)!=0);if(!seeking)seek.setProgress(duration>0?(int)(pos*1000/duration):0);times.setText(formatTime(pos)+"  /  "+formatTime(duration));}
 String formatTime(long ms){long s=ms/1000;return String.format(java.util.Locale.US,"%d:%02d",s/60,s%60);}

 private TextView musicButton(LinearLayout row,String symbol,boolean primary,Runnable action){TextView v=new TextView(this);v.setText(symbol);v.setTextSize(primary?26:23);v.setGravity(Gravity.CENTER);v.setTextColor(primary?0xff171717:0xfff1eff5);GradientDrawable d=new GradientDrawable();d.setShape(GradientDrawable.OVAL);d.setColor(primary?0xffffdb4d:0xff393640);v.setBackground(d);int size=dp(primary?60:46);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(size,size);p.setMargins(dp(10),dp(6),dp(10),dp(6));row.addView(v,p);v.setOnClickListener(w->action.run());return v;}

 boolean isHome(){if(Build.VERSION.SDK_INT>=29){android.app.role.RoleManager rm=getSystemService(android.app.role.RoleManager.class);if(rm!=null&&rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME))return rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME);}Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);ResolveInfo ri=getPackageManager().resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY);return ri!=null&&ri.activityInfo!=null&&getPackageName().equals(ri.activityInfo.packageName);}
 void requestHome(){if(Build.VERSION.SDK_INT>=29){android.app.role.RoleManager rm=getSystemService(android.app.role.RoleManager.class);if(rm!=null&&rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)&&!rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)){try{startActivityForResult(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME),71);return;}catch(RuntimeException ignored){}}}safeIntent(new Intent(Settings.ACTION_HOME_SETTINGS));}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==71)draw();if(request==82)Updater.resumeInstall(this);if(request==83)finishExit();}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);draw();if(!prefs.getBoolean("exit_pending",false)){MediaAccess.resume(this);handlePanelIntent(i);}}
 void appDrawer(){
  Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> apps=getPackageManager().queryIntentActivities(intent,0);apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
  LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(16),dp(8),dp(16),dp(12));EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Поиск приложений");body.addView(search);
  ScrollView sc=new ScrollView(this);LinearLayout grid=new LinearLayout(this);grid.setOrientation(1);sc.addView(grid);body.addView(sc,new LinearLayout.LayoutParams(-1,dp(360)));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Все приложения").setView(body).setNegativeButton("Закрыть",null).create();
  Runnable filter=()->{grid.removeAllViews();String q=search.getText().toString().toLowerCase(Locale.ROOT).trim();LinearLayout row=null;int count=0;for(ResolveInfo ri:apps){if(ri.activityInfo==null||getPackageName().equals(ri.activityInfo.packageName))continue;String name=ri.loadLabel(getPackageManager()).toString();if(!name.toLowerCase(Locale.ROOT).contains(q))continue;if(count%4==0){row=new LinearLayout(this);grid.addView(row,new LinearLayout.LayoutParams(-1,-2));}count++;LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setGravity(Gravity.CENTER_HORIZONTAL);tile.setPadding(dp(3),dp(12),dp(3),dp(8));row.addView(tile,new LinearLayout.LayoutParams(0,-2,1));ImageView icon=new ImageView(this);icon.setImageDrawable(ri.loadIcon(getPackageManager()));tile.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(44)));TextView title=new TextView(this);title.setText(name);title.setTextColor(Color.WHITE);title.setTextSize(11);title.setGravity(Gravity.CENTER);title.setMaxLines(2);tile.addView(title,new LinearLayout.LayoutParams(-1,dp(36)));tile.setOnClickListener(v->{dialog.dismiss();Intent launch=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(new ComponentName(ri.activityInfo.packageName,ri.activityInfo.name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);safeIntent(launch);});}if(row!=null&&count%4!=0){for(int n=count%4;n<4;n++)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));}if(count==0)label(grid,"Ничего не найдено",16);};
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){filter.run();}public void afterTextChanged(android.text.Editable e){}});filter.run();dialog.show();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);grid.requestFocus();
 }
}
