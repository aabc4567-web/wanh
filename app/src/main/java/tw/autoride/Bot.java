package tw.autoride;
import android.accessibilityservice.*; import android.content.*; import android.os.*; import android.graphics.*; import android.view.accessibility.*;
import java.util.*; import java.util.regex.*;
public class Bot extends AccessibilityService {
 static final Pattern TIME=Pattern.compile("(凌晨|清晨|早上|上午|中午|下午|傍晚|晚上)\\s*(\\d{1,2}):(\\d{2})"), DATE=Pattern.compile("(\\d{4})年(\\d{1,2})月(\\d{1,2})日"), FARE=Pattern.compile("車資總計\\s*\\$\\s*([\\d,]+)");
 static class Card { String text=""; AccessibilityNodeInfo btn, skip; String label; }
 static Bot self; int downs; boolean up; long expect, askedAt; android.widget.TextView ball; Handler h=new Handler(Looper.getMainLooper()); SharedPreferences p; Set<String> seen=new HashSet<>();
 long nextCheck, waitUntil; int scrolls; boolean checking, clicked, needSort=true; long entered;
 List<String> texts=new ArrayList<>(); List<AccessibilityNodeInfo> nodes=new ArrayList<>();
 Runnable loop=new Runnable(){ public void run(){ try{ tick(); }catch(Exception e){ log("錯誤 "+e); } h.postDelayed(this,1500); }};
 protected void onServiceConnected(){ p=getSharedPreferences("s",0); h.removeCallbacks(loop); h.post(loop); self=this; addBall(); }
 void addBall(){ if(ball!=null) return; ball=new android.widget.TextView(this); ball.setTextSize(18); ball.setPadding(36,28,36,28);
  android.view.WindowManager wm=getSystemService(android.view.WindowManager.class);
  android.view.WindowManager.LayoutParams l=new android.view.WindowManager.LayoutParams(-2,-2,android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
  l.gravity=android.view.Gravity.TOP|android.view.Gravity.LEFT; l.x=20; l.y=300;
  float[] d=new float[4]; ball.setOnTouchListener((v,e)->{ if(e.getAction()==0){ d[0]=e.getRawX(); d[1]=e.getRawY(); d[2]=l.x; d[3]=l.y; } else { float dx=e.getRawX()-d[0], dy=e.getRawY()-d[1]; if(e.getAction()==2){ l.x=(int)(d[2]+dx); l.y=(int)(d[3]+dy); wm.updateViewLayout(ball,l); } else if(e.getAction()==1&&Math.abs(dx)<20&&Math.abs(dy)<20) toggle(); } return true; });
  wm.addView(ball,l); paintBall(); }
 void paintBall(){ boolean on=p.getBoolean("on",false); ball.setText(on?"■ 停止":"▶ 開始"); ball.setTextColor(on?0xffff6b7a:0xff4dffa0); ball.setBackground(Main.panel(0xee07111f,on?0xffff6b7a:0xff4dffa0)); }
 void toggle(){ boolean on=!p.getBoolean("on",false); p.edit().putBoolean("on",on).apply(); paintBall(); needSort=true; clicked=false; checking=false; waitUntil=0; nextCheck=System.currentTimeMillis()+5000; entered=System.currentTimeMillis(); if(on) openTaxi(); }
 void openTaxi(){ Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  for(android.content.pm.ResolveInfo r:getPackageManager().queryIntentActivities(q,0)){ String n=(r.loadLabel(getPackageManager())+" "+r.activityInfo.packageName).toLowerCase().replace(" ","");
   if(n.contains("taxigo")){ Intent i=getPackageManager().getLaunchIntentForPackage(r.activityInfo.packageName); if(i!=null){ startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; } } }
  android.widget.Toast.makeText(this,"找不到 TaxiGo，請手動開啟",1).show(); }
 public void onAccessibilityEvent(AccessibilityEvent e){}
 public void onInterrupt(){}
 public void onDestroy(){ h.removeCallbacks(loop); if(ball!=null) getSystemService(android.view.WindowManager.class).removeView(ball); ball=null; self=null; super.onDestroy(); }

 void walk(AccessibilityNodeInfo n){ if(n==null) return;
  CharSequence t=n.getText()!=null&&n.getText().length()>0?n.getText():n.getContentDescription();
  if(t!=null&&n.isVisibleToUser()){ texts.add(t.toString()); nodes.add(n); }
  for(int i=0;i<n.getChildCount();i++) walk(n.getChild(i)); }

 void tick(){
  if(ball!=null) paintBall();
  if(System.currentTimeMillis()>=waitUntil&&syncClock()) return;
  if(!p.getBoolean("on",false)||System.currentTimeMillis()<waitUntil) return;
  AccessibilityNodeInfo root=getRootInActiveWindow(); if(root==null||getPackageName().contentEquals(root.getPackageName())) return;
  texts.clear(); nodes.clear(); walk(root); String all=String.join("\n",texts);
  boolean list=all.contains("預約時間")&&all.contains("我的行程"), mine=all.contains("已接行程"), home=all.contains("預約單")&&all.contains("未接");
  if(all.contains("預約")||all.contains("車資")||all.contains("最新消息")) p.edit().putString("dump",all).apply();
  if(all.contains("我知道了")){ tapExact("我知道了"); pause(2000); return; }
  if(all.contains("最新消息")){ swipe(0.8f,0.25f,300); pause(1200); return; }
  if(System.currentTimeMillis()-askedAt<15000){ boolean same=false; for(String t:texts) if(when(t)==expect) same=true;
   if(same&&tapExact("確認報名","確認接受","確認預約","確認","確定")){ log("已送出確認 "+fmt(expect)); askedAt=System.currentTimeMillis(); expect=-1; pause(2500); return; }
   if(!same&&all.contains("是否確認")){ tapExact("取消"); askedAt=0; clicked=false; log("確認視窗時間不符，已取消"); pause(2000); return; }
   if(expect==-1&&!list&&!mine&&!home&&tapExact("知道了","確定","確認","好")){ clicked=false; pause(2000); return; } }
  else if(all.contains("是否確認")) return;
  if(!list&&!mine&&!home){
   if(clicked){ clicked=false; p.edit().putBoolean("on",false).putString("dump",all).apply(); Alarm.note(this,"已暫停","按下後出現不認識的畫面，請查看",true); }
   return; }
  p.edit().putString("dump",all).apply(); clicked=false;
  if(home){ tap(find("預約單")); needSort=true; entered=System.currentTimeMillis(); pause(2000); return; }
  if(mine){ readMine(all); return; }
  if(System.currentTimeMillis()>nextCheck){ tap(find("我的行程")); checking=true; scrolls=0; pause(2000); return; }
  if(needSort){ for(int i=0;i<texts.size();i++) if(texts.get(i).trim().equals("車資")){ press(nodes.get(i)); needSort=false; downs=0; up=false; pause(2000); return; } }
  for(Card c:cards()) if(handle(c)) return;
  int min=num(p,"fare",0); boolean low=false; Matcher fm=FARE.matcher(all); while(fm.find()) if(Integer.parseInt(fm.group(1).replace(",",""))<min) low=true;
  if(!up&&min>0&&(!low||!p.getBoolean("notifyOnly",true))&&downs<10){ swipe(0.8f,0.45f,450); downs++; pause(1500); }
  else if(downs>0){ up=true; swipe(0.4f,0.9f,120); downs--; pause(900); }
  else { up=false; if(System.currentTimeMillis()-entered>60000){ performGlobalAction(GLOBAL_ACTION_BACK); pause(2000); } else pause(10000); }
 }

 void readMine(String all){
  if(!all.contains("聯絡乘客")&&!all.contains("取消預約")){ AccessibilityNodeInfo t=find("已接行程"); if(scrolls++<2){ tap(t); pause(1500); return; } }
  else for(Card c:cards()){ long at=when(c.text); if(at>System.currentTimeMillis()&&(c.text.contains("聯絡乘客")||c.text.contains("取消預約"))&&!booked().contains(at)){
     p.edit().putString("booked",p.getString("booked","")+at+";").apply(); Alarm.set(this,at); log("已確認接單並設鬧鐘 "+fmt(at)); Alarm.note(this,"接單成功",fmt(at),false); } }
  if(checking&&scrolls++<6&&scroll(getRootInActiveWindow())){ pause(1200); return; }
  checking=false; nextCheck=System.currentTimeMillis()+300000; performGlobalAction(GLOBAL_ACTION_BACK); pause(2000);
 }

 List<Card> cards(){ List<Card> out=new ArrayList<>(); Card c=null;
  for(int i=0;i<texts.size();i++){ String t=texts.get(i).trim();
   if(TIME.matcher(t).find()){ c=new Card(); out.add(c); }
   if(c==null) continue; c.text+=t+"\n"; if(t.equals("略過")) c.skip=nodes.get(i);
   if(t.equals("接受預約")||t.startsWith("報名 ")||t.equals("報名")){ c.btn=nodes.get(i); c.label=t; } }
  return out; }

 boolean handle(Card c){
  long at=when(c.text); Matcher f=FARE.matcher(c.text);
  if(c.btn==null||at<System.currentTimeMillis()||!f.find()||!c.text.contains("上車")) return false;
  int fare=Integer.parseInt(f.group(1).replace(",",""));
  String key=at+"|"+fare; if(seen.contains(key)) return false;
  if(fare<num(p,"fare",0)) return skip(c,key,at);
  Calendar k=Calendar.getInstance(); k.setTimeInMillis(at); int m=k.get(11)*60+k.get(12), a=clock("from",0), b=clock("to",1439);
  if(a<=b? m<a||m>b : m<a&&m>b) return skip(c,key,at);
  String pick=c.text.substring(c.text.indexOf("上車")).split("下車")[0], areas=p.getString("areas","");
  if(!areas.isEmpty()){ boolean ok=false; for(String s:areas.split("[,，、]")) if(!s.trim().isEmpty()&&pick.contains(s.trim())) ok=true; if(!ok) return skip(c,key,at); }
  long gap=num(p,"gap",90)*60000L;
  for(long x:booked()) if(Math.abs(x-at)<gap) return false;
  for(String s:p.getString("pending","").split(";")){ if(s.isEmpty()) continue; String[] v=s.split(","); if(System.currentTimeMillis()-Long.parseLong(v[1])<3600000&&Math.abs(Long.parseLong(v[0])-at)<gap) return false; }
  seen.add(key);
  if(p.getBoolean("notifyOnly",true)){ log("符合 "+fmt(at)+" $"+fare); Alarm.note(this,"符合條件的預約單",fmt(at)+" $"+fare,false); return false; }
  tap(c.btn); clicked=true; expect=at; askedAt=System.currentTimeMillis(); log("已按「"+c.label+"」 "+fmt(at)+" $"+fare);
  p.edit().putString("pending",p.getString("pending","")+at+","+System.currentTimeMillis()+";").apply();
  nextCheck=System.currentTimeMillis()+5000; pause(3000); return true;
 }

 boolean skip(Card c,String key,long at){ if(p.getBoolean("notifyOnly",true)||c.skip==null) return false;
  seen.add(key); tap(c.skip); clicked=true; log("已略過 "+fmt(at)); pause(2000); return true; }
 static long when(String s){ Matcher t=TIME.matcher(s), d=DATE.matcher(s); if(!t.find()||!d.find()) return 0;
  int hr=Integer.parseInt(t.group(2)); String a=t.group(1);
  if((a.equals("凌晨")||a.equals("晚上"))&&hr==12) hr=0; else if(hr<12&&(a.equals("下午")||a.equals("傍晚")||a.equals("晚上")||(a.equals("中午")&&hr<6))) hr+=12;
  return new GregorianCalendar(Integer.parseInt(d.group(1)),Integer.parseInt(d.group(2))-1,Integer.parseInt(d.group(3)),hr,Integer.parseInt(t.group(3))).getTimeInMillis(); }
 static int num(SharedPreferences p,String k,int d){ try{ return Integer.parseInt(p.getString(k,"")); }catch(Exception e){ return d; } }
 int clock(String k,int d){ try{ String[] v=p.getString(k,"").split("[:：]"); return Integer.parseInt(v[0])*60+Integer.parseInt(v[1]); }catch(Exception e){ return d; } }
 List<Long> booked(){ List<Long> r=new ArrayList<>(); for(String s:p.getString("booked","").split(";")) if(!s.isEmpty()) r.add(Long.parseLong(s)); return r; }
 AccessibilityNodeInfo find(String s){ for(int i=0;i<texts.size();i++) if(texts.get(i).startsWith(s)) return nodes.get(i); return null; }
 void tap(AccessibilityNodeInfo n){ if(n==null) return;
  for(AccessibilityNodeInfo x=n;x!=null;x=x.getParent()) if(x.isClickable()){ x.performAction(AccessibilityNodeInfo.ACTION_CLICK); return; }
  Rect r=new Rect(); n.getBoundsInScreen(r); Path path=new Path(); path.moveTo(r.centerX(),r.centerY());
  dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,50)).build(),null,null); }
 boolean scroll(AccessibilityNodeInfo n){ if(n==null) return false; if(n.isScrollable()&&n.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) return true;
  for(int i=0;i<n.getChildCount();i++) if(scroll(n.getChild(i))) return true; return false; }
 boolean tapExact(String... names){ for(String n:names) for(int i=0;i<texts.size();i++) if(texts.get(i).trim().equals(n)){ tap(nodes.get(i)); return true; } return false; }
 void press(AccessibilityNodeInfo n){ Rect r=new Rect(); n.getBoundsInScreen(r); Path path=new Path(); path.moveTo(r.centerX(),r.centerY());
  dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,60)).build(),null,null); }
 boolean syncClock(){ long now=System.currentTimeMillis();
  for(long ride:booked()){ long at=ride-num(p,"lead",90)*60000L; String done=p.getString("sys",";");
   if(at<now+60000||at-now>23*3600000L||done.contains(";"+ride+";")) continue;
   Calendar k=Calendar.getInstance(); k.setTimeInMillis(at);
   try{ startActivity(new Intent(android.provider.AlarmClock.ACTION_SET_ALARM).putExtra(android.provider.AlarmClock.EXTRA_HOUR,k.get(11)).putExtra(android.provider.AlarmClock.EXTRA_MINUTES,k.get(12)).putExtra(android.provider.AlarmClock.EXTRA_MESSAGE,"出車 "+fmt(ride)).putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI,true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    p.edit().putString("sys",done+ride+";").apply(); log("已送出手機鬧鐘 "+fmt(at)); pause(3000); return true; }catch(Exception e){ log("手機鬧鐘設定失敗 "+e); } }
  return false; }
 int width(){ return getResources().getDisplayMetrics().widthPixels; }
 void gesture(Path path,long ms){ dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,ms)).build(),null,null); }
 void point(float x,float y){ Path q=new Path(); q.moveTo(x,y); gesture(q,60); }
 void swipe(float from,float to,long ms){ int H=getResources().getDisplayMetrics().heightPixels; Path q=new Path(); q.moveTo(width()/2f,H*from); q.lineTo(width()/2f,H*to); gesture(q,ms); }
 void pause(long ms){ waitUntil=System.currentTimeMillis()+ms; }
 static String fmt(long t){ return new java.text.SimpleDateFormat("M/d HH:mm").format(t); }
 void log(String s){ String l=fmt(System.currentTimeMillis())+" "+s+"\n"+p.getString("log",""); p.edit().putString("log",l.substring(0,Math.min(l.length(),5000))).apply(); }
}
