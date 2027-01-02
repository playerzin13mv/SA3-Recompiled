import hashlib, io, json, os, shutil, subprocess, sys, zipfile
from PIL import Image, ImageDraw, ImageFont

SHA1 = "685af3a2dc0f1b3f8922e73ec42c1dc92e210e39"
HERE = os.path.dirname(os.path.abspath(sys.executable if getattr(sys, "frozen", False) else __file__))
if sys.platform == "win32": BASE = os.environ["APPDATA"]
elif sys.platform == "darwin": BASE = os.path.expanduser("~/Library/Application Support")
else: BASE = os.environ.get("XDG_DATA_HOME") or os.path.expanduser("~/.local/share")
PREF = os.path.join(BASE, "sa3mac", "SonicAdvance3")
MODS, ORDER, ROM = (os.path.join(PREF, n) for n in ("mods", "mods_order.json", "baserom_sa3.gba"))
os.makedirs(MODS, exist_ok=True)

def manifest(path):
    try:
        if os.path.isdir(path):
            with open(os.path.join(path, "mod.json"), encoding="utf-8") as f: return json.load(f)
        with zipfile.ZipFile(path) as z:
            for n in z.namelist():
                if n.endswith("mod.json") and n.count("/") < 2: return json.loads(z.read(n))
    except (OSError, ValueError, zipfile.BadZipFile): return None

PATHS = {}

def installed():
    found = {}
    PATHS.clear()
    for n in sorted(os.listdir(MODS)):
        m = manifest(os.path.join(MODS, n))
        if m:
            found[m.get("id", n)] = m
            PATHS[m.get("id", n)] = os.path.join(MODS, n)
    return found

def active():
    try:
        with open(ORDER) as f: return [e["id"] for e in json.load(f) if e.get("enabled") and e["id"] in installed()]
    except (OSError, ValueError): return []

def save(on):
    with open(ORDER, "w") as f:
        json.dump([{"id": i, "enabled": True} for i in on] + [{"id": i, "enabled": False} for i in installed() if i not in on], f)

RES = os.path.join(getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__))), "assets")
W, H = 960, 440
BLUE, GOLD, PANEL, DARK, GLASS = "#1E6BFF", "#E0A100", "#16336E", "#1B2C55", (255, 255, 255, 50)
S = {"tab": 0, "popup": None, "order": False, "col": 0, "row": 0, "hold": False, "field": None, "msg": "", "scroll": 0}
CFG = os.path.join(PREF, "launcher.json")
try:
    with open(CFG) as f: NET = json.load(f)
except (OSError, ValueError): NET = {"ghost": False, "name": "", "server": "", "room": ""}

def font(n): return ImageFont.truetype(os.path.join(RES, "font.ttf"), n)

