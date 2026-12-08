#!/usr/bin/env python3
"""Make the keyboard's English word list (app/assets/words_en.txt).

Source: AOSP LatinIME, dictionaries/en_wordlist.combined.gz (Apache License 2.0,
Copyright The Android Open Source Project), fetched from
https://android.googlesource.com/platform/packages/inputmethods/LatinIME/+/refs/heads/main/dictionaries/en_wordlist.combined.gz
(gzip sha256 07682388185c285d307e341d1733331af8699f735b4137e9f22571017fab69d2).

Keeps words with frequency >= MIN_FREQ, drops entries flagged offensive,
babytalk or nonword and any with digits, spaces or symbols other than an
apostrophe or hyphen. Output: one "word<TAB>frequency" per line, sorted by the
lower-cased word, so the keyboard can find a prefix by binary search.

    python3 tools/make_wordlist.py path/to/en_wordlist.combined.gz
"""
import gzip
import re
import sys
from pathlib import Path

MIN_FREQ = 60
DROP = {"offensive", "babytalk", "nonword"}
WORD = re.compile(r"^[A-Za-z][A-Za-z'\-]*$")


def main() -> int:
    source = Path(sys.argv[1])
    out = Path(__file__).resolve().parents[1] / "app/assets/words_en.txt"
    words = {}
    with gzip.open(source, "rt", encoding="utf-8") as f:
        for line in f:
            if not line.startswith(" word="):
                continue
            fields = dict(p.split("=", 1) for p in line.strip().split(",") if "=" in p)
            w, freq, flags = fields.get("word", ""), int(fields.get("f", "0")), fields.get("flags", "")
            if freq < MIN_FREQ or not WORD.match(w) or DROP & set(flags.split(":")):
                continue
            words[w] = max(freq, words.get(w, 0))
    rows = sorted(words.items(), key=lambda kv: (kv[0].lower(), kv[0]))
    out.write_text("".join(f"{w}\t{f}\n" for w, f in rows), encoding="utf-8")
    print(f"{len(rows)} words -> {out} ({out.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
