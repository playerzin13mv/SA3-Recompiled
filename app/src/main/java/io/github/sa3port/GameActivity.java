package io.github.sa3port;

import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.io.*;
import org.libsdl.app.SDLActivity;

public class GameActivity extends SDLActivity {
    @Override protected String[] getLibraries() { return new String[]{"SDL2", "main"}; }

    @Override protected void onCreate(Bundle b) {
        try { copy("data"); } catch (IOException e) { throw new RuntimeException(e); }
        new File(getFilesDir(), "progress.txt").delete();
        if (GameFolder.allowed(this)) try {
            android.system.Os.setenv("SA3_MODS_DIR", GameFolder.dir(this, "mods").getPath(), true);
            android.system.Os.setenv("SA3_LOG", new File(GameFolder.dir(this, "logs"), "motor.log").getPath(), true);
        } catch (android.system.ErrnoException e) { throw new RuntimeException(e); }
        super.onCreate(b);
        touch = new TouchControls(this);
        addContentView(touch, new ViewGroup.LayoutParams(-1, -1));
        showLoading();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) MainActivity.immersive(getWindow());
    }

    private TouchControls touch;

    @Override protected void onPause() {
        if (touch != null) touch.releaseAll();
        super.onPause();
    }

    // Tela de carregamento: le o progresso que o motor grava
    private TextView label(int size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private void showLoading() {
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final float d = getResources().getDisplayMetrics().density;
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(0xFF0A1838);
        box.setPadding(120, 20, 120, 20);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setAdjustViewBounds(true);
        box.addView(logo, new LinearLayout.LayoutParams((int) (240 * d), -2));
        final TextView step = label(18, 0xFFFFFFFF);
        step.setText("Starting...");
        step.setPadding(0, (int) (16 * d), 0, (int) (8 * d));
        box.addView(step);

        // barra grossa: fundo + preenchimento arredondados
        GradientDrawable back = new GradientDrawable();
        back.setColor(0xFF27406F);
        back.setCornerRadius(12 * d);
        GradientDrawable fill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{0xFF1E6BFF, 0xFF4FD1FF});
        fill.setCornerRadius(12 * d);
        final ClipDrawable clip = new ClipDrawable(fill, Gravity.LEFT, ClipDrawable.HORIZONTAL);
        View bar = new View(this);
        bar.setBackground(new LayerDrawable(new Drawable[]{back, clip}));
        box.addView(bar, new LinearLayout.LayoutParams(-1, (int) (24 * d)));

        final TextView percent = label(22, 0xFFFFC928);
        percent.setText("0%");
        box.addView(percent);
        TextView note = label(13, 0xFF9DBBFF);
        note.setText("The first launch can take a while. Keep the game open.");
        note.setPadding(0, (int) (28 * d), 0, 0);
        box.addView(note);
        addContentView(box, new ViewGroup.LayoutParams(-1, -1));

        final Handler h = new Handler(Looper.getMainLooper());
        h.post(new Runnable() {
            public void run() {
                try (BufferedReader r = new BufferedReader(new FileReader(new File(getFilesDir(), "progress.txt")))) {
                    int pct = Integer.parseInt(r.readLine().trim());
                    step.setText(r.readLine());
                    percent.setText(pct + "%");
                    clip.setLevel(pct * 100);
                    if (pct >= 100) { box.setVisibility(View.GONE); return; }
                } catch (Exception e) { /* ainda sem progresso */ }
                h.postDelayed(this, 200);
            }
        });
    }

    // Copia assets/data (scripts Lua) para a pasta do app
    private void copy(String path) throws IOException {
        String[] children = getAssets().list(path);
        File out = new File(getFilesDir(), path);
        if (children.length > 0) {
            out.mkdirs();
            for (String c : children) copy(path + "/" + c);
            return;
        }
        try (InputStream in = getAssets().open(path); OutputStream o = new FileOutputStream(out)) {
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
        }
    }
}
