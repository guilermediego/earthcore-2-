#!/usr/bin/env python3
"""Verificações rápidas do Earth Core (sem compilar). Usado pelos hooks e pelo CI."""
import hashlib, json, pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
MANIFEST = ROOT / "tools/protected.sha256"
PROTECTED_DIRS = ("recovery-from-jar", "original-src")
PINS = {"minecraft_version": "1.21.1", "neo_version": "21.1.92"}
BAD_JAVA = {
    r"\bnet\.minecraftforge\.": "pacote do Forge; este projeto é NeoForge",
    r"\bcpw\.mods\.fml\b": "pacote do Forge antigo",
    r"\bnet\.fabricmc\.": "pacote do Fabric",
    r"\bnew\s+ResourceLocation\s*\(": "construtor privado na 1.21; use ResourceLocation.fromNamespaceAndPath/parse",
}
BAD_DIRS = {"recipes": "recipe", "loot_tables": "loot_table", "advancements": "advancement",
            "tags/blocks": "tags/block", "tags/items": "tags/item", "tags/fluids": "tags/fluid"}

def rel(p):
    return p.relative_to(ROOT).as_posix()

def check_text(path, text):
    """Regras sobre o conteúdo de um arquivo (path relativo à raiz)."""
    out = []
    if path.startswith("src/") and path.endswith(".java"):
        for rx, why in BAD_JAVA.items():
            m = re.search(rx, text)
            if m:
                out.append(f"{path}:{text[:m.start()].count(chr(10)) + 1}: {why}")
    if path == "gradle.properties":
        props = dict(re.findall(r"(?m)^\s*([\w.]+)\s*=\s*(.*?)\s*$", text))
        out += [f"{path}: {k} deve ser {v} (está {props.get(k)})" for k, v in PINS.items() if props.get(k) != v]
    if path == "build.gradle" and not re.search(r"JavaLanguageVersion\.of\(\s*21\s*\)", text):
        out.append(f"{path}: o toolchain deve ser Java 21")
    if path.endswith((".json", ".mcmeta")):
        try:
            json.loads(text)
        except ValueError as e:
            out.append(f"{path}: JSON inválido: {e}")
    return out

def check_file(p):
    try:
        out = check_text(rel(p), p.read_text("utf-8"))
    except UnicodeDecodeError:
        return [f"{rel(p)}: não é UTF-8"]
    if p.suffix == ".png" or not p.is_relative_to(RES / "data"):
        return out
    parts = "/".join(p.relative_to(RES / "data").parts[1:])
    out += [f"{rel(p)}: pasta '{a}/' mudou para '{b}/' na 1.21" for a, b in BAD_DIRS.items() if parts.startswith(a + "/")]
    return out

def walk(v, key):
    if isinstance(v, dict):
        for k, x in v.items():
            if k == key and isinstance(x, str):
                yield x
            yield from walk(x, key)
    elif isinstance(v, list):
        for x in v:
            yield from walk(x, key)

def check_refs():
    """blockstate -> modelo -> textura, só no namespace earthcore; e paridade de traduções."""
    out, a = [], RES / "assets/earthcore"
    def load(p):
        try:
            return json.loads(p.read_text("utf-8"))
        except ValueError:
            return {}
    def need(src, ref, kind, ext):
        if ref.startswith("earthcore:") and not (a / kind / (ref[10:] + ext)).is_file():
            out.append(f"{rel(src)}: referência ausente {ref}")
    for p in a.glob("blockstates/**/*.json"):
        for r in walk(load(p), "model"):
            need(p, r, "models", ".json")
    for p in a.glob("models/**/*.json"):
        d = load(p)
        need(p, d.get("parent", ""), "models", ".json")
        for r in d.get("textures", {}).values():
            need(p, r, "textures", ".png")
    en, pt = (set(load(a / f"lang/{n}.json")) for n in ("en_us", "pt_br"))
    out += [f"lang: chave '{k}' falta em {'pt_br' if k in en else 'en_us'}" for k in sorted(en ^ pt)]
    return out

def protected_files():
    fs = [f for d in PROTECTED_DIRS for f in (ROOT / d).rglob("*") if f.is_file()]
    fs += [ROOT / "RECOVERY-README.md"]
    return sorted(fs, key=rel)

def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()

def check_protected():
    if not MANIFEST.is_file():
        return ["tools/protected.sha256 ausente"]
    want = dict(l.split("  ", 1)[::-1] for l in MANIFEST.read_text("utf-8").splitlines() if l)
    have = {rel(f): sha(f) for f in protected_files()}
    return [f"{k}: arquivo recuperado alterado, removido ou novo" for k in sorted(want.keys() | have.keys())
            if want.get(k) != have.get(k)]

def check_all():
    out = []
    for f in ("gradle.properties", "build.gradle", "src/main/resources/META-INF/neoforge.mods.toml"):
        if not (ROOT / f).is_file():
            out.append(f"{f}: ausente")
    files = [ROOT / "gradle.properties", ROOT / "build.gradle"]
    files += [f for f in (ROOT / "src").rglob("*") if f.suffix in (".java", ".json", ".mcmeta")]
    for f in files:
        if f.is_file():
            out += check_file(f)
    return out + check_refs() + check_protected()

if __name__ == "__main__":
    if sys.argv[1:] == ["--lock"]:
        MANIFEST.write_text("".join(f"{sha(f)}  {rel(f)}\n" for f in protected_files()), "utf-8")
        sys.exit(0)
    errs = check_all()
    for e in errs:
        print("ERRO:", e)
    print(f"{len(errs)} erro(s)")
    sys.exit(1 if errs else 0)
