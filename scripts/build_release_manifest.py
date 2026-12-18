#!/usr/bin/env python3
"""
Builds `update-manifest.json`, optional `AETHERD1` delta patches against up to the
last 3 compatible GitHub Releases (same signing certificate SHA-256), and a
formatted `release-notes.md` summary for GitHub Releases.
"""

from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import os
import subprocess
import sys
import tempfile
from typing import Any

MAX_BASE_RELEASES = 3
MAX_PATCH_RATIO = 0.85


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while True:
            chunk = f.read(1024 * 1024)
            if not chunk:
                break
            h.update(chunk)
    return h.hexdigest()


def normalize_fp(fp: str) -> str:
    return fp.replace(":", "").replace(" ", "").upper()


def format_bytes(num: int) -> str:
    if num >= 1_048_576:
        return f"{num / 1_048_576:.1f} MB"
    if num >= 1_024:
        return f"{num / 1_024:.0f} KB"
    return f"{num} B"


def run_gh(args: list[str], check: bool = False) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["gh", *args],
        text=True,
        capture_output=True,
        check=check,
    )


def fetch_previous_releases(repo: str) -> list[dict[str, Any]]:
    res = run_gh(["api", f"repos/{repo}/releases?per_page=15"])
    if res.returncode != 0:
        print(f"Note: could not list previous releases for {repo}: {res.stderr.strip()}")
        return []
    try:
        data = json.loads(res.stdout)
        return data if isinstance(data, list) else []
    except json.JSONDecodeError:
        return []


def download_release_asset(repo: str, tag: str, pattern: str, dest_dir: str) -> str | None:
    os.makedirs(dest_dir, exist_ok=True)
    res = run_gh(
        [
            "release",
            "download",
            tag,
            "--repo",
            repo,
            "--pattern",
            pattern,
            "--dir",
            dest_dir,
            "--clobber",
        ]
    )
    if res.returncode != 0:
        print(f"Warning: could not download {pattern} from {tag}: {res.stderr.strip()}")
        return None
    candidate = os.path.join(dest_dir, pattern)
    return candidate if os.path.isfile(candidate) else None


def find_max_version_code(repo: str) -> int:
    releases = fetch_previous_releases(repo)
    max_vc = 0
    with tempfile.TemporaryDirectory(prefix="aether_vc_") as tmp:
        for rel in releases:
            if rel.get("draft"):
                continue
            tag = rel.get("tag_name")
            assets = {a.get("name") for a in rel.get("assets") or [] if isinstance(a, dict)}
            if not tag or "update-manifest.json" not in assets:
                continue
            sub = os.path.join(tmp, tag.replace("/", "_"))
            mf_path = download_release_asset(repo, tag, "update-manifest.json", sub)
            if not mf_path:
                continue
            try:
                with open(mf_path, "r", encoding="utf-8") as f:
                    mf = json.load(f)
                vc = int(mf.get("versionCode", 0))
                if vc > max_vc:
                    max_vc = vc
            except Exception as exc:
                print(f"Warning: ignoring unreadable manifest on {tag}: {exc}")
    return max_vc


