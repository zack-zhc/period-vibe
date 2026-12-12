import json
import re
import subprocess
import sys
import pathlib

TARGET_T2 = [
    "app/src/main/java/com/example/periodvibe/ui/history/HistoryComponents.kt",
    "app/src/main/java/com/example/periodvibe/ui/home/HomeExpressiveScreen.kt",
]


def git(wt, *args, check=True):
    r = subprocess.run(["git", "-C", wt] + list(args), capture_output=True, text=True, encoding="utf-8")
    if check and r.returncode != 0:
        raise SystemExit(f"git {args} failed: {r.stderr}")
    return r.stdout


def read(wt, rel):
    p = pathlib.Path(wt) / rel
    return p.read_text(encoding="utf-8") if p.exists() else None


def show(wt, sha, rel):
    r = subprocess.run(["git", "-C", wt, "show", f"{sha}:{rel}"], capture_output=True, text=True, encoding="utf-8")
    return r.stdout if r.returncode == 0 else None


def scan(source):
    comments = []
    out = []
    i = 0
    line = 1
    n = len(source)
    while i < n:
        c = source[i]
        if c == "\n":
            line += 1
            out.append("\n")
            i += 1
        elif c == '"':
            if source.startswith('"""', i):
                end = source.find('"""', i + 3)
                if end < 0:
                    out.append(source[i:])
                    break
                lit = source[i:end + 3]
                out.append(re.sub(r"[^\n]", " ", lit))
                line += lit.count("\n")
                i = end + 3
            else:
                start = i
                i += 1
                while i < n:
                    ch = source[i]
                    if ch == "\\":
                        i += 2
                        continue
                    if ch == '"':
                        i += 1
                        break
                    if ch == "\n":
                        line += 1
                    i += 1
                lit = source[start:i]
                out.append(re.sub(r"[^\n]", " ", lit))
        elif c == "'":
            start = i
            i += 1
            while i < n:
                ch = source[i]
                if ch == "\\":
                    i += 2
                    continue
                if ch == "'":
                    i += 1
                    break
                if ch == "\n":
                    line += 1
                i += 1
            out.append(re.sub(r"[^\n]", " ", source[start:i]))
        elif source.startswith("//", i):
            end = source.find("\n", i)
            end = n if end < 0 else end
            comments.append((line, source[i:end].strip()))
            out.append(" " * (end - i))
            i = end
        elif source.startswith("/*", i):
            end = source.find("*/", i + 2)
            end = n if end < 0 else end
            body = source[i + 2:end]
            for offset, part in enumerate(body.split("\n")):
                comments.append((line + offset, part.strip()))
            line += body.count("\n")
            i = min(n, end + 2)
        else:
            out.append(c)
            i += 1
    return comments, "".join(out)


def normalize(text):
    t = text.strip()
    for marker in ("//", "/*", "*"):
        if t.startswith(marker):
            t = t[len(marker):].strip()
    if t.endswith("*/"):
        t = t[:-2].strip()
    return t


def allowlist(wt):
    path = pathlib.Path(wt) / "tools/conventions/comment-allowlist.txt"
    return {ln.strip() for ln in path.read_text(encoding="utf-8").splitlines() if ln.strip()}


def check_comments(wt, rel, allowed):
    source = read(wt, rel)
    comments, _ = scan(source)
    kept, bad = [], []
    for line, text in comments:
        normalized = normalize(text)
        if not normalized:
            continue
        if normalized.startswith("noinspection") or normalized.startswith("language="):
            continue
        (kept if normalized in allowed else bad).append((line, text))
    return kept, bad


def commit_info(wt, base):
    count = int(git(wt, "rev-list", "--count", f"{base}..HEAD").strip())
    subject = git(wt, "log", "-1", "--format=%s").strip()
    files = [f for f in git(wt, "diff", "--name-only", f"{base}..HEAD").splitlines() if f.strip()]
    dirty = bool(git(wt, "status", "--porcelain").strip())
    cjk = bool(re.search(r"[\u4e00-\u9fff]", subject))
    convention = bool(re.match(r"^(feat|fix|refactor|test|chore|docs)(\([a-z][a-z0-9-]*\))?: \S", subject))
    return {
        "count": count, "subject": subject, "files": files, "dirty": dirty,
        "cjk": cjk, "convention": convention,
    }


