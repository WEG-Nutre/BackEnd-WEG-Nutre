import os
import subprocess
import sys
from pathlib import Path


def windows_jdk_21():
    candidates = []
    if os.environ.get("JAVA_HOME"):
        candidates.append(Path(os.environ["JAVA_HOME"]))
    for directory in (
        Path.home() / ".jdks",
        Path(os.environ["ProgramFiles"]) / "Eclipse Adoptium",
        Path(os.environ["ProgramFiles"]) / "Java",
        Path(os.environ["LOCALAPPDATA"]) / "Programs" / "Eclipse Adoptium",
    ):
        candidates.extend(directory.glob("*21*"))
    for jdk in candidates:
        release = jdk / "release"
        if (jdk / "bin/javac.exe").is_file() and release.is_file():
            if 'JAVA_VERSION="21.' in release.read_text(encoding="utf-8"):
                return jdk
    return None

if os.name == "nt":
    jdk = windows_jdk_21()
    if sys.argv[1:] == ["--check-jdk"]:
        raise SystemExit(0 if jdk else 1)
    if jdk:
        os.environ["JAVA_HOME"] = str(jdk)
        os.environ["PATH"] = str(jdk / "bin") + os.pathsep + os.environ["PATH"]
    wrapper = ["cmd.exe", "/d", "/c", r".\mvnw.cmd"]
else:
    wrapper = ["sh", "./mvnw"]

result = subprocess.run([*wrapper, "-B", "clean", "test-compile"], check=False)
raise SystemExit(result.returncode)