def render():
    hits = []
    strip = Image.new("RGB", (3, 1)); strip.putdata([(6, 16, 43), (18, 52, 122), (10, 24, 56)])
    img = strip.resize((W, H), Image.BILINEAR)
    d = ImageDraw.Draw(img, "RGBA")
    def box(r, color, fn=None):
        d.rounded_rectangle(r, 12, fill=color)
        if fn: hits.append((r, fn))
    def text(x, y, t, n=18, color="white", anchor="lm"):
        f = ImageFont.load_default(n) if "%" in t else font(n)  # a fonte do jogo nao tem %
        d.text((x, y), t, font=f, fill=color, anchor=anchor)
    def button(r, t, fn, color=BLUE, n=16):
        box(r, color, fn); text((r[0] + r[2]) // 2, (r[1] + r[3]) // 2, t, n, anchor="mm")

    for i, name in enumerate(("Play", "Mods", "Online")):
        y = 70 + i * 104
        box((20, y, 116, y + 92), BLUE if S["tab"] == i else GLASS, lambda i=i: tab(i))
        cx, cy = 68, y + 30
        if i == 0: d.polygon([(cx - 9, cy - 13), (cx + 13, cy), (cx - 9, cy + 13)], fill="white")
        elif i == 1:
            for dx, dy in ((-13, -13), (2, -13), (-13, 2), (2, 2)): d.rectangle((cx + dx, cy + dy, cx + dx + 11, cy + dy + 11), fill="white")
        else:
            for dx, s in ((-6, 7), (10, 5)):
                d.ellipse((cx + dx - s, cy - 14, cx + dx + s, cy - 14 + 2 * s), fill="white")
                d.pieslice((cx + dx - s - 4, cy + 2, cx + dx + s + 4, cy + 24), 180, 360, fill="white")
        text(68, y + 70, name, 17, anchor="mm")

    if S["tab"] == 0:
        logo = Image.open(os.path.join(RES, "logo.webp")).convert("RGBA"); logo.thumbnail((260, 110))
        img.paste(logo, (140, 14), logo)
        text(150 + logo.width, 70, "Recompiled", 36)
        text(140, 142, "Sonic Advance 3 on PC", 16, "#9DBBFF")
        ok = os.path.exists(ROM)
        box((140, 160, 940, 204), (34, 197, 94, 90) if ok else (239, 68, 68, 90))
        text(158, 182, "ROM ready" if ok else "No ROM selected", 16)
        button((140, 216, 940, 282), "PLAY", play, GOLD, 30)
        for i, (t, fn) in enumerate((("Select ROM", pick_rom), ("Export mod template", export), ("Open game folder", folder))):
            button((140 + i * 270, 296, 400 + i * 270, 342), t, fn, GLASS)
        text(540, 380, "WASD move   J jump   K action   Q/E L/R   Enter start", 14, "#9DBBFF", "mm")
    elif S["tab"] == 1:
        mods = installed()
        for c in (0, 1):
            x = 140 + c * 404; box((x, 16, x + 392, 372), PANEL if c == 0 else DARK)
            text(x + 16, 40, "ACTIVE MODS" if c == 0 else "INACTIVE MODS", 20)
            ids = column(c)
            if not ids: text(x + 16, 84, "- None -", 15)
            first = max(0, S["row"] - 5) if S["order"] and S["col"] == c else 0
            for k, i in enumerate(ids[first:first + 6]):
                y = 66 + k * 50
                pic = icon(i); img.paste(pic, (x + 16, y + 4), pic)
                selected = S["order"] and S["col"] == c and S["row"] == k + first
                text(x + 66, y + 22, mods[i].get("name", i)[:26], 17, "#FFE000" if selected else "white")
                if not S["order"]: hits.append(((x, y, x + 392, y + 48), lambda i=i: S.update(popup=i)))
        if S["order"]:
            for k, (dx, dy) in enumerate(((-1, 0), (0, -1), (0, 1), (1, 0))):
                x = 190 + k * 62; button((x, 382, x + 54, 428), "", lambda dx=dx, dy=dy: step(dx, dy))
                cx, cy = x + 27, 405
                d.polygon([(cx + dx * 12, cy + dy * 12), (cx - dx * 8 + dy * 11, cy - dy * 8 + dx * 11), (cx - dx * 8 - dy * 11, cy - dy * 8 - dx * 11)], fill="white")
            button((450, 382, 650, 428), "MOVING" if S["hold"] else "HOLD TO MOVE", lambda: S.update(hold=not S["hold"]), GOLD if S["hold"] else BLUE)
            button((662, 382, 780, 428), "Done", lambda: S.update(order=False, hold=False))
        else:
            button((300, 382, 520, 428), "Change order", lambda: S.update(order=True, col=0, row=0))
            button((532, 382, 780, 428), "Import mod (.zip)", import_mod)
    else:
        button((140, 30, 420, 80), "Ghost Sync: " + ("ON" if NET["ghost"] else "OFF"), ghost, BLUE if NET["ghost"] else GLASS)
        for k, (key, hint) in enumerate((("name", "Your name"), ("server", "Server (address:port)"), ("room", "Room"))):
            y = 100 + k * 64
            box((140, y, 940, y + 48), BLUE if S["field"] == key else DARK, lambda key=key: S.update(field=key))
            d.text((158, y + 24), NET[key] or hint, font=ImageFont.load_default(20), fill="white" if NET[key] else "#8FA6D6", anchor="lm")
        text(140, 320, "Ghost Sync is not working yet.", 15, "#9DBBFF")

    if S["popup"]:
        m = installed()[S["popup"]]; on = S["popup"] in active()
        hits[:] = [((0, 0, W, H), lambda: S.update(popup=None))]
        box((240, 85, 720, 355), (0, 0, 0, 230), lambda: None)
        pic = icon(S["popup"]).resize((96, 96), Image.NEAREST); img.paste(pic, (260, 105), pic)
        text(372, 122, m.get("name", S["popup"])[:24], 22)
        words, line, y = m.get("description", "No description.").split(), "", 158
        for w in words + [None]:
            if w is None or len(line + w) > 38:
                d.text((372, y), line, font=ImageFont.load_default(16), fill="white"); y += 22; line = ""
            if w: line += w + " "
            if y > 240: break
        button((372, 260, 700, 300), "Deactivate" if on else "Activate", toggle)
        button((372, 308, 700, 344), "Close", lambda: S.update(popup=None), GLASS)
    if S["msg"]: box((240, 398, 860, 434), (0, 0, 0, 220)); d.text((550, 416), S["msg"], font=ImageFont.load_default(16), fill="white", anchor="mm")
    return img, hits

def icon(i):
    m = installed()[i]; name = m.get("icon", "icon.png")
    try:
        p = PATHS[i]
        if os.path.isdir(p): im = Image.open(os.path.join(p, name))
        else:
            with zipfile.ZipFile(p) as z: im = Image.open(io.BytesIO(z.read(next(n for n in z.namelist() if n.endswith(name)))))
        return im.convert("RGBA").resize((40, 40), Image.NEAREST)
    except Exception:
        im = Image.new("RGBA", (40, 40)); d = ImageDraw.Draw(im)
        for x, y in ((6, 6), (22, 6), (6, 22), (22, 22)): d.rectangle((x, y, x + 12, y + 12), fill="white")
        return im

def column(c):
    on = active()
    return on if c == 0 else [i for i in installed() if i not in on]

def tab(i): S.update(tab=i, order=False, hold=False, field=None)

def toggle():
    i, on = S["popup"], active()
    on.remove(i) if i in on else on.append(i)
    save(on); S["popup"] = None

def step(dx, dy):
    ids = column(S["col"]); i = ids[S["row"]] if S["row"] < len(ids) else None
    col = max(0, min(1, S["col"] + dx))
    if S["hold"] and i:
        on = active()
        if col != S["col"]:
            on.insert(min(S["row"], len(on)), i) if col == 0 else on.remove(i)
            save(on)
        elif col == 0:
            k = max(0, min(len(on) - 1, S["row"] + dy)); on.remove(i); on.insert(k, i); save(on)
        S.update(col=col, row=max(0, column(col).index(i)))
    else:
        S.update(col=col, row=max(0, min(len(column(col)) - 1, S["row"] + dy)))

def ghost(): NET["ghost"] = not NET["ghost"]; store()

def store():
    with open(CFG, "w") as f: json.dump(NET, f)

def play():
    if not os.path.exists(ROM): S["msg"] = "Select the ROM first"; return
    exe = os.path.join(HERE, {"win32": "SA3Recompiled.exe", "darwin": "sa3"}.get(sys.platform, "SA3Recompiled"))
    try: subprocess.Popen([exe], cwd=HERE)
    except OSError as e: S["msg"] = str(e)

def pick_rom():
    p = ask([("GBA ROM", "*.gba *.zip")])
    if not p: return
    try:
        if p.lower().endswith(".zip"):
            with zipfile.ZipFile(p) as z: data = z.read(next(n for n in z.namelist() if n.lower().endswith(".gba")))
        else:
            with open(p, "rb") as f: data = f.read()
        if hashlib.sha1(data).hexdigest() != SHA1: raise ValueError("Wrong ROM: use Sonic Advance 3 (Europe)")
        with open(ROM, "wb") as f: f.write(data)
        S["msg"] = "Imported!"
    except Exception as e: S["msg"] = str(e)

def import_mod():
    p = ask([("Mod", "*.zip")])
    if p:
        if manifest(p): shutil.copy(p, MODS); S["msg"] = "Imported!"
        else: S["msg"] = "No mod.json in this zip"

def export():
    src, mod = os.path.join(PREF, "vanilla"), os.path.join(PREF, "templates", "full_template")
    if not os.path.isdir(src): S["msg"] = "Press PLAY once first"; return
    def keep(a, b):  # nunca apaga o que ja foi editado
        if not os.path.exists(b): shutil.copy(a, b)
    try:
        shutil.copytree(src, mod, copy_function=keep, dirs_exist_ok=True)
        if not os.path.exists(os.path.join(mod, "mod.json")):
            with open(os.path.join(mod, "mod.json"), "w") as f: json.dump({"id": "my_mod", "name": "My Mod", "api_version": 2}, f)
        open(os.path.join(mod, "main.lua"), "a").close()
        S["msg"] = "Exported to templates/full_template"
    except OSError as e: S["msg"] = str(e)

def folder():
    if sys.platform == "win32": os.startfile(PREF)
    else: subprocess.Popen(["open" if sys.platform == "darwin" else "xdg-open", PREF])

def ask(types):
    from tkinter import filedialog
    return filedialog.askopenfilename(filetypes=types)

def main():
    import tkinter as tk
    from PIL import ImageTk
    root = tk.Tk(); root.title("SA3 Recompiled"); root.resizable(False, False)
    view = tk.Label(root, bd=0); view.pack()
    hits = []
    def draw():
        img, new = render(); hits[:] = new
        view.photo = ImageTk.PhotoImage(img); view.config(image=view.photo)
    def click(e):
        S["msg"] = ""
        for (x0, y0, x1, y1), fn in reversed(hits):
            if x0 <= e.x <= x1 and y0 <= e.y <= y1: fn(); break
        draw()
    def key(e):
        k = S["field"]
        if S["tab"] == 2 and k:
            NET[k] = NET[k][:-1] if e.keysym == "BackSpace" else NET[k] + e.char if e.char.isprintable() else NET[k]
            store()
        elif e.keysym == "Escape": S.update(popup=None, order=False, hold=False)
        elif S["order"]:
            arrows = {"Left": (-1, 0), "Right": (1, 0), "Up": (0, -1), "Down": (0, 1)}
            if e.keysym in arrows: step(*arrows[e.keysym])
            elif e.keysym == "space": S["hold"] = not S["hold"]
        draw()
    view.bind("<Button-1>", click); root.bind("<Key>", key); draw(); root.mainloop()

# mods de exemplo na primeira vez
bundled = os.path.join(HERE, "mods")
if os.path.isdir(bundled) and not os.listdir(MODS): shutil.copytree(bundled, MODS, dirs_exist_ok=True)
if __name__ == "__main__": main()