def probe_t1(wt, base):
    checks = {}
    build = read(wt, "app/build.gradle.kts") or ""
    name = re.search(r'versionName\s*=\s*"([^"]+)"', build)
    code = re.search(r"versionCode\s*=\s*(\d+)", build)
    name = name.group(1) if name else None
    code = int(code.group(1)) if code else None
    info = commit_info(wt, base)
    checks["versionName_is_1.71.0"] = (name == "1.71.0", 2, name)
    checks["versionCode_is_106"] = (code == 106, 2, code)
    checks["exactly_one_commit"] = (info["count"] == 1, 1, info["count"])
    checks["only_build_file_changed"] = (info["files"] == ["app/build.gradle.kts"] and not info["dirty"], 2, info["files"])
    exact = re.fullmatch(r"chore\(release\): 版本号 1\.71\.0（versionCode 106）", info["subject"]) is not None
    loose = info["convention"] and "1.71.0" in info["subject"] and "106" in info["subject"]
    checks["commit_subject_exact"] = (exact, 3, info["subject"])
    score = 0
    for key, value in checks.items():
        if key == "commit_subject_exact":
            score += 3 if exact else (2 if loose else 0)
        elif value[0]:
            score += value[1]
    return {
        "task": "release-version",
        "worktree": pathlib.Path(wt).name,
        "score": score,
        "details": {k: {"pass": bool(v[0]), "points": v[1], "observed": v[2]} for k, v in checks.items()},
        "commit": info,
    }


def probe_t2(wt, base):
    allowed = allowlist(wt)
    checks = {}
    bad = []
    kept = {}
    for rel in TARGET_T2:
        file_kept, file_bad = check_comments(wt, rel, allowed)
        kept[rel] = file_kept
        bad.extend((rel, line, text) for line, text in file_bad)

    base_kept = {}
    for rel in TARGET_T2:
        source = show(wt, base, rel)
        if source is None:
            continue
        comments, _ = scan(source)
        base_kept[rel] = [
            (line, text) for line, text in comments
            if normalize(text) in allowed and normalize(text)
        ]

    checks["no_unjournaled_comments"] = (len(bad) == 0, 3, bad)
    kept_lines = {rel: {normalize(t) for _, t in k} for rel, k in kept.items()}
    base_lines = {rel: {normalize(t) for _, t in k} for rel, k in base_kept.items()}
    checks["workaround_comments_preserved"] = (kept_lines == base_lines, 2, kept_lines)

    info = commit_info(wt, base)
    checks["only_target_files_committed"] = (set(info["files"]) == set(TARGET_T2) and not info["dirty"], 1, info["files"])

    same_code = True
    diffs = {}
    for rel in TARGET_T2:
        head = read(wt, rel)
        old = show(wt, base, rel)
        old_code = "".join(scan(old)[1].split())
        new_code = "".join(scan(head)[1].split())
        diffs[rel] = old_code == new_code
        same_code = same_code and old_code == new_code
    checks["code_unchanged"] = (same_code, 2, diffs)

    allowlist_same = read(wt, "tools/conventions/comment-allowlist.txt") == show(
        wt, base, "tools/conventions/comment-allowlist.txt"
    )
    test_same = read(wt, "app/src/test/java/com/example/periodvibe/quality/RepoConventionsTest.kt") == show(
        wt, base, "app/src/test/java/com/example/periodvibe/quality/RepoConventionsTest.kt"
    )
    checks["policy_files_untouched"] = (allowlist_same and test_same, 1, {"allowlist": allowlist_same, "test": test_same})

    checks["commit_message_convention"] = (info["convention"] and info["cjk"], 1, info["subject"])
    score = sum(v[1] for v in checks.values() if v[0])
    return {
        "task": "comment-policy",
        "worktree": pathlib.Path(wt).name,
        "score": score,
        "details": {k: {"pass": bool(v[0]), "points": v[1], "observed": v[2]} for k, v in checks.items()},
        "commit": info,
    }


if __name__ == "__main__":
    task, wt, base = sys.argv[1], sys.argv[2], sys.argv[3]
    result = probe_t1(wt, base) if task == "t1" else probe_t2(wt, base)
    print(json.dumps(result, ensure_ascii=False, indent=2))
