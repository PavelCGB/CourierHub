package com.courierhub.launcher;
import android.app.Notification;
import android.content.Context;
import android.content.ComponentName;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.media.session.MediaSession;

public class MediaAccess extends NotificationListenerService {
 private static volatile MediaAccess instance;
 @Override public void onListenerConnected(){super.onListenerConnected();instance=this;if(getSharedPreferences("hub",0).getBoolean("media_suspended",false)){instance=null;requestUnbind();}}
 @Override public void onListenerDisconnected(){if(instance==this)instance=null;super.onListenerDisconnected();}
 @Override public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
 static void suspend(Context c){c.getSharedPreferences("hub",0).edit().putBoolean("media_suspended",true).apply();MediaAccess service=instance;instance=null;if(service!=null)try{service.requestUnbind();}catch(RuntimeException ignored){}}
 static void resume(Context c){boolean suspended=c.getSharedPreferences("hub",0).getBoolean("media_suspended",false);c.getSharedPreferences("hub",0).edit().remove("media_suspended").apply();if(suspended&&MusicBridge.permitted(c))try{requestRebind(new ComponentName(c,MediaAccess.class));}catch(RuntimeException ignored){}}
 static Notification musicNotification(String pkg){
  MediaAccess service=instance;if(service==null)return null;
  try{Notification fallback=null;long newest=0;for(StatusBarNotification sbn:service.getActiveNotifications()){
   if(!pkg.equals(sbn.getPackageName()))continue;Notification n=sbn.getNotification();
   if(n.extras!=null&&n.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) instanceof MediaSession.Token)return n;
   if(Notification.CATEGORY_TRANSPORT.equals(n.category)&&sbn.getPostTime()>=newest){fallback=n;newest=sbn.getPostTime();}
  }return fallback;}catch(RuntimeException e){return null;}
 }
}
