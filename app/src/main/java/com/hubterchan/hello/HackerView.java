package com.hubterchan.hello;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** View wrapper around HackerRenderer, used by the preview and the unlock overlay. */
public class HackerView extends View {
    private final HackerRenderer renderer;

    public HackerView(Context context) {
        super(context);
        renderer = new HackerRenderer(context);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        renderer.resize(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        renderer.draw(canvas);
        postInvalidateOnAnimation();
    }
}
