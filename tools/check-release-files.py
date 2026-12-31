#!/usr/bin/env python3
"""Checks finished release files for things that must not ship: build paths with a user name,
the builder's email address, private keys, access tokens and secret files.

    python3 -I tools/check-release-files.py dist/GlassLink-<version>.dmg dist/GlassLink-<version>.apk

Every file inside a DMG (mounted read-only) or an APK (read as a zip) is searched byte by byte.
Prints only the file and the kind of finding, never the value itself. Exits 1 if anything is found.
"""
import os
import re
import subprocess
import sys
import tempfile
import zipfile

PATTERNS = {
    "build path with a user name": re.compile(rb"/Users/[^/\x00\s]+/"),
    "private key": re.compile(rb"-----BEGIN [A-Z ]*PRIVATE KEY-----\s*[A-Za-z0-9+/=\r\n]{64,}"),
    "AWS access key": re.compile(rb"AKIA[0-9A-Z]{16}"),
    "GitHub token": re.compile(rb"\bgh[pousr]_[A-Za-z0-9]{36,}"),
    "Slack token": re.compile(rb"\bxox[abprs]-[A-Za-z0-9-]{10,}"),
    "Google API key": re.compile(rb"\bAIza[0-9A-Za-z_-]{35}"),
}
SECRET_FILE = re.compile(r"(\.jks|\.keystore|\.p12|\.pfx|\.env|keystore\.properties|update-signing\.key)$", re.I)


def builder_details():
    """The builder's home folder and git email, found at run time (never written in this file)."""
    found = {"the builder's home folder": os.path.expanduser("~").encode()}
    try:
        email = subprocess.run(["git", "config", "user.email"], capture_output=True, text=True).stdout.strip()
        if email:
            found["the builder's email address"] = email.encode()
    except OSError:
        pass
    return found


def scan(name, data, details, findings):
    for kind, pattern in PATTERNS.items():
        if pattern.search(data):
            findings.append((name, kind))
    for kind, value in details.items():
        if value and value in data:
            findings.append((name, kind))


def scan_tree(root, label, details, findings):
    for folder, _, files in os.walk(root):
        for f in files:
            path = os.path.join(folder, f)
            if os.path.islink(path):
                continue
            rel = label + "/" + os.path.relpath(path, root)
            if SECRET_FILE.search(f):
                findings.append((rel, "secret-looking file"))
            with open(path, "rb") as fh:
                scan(rel, fh.read(), details, findings)


def main(paths):
    details = builder_details()
    findings = []
    for path in paths:
        label = os.path.basename(path)
        if path.endswith(".dmg"):
            mount = tempfile.mkdtemp()
            subprocess.run(["hdiutil", "attach", "-nobrowse", "-readonly", "-mountpoint", mount, path],
                           check=True, capture_output=True)
            try:
                scan_tree(mount, label, details, findings)
            finally:
                subprocess.run(["hdiutil", "detach", mount], capture_output=True)
                os.rmdir(mount)
        elif path.endswith((".apk", ".zip")):
            with zipfile.ZipFile(path) as z:
                for info in z.infolist():
                    rel = label + "/" + info.filename
                    if SECRET_FILE.search(info.filename):
                        findings.append((rel, "secret-looking file"))
                    scan(rel, z.read(info), details, findings)
        else:
            with open(path, "rb") as fh:
                scan(label, fh.read(), details, findings)
    if findings:
        print("Release files are not clean:", file=sys.stderr)
        for name, kind in findings:
            print(f"  {name}: {kind}", file=sys.stderr)
        return 1
    print("Release files checked: no build paths, personal details, keys or tokens in " + ", ".join(map(os.path.basename, paths)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
