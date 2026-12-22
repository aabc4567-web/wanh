package tw.autoride;
import android.app.*; import android.content.*; import android.media.*;
public class Alarm extends BroadcastReceiver {
 public void onReceive(Context c, Intent i){
  if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())){ for(String s:c.getSharedPreferences("s",0).getString("booked","").split(";")) if(!s.isEmpty()) set(c,Long.parseLong(s)); return; }
  note(c,"出車鬧鐘",i.getStringExtra("t"),true);
 }
 static void set(Context c,long ride){
  long lead=Bot.num(c.getSharedPreferences("s",0),"lead",90), at=ride-lead*60000;
  if(ride<System.currentTimeMillis()) return;
  Intent i=new Intent(c,Alarm.class).putExtra("t","用車時間 "+new java.text.SimpleDateFormat("M/d HH:mm").format(ride));
  PendingIntent pi=PendingIntent.getBroadcast(c,(int)(ride/60000),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  c.getSystemService(AlarmManager.class).setAlarmClock(new AlarmManager.AlarmClockInfo(Math.max(at,System.currentTimeMillis()+5000),pi),pi);
 }
 static void note(Context c,String title,String text,boolean loud){
  NotificationManager m=c.getSystemService(NotificationManager.class); String id=loud?"alarm":"info";
  NotificationChannel ch=new NotificationChannel(id,loud?"出車鬧鐘":"接單通知",NotificationManager.IMPORTANCE_HIGH);
  if(loud) ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
  m.createNotificationChannel(ch);
  Notification n=new Notification.Builder(c,id).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(title).setContentText(text).build();
  if(loud) n.flags|=Notification.FLAG_INSISTENT;
  m.notify((int)System.currentTimeMillis(),n);
 }
}
