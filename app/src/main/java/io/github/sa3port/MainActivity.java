package io.github.sa3port;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.DragEvent;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.zip.*;

public class MainActivity extends Activity {
    static final String SHA1 = "685af3a2dc0f1b3f8922e73ec42c1dc92e210e39";
    static final int PICK_ROM = 1, PICK_MOD = 2, SAVE_LOG = 3;
    SharedPreferences prefs;
    LinearLayout page;
    int tab = 0;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        if (b != null) tab = b.getInt("tab");
        draw();
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("tab", tab);
    }

    File rom() { return new File(getFilesDir(), "baserom_sa3.gba"); }
    File mods() { File d = new File(getFilesDir(), "mods"); d.mkdirs(); return d; }

    GradientDrawable box(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(24);
        return g;
    }
    LinearLayout column(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        return l;
    }

    void draw() {
        LinearLayout root = column(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B1A3A);
        root.setPadding(32, 24, 32, 24);
        root.setFitsSystemWindows(true);
        LinearLayout tabs = column(LinearLayout.HORIZONTAL);
        String[] names = {"JOGAR", "MODS", "MULTIPLAYER"};
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            Button b = button(tabs, names[i], v -> { tab = n; draw(); });
            b.setBackground(box(i == tab ? 0xFF1E6BFF : 0xFF1B2C55));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(8, 0, 8, 16);
            b.setLayoutParams(lp);
        }
        root.addView(tabs);
        page = column(LinearLayout.VERTICAL);
        if (tab == 1) {
            drawMods();
            root.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));
        } else {
            if (tab == 0) drawPlay(); else drawMulti();
            ScrollView s = new ScrollView(this);
            s.addView(page);
            root.addView(s, new LinearLayout.LayoutParams(-1, 0, 1));
        }
        setContentView(root);
    }

    void drawPlay() {
        text(page, "SONIC ADVANCE 3", 32);
        text(page, rom().exists() ? "ROM: OK" : "ROM: nenhuma selecionada", 16);
        button(page, "Selecionar ROM (.gba ou .zip)", v -> pick(PICK_ROM));
        button(page, "▶ JOGAR", v -> play()).setBackground(box(0xFFE0A100));
        button(page, "Salvar log do motor", v -> startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE, "motor.txt"), SAVE_LOG));
    }

    void drawMulti() {
        Switch ghost = new Switch(this);
        ghost.setText("Ghost Sync"); ghost.setTextColor(Color.WHITE);
        ghost.setChecked(prefs.getBoolean("ghost", false));
        ghost.setOnCheckedChangeListener((x, on) -> prefs.edit().putBoolean("ghost", on).apply());
        page.addView(ghost);
        field("Seu nome", "name");
        field("Servidor (endereço:porta)", "server");
        field("Sala", "room");
    }

    // Ordem = prioridade: o de cima vence.
    ArrayList<String> active() {
        ArrayList<String> a = new ArrayList<>();
        for (String n : prefs.getString("active", "").split("\n"))
            if (!n.isEmpty() && new File(mods(), n).isDirectory() && !a.contains(n)) a.add(n);
        return a;
    }

    void move(String name, boolean on, String before) {
        if (name.equals(before)) return;
        ArrayList<String> a = active();
        a.remove(name);
        if (on) {
            int i = before == null ? -1 : a.indexOf(before);
            a.add(i < 0 ? a.size() : i, name);
        }
        prefs.edit().putString("active", String.join("\n", a)).apply();
        page.post(this::draw);
    }

    void drawMods() {
        ArrayList<String> on = active(), off = new ArrayList<>();
        File[] list = mods().listFiles(File::isDirectory);
        if (list != null) for (File m : list)
            if (!on.contains(m.getName())) off.add(m.getName());
        Collections.sort(off);
        LinearLayout cols = column(LinearLayout.HORIZONTAL);
        modColumn(cols, "★ MODS ATIVOS ★", on, true);
        modColumn(cols, "★ MODS INATIVOS ★", off, false);
        page.addView(cols, new LinearLayout.LayoutParams(-1, 0, 1));
        text(page, "Segure e arraste. O de cima tem prioridade.", 12);
        button(page, "Importar mod (.zip)", v -> pick(PICK_MOD));
    }

    void modColumn(LinearLayout cols, String title, ArrayList<String> names, boolean on) {
        LinearLayout c = column(LinearLayout.VERTICAL);
        c.setPadding(16, 8, 16, 8);
        c.setBackground(box(on ? 0xFF16336E : 0xFF1B2C55));
        text(c, title, 18);
        if (names.isEmpty()) text(c, "- Nenhum -", 14);
        for (String n : names) {
            TextView row = text(c, n, 16);
            row.setPadding(24, 24, 24, 24);
            row.setOnLongClickListener(v -> v.startDragAndDrop(
                ClipData.newPlainText("mod", n), new View.DragShadowBuilder(v), n, 0));
            row.setOnDragListener(drop(on, n));
        }
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.addView(c);
        s.setOnDragListener(drop(on, null));
        c.setOnDragListener(drop(on, null));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        lp.setMargins(8, 0, 8, 0);
        cols.addView(s, lp);
    }

    View.OnDragListener drop(boolean on, String before) {
        return (v, e) -> {
            if (e.getAction() == DragEvent.ACTION_DROP && e.getLocalState() instanceof String)
                move((String) e.getLocalState(), on, before);
            return true;
        };
    }

    TextView text(LinearLayout to, String t, int size) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(size); v.setTextColor(Color.WHITE); v.setPadding(0, 12, 0, 8);
        to.addView(v);
        return v;
    }
    Button button(LinearLayout to, String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t); b.setOnClickListener(l); b.setTextColor(Color.WHITE);
        b.setBackground(box(0xFF1E6BFF));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 8, 0, 8);
        to.addView(b, lp);
        return b;
    }
    void field(String hint, String key) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setSingleLine(); e.setText(prefs.getString(key, ""));
        e.setTextColor(Color.WHITE); e.setHintTextColor(0xFF8FA6D6);
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { prefs.edit().putString(key, s.toString()).apply(); }
        });
        page.addView(e);
    }
    void pick(int code) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, code);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (result != RESULT_OK || data == null) return;
        if (code == SAVE_LOG) {
            try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                java.nio.file.Files.copy(new File(getFilesDir(), "motor.log").toPath(), out);
                toast("Log salvo");
            } catch (Exception e) { toast("Sem log: " + e.getMessage()); }
            return;
        }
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
            for (String m : active()) w.println("mod=" + m);
        } catch (IOException e) { toast("Erro: " + e.getMessage()); return; }
        startActivity(new Intent(this, GameActivity.class));
    }

    void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }
}
