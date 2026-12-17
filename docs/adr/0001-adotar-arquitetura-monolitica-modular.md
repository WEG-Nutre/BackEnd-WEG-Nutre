# ADR-0001 — Adotar arquitetura monolítica modular com organização por domínio

| Campo | Informação |
| --- | --- |
| Projeto | WEG-Nutre |
| Status | **Aceito** |
| Data da proposta | 17/12/2026 |
| Autor | Davi Heinzen de Moraes |
| Revisores | A definir |
| Aprovação | Pendente de avaliação pelo Conselho Técnico |
| Data da decisão | Pendente |

## 1. Contexto

O backend do WEG-Nutre utiliza Java, Spring Boot e PostgreSQL. A equipe desenvolve em paralelo funcionalidades como cadastro de ingredientes, composição de pratos, aprovação de cardápios, planejamento da produção e avaliação das refeições.

O POP-002 estabelece a separação de responsabilidades entre as camadas do backend. A equipe também precisa definir onde cada componente fica e como os domínios colaboram. Por exemplo, ao incluir um prato no cardápio, o módulo de cardápio precisa consultar o prato sem duplicar as regras de consulta nem acessar diretamente o repositório de pratos.

Queremos facilitar a localização dos arquivos, manter cada regra de negócio sob a responsabilidade de um domínio e preservar a simplicidade de uma única implantação.

## 2. Alternativas consideradas

| Alternativa | Vantagens | Desvantagens |
| --- | --- | --- |
| Manter a organização atual sem definir um padrão adicional | Dispensa mudanças imediatas e permite que cada integrante escolha como organizar seus arquivos. | Funcionalidades semelhantes podem seguir estruturas diferentes, dificultando a manutenção e a revisão. |
| Agrupar os pacotes por camada técnica (*Package by Layer*) | A estrutura é familiar e permite localizar rapidamente todos os componentes de uma camada. | Uma mudança em um domínio exige navegar por vários pacotes globais. Os limites entre domínios ficam menos visíveis. |
| Adotar um monólito modular organizado por domínio (*Package by Feature*) | Reúne os componentes de cada funcionalidade, preserva as camadas e mantém uma única implantação. | Exige critérios claros para as dependências entre módulos e para o uso de componentes compartilhados. |
| Separar os domínios em microsserviços | Permite implantar e dimensionar serviços de forma independente. | Acrescenta comunicação pela rede, testes de integração distribuídos e custos operacionais que o escopo atual não justifica. |

## 3. Decisão

Vamos adotar uma **arquitetura monolítica modular, organizada por domínio de negócio, com separação interna em camadas**. Essa estrutura permite que a equipe trabalhe em diferentes funcionalidades mantendo uma única aplicação Spring Boot e uma única unidade de implantação.

### 3.1. Estrutura dos pacotes

O pacote raiz permanece `br.com.weg_nutre`. Os pacotes `config`, `security` e `shared` têm responsabilidades comuns à aplicação. Os demais representam os módulos de negócio.

```text
br.com.weg_nutre
  config
  security
  shared
    exception
    validation
    util
    dto
  autenticacao
  usuario
  ingrediente
  prato
  cardapio
  custo
  producao
  registrooperacional
  desperdicio
  avaliacao
```

### 3.2. Estrutura interna dos domínios

Cada domínio terá apenas os subpacotes necessários às suas funcionalidades. A árvore abaixo apresenta as opções disponíveis. O pacote `cardapio` serve de exemplo.

```text
cardapio
  controller
  dto
    request
    response
  entity
  enums
  repository
  service
  mapper
  exception
```

### 3.3. Responsabilidades

| Pacote | Responsabilidade |
| --- | --- |
| `controller` | Receber requisições HTTP, acionar os serviços e retornar as respostas. |
| `service` | Implementar regras de negócio, coordenar operações e disponibilizar funcionalidades a outros módulos. |
| `repository` | Consultar e persistir os dados do próprio domínio. |
| `entity` | Representar as entidades persistentes do domínio. |
| `dto` | Definir os dados de entrada, de saída e de comunicação entre componentes. |
| `mapper` | Converter entidades e DTOs. |
| `enums` | Definir os valores enumerados do domínio. |
| `exception` | Representar exceções específicas do domínio. |
| `config` | Centralizar configurações globais da aplicação. |
| `security` | Configurar os mecanismos de autenticação e autorização. |
| `shared` | Reunir componentes usados por vários domínios, como validações comuns e tratamento global de exceções. |

