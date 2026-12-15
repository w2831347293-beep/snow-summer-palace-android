package com.skydive.android;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int REQ_CAPTURE=4102;
    private EditText endpoint,model,key,task;
    private TextView status,permissionStatus;
    private Button runButton,pauseButton,stopButton;
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private volatile boolean paused=false;
    private AgentEngine engine;
    private final int bg=Color.rgb(10,13,24), panel=Color.rgb(22,27,45), accent=Color.rgb(139,124,255), white=Color.rgb(241,243,255), muted=Color.rgb(160,169,194);

    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);buildUi();}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(bg);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(22),dp(20),dp(28));scroll.addView(root);setContentView(scroll);
        root.addView(label("SKYDIVE",30,true,white));root.addView(label("ANDROID AGENT  ·  设备端自主操作",12,true,accent),space(0,3,0,20));
        root.addView(label("把任务交给 AI。它观察屏幕、规划步骤并操作手机；你始终可以暂停或接管。",15,false,muted),space(0,0,0,18));
        cardTitle(root,"01  连接模型");
        endpoint=field("火山方舟 API 地址","https://ark.cn-beijing.volces.com/api/v3",false);root.addView(endpoint,space(0,7,0,8));
        model=field("豆包视觉模型 ID","doubao-seed-2-1-pro-260915",false);root.addView(model,space(0,0,0,8));
        key=field("API Key（仅本次运行保存在内存）","",true);key.setSaveEnabled(false);root.addView(key,space(0,0,0,7));
        root.addView(label("默认接入火山方舟豆包视觉模型。先在火山方舟开通模型并创建 API Key；模型 ID 必须与你账号实际开通的模型/推理接入点一致。屏幕截图会上传给火山方舟，请勿在敏感页面运行。",12,false,muted),space(2,0,0,18));
        cardTitle(root,"02  授权设备操作");
        Button access=button("开启无障碍操作服务",panel,white);root.addView(access,space(0,7,0,8));access.setOnClickListener(v->startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button capture=button("开启屏幕观察（系统会弹出授权）",panel,white);root.addView(capture,space(0,0,0,8));capture.setOnClickListener(v->{MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);startActivityForResult(m.createScreenCaptureIntent(),REQ_CAPTURE);});
        permissionStatus=label("请先开启无障碍服务和屏幕观察。",12,false,muted);root.addView(permissionStatus,space(0,0,0,18));
        cardTitle(root,"03  下达任务");
        task=new EditText(this);task.setTextColor(white);task.setHintTextColor(muted);task.setHint("例如：打开浏览器，搜索今天的天气并总结。先从简单、低风险任务开始。");task.setGravity(Gravity.TOP|Gravity.START);task.setMinLines(4);task.setPadding(dp(14),dp(13),dp(14),dp(13));task.setBackground(round(panel,14));root.addView(task,space(0,8,0,12));
        runButton=button("▶  开始执行",accent,Color.WHITE);root.addView(runButton,space(0,0,0,8));runButton.setOnClickListener(v->startTask());
        pauseButton=button("Ⅱ  暂停 / 继续",panel,white);root.addView(pauseButton,space(0,0,0,8));pauseButton.setOnClickListener(v->{paused=!paused;pauseButton.setText(paused?"▶  继续执行":"Ⅱ  暂停 / 继续");setStatus(paused?"已暂停。你可以手动操作手机。":"已继续执行。");});
        stopButton=button("■  停止任务并关闭屏幕观察",Color.rgb(75,42,55),white);root.addView(stopButton,space(0,0,0,12));stopButton.setOnClickListener(v->stopEverything("已停止任务并关闭屏幕观察。"));
        root.addView(label("运行状态",13,true,white),space(0,5,0,6));status=label("待命中。",13,false,muted);status.setPadding(dp(14),dp(13),dp(14),dp(13));status.setBackground(round(panel,12));root.addView(status);
        root.addView(label("安全提示：每轮最多 12 个动作；发送、付款、删除、安装和权限变更等高风险操作应由你人工处理。系统授权可随时撤销。",11,false,muted),space(0,16,0,0));
    }
    private void startTask(){
        String e=endpoint.getText().toString().trim(),m=model.getText().toString().trim(),k=key.getText().toString().trim(),t=task.getText().toString().trim();
        if(k.isEmpty()||t.isEmpty()||m.isEmpty()){setStatus("请填写豆包模型 ID、API Key 和任务内容。");return;}\n        if(!e.startsWith("https://")||e.length()<16){setStatus("API 地址必须是有效的 HTTPS 地址。");return;}
        if(engine!=null){setStatus("已有任务正在运行，请先停止。");return;}
        if(SkydiveAccessibilityService.get()==null){setStatus("尚未启用无障碍服务。请先完成第 02 步。");return;}
        if(ScreenCaptureService.get()==null||ScreenCaptureService.copyLatestFrame()==null){setStatus("尚未开启屏幕观察，或尚未采集到第一帧。");return;}
        paused=false;pauseButton.setText("Ⅱ  暂停 / 继续");runButton.setEnabled(false);
        AgentEngine active=new AgentEngine(e,m,k,new AgentEngine.Listener(){public void onStatus(String s){runOnUiThread(()->setStatus(s));}public boolean isPaused(){return paused;}});
        engine=active;
        executor.execute(()->{try{active.run(t);}catch(InterruptedException ex){Thread.currentThread().interrupt();}catch(Exception ex){if(engine==active)runOnUiThread(()->setStatus("执行失败："+ex.getMessage()));}finally{runOnUiThread(()->{if(engine==active)engine=null;runButton.setEnabled(true);});}});
    }
    private void stopEverything(String message){
        paused=false;AgentEngine active=engine;engine=null;if(active!=null)active.stop();
        stopService(new Intent(this,ScreenCaptureService.class));
        if(permissionStatus!=null)permissionStatus.setText("屏幕观察已关闭。下次使用需重新授权。");
        setStatus(message);if(runButton!=null)runButton.setEnabled(true);
    }
    private void setStatus(String s){if(status!=null)status.setText(s);}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==REQ_CAPTURE){if(result==RESULT_OK&&data!=null){Intent i=new Intent(this,ScreenCaptureService.class);i.putExtra("resultCode",result);i.putExtra("data",data);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);permissionStatus.setText("已请求屏幕共享。请保持系统共享提示可见。");}else permissionStatus.setText("屏幕共享未授权。");}}
    private TextView label(String s,int size,boolean bold,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private void cardTitle(LinearLayout root,String s){root.addView(label(s,14,true,accent),space(0,2,0,4));}
    private EditText field(String hint,String value,boolean secret){EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setHint(hint);e.setTextColor(white);e.setHintTextColor(muted);e.setPadding(dp(14),dp(11),dp(14),dp(11));e.setBackground(round(panel,12));if(secret)e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);return e;}
    private Button button(String s,int color,int textColor){Button b=new Button(this);b.setText(s);b.setTextColor(textColor);b.setAllCaps(false);b.setTextSize(14);b.setBackground(round(color,14));return b;}
    private android.graphics.drawable.GradientDrawable round(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private LinearLayout.LayoutParams space(int l,int t,int r,int b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(dp(l),dp(t),dp(r),dp(b));return p;}
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    @Override protected void onDestroy(){stopEverything("应用已退出。");executor.shutdownNow();super.onDestroy();}
}
