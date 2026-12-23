#!/usr/bin/env python3
"""Hooks do Claude Code. Uso: hooks.py session|pre|post|stop (JSON no stdin)."""
import hashlib, json, os, pathlib, re, shutil, subprocess, sys
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import check

ROOT = check.ROOT
STATE = ROOT / ".claude/state"
MAX_BLOCKS = 3
DENY = ("recovery-from-jar/", "RECOVERY-README.md", "original-src/", "tools/protected.sha256", ".claude/state/")
ASK = ("build.gradle", "gradle.properties", "settings.gradle", ".github/", ".claude/", "tools/")

def block(msg):
    print(msg, file=sys.stderr)
    sys.exit(2)

def emit(event, **kw):
    print(json.dumps({"hookSpecificOutput": {"hookEventName": event, **kw}}, ensure_ascii=False))
    sys.exit(0)

def relpath(p):
    p = pathlib.Path(p)
    p = (p if p.is_absolute() else ROOT / p).resolve()
    return p.relative_to(ROOT).as_posix() if p.is_relative_to(ROOT) else None

def fingerprint():
    h = hashlib.sha256()
    files = [ROOT / n for n in ("build.gradle", "settings.gradle", "gradle.properties")]
    files += (ROOT / "src").rglob("*")
    for f in sorted(files):
        if f.is_file():
            h.update(f.relative_to(ROOT).as_posix().encode() + b"\0" + f.read_bytes() + b"\0")
    return h.hexdigest()

def pre(d):
    tool, inp = d.get("tool_name"), d.get("tool_input", {})
    if tool in ("Bash", "PowerShell", "Monitor"):
        c = inp.get("command", "")
        if re.search(r"git\s+(reset\s+--hard|clean\b|push\b.*(--force|\s-f\b))", c):
            block("Bloqueado: comando git destrutivo.")
        if re.search(r"(recovery-from-jar|original-src|protected\.sha256)", c) and \
           re.search(r"\b(rm|mv|truncate|tee|Remove-Item|Move-Item)\b|sed\s+-i|>|check\.py\s+--lock", c):
            block("Bloqueado: o comando pode alterar arquivos recuperados do Earth Core.")
        if re.search(r"check\.py\s+--lock", c):
            block("Bloqueado: o manifesto de proteção só deve ser regravado por uma pessoa.")
        return
    path = relpath(inp.get("file_path") or inp.get("notebook_path") or "")
    if path is None:
        return
    if path.startswith(DENY):
        block(f"Bloqueado: {path} é protegido (material recuperado ou estado das verificações).")
    f = ROOT / path
    new = inp.get("content")
    if new is None and f.is_file() and inp.get("old_string"):
        old = f.read_text("utf-8", "replace")
        new = old.replace(inp["old_string"], inp.get("new_string", ""), -1 if inp.get("replace_all") else 1)
    if new is not None:
        errs = check.check_text(path, new)
        if errs:
            block("Bloqueado, a alteração viola as regras do projeto:\n" + "\n".join(errs))
    notes = ["Alvo: Minecraft 1.21.1, NeoForge 21.1.92, Java 21. Não invente APIs; preserve funcionalidades.",
             "Alteração em várias classes ou registros exige Plan Mode."]
    if path.endswith(".java"):
        name = pathlib.Path(path).stem
        refs = [x.relative_to(ROOT).as_posix() for x in (ROOT / "src").rglob("*.java")
                if x.stem != name and re.search(rf"\b{re.escape(name)}\b", x.read_text("utf-8", "replace"))]
        if refs:
            notes.append(f"Leia antes; usam {name}: " + ", ".join(sorted(refs)[:15]))
    ctx = " ".join(notes)
    if path.startswith(ASK):
        emit("PreToolUse", permissionDecision="ask", additionalContext=ctx,
             permissionDecisionReason=f"{path} afeta build, CI ou verificações; confirme.")
    emit("PreToolUse", additionalContext=ctx)

def post(d):
    path = relpath(d.get("tool_input", {}).get("file_path", ""))
    if not path or not (ROOT / path).is_file():
        return
    errs = []
    if path.endswith((".java", ".json", ".mcmeta", ".gradle", ".properties")):
        errs += check.check_file(ROOT / path)
    if path.startswith("src/main/resources/assets/") and path.endswith(".json"):
        errs += check.check_refs()
    if errs:
        block("Verificação após a edição falhou; corrija:\n" + "\n".join(errs[:20]))

def build():
    wrapper = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    exe = os.environ.get("EARTHCORE_GRADLE") or (str(wrapper) if wrapper.is_file() else shutil.which("gradle"))
    if not exe:
        return False, "Gradle 8.14.3 não encontrado (instale ou defina EARTHCORE_GRADLE)."
    try:
        r = subprocess.run([exe, "build", "--no-daemon"], cwd=ROOT, capture_output=True, text=True,
                           errors="replace", timeout=540)
    except (OSError, subprocess.TimeoutExpired) as e:
        return False, f"Build não concluiu: {e}"
    log = r.stdout + r.stderr
    STATE.mkdir(parents=True, exist_ok=True)
    (STATE / "build.log").write_text(log, "utf-8")
    lines = log.splitlines()
    i = next((n for n, l in enumerate(lines) if "error:" in l or "What went wrong" in l), max(0, len(lines) - 30))
    return r.returncode == 0, "\n".join(lines[i:i + 30])

def session(d):
    ok = STATE / "ok"
    if not ok.is_file():
        STATE.mkdir(parents=True, exist_ok=True)
        ok.write_text(fingerprint())
        print("Verificações do Earth Core ativas. O estado atual do código ainda não foi confirmado por build.")

def stop(d):
    if d.get("permission_mode") == "plan":
        return
    STATE.mkdir(parents=True, exist_ok=True)
    ok, count = STATE / "ok", STATE / "blocks"
    errs = check.check_all()
    fp = fingerprint()
    msg = "\n".join(errs[:20])
    if not errs and (not ok.is_file() or ok.read_text() != fp):
        passed, log = build()
        if passed:
            ok.write_text(fp)
        else:
            msg = "gradle build falhou:\n" + log
    if not msg:
        count.unlink(missing_ok=True)
        return
    n = int(count.read_text()) + 1 if d.get("stop_hook_active") and count.is_file() else 1
    count.write_text(str(n))
    if n <= MAX_BLOCKS:
        block(f"A tarefa não está concluída (tentativa {n}/{MAX_BLOCKS}).\n{msg}")
    # evita laço infinito: encerra, mas avisa que NÃO foi verificado
    print(json.dumps({"systemMessage": "NÃO VERIFICADO: as verificações continuam falhando.\n" + msg[:1500]},
                     ensure_ascii=False))

if __name__ == "__main__":
    try:
        {"session": session, "pre": pre, "post": post, "stop": stop}[sys.argv[1]](json.load(sys.stdin))
    except Exception as e:  # falha do hook nunca deve passar em silêncio
        block(f"Erro no hook {sys.argv[1:]}: {e!r}")
