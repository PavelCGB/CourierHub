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
 @Override protected void onStart(){super.onStart();handler.removeCallbacks(tick);handler.post(tick);}
 @Override protected void onStop(){handler.removeCallbacks(tick);super.onStop();}
 LinearLayout root; android.content.SharedPreferences prefs;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("hub",0);draw();checkUpdate(false);}
 void draw(){
 getWindow().setStatusBarColor(0xff101216);getWindow().setNavigationBarColor(0xff101216);
 ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff101216);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(20),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
 LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);root.addView(header);LinearLayout titles=new LinearLayout(this);titles.setOrientation(1);header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));label(titles,"Courier Hub",30);label(titles,"Твой рабочий экран",14);pill(header,"⚙",0xff25282e,Color.WHITE,()->settings(),false);
 LinearLayout x=card(0xff173b29);heading(x,"X5","X5 Курьер","Работа с заказами",0xffa2e77d);pill(x,"Открыть заказы",0xffa2e77d,0xff142a1b,()->open("courier"),true);
 LinearLayout n=card(0xff20252c);heading(n,"➤","Навигация",prefs.getString("navName","Выберите навигатор"),0xffffda54);
 pill(n,"Открыть навигатор",0xff344052,Color.WHITE,()->open("nav"),true);
 pill(n,"Навигатор + панель Hub",0xff344052,Color.WHITE,()->openOverlay(),true);
 LinearLayout m=card(0xff29262f);heading(m,"♫","Яндекс Музыка","Текущий трек",0xffffdb4d);
 LinearLayout info=new LinearLayout(this);info.setGravity(Gravity.CENTER_VERTICAL);m.addView(info);
 art=new ImageView(this);art.setScaleType(ImageView.ScaleType.CENTER_CROP);art.setBackground(bg(0xff393640,16));art.setClipToOutline(true);info.addView(art,new LinearLayout.LayoutParams(dp(76),dp(76)));
 LinearLayout meta=new LinearLayout(this);meta.setOrientation(1);meta.setPadding(dp(12),0,0,0);info.addView(meta,new LinearLayout.LayoutParams(0,-2,1));
 trackTitle=new TextView(this);trackTitle.setTextColor(Color.WHITE);trackTitle.setTextSize(17);meta.addView(trackTitle);artist=new TextView(this);artist.setTextColor(0xffb7b2c2);meta.addView(artist);
 seek=new SeekBar(this);seek.setMax(1000);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffffdb4d));m.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){seeking=true;}public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStopTrackingTouch(SeekBar s){if(controller!=null&&duration>0)controller.getTransportControls().seekTo(duration*s.getProgress()/1000);seeking=false;}});
 times=new TextView(this);times.setTextColor(0xffb7b2c2);m.addView(times);
 LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);m.addView(controls);pill(controls,"|◀",0xff393640,Color.WHITE,()->media(KeyEvent.KEYCODE_MEDIA_PREVIOUS),false);pill(controls,"▶ / II",0xffffdb4d,0xff161616,()->media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),false);playButton=(TextView)controls.getChildAt(1);pill(controls,"▶|",0xff393640,Color.WHITE,()->media(KeyEvent.KEYCODE_MEDIA_NEXT),false);pill(m,"Открыть музыку",0xff393640,Color.WHITE,()->open("music"),true);
 pill(m,"Подключить музыкальную карточку",0xff393640,Color.WHITE,()->safeIntent(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)),true);
 refreshMedia();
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
 void media(int code){if(controller!=null){android.media.session.MediaController.TransportControls t=controller.getTransportControls();if(code==KeyEvent.KEYCODE_MEDIA_NEXT)t.skipToNext();else if(code==KeyEvent.KEYCODE_MEDIA_PREVIOUS)t.skipToPrevious();else if(controller.getPlaybackState()!=null&&controller.getPlaybackState().getState()==android.media.session.PlaybackState.STATE_PLAYING)t.pause();else t.play();return;}AudioManager a=(AudioManager)getSystemService(AUDIO_SERVICE);a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,code));a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,code));}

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

 void openOverlay(){String pkg=prefs.getString("nav","");if(pkg.isEmpty()){choose("nav");return;}if(!Settings.canDrawOverlays(this)){new AlertDialog.Builder(this).setTitle("Плавающая панель").setMessage("Разрешите Courier Hub отображаться поверх других приложений, затем вернитесь и снова нажмите кнопку. Панель можно закрыть крестиком.").setPositiveButton("Настройки",(d,w)->safeIntent(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())))).setNegativeButton("Отмена",null).show();return;}try{startForegroundService(new Intent(this,HubOverlay.class));open("nav");}catch(RuntimeException e){Toast.makeText(this,"Не удалось запустить панель",Toast.LENGTH_SHORT).show();}}
 void refreshMedia(){if(trackTitle==null)return;controller=null;try{android.media.session.MediaSessionManager manager=(android.media.session.MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);String pkg=prefs.getString("music","ru.yandex.music");for(android.media.session.MediaController mc:manager.getActiveSessions(new ComponentName(this,MediaAccess.class))){if(mc.getPackageName().equals(pkg)){controller=mc;break;}}}catch(SecurityException e){}
 if(controller==null){trackTitle.setText("Нет активного трека");artist.setText("Откройте музыку и подключите карточку");art.setImageDrawable(null);seek.setEnabled(false);if(!seeking)seek.setProgress(0);times.setText("");playButton.setText("▶");return;}
 android.media.MediaMetadata md=controller.getMetadata();android.media.session.PlaybackState state=controller.getPlaybackState();duration=md==null?0:md.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION);trackTitle.setText(md==null?"Яндекс Музыка":md.getString(android.media.MediaMetadata.METADATA_KEY_TITLE));artist.setText(md==null?"":md.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST));android.graphics.Bitmap cover=md==null?null:md.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART);if(cover==null&&md!=null)cover=md.getBitmap(android.media.MediaMetadata.METADATA_KEY_ART);art.setImageBitmap(cover);boolean playing=state!=null&&state.getState()==android.media.session.PlaybackState.STATE_PLAYING;playButton.setText(playing?"Ⅱ":"▶");long pos=state==null?0:state.getPosition();if(playing&&state.getLastPositionUpdateTime()>0)pos+=(long)((SystemClock.elapsedRealtime()-state.getLastPositionUpdateTime())*state.getPlaybackSpeed());pos=Math.max(0,Math.min(pos,Math.max(0,duration)));seek.setEnabled(duration>0&&state!=null&&(state.getActions()&android.media.session.PlaybackState.ACTION_SEEK_TO)!=0);if(!seeking)seek.setProgress(duration>0?(int)(pos*1000/duration):0);times.setText(formatTime(pos)+"  /  "+formatTime(duration));}
 String formatTime(long ms){long s=ms/1000;return String.format(java.util.Locale.US,"%d:%02d",s/60,s%60);}
}
