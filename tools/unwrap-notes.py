#!/usr/bin/env python3
"""Joins hard-wrapped lines of release notes, so each paragraph and each bullet is one line.

CHANGELOG.md is wrapped at about 100 columns for reading in an editor. The apps' update prompts
and GitHub's release page show line breaks as they are, which cut sentences off mid-line,
especially on a phone. Reads the notes on stdin and writes them unwrapped to stdout.
"""
import re
import sys

out = []
for raw in sys.stdin.read().split("\n"):
    line = raw.rstrip()
    text = line.lstrip()
    starts_block = text.startswith(("- ", "* ", "+ ", "#")) or re.match(r"\d+[.)] ", text)
    if not text:
        out.append("")
    elif out and out[-1] and not starts_block and not out[-1].lstrip().startswith("#"):
        out[-1] += " " + text
    else:
        out.append(line)
print("\n".join(out).strip())