def build_manifest(args: argparse.Namespace) -> int:
    out_dir = os.path.abspath(args.out_dir)
    os.makedirs(out_dir, exist_ok=True)

    new_apk_path = os.path.abspath(args.new_apk)
    if not os.path.isfile(new_apk_path):
        print(f"Error: APK not found: {new_apk_path}", file=sys.stderr)
        return 1

    new_apk_name = os.path.basename(new_apk_path)
    new_apk_size = os.path.getsize(new_apk_path)
    new_apk_sha = sha256_file(new_apk_path)
    cert_fp = args.cert_sha256.strip().upper()
    norm_cert_fp = normalize_fp(cert_fp)
    base_download = f"https://github.com/{args.repo}/releases/download/{args.tag}"

    script_dir = os.path.dirname(os.path.abspath(__file__))
    patch_script = os.path.join(script_dir, "make_delta_patch.py")

    patches: list[dict[str, Any]] = []
    seen_shas: set[str] = {new_apk_sha}

    if not args.skip_patches:
        releases = fetch_previous_releases(args.repo)
        with tempfile.TemporaryDirectory(prefix="aether_delta_") as tmp:
            for rel in releases:
                if len(patches) >= MAX_BASE_RELEASES:
                    break
                if rel.get("draft"):
                    continue
                old_tag = rel.get("tag_name", "")
                if not old_tag or old_tag == args.tag:
                    continue
                assets = {a.get("name") for a in rel.get("assets") or [] if isinstance(a, dict)}
                if "update-manifest.json" not in assets:
                    continue

                sub = os.path.join(tmp, old_tag.replace("/", "_"))
                mf_path = download_release_asset(args.repo, old_tag, "update-manifest.json", sub)
                if not mf_path:
                    continue

                try:
                    with open(mf_path, "r", encoding="utf-8") as f:
                        old_mf = json.load(f)
                except Exception as exc:
                    print(f"Warning: invalid manifest on {old_tag}: {exc}")
                    continue

                old_vc = int(old_mf.get("versionCode", 0))
                old_vn = str(old_mf.get("versionName", old_tag.lstrip("v")))
                old_fp = normalize_fp(str(old_mf.get("signingCertSha256", "")))
                old_apk_info = old_mf.get("apk") or {}
                old_apk_name = str(old_apk_info.get("fileName", ""))
                old_apk_sha = str(old_apk_info.get("sha256", "")).lower()

                if old_vc <= 0 or old_vc >= args.version_code:
                    continue
                if norm_cert_fp and old_fp and old_fp != norm_cert_fp:
                    print(f"Skipping {old_tag}: different signing certificate.")
                    continue
                if not old_apk_name or not old_apk_sha or old_apk_sha in seen_shas:
                    continue

                old_apk_path = download_release_asset(args.repo, old_tag, old_apk_name, sub)
                if not old_apk_path:
                    continue

                actual_old_sha = sha256_file(old_apk_path)
                if actual_old_sha != old_apk_sha:
                    print(f"Warning: SHA mismatch for {old_tag}/{old_apk_name}; skipping.")
                    continue

                patch_name = f"aether-studio-delta-v{old_vc}-to-v{args.version_code}.adpatch"
                patch_path = os.path.join(out_dir, patch_name)
                print(f"Generating delta patch: {old_tag} (Build {old_vc}) -> {args.tag} (Build {args.version_code})")
                proc = subprocess.run(
                    [sys.executable, patch_script, old_apk_path, new_apk_path, patch_path],
                    text=True,
                )
                if proc.returncode != 0 or not os.path.isfile(patch_path):
                    print(f"Warning: delta generation failed for {old_tag}; skipping.")
                    if os.path.exists(patch_path):
                        os.remove(patch_path)
                    continue

                patch_size = os.path.getsize(patch_path)
                if patch_size <= 0 or patch_size >= int(new_apk_size * MAX_PATCH_RATIO):
                    print(
                        f"Skipping patch {patch_name}: {format_bytes(patch_size)} is >= "
                        f"{int(MAX_PATCH_RATIO * 100)}% of {format_bytes(new_apk_size)}."
                    )
                    os.remove(patch_path)
                    continue

                patch_sha = sha256_file(patch_path)
                seen_shas.add(old_apk_sha)
                patches.append(
                    {
                        "fromVersionCode": old_vc,
                        "fromVersionName": old_vn,
                        "fromSha256": old_apk_sha,
                        "fileName": patch_name,
                        "sizeBytes": patch_size,
                        "sha256": patch_sha,
                        "downloadUrl": f"{base_download}/{patch_name}",
                    }
                )

    published_at = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    user_notes = (args.release_notes or "").strip()
    if not user_notes:
        user_notes = f"الإصدار {args.version_name} (البناء {args.version_code}) — موقّع بالشهادة الدائمة ويدعم التحديث المباشر فوق النسخة السابقة."

    manifest = {
        "schemaVersion": 1,
        "versionCode": args.version_code,
        "versionName": args.version_name,
        "tag": args.tag,
        "releaseNotes": user_notes,
        "publishedAt": published_at,
        "signingCertSha256": cert_fp,
        "apk": {
            "fileName": new_apk_name,
            "sizeBytes": new_apk_size,
            "sha256": new_apk_sha,
            "downloadUrl": f"{base_download}/{new_apk_name}",
        },
        "patches": patches,
    }

    manifest_path = os.path.join(out_dir, "update-manifest.json")
    with open(manifest_path, "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
        f.write("\n")

    lines = [
        f"## أثير ستوديو — الإصدار `{args.version_name}` (Build `{args.version_code}`)",
        "",
        user_notes,
        "",
        "### بيانات الحزمة والتوقيع",
        f"- **الملف الكامل:** `{new_apk_name}` ({format_bytes(new_apk_size)})",
        f"- **SHA-256 (APK):** `{new_apk_sha}`",
    ]
    if cert_fp:
        lines.append(f"- **بصمة شهادة التوقيع (SHA-256):** `{cert_fp}`")

    if patches:
        lines.extend(
            [
                "",
                "### التحديثات الجزئية (Delta Patches)",
                "يختار قسم **التحديثات** داخل التطبيق الملف المناسب تلقائياً:",
                "",
                "| من الإصدار | حجم التحديث الجزئي | التوفير | الملف |",
                "|---|---:|---:|---|",
            ]
        )
        for p in patches:
            saved = int(((new_apk_size - p["sizeBytes"]) * 100.0) / new_apk_size) if new_apk_size else 0
            lines.append(
                f"| `v{p['fromVersionName']}` (Build {p['fromVersionCode']}) "
                f"| {format_bytes(p['sizeBytes'])} | {saved}% | `{p['fileName']}` |"
            )
    else:
        lines.extend(
            [
                "",
                "_هذا هو أول إصدار بهذا المفتاح (أو لا تتوفر إصدارات سابقة مطابقة للتوقيع)، لذا ستبدأ التحديثات الجزئية الصغيرة من الإصدار التالي مباشرة._",
            ]
        )

    notes_path = os.path.join(out_dir, "release-notes.md")
    with open(notes_path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")

    print(f"Wrote {manifest_path} ({len(patches)} delta patch(es)) and {notes_path}.")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--print-max-version-code", metavar="REPO")
    parser.add_argument("--new-apk")
    parser.add_argument("--version-code", type=int)
    parser.add_argument("--version-name")
    parser.add_argument("--tag")
    parser.add_argument("--repo")
    parser.add_argument("--cert-sha256", default="")
    parser.add_argument("--release-notes", default="")
    parser.add_argument("--out-dir", default="dist")
    parser.add_argument("--skip-patches", action="store_true")
    args = parser.parse_args()

    if args.print_max_version_code:
        print(find_max_version_code(args.print_max_version_code))
        return 0

    required = ("new_apk", "version_code", "version_name", "tag", "repo")
    missing = [k for k in required if getattr(args, k) in (None, "")]
    if missing:
        parser.error(f"Missing required arguments: {', '.join(missing)}")

    return build_manifest(args)


if __name__ == "__main__":
    raise SystemExit(main())
