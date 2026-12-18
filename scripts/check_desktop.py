"""Run named Swing checks against the packaged SignalShow JAR, one isolated JVM at a time."""

import argparse
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET


ROOT = Path(__file__).resolve().parents[1]
SCRIPTS = ROOT / "scripts"
# The two memory stress tests have separate fixture and heap requirements.
CHECKS = ("Project", "Image", "Wave", "Impulse", "Peak", "Cursor", "Overview", "Noise", "Handle",
          "Rotation", "Fourier", "Translate", "Circular", "Components", "Calculus", "Convolution", "Pointwise", "Sampling", "Export",
          "FrequencyImages", "Histogram", "Sinc", "Chirp", "Delay", "Compound", "Pending", "Profile", "Spectrum", "Product", "Rectangular", "DataTerm", "Resize")


def check_idle():
    """Do not take over, close, or share a running copy of the application."""
    jvms = subprocess.check_output(["jps", "-l"], text=True, timeout=10)
    busy = re.search(r"^\d+ (?:SignalShow|\w+DesktopCheck|(?:.*[/\\])?signalshow-[^/\\\r\n]+\.jar)$",
                     jvms, re.IGNORECASE | re.MULTILINE)
    if sys.platform == "darwin":
        app = subprocess.run(["pgrep", "-x", "SignalShow"], stdout=subprocess.DEVNULL, timeout=10)
        if app.returncode not in (0, 1):
            raise SystemExit("Could not check for a running SignalShow application.")
        busy = busy or app.returncode == 0
    if busy:
        raise SystemExit("SignalShow or a desktop check is already running. Left it open.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("checks", choices=CHECKS, nargs="+")
    names = parser.parse_args().checks
    version = ET.parse(ROOT / "pom.xml").getroot().findtext("{*}version")
    jar = ROOT / "target" / f"signalshow-{version}.jar"
    if not jar.is_file():
        raise SystemExit("Build the package first with mvn package.")
    check_idle()
    with tempfile.TemporaryDirectory(prefix="signalshow-tests-") as directory:
        scratch = Path(directory)
        sources = [SCRIPTS / f"{name}DesktopCheck.java" for name in CHECKS]
        subprocess.run(["javac", "-encoding", "UTF-8", "-cp", jar, "-d", scratch, *sources],
                       cwd=scratch, check=True, timeout=60)
        for name in names:
            check_idle()
            print(f"Running {name}DesktopCheck with {jar.name}", flush=True)
            with tempfile.TemporaryDirectory(prefix="swing-check-", dir=scratch) as home:
                subprocess.run(["java", "-Xmx1024m", f"-Duser.home={home}",
                                "-cp", os.pathsep.join((directory, str(jar))), f"{name}DesktopCheck"],
                               cwd=scratch, check=True, timeout=65)
            check_idle()
    print(f"Passed {len(names)} desktop checks. All test windows exited.")


if __name__ == "__main__":
    main()
