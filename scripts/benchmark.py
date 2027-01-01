"""Coleta DSxtrosePerf ao vivo ou converte logcat salvo para CSV."""
import argparse
import csv
import re
import subprocess
import sys
import time

FIELDS = "rom turbo skip light emuFPS publishedFPS p95BatchUs nativeKB underruns audioDroppedFrames".split()


def parse(line):
    if "DSxtrosePerf" not in line:
        return None
    data = dict(re.findall(r"(\w+)=([^\s]+)", line))
    if not all(data.get(k, "").isdigit() for k in ("rom", "emuFPS", "publishedFPS", "p95BatchUs")):
        return None
    return [data.get(k, "") for k in FIELDS]


def shell(*args):
    return subprocess.check_output(["adb", "shell", *args], text=True, timeout=10).strip()


def sensors():
    battery = shell("dumpsys", "battery")
    thermal = shell("dumpsys", "thermalservice")
    def value(pattern, data):
        match = re.search(pattern, data)
        return match[1] if match else ""
    return [value(r"temperature:\s*(-?\d+)", battery), value(r"level:\s*(\d+)", battery),
            value(r"Thermal Status:\s*(\d+)", thermal)]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("build", help="Identificador da build")
    parser.add_argument("--log", help="Log previamente coletado")
    args = parser.parse_args()
    out = csv.writer(sys.stdout)
    out.writerow(["build", "log_time", *FIELDS, "battery_deciC", "battery_level", "thermal_status"])
    if args.log:
        with open(args.log, encoding="utf8", errors="replace") as lines:
            for line in lines:
                if row := parse(line):
                    out.writerow([args.build, line.split()[0], *row, "", "", ""])
        return
    prop = "log.tag.DSxtrosePerf"
    old = shell("getprop", prop)
    shell("setprop", prop, "DEBUG")
    try:
        print("Abra a ROM agora. Ctrl+C encerra a coleta.", file=sys.stderr)
        next_read = 0
        with subprocess.Popen(["adb", "logcat", "-v", "epoch", "-T", "1", "-s", "DSxtrosePerf:D"],
                              stdout=subprocess.PIPE, text=True, errors="replace") as proc:
            try:
                start = float(shell("date", "+%s"))
                for line in proc.stdout:
                    row = parse(line)
                    if not row or float(line.split()[0]) < start:
                        continue
                    readings = ["", "", ""]
                    if time.monotonic() >= next_read:
                        next_read = time.monotonic() + 30
                        try:
                            readings = sensors()
                        except subprocess.SubprocessError as error:
                            print(error, file=sys.stderr)
                    out.writerow([args.build, line.split()[0], *row, *readings])
                    sys.stdout.flush()
            finally:
                proc.terminate()
    finally:
        shell("setprop", prop, old or "''")


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        pass
