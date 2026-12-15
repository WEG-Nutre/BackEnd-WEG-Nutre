import os
import subprocess
import sys

if os.name == "nt":
    wrapper = ["cmd.exe", "/d", "/c", r".\mvnw.cmd"]
else:
    wrapper = ["sh", "./mvnw"]

if "--spotless" in sys.argv:
    goals = ["spotless:check"]
elif "--checkstyle" in sys.argv:
    goals = ["checkstyle:check"]
elif "--pmd" in sys.argv:
    goals = ["pmd:check"]
else:
    goals = ["clean", "test-compile"]

result = subprocess.run([*wrapper, "-B", *goals], check=False)
raise SystemExit(result.returncode)
