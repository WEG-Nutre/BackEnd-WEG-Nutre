"""Exercita o hook com o Git real em um clone temporário sem novos commits."""

import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

HOOKS = Path(__file__).resolve().parent


class CriacaoBranchTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        pasta = tempfile.TemporaryDirectory()
        cls.addClassCleanup(pasta.cleanup)
        cls.repo = Path(pasta.name)
        cls.hooks = cls.repo / "hooks-teste"
        cls.hooks.mkdir()
        # Não herdar o índice ou o repositório do processo que executa os testes.
        cls.env = {k: v for k, v in os.environ.items() if not k.startswith("GIT_")}
        cls.git("init", "-q", "-b", "main")
        cls.git("config", "core.hooksPath", str(cls.hooks))
        cls.git("fetch", "-q", "--no-tags", str(HOOKS.parent), "HEAD")
        cls.git("reset", "--soft", "FETCH_HEAD")
        cls.git("branch", "legada")
        for nome in ("reference-transaction", "validar_branch.py"):
            shutil.copy(HOOKS / nome, cls.hooks)
        (cls.hooks / "reference-transaction").chmod(0o755)
        (cls.hooks / "weg-python.txt").write_text(sys.executable + "\n", encoding="utf-8", newline="\n")

    @classmethod
    def git(cls, *args, check=True):
        return subprocess.run(
            ["git", *args], cwd=cls.repo, env=cls.env, capture_output=True, check=check
        )

    def test_rejeita_criacao(self):
        for comando in (("branch",), ("switch", "-c"), ("checkout", "-b")):
            with self.subTest(comando=comando):
                resultado = self.git(*comando, "feature/Teste_Errado", check=False)
                self.assertNotEqual(resultado.returncode, 0)
                self.assertIn(b"POP-002", resultado.stderr)
                self.assertFalse(self.git("branch", "--list", "feature/Teste_Errado").stdout)

    def test_permite_criacao(self):
        self.git("branch", "feat/consulta-cardapio")
        self.git("branch", "develop")

    def test_ignora_tags_e_referencias_remotas(self):
        self.git("tag", "v1.0")
        self.git("update-ref", "refs/remotes/origin/Outra_Branch", "HEAD")

    def test_permite_atualizar_e_excluir_branch_preexistente(self):
        self.git("update-ref", "refs/heads/legada", "HEAD^")
        self.git("branch", "-d", "legada")


if __name__ == "__main__":
    unittest.main()
