import unittest

from validar_branch import valido


class NomeBranchTest(unittest.TestCase):
    def test_tipos_do_pop(self):
        for tipo in ("feat", "fix", "refactor", "docs", "test", "chore", "hotfix"):
            with self.subTest(tipo=tipo):
                self.assertTrue(valido(f"{tipo}/consulta-cardapio-2"))
                self.assertTrue(valido(f"{tipo}/login"))

    def test_nomes_invalidos(self):
        for nome in (
            "", "login", "feat/", "/login", "feature/login", "ci/testes",
            "Feat/login", "feat/Login", "fix/usuário", "docs/novo_arquivo",
            "test/api/login", "feat/-login", "feat/login-", "feat/a--b",
            "feat/novo login", "fix/login.v2", "main", "develop",
        ):
            with self.subTest(nome=nome):
                self.assertFalse(valido(nome))


if __name__ == "__main__":
    unittest.main()
