"""Confere o PR usando o evento do GitHub e o histórico completo do checkout."""

import json
import os
import re
import subprocess
from pathlib import Path

import validar_branch
import validar_commit


MODELO = Path(__file__).resolve().parents[1] / ".github/pull_request_template.md"
ISSUE = re.compile(r"(?i)\b(?:closes|refs)\s+#[1-9][0-9]*\b")
# Commits anteriores ao hook de mensagens (#127), identificados pelo SHA completo.
COMMITS_LEGADOS = frozenset({
    "420a9194875936c1cb476eee646bb31de58db024",  # PR #121
    "c892013f669bb4f149cf86116e937a5d099e5eca",  # PR #125
    "2a2d96db170f112f424edc8788507fb5c14583f3",  # PR #125
    "7aeeb3121c0b217ec127e23aa342b8fe261912af",  # PR #126
})


def secoes(texto):
    texto = re.sub(r"<!--.*?(?:-->|\Z)", "", texto or "", flags=re.S)
    partes = re.split(r"(?m)^##[ \t]+(.+)$", texto)
    return {nome.strip(): valor.strip() for nome, valor in zip(partes[1::2], partes[2::2])}


def preenchido(texto):
    return any(c.isalpha() for c in texto) and texto.casefold() not in {
        "n/a", "na", "todo", "teste", "asd", "pendente", "a definir", "xxx",
    }


def validar(pr, linhas, commits):
    campos = secoes(pr.get("body"))
    modelo = secoes(MODELO.read_text(encoding="utf-8"))
    origem, destino = pr["head"]["ref"], pr["base"]["ref"]
    erros = []
    erro = validar_commit.erro_titulo(pr["title"])
    if erro:
        erros.append(f"Título do PR — {erro}")
    if origem == "develop":
        if destino != "main":
            erros.append("A develop deve ser integrada à main.")
    else:
        if not validar_branch.valido(origem):
            erros.append("Branch inválida. Use tipo/descricao-curta, como feat/consulta-cardapio.")
        if destino != "develop":
            erros.append("Direcione a branch da tarefa para develop. Somente develop vai para main.")

    descricao = campos.get("Descrição", "")
    if not preenchido(descricao) or validar_commit.descricao_generica(descricao):
        erros.append("Descrição — explique o que mudou e por quê.")
    tipos = campos.get("Tipo de alteração", "")
    marcados = re.findall(r"(?m)^- \[[xX]\][ \t]+([a-z]+)\b", tipos)
    if not set(marcados).intersection(validar_branch.TIPOS):
        erros.append("Tipo de alteração — marque pelo menos uma opção do modelo com [x].")
    if not ISSUE.search(campos.get("Issue relacionada", "")):
        erros.append("Issue relacionada — informe Closes #123 ou Refs #123.")
    if not preenchido(campos.get("Como testar", "")):
        erros.append("Como testar — descreva os passos e o resultado esperado.")

    checklist = campos.get("Checklist", "").splitlines()
    for item in modelo["Checklist"].splitlines():
        texto = item.removeprefix("- [ ] ")
        marcado = re.compile(r"- \[[xX]\] " + re.escape(texto) + r"(?:\s.*)?")
        motivos = [linha[len(item):].strip(" \t:—-") for linha in checklist if linha.startswith(item)]
        if not any(map(marcado.fullmatch, checklist)) and not any(map(preenchido, motivos)):
            erros.append(f"Checklist — marque ou justifique na mesma linha: {texto}")

    if linhas > 400 and not preenchido(campos.get("Justificativa de tamanho", "")):
        erros.append(f"Justificativa de tamanho — explique por que manter as {linhas} linhas juntas.")
    for sha, mensagem in commits:
        erro = validar_commit.erro_validacao(mensagem)
        if not erro:
            continue
        if origem == "develop" and destino == "main" and sha in COMMITS_LEGADOS:
            print(f"::warning::Commit legado {sha} em develop → main — {erro}")
        else:
            erros.append(f"Commit {sha[:9]} — {erro}")
    return erros


def git(*args):
    return subprocess.check_output(["git", *args])


def analisar(pr):
    base, head = pr["base"]["sha"], pr["head"]["sha"]
    # O checkout do Actions pode apontar para um merge sintético. Use os SHAs do evento.
    diff = git("diff", "--numstat", f"{base}...{head}", "--")
    linhas = sum(int(n) for linha in diff.splitlines() for n in linha.split(b"\t")[:2] if n.isdigit())
    historico = git("log", "--no-merges", "--format=%H%x00%B", "-z", f"{base}..{head}", "--")
    partes = historico.decode("utf-8", errors="replace").split("\0")
    return validar(pr, linhas, zip(partes[::2], partes[1::2]))


if __name__ == "__main__":
    evento = json.loads(Path(os.environ["GITHUB_EVENT_PATH"]).read_text(encoding="utf-8"))
    erros = analisar(evento["pull_request"])
    for erro in erros:
        print(f"::error::{erro}")
    if erros:
        raise SystemExit(1)
    print("Validação do PR concluída sem erros bloqueantes.")
