# Backend WEG-Nutre

## Estrutura de pacotes

O backend segue a arquitetura monolítica modular. A classe `WegNutreApplication.java`
inicia a aplicação Spring Boot. Em `src/main/java/br/com/weg_nutre`, cada módulo
agrupa as camadas de um domínio de negócio, como `cardapio.service`.

<details>
<summary>Ver árvore de pacotes planejada</summary>

```text
.
└── src/
    └── main/
        └── java/
            └── br.com.weg_nutre/
                ├── WegNutreApplication.java
                ├── config
                ├── security
                ├── shared/
                │   ├── dto
                │   ├── exception
                │   ├── validation
                │   └── util
                ├── autenticacao/
                │   ├── controller
                │   ├── dto/
                │   │   ├── request
                │   │   └── response
                │   ├── service
                │   └── exception
                ├── usuario/
                │   ├── controller
                │   ├── dto/
                │   │   ├── request
                │   │   └── response
                │   ├── entity
                │   ├── enums
                │   ├── repository
                │   ├── service
                │   ├── mapper
                │   └── exception
                ├── ingrediente/
                │   ├── controller
                │   ├── dto/
                │   │   ├── request
                │   │   └── response
                │   ├── entity
                │   ├── enums
                │   ├── repository
                │   ├── service
                │   ├── mapper
                │   └── exception
                ├── prato/
                │   ├── controller
                │   ├── dto/
                │   │   ├── request
                │   │   └── response
                │   ├── entity
                │   ├── enums
                │   ├── repository
                │   ├── service
                │   ├── mapper
                │   └── exception
                ├── cardapio/
                │   ├── controller
                │   ├── dto/
                │   │   ├── request
                │   │   └── response
                │   ├── entity
                │   ├── enums
                │   ├── repository
                │   ├── service
                │   ├── mapper
                │   └── exception
                ├── custo/
                │   ├── controller
                │   ├── dto/
                │   │   ├── request
                │   │   └── response
                │   ├── entity
                │   ├── repository
                │   ├── service
                │   ├── mapper
                │   └── exception
                ├── producao/
                │   ├── controller
                │   ├── dto/
                │   │   ├── request
                │   │   └── response
                │   ├── entity
                │   ├── repository
                │   ├── service
                │   ├── mapper
                │   └── exception
                ├── registrooperacional/
                │   ├── controller
                │   ├── dto/
                │   │   ├── request
                │   │   └── response
                │   ├── entity
                │   ├── repository
                │   ├── service
                │   ├── mapper
                │   └── exception
                ├── desperdicio/
                │   ├── controller
                │   ├── dto/
                │   │   └── response
                │   ├── service
                │   ├── mapper
                │   └── exception
                └── avaliacao/
                    ├── controller
                    ├── dto/
                    │   ├── request
                    │   └── response
                    ├── entity
                    ├── repository
                    ├── service
                    ├── mapper
                    └── exception
```

</details>

Crie cada pacote junto com sua primeira implementação. Para consultar dados de outro
módulo, use o serviço responsável. Por exemplo, `CardapioService` consulta
`PratoService`, que acessa `PratoRepository`. Cada módulo mantém seus repositórios
para uso interno.

Reserve `config` para configurações globais, `security` para a infraestrutura de
segurança e `shared` para componentes usados por mais de um módulo.

## Preparar o backend no Windows

Clone o repositório normalmente. Abra o terminal PowerShell da IntelliJ IDEA na pasta que contém o `pom.xml` e execute **uma vez por clone**.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\instalar-pre-commit.ps1
```

Aguarde a mensagem **Backend pronto para desenvolver**. O script instala o pre-commit e ativa os hooks locais. Em seguida, verifica os arquivos e compila a aplicação e as classes de teste com o Maven Wrapper. A primeira execução precisa de internet para baixar as dependências.

O instalador usa o WinGet se precisar baixar o Python. O instalador e o pre-commit usam o Maven Wrapper para compilar o código localmente.

O Maven Wrapper procura um JDK 21 instalado. Se necessário, baixa o Eclipse Temurin 21, confere o SHA-256 e guarda o JDK em `%LOCALAPPDATA%\WEG-Nutre\jdk-21`. O primeiro download requer acesso à API do Adoptium e ao GitHub. A seleção vale para o Maven Wrapper. Confira com `.\mvnw.cmd --version`. O comando `java -version`  o Java padrão do terminal, que pode ser .

### Executar o backend e o PostgreSQL

Mantenha os clones `BackEnd-WEG-Nutre` e `Execucao-WEG-Nutre` na mesma pasta. Com o Docker ativo, abra outro terminal em `Execucao-WEG-Nutre`. Na primeira execução, crie o arquivo `.env` a partir de `.env.example` e preencha as variáveis do banco. Para iniciar e conferir os serviços, rode nessa pasta:

```powershell
docker compose up -d --build
docker compose ps
```

O Compose inicia a aplicação e fornece a conexão com o banco. Depois de alterar o código, repita `docker compose up -d --build` para atualizar a imagem do backend.

### Commits em branches de trabalho

O hook local `prepare-commit-msg` bloqueia commits em `main` e `develop`, inclusive commits vazios. Se você já editou arquivos em uma dessas branches, crie uma branch de trabalho a partir da atual. As alterações acompanham a nova branch.

```powershell
git switch -c feat/consulta-cardapio
```

### Mensagem do commit

Se você instalou os hooks antes da inclusão de `commit-msg`, execute novamente
`instalar-pre-commit.ps1`. O instalador usa os dois tipos de hook definidos em
`.pre-commit-config.yaml`.

O hook valida a primeira linha no formato `tipo(escopo): descrição` do POP-002.
Use letras minúsculas, sem ponto final. O escopo aceita letras de a a z e números,
com hífens entre palavras. O corpo e os rodapés podem usar maiúsculas.

- Tipos aceitos: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci` e `chore`.
- Exemplo: `ci(pre-commit): valida mensagens de commit`.
- Mudança incompatível: `feat(database)!: altera estrutura de avaliação`.

