import unittest

from validar_commit import erro_validacao, valido


class ValidarCommitTest(unittest.TestCase):
    def test_tipos_e_corpo_livre(self):
        for tipo in "feat fix docs style refactor perf test build ci chore".split():
            with self.subTest(tipo=tipo):
                self.assertTrue(valido(f"{tipo}(api-v2): corrige validação de senha\n\nDetalhes.\n"))

    def test_formato_original(self):
        for titulo in (
            "", "feat: adiciona cadastro", "bug(auth): valida token",
            "fix(Auth): valida token", "fix(auth): Valida token",
            "fix(auth): valida token.", "fix(auth): 1234567890",
        ):
            with self.subTest(titulo=titulo):
                self.assertFalse(valido(titulo))

    def test_limites_inclusivos(self):
        prefixo = "fix(auth): "
        for tamanho, esperado in ((9, False), (10, True), (61, True), (62, False)):
            with self.subTest(tamanho=tamanho):
                self.assertEqual(valido(prefixo + "a" * tamanho), esperado)

    def test_mensagens_genericas(self):
        for frase in ("ajustes", "atualizações", "atualizacoes", "correcoes gerais",
                      "pequenas mudanças", "melhorias diversas", "corrige bugs"):
            with self.subTest(frase=frase):
                self.assertIn("generica", erro_validacao("fix(auth): " + frase))
        self.assertTrue(valido("fix(auth): corrige bugs na renovacao do token"))

    def test_escopo_generico(self):
        self.assertFalse(valido("feat(x): adiciona cadastro de usuarios"))

    def test_espacos(self):
        for frase in ("valida  token", "valida\ttoken", "valida token ", " valida token"):
            with self.subTest(frase=frase):
                self.assertFalse(valido("fix(auth): " + frase))

    def test_incompatibilidade(self):
        titulo = "feat(api)!: altera contrato de login"
        rodape = "\n\nBREAKING CHANGE: login exige email"
        self.assertTrue(valido(titulo + rodape))
        self.assertFalse(valido(titulo))
        self.assertFalse(valido(titulo + "\n\nBREAKING CHANGE:  "))
        self.assertFalse(valido(titulo.replace("!", "") + rodape))
        self.assertFalse(valido(titulo + "\n\n# BREAKING CHANGE: exemplo"))


if __name__ == "__main__":
    unittest.main()
