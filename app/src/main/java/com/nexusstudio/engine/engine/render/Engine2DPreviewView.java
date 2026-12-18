package com.nexusstudio.engine.engine.render;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Simple Canvas-based 2D preview proving the first in-house 2D draw path. */
public final class Engine2DPreviewView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long start = System.currentTimeMillis();
    public Engine2DPreviewView(Context context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w=getWidth(), h=getHeight();
        canvas.drawColor(0xFF090F20);
        paint.setColor(0xFF182746); canvas.drawRoundRect(new RectF(18,18,w-18,h-18),22,22,paint);
        paint.setColor(0xFF1C345A);
        for(int x=28;x<w;x+=36) for(int y=28;y<h;y+=36) canvas.drawCircle(x,y,1.5f,paint);
        float t=(System.currentTimeMillis()-start)/1000f;
        float cx=w*0.5f+(float)Math.sin(t)*w*0.22f, cy=h*0.52f;
        paint.setColor(0xFF00E59A); canvas.drawRoundRect(cx-28,cy-28,cx+28,cy+28,12,12,paint);
        paint.setColor(0xFFFFD166); canvas.drawCircle(w*0.22f,h*0.72f,10,paint);
        paint.setColor(0xFF72D6FF); canvas.drawCircle(w*0.78f,h*0.32f,8,paint);
        postInvalidateDelayed(16);
    }
}
