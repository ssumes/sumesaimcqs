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
        style.configure("TNotebook.Tab", background="#141C33", foreground="#94A3B8", padding=(8, 4))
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
        ttk.Button(btn_row, text="Save All Toggles", command=self.save_all_toggles).pack(side="left", expand=True, fill="x", padx=(2, 0))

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
        ttk.Button(t3, text="Refresh Year Counts", command=self.load_years).pack(fill="x", padx=8, pady=(2, 4))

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
        ttk.Button(s_row, text="↻", width=3, command=self.load_subject_list).pack(side="left")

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
        ttk.Label(f_row, text="Syllabus:").pack(side="left")
        ttk.Button(f_row, text="Browse File", command=self.browse_syllabus_file).pack(side="right")

        self.syllabus_text = tk.Text(t4, height=4, bg="#141C33", fg="#FFFFFF", insertbackground="#FFFFFF", relief="flat", font=("Segoe UI", 8))
        self.syllabus_text.pack(fill="both", expand=True, padx=8, pady=2)
        ttk.Button(t4, text="Generate & Upload Quiz", command=self.generate_and_upload_quiz).pack(fill="x", padx=8, pady=(2, 4))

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

    def load_subject_list(self):
        def task():
            try:
                self.set_status("Loading subjects...")
                url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/subjects?pageSize=100"
                req = urllib.request.Request(url, headers={"Authorization": f"Bearer {get_token()}"})
                with urllib.request.urlopen(req, timeout=15) as r:
                    docs = json.loads(r.read().decode("utf-8")).get("documents", [])
                names = sorted({d.get("fields", {}).get("title", {}).get("stringValue") or d["name"].split("/")[-1] for d in docs})
                self.after(0, lambda: self.gen_subject.config(values=names))
                self.set_status(f"Loaded {len(names)} subjects")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)

    def generate_and_upload_quiz(self):
        api_key = self.gemini_key.get().strip()
        subj = self.gen_subject.get().strip()
        syllabus = self.syllabus_text.get("1.0", "end").strip()
        yr = self.gen_year.get()
        diff = self.gen_diff.get()
        cnt = self.gen_count.get().strip()
        if not api_key or not subj or not syllabus or not cnt.isdigit():
            messagebox.showwarning("Missing", "Fill Gemini Key, Subject, Count, and Syllabus.")
            return
        try:
            open(os.path.expanduser("~/.sumesai_admin_gemini_key"), "w", encoding="utf-8").write(api_key)
        except Exception:
            pass

        def task():
            try:
                self.set_status("Generating MCQs via Gemini...")
                prompt = (
                    f"Act as an experienced university professor and exam paper setter. "
                    f"Generate {cnt} {diff} level MCQs for '{subj}' covering this syllabus:\n{syllabus}\n\n"
                    f"Return ONLY a valid JSON array of objects, each with keys: "
                    f"\"question\" (string), \"options\" (array of 4 strings), \"correctIndex\" (int 0-3), \"explanation\" (string)."
                )
                g_url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key={urllib.parse.quote(api_key)}"
                g_body = json.dumps({
                    "contents": [{"parts": [{"text": prompt}]}],
                    "generationConfig": {"responseMimeType": "application/json"}
                }).encode("utf-8")
                g_req = urllib.request.Request(g_url, data=g_body, headers={"Content-Type": "application/json"}, method="POST")
                with urllib.request.urlopen(g_req, timeout=90) as r:
                    resp = json.loads(r.read().decode("utf-8"))
                raw_text = resp["candidates"][0]["content"]["parts"][0]["text"]
                questions = json.loads(raw_text)
                if not isinstance(questions, list) or not questions:
                    raise ValueError("Gemini did not return a non-empty JSON list.")

                self.set_status(f"Uploading {len(questions)} MCQs...")
                doc_id = "".join(c.lower() if c.isalnum() else "_" for c in subj).strip("_")
                q_vals = []
                for q in questions:
                    opts = [{"stringValue": str(o)} for o in q.get("options", [])[:4]]
                    q_vals.append({"mapValue": {"fields": {
                        "question": {"stringValue": str(q.get("question", ""))},
                        "options": {"arrayValue": {"values": opts}},
                        "correctIndex": {"integerValue": str(int(q.get("correctIndex", 0)))},
                        "explanation": {"stringValue": str(q.get("explanation", ""))},
                    }}})
                fs_body = json.dumps({"fields": {
                    "title": {"stringValue": subj},
                    "subjectCode": {"stringValue": doc_id.upper()},
                    "year": {"integerValue": yr},
                    "difficulty": {"stringValue": diff},
                    "questions": {"arrayValue": {"values": q_vals}},
                }}).encode("utf-8")
                fs_url = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/subjects/{doc_id}"
                fs_req = urllib.request.Request(fs_url, data=fs_body, headers={
                    "Authorization": f"Bearer {get_token()}",
                    "Content-Type": "application/json",
                }, method="PATCH")
                with urllib.request.urlopen(fs_req, timeout=20) as r:
                    r.read()
                self.set_status(f"Uploaded {len(questions)} MCQs to {subj}!")
            except Exception as e:
                self.set_status("Error")
                self.after(0, lambda err=str(e): messagebox.showerror("Error", err))
        self.run_bg(task)


if __name__ == "__main__":
    SumesaiAdminApp().mainloop()
