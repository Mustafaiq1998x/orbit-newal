package org.newalcommunity.orbit;

import android.app.Activity;
import android.os.*;
import android.content.*;
import android.provider.Settings;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.Locale;

/** Foreground only. No listener, remote control, pairing, settings writes or background tasks. */
public final class GuestLink extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private TextView network, address, reach, notes, facts;
    private int epoch;
    private boolean active;
    private int px(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int a,int b,int radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});
        d.setCornerRadius(px(radius));return d;
    }
    private TextView text(LinearLayout container,String value,int size,int color,boolean bold){
        TextView v=new TextView(this);
        v.setText(value);v.setTextSize(size);v.setTextColor(color);
        v.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        v.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
        v.setPadding(px(7),px(3),px(7),px(3));
        if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
        container.addView(v,new LinearLayout.LayoutParams(-1,-2));
        return v;
    }
    private View action(LinearLayout row,String label,Runnable run){
        TextView v=new TextView(this);
        v.setText(label);v.setTextSize(15);v.setGravity(Gravity.CENTER);
        v.setTextColor(0xffe6f4ff);v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setFocusable(true);v.setClickable(true);
        v.setBackground(bg(0xff15324c,0xff132940,12));
        v.setOnFocusChangeListener((view,f)->{
            v.setTextColor(f?0xff071725:0xffe6f4ff);
            v.setBackground(f?bg(0xff86ffed,0xff48dccf,12):bg(0xff15324c,0xff132940,12));
        });
        v.setOnClickListener(view->run.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,px(54),1);
        p.setMargins(px(4),px(7),px(4),px(4));row.addView(v,p);
        return v;
    }
    private void settings(String... options){
        for(String a:options){
            try{startActivity(new Intent(a));return;}
            catch(ActivityNotFoundException|SecurityException ignored){}
        }
        Toast.makeText(this,"النظام ما وفّر صفحة الإعدادات المطلوبة",Toast.LENGTH_SHORT).show();
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        ScrollView sc=new ScrollView(this);
        sc.setBackground(bg(0xff081226,0xff0b3242,0));
        sc.setFillViewport(true);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.setPadding(px(42),px(20),px(42),px(20));
        sc.addView(root,new ScrollView.LayoutParams(-1,-2));
        text(root,"ORBIT    /    NEWAL EDITION     •     1.0",14,0xff63e5dc,true);
        text(root,"اتصال الحاسبة بالشاشة",26,0xffffffff,true);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(px(13),px(8),px(13),px(8));box.setBackground(bg(0xff102a43,0xff0a1e31,16));
        root.addView(box,new LinearLayout.LayoutParams(-1,-2));
        network=text(box,"جاري قراءة الشبكة",17,0xffc1d5ec,false);
        address=text(box,"…",25,0xffffffff,true);
        address.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);address.setTextDirection(View.TEXT_DIRECTION_LTR);
        reach=text(box,"جاري فحص المنفذ المحلي",17,0xff7dffda,true);
        notes=text(box,"",15,0xffd7e7fa,false);
        facts=text(root,"",14,0xffbdd0e6,false);
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);root.addView(row,new LinearLayout.LayoutParams(-1,-2));
        View first=action(row,"إعدادات الشبكة",()->settings(Settings.ACTION_WIRELESS_SETTINGS,Settings.ACTION_WIFI_SETTINGS,Settings.ACTION_SETTINGS));
        action(row,"إعادة الفحص",this::refresh);
        if(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).resolveActivity(getPackageManager())!=null)
            action(row,"خيارات المطوّر",()->settings(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        action(row,"رجوع",this::finish);
        setContentView(sc);
        first.requestFocus();
    }
    static String addr(LinkProperties lp){
        if(lp!=null)for(LinkAddress a:lp.getLinkAddresses()){
            InetAddress ip=a.getAddress();
            if(ip instanceof Inet4Address && !ip.isLoopbackAddress() && !ip.isLinkLocalAddress()
              && !ip.isAnyLocalAddress())return ip.getHostAddress();
        }
        return null;
    }
    private final Runnable tick=this::refresh;
    private void refresh(){
        if(!active)return;
        handler.removeCallbacks(tick);
        int round=++epoch;
        worker.execute(()->{
            String found=null;
            String medium="ماكو اتصال محلي";
            try{
                ConnectivityManager cm=getSystemService(ConnectivityManager.class);
                Network def=cm.getActiveNetwork();
                for(Network n:cm.getAllNetworks()){
                    NetworkCapabilities caps=cm.getNetworkCapabilities(n);
                    if(caps==null||caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))continue;
                    boolean ethernet=caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
                    if(!ethernet&&!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))continue;
                    String local=addr(cm.getLinkProperties(n));
                    if(local==null)continue;
                    found=local;medium=ethernet?"الشبكة السلكية  ·  LAN":"الشبكة اللاسلكية  ·  Wi-Fi";
                    if(n.equals(def))break;
                }
            }catch(RuntimeException e){medium="تعذّرت قراءة حالة الشبكة";}
            // Check only this TV's loopback on its documented port. No commands or authentication.
            int listener;
            try(Socket socket=new Socket()){
                socket.connect(new InetSocketAddress(InetAddress.getByAddress(new byte[]{127,0,0,1}),5555),550);
                listener=1;
            }catch(ConnectException e){listener=0;}
             catch(IOException|SecurityException e){listener=-1;}
            long free=new StatFs(Environment.getDataDirectory().getAbsolutePath()).getAvailableBytes()/1048576L;
            String ip=found,desc=medium;
            int status=listener;
            handler.post(()->{
                if(!active||isFinishing()||epoch!=round)return;
                network.setText(desc);
                address.setText(ip==null?"IPv4  —":ip+"  ·  5555");
                reach.setTextColor(status==1?0xff87f8dc:0xffffca83);
                reach.setText(status==1?"منفذ 5555 يستقبل اتصالاً محلياً":status==0?"منفذ 5555 رفض الاتصال المحلي":"تعذّر التأكد من المنفذ المحلي");
                notes.setText(ip==null?"اربط الشاشة بنفس راوتر الحاسبة.":
                    status==1?"تابع التحقق من ADB على الحاسبة. فحص المنفذ وحده ما يثبت اتصال الحاسبة.":
                    "تحقّق من خيار ADB في إعدادات الشاشة. هذا الفحص ما يغيّر إعدادات الاتصال.");
                boolean onProduct=getApplicationInfo().sourceDir.startsWith("/product/");
                facts.setText((onProduct?"التطبيق من قسم product":"تثبيت تطبيق مستقل")+"    •    المتاح "+free+" MiB    •    وقت التشغيل "+(SystemClock.elapsedRealtime()/60000)+" دقيقة");
                handler.postDelayed(tick,10000);
            });
        });
    }
    @Override protected void onResume(){super.onResume();active=true;refresh();}
    @Override protected void onPause(){active=false;epoch++;handler.removeCallbacks(tick);super.onPause();}
    @Override protected void onDestroy(){worker.shutdownNow();handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
