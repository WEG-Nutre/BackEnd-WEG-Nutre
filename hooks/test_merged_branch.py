"""Execute com python -B hooks/test_merged_branch.py."""

import runpy
import unittest
from pathlib import Path
from unittest.mock import Mock, patch

verificar = runpy.run_path(str(Path(__file__).with_name("check-merged-branch.py")))["verificar"]
BRANCH = "feat/cardapio"
CLOSED = {"head": {"ref": BRANCH}, "merged_at": None, "number": 1}
MERGED = {**CLOSED, "merged_at": "2026-12-15T12:00:00Z", "number": 2}


class BranchTest(unittest.TestCase):
    def validar(self, *paginas):
        consulta = Mock(side_effect=paginas)
        with patch.dict(verificar.__globals__, credencial=lambda: "teste", consultar=consulta):
            return verificar(BRANCH)

    def test_sem_pr_fechado(self):
        self.assertIsNone(self.validar([]))

    def test_fechado_sem_merge(self):
        self.assertIsNone(self.validar([CLOSED]))

    def test_outra_branch(self):
        self.assertIsNone(self.validar([{**MERGED, "head": {"ref": "feat/outra"}}]))

    def test_merge_anterior(self):
        self.assertIn("#2", self.validar([CLOSED] * 100, [MERGED]))

    def test_falha_de_conexao(self):
        self.assertIn("Commit bloqueado", self.validar(TimeoutError()))


if __name__ == "__main__":
    unittest.main()
