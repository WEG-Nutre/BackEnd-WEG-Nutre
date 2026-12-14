# Backend WEG-Nutre

## Preparar o backend no Windows

Clone o repositório normalmente. Abra o terminal PowerShell da IntelliJ IDEA na pasta que contém o `pom.xml` e execute **uma vez por clone**.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\instalar-pre-commit.ps1
```

Aguarde a mensagem **Backend pronto para desenvolver**. O script instala o pre-commit e ativa os hooks locais. Em seguida, verifica os arquivos e compila a aplicação e as classes de teste com o Maven Wrapper. A primeira execução precisa de internet para baixar as dependências.

O instalador usa o WinGet se precisar baixar Python ou JDK 21. Em instalações personalizadas, configure `JAVA_HOME` para o JDK 21. Se alguma etapa falhar, corrija o problema indicado no terminal e execute o mesmo script novamente.

### Commits em branches de trabalho

O hook local `prepare-commit-msg` bloqueia commits em `main` e `develop`, inclusive commits vazios. Se você já editou arquivos em uma dessas branches, crie uma branch de trabalho a partir da atual. As alterações acompanham a nova branch.

```powershell
git switch -c feat/consulta-cardapio
```

### Uso diário

Prepare os arquivos com `git add` e faça o commit normalmente. O Git aciona o hook antes de gravar o commit. Se uma verificação falhar, leia a mensagem, corrija o arquivo, rode `git add` novamente e repita o commit.

O hook `java-compile` executa `clean test-compile` com o Maven Wrapper. Ele limpa os artefatos de build e recompila o código da aplicação e dos testes, inclusive em commits que removem código. A etapa termina na compilação dos testes.

### Pull requests e Docker

O GitHub Actions configura o Python e o JDK 21 e executa os mesmos hooks a cada pull request. O resultado fica na aba **Checks**. O workflow está em [`.github/workflows/pre-commit.yaml`](.github/workflows/pre-commit.yaml).

O hook roda durante o commit e no GitHub Actions. O Docker Compose constrói a imagem pelo [Dockerfile](Dockerfile), que já usa Java 21. A compilação do hook pode ser executada com os contêineres e o banco de dados desligados.
