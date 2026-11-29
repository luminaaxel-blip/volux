package com.volux.app;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class FloatingVolumeService extends Service {
    private WindowManager wm; private AudioManager audio;
    private View bubble,panel; private WindowManager.LayoutParams bubbleLp,panelLp;
    private boolean opened=false; private int selected=AudioManager.STREAM_MUSIC;
    private final int[] streams={AudioManager.STREAM_MUSIC,AudioManager.STREAM_RING,AudioManager.STREAM_NOTIFICATION,AudioManager.STREAM_ALARM,AudioManager.STREAM_SYSTEM};
    private final String[] names={"Media","Dering","Notifikasi","Alarm","Sistem"};
    private final int[] icons={0x266b,0x266a,0x25c6,0x25f7,0x2699};
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(){super.onCreate(); wm=(WindowManager)getSystemService(WINDOW_SERVICE); audio=(AudioManager)getSystemService(AUDIO_SERVICE); startForeground(9,notification()); showBubble();}
    private Notification notification(){
        String ch="volux_float";
        if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(ch,"VOLUX",NotificationManager.IMPORTANCE_LOW); ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,ch):new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_lock_silent_mode_off).setContentTitle("VOLUX aktif").setContentText("Kontrol melayang berjalan").setOngoing(true).build();
    }
    private int winType(){return Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;}
    private void showBubble(){
        android.content.SharedPreferences p=getSharedPreferences("volux",MODE_PRIVATE);
        int size=40+p.getInt("size",8), alpha=p.getInt("opacity",18);
        TextView b=new TextView(this); b.setText("·"); b.setTextSize(25); b.setGravity(Gravity.CENTER); b.setTextColor(Color.argb(Math.max(12,alpha*255/100),255,255,255));
        GradientDrawable bg=new GradientDrawable(); bg.setShape(GradientDrawable.OVAL); bg.setColor(Color.argb(alpha*110/100,180,190,205)); bg.setStroke(dp(1),Color.argb(alpha*180/100,255,255,255)); b.setBackground(bg);
        bubble=b;
        bubbleLp=new WindowManager.LayoutParams(dp(size),dp(size),winType(),WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        bubbleLp.gravity=Gravity.TOP|Gravity.LEFT; bubbleLp.x=p.getInt("x",dp(120)); bubbleLp.y=p.getInt("y",dp(260));
        b.setOnTouchListener(new View.OnTouchListener(){float sx,sy;int ox,oy;boolean moved;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getAction()==0){sx=e.getRawX();sy=e.getRawY();ox=bubbleLp.x;oy=bubbleLp.y;moved=false;return true;}
                if(e.getAction()==2){int dx=(int)(e.getRawX()-sx),dy=(int)(e.getRawY()-sy);if(Math.abs(dx)+Math.abs(dy)>dp(4))moved=true;
                    int sw=getResources().getDisplayMetrics().widthPixels,sh=getResources().getDisplayMetrics().heightPixels;
                    bubbleLp.x=Math.max(0,Math.min(sw-dp(size),ox+dx));bubbleLp.y=Math.max(0,Math.min(sh-dp(size),oy+dy));
                    try{wm.updateViewLayout(bubble,bubbleLp);}catch(Exception ignored){} return true;}
                if(e.getAction()==1){if(moved)getSharedPreferences("volux",MODE_PRIVATE).edit().putInt("x",bubbleLp.x).putInt("y",bubbleLp.y).apply();else toggle();return true;}return true;
            }});
        wm.addView(b,bubbleLp);
    }
    private void toggle(){if(opened)hide();else showPanel();}
    private void showPanel(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(dp(14),dp(14),dp(14),dp(12));
        GradientDrawable bg=new GradientDrawable();bg.setColor(Color.argb(245,25,28,35));bg.setCornerRadius(dp(24));bg.setStroke(dp(1),Color.argb(70,255,255,255));root.setBackground(bg);root.setElevation(dp(14));
        LinearLayout sliders=new LinearLayout(this);sliders.setGravity(Gravity.CENTER);sliders.setOrientation(LinearLayout.HORIZONTAL);root.addView(sliders,new LinearLayout.LayoutParams(dp(150),dp(190)));
        sliders.addView(makeSlider(true),new LinearLayout.LayoutParams(dp(62),dp(184)));
        View gap=new View(this);sliders.addView(gap,new LinearLayout.LayoutParams(dp(10),1));
        sliders.addView(makeSlider(false),new LinearLayout.LayoutParams(dp(62),dp(184)));
        LinearLayout selector=new LinearLayout(this);selector.setGravity(Gravity.CENTER);selector.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams selp=new LinearLayout.LayoutParams(-1,-2);selp.topMargin=dp(8);root.addView(selector,selp);
        for(int i=0;i<names.length;i++){final int ix=i;TextView chip=new TextView(this);chip.setText(names[i]);chip.setTextSize(9);chip.setGravity(Gravity.CENTER);chip.setTextColor(i==indexOf(selected)?Color.WHITE:0xff929aa8);chip.setPadding(dp(4),dp(7),dp(4),dp(7));chip.setBackground(i==indexOf(selected)?pill(0xff3d4654):pill(Color.TRANSPARENT));selector.addView(chip,new LinearLayout.LayoutParams(0,dp(30),1));chip.setOnClickListener(v->{selected=streams[ix];hide();showPanel();});}
        TextView close=new TextView(this);close.setText("×");close.setTextColor(0xff929aa8);close.setTextSize(18);close.setGravity(Gravity.CENTER);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,dp(24));root.addView(close,cp);close.setOnClickListener(v->hide());
        panel=root;panelLp=new WindowManager.LayoutParams(dp(180),WindowManager.LayoutParams.WRAP_CONTENT,winType(),WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        panelLp.gravity=Gravity.TOP|Gravity.LEFT;
        int sw=getResources().getDisplayMetrics().widthPixels,sh=getResources().getDisplayMetrics().heightPixels;
        panelLp.x=Math.max(0,Math.min(sw-dp(180),bubbleLp.x-dp(65)));
        panelLp.y=Math.max(dp(8),bubbleLp.y-dp(235));
        wm.addView(panel,panelLp);opened=true;
    }
    private int indexOf(int s){for(int i=0;i<streams.length;i++)if(streams[i]==s)return i;return 0;}
    private GradientDrawable pill(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(20));return d;}
    private View makeSlider(boolean brightness){
        LinearLayout col=new LinearLayout(this);col.setGravity(Gravity.CENTER);col.setOrientation(LinearLayout.VERTICAL);
        VerticalBar bar=new VerticalBar(this);bar.brightness=brightness;bar.setMax(100);
        if(brightness){int val=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,128);bar.setProgress(Math.round(val*100f/255));}
        else {int max=audio.getStreamMaxVolume(selected);bar.setMax(max);bar.setProgress(audio.getStreamVolume(selected));}
        col.addView(bar,new LinearLayout.LayoutParams(dp(48),dp(148)));
        TextView ico=new TextView(this);ico.setText(brightness?"☼":"◖))");ico.setTextColor(Color.WHITE);ico.setTextSize(18);ico.setGravity(Gravity.CENTER);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(28));ip.topMargin=dp(3);col.addView(ico,ip);
        bar.setOnProgressChanged(value->{if(brightness){if(Settings.System.canWrite(this))Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,Math.max(5,Math.min(255,value*255/100)));}else audio.setStreamVolume(selected,value,0);});
        return col;
    }
    private void hide(){if(panel!=null){try{wm.removeView(panel);}catch(Exception ignored){}panel=null;}opened=false;}
    @Override public int onStartCommand(Intent i,int f,int id){if(bubble!=null){try{wm.removeView(bubble);}catch(Exception ignored){}bubble=null;showBubble();}return START_STICKY;}
    @Override public void onDestroy(){hide();if(bubble!=null){try{wm.removeView(bubble);}catch(Exception ignored){}}super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}

    private interface BarListener { void change(int value); }
    private class VerticalBar extends View {
        boolean brightness;int max=100,progress=50;Paint paint=new Paint(3);BarListener listener;
        VerticalBar(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void setMax(int m){max=Math.max(1,m);invalidate();}void setProgress(int p){progress=Math.max(0,Math.min(max,p));invalidate();}int getProgress(){return progress;}
        void setOnProgressChanged(BarListener l){listener=l;}
        protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),cx=w/2,top=dp(2),bottom=h-dp(2),rad=w/2;
            paint.setColor(0xff41454d);c.drawRoundRect(0,top,w,bottom,rad,rad,paint);
            float fill=(bottom-top)*progress/max;paint.setColor(brightness?0xff777d87:Color.WHITE);
            c.save();c.clipRect(0,bottom-fill,w,bottom);c.drawRoundRect(0,top,w,bottom,rad,rad,paint);c.restore();
        }
        public boolean onTouchEvent(MotionEvent e){if(e.getAction()==0||e.getAction()==2){float ratio=1-Math.max(0,Math.min(1,e.getY()/getHeight()));progress=Math.round(ratio*max);invalidate();if(listener!=null)listener.change(progress);return true;}return true;}
    }
}