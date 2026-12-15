package com.skydive.android;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;
public class MainActivity extends Activity {
 private static final int REQ=4102;private EditText endpoint,model,key,task;private TextView status,perm;private Button run,pause;private ExecutorService worker=Executors.newSingleThreadExecutor();private volatile boolean paused=false;private AgentEngine engine;
 private final int bg=Color.rgb(10,13,24),panel=Color.rgb(22,27,45),accent=Color.rgb(139,124,255),white=Color.rgb(241,243,255),muted=Color.rgb(160,169,194);
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);ui();}
 private void ui(){
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(bg);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(22),dp(20),dp(28));sc.addView(root);setContentView(sc);
  root.addView(label("SKYDIVE",30,true,white));root.addView(label("ANDROID AGENT · 设备端自主操作",12,true,accent),lp(0,3,0,18));root.addView(label("把任务交给 AI。它观察屏幕、规划步骤并操作手机；你始终可以暂停或接管。",15,false,muted),lp(0,0,0,18));
  title(root,"01  连接模型");endpoint=field("API 地址","https://api.openai.com",false);root.addView(endpoint,lp(0,7,0,8));model=field("视觉模型名称","gpt-4o-mini",false);root.addView(model,lp(0,0,0,8));key=field("API Key（仅本次运行保存在内存）","",true);root.addView(key,lp(0,0,0,7));root.addView(label("屏幕截图会发送到你填写的模型服务商。请勿在银行、密码、验证码或私人消息页面运行。",12,false,muted),lp(2,0,0,18));
  title(root,"02  授权设备操作");Button a=button("开启无障碍操作服务",panel,white);root.addView(a,lp(0,7,0,8));a.setOnClickListener(v->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));Button c=button("开启屏幕观察（系统会弹出授权）",panel,white);root.addView(c,lp(0,0,0,8));c.setOnClickListener(v->{MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);startActivityForResult(m.createScreenCaptureIntent(),REQ);});perm=label("请先开启无障碍服务和屏幕观察。",12,false,muted);root.addView(perm,lp(0,0,0,18));
  title(root,"03  下达任务");task=new EditText(this);task.setTextColor(white);task.setHintTextColor(muted);task.setHint("例如：打开浏览器，搜索一个公开信息并总结。");task.setGravity(Gravity.TOP|Gravity.START);task.setMinLines(4);task.setPadding(dp(14),dp(13),dp(14),dp(13));task.setBackground(round(panel,14));root.addView(task,lp(0,8,0,12));run=button("▶  开始执行",accent,Color.WHITE);root.addView(run,lp(0,0,0,8));run.setOnClickListener(v->startTask());pause=button("Ⅱ  暂停 / 继续",panel,white);root.addView(pause,lp(0,0,0,12));pause.setOnClickListener(v->{paused=!paused;pause.setText(paused?"▶  继续执行":"Ⅱ  暂停 / 继续");setStatus(paused?"已暂停。你可以手动操作手机。":"已继续执行。");});
  root.addView(label("运行状态",13,true,white),lp(0,5,0,6));status=label("待命中。",13,false,muted);status.setPadding(dp(14),dp(13),dp(14),dp(13));status.setBackground(round(panel,12));root.addView(status);root.addView(label("每轮最多 15 步。高风险操作应由你手动处理。系统授权可随时撤销。",11,false,muted),lp(0,16,0,0));
 }
 private void startTask(){String e=endpoint.getText().toString().trim(),m=model.getText().toString().trim(),k=key.getText().toString().trim(),t=task.getText().toString().trim();if(k.isEmpty()||t.isEmpty()){setStatus("请填写 API Key 和任务。");return;}if(SkydiveAccessibilityService.get()==null){setStatus("请先启用无障碍服务。");return;}if(ScreenCaptureService.get()==null||ScreenCaptureService.latestFrame==null){setStatus("请先开启屏幕观察。");return;}paused=false;run.setEnabled(false);engine=new AgentEngine(e,m,k,new AgentEngine.Listener(){public void onStatus(String s){runOnUiThread(()->setStatus(s));}public boolean isPaused(){return paused;}});worker.execute(()->{try{engine.run(t);}catch(Exception ex){runOnUiThread(()->setStatus("执行失败："+ex.getMessage()));}finally{runOnUiThread(()->run.setEnabled(true));}});}
 private void setStatus(String s){status.setText(s);}
 @Override protected void onActivityResult(int r,int code,Intent data){super.onActivityResult(r,code,data);if(r==REQ){if(code==RESULT_OK&&data!=null){Intent i=new Intent(this,ScreenCaptureService.class);i.putExtra("resultCode",code);i.putExtra("data",data);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);perm.setText("已请求屏幕共享，请保持系统共享提示可见。");}else perm.setText("屏幕共享未授权。");}}
 private TextView label(String s,int z,boolean b,int c){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(b)t.setTypeface(null,1);return t;}private void title(LinearLayout r,String s){r.addView(label(s,14,true,accent),lp(0,2,0,4));}
 private EditText field(String h,String v,boolean secret){EditText e=new EditText(this);e.setSingleLine(true);e.setText(v);e.setHint(h);e.setTextColor(white);e.setHintTextColor(muted);e.setPadding(dp(14),dp(11),dp(14),dp(11));e.setBackground(round(panel,12));if(secret)e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);return e;}
 private Button button(String s,int c,int tc){Button b=new Button(this);b.setText(s);b.setTextColor(tc);b.setAllCaps(false);b.setTextSize(14);b.setBackground(round(c,14));return b;}private android.graphics.drawable.GradientDrawable round(int c,int r){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
 private LinearLayout.LayoutParams lp(int l,int t,int r,int b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(dp(l),dp(t),dp(r),dp(b));return p;}private int dp(float v){return(int)(v*getResources().getDisplayMetrics().density+.5f);}
 @Override protected void onDestroy(){if(engine!=null)engine.stop();worker.shutdownNow();super.onDestroy();}
}