### 3.4. Regras arquiteturais

- Nomear os pacotes em letras minúsculas e sem acentuação, seguindo o padrão `br.com.weg_nutre.<dominio>.<camada>`.
- Manter cada regra de negócio no domínio responsável por ela.
- Fazer a comunicação entre módulos pelos serviços disponibilizados pelo domínio responsável. Usar chamadas diretas de métodos Java e injeção de dependências pelo construtor para os serviços gerenciados pelo Spring.
- Restringir o acesso a cada repositório ao próprio domínio.
- Evitar dependências circulares entre módulos.
- Reservar `shared` para componentes efetivamente utilizados por mais de um domínio.
- Organizar os testes de acordo com os domínios correspondentes.
- Utilizar DTOs nas respostas da API para evitar a exposição direta das entidades de persistência.

Por exemplo, `CardapioService` recebe `PratoService` pelo construtor e chama um método de consulta. O módulo de prato aplica suas regras e acessa `PratoRepository`. Essa comunicação ocorre dentro da aplicação, sem chamadas HTTP internas.

## 4. Consequências

### 4.1. Benefícios

- A equipe pode localizar no mesmo módulo os componentes de uma funcionalidade e identificar onde implementar ou revisar uma regra.
- Os módulos consumidores podem reutilizar operações sem conhecer os detalhes de persistência do domínio responsável.
- A equipe mantém um único processo de implantação e pode testar as regras de cada serviço isoladamente.

### 4.2. Custos e impactos

- A quantidade de pacotes cresce conforme os domínios ganham funcionalidades.
- Os revisores precisam verificar os limites entre módulos. A estrutura de pacotes, por si só, não impede acessos indevidos.
- Uma alteração em um módulo exige a implantação da aplicação como um todo.
- A reorganização dos pacotes não exige mudanças no DER, no esquema do banco de dados ou nos contratos HTTP consumidos pelo frontend.

### 4.3. Riscos e medidas de mitigação

| Risco | Mitigação |
| --- | --- |
| Dependências circulares | Revisar a direção das chamadas entre serviços e redistribuir responsabilidades quando dois módulos dependerem um do outro. |
| Uso excessivo de `shared` | Identificar os domínios consumidores antes de mover um componente para o pacote compartilhado. |
| Duplicação de regras | Disponibilizar a operação pelo serviço do domínio responsável e reutilizá-la nos demais módulos. |
| Acesso a repositórios de outros domínios | Verificar as dependências durante a revisão de código prevista no POP-003. |
| Pacotes vazios | Criar cada pacote junto com sua primeira implementação. |

## 5. Plano de implementação

1. Submeter o ADR ao Conselho Técnico conforme o POP-005 e registrar o resultado da revisão.
2. Após a aprovação, atualizar o índice de ADRs e integrar as revisões dos POPs 002 e 003.
3. Documentar a arquitetura e a árvore de pacotes no README do backend, junto com a mudança correspondente.
4. Organizar os componentes e testes existentes por domínio, atualizar as referências e executar os testes do backend.
5. Aplicar a estrutura às novas funcionalidades e verificar as dependências entre módulos nas revisões de código.

## 6. Referências

- [POP-002 — Padrões de Código, Nomenclatura e Versionamento, seções 3.1 e 8.6](https://docs.google.com/document/d/1mi4OXmdN7akMkkhOPKmefw7deOC-KGhB/edit)
- [POP-003 — Revisão de Código e Integração Contínua, seção 5.3](https://docs.google.com/document/d/16BTL8fpFE4tfRZxphyMxOY8gFtXiApO6/edit)
- [POP-005 — Governança Técnica, Arquitetura e Decisões, seções 5 e 7.3](https://docs.google.com/document/d/1dyhxGssc1glvFq9OHnk4dbkd5kdHoAwJ/edit)
- [Documento de Visão Oficial do WEG-Nutre, RF-01 a RF-11](https://docs.google.com/document/d/1KusigIjNcz_7gp5-z4PsnrwUw8aLrwUONUMh9yUeyiw/edit)
- [Diagrama de classes do WEG-Nutre](https://app.diagrams.net/#G15Tn6YRMfwLzdgeoJSGyREKrTXCnb50LL)
- [Diagrama de entidade e relacionamento do WEG-Nutre](https://app.diagrams.net/#G1C_E2VAYIkF5ruWQerVkhUjp9Dz-7J3oQ)
