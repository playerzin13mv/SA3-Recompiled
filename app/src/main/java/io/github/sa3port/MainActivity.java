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
import java.util.LinkedHashMap;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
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
    File mods() { return GameFolder.dir(this, "mods"); }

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

    static void immersive(android.view.Window w) {
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) immersive(getWindow());
    }

    // ao voltar (inclusive da tela de permissao): prepara a pasta do jogo
    @Override protected void onResume() {
        super.onResume();
        String key = "seeded:" + mods().getPath();
        if (!prefs.getBoolean(key, false)) {
            try {
                if (GameFolder.allowed(this)) GameFolder.copy(new File(getFilesDir(), "mods"), mods(), "");
                seed("mods");
                prefs.edit().putBoolean(key, true).apply();
            } catch (IOException e) { toast(e.getMessage()); }
        }
        draw();
    }

    boolean exporting;

    // copia tudo o que o motor extraiu, como modelo para mods
    void exportTemplate() {
        File from = new File(getFilesDir(), "vanilla");
        if (!GameFolder.allowed(this)) { GameFolder.ask(this); return; }
        if (!from.isDirectory()) { toast("Press PLAY once first"); return; }
        if (exporting) return;
        exporting = true;
        toast("Exporting everything, this can take a few minutes...");
        final File mod = new File(GameFolder.dir(this, "templates"), "full_template");
        new Thread(() -> {
            String msg = "Exported to SA3Recompiled/templates/full_template";
            try {
                GameFolder.copy(from, mod, "");
                File json = new File(mod, "mod.json");
                if (!json.exists()) try (PrintWriter w = new PrintWriter(json, "UTF-8")) {
                    w.print("{\"id\":\"my_mod\",\"name\":\"My Mod\",\"version\":\"1.0\",\"api_version\":2}");
                }
                new File(mod, "main.lua").createNewFile();
            } catch (IOException e) { msg = "Error: " + e.getMessage(); }
            final String done = msg;
            runOnUiThread(() -> { exporting = false; toast(done); });
        }).start();
    }

    void draw() {
        LinearLayout root = column(LinearLayout.HORIZONTAL);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF06102B, 0xFF12347A, 0xFF0A1838}));
        root.setPadding(48, 32, 48, 32);
        LinearLayout tabs = column(LinearLayout.VERTICAL);
        tabs.setGravity(android.view.Gravity.CENTER_VERTICAL);
        String[] names = {"Play", "Mods", "Online"};
        int[] icons = {R.drawable.ic_play, R.drawable.ic_mods, R.drawable.ic_online};
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            Button b = button(tabs, names[i], v -> {
                if (tab == n) return;
                ordering = holding = false;
                tab = n; draw();
                page.setAlpha(0); page.setTranslationX(120);
                page.animate().alpha(1).translationX(0).setDuration(250);
            });
            b.setCompoundDrawablesWithIntrinsicBounds(0, icons[i], 0, 0);
            b.setPadding(0, 20, 0, 12);
            b.setAllCaps(false);
            b.setTextSize(16);
            b.setBackground(box(i == tab ? 0xFF1E6BFF : 0x33FFFFFF));
        }
        root.addView(tabs, new LinearLayout.LayoutParams((int) (96 * getResources().getDisplayMetrics().density), -1));
        page = column(LinearLayout.VERTICAL);
        if (tab == 1) {
            drawMods();
            page.setPadding(32, 0, 0, 0);
            root.addView(page, new LinearLayout.LayoutParams(0, -1, 1));
        } else {
            if (tab == 0) drawPlay(); else drawMulti();
            ScrollView s = new ScrollView(this);
            s.addView(page);
            page.setPadding(32, 0, 0, 0);
            root.addView(s, new LinearLayout.LayoutParams(0, -1, 1));
        }
        setContentView(root);
    }

    void drawPlay() {
        LinearLayout head = column(LinearLayout.HORIZONTAL);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        float d = getResources().getDisplayMetrics().density;
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setAdjustViewBounds(true);
        head.addView(logo, new LinearLayout.LayoutParams((int) (230 * d), -2));
        TextView title = text(head, "  Recompiled", 30);
        title.setTypeface(font());
        title.setShadowLayer(12, 4, 4, 0xFF000000);
        page.addView(head);
        text(page, "Sonic Advance 3 on Android", 16).setTextColor(0xFF9DBBFF);
        TextView status = text(page, rom().exists() ? "✔  ROM ready" : "✖  No ROM selected", 16);
        status.setBackground(box(rom().exists() ? 0x5522C55E : 0x55EF4444));
        status.setPadding(32, 24, 32, 24);
        Button go = button(page, "PLAY", v -> play());
        go.setTextSize(24);
        go.setBackground(box(0xFFE0A100));
        if (!GameFolder.allowed(this)) button(page, "Allow storage access (game folder)", v -> GameFolder.ask(this));
        button(page, "Export mod template", v -> exportTemplate());
        LinearLayout row = column(LinearLayout.HORIZONTAL);
        page.addView(row);
        half(button(row, "Select ROM", v -> pick(PICK_ROM)));
        half(button(row, "Save log", v -> {
            if (!GameFolder.allowed(this)) {
                startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("text/plain").putExtra(Intent.EXTRA_TITLE, "motor.txt"), SAVE_LOG);
                return;
            }
            try (OutputStream out = new FileOutputStream(new File(GameFolder.dir(this, "logs"), "motor.txt"))) {
                writeLog(out);
                toast("Saved to SA3Recompiled/logs/motor.txt");
            } catch (IOException e) { toast("Error: " + e.getMessage()); }
        }));
    }
    void writeLog(OutputStream out) throws IOException {
                out.write("== motor ==\n".getBytes());
                File log = new File(GameFolder.allowed(this) ? GameFolder.dir(this, "logs") : getFilesDir(), "motor.log");
                if (log.exists()) java.nio.file.Files.copy(log.toPath(), out);
                out.write("\n== arquivos ==\n".getBytes());
                for (File f : getFilesDir().listFiles())
                    out.write((f.getName() + " " + f.length() + "\n").getBytes());
                out.write("== logcat ==\n".getBytes());
                InputStream cat = new ProcessBuilder("logcat", "-d", "-t", "1500").redirectErrorStream(true).start().getInputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = cat.read(buf)) > 0; ) out.write(buf, 0, n);
    }
    void half(Button b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(8, 8, 8, 8);
        b.setLayoutParams(lp);
        b.setBackground(box(0x33FFFFFF));
    }

    void drawMulti() {
        Switch ghost = new Switch(this);
        ghost.setText("Ghost Sync"); ghost.setTextColor(Color.WHITE);
        ghost.setChecked(prefs.getBoolean("ghost", false));
        ghost.setOnCheckedChangeListener((x, on) -> prefs.edit().putBoolean("ghost", on).apply());
        page.addView(ghost);
        field("Your name", "name");
        field("Server (address:port)", "server");
        field("Room", "room");
    }

    // Mods instalados: id -> nome (pasta ou .zip com mod.json, o formato do motor)
    final java.util.HashMap<String, File> files = new java.util.HashMap<>();
    final java.util.HashMap<String, JSONObject> details = new java.util.HashMap<>();

    LinkedHashMap<String, String> installed() {
        LinkedHashMap<String, String> m = new LinkedHashMap<>();
        File[] list = mods().listFiles();
        if (list == null) return m;
        Arrays.sort(list);
        for (File f : list) {
            try {
                JSONObject j = manifest(f);
                if (j == null) continue;
                String id = j.optString("id", f.getName().replaceAll("\\.zip$", ""));
                m.put(id, j.optString("name", id));
                files.put(id, f);
                details.put(id, j);
            } catch (Exception e) { /* mod.json invalido */ }
        }
        return m;
    }

    JSONObject manifest(File f) throws Exception {
        if (f.isDirectory()) {
            File j = new File(f, "mod.json");
            return j.exists() ? new JSONObject(read(new FileInputStream(j))) : null;
        }
        if (!f.getName().toLowerCase().endsWith(".zip")) return null;
        try (ZipFile z = new ZipFile(f)) {
            java.util.Enumeration<? extends ZipEntry> all = z.entries();
            while (all.hasMoreElements()) {
                ZipEntry e = all.nextElement();
                if (e.getName().matches("([^/]+/)?mod\\.json")) return new JSONObject(read(z.getInputStream(e)));
            }
        }
        return null;
    }

    String read(InputStream in) throws IOException {
        try (InputStream i = in; ByteArrayOutputStream o = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            for (int n; (n = i.read(buf)) > 0; ) o.write(buf, 0, n);
            return o.toString("UTF-8");
        }
    }

    // mods_order.json e lido pelo motor: a ordem da lista e a ordem de carga
    File orderFile() { return new File(getFilesDir(), "mods_order.json"); }

    ArrayList<String> active() {
        ArrayList<String> a = new ArrayList<>();
        Set<String> have = installed().keySet();
        try {
            JSONArray j = new JSONArray(read(new FileInputStream(orderFile())));
            for (int i = 0; i < j.length(); i++) {
                JSONObject o = j.getJSONObject(i);
                if (o.optBoolean("enabled") && have.contains(o.optString("id"))) a.add(o.optString("id"));
            }
        } catch (Exception e) { /* ainda sem arquivo */ }
        return a;
    }

    void save(ArrayList<String> on) {
        try (PrintWriter w = new PrintWriter(orderFile(), "UTF-8")) {
            JSONArray j = new JSONArray();
            for (String id : on) j.put(new JSONObject().put("id", id).put("enabled", true));
            for (String id : installed().keySet())
                if (!on.contains(id)) j.put(new JSONObject().put("id", id).put("enabled", false));
            w.print(j.toString());
        } catch (Exception e) { toast("Error: " + e.getMessage()); }
    }

    void move(String id, boolean on, String before) {
        if (id.equals(before)) return;
        ArrayList<String> a = active();
        a.remove(id);
        if (on) {
            int i = before == null ? -1 : a.indexOf(before);
            a.add(i < 0 ? a.size() : i, id);
        }
        save(a);
        page.post(this::draw);
    }

    boolean ordering, holding;
    int col, row;
    LinearLayout lists;
    View popup;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    ArrayList<String> column(boolean on) {
        ArrayList<String> a = active();
        if (on) return a;
        ArrayList<String> off = new ArrayList<>();
        for (String id : installed().keySet()) if (!a.contains(id)) off.add(id);
        return off;
    }

    void drawMods() {
        lists = column(LinearLayout.HORIZONTAL);
        page.addView(lists, new LinearLayout.LayoutParams(-1, 0, 1));
        fill();
        LinearLayout bar = column(LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.CENTER);
        page.addView(bar);
        if (!ordering) {
            small(bar, "Change order", v -> { ordering = true; col = 0; row = 0; draw(); });
            small(bar, "Import mod (.zip)", v -> pick(PICK_MOD));
            return;
        }
        small(bar, "\u25C0", v -> step(-1, 0));
        small(bar, "\u25B2", v -> step(0, -1));
        small(bar, "\u25BC", v -> step(0, 1));
        small(bar, "\u25B6", v -> step(1, 0));
        Button hold = small(bar, "HOLD TO MOVE", v -> {});
        hold.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_DOWN) { holding = true; v.setAlpha(0.6f); }
            if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) { holding = false; v.setAlpha(1); }
            return true;
        });
        small(bar, "Done", v -> { ordering = holding = false; draw(); });
    }

    Button small(LinearLayout bar, String t, View.OnClickListener l) {
        Button b = button(bar, t, l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(4), dp(4), dp(4), 0);
        b.setLayoutParams(lp);
        if (t.length() == 1) b.setTypeface(android.graphics.Typeface.DEFAULT); // a fonte do jogo nao tem setas
        return b;
    }

    // D-pad: move o cursor; com o botao segurado, move o mod junto
    void step(int dx, int dy) {
        ArrayList<String> now = column(col == 0);
        String id = row < now.size() ? now.get(row) : null;
        int newCol = Math.max(0, Math.min(1, col + dx));
        if (holding && id != null) {
            ArrayList<String> on = active();
            if (newCol != col) {
                if (newCol == 0) on.add(Math.min(row, on.size()), id); else on.remove(id);
                save(on);
            } else if (col == 0) {
                int to = Math.max(0, Math.min(on.size() - 1, row + dy));
                on.remove(id);
                on.add(to, id);
                save(on);
            }
            col = newCol;
            row = Math.max(0, column(col == 0).indexOf(id));
        } else {
            col = newCol;
            row = Math.max(0, Math.min(column(col == 0).size() - 1, row + dy));
        }
        fill(); // so as listas: o botao segurado continua na tela
    }

    void fill() {
        lists.removeAllViews();
        for (int c = 0; c < 2; c++) {
            boolean on = c == 0;
            LinearLayout box = column(LinearLayout.VERTICAL);
            box.setPadding(dp(8), dp(4), dp(8), dp(4));
            box.setBackground(box(on ? 0xFF16336E : 0xFF1B2C55));
            text(box, on ? "ACTIVE MODS" : "INACTIVE MODS", 18);
            ArrayList<String> ids = column(on);
            if (ids.isEmpty()) text(box, "- None -", 14);
            for (int i = 0; i < ids.size(); i++) {
                final String id = ids.get(i);
                LinearLayout line = column(LinearLayout.HORIZONTAL);
                line.setGravity(android.view.Gravity.CENTER_VERTICAL);
                line.setPadding(0, dp(6), 0, dp(6));
                line.addView(icon(id), new LinearLayout.LayoutParams(dp(32), dp(32)));
                TextView name = text(line, "  " + installed().get(id), 16);
                name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                boolean selected = ordering && c == col && i == row;
                if (selected) {
                    name.setTextColor(0xFFFFE000);
                    line.post(() -> line.requestRectangleOnScreen(new android.graphics.Rect(0, 0, line.getWidth(), line.getHeight())));
                }
                if (!ordering) line.setOnClickListener(v -> info(id, on));
                box.addView(line);
            }
            ScrollView sv = new ScrollView(this);
            sv.setFillViewport(true);
            sv.addView(box);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(dp(4), 0, dp(4), 0);
            lists.addView(sv, lp);
        }
    }

    android.widget.ImageView icon(String id) {
        android.widget.ImageView v = new android.widget.ImageView(this);
        android.graphics.Bitmap bm = null;
        try {
            File f = files.get(id);
            String name = details.get(id).optString("icon", "icon.png");
            if (f.isDirectory()) bm = android.graphics.BitmapFactory.decodeFile(new File(f, name).getPath());
            else try (ZipFile z = new ZipFile(f)) {
                java.util.Enumeration<? extends ZipEntry> all = z.entries();
                while (bm == null && all.hasMoreElements()) {
                    ZipEntry e = all.nextElement();
                    if (e.getName().equals(name) || e.getName().endsWith("/" + name))
                        bm = android.graphics.BitmapFactory.decodeStream(z.getInputStream(e));
                }
            }
        } catch (Exception e) { /* sem icone */ }
        if (bm == null) v.setImageResource(R.drawable.ic_mods); else v.setImageBitmap(bm);
        return v;
    }

    // Quadro preto transparente com icone, descricao e o botao de ligar/desligar
    void info(String id, boolean on) {
        closeInfo();
        android.widget.FrameLayout shade = new android.widget.FrameLayout(this);
        shade.setOnClickListener(v -> closeInfo());
        LinearLayout card = column(LinearLayout.HORIZONTAL);
        card.setBackground(box(0xE6000000));
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.setClickable(true);
        card.addView(icon(id), new LinearLayout.LayoutParams(dp(96), dp(96)));
        LinearLayout side = column(LinearLayout.VERTICAL);
        side.setPadding(dp(16), 0, 0, 0);
        text(side, installed().get(id), 22).setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        ScrollView sv = new ScrollView(this);
        LinearLayout body = column(LinearLayout.VERTICAL);
        text(body, details.get(id).optString("description", "No description."), 14);
        sv.addView(body);
        side.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        button(side, on ? "Deactivate" : "Activate", v -> {
            closeInfo();
            move(id, !on, null);
        });
        button(side, "Close", v -> closeInfo()).setBackground(box(0x33FFFFFF));
        card.addView(side, new LinearLayout.LayoutParams(0, -1, 1));
        shade.addView(card, new android.widget.FrameLayout.LayoutParams(dp(440), dp(270), android.view.Gravity.CENTER));
        popup = shade;
        addContentView(shade, new android.view.ViewGroup.LayoutParams(-1, -1));
    }

    void closeInfo() {
        if (popup != null) ((android.view.ViewGroup) popup.getParent()).removeView(popup);
        popup = null;
    }

    @Override public void onBackPressed() {
        if (popup != null) closeInfo();
        else if (ordering) { ordering = holding = false; draw(); }
        else super.onBackPressed();
    }

    // copia os mods de exemplo do APK na primeira vez
    void seed(String path) throws IOException {
        String[] children = getAssets().list(path);
        File out = new File(mods().getParentFile(), path);
        if (children.length > 0) {
            out.mkdirs();
            for (String c : children) seed(path + "/" + c);
            return;
        }
        try (InputStream in = getAssets().open(path); OutputStream o = new FileOutputStream(out)) {
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0; ) o.write(buf, 0, n);
        }
    }

    android.graphics.Typeface face;
    android.graphics.Typeface font() {
        if (face == null) face = android.graphics.Typeface.createFromAsset(getAssets(), "font.ttf");
        return face;
    }

    TextView text(LinearLayout to, String t, int size) {
        TextView v = new TextView(this);
        v.setText(t); v.setTypeface(font()); v.setTextSize(size); v.setTextColor(Color.WHITE); v.setPadding(0, 12, 0, 8);
        to.addView(v);
        return v;
    }
    Button button(LinearLayout to, String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t); b.setTypeface(font()); b.setOnClickListener(l); b.setTextColor(Color.WHITE);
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
                writeLog(out);
                toast("Log saved");
            } catch (Exception e) { toast("No log: " + e.getMessage()); }
            return;
        }
        try (InputStream in = new BufferedInputStream(getContentResolver().openInputStream(data.getData()))) {
            if (code == PICK_ROM) importRom(in); else importMod(in);
            toast("Imported!");
        } catch (Exception e) {
            toast("Error: " + e.getMessage());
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
            if (e == null) throw new IOException("no .gba in the zip");
            in = z;
        }
        File tmp = new File(getFilesDir(), "rom.tmp");
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        try (OutputStream out = new FileOutputStream(tmp)) {
            byte[] buf = new byte[65536];
            long total = 0;
            for (int n; (n = in.read(buf)) > 0; ) {
                total += n;
                if (total > 32L << 20) throw new IOException("file is too large");
                md.update(buf, 0, n);
                out.write(buf, 0, n);
            }
        }
        StringBuilder h = new StringBuilder();
        for (byte x : md.digest()) h.append(String.format("%02x", x));
        if (!h.toString().equals(SHA1)) {
            tmp.delete();
            throw new IOException("Wrong ROM: use Sonic Advance 3 (Europe)");
        }
        if (!tmp.renameTo(rom())) throw new IOException("could not save the file");
    }

    // O .zip fica como esta: o motor le o mod direto dele
    void importMod(InputStream in) throws Exception {
        File tmp = new File(mods(), "import.tmp");
        try (OutputStream out = new FileOutputStream(tmp)) {
            byte[] buf = new byte[65536];
            long total = 0;
            for (int n; (n = in.read(buf)) > 0; ) {
                if ((total += n) > 256L << 20) throw new IOException("mod is too large");
                out.write(buf, 0, n);
            }
        }
        File zip = new File(mods(), "import.tmp.zip");
        if (!tmp.renameTo(zip)) throw new IOException("could not save the mod");
        tmp = zip;
        JSONObject j = manifest(tmp);
        if (j == null) { tmp.delete(); throw new IOException("no mod.json in this zip"); }
        String name = j.optString("id", "mod").replaceAll("[^A-Za-z0-9_-]", "_");
        if (!tmp.renameTo(new File(mods(), name + ".zip"))) throw new IOException("could not save the mod");
    }

    void play() {
        if (!rom().exists()) { toast("Select the ROM first"); return; }
        try (PrintWriter w = new PrintWriter(new File(getFilesDir(), "config.ini"), "UTF-8")) {
            w.println("ghost_sync=" + prefs.getBoolean("ghost", false));
            for (String k : new String[]{"name", "server", "room"})
                w.println(k + "=" + prefs.getString(k, ""));
            for (String m : active()) w.println("mod=" + m);
        } catch (IOException e) { toast("Error: " + e.getMessage()); return; }
        startActivity(new Intent(this, GameActivity.class));
    }

    void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }
}
