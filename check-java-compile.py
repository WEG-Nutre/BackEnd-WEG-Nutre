import os
import subprocess
import sys

if os.name == "nt":
    wrapper = ["cmd.exe", "/d", "/c", r".\mvnw.cmd"]
else:
    wrapper = ["sh", "./mvnw"]

goals = ["spotless:check"] if "--spotless" in sys.argv else ["clean", "test-compile"]
result = subprocess.run([*wrapper, "-B", *goals], check=False)
raise SystemExit(result.returncode)
