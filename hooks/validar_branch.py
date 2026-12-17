"""Valida o nome da branch da tarefa conforme o POP-002, seção 4."""

import re
import sys

TIPOS = ("feat", "fix", "refactor", "docs", "test", "chore", "hotfix")
DESCRICAO = re.compile(r"[a-z0-9]+(?:-[a-z0-9]+)*")


def valido(branch):
    tipo, _, descricao = branch.partition("/")
    return tipo in TIPOS and DESCRICAO.fullmatch(descricao) is not None


if __name__ == "__main__":
    criacao = sys.argv[2:] == ["--criacao"]
    if len(sys.argv) != 2 and not criacao:
        sys.exit("Uso: python validar_branch.py <branch>")
    if not valido(sys.argv[1]):
        erro = "Criacao de branch bloqueada" if criacao else "Commit bloqueado"
        sys.exit(
            f"{erro}: nome de branch invalido ({sys.argv[1]}).\n"
            "POP-002: use tipo/descricao-curta, com minusculas sem acentos, numeros e hifens.\n"
            f"Tipos permitidos: {', '.join(TIPOS)}.\n"
            "Exemplo: feat/consulta-cardapio"
        )
