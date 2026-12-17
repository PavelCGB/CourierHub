package com.courierhub.launcher;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.ColorStateList;
import android.os.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.*;
import android.view.*;
import android.provider.Settings;
import java.util.*;
public class MainActivity extends Activity {
 android.media.session.MediaController controller;
 ImageView art; TextView trackTitle,artist,times,playButton; SeekBar seek; long duration; boolean seeking; Handler handler=new Handler(Looper.getMainLooper());
 Runnable tick=new Runnable(){public void run(){refreshMedia();handler.postDelayed(this,1000);}};
 @Override protected void onStart(){super.onStart();handler.removeCallbacks(tick);if(!prefs.getBoolean("media_suspended",false))handler.post(tick);}
 @Override protected void onStop(){handler.removeCallbacks(tick);super.onStop();}
 private boolean resumed;
 private Dialog updateDialog;
 @Override protected void onResume() {
  super.onResume();
  resumed = true;
  if (!prefs.getBoolean("exit_pending", false)) Updater.check(this, false);
 }
 @Override protected void onPause() {
  resumed = false;
  super.onPause();
 }
 @Override protected void onDestroy() {
  if (updateDialog != null) updateDialog.dismiss();
  super.onDestroy();
 }
 boolean updateUiVisible() {
  return resumed && !isFinishing() && !isDestroyed() && !prefs.getBoolean("exit_pending", false);
 }
 void showUpdateDialog(Dialog dialog) {
  if (updateDialog != null) updateDialog.dismiss();
  updateDialog = dialog;
  dialog.show();
 }
 SharedPreferences prefs;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("hub",0);draw();if(!prefs.getBoolean("exit_pending",false)){MediaAccess.resume(this);handlePanelIntent(getIntent());}}
 void draw() {
  int background = 0xff101620;
  getWindow().setStatusBarColor(background);
  getWindow().setNavigationBarColor(background);
  ScrollView scroll = new ScrollView(this);
  scroll.setFillViewport(true);
  scroll.setBackgroundColor(background);
  LinearLayout root = new LinearLayout(this);
  root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(16), dp(10), dp(16), dp(20));
  scroll.addView(root);
  setContentView(scroll);

  LinearLayout header = new LinearLayout(this);
  header.setGravity(Gravity.CENTER_VERTICAL);
  root.addView(header);
  ImageView icon = new ImageView(this);
  icon.setImageResource(R.drawable.ic_launcher);
  icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  header.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));
  TextView title = new TextView(this);
  title.setText(R.string.app_name);
  title.setTextColor(Color.WHITE);
  title.setTextSize(25);
  title.setTypeface(null, android.graphics.Typeface.BOLD);
  title.setPadding(dp(12), 0, dp(8), 0);
  header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
  action(header, "Настройки", 0xff26364b, Color.WHITE, this::settings,
      new LinearLayout.LayoutParams(-2, -2));

  addDock(root);
  if (!isHome()) {
   LinearLayout setup = card(root, 0xff24344b);
   pill(setup, "Сделать главным экраном", 0xff24344b, 0xffd5e5f9, this::requestHome);
  }

  if (getResources().getConfiguration().screenWidthDp >= 620) {
   LinearLayout workspace = new LinearLayout(this);
   root.addView(workspace, new LinearLayout.LayoutParams(-1, -2));
   LinearLayout work = new LinearLayout(this);
   work.setOrientation(LinearLayout.VERTICAL);
   workspace.addView(work, new LinearLayout.LayoutParams(0, -2, 1));
   LinearLayout media = new LinearLayout(this);
   media.setOrientation(LinearLayout.VERTICAL);
   LinearLayout.LayoutParams mediaParams = new LinearLayout.LayoutParams(0, -2, 1);
   mediaParams.setMarginStart(dp(14));
   workspace.addView(media, mediaParams);
   addWorkCards(work, true);
   addMusicCard(media, true);
  } else {
   addWorkCards(root, false);
   addMusicCard(root, false);
  }
 }

 private void addWorkCards(LinearLayout parent, boolean wide) {
  LinearLayout orders = card(parent, 0xff182d29);
  heading(orders, "X5", "Заказы", prefs.getString("courierName", "X5 Курьер"), 0xffb3e992, wide);
  pill(orders, "Открыть заказы", 0xffb3e992, 0xff142b21, () -> open("courier"));

  LinearLayout navigation = card(parent, 0xff1a2a3e);
  heading(navigation, "➤", "Навигация", prefs.getString("navName", "Выберите навигатор"), 0xff9ecbff, wide);
  if (wide) {
   LinearLayout actions = new LinearLayout(this);
   LinearLayout.LayoutParams row = new LinearLayout.LayoutParams(-1, -2);
   row.topMargin = dp(6);
   navigation.addView(actions, row);
   action(actions, "Навигатор", 0xff9ecbff, 0xff14263a, () -> open("nav"), new LinearLayout.LayoutParams(0, -2, 1));
   LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, -2, 1);
   second.setMarginStart(dp(6));
   action(actions, "С мини-плеером", 0xff304763, Color.WHITE, this::openOverlay, second);
  } else {
   pill(navigation, "Открыть навигатор", 0xff9ecbff, 0xff14263a, () -> open("nav"));
   pill(navigation, "Навигатор с мини-плеером", 0xff304763, Color.WHITE, this::openOverlay);
  }
 }

 private void addDock(LinearLayout parent) {
  LinearLayout dock = new LinearLayout(this);
  LinearLayout.LayoutParams dockParams = new LinearLayout.LayoutParams(-1, -2);
  dockParams.topMargin = dp(12);
  parent.addView(dock, dockParams);
  dockAction(dock, "Все", "Все приложения", this::appDrawer);
  dockAction(dock, "Звонок", "Набрать номер", () -> safeIntent(new Intent(Intent.ACTION_DIAL)));
  dockAction(dock, "SMS", "Отправить SMS",
      () -> safeIntent(new Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("sms:"))));
  dockAction(dock, "Камера", "Открыть камеру",
      () -> safeIntent(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));
 }

 private void dockAction(LinearLayout dock, String text, String description, Runnable callback) {
  LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
  if (dock.getChildCount() != 0) params.setMarginStart(dp(6));
  Button button = action(dock, text, 0xff26364b, Color.WHITE, callback, params);
  button.setContentDescription(description);
 }

 private void addMusicCard(LinearLayout parent, boolean wide) {
 LinearLayout m=card(parent,0xff282634);heading(m,"♫","Музыка",prefs.getString("musicName","Яндекс Музыка"),0xffffdb75,wide);
 LinearLayout info=new LinearLayout(this);info.setGravity(Gravity.CENTER_VERTICAL);m.addView(info);
 art=new ImageView(this);art.setScaleType(ImageView.ScaleType.CENTER_CROP);art.setBackground(bg(0xff393640,16));art.setClipToOutline(true);info.addView(art,new LinearLayout.LayoutParams(dp(64),dp(64)));
 LinearLayout meta=new LinearLayout(this);meta.setOrientation(1);meta.setPadding(dp(12),0,0,0);info.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
 trackTitle=new TextView(this);trackTitle.setTextColor(Color.WHITE);trackTitle.setTextSize(17);meta.addView(trackTitle);artist=new TextView(this);artist.setTextColor(0xffb7b2c2);meta.addView(artist);
 LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);m.addView(controls);musicButton(controls,"⏮",false,()->media(KeyEvent.KEYCODE_MEDIA_PREVIOUS)).setContentDescription("Предыдущий трек");playButton=musicButton(controls,"▶",true,()->media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));musicButton(controls,"⏭",false,()->media(KeyEvent.KEYCODE_MEDIA_NEXT)).setContentDescription("Следующий трек");
 seek=new SeekBar(this);seek.setMax(1000);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffffdb4d));m.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){seeking=true;}public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&duration>0)controller.getTransportControls().seekTo(duration*s.getProgress()/1000);seeking=false;}});
 times=new TextView(this);times.setTextColor(0xffb7b2c2);m.addView(times);
 pill(m,"Открыть музыку",0xff393640,Color.WHITE,()->open("music"));
 pill(m,"Доступ к уведомлениям",0xff393640,Color.WHITE,()->safeIntent(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
 refreshMedia();
 }
 void safeIntent(Intent i){try{startActivity(i);}catch(Exception e){Toast.makeText(this,"Приложение недоступно",Toast.LENGTH_SHORT).show();}}
 void settings(){String[] a={"Выбрать X5 Курьер","Выбрать навигатор","Выбрать музыку","Проверить обновления","Настройки главного экрана","Размер и свайпы панели","Выйти в стандартный интерфейс"};new AlertDialog.Builder(this).setTitle("Настройки").setItems(a,(d,w)->{switch(w){case 0:choose("courier");break;case 1:choose("nav");break;case 2:choose("music");break;case 3:Updater.check(this,true);break;case 4:requestHome();break;case 5:panelSettings();break;case 6:exitDialog();}}).show();}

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
 void exitDialog(){new AlertDialog.Builder(this).setTitle("Выйти из Курьер ОС?").setMessage("Плавающая панель и управление музыкой будут остановлены. Если Курьер ОС выбран главным экраном, Android откроет выбор домашнего приложения.").setPositiveButton("Выйти",(d,w)->exitHub()).setNegativeButton("Отмена",null).show();}
 boolean courierHome(){Intent h=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);ResolveInfo ri=getPackageManager().resolveActivity(h,PackageManager.MATCH_DEFAULT_ONLY);return isHome()||(ri!=null&&ri.activityInfo!=null&&ri.activityInfo.packageName.startsWith("com.courierhub.launcher"));}
 void exitHub(){stopService(new Intent(this,HubOverlay.class));handler.removeCallbacks(tick);MediaAccess.suspend(this);
  if(courierHome()){prefs.edit().putBoolean("exit_pending",true).apply();try{startActivityForResult(new Intent(Settings.ACTION_HOME_SETTINGS),83);return;}catch(RuntimeException e){prefs.edit().remove("exit_pending").apply();Toast.makeText(this,"Откройте настройки домашнего экрана Android",Toast.LENGTH_LONG).show();finishAndRemoveTask();return;}}
  finishExit();
 }
 void finishExit(){prefs.edit().remove("exit_pending").apply();if(courierHome()){Toast.makeText(this,"Панель остановлена. Для выхода выберите другой домашний экран.",Toast.LENGTH_LONG).show();return;}Intent h=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(h);}catch(RuntimeException ignored){}finishAndRemoveTask();}

 private void heading(LinearLayout parent, String symbol, String title, String subtitle, int accent, boolean compact) {
  LinearLayout row = new LinearLayout(this);
  row.setGravity(Gravity.CENTER_VERTICAL);
  parent.addView(row);
  if (compact) {
   TextView section = new TextView(this);
   section.setText(title);
   section.setTextSize(19);
   section.setTextColor(accent);
   row.addView(section, new LinearLayout.LayoutParams(-2, -2));
   TextView app = new TextView(this);
   app.setText(subtitle);
   app.setTextColor(0xffd0d7e1);
   app.setTextSize(12);
   app.setSingleLine(true);
   app.setEllipsize(android.text.TextUtils.TruncateAt.END);
   app.setGravity(Gravity.END);
   app.setPadding(dp(8), 0, 0, 0);
   row.addView(app, new LinearLayout.LayoutParams(0, -2, 1));
   return;
  }
  TextView icon = new TextView(this);
  icon.setText(symbol);
  icon.setTextSize(22);
  icon.setTextColor(0xff161616);
  icon.setGravity(Gravity.CENTER);
  icon.setBackground(bg(accent,16));
  row.addView(icon, new LinearLayout.LayoutParams(dp(48),dp(48)));
  LinearLayout text = new LinearLayout(this);
  text.setOrientation(LinearLayout.VERTICAL);
  text.setPadding(dp(12),0,0,dp(8));
  row.addView(text,new LinearLayout.LayoutParams(0,-2,1));
  label(text,title,20);
  label(text,subtitle,13);
 }
 GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 private Button action(LinearLayout parent, String text, int color, int foreground,
     Runnable callback, LinearLayout.LayoutParams params) {
  Button button = new Button(this);
  button.setText(text);
  button.setTextColor(foreground);
  button.setTextSize(14);
  button.setAllCaps(false);
  button.setLetterSpacing(0);
  button.setMinimumWidth(0);
  button.setMinimumHeight(dp(48));
  button.setPadding(dp(8), dp(6), dp(8), dp(6));
  button.setBackgroundTintList(null);
  button.setStateListAnimator(null);
  button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40ffffff), bg(color, 14), null));
  button.setOnClickListener(view -> callback.run());
  parent.addView(button, params);
  return button;
 }
 private void pill(LinearLayout parent, String text, int color, int foreground, Runnable callback) {
  LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
  params.topMargin = dp(6);
  action(parent, text, color, foreground, callback, params);
 }
 void label(LinearLayout p,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setPadding(0,dp(5),0,dp(5));p.addView(t);}
 private LinearLayout card(LinearLayout parent,int color){LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(10),dp(14),dp(12));card.setBackground(bg(color,20));LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=dp(12);parent.addView(card,params);return card;}
 void choose(String key){Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> a=getPackageManager().queryIntentActivities(i,0);a.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));ArrayList<ResolveInfo> items=new ArrayList<>();ArrayList<String> names=new ArrayList<>();for(ResolveInfo ri:a){if(!ri.activityInfo.packageName.equals(getPackageName())){items.add(ri);names.add(ri.loadLabel(getPackageManager()).toString());}}new AlertDialog.Builder(this).setTitle("Выберите приложение").setItems(names.toArray(new String[0]),(d,w)->{String pkg=items.get(w).activityInfo.packageName;if(key.equals("launch")){launch(pkg);return;}prefs.edit().putString(key,pkg).putString(key+"Name",names.get(w)).apply();draw();}).show();}
 private Intent shortcutIntent(String key) {
  String pkg = prefs.getString(key, "music".equals(key) ? "ru.yandex.music" : "");
  return pkg.isEmpty() ? null : getPackageManager().getLaunchIntentForPackage(pkg);
 }
 void open(String key) {
  Intent shortcut = shortcutIntent(key);
  if (shortcut == null) choose(key);
  else safeIntent(shortcut);
 }
 void launch(String pkg){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)safeIntent(i);else Toast.makeText(this,"Приложение не найдено",Toast.LENGTH_SHORT).show();}
 void media(int code){if(!MusicBridge.send(this,code)){Toast.makeText(this,MusicBridge.permitted(this)?"Откройте Яндекс Музыку и запустите трек":"Подключите музыкальную карточку в настройках",Toast.LENGTH_SHORT).show();}}

 void openOverlay(){Intent nav=shortcutIntent("nav");if(nav==null){choose("nav");return;}if(!Settings.canDrawOverlays(this)){new AlertDialog.Builder(this).setTitle("Плавающая панель").setMessage("Разрешите Курьер ОС отображаться поверх других приложений, затем вернитесь и снова нажмите кнопку. Панель можно закрыть долгим нажатием на три точки. Используйте её только на остановке.").setPositiveButton("Настройки",(d,w)->safeIntent(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())))).setNegativeButton("Отмена",null).show();return;}try{MediaAccess.resume(this);handler.removeCallbacks(tick);handler.post(tick);startForegroundService(new Intent(this,HubOverlay.class));safeIntent(nav);}catch(RuntimeException e){Toast.makeText(this,"Не удалось запустить панель",Toast.LENGTH_SHORT).show();}}
 void refreshMedia(){if(trackTitle==null)return;controller=MusicBridge.find(this);
 if(controller==null){trackTitle.setText(MusicBridge.title(this,null));artist.setText(MusicBridge.permitted(this)?"Откройте музыку и запустите трек":"Подключите доступ к уведомлениям");art.setImageDrawable(MusicBridge.artwork(this,null));seek.setEnabled(false);if(!seeking)seek.setProgress(0);times.setText("");playButton.setText("▶");playButton.setContentDescription("Воспроизвести");return;}
 android.media.MediaMetadata md=controller.getMetadata();android.media.session.PlaybackState state=controller.getPlaybackState();duration=md==null?0:md.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION);trackTitle.setText(MusicBridge.title(this,md));artist.setText(MusicBridge.artist(this,md));art.setImageDrawable(MusicBridge.artwork(this,md));boolean playing=state!=null&&state.getState()==android.media.session.PlaybackState.STATE_PLAYING;playButton.setText(playing?"Ⅱ":"▶");playButton.setContentDescription(playing?"Пауза":"Воспроизвести");long pos=state==null?0:state.getPosition();if(playing&&state.getLastPositionUpdateTime()>0)pos+=(long)((SystemClock.elapsedRealtime()-state.getLastPositionUpdateTime())*state.getPlaybackSpeed());pos=Math.max(0,Math.min(pos,Math.max(0,duration)));seek.setEnabled(duration>0&&state!=null&&(state.getActions()&android.media.session.PlaybackState.ACTION_SEEK_TO)!=0);if(!seeking)seek.setProgress(duration>0?(int)(pos*1000/duration):0);times.setText(formatTime(pos)+"  /  "+formatTime(duration));}
 String formatTime(long ms){long s=ms/1000;return String.format(java.util.Locale.US,"%d:%02d",s/60,s%60);}

 private TextView musicButton(LinearLayout row,String symbol,boolean primary,Runnable action){TextView v=new TextView(this);v.setText(symbol);v.setTextSize(primary?26:23);v.setGravity(Gravity.CENTER);v.setTextColor(primary?0xff171717:0xfff1eff5);GradientDrawable d=new GradientDrawable();d.setShape(GradientDrawable.OVAL);d.setColor(primary?0xffffdb4d:0xff393640);v.setBackground(d);int size=dp(primary?60:46);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(size,size);p.setMargins(dp(10),dp(6),dp(10),dp(6));row.addView(v,p);v.setOnClickListener(w->action.run());return v;}

 boolean isHome(){if(Build.VERSION.SDK_INT>=29){android.app.role.RoleManager rm=getSystemService(android.app.role.RoleManager.class);if(rm!=null&&rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME))return rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME);}Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);ResolveInfo ri=getPackageManager().resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY);return ri!=null&&ri.activityInfo!=null&&getPackageName().equals(ri.activityInfo.packageName);}
 void requestHome(){if(Build.VERSION.SDK_INT>=29){android.app.role.RoleManager rm=getSystemService(android.app.role.RoleManager.class);if(rm!=null&&rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)&&!rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)){try{startActivityForResult(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME),71);return;}catch(RuntimeException ignored){}}}safeIntent(new Intent(Settings.ACTION_HOME_SETTINGS));}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==71)draw();if(request==Updater.INSTALL_PERMISSION_REQUEST)Updater.resumeInstall(this);if(request==83)finishExit();}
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
