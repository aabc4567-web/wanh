package tw.autoride;
import android.app.*; import android.os.*; import android.content.*; import android.widget.*; import android.provider.Settings;
public class Main extends Activity {
 LinearLayout box; SharedPreferences p; Button power;
 static android.graphics.drawable.GradientDrawable panel(int fill,int line){ android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable(); g.setColor(fill); g.setStroke(4,line); g.setCornerRadius(28); return g; }
 void paint(){ boolean on=p.getBoolean("on",false); power.setText(on?"■  運作中（點我停止）":"▶  開始接單"); power.setTextColor(on?0xff4dffa0:0xff4de3ff); power.setBackground(panel(0xff0f2236,on?0xff4dffa0:0xff4de3ff)); }
 protected void onResume(){ super.onResume(); paint(); }
 public void onCreate(Bundle b){ super.onCreate(b); p=getSharedPreferences("s",0);
  box=new LinearLayout(this); box.setOrientation(1); box.setPadding(40,40,40,40);
  ScrollView s=new ScrollView(this); s.addView(box); s.setFitsSystemWindows(true); setContentView(s); s.setBackgroundColor(0xff07111f);
  TextView title=new TextView(this); title.setText("預約單助手\nDRIVER HUD v0.4"); title.setTextSize(26); title.setTextColor(0xff4de3ff); box.addView(title);
  power=new Button(this); power.setTextSize(24); power.setOnClickListener(v->{ if(Bot.self==null){ Toast.makeText(this,"請先開啟無障礙權限",1).show(); startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return; } Bot.self.toggle(); paint(); }); box.addView(power,new LinearLayout.LayoutParams(-1,260));
  check("notifyOnly","測試模式：只通知，不按按鈕",true);
  field("from","承接時段 開始（如 05:00，可空白）"); field("to","承接時段 結束（如 12:00，可空白）");
  field("fare","最低車資（可空白）"); field("areas","上車區域，逗號分隔（如 三重,內湖）");
  field("gap","與已接單間隔（分鐘，預設 90）"); field("lead","鬧鐘提前（分鐘，預設 90）");
  button("開啟無障礙設定",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
  button("查看紀錄",()->show(p.getString("log","尚無紀錄")));
  button("查看最後讀到的畫面文字",()->show(p.getString("dump","尚未讀到")));
  if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
 }
 void check(String k,String t,boolean d){ CheckBox c=new CheckBox(this); c.setText(t); c.setChecked(p.getBoolean(k,d)); p.edit().putBoolean(k,c.isChecked()).apply();
  c.setOnCheckedChangeListener((v,x)->p.edit().putBoolean(k,x).apply()); box.addView(c); }
 void field(String k,String t){ TextView l=new TextView(this); l.setText(t); box.addView(l); EditText e=new EditText(this); e.setSingleLine(); e.setText(p.getString(k,"")); box.addView(e);
  e.addTextChangedListener(new android.text.TextWatcher(){ public void beforeTextChanged(CharSequence a,int b,int c,int d){} public void onTextChanged(CharSequence a,int b,int c,int d){} public void afterTextChanged(android.text.Editable x){ p.edit().putString(k,x.toString().trim()).apply(); }}); }
 void button(String t,Runnable r){ Button b=new Button(this); b.setText(t); b.setOnClickListener(v->r.run()); b.setTextColor(0xffdff8ff); b.setBackground(panel(0xff0f2236,0xff2b6f8f)); LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=20; box.addView(b,lp); }
 void show(String s){ TextView t=new TextView(this); t.setText(s); t.setTextIsSelectable(true); t.setPadding(30,30,30,30); ScrollView v=new ScrollView(this); v.addView(t); new AlertDialog.Builder(this).setView(v).show(); }
}
