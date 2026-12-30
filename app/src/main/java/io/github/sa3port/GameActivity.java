package io.github.sa3port;

import android.os.Bundle;
import java.io.*;
import org.libsdl.app.SDLActivity;

public class GameActivity extends SDLActivity {
    @Override protected String[] getLibraries() { return new String[]{"SDL2", "main"}; }

    @Override protected void onCreate(Bundle b) {
        try { copy("data"); } catch (IOException e) { throw new RuntimeException(e); }
        super.onCreate(b);
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) MainActivity.immersive(getWindow());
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
