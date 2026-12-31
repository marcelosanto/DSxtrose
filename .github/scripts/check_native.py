"""Confere o core ARM64 e os nomes JNI exportados em cada APK ou AAB."""
from pathlib import Path
import re
import struct
import subprocess
import sys
import tempfile
import zipfile

source = Path("app/src/main/java/com/capixabaapps/dsxtrose/core/NativeDsperate.kt")
prefix = "Java_com_capixabaapps_dsxtrose_core_NativeDsperate_"
methods = set(re.findall(r"\bexternal\s+fun\s+(\w+)", source.read_text(encoding="utf-8")))
if not methods or len(sys.argv) < 2:
    sys.exit("Faltam declarações JNI ou pacotes para verificar.")

for name in sys.argv[1:]:
    entry = "lib/arm64-v8a/libdsxtrose.so"
    if name.endswith(".aab"):
        entry = "base/" + entry
    with zipfile.ZipFile(name) as archive, tempfile.TemporaryDirectory() as folder:
        if entry not in archive.namelist():
            sys.exit(f"{name} sem {entry}")
        data = archive.read(entry)
        if data[:6] != b"\x7fELF\x02\x01" or int.from_bytes(data[18:20], "little") != 183:
            sys.exit(f"{name} contém um core incompatível com AArch64")
        # ELF64 little-endian. PT_LOAD precisa aceitar páginas Android de 16 KiB.
        phoff = struct.unpack_from("<Q", data, 32)[0]
        stride, count = struct.unpack_from("<HH", data, 54)
        loads = 0
        for index in range(count):
            kind, _, offset, address, _, _, _, align = struct.unpack_from(
                "<IIQQQQQQ", data, phoff + index * stride
            )
            if kind == 1:
                loads += 1
                if align < 16384 or (address - offset) % 16384:
                    sys.exit(f"{name}: segmento LOAD {index} incompatível com 16 KiB")
        if not loads:
            sys.exit(f"{name}: ELF sem segmentos LOAD")
        lib = Path(folder) / "libdsxtrose.so"
        lib.write_bytes(data)
        symbols = subprocess.check_output(["nm", "-D", "--defined-only", lib], text=True)
        exported = {line.split()[-1] for line in symbols.splitlines() if line.strip()}
        missing = sorted(method for method in methods if prefix + method not in exported)
        if missing:
            sys.exit(f"{name} sem métodos JNI: {missing}")
        print(f"{name} OK — ARM64, {loads} LOAD de 16 KiB, {len(methods)} métodos JNI")
