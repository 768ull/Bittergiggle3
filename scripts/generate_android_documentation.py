#!/usr/bin/env python3
"""Bootstrap the compressed complete PDF-documentation source.

The build workflow expands the full implementation in place before running it.
The expanded text is then captured in the PDF source appendix and source ZIP.
"""
from __future__ import annotations
import gzip
from pathlib import Path

path = Path(__file__).resolve()
source = gzip.decompress(path.with_suffix(path.suffix + ".gz").read_bytes()).decode("utf-8")
path.write_text(source, encoding="utf-8")
exec(compile(source, str(path), "exec"), globals(), globals())
