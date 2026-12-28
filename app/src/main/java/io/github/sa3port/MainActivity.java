package io.github.sa3port;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.zip.*;

public class MainActivity extends Activity {
    static final String SHA1 = "685af3a2dc0f1b3f8922e73ec42c1dc92e210e39";
    static final int PICK_ROM = 1, PICK_MOD = 2;
    SharedPreferences prefs;
    LinearLayout root;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        draw();
    }

    File rom() { return new File(getFilesDir(), "baserom_sa3.gba"); }
    File mods() { File d = new File(getFilesDir(), "mods"); d.mkdirs(); return d; }

    void draw() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 96, 48, 96);
        root.setFitsSystemWindows(true);
        ScrollView s = new ScrollView(this);
        s.addView(root);
        setContentView(s);

        text("SA3 Launcher", 28);
        text(rom().exists() ? "ROM: OK" : "ROM: nenhuma selecionada", 16);
        button("Selecionar ROM (.gba ou .zip)", v -> pick(PICK_ROM));

        text("Mods", 20);
        File[] list = mods().listFiles(File::isDirectory);
        if (list == null || list.length == 0) text("Nenhum mod instalado", 14);
        else {
            Arrays.sort(list);
            for (File m : list) {
                Switch sw = new Switch(this);
                sw.setText(m.getName());
                sw.setChecked(prefs.getBoolean("mod:" + m.getName(), false));
                sw.setOnCheckedChangeListener((x, on) -> prefs.edit().putBoolean("mod:" + m.getName(), on).apply());
                root.addView(sw);
            }
        }
        button("Importar mod (.zip)", v -> pick(PICK_MOD));

        text("Multiplayer", 20);
        Switch ghost = new Switch(this);
        ghost.setText("Ghost Sync");
        ghost.setChecked(prefs.getBoolean("ghost", false));
        ghost.setOnCheckedChangeListener((x, on) -> prefs.edit().putBoolean("ghost", on).apply());
        root.addView(ghost);
        EditText name = field("Seu nome", "name");
        EditText server = field("Servidor (endereço:porta)", "server");
        EditText room = field("Sala", "room");

        button("JOGAR", v -> {
            prefs.edit().putString("name", name.getText().toString())
                .putString("server", server.getText().toString())
                .putString("room", room.getText().toString()).apply();
            play();
        });
    }

    void text(String t, int size) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(size); v.setPadding(0, 24, 0, 8);
        root.addView(v);
    }
    void button(String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t); b.setOnClickListener(l);
        root.addView(b);
    }
    EditText field(String hint, String key) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setSingleLine(); e.setText(prefs.getString(key, ""));
        root.addView(e);
        return e;
    }
    void pick(int code) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, code);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (result != RESULT_OK || data == null) return;
        try (InputStream in = new BufferedInputStream(getContentResolver().openInputStream(data.getData()))) {
            if (code == PICK_ROM) importRom(in); else importMod(in);
            toast("Importado!");
        } catch (Exception e) {
            toast("Erro: " + e.getMessage());
        }
        draw();
    }

    void importRom(InputStream in) throws Exception {
        in.mark(4);
        boolean zip = in.read() == 'P' && in.read() == 'K';
        in.reset();
        if (zip) {
            ZipInputStream z = new ZipInputStream(in);
            ZipEntry e;
            while ((e = z.getNextEntry()) != null && !e.getName().toLowerCase().endsWith(".gba")) {}
            if (e == null) throw new IOException("não há .gba no zip");
            in = z;
        }
        File tmp = new File(getFilesDir(), "rom.tmp");
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        try (OutputStream out = new FileOutputStream(tmp)) {
            byte[] buf = new byte[65536];
            long total = 0;
            for (int n; (n = in.read(buf)) > 0; ) {
                total += n;
                if (total > 32L << 20) throw new IOException("arquivo grande demais");
                md.update(buf, 0, n);
                out.write(buf, 0, n);
            }
        }
        StringBuilder h = new StringBuilder();
        for (byte x : md.digest()) h.append(String.format("%02x", x));
        if (!h.toString().equals(SHA1)) {
            tmp.delete();
            throw new IOException("ROM errada: use Sonic Advance 3 (Europe)");
        }
        if (!tmp.renameTo(rom())) throw new IOException("não foi possível salvar");
    }

    // Zip do mod: NomeDoMod/arquivos...
    void importMod(InputStream in) throws IOException {
        String base = mods().getCanonicalPath() + File.separator;
        ZipInputStream z = new ZipInputStream(in);
        byte[] buf = new byte[65536];
        int count = 0;
        for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
            if (e.isDirectory() || !e.getName().contains("/")) continue;
            File f = new File(mods(), e.getName());
            if (!f.getCanonicalPath().startsWith(base)) throw new IOException("zip inseguro");
            f.getParentFile().mkdirs();
            try (OutputStream out = new FileOutputStream(f)) {
                for (int n; (n = z.read(buf)) > 0; ) out.write(buf, 0, n);
            }
            count++;
        }
        if (count == 0) throw new IOException("o zip precisa ter uma pasta com os arquivos do mod");
    }

    void play() {
        if (!rom().exists()) { toast("Selecione a ROM primeiro"); return; }
        try (PrintWriter w = new PrintWriter(new File(getFilesDir(), "config.ini"), "UTF-8")) {
            w.println("ghost_sync=" + prefs.getBoolean("ghost", false));
            for (String k : new String[]{"name", "server", "room"})
                w.println(k + "=" + prefs.getString(k, ""));
            File[] list = mods().listFiles(File::isDirectory);
            if (list != null) for (File m : list)
                if (prefs.getBoolean("mod:" + m.getName(), false)) w.println("mod=" + m.getName());
        } catch (IOException e) { toast("Erro: " + e.getMessage()); return; }
        toast("Configuração salva. O motor do jogo ainda não foi integrado.");
    }

    void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }
}
