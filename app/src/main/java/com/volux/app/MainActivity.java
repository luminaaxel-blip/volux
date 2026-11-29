package com.volux.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    private android.content.SharedPreferences prefs;
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("volux", MODE_PRIVATE);
        getWindow().setStatusBarColor(Color.rgb(12,14,18));
        getWindow().setNavigationBarColor(Color.rgb(12,14,18));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(30),dp(22),dp(24));
        root.setBackgroundColor(Color.rgb(12,14,18));

        TextView logo = new TextView(this);
        logo.setText("VOLUX"); logo.setTextColor(Color.WHITE); logo.setTextSize(30);
        logo.setTypeface(null,1); root.addView(logo);
        TextView sub = new TextView(this);
        sub.setText("Kontrol layar dan suara dalam satu sentuhan.");
        sub.setTextColor(0xff9ca6b4); sub.setTextSize(13);
        sub.setPadding(0,dp(4),0,dp(24)); root.addView(sub);

        TextView section = heading("TOMBOL MELAYANG"); root.addView(section);
        TextView info = body("Tombol kecil transparan. Geser ke posisi mana pun dan posisinya akan tetap di sana.");
        root.addView(info);

        addSettingLabel(root,"Transparansi tombol");
        SeekBar opacity = new SeekBar(this);
        opacity.setMax(100); opacity.setProgress(prefs.getInt("opacity",18));
        root.addView(opacity);
        TextView opVal = body(opacity.getProgress()+"%");
        root.addView(opVal);
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int v,boolean u){ opVal.setText(v+"%"); prefs.edit().putInt("opacity",v).apply(); }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){ notifyService(); }
        });

        addSettingLabel(root,"Ukuran tombol");
        SeekBar size = new SeekBar(this); size.setMax(40); size.setProgress(prefs.getInt("size",8));
        root.addView(size);
        TextView sizeVal = body((40+size.getProgress())+" dp"); root.addView(sizeVal);
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int v,boolean u){ sizeVal.setText((40+v)+" dp"); prefs.edit().putInt("size",v).apply(); }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){ notifyService(); }
        });

        TextView brightness = heading("IZIN KECERAHAN"); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2); bp.topMargin=dp(24); root.addView(brightness,bp);
        root.addView(body("Agar slider kiri bisa mengatur kecerahan layar, izinkan VOLUX mengubah pengaturan sistem."));
        Button permission = button("IZINKAN PENGATURAN KECERAHAN");
        root.addView(permission); permission.setOnClickListener(v->{
            if(Build.VERSION.SDK_INT>=23 && !Settings.System.canWrite(this)){
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:"+getPackageName())));
            } else Toast.makeText(this,"Izin kecerahan sudah aktif",Toast.LENGTH_SHORT).show();
        });

        TextView floating = heading("KONTROL MELAYANG"); LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2); fp.topMargin=dp(24); root.addView(floating,fp);
        Button start=button("AKTIFKAN VOLUX"); root.addView(start); start.setOnClickListener(v->{
            if(Build.VERSION.SDK_INT>=23 && !Settings.canDrawOverlays(this)){
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
                Toast.makeText(this,"Izinkan tampil di atas aplikasi, lalu tekan Aktifkan lagi.",Toast.LENGTH_LONG).show(); return;
            }
            Intent i=new Intent(this,FloatingVolumeService.class);
            if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
        });
        Button stop=button("MATIKAN VOLUX"); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(48)); sp.topMargin=dp(8); root.addView(stop,sp);
        stop.setOnClickListener(v->stopService(new Intent(this,FloatingVolumeService.class)));

        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(root); setContentView(scroll);
    }
    private void notifyService(){ if(Settings.canDrawOverlays(this)){ Intent i=new Intent(this,FloatingVolumeService.class); if(Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i); } }
    private TextView heading(String s){ TextView t=new TextView(this); t.setText(s); t.setTextColor(0xffaeb8c6); t.setTextSize(11); t.setTypeface(null,1); t.setPadding(0,dp(8),0,dp(5)); return t; }
    private TextView body(String s){ TextView t=new TextView(this); t.setText(s); t.setTextColor(0xff8f9aa9); t.setTextSize(12); t.setPadding(0,0,0,dp(10)); return t; }
    private void addSettingLabel(LinearLayout r,String s){ TextView t=heading(s); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(12); r.addView(t,p); }
    private Button button(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setBackground(round(0xff26313d,14)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48)); p.topMargin=dp(10); b.setLayoutParams(p); return b; }
    private GradientDrawable round(int c,int r){ GradientDrawable d=new GradientDrawable(); d.setColor(c); d.setCornerRadius(dp(r)); return d; }
}