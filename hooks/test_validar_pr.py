import unittest
from unittest.mock import patch

import validar_pr


MODELO = validar_pr.MODELO.read_text(encoding="utf-8")
CORPO = (MODELO.replace("## Descrição", "## Descrição\nCorrige o cálculo do custo por porção.")
         .replace("Closes #\n", "Refs #123\n")
         .replace("\n1.\n", "\n1. Execute os testes de custo.\n")
         .replace("- [ ] fix", "- [x] fix")
         .replace("- [ ] A branch", "- [x] A branch")
         .replace("- [ ] Revisei", "- [x] Revisei")
         .replace("- [ ] Criei", "- [x] Criei")
         .replace("- [ ] Todas", "- [x] Todas")
         .replace("- [ ] O PR", "- [x] O PR"))
PR = {
    "title": "fix(prato): corrige cálculo do custo",
    "body": CORPO,
    "head": {"ref": "fix/custo-prato", "sha": "b" * 40},
    "base": {"ref": "develop", "sha": "a" * 40},
}
INTEGRACAO = {**PR, "head": {"ref": "develop"}, "base": {"ref": "main"}}
LEGADOS = [
    ("420a9194875936c1cb476eee646bb31de58db024", "chore: configura pre commit e bloqueia commits na develop e main"),
    ("c892013f669bb4f149cf86116e937a5d099e5eca", "ci(github-actions): adiciona execução de testes automatizados e PMD"),
    ("2a2d96db170f112f424edc8788507fb5c14583f3", "fix(ci): cria VM para executar o Postgre no actions"),
    ("7aeeb3121c0b217ec127e23aa342b8fe261912af", "ci(pre-commit): adiciona análise estática com PMD antes dos commits"),
]


class ValidarPrTest(unittest.TestCase):
    def conferir(self, corpo=CORPO, linhas=400, **campos):
        return validar_pr.validar({**PR, "body": corpo, **campos}, linhas, [])

    def test_preenchido_sem_evidencias(self):
        self.assertEqual(self.conferir(), [])
        self.assertEqual(self.conferir(CORPO.replace("Refs #123", "Closes #1")), [])

    def test_modelo_vazio_nao_conta_comentarios_nem_numeracao(self):
        for corpo in (None, MODELO, MODELO.replace("\n", "\r\n")):
            erros = self.conferir(corpo)
            for campo in ("Descrição", "Tipo de alteração", "Issue", "Como testar", "Checklist"):
                self.assertTrue(any(e.startswith(campo) for e in erros))

    def test_tamanho(self):
        self.assertEqual(len(self.conferir(linhas=401)), 1)
        corpo = CORPO.replace("## Justificativa de tamanho",
                              "## Justificativa de tamanho\nA migração precisa ser atômica.")
        self.assertEqual(self.conferir(corpo, 401), [])

    def test_checklist(self):
        aberto = CORPO.replace("[x] Criei", "[ ] Criei")
        self.assertEqual(len(self.conferir(aberto)), 1)
        self.assertEqual(self.conferir(aberto.replace("testes.", "testes. — Apenas documentação.")), [])
        self.assertTrue(self.conferir(CORPO.replace("Revisei", "Removi")))

    def test_generica_e_issue_invalida(self):
        corpo = CORPO.replace("Corrige o cálculo do custo por porção.", "Atualizações")
        self.assertEqual(len(self.conferir(corpo.replace("Refs #123", "Refs #0"))), 2)

    def test_titulo_e_branches(self):
        self.assertTrue(self.conferir(title="asd"))
        self.assertFalse(self.conferir(title="feat(api)!: atualiza contrato de login"))
        self.assertTrue(self.conferir(head={"ref": "feature/Login"}))
        self.assertTrue(self.conferir(base={"ref": "main"}))
        self.assertFalse(self.conferir(head={"ref": "develop"}, base={"ref": "main"}))

    @patch("builtins.print")
    def test_integracao_emite_um_aviso_por_commit_legado(self, saida):
        self.assertEqual(validar_pr.COMMITS_LEGADOS, {sha for sha, _ in LEGADOS})
        self.assertEqual(validar_pr.validar(INTEGRACAO, 100, LEGADOS), [])
        self.assertEqual(saida.call_count, 4)
        for (sha, _), chamada in zip(LEGADOS, saida.call_args_list):
            self.assertTrue(chamada.args[0].startswith("::warning::"))
            self.assertIn(sha, chamada.args[0])

    @patch("builtins.print")
    def test_legados_continuam_bloqueados_fora_de_develop_para_main(self, saida):
        for pr in (PR, {**PR, "base": {"ref": "main"}}, {**PR, "head": {"ref": "develop"}}):
            with self.subTest(origem=pr["head"]["ref"], destino=pr["base"]["ref"]):
                erros = validar_pr.validar(pr, 100, LEGADOS)
                self.assertEqual(sum(e.startswith("Commit ") for e in erros), 4)
        saida.assert_not_called()

    @patch("builtins.print")
    def test_mesma_mensagem_com_sha_abreviado_ou_diferente_continua_bloqueada(self, saida):
        sha, mensagem = LEGADOS[0]
        for outro in (sha[:9], sha[:-1] + "0"):
            with self.subTest(sha=outro):
                erros = validar_pr.validar(INTEGRACAO, 100, [(outro, mensagem)])
                self.assertEqual(len(erros), 1)
                self.assertIn(f"Commit {outro[:9]}", erros[0])
        saida.assert_not_called()

    @patch("builtins.print")
    def test_aviso_nao_oculta_outros_erros_da_integracao(self, saida):
        commits = [LEGADOS[0], ("f" * 40, "mensagem inválida"), LEGADOS[1]]
        erros = validar_pr.validar(INTEGRACAO, 401, commits)
        self.assertEqual(saida.call_count, 2)
        self.assertEqual(len(erros), 2)
        self.assertIn("401", erros[0])
        self.assertIn("Commit fffffffff", erros[1])

    @patch("validar_pr.git")
    def test_soma_remocoes_ignora_binarios_e_confere_todos_os_commits(self, git):
        git.side_effect = [
            b"300\t100\tarquivo\n-\t-\tlogo\n0\t1\toutro\n",
            b"abc\0asd\n\0def\0feat(api)!: altera login\n\nBREAKING CHANGE: Token.\n\0",
        ]
        erros = validar_pr.analisar(PR)
        self.assertEqual(len(erros), 2)
        self.assertIn("401", erros[0])
        self.assertIn("Commit abc", erros[1])
