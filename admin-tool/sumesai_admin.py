import base64
import json
import os
import threading
import tkinter as tk
from tkinter import ttk, messagebox, filedialog
import urllib.request
import urllib.error
import urllib.parse
import subprocess
import time

PROJECT_ID = "sumesai-quiz-app"
RC_URL = f"https://firebaseremoteconfig.googleapis.com/v1/projects/{PROJECT_ID}/remoteConfig"
FS_URL = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/subjects?pageSize=200"


def get_token(force_refresh: bool = False) -> str:
    cfg = os.path.join(os.path.expanduser("~"), ".config", "configstore", "firebase-tools.json")
    if not os.path.exists(cfg):
        raise RuntimeError("Firebase CLI not logged in. Run: npx -y firebase-tools@latest login")
    with open(cfg, "r", encoding="utf-8") as f:
        data = json.load(f)
    tokens = data.get("tokens", {})
    tok = tokens.get("access_token")
    exp = tokens.get("expires_at") or 0
    if force_refresh or not tok or (time.time() * 1000 >= exp - 60_000):
        subprocess.run(
            ["npx.cmd", "-y", "firebase-tools@latest", "projects:list", "--non-interactive"],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
            creationflags=0x08000000,
            timeout=45,
        )
        with open(cfg, "r", encoding="utf-8") as f:
            data = json.load(f)
        tok = data.get("tokens", {}).get("access_token")
    if not tok:
        raise RuntimeError("No access_token in firebase-tools.json")
    return tok


def fetch_rc():
    req = urllib.request.Request(RC_URL, headers={"Authorization": f"Bearer {get_token()}"})
    with urllib.request.urlopen(req, timeout=15) as resp:
        etag = resp.headers.get("ETag", "*")
        return json.loads(resp.read().decode("utf-8")), etag


def push_rc(template: dict, etag: str):
    body = json.dumps(template).encode("utf-8")
    req = urllib.request.Request(
        RC_URL,
        data=body,
        method="PUT",
        headers={
            "Authorization": f"Bearer {get_token()}",
            "Content-Type": "application/json; UTF-8",
            "If-Match": etag or "*",
        },
    )
    with urllib.request.urlopen(req, timeout=15) as resp:
        return json.loads(resp.read().decode("utf-8"))


