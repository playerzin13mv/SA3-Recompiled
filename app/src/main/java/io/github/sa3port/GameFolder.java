package io.github.sa3port;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import java.io.*;

/** Pasta SA3Recompiled no armazenamento interno: mods, logs e modelos de sprites. */
final class GameFolder {
    static boolean allowed(Context c) {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return c.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    static void ask(Activity a) {
        if (Build.VERSION.SDK_INT >= 30)
            a.startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + a.getPackageName())));
        else
            a.requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
    }

    static File dir(Context c, String name) {
        File base = allowed(c) ? new File(Environment.getExternalStorageDirectory(), "SA3Recompiled") : c.getFilesDir();
        File d = new File(base, name);
        d.mkdirs();
        return d;
    }

    static void copy(File from, File to, String onlyEnding) throws IOException {
        File[] children = from.listFiles();
        if (children != null) {
            for (File c : children) copy(c, new File(to, c.getName()), onlyEnding);
            return;
        }
        if (!from.getName().endsWith(onlyEnding) || to.exists()) return; // nunca apaga o que foi editado
        to.getParentFile().mkdirs();
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        }
    }
}
