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
 public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("hub",0);draw();}
 void draw(){getWindow().setStatusBarColor(0xff101216);getWindow().setNavigationBarColor(0xff101216);
 ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff101216);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(24),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
 label(root,"Courier Hub",32);label(root,"Рабочий экран",16);
 LinearLayout x=card(0xff173b29);label(x,"X5 Курьер",26);btn(x,"Открыть заказы",()->open("courier"));btn(x,"Выбрать приложение X5",()->choose("courier"));
 LinearLayout n=card(0xff20252c);label(n,"Навигация",24);label(n,prefs.getString("navName","Выберите навигатор"),16);btn(n,"Открыть навигатор",()->open("nav"));btn(n,"Выбрать навигатор",()->choose("nav"));
 LinearLayout m=card(0xff29262f);label(m,"Яндекс Музыка",24);btn(m,"Открыть музыку",()->open("music"));LinearLayout controls=new LinearLayout(this);m.addView(controls);btn(controls,"◀",()->media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));btn(controls,"▶ / II",()->media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));btn(controls,"▶▶",()->media(KeyEvent.KEYCODE_MEDIA_NEXT));btn(m,"Выбрать плеер",()->choose("music"));
 btn(root,"Все приложения",()->choose("launch"));btn(root,"Настройки главного экрана",()->startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));}
 void label(LinearLayout p,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setPadding(0,dp(5),0,dp(5));p.addView(t);}
 LinearLayout card(int c){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(12),dp(16),dp(12));GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(24));l.setBackground(g);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(14);root.addView(l,lp);return l;}
 void btn(LinearLayout p,String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setOnClickListener(v->r.run());p.addView(b);}
 void choose(String key){Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> a=getPackageManager().queryIntentActivities(i,0);a.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));ArrayList<ResolveInfo> items=new ArrayList<>();ArrayList<String> names=new ArrayList<>();for(ResolveInfo ri:a){if(!ri.activityInfo.packageName.equals(getPackageName())){items.add(ri);names.add(ri.loadLabel(getPackageManager()).toString());}}new AlertDialog.Builder(this).setTitle("Выберите приложение").setItems(names.toArray(new String[0]),(d,w)->{String pkg=items.get(w).activityInfo.packageName;if(key.equals("launch")){launch(pkg);return;}prefs.edit().putString(key,pkg).putString(key+"Name",names.get(w)).apply();draw();}).show();}
 void open(String key){String pkg=prefs.getString(key,"");if(pkg.isEmpty()){choose(key);return;}launch(pkg);}
 void launch(String pkg){Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null)startActivity(i);else Toast.makeText(this,"Приложение не найдено",Toast.LENGTH_SHORT).show();}
 void media(int code){AudioManager a=(AudioManager)getSystemService(AUDIO_SERVICE);a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,code));a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,code));}
}