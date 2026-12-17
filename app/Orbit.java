package org.newalcommunity.orbit;
import android.app.Activity;
import android.os.*;
import android.net.*;
import android.net.wifi.*;
import android.content.*;
import android.provider.Settings;
import android.webkit.*;
import android.widget.Toast;
import android.view.KeyEvent;
import java.io.*;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.content.pm.ResolveInfo;
import java.util.*;

public class Orbit extends Activity {
 static final String ROOT="https://appassets.androidplatform.net/";
 WebView web;
 final Handler ui=new Handler(Looper.getMainLooper());
 boolean resumed,watching,defaultWatching,restarted;
 String previous="";
 final Runnable pending=()->{if(resumed)publish();};
 class Watch extends ConnectivityManager.NetworkCallback {
  void changed(){if(resumed){ui.removeCallbacks(pending);ui.postDelayed(pending,250);}}
  public void onAvailable(Network n){changed();}
  public void onCapabilitiesChanged(Network n,NetworkCapabilities c){changed();}
  public void onLost(Network n){changed();}
 }
 final Watch all=new Watch(),route=new Watch();
 void watch(boolean enable){
  ConnectivityManager cm=getSystemService(ConnectivityManager.class);
  if(enable){
   try{cm.registerNetworkCallback(new NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET).build(),all,ui);watching=true;}catch(RuntimeException ignored){}
   try{cm.registerDefaultNetworkCallback(route,ui);defaultWatching=true;}catch(RuntimeException ignored){}
   ui.post(pending);
  }else{
   if(watching)try{cm.unregisterNetworkCallback(all);}catch(RuntimeException ignored){}
   if(defaultWatching)try{cm.unregisterNetworkCallback(route);}catch(RuntimeException ignored){}
   watching=defaultWatching=false;ui.removeCallbacks(pending);
  }
 }
 void publish(){
  if(web==null)return;
  boolean wifi=false,lan=false,valid=false;
 int bars=-1,rssi=0,speed=0,freq=0;
  try{
   ConnectivityManager cm=getSystemService(ConnectivityManager.class);
   Network active=cm.getActiveNetwork();
   for(Network n:cm.getAllNetworks()){
    NetworkCapabilities c=cm.getNetworkCapabilities(n);
    if(c==null)continue;
    if(n.equals(active))valid=c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    if(c.hasTransport(NetworkCapabilities.TRANSPORT_VPN))continue;
    lan|=c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
    if(c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){
     wifi=true;
     if(c.getTransportInfo() instanceof WifiInfo){
      int db=((WifiInfo)c.getTransportInfo()).getRssi();
      WifiInfo wi=(WifiInfo)c.getTransportInfo();
      speed=wi.getLinkSpeed();freq=wi.getFrequency();
      if(db>-127&&db<0){bars=WifiManager.calculateSignalLevel(db,5);rssi=db;}
     }
    }
   }
  }catch(RuntimeException e){return;}
  String args=wifi+","+lan+","+valid+","+bars+","+rssi+","+speed+","+freq;
  if(!args.equals(previous)){previous=args;web.evaluateJavascript("window.netStatus&&netStatus("+args+")",null);}
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  android.widget.TextView splash=new android.widget.TextView(this);
  splash.setText("ORBIT    /    ORBIT");
  splash.setTextColor(0xff92e3ff);splash.setTextSize(28);
  splash.setBackgroundColor(0xff060b15);splash.setGravity(android.view.Gravity.CENTER);
  setContentView(splash);
 }
 final Runnable releaseHidden=()->{
   if(!resumed&&web!=null)web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT,true);
 };
 final Runnable unlockCheck=this::resumeReady;
 void resumeReady(){
  if(!resumed||isFinishing()||isDestroyed())return;
  if(!getSystemService(UserManager.class).isUserUnlocked()){
   ui.postDelayed(unlockCheck,400);return;
  }
  if(web==null)createWeb();
  ui.removeCallbacks(releaseHidden);web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT,false);web.onResume();watch(true);listenHeat(true);socMilli=null;showSoc();ui.post(sampleSoc);
  web.evaluateJavascript("window.orbitResume&&orbitResume()",null);
 }
 void createWeb(){
  web=new WebView(this);web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT,false);android.widget.FrameLayout parent=new android.widget.FrameLayout(this);
  parent.addView(web,new android.widget.FrameLayout.LayoutParams(-1,-1));
  android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
  shape.setColor(0);shape.setStroke(3,0xff92e3ff);shape.setCornerRadius(12f);
  android.view.View ring=new android.view.View(this);
  ring.setBackground(shape);ring.setVisibility(android.view.View.INVISIBLE);
  ring.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  parent.addView(ring,new android.widget.FrameLayout.LayoutParams(1,1));
  setContentView(parent);
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onConsoleMessage(ConsoleMessage msg){
    String line=msg.message();
    if(line==null||!line.startsWith("MSOS_RING "))return false;
    String[] p=line.substring(10).split(" ");
    if(p.length!=4){ring.setVisibility(android.view.View.INVISIBLE);return true;}
    try{
     int x=Integer.parseInt(p[0]),y=Integer.parseInt(p[1]),w=Integer.parseInt(p[2])-x,h=Integer.parseInt(p[3])-y;
     if(w<=0||h<=0||w>parent.getWidth()||h>parent.getHeight()){ring.setVisibility(android.view.View.INVISIBLE);return true;}
     android.widget.FrameLayout.LayoutParams lp=(android.widget.FrameLayout.LayoutParams)ring.getLayoutParams();
     if(lp.width!=w+10||lp.height!=h+10){lp.width=w+10;lp.height=h+10;lp.gravity=android.view.Gravity.LEFT|android.view.Gravity.TOP;ring.setLayoutParams(lp);}
     ring.setTranslationX(x-5);ring.setTranslationY(y-5);ring.setVisibility(android.view.View.VISIBLE);
    }catch(NumberFormatException ignored){ring.setVisibility(android.view.View.INVISIBLE);}
    return true;
   }
  });
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
  s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setSupportMultipleWindows(false);
  web.setWebViewClient(new WebViewClient(){
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){
    Uri u=req.getUrl();String p=u.getPath();
    if(!req.isForMainFrame()&&(ROOT+"daily").equals(u.toString())){
     try{
      java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL("https://science.nasa.gov/apod/").openConnection();
      c.setConnectTimeout(5500);c.setReadTimeout(7000);c.setInstanceFollowRedirects(false);
      try(InputStream in=c.getInputStream();ByteArrayOutputStream data=new ByteArrayOutputStream()){
       if(c.getResponseCode()!=200)throw new IOException();
       byte[] buf=new byte[8192];int count;
       while((count=in.read(buf))!=-1){if(data.size()+count>2000000)throw new IOException();data.write(buf,0,count);}
       return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(data.toByteArray()));
      }finally{c.disconnect();}
     }catch(IOException e){return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));}
    }
    if(!req.isForMainFrame()&&u.toString().startsWith("https://assets.science.nasa.gov/dynamicimage/assets/science/cds/apod/"))return null;
    if(ROOT.startsWith("https://"+u.getAuthority()+"/")&&"https".equals(u.getScheme())&&p!=null&&p.matches("/(index\\.html|[a-z0-9-]+\\.jpg)")){
     try{return new WebResourceResponse(p.endsWith("jpg")?"image/jpeg":"text/html","UTF-8",getAssets().open(p.substring(1)));}
     catch(IOException ignored){}
    }
    if(!req.isForMainFrame()&&"https".equals(u.getScheme())&&("epic.gsfc.nasa.gov".equals(u.getHost())||"api.open-meteo.com".equals(u.getHost())))return null;
    return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
   }
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){
    Uri u=req.getUrl();
    if(req.isForMainFrame()&&(ROOT+"index.html").equals(v.getUrl())&&"orbit".equals(u.getScheme()))open(u.getHost());
    else if("https".equals(u.getScheme())&&("science.nasa.gov".equals(u.getHost())||"epic.gsfc.nasa.gov".equals(u.getHost())||"open-meteo.com".equals(u.getHost())))launch(new Intent(Intent.ACTION_VIEW,u));
    return true;
   }
   public void onPageFinished(WebView w,String url){previous="";publish();heatListener.onThermalStatusChanged(thermal());showSoc();}
   public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){
    if(v!=web)return true;
    ((android.view.ViewGroup)v.getParent()).removeView(v);v.destroy();web=null;
    if(!resumed)setContentView(new android.view.View(Orbit.this));
    if((restarted&&detail.didCrash())||isFinishing()){finish();return true;}
    restarted=detail.didCrash();
    if(resumed)ui.post(()->{if(web==null&&resumed&&!isFinishing())createWeb();});
    return true;
   }
  });
  web.loadUrl(ROOT+"index.html");web.requestFocus();
 }
 void installed(){
  final Map<String,ResolveInfo> apps=new LinkedHashMap<>();
  for(String category:new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER,Intent.CATEGORY_LAUNCHER}){
   for(ResolveInfo r:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category),0)){
    String pkg=r.activityInfo.packageName;
    if(r.activityInfo.exported&&!pkg.equals(getPackageName()))apps.putIfAbsent(pkg,r);
   }
  }
  List<ResolveInfo> sorted=new ArrayList<>(apps.values());
  sorted.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
  String[] labels=new String[sorted.size()];
  for(int i=0;i<labels.length;i++)labels[i]=sorted.get(i).loadLabel(getPackageManager()).toString();
  web.evaluateJavascript("orbitPause()",null);
  new AlertDialog.Builder(this).setTitle("تطبيقاتي  ·  "+labels.length).setItems(labels,(d,i)->{
   android.content.pm.ActivityInfo a=sorted.get(i).activityInfo;
   if(!launch(Intent.makeMainActivity(new ComponentName(a.packageName,a.name))))unavailable();
  }).setNegativeButton("رجوع",null).setOnDismissListener(d->{if(resumed&&web!=null)web.evaluateJavascript("orbitResume()",null);}).show();
 }
 void ports(){
  StringBuilder rows=new StringBuilder();
  try{
   TvInputManager tm=getSystemService(TvInputManager.class);
   if(tm!=null)for(TvInputInfo info:tm.getTvInputList()){
    String label;
    switch(info.getType()){
     case TvInputInfo.TYPE_HDMI:label="HDMI";break;
     case TvInputInfo.TYPE_COMPOSITE:label="AV";break;
     case TvInputInfo.TYPE_TUNER:label="القنوات";break;
     default:continue;
    }
    int state=tm.getInputState(info.getId());
    String status=state==TvInputManager.INPUT_STATE_CONNECTED?"متصل":state==TvInputManager.INPUT_STATE_CONNECTED_STANDBY?"استعداد":"غير متصل";
    rows.append(label).append("   ").append(info.loadLabel(this)).append("    ·    ").append(status).append("\n");
   }
  }catch(RuntimeException ignored){}
  if(rows.length()==0)rows.append("تعذّرت قراءة حالة المداخل من أندرويد\n");
  try{
   int count=0;
   for(StorageVolume v:getSystemService(StorageManager.class).getStorageVolumes()){
    if(v.isRemovable()&&(Environment.MEDIA_MOUNTED.equals(v.getState())||Environment.MEDIA_MOUNTED_READ_ONLY.equals(v.getState())))count++;
   }
   rows.append("\nوحدات التخزين الخارجية المتاحة    ").append(count);
  }catch(RuntimeException ignored){rows.append("\nتعذّرت قراءة حالة التخزين الخارجي");}
  web.evaluateJavascript("orbitPause()",null);
  new AlertDialog.Builder(this).setTitle("المداخل والتخزين").setMessage(rows.toString()+"\n\nالحالة حسب أندرويد. يلزم اختبار الصورة والصوت من المصدر.")
   .setPositiveButton("المصادر",(d,i)->open("source")).setNeutralButton("الوسائط",(d,i)->open("media"))
   .setNegativeButton("رجوع",null).setOnDismissListener(d->{if(resumed&&web!=null)web.evaluateJavascript("orbitResume()",null);}).show();
 }
 long prevCpu,prevTime;
 boolean listening;
 final PowerManager.OnThermalStatusChangedListener heatListener=status->{
  if(resumed&&web!=null)web.evaluateJavascript("window.thermalUpdate&&thermalUpdate("+status+")",null);
 };
 int thermal(){
  try{return getSystemService(PowerManager.class).getCurrentThermalStatus();}catch(RuntimeException ex){return -1;}
 }
 void listenHeat(boolean start){
  try{
   PowerManager pm=getSystemService(PowerManager.class);
   if(start&&!listening){pm.addThermalStatusListener(getMainExecutor(),heatListener);listening=true;}
   if(!start&&listening){pm.removeThermalStatusListener(heatListener);listening=false;}
  }catch(RuntimeException ignored){}
 }
 final java.util.concurrent.ExecutorService sensor=java.util.concurrent.Executors.newSingleThreadExecutor();
 Integer socMilli;
 int epoch;
 static String line(String name) throws IOException{
  try(BufferedReader b=new BufferedReader(new FileReader("/sys/class/thermal/thermal_zone0/"+name),128)){
   String v=b.readLine();return v==null?"":v.trim();
  }
 }
 static Integer readSoc(){
  try{
   if(!"soc_thermal".equals(line("type")))return null;
   int v=Integer.parseInt(line("temp"));
   return v>=1000&&v<=150000?v:null;
  }catch(IOException|RuntimeException ex){return null;}
 }
 void showSoc(){
  if(resumed&&web!=null)web.evaluateJavascript("window.socUpdate&&socUpdate("+socMilli+")",null);
 }
 final Runnable sampleSoc=new Runnable(){
  public void run(){
   if(!resumed)return;
   final int token=epoch;
   sensor.execute(()->{
    Integer reading=readSoc();
    ui.post(()->{
     if(!resumed||token!=epoch)return;
     if(!java.util.Objects.equals(socMilli,reading)){socMilli=reading;showSoc();}
     ui.postDelayed(sampleSoc,reading!=null&&reading<65000?15000:5000);
    });
   });
  }
 };
 void health(boolean sample){
  long now=SystemClock.uptimeMillis(),ticks=android.os.Process.getElapsedCpuTime();
  long load=sample&&prevTime>0&&now>prevTime?Math.round(100d*(ticks-prevCpu)/(now-prevTime)):-1;
  prevCpu=ticks;prevTime=now;
  Runtime runtime=Runtime.getRuntime();
  long heap=(runtime.totalMemory()-runtime.freeMemory())/1048576;
  double degrees=socMilli==null?-1:socMilli/1000.0;
  ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();
  getSystemService(ActivityManager.class).getMemoryInfo(m);
  StatFs disk=new StatFs(getFilesDir().getPath());
  web.evaluateJavascript("healthPage("+m.availMem/1048576+","+m.totalMem/1048576+","+disk.getAvailableBytes()/1048576+","+disk.getTotalBytes()/1048576+","+m.lowMemory+","+thermal()+","+load+","+heap+","+degrees+","+SystemClock.elapsedRealtime()/60000+","+sample+")",null);
 }
 void unavailable(){Toast.makeText(this,"تعذّر فتح هذا الخيار على الجهاز",Toast.LENGTH_SHORT).show();}
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=44||result!=RESULT_OK||data==null||data.getData()==null)return;
  Uri uri=data.getData();
  if(!"content".equals(uri.getScheme()))return;
  Intent view=new Intent(this,Player.class).setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  if(!launch(view))open("usbmedia");
 }
 public static class Player extends Activity{
  android.widget.VideoView video;
  android.widget.MediaController controls;
  int position;
  boolean playing=true,ready;
  @Override protected void onCreate(Bundle state){
   super.onCreate(state);
   Uri uri=getIntent().getData();
   if(uri==null||!"content".equals(uri.getScheme())){finish();return;}
   if(state!=null){position=state.getInt("position");playing=state.getBoolean("playing",true);}
   android.widget.FrameLayout frame=new android.widget.FrameLayout(this);
   frame.setBackgroundColor(android.graphics.Color.BLACK);
   android.widget.TextView title=new android.widget.TextView(this);
   title.setText("♫   ORBIT     /     ORBIT");title.setGravity(17);title.setTextSize(30);
   title.setTextColor(0xffa3e7ff);frame.addView(title);
   video=new android.widget.VideoView(this);
   frame.addView(video,new android.widget.FrameLayout.LayoutParams(-1,-1,17));setContentView(frame);
   controls=new android.widget.MediaController(this);video.setMediaController(controls);controls.setAnchorView(frame);
   video.setOnPreparedListener(mp->{
    ready=true;if(mp.getVideoWidth()>0)title.setVisibility(android.view.View.GONE);
    if(position>0)video.seekTo(position);if(playing&&hasWindowFocus())video.start();
    controls.show(4000);
   });
   video.setOnCompletionListener(mp->finish());
   video.setOnErrorListener((mp,a,b)->{
    new AlertDialog.Builder(this).setMessage("تعذّر تشغيل الملف. افتحه بمشغّل التلفزيون؟")
      .setPositiveButton("فتح",(d,i)->{
       try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,getContentResolver().getType(uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}
       catch(RuntimeException ex){Toast.makeText(this,"لا يوجد مشغّل مناسب",Toast.LENGTH_SHORT).show();}
       finish();
      }).setNegativeButton("رجوع",(d,i)->finish()).setOnCancelListener(d->finish()).show();return true;
   });
   video.setVideoURI(uri);video.requestFocus();
  }
  @Override protected void onResume(){super.onResume();if(video!=null&&playing)video.start();}
  @Override protected void onPause(){if(ready&&video!=null){position=video.getCurrentPosition();playing=video.isPlaying();video.pause();}super.onPause();}
  @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("position",position);b.putBoolean("playing",playing);}
  @Override protected void onDestroy(){if(video!=null)video.stopPlayback();super.onDestroy();}
  @Override public boolean onKeyDown(int k,KeyEvent e){
   if(ready&&(k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_ENTER)){
    if(e.getRepeatCount()==0){if(video.isPlaying())video.pause();else video.start();controls.show(3000);}return true;
   }
   return super.onKeyDown(k,e);
  }
 }
 boolean launch(Intent i){
  if(i==null)return false;
  try{startActivity(i);return true;}catch(RuntimeException ex){return false;}
 }
 boolean startPackage(String pkg){
  return launch(getPackageManager().getLeanbackLaunchIntentForPackage(pkg))||launch(getPackageManager().getLaunchIntentForPackage(pkg));
 }
 void compatibility(){
  String[][] rows={{"YouTube","com.google.android.youtube.tv"},{"Netflix","com.netflix.ninja","com.netflix.mediaclient"},
   {"Google Play","com.android.vending"},{"المتصفح","com.seraphic.openinet.cvte"},{"الوسائط","com.cvte.tv.media"},
   {"Miracast","com.droidlogic.miracast"},{"MAXHUB","com.maxhub.screenshare.server.tv"},{"DLNA","com.cvte.dssshare.dlna"}};
  StringBuilder status=new StringBuilder();
  for(String[] row:rows){
   String state="ما ظهر مشغّل";
   for(int i=1;i<row.length;i++)try{
    if(getPackageManager().getLeanbackLaunchIntentForPackage(row[i])!=null){state="اختصار تلفزيون";break;}
    if(getPackageManager().getLaunchIntentForPackage(row[i])!=null)state="اختصار عادي";
   }catch(RuntimeException ex){state="تعذّر الفحص";}
   status.append(row[0]).append("  ·  ").append(state).append("\n");
  }
  showPanel(new AlertDialog.Builder(this).setTitle("توافق التطبيقات  ·  Newal Edition")
   .setMessage(status+"\nالفحص يعرض الاختصارات المتاحة فقط. جرّب تشغيل المحتوى للتأكد.")
   .setPositiveButton("رجوع",null).create());
 }
 void streaming(boolean yt){
  String pkg=yt?"com.google.android.youtube.tv":"com.netflix.ninja";
  if(startPackage(pkg)||(!yt&&startPackage("com.netflix.mediaclient")))return;
  showPanel(new AlertDialog.Builder(this).setTitle(yt?"YouTube":"Netflix")
   .setMessage("تعذّر تشغيل التطبيق. تقدر تتحقق من توفر نسخة متوافقة في Google Play.")
   .setNegativeButton("رجوع",null).setPositiveButton("عرض بالمتجر",(d,i)->{
    Intent page=new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id="+pkg)).setPackage("com.android.vending");
    if(!launch(page)&&!startPackage("com.android.vending"))unavailable();
   }).create());
 }
 void open(String k){
  if(k==null)return;
  String pkg=null;
  switch(k){
   case "apod":if(launch(new Intent(Intent.ACTION_VIEW,Uri.parse("https://science.nasa.gov/apod/"))))return;break;
   case "playfile":
    try{
     Intent choose=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"audio/*","video/*"});
     startActivityForResult(choose,44);return;
    }catch(ActivityNotFoundException|SecurityException ignored){open("usbmedia");return;}
   case "usbmedia":pkg="com.cvte.tv.media";break;
   case "mirror":pkg="com.droidlogic.miracast";break;
   case "maxhub":pkg="com.maxhub.screenshare.server.tv";break;
   case "dlna":pkg="com.cvte.dssshare.dlna";break;
   case "installed":installed();return;
   case "health":health(false);return;
   case "sample":health(true);return;
   case "compat":compatibility();return;
   case "guestlink":startActivity(new Intent(this,GuestLink.class));return;
   case "remote":remoteTest();return;
   case "ports":ports();return;
   case "manage":if(launch(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)))return;break;
   case "wifi":if(launch(new Intent(Settings.ACTION_WIFI_SETTINGS)))return;
   case "settings":if(launch(new Intent(Settings.ACTION_SETTINGS)))return;break;
   case "source":if(launch(new Intent(Intent.ACTION_VIEW,Uri.parse("alliance://start_signal")).setPackage("com.cvte.tv.globalui")))return;break;
   case "yt":streaming(true);return;
   case "nf":streaming(false);return;
   case "store":pkg="com.android.vending";break;
   case "web":pkg="com.seraphic.openinet.cvte";break;
   case "cast":pkg="com.droidlogic.miracast";break;
   case "media":pkg="com.cvte.tv.media";break;
   case "care":pkg="com.cvte.tv.steward";break;
   case "exit":finish();return;
   default:return;
  }
  if(pkg!=null&&(launch(getPackageManager().getLeanbackLaunchIntentForPackage(pkg))||launch(getPackageManager().getLaunchIntentForPackage(pkg))))return;
  unavailable();
 }
 @Override public void onBackPressed(){
  if(web==null)return;
  web.evaluateJavascript("window.orbitBack?orbitBack():false",v->{if(!"true".equals(v))finish();});
 }
 String shortcut(KeyEvent e){
  if(e.getAction()==KeyEvent.ACTION_MULTIPLE)return null;
  String code=KeyEvent.keyCodeToString(e.getKeyCode());
  if("KEYCODE_CVT_YOUTUBE".equals(code)||(e.getScanCode()==188&&e.getKeyCode()==KeyEvent.KEYCODE_BUTTON_3))return "yt";
  if("KEYCODE_CVT_NETFLIX".equals(code)||(e.getScanCode()==187&&e.getKeyCode()==KeyEvent.KEYCODE_BUTTON_4))return "nf";
  if("KEYCODE_IR_MOUSE".equals(code)||e.getScanCode()==1093)return "mouse";
  return null;
 }
 void showPanel(AlertDialog panel){
  if(web!=null)web.evaluateJavascript("window.orbitPause&&orbitPause()",null);
  panel.setOnDismissListener(d->{if(resumed&&web!=null)web.evaluateJavascript("window.orbitResume&&orbitResume()",null);});
  panel.show();
 }
 void remoteTest(){
  AlertDialog box=new AlertDialog(this){
   boolean seenMouse;
   @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent e){
    if(!seenMouse&&e.isFromSource(android.view.InputDevice.SOURCE_MOUSE)&&e.getActionMasked()==android.view.MotionEvent.ACTION_HOVER_MOVE){
     seenMouse=true;setMessage("وصلت حركة مؤشر الماوس من النظام");
    }
    return super.dispatchGenericMotionEvent(e);
   }
  };
  box.setTitle("فحص الريموت");
  box.setMessage("اضغط زراً أو حرّك الماوس. الرجوع يغلق الفحص. بعض الأزرار يعالجها التلفزيون مباشرة.");
  box.setButton(android.content.DialogInterface.BUTTON_NEGATIVE,"رجوع",(android.content.DialogInterface.OnClickListener)null);  box.setOnKeyListener((d,k,e)->{
   if(k==KeyEvent.KEYCODE_BACK||k==KeyEvent.KEYCODE_HOME||k==KeyEvent.KEYCODE_VOLUME_UP||k==KeyEvent.KEYCODE_VOLUME_DOWN||k==KeyEvent.KEYCODE_VOLUME_MUTE||k==KeyEvent.KEYCODE_POWER||k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_ENTER)return false;
   if(e.getAction()==KeyEvent.ACTION_DOWN){
    String action=shortcut(e);
    box.setMessage(KeyEvent.keyCodeToString(k)+"  /  "+e.getScanCode()+"\n"+("yt".equals(action)?"YouTube":"nf".equals(action)?"Netflix":"mouse".equals(action)?"مؤشر الشاشة الأصلي":"وصل الزر للتطبيق"));
   }
   return true;
  });
  showPanel(box);
 }
 @Override public boolean dispatchKeyEvent(KeyEvent e){
  if(e.getKeyCode()==KeyEvent.KEYCODE_MENU){
   if(e.getAction()==KeyEvent.ACTION_UP&&!e.isCanceled())open("guestlink");
   return true;
  }
  String action=shortcut(e);
  if(web!=null&&action!=null){
   if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0){
    if(action.equals("mouse"))web.evaluateJavascript("window.nativePointer&&nativePointer()",null);
    else open(action);
   }
   return true;
  }
  if(web!=null&&e.getKeyCode()==KeyEvent.KEYCODE_BUTTON_B){
   if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)onBackPressed();
   return true;
  }
  if(web!=null&&(e.getKeyCode()==KeyEvent.KEYCODE_DPAD_CENTER||e.getKeyCode()==KeyEvent.KEYCODE_ENTER||e.getKeyCode()==KeyEvent.KEYCODE_BUTTON_A||e.getKeyCode()==KeyEvent.KEYCODE_BUTTON_SELECT||e.getKeyCode()==KeyEvent.KEYCODE_NUMPAD_ENTER)){
   if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)web.evaluateJavascript("window.orbitOK&&orbitOK()",null);
   return true;
  }
  return super.dispatchKeyEvent(e);
 }
 @Override protected void onResume(){super.onResume();resumed=true;resumeReady();}
 @Override protected void onPause(){resumed=false;ui.removeCallbacks(unlockCheck);epoch++;ui.removeCallbacks(sampleSoc);listenHeat(false);watch(false);prevTime=0;if(web!=null){web.evaluateJavascript("window.orbitPause&&orbitPause()",null);web.onPause();ui.removeCallbacks(releaseHidden);ui.postDelayed(releaseHidden,12000);}super.onPause();}
 @Override protected void onDestroy(){sensor.shutdownNow();ui.removeCallbacksAndMessages(null);if(web!=null){((android.view.ViewGroup)web.getParent()).removeView(web);web.destroy();web=null;}super.onDestroy();}
}
