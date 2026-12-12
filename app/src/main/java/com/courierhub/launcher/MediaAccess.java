package com.courierhub.launcher;
import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.media.session.MediaSession;

public class MediaAccess extends NotificationListenerService {
 private static volatile MediaAccess instance;
 @Override public void onListenerConnected(){super.onListenerConnected();instance=this;}
 @Override public void onListenerDisconnected(){if(instance==this)instance=null;super.onListenerDisconnected();}
 @Override public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
 static Notification musicNotification(String pkg){
  MediaAccess service=instance;if(service==null)return null;
  try{Notification fallback=null;long newest=0;for(StatusBarNotification sbn:service.getActiveNotifications()){
   if(!pkg.equals(sbn.getPackageName()))continue;Notification n=sbn.getNotification();
   if(n.extras!=null&&n.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) instanceof MediaSession.Token)return n;
   if(Notification.CATEGORY_TRANSPORT.equals(n.category)&&sbn.getPostTime()>=newest){fallback=n;newest=sbn.getPostTime();}
  }return fallback;}catch(RuntimeException e){return null;}
 }
}
