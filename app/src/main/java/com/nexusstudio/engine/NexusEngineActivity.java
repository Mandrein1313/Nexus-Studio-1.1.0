package com.nexusstudio.engine;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nexusstudio.engine.engine.core.NexusEngine;
import com.nexusstudio.engine.engine.core.Scene;
import com.nexusstudio.engine.engine.render.Engine2DPreviewView;
import com.nexusstudio.engine.engine.render.EnginePreviewView;

/** Nexus Engine dashboard — 2D/3D preview playground */
public final class NexusEngineActivity extends AppCompatActivity {
    private FrameLayout previewHost;
    private EnginePreviewView preview3D;
    private Engine2DPreviewView preview2D;
    private NexusEngine engine;
    private TextView tab2D, tab3D, status, info;
    private float d;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.rgb(12, 16, 29));

        engine = new NexusEngine();
        Scene scene = new Scene("Main Scene");
        scene.createObject("Camera");
        scene.createObject("Player");
        scene.createObject("Directional Light");
        engine.setScene(scene);
        engine.start();

        d = getResources().getDisplayMetrics().density;
        buildUi();
        show2D();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(12, 16, 29));
        root.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));

        // Header block
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(18), dp(8), dp(18), dp(8));

        TextView back = label("‹  Nexus Studio", 14, 0xFF9AA8C7, false);
        back.setPadding(0, 0, 0, dp(10));
        back.setOnClickListener(v -> finish());
        header.addView(back);

        TextView title = label("Nexus Engine", 24, 0xFFE8EEFF, true);
        header.addView(title);

        TextView sub = label("ENGINE CORE  •  " + NexusEngine.VERSION, 11, 0xFF00DFA0, true);
        sub.setPadding(0, dp(4), 0, dp(12));
        header.addView(sub);

        // Tabs
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tab2D = tab("2D Preview");
        tab3D = tab("3D Preview");
        LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        tabLp.setMarginEnd(dp(6));
        tabs.addView(tab2D, tabLp);
        LinearLayout.LayoutParams tabLp2 = new LinearLayout.LayoutParams(0, dp(42), 1f);
        tabLp2.setMarginStart(dp(6));
        tabs.addView(tab3D, tabLp2);
        header.addView(tabs);

        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        // Preview takes remaining space
        previewHost = new FrameLayout(this);
        GradientDrawable previewBg = round(0xFF151C2E, 16);
        previewBg.setStroke(dp(1), 0xFF24304A);
        previewHost.setBackground(previewBg);
        previewHost.setClipToOutline(true);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, 0, 1f);
        pp.setMargins(dp(18), dp(10), dp(18), dp(8));
        root.addView(previewHost, pp);

        // Footer status
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setPadding(dp(18), 0, dp(18), dp(8));

        status = label("2D Scene: Main Scene  •  Sprite preview active", 12, 0xFF9AA8C7, false);
        footer.addView(status);

        info = label("Custom 2D Canvas + OpenGL ES 2.0 3D prototype", 11, 0xFF7583A5, false);
        info.setPadding(0, dp(4), 0, 0);
        footer.addView(info);

        root.addView(footer, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);

        // Insets: status bar + nav bar
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            header.setPadding(dp(18), bars.top + dp(8), dp(18), dp(8));
            footer.setPadding(dp(18), dp(4), dp(18), bars.bottom + dp(8));
            return insets;
        });

        tab2D.setOnClickListener(v -> show2D());
        tab3D.setOnClickListener(v -> show3D());
    }

    private int dp(int v) {
        return Math.round(v * d);
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView tab(String text) {
        TextView t = label(text, 14, 0xFFE8EEFF, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(0xFF202B43, 12));
        return t;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusDp * d);
        return g;
    }

    private void show2D() {
        if (preview3D != null) {
            preview3D.onPause();
            preview3D.dispose();
            preview3D = null;
        }
        previewHost.removeAllViews();
        preview2D = new Engine2DPreviewView(this);
        previewHost.addView(preview2D, new FrameLayout.LayoutParams(-1, -1));
        tab2D.setTextColor(0xFF00E59A);
        tab3D.setTextColor(0xFF9AA8C7);
        tab2D.setBackground(round(0xFF1A3344, 12));
        tab3D.setBackground(round(0xFF202B43, 12));
        status.setText("2D Scene: Main Scene  •  Sprite preview active");
    }

    private void show3D() {
        if (preview2D != null) {
            previewHost.removeView(preview2D);
            preview2D = null;
        }
        previewHost.removeAllViews();
        preview3D = new EnginePreviewView(this);
        previewHost.addView(preview3D, new FrameLayout.LayoutParams(-1, -1));
        preview3D.onResume();
        tab3D.setTextColor(0xFF00E59A);
        tab2D.setTextColor(0xFF9AA8C7);
        tab3D.setBackground(round(0xFF1A3344, 12));
        tab2D.setBackground(round(0xFF202B43, 12));
        status.setText("3D Scene: Main Scene  •  OpenGL ES 2.0 active");
    }

    @Override
    protected void onPause() {
        if (preview3D != null) preview3D.onPause();
        super.onPause();
        if (engine != null) engine.pause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (engine != null) engine.start();
        if (preview3D != null) preview3D.onResume();
    }

    @Override
    protected void onDestroy() {
        if (preview3D != null) preview3D.dispose();
        if (engine != null) engine.dispose();
        super.onDestroy();
    }
}
