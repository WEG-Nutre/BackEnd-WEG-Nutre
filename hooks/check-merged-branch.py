"""Bloqueia nomes de branches que já tiveram PR integrado neste backend."""

import json
import os
import subprocess
import sys
from http.client import HTTPSConnection, HTTPException
from urllib.parse import urlencode

OWNER = "WEG-Nutre"
REPO = "BackEnd-WEG-Nutre"


def credencial():
    result = subprocess.run(
        ["git", "credential", "fill"],
        input=f"protocol=https\nhost=github.com\npath={OWNER}/{REPO}\n\n",
        capture_output=True, text=True, timeout=10, check=True,
        env={**os.environ, "GIT_TERMINAL_PROMPT": "0", "GCM_INTERACTIVE": "never"},
    )
    for line in result.stdout.splitlines():
        if line.startswith("password=") and line != "password=":
            return line.partition("=")[2]
    raise ValueError("Credencial ausente")


def consultar(token, branch, page):
    query = urlencode({"head": f"{OWNER}:{branch}", "state": "closed",
                       "per_page": 100, "page": page})
    conn = HTTPSConnection("api.github.com", timeout=10)
    try:
        conn.request("GET", f"/repos/{OWNER}/{REPO}/pulls?{query}", headers={
            "Authorization": f"Bearer {token}",
            "User-Agent": "WEG-Nutre-branch-guard",
            "Accept": "application/vnd.github+json",
        })
        response = conn.getresponse()
        if response.status != 200:
            raise ValueError(f"GitHub HTTP {response.status}")
        return json.load(response)
    finally:
        conn.close()


def verificar(branch):
    try:
        token = credencial()
        page = 1
        while True:
            prs = consultar(token, branch, page)
            if not isinstance(prs, list):
                raise ValueError("Resposta inesperada")
            for pr in prs:
                if pr["head"]["ref"] == branch and pr["merged_at"]:
                    return (f"Commit bloqueado em {branch}: PR #{pr['number']} ja integrado.\n"
                            "Crie uma nova branch com outro nome. Suas alteracoes foram preservadas.")
            if len(prs) < 100:
                return None
            page += 1
    except (OSError, HTTPException, subprocess.SubprocessError, ValueError, KeyError, TypeError) as exc:
        motivo = str(exc) if str(exc).startswith("GitHub HTTP ") else type(exc).__name__
        return (f"Commit bloqueado: nao foi possivel verificar {branch} ({motivo}).\n"
                "Confira a conexao e a autenticacao HTTPS do Git Credential Manager para o GitHub. "
                "Tente novamente.")


if __name__ == "__main__":
    sys.exit(verificar(sys.argv[1]))
