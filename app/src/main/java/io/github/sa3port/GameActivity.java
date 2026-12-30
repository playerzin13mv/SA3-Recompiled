package io.github.sa3port;

import android.graphics.Typeface;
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
        super.onCreate(b);
        showLoading();
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) MainActivity.immersive(getWindow());
    }

    // Tela de carregamento: le o progresso que o motor grava
    private void showLoading() {
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(0xFF0A1838);
        box.setPadding(120, 40, 120, 40);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setAdjustViewBounds(true);
        box.addView(logo, new LinearLayout.LayoutParams((int) (260 * getResources().getDisplayMetrics().density), -2));
        final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        final TextView text = new TextView(this);
        text.setTextColor(0xFFFFFFFF);
        text.setTextSize(18);
        text.setGravity(Gravity.CENTER);
        text.setTypeface(Typeface.createFromAsset(getAssets(), "font.ttf"));
        text.setText("Preparando...  0%\nNa primeira vez pode demorar. Deixe o jogo aberto.");
        box.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        box.addView(text);
        addContentView(box, new ViewGroup.LayoutParams(-1, -1));
        final Handler h = new Handler(Looper.getMainLooper());
        h.post(new Runnable() {
            public void run() {
                try (BufferedReader r = new BufferedReader(new FileReader(new File(getFilesDir(), "progress.txt")))) {
                    int pct = Integer.parseInt(r.readLine());
                    bar.setProgress(pct);
                    text.setText(r.readLine() + "  " + pct + "%");
                    if (pct >= 100) { box.setVisibility(View.GONE); return; }
                } catch (Exception e) { /* ainda sem progresso */ }
                h.postDelayed(this, 250);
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
