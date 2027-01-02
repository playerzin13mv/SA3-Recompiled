package io.github.sa3port;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.util.HashSet;
import java.util.Set;
import org.libsdl.app.SDLActivity;

/** Botoes na tela. Cada um envia a tecla que o motor ja usa por padrao. */
public class TouchControls extends View {
    private static final String[] NAMES = {"A", "B", "L", "R", "START", "SELECT"};
    private static final int[] KEYS = {KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_Q,
        KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SHIFT_RIGHT};
    private final float[] x = new float[6], y = new float[6], r = new float[6];
    private float padX, padY, padR;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Set<Integer> down = new HashSet<>();

    public TouchControls(Context c) { super(c); }

    private void place(int i, float px, float py, float radius) { x[i] = px; y[i] = py; r[i] = radius; }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float u = h / 10f;
        padX = 2.4f * u; padY = h - 2.7f * u; padR = 1.9f * u;
        place(0, w - 1.6f * u, h - 3.1f * u, u);          // A
        place(1, w - 3.5f * u, h - 1.8f * u, u);          // B
        place(2, 1.5f * u, 1.3f * u, 0.85f * u);          // L
        place(3, w - 1.5f * u, 1.3f * u, 0.85f * u);      // R
        place(4, w - 3.6f * u, 1.1f * u, 0.65f * u);      // START
        place(5, 3.6f * u, 1.1f * u, 0.65f * u);          // SELECT
    }

    @Override protected void onDraw(Canvas c) {
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        for (int i = 0; i < 6; i++) {
            paint.setColor(down.contains(KEYS[i]) ? 0xAA4FD1FF : 0x55FFFFFF);
            c.drawCircle(x[i], y[i], r[i], paint);
            paint.setColor(0xDDFFFFFF);
            paint.setTextSize(i < 4 ? r[i] * 0.9f : r[i] * 0.5f);
            c.drawText(NAMES[i], x[i], y[i] - (paint.ascent() + paint.descent()) / 2, paint);
        }
        paint.setColor(0x44FFFFFF);
        c.drawCircle(padX, padY, padR, paint);
        int[] keys = {KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_W};
        for (int i = 0; i < 4; i++) {
            c.save();
            c.rotate(90 * i, padX, padY);
            Path arrow = new Path();
            arrow.moveTo(padX + padR * 0.85f, padY);
            arrow.lineTo(padX + padR * 0.45f, padY - padR * 0.28f);
            arrow.lineTo(padX + padR * 0.45f, padY + padR * 0.28f);
            arrow.close();
            paint.setColor(down.contains(keys[i]) ? 0xFF4FD1FF : 0xCCFFFFFF);
            c.drawPath(arrow, paint);
            c.restore();
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        Set<Integer> now = new HashSet<>();
        int action = e.getActionMasked();
        if (action != MotionEvent.ACTION_CANCEL && action != MotionEvent.ACTION_UP) {
            for (int p = 0; p < e.getPointerCount(); p++) {
                if (action == MotionEvent.ACTION_POINTER_UP && p == e.getActionIndex()) continue;
                press(e.getX(p), e.getY(p), now);
            }
        }
        send(now);
        return true; // tambem impede que o toque vire clique de mouse (pulo) no motor
    }

    private void press(float px, float py, Set<Integer> out) {
        for (int i = 0; i < 6; i++)
            if (Math.hypot(px - x[i], py - y[i]) < r[i] * 1.3f) out.add(KEYS[i]);
        float dx = px - padX, dy = py - padY;
        double d = Math.hypot(dx, dy);
        if (d > padR * 1.5f || d < padR * 0.18f) return;
        // 8 direcoes: cada eixo vale se passar de sen(22,5 graus)
        if (dx > d * 0.38) out.add(KeyEvent.KEYCODE_D);
        if (dx < -d * 0.38) out.add(KeyEvent.KEYCODE_A);
        if (dy > d * 0.38) out.add(KeyEvent.KEYCODE_S);
        if (dy < -d * 0.38) out.add(KeyEvent.KEYCODE_W);
    }

    private void send(Set<Integer> now) {
        for (int k : down) if (!now.contains(k)) SDLActivity.onNativeKeyUp(k);
        for (int k : now) if (!down.contains(k)) SDLActivity.onNativeKeyDown(k);
        down = now;
        invalidate();
    }

    public void releaseAll() { send(new HashSet<Integer>()); }
}