class SumesaiAdminApp(tk.Tk):
    def __init__(self):
        super().__init__()
        self.title("SUMESAI Admin")
        self.geometry("340x340")
        self.resizable(False, False)
        self.configure(bg="#0B1020")

        style = ttk.Style(self)
        style.theme_use("clam")
        style.configure("TFrame", background="#0B1020")
        style.configure("TLabel", background="#0B1020", foreground="#E2E8F0", font=("Segoe UI", 9))
        style.configure("Header.TLabel", background="#0B1020", foreground="#2DD4BF", font=("Segoe UI", 11, "bold"))
        style.configure("TButton", font=("Segoe UI", 9, "bold"), padding=4)
        style.configure("TNotebook", background="#0B1020", borderwidth=0)
        style.configure("TNotebook.Tab", background="#141C33", foreground="#94A3B8", padding=(5, 4))
        style.map("TNotebook.Tab", background=[("selected", "#4F46E5")], foreground=[("selected", "#FFFFFF")])

        ttk.Label(self, text="SUMESAI Admin (340x340)", style="Header.TLabel").pack(pady=(8, 4))

        nb = ttk.Notebook(self)
        nb.pack(fill="both", expand=True, padx=8, pady=(0, 6))

        # Tab 1: Announce
        t1 = ttk.Frame(nb)
        nb.add(t1, text="Announce")
        ttk.Label(t1, text="Announcement (1h) / News:").pack(anchor="w", padx=8, pady=(6, 2))
        self.ann_text = tk.Text(t1, height=4, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat", font=("Segoe UI", 9))
        self.ann_text.pack(fill="x", padx=8, pady=4)
        a_row = ttk.Frame(t1)
        a_row.pack(fill="x", padx=8, pady=2)
        ttk.Button(a_row, text="Publish Announce", command=self.publish_announcement).pack(side="left", expand=True, fill="x", padx=(0, 2))
        ttk.Button(a_row, text="Clear Announce", command=self.clear_announcement).pack(side="left", expand=True, fill="x", padx=(2, 0))
        n_row = ttk.Frame(t1)
        n_row.pack(fill="x", padx=8, pady=2)
        ttk.Button(n_row, text="Publish News", command=self.publish_news).pack(side="left", expand=True, fill="x", padx=(0, 2))
        ttk.Button(n_row, text="Clear News", command=self.clear_news).pack(side="left", expand=True, fill="x", padx=(2, 0))
        ttk.Button(t1, text="Open Full News Drafter (Photo + Align)", command=self.open_news_drafter).pack(fill="x", padx=8, pady=(4, 2))

        # Tab 2: Toggles & Update
        t2 = ttk.Frame(nb)
        nb.add(t2, text="Controls")
        self.toggle_vars = {}
        toggles = [
            ("require_login", "Require Login"),
            ("enable_negative_marking_prompt", "Negative Marking Prompt"),
            ("show_projected_grade", "Projected Grade"),
            ("show_hinglish_roast", "Hinglish Remarks"),
            ("show_attempts_tab", "Attempts History Tab"),
            ("show_explanation", "Answer Explanations"),
            ("show_watermark", "Made by Sumes Watermark"),
        ]
        for key, label in toggles:
            var = tk.BooleanVar(value=(key != "require_login"))
            self.toggle_vars[key] = var
            ttk.Checkbutton(t2, text=label, variable=var).pack(anchor="w", padx=8, pady=1)

        btn_row = ttk.Frame(t2)
        btn_row.pack(fill="x", padx=8, pady=(4, 4))
        ttk.Button(btn_row, text="Load", command=self.load_toggles).pack(side="left", expand=True, fill="x", padx=(0, 2))
        ttk.Button(btn_row, text="Save", command=self.save_all_toggles).pack(side="left", expand=True, fill="x", padx=2)
        ttk.Button(btn_row, text="AI Theme", command=self.open_ai_theme_editor).pack(side="left", expand=True, fill="x", padx=(2, 0))

        ver_row = ttk.Frame(t2)
        ver_row.pack(fill="x", padx=8, pady=(2, 2))
        ttk.Label(ver_row, text="Ver Code:").pack(side="left")
        self.ver_code = tk.Entry(ver_row, width=6, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat")
        self.ver_code.insert(0, "20")
        self.ver_code.pack(side="left", padx=4)
        ttk.Button(ver_row, text="Trigger Update", command=self.trigger_update).pack(side="left", expand=True, fill="x")

        # Tab 3: Years & New Subject
        t3 = ttk.Frame(nb)
        nb.add(t3, text="Years")
        ttk.Label(t3, text="New Subject Name:").pack(anchor="w", padx=8, pady=(6, 0))
        self.new_subj_name = tk.Entry(t3, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat")
        self.new_subj_name.pack(fill="x", padx=8, pady=2)
        row_f = ttk.Frame(t3)
        row_f.pack(fill="x", padx=8, pady=2)
        ttk.Label(row_f, text="Year:").pack(side="left")
        self.new_subj_year = ttk.Combobox(row_f, values=["1", "2", "3", "4"], width=4, state="readonly")
        self.new_subj_year.set("2")
        self.new_subj_year.pack(side="left", padx=(4, 10))
        ttk.Label(row_f, text="Diff:").pack(side="left")
        self.new_subj_diff = ttk.Combobox(row_f, values=["easy", "medium", "hard"], width=7, state="readonly")
        self.new_subj_diff.set("medium")
        self.new_subj_diff.pack(side="left", padx=4)
        ttk.Button(t3, text="Create Subject", command=self.create_subject).pack(fill="x", padx=8, pady=4)
        self.year_info = tk.Label(t3, text="Click Refresh for Year 1-4 counts", bg="#141C33", fg="#E2E8F0", justify="left", anchor="nw", padx=8, pady=6, font=("Segoe UI", 8))
        self.year_info.pack(fill="both", expand=True, padx=8, pady=2)
        y_btn_row = ttk.Frame(t3)
        y_btn_row.pack(fill="x", padx=8, pady=(2, 2))
        ttk.Button(y_btn_row, text="Refresh", command=self.load_years).pack(side="left", expand=True, fill="x", padx=(0, 2))
        ttk.Button(y_btn_row, text="Syllabi", command=self.open_syllabus_manager).pack(side="left", expand=True, fill="x", padx=2)
        ttk.Button(y_btn_row, text="AI Logs", command=self.open_ai_searches).pack(side="left", expand=True, fill="x", padx=(2, 0))

        # Tab 4: Generate Quiz with Gemini
        t4 = ttk.Frame(nb)
        nb.add(t4, text="Generate")

        key_path = os.path.expanduser("~/.sumesai_admin_gemini_key")
        saved_key = os.environ.get("GEMINI_API_KEY", "")
        if not saved_key and os.path.exists(key_path):
            try:
                saved_key = open(key_path, "r", encoding="utf-8").read().strip()
            except Exception:
                saved_key = ""

        k_row = ttk.Frame(t4)
        k_row.pack(fill="x", padx=8, pady=(4, 2))
        ttk.Label(k_row, text="Gemini Key:").pack(side="left")
        self.gemini_key = tk.Entry(k_row, show="*", bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat")
        if saved_key:
            self.gemini_key.insert(0, saved_key)
        self.gemini_key.pack(side="left", expand=True, fill="x", padx=(4, 0))

        s_row = ttk.Frame(t4)
        s_row.pack(fill="x", padx=8, pady=2)
        ttk.Label(s_row, text="Subject:").pack(side="left")
        self.gen_subject = ttk.Combobox(s_row, values=[])
        self.gen_subject.pack(side="left", expand=True, fill="x", padx=4)
        self.gen_subject.bind("<<ComboboxSelected>>", lambda e: self.on_subject_picked())
        ttk.Button(s_row, text="↻", width=3, command=self.load_subject_list).pack(side="left")

        qt_row = ttk.Frame(t4)
        qt_row.pack(fill="x", padx=8, pady=2)
        ttk.Label(qt_row, text="Quiz Title:").pack(side="left")
        self.gen_quiz_title = tk.Entry(qt_row, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat")
        self.gen_quiz_title.pack(side="left", expand=True, fill="x", padx=(4, 0))

        opt_row = ttk.Frame(t4)
        opt_row.pack(fill="x", padx=8, pady=2)
        ttk.Label(opt_row, text="Yr:").pack(side="left")
        self.gen_year = ttk.Combobox(opt_row, values=["1", "2", "3", "4"], width=2, state="readonly")
        self.gen_year.set("2")
        self.gen_year.pack(side="left", padx=(2, 6))
        ttk.Label(opt_row, text="Diff:").pack(side="left")
        self.gen_diff = ttk.Combobox(opt_row, values=["easy", "medium", "hard"], width=7, state="readonly")
        self.gen_diff.set("medium")
        self.gen_diff.pack(side="left", padx=(2, 6))
        ttk.Label(opt_row, text="Q:").pack(side="left")
        self.gen_count = tk.Entry(opt_row, width=4, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat")
        self.gen_count.insert(0, "20")
        self.gen_count.pack(side="left", padx=2)

        f_row = ttk.Frame(t4)
        f_row.pack(fill="x", padx=8, pady=2)
        ttk.Label(f_row, text="Mode:").pack(side="left")
        self.gen_mode = ttk.Combobox(f_row, values=["MCQ", "Coding"], width=7, state="readonly")
        self.gen_mode.set("MCQ")
        self.gen_mode.pack(side="left", padx=(4, 6))
        ttk.Button(f_row, text="Browse File", command=self.browse_syllabus_file).pack(side="right")

        self.syllabus_text = tk.Text(t4, height=4, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat", font=("Segoe UI", 8))
        self.syllabus_text.pack(fill="both", expand=True, padx=8, pady=2)
        ttk.Button(t4, text="Generate & Upload Quiz", command=self.generate_and_upload_quiz).pack(fill="x", padx=8, pady=(2, 4))

        # Tab 5: Users Log
        t5 = ttk.Frame(nb)
        nb.add(t5, text="Users Log")
        self.users_log_box = tk.Text(t5, bg="#141C33", fg="#E2E8F0", relief="flat", font=("Consolas", 8))
        self.users_log_box.pack(fill="both", expand=True, padx=8, pady=(6, 4))
        ttk.Button(t5, text="Refresh Users Log", command=self.refresh_users_log).pack(fill="x", padx=8, pady=(0, 4))

        self.status_lbl = ttk.Label(self, text="Ready", foreground="#94A3B8")
        self.status_lbl.pack(pady=(0, 6))
        self.after(200, self.load_subject_list)

    def set_status(self, msg: str):
        self.after(0, lambda: self.status_lbl.config(text=msg))

    def run_bg(self, fn):
        threading.Thread(target=fn, daemon=True).start()

    def publish_announcement(self):
        txt = self.ann_text.get("1.0", "end").strip()
        if not txt:
            messagebox.showwarning("Empty", "Enter an announcement message.")
            return
        def task():
            try:
                self.set_status("Publishing announcement...")
                tpl, etag = fetch_rc()
                params = tpl.setdefault("parameters", {})
                params.setdefault("announcement_text", {"valueType": "STRING"})["defaultValue"] = {"value": txt}
                params.setdefault("announcement_published_at_ms", {"valueType": "NUMBER"})["defaultValue"] = {"value": str(int(time.time() * 1000))}
                push_rc(tpl, etag)
                self.set_status("Announcement live!")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def clear_announcement(self):
        def task():
            try:
                self.set_status("Clearing...")
                tpl, etag = fetch_rc()
                params = tpl.setdefault("parameters", {})
                params.setdefault("announcement_text", {"valueType": "STRING"})["defaultValue"] = {"value": ""}
                params.setdefault("announcement_published_at_ms", {"valueType": "NUMBER"})["defaultValue"] = {"value": "0"}
                push_rc(tpl, etag)
                self.set_status("Announcement cleared!")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def publish_news(self):
        txt = self.ann_text.get("1.0", "end").strip()
        if not txt:
            messagebox.showwarning("Empty", "Enter a news message.")
            return
        def task():
            try:
                self.set_status("Publishing news...")
                tpl, etag = fetch_rc()
                params = tpl.setdefault("parameters", {})
                params.setdefault("news_text", {"valueType": "STRING"})["defaultValue"] = {"value": txt}
                params.setdefault("news_published_at_ms", {"valueType": "NUMBER"})["defaultValue"] = {"value": str(int(time.time() * 1000))}
                push_rc(tpl, etag)
                self.set_status("News live!")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def clear_news(self):
        def task():
            try:
                self.set_status("Clearing news...")
                tpl, etag = fetch_rc()
                params = tpl.setdefault("parameters", {})
                params.setdefault("news_text", {"valueType": "STRING"})["defaultValue"] = {"value": ""}
                params.setdefault("news_published_at_ms", {"valueType": "NUMBER"})["defaultValue"] = {"value": "0"}
                push_rc(tpl, etag)
                self.set_status("News cleared!")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def load_toggles(self):
        def task():
            try:
                self.set_status("Loading Remote Config...")
                tpl, _ = fetch_rc()
                params = tpl.get("parameters", {})
                for key, var in self.toggle_vars.items():
                    val = params.get(key, {}).get("defaultValue", {}).get("value", "")
                    if val in ("true", "false"):
                        self.after(0, lambda v=var, b=(val == "true"): v.set(b))
                ver = params.get("latest_version_code", {}).get("defaultValue", {}).get("value", "")
                if ver:
                    self.after(0, lambda v=ver: (self.ver_code.delete(0, "end"), self.ver_code.insert(0, v)))
                self.set_status("Loaded current settings")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def save_all_toggles(self):
        snapshot = {k: ("true" if v.get() else "false") for k, v in self.toggle_vars.items()}
        def task():
            try:
                self.set_status("Saving all toggles...")
                tpl, etag = fetch_rc()
                params = tpl.setdefault("parameters", {})
                for key, val in snapshot.items():
                    params.setdefault(key, {"valueType": "BOOLEAN"})["defaultValue"] = {"value": val}
                push_rc(tpl, etag)
                self.set_status("All toggles saved!")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def trigger_update(self):
        code = self.ver_code.get().strip()
        if not code.isdigit():
            messagebox.showwarning("Invalid", "Enter numeric versionCode.")
            return
        def task():
            try:
                self.set_status("Updating versionCode...")
                tpl, etag = fetch_rc()
                tpl.setdefault("parameters", {}).setdefault("latest_version_code", {"valueType": "NUMBER"})["defaultValue"] = {"value": code}
                push_rc(tpl, etag)
                self.set_status(f"latest_version_code = {code}")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def create_subject(self):
        name = self.new_subj_name.get().strip()
        yr = self.new_subj_year.get().strip()
        diff = self.new_subj_diff.get().strip()
        if not name:
            messagebox.showwarning("Empty", "Enter a subject name.")
            return
        def task():
            try:
                self.set_status("Creating subject...")
                doc_id = "".join(c if c.isalnum() or c in "-_" else "-" for c in name.lower()).strip("-")[:40]
                url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/subjects?documentId={doc_id}"
                body = json.dumps({
                    "fields": {
                        "name": {"stringValue": name},
                        "description": {"stringValue": f"Created via SUMESAI Admin (Year {yr})"},
                        "syllabusSummary": {"stringValue": name},
                        "difficulty": {"stringValue": diff},
                        "questionCount": {"integerValue": "0"},
                        "year": {"integerValue": yr},
                    }
                }).encode("utf-8")
                req = urllib.request.Request(
                    url,
                    data=body,
                    method="POST",
                    headers={"Authorization": f"Bearer {get_token()}", "Content-Type": "application/json"},
                )
                with urllib.request.urlopen(req, timeout=15):
                    pass
                self.set_status(f"Created {name} (Yr {yr})!")
                self.after(0, lambda: self.new_subj_name.delete(0, "end"))
                self.load_years()
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def load_years(self):
        def task():
            try:
                self.set_status("Loading Firestore...")
                req = urllib.request.Request(FS_URL, headers={"Authorization": f"Bearer {get_token()}"})
                with urllib.request.urlopen(req, timeout=15) as resp:
                    data = json.loads(resp.read().decode("utf-8"))
                counts = {1: 0, 2: 0, 3: 0, 4: 0}
                for d in data.get("documents", []):
                    yr = int(d.get("fields", {}).get("year", {}).get("integerValue", "1"))
                    counts[yr] = counts.get(yr, 0) + 1
                summary = "\n".join([f"Year {y}: {counts[y]} quizzes" for y in (1, 2, 3, 4)])
                self.after(0, lambda: self.year_info.config(text=summary))
                self.set_status("Loaded!")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def browse_syllabus_file(self):
        path = filedialog.askopenfilename(filetypes=[("Text/Syllabus", "*.txt *.md *.csv"), ("All files", "*.*")])
        if not path:
            return
        try:
            content = open(path, "r", encoding="utf-8", errors="ignore").read()
            self.syllabus_text.delete("1.0", "end")
            self.syllabus_text.insert("1.0", content)
            self.set_status(f"Loaded {os.path.basename(path)}")
        except Exception as e:
            messagebox.showerror("File Error", str(e))

    def on_subject_picked(self):
        course = self.gen_subject.get().strip()
        yr = getattr(self, "course_year_map", {}).get(course)
        if yr in ("1", "2", "3", "4"):
            self.gen_year.set(yr)
        if not self.gen_quiz_title.get().strip():
            self.gen_quiz_title.focus_set()
            self.set_status(f"Enter Quiz Title & Syllabus for {course}")

    def load_subject_list(self):
        def task():
            try:
                self.set_status("Loading subjects...")
                url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/subjects?pageSize=200"
                req = urllib.request.Request(url, headers={"Authorization": f"Bearer {get_token()}"})
                with urllib.request.urlopen(req, timeout=15) as r:
                    docs = json.loads(r.read().decode("utf-8")).get("documents", [])
                courses = set()
                self.course_year_map = {}
                for d in docs:
                    fields = d.get("fields", {})
                    raw_name = fields.get("name", {}).get("stringValue") or fields.get("title", {}).get("stringValue") or d["name"].split("/")[-1]
                    course = raw_name.split(" - ")[0].strip() if " - " in raw_name else raw_name.strip()
                    if course:
                        courses.add(course)
                        yr = str(fields.get("year", {}).get("integerValue") or "")
                        if yr in ("1", "2", "3", "4"):
                            self.course_year_map[course] = yr
                names = sorted(courses)
                self.after(0, lambda: self.gen_subject.config(values=names))
                self.set_status(f"Loaded {len(names)} courses")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def generate_and_upload_quiz(self):
        api_key = self.gemini_key.get().strip()
        subj = self.gen_subject.get().strip()
        quiz_title = self.gen_quiz_title.get().strip()
        syllabus = self.syllabus_text.get("1.0", "end").strip()
        yr = self.gen_year.get()
        diff = self.gen_diff.get()
        cnt = self.gen_count.get().strip()
        if not api_key or not subj or not quiz_title or not syllabus or not cnt.isdigit():
            messagebox.showwarning("Missing", "Fill Gemini Key, Subject, Quiz Title, Count, and Syllabus.")
            return
        try:
            open(os.path.expanduser("~/.sumesai_admin_gemini_key"), "w", encoding="utf-8").write(api_key)
        except Exception:
            pass

        mode = self.gen_mode.get() if hasattr(self, "gen_mode") else "MCQ"

        def task():
            try:
                self.set_status(f"Generating {mode} via Gemini...")
                if mode == "Coding":
                    prompt = (
                        f"Act as a university computer science professor. "
                        f"Generate {cnt} {diff} level coding problems for '{subj}' covering:\n{syllabus}\n\n"
                        f"Return ONLY a valid JSON array of objects, each with keys: "
                        f"\"title\" (string), \"language\" (e.g. \"C++\" or \"Python\"), "
                        f"\"problemStatement\" (string), \"sampleInput\" (string), \"sampleOutput\" (string), "
                        f"\"starterCode\" (string), \"solutionCode\" (string)."
                    )
                else:
                    prompt = (
                        f"Act as an experienced university professor and exam paper setter. "
                        f"Generate {cnt} {diff} level MCQs for '{subj}' covering this syllabus:\n{syllabus}\n\n"
                        f"Return ONLY a valid JSON array of objects, each with keys: "
                        f"\"question\" (string), \"options\" (array of 4 strings), \"correctIndex\" (int 0-3), \"explanation\" (string)."
                    )
                models_to_try = [
                    "gemini-3.5-flash-lite",
                    "gemini-3.1-flash-lite",
                    "gemini-flash-lite-latest",
                    "gemini-flash-latest",
                    "gemini-3-flash-preview",
                    "gemini-2.5-flash-lite",
                ]
                g_body = json.dumps({
                    "contents": [{"parts": [{"text": prompt}]}],
                    "generationConfig": {"responseMimeType": "application/json"}
                }).encode("utf-8")
                resp = None
                last_err = None
                for m_name in models_to_try:
                    self.set_status(f"Generating ({m_name})...")
                    g_url = f"https://generativelanguage.googleapis.com/v1beta/models/{m_name}:generateContent?key={urllib.parse.quote(api_key)}"
                    g_req = urllib.request.Request(g_url, data=g_body, headers={"Content-Type": "application/json"}, method="POST")
                    try:
                        with urllib.request.urlopen(g_req, timeout=90) as r:
                            resp = json.loads(r.read().decode("utf-8"))
                        break
                    except urllib.error.HTTPError as he:
                        detail = he.read().decode("utf-8", errors="ignore")
                        last_err = f"HTTP {he.code} ({m_name}): {detail[:300]}"
                        if he.code in (404, 429, 500, 503):
                            continue
                        raise RuntimeError(last_err)
                if resp is None:
                    raise RuntimeError(last_err or "All Gemini models failed.")
                raw_text = resp["candidates"][0]["content"]["parts"][0]["text"]
                questions = json.loads(raw_text)
                if not isinstance(questions, list) or not questions:
                    raise ValueError("Gemini did not return a non-empty JSON list.")

                self.set_status(f"Uploading {len(questions)} {mode} items...")
                full_name = f"{subj} - {quiz_title}"
                doc_id = "".join(c.lower() if c.isalnum() else "-" for c in full_name).strip("-")
                while "--" in doc_id:
                    doc_id = doc_id.replace("--", "-")
                tok = get_token()
                if mode == "Coding":
                    now_ms = int(time.time() * 1000)
                    for idx, q in enumerate(questions):
                        cid = f"{doc_id}_{now_ms}_{idx}"
                        c_body = json.dumps({"fields": {
                            "subjectCode": {"stringValue": subj.upper()},
                            "title": {"stringValue": str(q.get("title", f"Problem {idx+1}"))},
                            "language": {"stringValue": str(q.get("language", "C++"))},
                            "difficulty": {"stringValue": diff},
                            "problemStatement": {"stringValue": str(q.get("problemStatement", ""))},
                            "sampleInput": {"stringValue": str(q.get("sampleInput", ""))},
                            "sampleOutput": {"stringValue": str(q.get("sampleOutput", ""))},
                            "starterCode": {"stringValue": str(q.get("starterCode", ""))},
                            "solutionCode": {"stringValue": str(q.get("solutionCode", ""))},
                            "createdAtMs": {"integerValue": str(now_ms + idx)},
                        }}).encode("utf-8")
                        c_url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/coding_problems/{cid}"
                        c_req = urllib.request.Request(c_url, data=c_body, headers={
                            "Authorization": f"Bearer {tok}",
                            "Content-Type": "application/json",
                        }, method="PATCH")
                        with urllib.request.urlopen(c_req, timeout=20) as r:
                            r.read()
                    self.set_status(f"Uploaded {len(questions)} coding problems!")
                    return

                fs_body = json.dumps({"fields": {
                    "name": {"stringValue": full_name},
                    "description": {"stringValue": f"{subj} ({quiz_title})"},
                    "syllabusSummary": {"stringValue": syllabus[:400]},
                    "year": {"integerValue": str(yr)},
                    "difficulty": {"stringValue": diff},
                    "questionCount": {"integerValue": str(len(questions))},
                }}).encode("utf-8")
                fs_url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/subjects/{doc_id}"
                fs_req = urllib.request.Request(fs_url, data=fs_body, headers={
                    "Authorization": f"Bearer {tok}",
                    "Content-Type": "application/json",
                }, method="PATCH")
                with urllib.request.urlopen(fs_req, timeout=20) as r:
                    r.read()

                letters = ["A", "B", "C", "D"]
                for idx, q in enumerate(questions, start=1):
                    opts = [str(o) for o in q.get("options", [])[:4]]
                    while len(opts) < 4:
                        opts.append("")
                    c_idx = int(q.get("correctIndex", 0))
                    c_opt = letters[c_idx] if 0 <= c_idx < 4 else "A"
                    q_body = json.dumps({"fields": {
                        "questionNumber": {"integerValue": str(idx)},
                        "prompt": {"stringValue": str(q.get("question", ""))},
                        "optionA": {"stringValue": opts[0]},
                        "optionB": {"stringValue": opts[1]},
                        "optionC": {"stringValue": opts[2]},
                        "optionD": {"stringValue": opts[3]},
                        "correctOption": {"stringValue": c_opt},
                        "explanation": {"stringValue": str(q.get("explanation", ""))},
                        "difficulty": {"stringValue": diff},
                    }}).encode("utf-8")
                    q_url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/subjects/{doc_id}/questions/q{idx}"
                    q_req = urllib.request.Request(q_url, data=q_body, headers={
                        "Authorization": f"Bearer {tok}",
                        "Content-Type": "application/json",
                    }, method="PATCH")
                    with urllib.request.urlopen(q_req, timeout=20) as r:
                        r.read()
                # Also save/append syllabus into hidden learning_syllabi for the AI Learning tab
                try:
                    c_slug = "".join(c.lower() if c.isalnum() else "-" for c in subj).strip("-")
                    l_body = json.dumps({"fields": {
                        "courseCode": {"stringValue": subj.upper()},
                        "courseTitle": {"stringValue": quiz_title},
                        "year": {"integerValue": str(yr)},
                        "syllabusText": {"stringValue": syllabus},
                        "updatedAtMs": {"integerValue": str(int(time.time() * 1000))},
                    }}).encode("utf-8")
                    l_url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/learning_syllabi/{c_slug}"
                    urllib.request.urlopen(urllib.request.Request(l_url, data=l_body, headers={"Authorization": f"Bearer {tok}", "Content-Type": "application/json"}, method="PATCH"), timeout=15).read()
                except Exception:
                    pass
                self.set_status(f"Live: {full_name} ({len(questions)} MCQs)!")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def _purge_old_news(self, tok: str):
        try:
            url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/news_updates?pageSize=100"
            req = urllib.request.Request(url, headers={"Authorization": f"Bearer {tok}"})
            with urllib.request.urlopen(req, timeout=15) as r:
                docs = json.loads(r.read().decode("utf-8")).get("documents", [])
            cutoff_ms = int((time.time() - 86400) * 1000)
            for d in docs:
                created = int(d.get("fields", {}).get("createdAtMs", {}).get("integerValue", 0) or 0)
                if created and created < cutoff_ms:
                    d_url = f"https://firestore.googleapis.com/v1/{d['name']}"
                    d_req = urllib.request.Request(d_url, headers={"Authorization": f"Bearer {tok}"}, method="DELETE")
                    try:
                        urllib.request.urlopen(d_req, timeout=10).read()
                    except Exception:
                        pass
        except Exception:
            pass

    def open_news_drafter(self):
        win = tk.Toplevel(self)
        win.title("SUMESAI News Drafter")
        win.geometry("480x500")
        win.configure(bg="#0B1020")

        ttk.Label(win, text="Full News Drafter (Auto-expires in 24h)", style="Header.TLabel").pack(pady=(8, 4))

        ttk.Label(win, text="Headline / Title:").pack(anchor="w", padx=12)
        title_ent = tk.Entry(win, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat", font=("Segoe UI", 10))
        title_ent.pack(fill="x", padx=12, pady=(2, 6))

        opt_f = ttk.Frame(win)
        opt_f.pack(fill="x", padx=12, pady=2)
        ttk.Label(opt_f, text="Layout:").pack(side="left")
        layout_cb = ttk.Combobox(opt_f, values=["photo_and_news", "photo_only", "news_only"], width=15, state="readonly")
        layout_cb.set("photo_and_news")
        layout_cb.pack(side="left", padx=(4, 12))
        ttk.Label(opt_f, text="Align:").pack(side="left")
        align_cb = ttk.Combobox(opt_f, values=["left", "center", "right"], width=8, state="readonly")
        align_cb.set("left")
        align_cb.pack(side="left", padx=4)

        img_state = {"b64": "", "name": "No image selected"}
        img_lbl = ttk.Label(win, text=img_state["name"], foreground="#94A3B8")
        img_lbl.pack(anchor="w", padx=12, pady=(6, 2))

        def pick_img():
            path = filedialog.askopenfilename(filetypes=[("Images", "*.png *.jpg *.jpeg *.webp"), ("All files", "*.*")])
            if not path:
                return
            try:
                raw = open(path, "rb").read()
                if len(raw) > 550_000:
                    try:
                        from PIL import Image
                        import io
                        im = Image.open(path).convert("RGB")
                        im.thumbnail((1080, 1080))
                        buf = io.BytesIO()
                        im.save(buf, format="JPEG", quality=75)
                        raw = buf.getvalue()
                    except Exception:
                        messagebox.showwarning("Too Large", "Image > 550KB and Pillow not installed; please choose a smaller image.")
                        return
                img_state["b64"] = base64.b64encode(raw).decode("ascii")
                img_state["name"] = f"Attached: {os.path.basename(path)} ({len(raw)//1024} KB)"
                img_lbl.config(text=img_state["name"])
            except Exception as e:
                messagebox.showerror("Image Error", str(e))

        def clear_img():
            img_state["b64"] = ""
            img_state["name"] = "No image selected"
            img_lbl.config(text=img_state["name"])

        i_row = ttk.Frame(win)
        i_row.pack(fill="x", padx=12, pady=2)
        ttk.Button(i_row, text="Pick Photo", command=pick_img).pack(side="left", expand=True, fill="x", padx=(0, 4))
        ttk.Button(i_row, text="Clear Photo", command=clear_img).pack(side="left", expand=True, fill="x", padx=(4, 0))

        ttk.Label(win, text="News Body:").pack(anchor="w", padx=12, pady=(6, 2))
        body_txt = tk.Text(win, height=9, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat", font=("Segoe UI", 9))
        body_txt.pack(fill="both", expand=True, padx=12, pady=(0, 8))

        def publish_update():
            t = title_ent.get().strip()
            b = body_txt.get("1.0", "end").strip()
            lay = layout_cb.get()
            aln = align_cb.get()
            b64 = img_state["b64"]
            if lay == "photo_only" and not b64:
                messagebox.showwarning("Missing Photo", "Pick a photo for photo_only layout.")
                return
            if lay != "photo_only" and not t and not b and not b64:
                messagebox.showwarning("Empty", "Add a title, news body, or photo.")
                return
            def task():
                try:
                    self.set_status("Publishing update...")
                    tok = get_token()
                    self._purge_old_news(tok)
                    now_ms = int(time.time() * 1000)
                    nid = f"news_{now_ms}"
                    n_body = json.dumps({"fields": {
                        "title": {"stringValue": t},
                        "body": {"stringValue": b},
                        "imageBase64": {"stringValue": b64},
                        "layout": {"stringValue": lay},
                        "align": {"stringValue": aln},
                        "createdAtMs": {"integerValue": str(now_ms)},
                    }}).encode("utf-8")
                    n_url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/news_updates/{nid}"
                    n_req = urllib.request.Request(n_url, data=n_body, headers={
                        "Authorization": f"Bearer {tok}",
                        "Content-Type": "application/json",
                    }, method="PATCH")
                    with urllib.request.urlopen(n_req, timeout=25) as r:
                        r.read()
                    self.set_status("Update published live!")
                    self.after(0, lambda: messagebox.showinfo("Published", "News update is now live in SUMESAI!"))
                except Exception as e:
                    self.set_status("Error")
                    self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
            self.run_bg(task)

        def clear_all_updates():
            def task():
                try:
                    self.set_status("Clearing updates...")
                    tok = get_token()
                    url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/news_updates?pageSize=100"
                    req = urllib.request.Request(url, headers={"Authorization": f"Bearer {tok}"})
                    with urllib.request.urlopen(req, timeout=15) as r:
                        docs = json.loads(r.read().decode("utf-8")).get("documents", [])
                    for d in docs:
                        d_url = f"https://firestore.googleapis.com/v1/{d['name']}"
                        urllib.request.urlopen(urllib.request.Request(d_url, headers={"Authorization": f"Bearer {tok}"}, method="DELETE"), timeout=10).read()
                    self.set_status("All updates cleared!")
                except Exception as e:
                    self.set_status("Error")
                    self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
            self.run_bg(task)

        b_row = ttk.Frame(win)
        b_row.pack(fill="x", padx=12, pady=(0, 10))
        ttk.Button(b_row, text="Publish Update Now", command=publish_update).pack(side="left", expand=True, fill="x", padx=(0, 4))
        ttk.Button(b_row, text="Clear All Updates", command=clear_all_updates).pack(side="left", expand=True, fill="x", padx=(4, 0))

    def open_ai_theme_editor(self):
        win = tk.Toplevel(self)
        win.title("AI UI Theme Editor")
        win.geometry("380x240")
        win.configure(bg="#0B1020")

        ttk.Label(win, text="Edit App UI Theme with Gemini", style="Header.TLabel").pack(pady=(8, 4))
        ttk.Label(win, text="Describe the theme (e.g. 'Cyberpunk neon purple & cyan'):").pack(anchor="w", padx=12)
        prompt_ent = tk.Entry(win, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat", font=("Segoe UI", 9))
        prompt_ent.pack(fill="x", padx=12, pady=(4, 8))

        preview = tk.Label(win, text="Preview: #7C8CFF / #2DD4BF / #090D1A / #12182B", bg="#090D1A", fg="#7C8CFF", pady=8, font=("Segoe UI", 9, "bold"))
        preview.pack(fill="x", padx=12, pady=(0, 8))

        def apply_ai_theme():
            desc = prompt_ent.get().strip()
            api_key = self.gemini_key.get().strip()
            if not desc or not api_key:
                messagebox.showwarning("Missing", "Enter a theme description and ensure Gemini Key is set.")
                return
            def task():
                try:
                    self.set_status("Generating UI theme...")
                    p_txt = (
                        f"Create a dark-mode Material 3 mobile app color palette for: '{desc}'. "
                        f"Return ONLY a JSON object with 4 6-digit hex strings: "
                        f"\"primary\", \"secondary\", \"background\" (dark), \"surface\" (dark card)."
                    )
                    g_body = json.dumps({
                        "contents": [{"parts": [{"text": p_txt}]}],
                        "generationConfig": {"responseMimeType": "application/json"}
                    }).encode("utf-8")
                    resp = None
                    for m_name in ["gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemini-flash-lite-latest", "gemini-flash-latest"]:
                        try:
                            g_url = f"https://generativelanguage.googleapis.com/v1beta/models/{m_name}:generateContent?key={urllib.parse.quote(api_key)}"
                            with urllib.request.urlopen(urllib.request.Request(g_url, data=g_body, headers={"Content-Type": "application/json"}, method="POST"), timeout=30) as r:
                                resp = json.loads(r.read().decode("utf-8"))
                            break
                        except urllib.error.HTTPError as he:
                            if he.code in (404, 429, 500, 503):
                                continue
                            raise
                    if not resp:
                        raise RuntimeError("All Gemini models busy. Try again.")
                    pal = json.loads(resp["candidates"][0]["content"]["parts"][0]["text"])
                    p_hex = str(pal.get("primary", "#7C8CFF"))
                    s_hex = str(pal.get("secondary", "#2DD4BF"))
                    b_hex = str(pal.get("background", "#090D1A"))
                    u_hex = str(pal.get("surface", "#12182B"))

                    tpl, etag = fetch_rc()
                    params = tpl.setdefault("parameters", {})
                    for k, v in [("theme_primary_hex", p_hex), ("theme_secondary_hex", s_hex), ("theme_bg_hex", b_hex), ("theme_surface_hex", u_hex)]:
                        params.setdefault(k, {"valueType": "STRING"})["defaultValue"] = {"value": v}
                    push_rc(tpl, etag)
                    self.after(0, lambda: preview.config(text=f"Live: {p_hex} / {s_hex} / {b_hex} / {u_hex}", bg=b_hex, fg=p_hex))
                    self.set_status("AI Theme applied live!")
                except Exception as e:
                    self.set_status("Error")
                    self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
            self.run_bg(task)

        def reset_theme():
            def task():
                try:
                    self.set_status("Resetting theme...")
                    tpl, etag = fetch_rc()
                    params = tpl.setdefault("parameters", {})
                    for k, v in [("theme_primary_hex", "#7C8CFF"), ("theme_secondary_hex", "#2DD4BF"), ("theme_bg_hex", "#090D1A"), ("theme_surface_hex", "#12182B")]:
                        params.setdefault(k, {"valueType": "STRING"})["defaultValue"] = {"value": v}
                    push_rc(tpl, etag)
                    self.after(0, lambda: preview.config(text="Reset to Default Theme", bg="#090D1A", fg="#7C8CFF"))
                    self.set_status("Default theme restored!")
                except Exception as e:
                    self.set_status("Error")
                    self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
            self.run_bg(task)

        r_row = ttk.Frame(win)
        r_row.pack(fill="x", padx=12, pady=(4, 10))
        ttk.Button(r_row, text="Apply AI Theme", command=apply_ai_theme).pack(side="left", expand=True, fill="x", padx=(0, 4))
        ttk.Button(r_row, text="Reset Default", command=reset_theme).pack(side="left", expand=True, fill="x", padx=(4, 0))

    def open_syllabus_manager(self):
        win = tk.Toplevel(self)
        win.title("Learning Syllabus Manager")
        win.geometry("460x440")
        win.configure(bg="#0B1020")

        ttk.Label(win, text="Add Hidden Syllabus for AI Learning", style="Header.TLabel").pack(pady=(8, 4))
        row1 = ttk.Frame(win)
        row1.pack(fill="x", padx=12, pady=2)
        ttk.Label(row1, text="Code:").pack(side="left")
        code_ent = tk.Entry(row1, width=10, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat")
        code_ent.pack(side="left", padx=(4, 8))
        ttk.Label(row1, text="Title:").pack(side="left")
        title_ent = tk.Entry(row1, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat")
        title_ent.pack(side="left", expand=True, fill="x", padx=(4, 8))
        ttk.Label(row1, text="Yr:").pack(side="left")
        yr_cb = ttk.Combobox(row1, values=["1", "2", "3", "4"], width=2, state="readonly")
        yr_cb.set("2")
        yr_cb.pack(side="left")

        ttk.Label(win, text="Complete Syllabus Text (hidden from students):").pack(anchor="w", padx=12, pady=(6, 2))
        syl_txt = tk.Text(win, height=12, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat", font=("Segoe UI", 9))
        syl_txt.pack(fill="both", expand=True, padx=12, pady=(0, 8))

        def pick_syl_file():
            path = filedialog.askopenfilename(filetypes=[("Syllabus", "*.txt *.md *.pdf"), ("All files", "*.*")])
            if not path:
                return
            try:
                if path.lower().endswith(".pdf"):
                    try:
                        import pypdf
                        reader = pypdf.PdfReader(path)
                        txt = "\n".join(p.extract_text() or "" for p in reader.pages)
                    except Exception:
                        messagebox.showwarning("PDF", "Install pypdf or paste text / use .txt file.")
                        return
                else:
                    txt = open(path, "r", encoding="utf-8", errors="ignore").read()
                syl_txt.delete("1.0", "end")
                syl_txt.insert("1.0", txt.strip())
            except Exception as e:
                messagebox.showerror("File Error", str(e))

        def save_syl():
            c = code_ent.get().strip().upper()
            t = title_ent.get().strip() or c
            y = yr_cb.get()
            s = syl_txt.get("1.0", "end").strip()
            if not c or not s:
                messagebox.showwarning("Missing", "Enter Course Code and Syllabus Text.")
                return
            def task():
                try:
                    self.set_status(f"Saving syllabus {c}...")
                    tok = get_token()
                    slug = "".join(ch.lower() if ch.isalnum() else "-" for ch in c).strip("-")
                    body = json.dumps({"fields": {
                        "courseCode": {"stringValue": c},
                        "courseTitle": {"stringValue": t},
                        "year": {"integerValue": str(y)},
                        "syllabusText": {"stringValue": s},
                        "updatedAtMs": {"integerValue": str(int(time.time() * 1000))},
                    }}).encode("utf-8")
                    url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/learning_syllabi/{slug}"
                    urllib.request.urlopen(urllib.request.Request(url, data=body, headers={"Authorization": f"Bearer {tok}", "Content-Type": "application/json"}, method="PATCH"), timeout=20).read()
                    self.set_status(f"Saved syllabus {c}!")
                    self.after(0, lambda: messagebox.showinfo("Saved", f"{c} syllabus saved for AI Learning!"))
                except Exception as e:
                    self.set_status("Error")
                    self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
            self.run_bg(task)

        s_btn_row = ttk.Frame(win)
        s_btn_row.pack(fill="x", padx=12, pady=(0, 10))
        ttk.Button(s_btn_row, text="Browse File (.txt/.pdf)", command=pick_syl_file).pack(side="left", expand=True, fill="x", padx=(0, 4))
        ttk.Button(s_btn_row, text="Save Hidden Syllabus", command=save_syl).pack(side="left", expand=True, fill="x", padx=(4, 0))

    def refresh_users_log(self):
        def task():
            try:
                self.set_status("Loading users log...")
                url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/ai_search_logs?pageSize=100"
                req = urllib.request.Request(url, headers={"Authorization": f"Bearer {get_token()}"})
                with urllib.request.urlopen(req, timeout=15) as r:
                    docs = json.loads(r.read().decode("utf-8")).get("documents", [])
                rows = []
                for d in docs:
                    f = d.get("fields", {})
                    ts = int(f.get("timestampMs", {}).get("integerValue", 0) or 0)
                    usr = f.get("userName", {}).get("stringValue", "Guest")
                    yr = f.get("userYear", {}).get("integerValue", "?")
                    course = f.get("matchedCourse", {}).get("stringValue", "")
                    q = f.get("query", {}).get("stringValue", "")
                    t_str = time.strftime("%m-%d %H:%M", time.localtime(ts / 1000)) if ts else ""
                    rows.append((ts, f"[{t_str}] {usr} (Yr {yr}) [{course}]: {q}"))
                rows.sort(key=lambda x: x[0], reverse=True)
                txt = "\n".join(r[1] for r in rows) if rows else "No AI searches logged yet."
                self.after(0, lambda: (self.users_log_box.delete("1.0", "end"), self.users_log_box.insert("1.0", txt)))
                self.set_status(f"Loaded {len(rows)} user logs")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def open_ai_searches(self):
        win = tk.Toplevel(self)
        win.title("AI Search Logs")
        win.geometry("520x440")
        win.configure(bg="#0B1020")

        ttk.Label(win, text="Student AI Search History", style="Header.TLabel").pack(pady=(8, 4))
        box = tk.Text(win, bg="#141C33", fg="#E2E8F0", relief="flat", font=("Consolas", 9))
        box.pack(fill="both", expand=True, padx=12, pady=(0, 8))

        def load_logs():
            def task():
                try:
                    self.set_status("Loading AI search logs...")
                    url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/ai_search_logs?pageSize=100"
                    req = urllib.request.Request(url, headers={"Authorization": f"Bearer {get_token()}"})
                    with urllib.request.urlopen(req, timeout=15) as r:
                        docs = json.loads(r.read().decode("utf-8")).get("documents", [])
                    rows = []
                    for d in docs:
                        f = d.get("fields", {})
                        ts = int(f.get("timestampMs", {}).get("integerValue", 0) or 0)
                        usr = f.get("userName", {}).get("stringValue", "Guest")
                        yr = f.get("userYear", {}).get("integerValue", "?")
                        course = f.get("matchedCourse", {}).get("stringValue", "")
                        q = f.get("query", {}).get("stringValue", "")
                        t_str = time.strftime("%m-%d %H:%M", time.localtime(ts / 1000)) if ts else ""
                        rows.append((ts, f"[{t_str}] {usr} (Yr {yr}) [{course}]: {q}"))
                    rows.sort(key=lambda x: x[0], reverse=True)
                    txt = "\n".join(r[1] for r in rows) if rows else "No AI searches logged yet."
                    self.after(0, lambda: (box.delete("1.0", "end"), box.insert("1.0", txt)))
                    self.set_status(f"Loaded {len(rows)} AI searches")
                except Exception as e:
                    self.set_status("Error")
                    self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
            self.run_bg(task)

        ttk.Button(win, text="Refresh AI Searches", command=load_logs).pack(fill="x", padx=12, pady=(0, 10))
        load_logs()


if __name__ == "__main__":
    SumesaiAdminApp().mainloop()
