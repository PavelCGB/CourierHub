package com.courierhub.launcher;
import android.app.Notification;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.media.session.*;
import android.os.*;
import android.view.KeyEvent;
import java.util.*;

final class MusicBridge {
 static String pkg(Context c){String s=c.getSharedPreferences("hub",0).getString("music","ru.yandex.music");return s.isEmpty()?"ru.yandex.music":s;}
 static boolean permitted(Context c){if(Build.VERSION.SDK_INT>=27)return c.getSystemService(android.app.NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(c,MediaAccess.class));String enabled=android.provider.Settings.Secure.getString(c.getContentResolver(),"enabled_notification_listeners");return enabled!=null&&enabled.contains(c.getPackageName()+"/");}
 static MediaController find(Context c){
  String p=pkg(c);MediaController best=null;
  try{for(MediaController m:c.getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(c,MediaAccess.class))){if(!p.equals(m.getPackageName()))continue;if(best==null)best=m;PlaybackState s=m.getPlaybackState();if(s!=null&&s.getState()==PlaybackState.STATE_PLAYING)return m;}}catch(RuntimeException ignored){}
  Notification n=MediaAccess.musicNotification(p);try{if(n!=null&&n.extras!=null){Object token=n.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION);if(token instanceof MediaSession.Token){MediaController m=new MediaController(c,(MediaSession.Token)token);if(p.equals(m.getPackageName()))return m;}}}catch(RuntimeException ignored){}return best;
 }
 static CharSequence title(Context c,MediaMetadata m){if(m!=null){CharSequence t=m.getText(MediaMetadata.METADATA_KEY_TITLE);if(t==null)t=m.getDescription().getTitle();if(t!=null)return t;}Notification n=MediaAccess.musicNotification(pkg(c));return n!=null&&n.extras!=null?n.extras.getCharSequence(Notification.EXTRA_TITLE,"Яндекс Музыка"):"Нет активного трека";}
 static CharSequence artist(Context c,MediaMetadata m){if(m!=null){CharSequence t=m.getText(MediaMetadata.METADATA_KEY_ARTIST);if(t==null)t=m.getDescription().getSubtitle();if(t!=null)return t;}Notification n=MediaAccess.musicNotification(pkg(c));return n!=null&&n.extras!=null?n.extras.getCharSequence(Notification.EXTRA_TEXT,""):"";}
 static Drawable artwork(Context c,MediaMetadata m){
  if(m!=null){for(String k:new String[]{MediaMetadata.METADATA_KEY_DISPLAY_ICON,MediaMetadata.METADATA_KEY_ALBUM_ART,MediaMetadata.METADATA_KEY_ART}){Bitmap b=m.getBitmap(k);if(b!=null)return new BitmapDrawable(c.getResources(),b);}Bitmap b=m.getDescription().getIconBitmap();if(b!=null)return new BitmapDrawable(c.getResources(),b);}
  Notification n=MediaAccess.musicNotification(pkg(c));try{if(n!=null){if(n.getLargeIcon()!=null){Drawable d=n.getLargeIcon().loadDrawable(c);if(d!=null)return d;}if(n.extras!=null){Object b=n.extras.getParcelable(Notification.EXTRA_LARGE_ICON);if(b instanceof Bitmap)return new BitmapDrawable(c.getResources(),(Bitmap)b);if(b instanceof Icon)return ((Icon)b).loadDrawable(c);}}}catch(RuntimeException ignored){}
  if(m!=null){for(String k:new String[]{MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,MediaMetadata.METADATA_KEY_ALBUM_ART_URI,MediaMetadata.METADATA_KEY_ART_URI}){try{String v=m.getString(k);if(v==null)continue;android.net.Uri u=android.net.Uri.parse(v);if(!"content".equals(u.getScheme())&&!"android.resource".equals(u.getScheme()))continue;try(java.io.InputStream in=c.getContentResolver().openInputStream(u)){if(in!=null){Drawable d=Drawable.createFromStream(in,null);if(d!=null)return d;}}}catch(Exception ignored){}}}
  return null;
 }
 static boolean send(Context c,int code){
  MediaController m=find(c);if(m!=null){try{PlaybackState s=m.getPlaybackState();long a=s==null?0:s.getActions();MediaController.TransportControls t=m.getTransportControls();
   if(code==KeyEvent.KEYCODE_MEDIA_NEXT&&(a&PlaybackState.ACTION_SKIP_TO_NEXT)!=0){t.skipToNext();return true;}
   if(code==KeyEvent.KEYCODE_MEDIA_PREVIOUS&&(a&PlaybackState.ACTION_SKIP_TO_PREVIOUS)!=0){t.skipToPrevious();return true;}
   if(code==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE&&s!=null){boolean playing=s.getState()==PlaybackState.STATE_PLAYING;if(playing&&(a&PlaybackState.ACTION_PAUSE)!=0){t.pause();return true;}if(!playing&&(a&PlaybackState.ACTION_PLAY)!=0){t.play();return true;}}
   boolean down=m.dispatchMediaButtonEvent(new KeyEvent(KeyEvent.ACTION_DOWN,code));boolean up=m.dispatchMediaButtonEvent(new KeyEvent(KeyEvent.ACTION_UP,code));if(down||up)return true;
  }catch(RuntimeException ignored){}}
  try{Notification n=MediaAccess.musicNotification(pkg(c));if(n!=null&&n.actions!=null)for(Notification.Action action:n.actions){String s=String.valueOf(action.title).toLowerCase(Locale.ROOT);boolean match=code==KeyEvent.KEYCODE_MEDIA_NEXT&&(s.contains("next")||s.contains("следующ"))||code==KeyEvent.KEYCODE_MEDIA_PREVIOUS&&(s.contains("previous")||s.contains("предыдущ"))||code==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE&&(s.equals("play")||s.equals("pause")||s.contains("пауза")||s.contains("воспроизвести"));if(match&&action.actionIntent!=null){action.actionIntent.send();return true;}}}catch(Exception ignored){}
  return false;
 }
}
