"""Valida o título do commit conforme a seção 5 do POP-002."""

import re
import sys
from pathlib import Path


TIPOS = "feat|fix|docs|style|refactor|perf|test|build|ci|chore"
TITULO = re.compile(rf"({TIPOS})\([a-z0-9]+(?:-[a-z0-9]+)*\)!?: (\S.*)")


def valido(titulo):
    resultado = TITULO.fullmatch(titulo)
    if not resultado or titulo != titulo.rstrip() or titulo.endswith("."):
        return False
    descricao = resultado.group(2)
    return descricao == descricao.lower() and any(c.isalpha() for c in descricao)


if __name__ == "__main__":
    mensagem = Path(sys.argv[1]).read_text(encoding="utf-8-sig")
    if not valido(mensagem.partition("\n")[0]):
        sys.exit(
            "Commit bloqueado pelo POP-002. Use tipo(escopo): descricao\n"
            "Use minusculas, escopo com letras, numeros ou hifens e sem ponto final.\n"
            f"Tipos permitidos: {TIPOS.replace('|', ', ')}\n"
            "Exemplo: fix(login): corrige validacao de senha"
        )
