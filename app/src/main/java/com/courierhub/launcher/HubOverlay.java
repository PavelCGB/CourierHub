package com.courierhub.launcher;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public class HubOverlay extends Service {
 private WindowManager wm;
 private WindowManager.LayoutParams lp;
 private LinearLayout panel, details, bar;
 private TextView bubble;
 private int bubbleX,bubbleY;
 private ImageView cover;
 private TextView title, artist, play, time, toggle;
 private SeekBar seek;
 private MediaController media;
 private boolean expanded=false, seeking=false;
 private long duration;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable tick=new Runnable(){public void run(){refresh();handler.postDelayed(this,1000);}};
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
  NotificationManager nm=getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel("hub_panel","Панель Courier Hub",NotificationManager.IMPORTANCE_LOW));
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,HubOverlay.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  startForeground(51,new Notification.Builder(this,"hub_panel").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Courier Hub").setContentText("Плавающая панель включена").setOngoing(true).addAction(new Notification.Action.Builder(null,"Закрыть панель",stop).build()).build());
  if(panel==null){try{show();handler.post(tick);}catch(RuntimeException e){stopSelf();}}
  return START_NOT_STICKY;
 }
 private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private TextView text(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setMaxLines(1);v.setEllipsize(android.text.TextUtils.TruncateAt.END);return v;}
 private LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
 private TextView button(LinearLayout r,String s,int color,int fg,Runnable click,boolean weight){TextView b=text(s,15,fg);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(44));b.setPadding(dp(9),dp(6),dp(9),dp(6));b.setBackground(bg(color,18));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(weight?0:-2,-2,weight?1:0);p.setMargins(dp(3),dp(3),dp(3),dp(3));r.addView(b,p);b.setOnClickListener(v->click.run());return b;}
 private void show(){
  wm=getSystemService(WindowManager.class);
  panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(10),dp(8),dp(10),dp(8));panel.setBackground(bg(0xf21b202a,26));panel.setElevation(dp(8));
  bubble=text("Hub",15,0xff161616);bubble.setGravity(Gravity.CENTER);bubble.setTypeface(null,android.graphics.Typeface.BOLD);bubble.setBackground(bg(0xffffdb4d,28));bubble.setContentDescription("Открыть Courier Hub");panel.addView(bubble,new LinearLayout.LayoutParams(dp(54),dp(54)));
  bubble.setOnClickListener(v->setExpanded(true));
  bubble.setOnLongClickListener(v->{stopSelf();return true;});
  bar=row();panel.addView(bar);
  TextView handle=text("Courier Hub",15,Color.WHITE);handle.setGravity(Gravity.CENTER_VERTICAL);bar.addView(handle,new LinearLayout.LayoutParams(0,dp(44),1));
  toggle=button(bar,"Свернуть",0xff303846,Color.WHITE,()->collapse(),false);
  button(bar,"×",0xff303846,Color.WHITE,()->stopSelf(),false).setContentDescription("Закрыть панель");
  details=new LinearLayout(this);details.setOrientation(1);panel.addView(details);
  LinearLayout shortcuts=row();details.addView(shortcuts);
  button(shortcuts,"X5 Курьер",0xffa2e77d,0xff142a1b,()->launch("courier"),true);
  button(shortcuts,"Навигатор",0xff344052,Color.WHITE,()->launch("nav"),true);
  LinearLayout info=row();info.setPadding(dp(4),dp(8),dp(4),0);details.addView(info);
  cover=new ImageView(this);cover.setBackground(bg(0xff393640,14));cover.setClipToOutline(true);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);info.addView(cover,new LinearLayout.LayoutParams(dp(44),dp(44)));
  LinearLayout labels=new LinearLayout(this);labels.setOrientation(1);labels.setPadding(dp(10),0,0,0);info.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
  title=text("Нет активного трека",16,Color.WHITE);artist=text("Яндекс Музыка",13,0xffc2bfcb);labels.addView(title);labels.addView(artist);
  info.setOnClickListener(v->launch("music"));
  seek=new SeekBar(this);seek.setMax(1000);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffffdb4d));details.addView(seek);
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){seeking=true;}public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStopTrackingTouch(SeekBar s){if(media!=null&&duration>0)media.getTransportControls().seekTo(duration*s.getProgress()/1000);seeking=false;}});
  time=text("",12,0xffc2bfcb);time.setGravity(Gravity.CENTER);details.addView(time);
  LinearLayout controls=row();details.addView(controls);
  controls.setGravity(Gravity.CENTER);
  musicButton(controls,"⏮",false,()->command(0)).setContentDescription("Предыдущий трек");
  play=musicButton(controls,"▶",true,()->command(1));
  musicButton(controls,"⏭",false,()->command(2)).setContentDescription("Следующий трек");
  bubbleX=dp(12);bubbleY=dp(140);
  int width=dp(54);
  lp=new WindowManager.LayoutParams(width,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
  lp.gravity=Gravity.TOP|Gravity.RIGHT;lp.x=bubbleX;lp.y=bubbleY;
  applyMode();
  wm.addView(panel,lp);
  bubble.setOnTouchListener(new View.OnTouchListener(){float startX,startY;int x,y;boolean moved;public boolean onTouch(View v,MotionEvent e){switch(e.getActionMasked()){case MotionEvent.ACTION_DOWN:startX=e.getRawX();startY=e.getRawY();x=lp.x;y=lp.y;moved=false;return false;case MotionEvent.ACTION_MOVE:float dx=e.getRawX()-startX,dy=e.getRawY()-startY;if(Math.abs(dx)>dp(8)||Math.abs(dy)>dp(8))moved=true;if(moved){lp.x=Math.max(0,Math.min(getResources().getDisplayMetrics().widthPixels-dp(54),x-Math.round(dx)));lp.y=Math.max(dp(32),Math.min(getResources().getDisplayMetrics().heightPixels-dp(100),y+Math.round(dy)));bubbleX=lp.x;bubbleY=lp.y;wm.updateViewLayout(panel,lp);return true;}return false;case MotionEvent.ACTION_UP:if(moved){v.setPressed(false);return true;}return false;default:return false;}}});
  handle.setOnTouchListener(new View.OnTouchListener(){float start;int y;public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){start=e.getRawY();y=lp.y;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){lp.y=Math.max(dp(8),Math.min(getResources().getDisplayMetrics().heightPixels-panel.getHeight()-dp(48),y+Math.round(start-e.getRawY())));wm.updateViewLayout(panel,lp);return true;}return e.getAction()==MotionEvent.ACTION_UP;}});
 }
 private void collapse(){setExpanded(!expanded);}
 private void setExpanded(boolean value){expanded=value;applyMode();try{wm.updateViewLayout(panel,lp);}catch(RuntimeException ignored){}}
 private void applyMode(){bubble.setVisibility(expanded?View.GONE:View.VISIBLE);bar.setVisibility(expanded?View.VISIBLE:View.GONE);details.setVisibility(expanded?View.VISIBLE:View.GONE);panel.setPadding(expanded?dp(8):0,expanded?dp(4):0,expanded?dp(8):0,expanded?dp(4):0);panel.setBackground(expanded?bg(0xff1b202a,24):null);lp.width=expanded?Math.min(getResources().getDisplayMetrics().widthPixels-dp(24),dp(340)):dp(54);lp.gravity=expanded?Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL:Gravity.TOP|Gravity.RIGHT;lp.x=expanded?0:bubbleX;lp.y=expanded?dp(16):bubbleY;}
 private void launch(String key){String pkg=getSharedPreferences("hub",0).getString(key,"music".equals(key)?"ru.yandex.music":"");Intent i=pkg.isEmpty()?null:getPackageManager().getLaunchIntentForPackage(pkg);if(i==null){i=new Intent(this,MainActivity.class);Toast.makeText(this,"Выберите приложение в настройках Hub",Toast.LENGTH_SHORT).show();}i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{setExpanded(false);startActivity(i);}catch(RuntimeException e){Toast.makeText(this,"Откройте приложение с главного экрана",Toast.LENGTH_SHORT).show();}}
 private void command(int type){int code=type==0?KeyEvent.KEYCODE_MEDIA_PREVIOUS:type==2?KeyEvent.KEYCODE_MEDIA_NEXT:KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;if(!MusicBridge.send(this,code)){Toast.makeText(this,MusicBridge.permitted(this)?"Запустите трек в Яндекс Музыке":"Подключите музыкальную карточку в Courier Hub",Toast.LENGTH_SHORT).show();}}
 private String fmt(long ms){long s=ms/1000;return String.format(Locale.US,"%d:%02d",s/60,s%60);}
 private void refresh(){if(panel==null)return;media=MusicBridge.find(this);
  if(media==null){title.setText(MusicBridge.title(this,null));artist.setText(MusicBridge.permitted(this)?"Запустите музыку":"Подключите карточку в Hub");cover.setImageDrawable(MusicBridge.artwork(this,null));seek.setEnabled(false);if(!seeking)seek.setProgress(0);time.setText("");play.setText("▶");return;}
  MediaMetadata md=media.getMetadata();PlaybackState s=media.getPlaybackState();duration=md==null?0:md.getLong(MediaMetadata.METADATA_KEY_DURATION);title.setText(MusicBridge.title(this,md));artist.setText(MusicBridge.artist(this,md));cover.setImageDrawable(MusicBridge.artwork(this,md));boolean playing=s!=null&&s.getState()==PlaybackState.STATE_PLAYING;play.setText(playing?"Ⅱ":"▶");play.setContentDescription(playing?"Пауза":"Воспроизвести");long p=s==null?0:s.getPosition();if(playing&&s.getLastPositionUpdateTime()>0)p+=(long)((SystemClock.elapsedRealtime()-s.getLastPositionUpdateTime())*s.getPlaybackSpeed());p=Math.max(0,Math.min(p,Math.max(0,duration)));seek.setEnabled(duration>0&&s!=null&&(s.getActions()&PlaybackState.ACTION_SEEK_TO)!=0);if(!seeking)seek.setProgress(duration>0?(int)(p*1000/duration):0);time.setText(fmt(p)+" / "+fmt(duration));
 }
 @Override public void onDestroy(){handler.removeCallbacks(tick);if(wm!=null&&panel!=null){try{wm.removeView(panel);}catch(RuntimeException ignored){}}panel=null;stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}

 private TextView musicButton(LinearLayout row,String symbol,boolean primary,Runnable action){TextView v=new TextView(this);v.setText(symbol);v.setTextSize(primary?26:23);v.setGravity(Gravity.CENTER);v.setTextColor(primary?0xff171717:0xfff1eff5);GradientDrawable d=new GradientDrawable();d.setShape(GradientDrawable.OVAL);d.setColor(primary?0xffffdb4d:0xff393640);v.setBackground(d);int size=dp(primary?48:44);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(size,size);p.setMargins(dp(10),dp(6),dp(10),dp(6));row.addView(v,p);v.setOnClickListener(w->action.run());return v;}
}