Se a mensagem for recusada, repita o commit com o título corrigido. Em merges
locais, forneça um título nesse formato com `git merge -m` quando houver commit
de merge. O hook local não valida mensagens geradas pelo GitHub.

### Uso diário

Prepare os arquivos com `git add` e faça o commit normalmente. O Git aciona o hook antes de gravar o commit. Se uma verificação falhar, leia a mensagem, corrija o arquivo, rode `git add` novamente e repita o commit.

### Formatação Java com Spotless

O Maven baixa o Spotless automaticamente na primeira execução. O [`pom.xml`](pom.xml) configura o Spotless 3.12.0 com o Google Java Format 1.25.2 no estilo AOSP e tabulações equivalentes a quatro espaços.

Em cada tentativa de commit, o [hook `spotless`](.pre-commit-config.yaml) verifica os arquivos Java da aplicação e dos testes antes da compilação. Se aparecer `Verificar formatacao Java (Spotless)...Failed`, o pre-commit interrompe a sequência e bloqueia o commit. O GitHub Actions repete a verificação nos pull requests.

Para conferir a formatação sem alterar arquivos, execute na raiz do backend pelo terminal PowerShell da IntelliJ IDEA.

```powershell
.\mvnw.cmd spotless:check
```

Se o Maven listar arquivos com erros de formatação, aplique as correções e confira o que mudou.

```powershell
.\mvnw.cmd spotless:apply
git diff
```

O `spotless:apply` pode alterar inclusive arquivos fora do commit. Use `git add -p` para selecionar as correções que devem entrar, confira com `git diff --cached` e repita o comando `git commit`. O hook verificará a formatação novamente.

### Compilação Java

O hook `java-compile` executa `clean test-compile` com o Maven Wrapper. Ele limpa os artefatos de build e recompila o código da aplicação e dos testes, inclusive em commits que removem código. A etapa termina na compilação dos testes.

### Validação do pull request

[Validação do PR](.github/workflows/validar-pr.yaml) roda ao abrir, editar, reabrir,
enviar commits ou marcar o PR como pronto para revisão. Veja as pendências em
**Checks**. Para corrigir o título ou a descrição, basta editar e salvar o PR.

- Direcione a branch de tarefa para `develop` e a integração de `develop` para `main`.
- Use o padrão dos commits no título, por exemplo `ci(github): valida dados do pull request`.
  O validador confere as mensagens de todos os commits que entram no destino, exceto merges.
  O rodapé `BREAKING CHANGE:` é exigido nos commits com `!`, não no título do PR.
- Preserve as seções do [modelo](.github/pull_request_template.md). Explique a alteração,
  marque o tipo, informe `Refs #123` ou `Closes #123` e descreva como testar.
  A verificação confere o formato da referência. Cabe ao revisor confirmar a issue.
- Marque cada item do checklist ou explique a pendência na mesma linha, por exemplo
  `- [ ] Todas as verificações do CI passaram. — Aguardando a primeira execução.`
- Acima de 400 linhas adicionadas e removidas, preencha **Justificativa de tamanho**.
  Evidências são opcionais. Comentários HTML do modelo não contam como preenchimento.

Na integração de `develop` para `main`, as mensagens de quatro commits anteriores
ao hook de mensagens (#127) geram um aviso por commit no GitHub Actions.
São os commits `420a919` (#121), `c892013` e `2a2d96d` (#125) e `7aeeb31` (#126).
O [validador](hooks/validar_pr.py) compara os SHAs completos. Reutilizar uma dessas
mensagens em outro commit continua bloqueando o PR. O hook local segue as regras do POP-002.

Para rodar os testes dos validadores localmente, execute `python -B -m unittest discover -s hooks`.

### Pull requests e Docker

O GitHub Actions configura o Python e o JDK 21 e executa os mesmos hooks a cada pull request. O resultado fica na aba **Checks**. O workflow está em [`.github/workflows/pre-commit.yaml`](.github/workflows/pre-commit.yaml).

O hook roda durante o commit e no GitHub Actions. O Docker Compose constrói a imagem pelo [Dockerfile](Dockerfile), que já usa Java 21. A compilação do hook pode ser executada com os contêineres e o banco de dados desligados.
