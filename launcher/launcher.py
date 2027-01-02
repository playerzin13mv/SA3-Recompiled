import hashlib, json, os, shutil, subprocess, sys, zipfile
import tkinter as tk
from tkinter import filedialog, messagebox

SHA1 = "685af3a2dc0f1b3f8922e73ec42c1dc92e210e39"
HERE = os.path.dirname(os.path.abspath(sys.executable if getattr(sys, "frozen", False) else __file__))
if sys.platform == "win32": BASE = os.environ["APPDATA"]
elif sys.platform == "darwin": BASE = os.path.expanduser("~/Library/Application Support")
else: BASE = os.environ.get("XDG_DATA_HOME") or os.path.expanduser("~/.local/share")
PREF = os.path.join(BASE, "sa3mac", "SonicAdvance3")
MODS, ORDER, ROM = (os.path.join(PREF, n) for n in ("mods", "mods_order.json", "baserom_sa3.gba"))
os.makedirs(MODS, exist_ok=True)
BG, PANEL, BLUE, FG = "#0A1838", "#16336E", "#1E6BFF", "white"

def manifest(path):
    try:
        if os.path.isdir(path):
            with open(os.path.join(path, "mod.json"), encoding="utf-8") as f: return json.load(f)
        with zipfile.ZipFile(path) as z:
            for n in z.namelist():
                if n.endswith("mod.json") and n.count("/") < 2: return json.loads(z.read(n))
    except (OSError, ValueError, zipfile.BadZipFile): return None

def installed():
    found = {}
    for n in sorted(os.listdir(MODS)):
        m = manifest(os.path.join(MODS, n))
        if m: found[m.get("id", n)] = m
    return found

def active():
    try:
        with open(ORDER) as f: return [e["id"] for e in json.load(f) if e.get("enabled") and e["id"] in installed()]
    except (OSError, ValueError): return []

def save(on):
    with open(ORDER, "w") as f:
        json.dump([{"id": i, "enabled": True} for i in on] + [{"id": i, "enabled": False} for i in installed() if i not in on], f)

def button(parent, text, cmd, color=BLUE):
    b = tk.Label(parent, text=text, bg=color, fg=FG, font=("Arial", 13, "bold"), padx=14, pady=8, cursor="hand2")
    b.bind("<Button-1>", lambda e: cmd())
    return b

def pick_rom():
    p = filedialog.askopenfilename(filetypes=[("GBA ROM", "*.gba *.zip")])
    if not p: return
    try:
        if p.lower().endswith(".zip"):
            with zipfile.ZipFile(p) as z: data = z.read(next(n for n in z.namelist() if n.lower().endswith(".gba")))
        else:
            with open(p, "rb") as f: data = f.read()
        if hashlib.sha1(data).hexdigest() != SHA1: raise ValueError("Wrong ROM: use Sonic Advance 3 (Europe)")
        with open(ROM, "wb") as f: f.write(data)
    except Exception as e: messagebox.showerror("ROM", str(e))
    show(play_tab)

def play():
    if not os.path.exists(ROM): return messagebox.showinfo("ROM", "Select the ROM first")
    exe = os.path.join(HERE, {"win32": "SA3Recompiled.exe", "darwin": "sa3"}.get(sys.platform, "SA3Recompiled"))
    try: subprocess.Popen([exe], cwd=HERE)
    except OSError as e: messagebox.showerror("Play", str(e))

def play_tab():
    tk.Label(page, text="SA3 Recompiled", bg=BG, fg=FG, font=("Arial", 32, "bold italic")).pack(pady=30)
    tk.Label(page, text="ROM ready" if os.path.exists(ROM) else "No ROM selected", bg=BG, fg="#9DBBFF", font=("Arial", 14)).pack()
    button(page, "PLAY", play, "#E0A100").pack(fill="x", padx=60, pady=20)
    button(page, "Select ROM", pick_rom).pack()
    tk.Label(page, text="Keys: WASD move, J jump, K action, Q/E L/R, Enter start", bg=BG, fg="#9DBBFF").pack(side="bottom", pady=10)

def import_mod():
    p = filedialog.askopenfilename(filetypes=[("Mod", "*.zip")])
    if p:
        if manifest(p): shutil.copy(p, MODS)
        else: messagebox.showerror("Mod", "No mod.json in this zip")
        show(mods_tab)

def mods_tab():
    mods, on = installed(), active()
    ids = on + [i for i in mods if i not in on]
    lb = tk.Listbox(page, bg=PANEL, fg=FG, selectbackground="#E0A100", font=("Arial", 13), height=10, exportselection=False)
    lb.pack(fill="both", expand=True, padx=10, pady=10)
    for i in ids: lb.insert("end", ("[ON]  " if i in on else "[  ]  ") + mods[i].get("name", i))
    about = tk.Label(page, text="Select a mod", bg=BG, fg="#9DBBFF", wraplength=500)
    about.pack()
    def current(): return ids[lb.curselection()[0]] if lb.curselection() else None
    lb.bind("<<ListboxSelect>>", lambda e: current() and about.config(text=mods[current()].get("description", "No description.")))
    def change(step=None):
        i, a = current(), active()
        if i is None: return
        if step is None: a.remove(i) if i in a else a.append(i)
        elif i in a:
            k = a.index(i); a.remove(i); a.insert(max(0, k + step), i)
        save(a); show(mods_tab)
    row = tk.Frame(page, bg=BG); row.pack(pady=8)
    for text, cmd in (("Activate / Deactivate", change), ("Move up", lambda: change(-1)), ("Move down", lambda: change(1)), ("Import mod", import_mod)):
        button(row, text, cmd).pack(side="left", padx=4)

def show(tab):
    for w in page.winfo_children(): w.destroy()
    tab()

# mods de exemplo na primeira vez
bundled = os.path.join(HERE, "mods")
if os.path.isdir(bundled) and not os.listdir(MODS): shutil.copytree(bundled, MODS, dirs_exist_ok=True)
root = tk.Tk()
root.title("SA3 Recompiled"); root.geometry("800x480"); root.configure(bg=BG)
side = tk.Frame(root, bg=BG); side.pack(side="left", fill="y", padx=10, pady=10)
page = tk.Frame(root, bg=BG); page.pack(side="left", fill="both", expand=True)
button(side, "Play", lambda: show(play_tab)).pack(fill="x", pady=4)
button(side, "Mods", lambda: show(mods_tab)).pack(fill="x", pady=4)
show(play_tab)
root.mainloop()
