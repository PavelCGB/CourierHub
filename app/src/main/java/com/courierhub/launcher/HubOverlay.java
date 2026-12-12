package com.courierhub.launcher;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class HubOverlay extends Service {
 private WindowManager wm;
 private WindowManager.LayoutParams lp;
 private LinearLayout panel;
 private ImageView cover;
 private FrameLayout musicZone;
 private int appliedWidth;
 private Control play;
 private boolean attached;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable tick=new Runnable(){public void run(){refresh();if(attached)handler.postDelayed(this,1000);}};
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
  NotificationManager nm=getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel("hub_panel","Панель Courier Hub",NotificationManager.IMPORTANCE_LOW));
  PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,HubOverlay.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  startForeground(51,new Notification.Builder(this,"hub_panel").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Courier Hub").setContentText("Мини-плеер • используйте на остановке").setOngoing(true).addAction(new Notification.Action.Builder(null,"Закрыть панель",stop).build()).build());
  if(!attached){try{show();handler.post(tick);}catch(RuntimeException e){stopSelf();}}
  return START_NOT_STICKY;
 }
 private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private void show(){
  wm=getSystemService(WindowManager.class);
  panel=new LinearLayout(this);panel.setGravity(Gravity.CENTER_VERTICAL);panel.setPadding(dp(6),dp(6),dp(6),dp(6));panel.setBackground(bg(0xff17191f,30));panel.setElevation(dp(5));
  TextView x5=new TextView(this);x5.setText("X5");x5.setTypeface(null,Typeface.BOLD);x5.setTextSize(17);x5.setTextColor(0xff173b29);x5.setGravity(Gravity.CENTER);x5.setBackground(bg(0xffa2e77d,15));x5.setContentDescription("X5 Курьер");add(x5,44,44,2);x5.setOnClickListener(v->launch("courier"));
  Control nav=new Control(3);nav.setBackground(bg(0xff83afff,15));nav.setContentDescription("Открыть навигатор");add(nav,44,44,2);nav.setOnClickListener(v->launch("nav"));
  Control prev=new Control(0);prev.setContentDescription("Предыдущий трек");add(prev,44,44,1);prev.setOnClickListener(v->command(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
  FrameLayout music=new FrameLayout(this);musicZone=music;music.setBackground(bg(0xff393640,12));music.setClipToOutline(true);appliedWidth=musicWidth();add(music,appliedWidth,44,2);
  cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);music.addView(cover,new FrameLayout.LayoutParams(-1,-1));
  play=new Control(1);play.setClickable(false);play.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);play.setBackground(bg(0xccffdb4d,15));music.addView(play,new FrameLayout.LayoutParams(dp(28),dp(28),Gravity.CENTER));
  music.setContentDescription("Музыка: нажатие пауза или воспроизведение, свайп влево следующий трек, вправо предыдущий");
  music.setOnClickListener(v->command(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
  music.setOnTouchListener(new View.OnTouchListener(){float sx,sy;boolean valid;public boolean onTouch(View v,MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:sx=e.getRawX();sy=e.getRawY();valid=true;v.setPressed(true);return true;
    case MotionEvent.ACTION_POINTER_DOWN:valid=false;v.setPressed(false);return true;
    case MotionEvent.ACTION_MOVE:return true;
    case MotionEvent.ACTION_CANCEL:valid=false;v.setPressed(false);return true;
    case MotionEvent.ACTION_UP:
     v.setPressed(false);if(!valid)return true;float dx=e.getRawX()-sx,dy=e.getRawY()-sy;
     if(Math.abs(dx)>=dp(Math.max(16,Math.min(40,getSharedPreferences("hub",0).getInt("swipe_threshold",24))))&&Math.abs(dx)>Math.abs(dy)*1.5f){command(dx<0?KeyEvent.KEYCODE_MEDIA_NEXT:KeyEvent.KEYCODE_MEDIA_PREVIOUS);}
     else if(Math.abs(dx)<dp(8)&&Math.abs(dy)<dp(8)){v.performClick();}
     return true;
    default:return true;
   }
  }});
  music.setAccessibilityDelegate(new View.AccessibilityDelegate(){
   @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(host,info);info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);}
   @Override public boolean performAccessibilityAction(View host,int action,Bundle args){if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD){command(KeyEvent.KEYCODE_MEDIA_NEXT);return true;}if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){command(KeyEvent.KEYCODE_MEDIA_PREVIOUS);return true;}return super.performAccessibilityAction(host,action,args);}
  });
  TextView grip=new TextView(this);grip.setText("⋮");grip.setTextSize(23);grip.setTextColor(0xff999aa3);grip.setGravity(Gravity.CENTER);grip.setContentDescription("Настройки панели; перетащить; долгое нажатие закрывает");add(grip,24,44,0);
  lp=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
  lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=Math.max(0,Math.min(dp(12),getResources().getDisplayMetrics().widthPixels-dp(182+appliedWidth)));lp.y=dp(80);
  wm.addView(panel,lp);attached=true;
  grip.setOnClickListener(v->{Intent i=new Intent(this,MainActivity.class).setAction("com.courierhub.PANEL_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);try{startActivity(i);}catch(RuntimeException ignored){}});
  grip.setOnLongClickListener(v->{stopSelf();return true;});
  grip.setOnTouchListener(new View.OnTouchListener(){float sx,sy;int x,y;boolean moved;public boolean onTouch(View v,MotionEvent e){switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:sx=e.getRawX();sy=e.getRawY();x=lp.x;y=lp.y;moved=false;return false;
   case MotionEvent.ACTION_MOVE:float dx=e.getRawX()-sx,dy=e.getRawY()-sy;if(Math.abs(dx)>dp(6)||Math.abs(dy)>dp(6))moved=true;if(moved){v.cancelLongPress();lp.x=Math.max(0,Math.min(Math.max(0,getResources().getDisplayMetrics().widthPixels-panel.getWidth()),x+Math.round(dx)));lp.y=Math.max(0,Math.min(Math.max(0,getResources().getDisplayMetrics().heightPixels-panel.getHeight()-dp(48)),y+Math.round(dy)));try{wm.updateViewLayout(panel,lp);}catch(RuntimeException ignored){}return true;}return false;
   case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:if(moved){v.setPressed(false);return true;}return false;default:return false;}}});
 }
 private int musicWidth(){int requested=getSharedPreferences("hub",0).getInt("music_width",100);int available=(int)(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density)-184;return Math.max(48,Math.min(Math.min(160,available),Math.max(64,requested)));}
 private void resizeMusic(){int w=musicWidth();if(w==appliedWidth)return;appliedWidth=w;ViewGroup.LayoutParams p=musicZone.getLayoutParams();p.width=dp(w);musicZone.setLayoutParams(p);panel.post(()->{if(!attached)return;lp.x=Math.max(0,Math.min(lp.x,getResources().getDisplayMetrics().widthPixels-panel.getWidth()));try{wm.updateViewLayout(panel,lp);}catch(RuntimeException ignored){}});}
 private void add(View v,int w,int h,int m){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(w),dp(h));p.setMargins(dp(m),0,dp(m),0);panel.addView(v,p);}
 private void launch(String key){String pkg=getSharedPreferences("hub",0).getString(key,"music".equals(key)?"ru.yandex.music":"");Intent i=pkg.isEmpty()?null:getPackageManager().getLaunchIntentForPackage(pkg);if(i==null){i=new Intent(this,MainActivity.class);Toast.makeText(this,"Выберите приложение в настройках Hub",Toast.LENGTH_SHORT).show();}i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(i);}catch(RuntimeException e){Toast.makeText(this,"Откройте приложение с главного экрана",Toast.LENGTH_SHORT).show();}}
 private void command(int code){if(!MusicBridge.send(this,code))Toast.makeText(this,MusicBridge.permitted(this)?"Запустите трек в Яндекс Музыке":"Подключите музыкальную карточку в Hub",Toast.LENGTH_SHORT).show();}
 private void refresh(){if(!attached)return;if(!Settings.canDrawOverlays(this)){stopSelf();return;}KeyguardManager km=getSystemService(KeyguardManager.class);if(km!=null&&km.isKeyguardLocked()){panel.setVisibility(View.GONE);return;}panel.setVisibility(View.VISIBLE);resizeMusic();
  MediaController m=MusicBridge.find(this);MediaMetadata md=m==null?null:m.getMetadata();PlaybackState s=m==null?null:m.getPlaybackState();Drawable d=MusicBridge.artwork(this,md);if(d!=null)cover.setImageDrawable(d);else cover.setImageResource(android.R.drawable.ic_media_play);((View)cover.getParent()).setContentDescription("Яндекс Музыка: "+MusicBridge.title(this,md)+". Нажатие пауза или воспроизведение; свайп влево следующий трек, вправо предыдущий.");play.playing=s!=null&&s.getState()==PlaybackState.STATE_PLAYING;play.setContentDescription(play.playing?"Пауза":"Воспроизвести");play.invalidate();
 }
 private class Control extends View {
  final int kind;boolean playing;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  Control(int kind){super(HubOverlay.this);this.kind=kind;setClickable(true);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();c.translate(getWidth()/2f,getHeight()/2f);float scale=getResources().getDisplayMetrics().density;c.scale(scale,scale);p.setColor(kind==1||kind==3?0xff171717:0xfff1eff5);if(kind==3){Path arrow=new Path();arrow.moveTo(11,-11);arrow.lineTo(3,12);arrow.lineTo(-1,2);arrow.lineTo(-12,-2);arrow.close();c.drawPath(arrow,p);}else if(kind==1&&playing){c.drawRoundRect(-8,-10,-2,10,1,1,p);c.drawRoundRect(2,-10,8,10,1,1,p);}else if(kind==1){triangle(c,-7,8,p);}else if(kind==2){triangle(c,-9,4,p);c.drawRoundRect(6,-9,9,9,1,1,p);}else{c.scale(-1,1);triangle(c,-9,4,p);c.drawRoundRect(6,-9,9,9,1,1,p);}c.restore();}
  private void triangle(Canvas c,float l,float r,Paint paint){Path path=new Path();path.moveTo(l,-10);path.lineTo(r,0);path.lineTo(l,10);path.close();c.drawPath(path,paint);}
 }
 @Override public void onDestroy(){handler.removeCallbacks(tick);if(wm!=null&&panel!=null&&attached){try{wm.removeView(panel);}catch(RuntimeException ignored){}}attached=false;panel=null;stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}