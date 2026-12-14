import os
import subprocess

if os.name == "nt":
    wrapper = ["cmd.exe", "/d", "/c", r".\mvnw.cmd"]
else:
    wrapper = ["sh", "./mvnw"]

result = subprocess.run([*wrapper, "-B", "clean", "test-compile"], check=False)
raise SystemExit(result.returncode)
