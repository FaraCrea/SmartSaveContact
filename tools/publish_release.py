"""Publish SmartSave Contacts release APKs to GitHub Releases (FaraCrea/SmartSaveContact_Release, public).

The app checks this repo's latest release on its own (see update/UpdateChecker.kt),
so publishing a release with a higher version is all it takes to roll out an update.

Usage (from D:\\Claude\\Autosave Contact):
    python tools/publish_release.py            # version read from app/build.gradle.kts
    python tools/publish_release.py --notes "Catatan rilis"

Token: env GITHUB_TOKEN, or the first line of tools/.github_token (keep that file
private; never copy the token into the app or into the source repository).

Run `gradlew assembleFullRelease assembleAccessibilityOnlyRelease assembleCommercialRelease`
first. The release is only created after every APK has been found and hashed.
"""
import argparse
import hashlib
import json
import os
import re
import sys
import urllib.request
import urllib.error
from pathlib import Path

REPO = "FaraCrea/SmartSaveContact_Release"
ROOT = Path(__file__).resolve().parent.parent / "SmartSaveContacts"
FLAVORS = {"full": "full", "accessibilityOnly": "accessibilityOnly", "commercial": "commercial"}


def token() -> str:
    t = os.environ.get("GITHUB_TOKEN")
    if t:
        return t.strip()
    f = Path(__file__).with_name(".github_token")
    if f.exists():
        return f.read_text(encoding="utf-8").splitlines()[0].strip()
    sys.exit("No token: set GITHUB_TOKEN or create tools/.github_token")


def api(method: str, url: str, tok: str, body=None, raw: bytes | None = None, ctype="application/json"):
    data = raw if raw is not None else (json.dumps(body).encode() if body is not None else None)
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Authorization", f"Bearer {tok}")
    req.add_header("Accept", "application/vnd.github+json")
    if data is not None:
        req.add_header("Content-Type", ctype)
    try:
        with urllib.request.urlopen(req) as r:
            return json.loads(r.read() or b"{}")
    except urllib.error.HTTPError as e:
        sys.exit(f"GitHub {method} {url} -> HTTP {e.code}: {e.read().decode()[:300]}")


def version_name() -> str:
    m = re.search(r'versionName\s*=\s*"([^"]+)"', (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8"))
    if not m:
        sys.exit("versionName not found in app/build.gradle.kts")
    return m.group(1)


def find_apk(flavor: str) -> Path:
    d = ROOT / "app/build/outputs/apk" / flavor / "release"
    apks = sorted(d.glob("*.apk"), key=lambda p: p.stat().st_mtime, reverse=True)
    if not apks:
        sys.exit(f"No release APK for {flavor} in {d} - build it first")
    return apks[0]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--notes", default="")
    args = ap.parse_args()

    ver = version_name()
    tag = f"v{ver}"
    tok = token()

    staged = []
    for flavor in FLAVORS:
        apk = find_apk(flavor)
        data = apk.read_bytes()
        name = f"SmartSave-{flavor}-{tag}.apk"
        staged.append((name, data))
        staged.append((name + ".sha256", f"{hashlib.sha256(data).hexdigest()}  {name}\n".encode()))
        print(f"{name}  {len(data) / 1e6:.1f} MB")

    existing = urllib.request.Request(f"https://api.github.com/repos/{REPO}/releases/tags/{tag}")
    existing.add_header("Authorization", f"Bearer {tok}")
    try:
        urllib.request.urlopen(existing)
        sys.exit(f"Release {tag} already exists - bump versionName/versionCode first")
    except urllib.error.HTTPError as e:
        if e.code != 404:
            sys.exit(f"Cannot check existing release: HTTP {e.code}")

    # GitHub refuses releases on a repository with no commit at all, so seed it with a README
    # (never the source: gradle.properties holds the release keystore password).
    if not api("GET", f"https://api.github.com/repos/{REPO}", tok).get("size"):
        import base64
        try:
            api("PUT", f"https://api.github.com/repos/{REPO}/contents/README.md", tok, {
                "message": "Initial commit",
                "content": base64.b64encode(
                    b"# SmartSave Contacts\n\nRelease binaries only. Updates are delivered through the Releases page.\n"
                ).decode(),
                "branch": "main",
            })
        except SystemExit as e:
            print("seed commit skipped:", e)

    rel = api("POST", f"https://api.github.com/repos/{REPO}/releases", tok, {
        "tag_name": tag, "name": f"SmartSave Contacts {ver}",
        "body": args.notes or f"SmartSave Contacts {ver}", "draft": False, "prerelease": False,
        "target_commitish": "main",
    })
    upload = rel["upload_url"].split("{")[0]
    for name, data in staged:
        ctype = "application/vnd.android.package-archive" if name.endswith(".apk") else "text/plain"
        api("POST", f"{upload}?name={name}", tok, raw=data, ctype=ctype)
        print("uploaded", name)
    print("Published:", rel["html_url"])


if __name__ == "__main__":
    main()
