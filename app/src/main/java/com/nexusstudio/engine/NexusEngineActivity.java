package com.nexusstudio.engine;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.nexusstudio.engine.engine.core.NexusEngine;
import com.nexusstudio.engine.engine.core.Scene;
import com.nexusstudio.engine.engine.render.Engine2DPreviewView;
import com.nexusstudio.engine.engine.render.EnginePreviewView;

/** Nexus Engine foundation dashboard and renderer prototype playground. */
public final class NexusEngineActivity extends AppCompatActivity {
    private FrameLayout previewHost;
    private EnginePreviewView preview3D;
    private Engine2DPreviewView preview2D;
    private NexusEngine engine;
    private TextView tab2D, tab3D, status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(12,16,29));
        getWindow().setNavigationBarColor(Color.rgb(12,16,29));
        engine = new NexusEngine();
        Scene scene = new Scene("Main Scene");
        scene.createObject("Camera");
        scene.createObject("Player");
        scene.createObject("Directional Light");
        engine.setScene(scene);
        engine.start();
        buildUi();
        show2D();
    }

    private void buildUi() {
        float d=getResources().getDisplayMetrics().density;
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding((int)(18*d),(int)(16*d),(int)(18*d),(int)(16*d));
        root.setBackgroundColor(Color.rgb(12,16,29));
        TextView back=label("‹   Nexus Studio",14,0xFF9AA8C7,false);
        back.setPadding(0,0,0,(int)(14*d)); back.setOnClickListener(v->finish()); root.addView(back);
        TextView title=label("Nexus Engine",27,0xFFE8EEFF,true); root.addView(title);
        TextView sub=label("ENGINE CORE  •  "+NexusEngine.VERSION,11,0xFF00DFA0,true);
        sub.setPadding(0,(int)(4*d),0,(int)(18*d)); root.addView(sub);
        LinearLayout tabs=new LinearLayout(this); tabs.setOrientation(LinearLayout.HORIZONTAL);
        tab2D=tab("2D Preview"); tab3D=tab("3D Preview");
        tabs.addView(tab2D,new LinearLayout.LayoutParams(0,(int)(44*d),1));
        tabs.addView(tab3D,new LinearLayout.LayoutParams(0,(int)(44*d),1));
        root.addView(tabs);
        previewHost=new FrameLayout(this);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,0,1f);
        pp.topMargin=(int)(12*d); pp.bottomMargin=(int)(12*d); root.addView(previewHost,pp);
        status=label("Scene: Main Scene   •   Objects: 3",12,0xFF9AA8C7,false);
        root.addView(status);
        TextView info=label("Custom 2D Canvas renderer + native OpenGL ES 2.0 3D prototype. No third-party game engine.",12,0xFF7583A5,false);
        info.setPadding(0,(int)(8*d),0,0); root.addView(info);
        setContentView(root);
        tab2D.setOnClickListener(v->show2D()); tab3D.setOnClickListener(v->show3D());
    }
    private TextView label(String text,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(text); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private TextView tab(String text) {
        TextView t=label(text,14,0xFFE8EEFF,true); t.setGravity(Gravity.CENTER);
        t.setBackground(round(0xFF202B43,12)); return t;
    }
    private GradientDrawable round(int color,int radius) {
        GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(radius*getResources().getDisplayMetrics().density); return g;
    }
    private void show2D() {
        if(preview3D!=null){preview3D.onPause(); preview3D.dispose(); preview3D=null;}
        previewHost.removeAllViews(); preview2D=new Engine2DPreviewView(this); previewHost.addView(preview2D);
        tab2D.setTextColor(0xFF00E59A); tab3D.setTextColor(0xFF9AA8C7);
        status.setText("2D Scene: Main Scene   •   Sprite preview active");
    }
    private void show3D() {
        if(preview2D!=null){previewHost.removeView(preview2D); preview2D=null;}
        previewHost.removeAllViews(); preview3D=new EnginePreviewView(this); previewHost.addView(preview3D);
        preview3D.onResume(); tab3D.setTextColor(0xFF00E59A); tab2D.setTextColor(0xFF9AA8C7);
        status.setText("3D Scene: Main Scene   •   OpenGL ES 2.0 renderer active");
    }
    @Override protected void onPause(){ if(preview3D!=null) preview3D.onPause(); super.onPause(); engine.pause(); }
    @Override protected void onResume(){ super.onResume(); if(engine!=null)engine.start(); if(preview3D!=null)preview3D.onResume(); }
    @Override protected void onDestroy(){ if(preview3D!=null)preview3D.dispose(); if(engine!=null)engine.dispose(); super.onDestroy(); }
}
