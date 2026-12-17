"""Valida mensagens de commit conforme o POP-002 e as convenções locais."""

import re
import sys
import unicodedata
from pathlib import Path


TIPOS = "feat|fix|docs|style|refactor|perf|test|build|ci|chore"
TITULO = re.compile(
    rf"({TIPOS})\((?P<escopo>[a-z0-9]+(?:-[a-z0-9]+)*)\)(?P<quebra>!)?: (?P<descricao>\S.*)"
)
# Limites locais propostos para tornar verificável a seção 5.4 do POP-002.
MAX_TITULO = 72
MIN_DESCRICAO = 10
ESCOPOS_GENERICOS = {"x", "xxx", "geral", "coisas", "misc", "tmp"}
GENERICA = re.compile(
    r"(?:(?:pequenos?|pequenas?) )?"
    r"(?:ajusta|ajustes?|atualiza|atualizac(?:ao|oes)|corrige|correc(?:ao|oes)|"
    r"alterac(?:ao|oes)|mudancas?|melhorias?|testes?|updates?|fix|wip)"
    r"(?: gerais| diversos| diversas| no codigo| de bugs| bugs| erros)?[.!?]*"
)
QUEBRA = re.compile(r"BREAKING CHANGE:[ \t]+\S.*")


def descricao_generica(descricao):
    sem_acentos = "".join(
        c for c in unicodedata.normalize("NFD", descricao.casefold()) if not unicodedata.combining(c)
    )
    return GENERICA.fullmatch(sem_acentos) is not None


def erro_titulo(titulo):
    resultado = TITULO.fullmatch(titulo)
    if not resultado:
        return f"Use tipo(escopo): descricao. Tipos: {TIPOS.replace('|', ', ')}."
    if len(titulo) > MAX_TITULO:
        return f"O titulo tem {len(titulo)} caracteres. Use no maximo {MAX_TITULO}."
    if resultado["escopo"] in ESCOPOS_GENERICOS:
        return "Escopo generico. Indique o modulo afetado."
    descricao = resultado["descricao"]
    if descricao != descricao.lower() or not any(c.isalpha() for c in descricao):
        return "Escreva a descricao com letras minusculas."
    if titulo.endswith("."):
        return "Remova o ponto final do titulo."
    if re.search(r"  |[^\S ]| $", descricao):
        return "Use apenas um espaco entre palavras e nenhum no final."
    if descricao_generica(descricao):
        return "Descricao generica. Explique o que mudou."
    if len(descricao) < MIN_DESCRICAO:
        return f"Use pelo menos {MIN_DESCRICAO} caracteres na descricao."
    return None


def erro_validacao(mensagem):
    linhas = mensagem.splitlines()
    titulo = linhas[0] if linhas else ""
    erro = erro_titulo(titulo)
    if erro:
        return erro

    marcadores = [linha for linha in linhas[1:] if linha.startswith("BREAKING CHANGE:")]
    quebra = titulo.partition(":")[0].endswith("!")
    if quebra and not marcadores:
        return "Explique a incompatibilidade em uma linha BREAKING CHANGE: descricao."
    if marcadores and not quebra:
        return "Inclua ! depois do escopo para sinalizar a incompatibilidade."
    if any(not QUEBRA.fullmatch(linha) for linha in marcadores):
        return "Descreva a incompatibilidade depois de BREAKING CHANGE:."
    return None


def valido(mensagem):
    return erro_validacao(mensagem) is None


if __name__ == "__main__":
    mensagem = Path(sys.argv[1]).read_text(encoding="utf-8-sig")
    erro = erro_validacao(mensagem)
    if erro:
        sys.exit(f"Commit bloqueado: {erro}\nExemplo: fix(login): corrige validacao de senha")
