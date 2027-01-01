package test.sanvo.comic;

import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.widget.ScrollView;
import java.util.Random;

/** A standalone, permission-free page of original art. All words are pixels. */
public class MoonWalk extends Activity {
    private static final String[] LINES = {
        "Where is the moon?", "Look behind you!", "I can see it now!",
        "It is so bright!", "Can we stay here?", "Just a little longer."
    };

    public void onCreate(Bundle state) {
        super.onCreate(state);
        // Optional control case for the blank-frame notice. No protected media.
        if (getIntent().getBooleanExtra("protected", false)) {
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(new View(this) {
            final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onMeasure(int w, int h) {
                int width = MeasureSpec.getSize(w);
                setMeasuredDimension(width, width * (LINES.length * 520 + 400) / 720);
            }

            protected void onDraw(Canvas c) {
                float scale = getWidth() / 720f;
                c.scale(scale, scale);
                pen.setShader(new LinearGradient(0, 0, 340, 3600,
                    new int[]{0xff172343, 0xff574787, 0xff336397, 0xfff48d78}, null, Shader.TileMode.CLAMP));
                c.drawPaint(pen);
                pen.setShader(null);
                Random rng = new Random(851);
                for (int s = 0; s < 390; s++) {
                    pen.setColor(s % 4 == 1 ? 0xfffce49b : 0x86ffffff);
                    c.drawCircle(rng.nextInt(720), rng.nextInt(3600), rng.nextInt(4) + 1, pen);
                }
                for (int i = 0; i < LINES.length; i++) {
                    float x = i % 2 == 0 ? 268 : 435;
                    float y = 200 + 520 * i;
                    float moon = i % 2 == 0 ? 600 : 110;
                    pen.setColor(0x2dffcc70);
                    c.drawCircle(moon, y + 163, 107, pen);
                    pen.setColor(0xffffdf81);
                    c.drawCircle(moon, y + 163, 80, pen);
                    pen.setColor(0xff342742);
                    c.drawCircle(moon - 22, y + 162, 7, pen);
                    c.drawCircle(moon + 22, y + 162, 7, pen);
                    pen.setStyle(Paint.Style.STROKE);
                    pen.setStrokeWidth(5);
                    c.drawArc(moon - 12, y + 165, moon + 12, y + 184, 0, 180, false, pen);
                    pen.setStyle(Paint.Style.FILL);
                    pen.setColor(0xffffffff);
                    Path tail = new Path();
                    tail.moveTo(x + (moon - x) * .40f, y + 44);
                    tail.lineTo(x + (moon - x) * .76f, y + 115);
                    tail.lineTo(x + (moon - x) * .52f, y + 16);
                    c.drawPath(tail, pen);
                    c.drawOval(x - 240, y - 100, x + 240, y + 100, pen);
                    pen.setColor(0xff10101e);
                    pen.setTextAlign(Paint.Align.CENTER);
                    pen.setTypeface(Typeface.DEFAULT_BOLD);
                    pen.setTextSize(38);
                    c.drawText(LINES[i], x, y + 13, pen);
                }
            }
        });
        setContentView(scroll);
    }
}
