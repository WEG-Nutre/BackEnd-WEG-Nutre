-- O Flyway executa esta migration em uma transação no PostgreSQL.
-- As tabelas originais e suas FKs ficam juntas para permitir a conferência dos dados sem equivalente no novo DER.
CREATE SCHEMA legado_v1;
REVOKE ALL ON SCHEMA legado_v1 FROM PUBLIC;

ALTER TABLE public.tb_usuario_nutricionista SET SCHEMA legado_v1;
ALTER TABLE public.tb_usuario_ti SET SCHEMA legado_v1;
ALTER TABLE public.tb_usuario_colaborador SET SCHEMA legado_v1;
ALTER TABLE public.tb_feedback SET SCHEMA legado_v1;
ALTER TABLE public.tb_alergeno SET SCHEMA legado_v1;
ALTER TABLE public.tb_ingrediente SET SCHEMA legado_v1;
ALTER TABLE public.tb_prato SET SCHEMA legado_v1;
ALTER TABLE public.tb_cardapio SET SCHEMA legado_v1;
ALTER TABLE public.tb_prato_cardapio SET SCHEMA legado_v1;
ALTER TABLE public.tb_prato_ingrediente SET SCHEMA legado_v1;
ALTER TABLE public.tb_prato_alergeno SET SCHEMA legado_v1;
ALTER TABLE public.tb_feedback_prato SET SCHEMA legado_v1;

DO $$
BEGIN
    IF EXISTS (
        SELECT email
        FROM (
            SELECT email FROM legado_v1.tb_usuario_nutricionista
            UNION ALL
            SELECT email FROM legado_v1.tb_usuario_ti
            UNION ALL
            SELECT email FROM legado_v1.tb_usuario_colaborador
        ) usuarios
        GROUP BY email
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'A V2 encontrou e-mails repetidos entre perfis da V1. Resolva as duplicidades antes de migrar.'
            USING ERRCODE = '23505';
    END IF;

    IF EXISTS (
        SELECT data
        FROM legado_v1.tb_cardapio
        GROUP BY data
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'A V2 encontrou datas de cardápio repetidas na V1. Resolva as duplicidades antes de migrar.'
            USING ERRCODE = '23505';
    END IF;
END;
$$;

CREATE TYPE public.status_cardapio AS ENUM ('EM_MONTAGEM', 'PRONTO_PARA_APROVACAO', 'APROVADO');

CREATE TYPE public.posicao_cardapio AS ENUM (
    'PROTEINA_1', 'PROTEINA_2', 'OVO', 'GUARNICAO',
    'SALADA_1', 'SALADA_2', 'SALADA_3', 'SALADA_4', 'SOBREMESA',
    'ARROZ_BRANCO', 'FEIJAO_PRETO', 'ARROZ_VARIAVEL'
);

CREATE TYPE public.categoria_prato AS ENUM ('PRINCIPAL', 'BASE', 'SALADA', 'GUARNICAO', 'SOBREMESA', 'OPCAO');
CREATE TYPE public.unidade_medida AS ENUM ('GRAMA', 'QUILOGRAMA', 'MILILITRO', 'LITRO', 'UNIDADE');
CREATE TYPE public.alergeno AS ENUM ('GLUTEN', 'LEITE', 'SOJA', 'OVO', 'AMENDOIM', 'PEIXE', 'CASTANHAS');

CREATE TABLE public.tb_usuario (
    id_usuario BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    senha_hash TEXT NOT NULL
);

CREATE TABLE public.tb_nutricionista (
    id_usuario BIGINT PRIMARY KEY REFERENCES public.tb_usuario (id_usuario),
    matricula VARCHAR(30) NOT NULL UNIQUE,
    crn VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE public.tb_colaborador (
    id_usuario BIGINT PRIMARY KEY REFERENCES public.tb_usuario (id_usuario),
    matricula VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE public.tb_chefe (
    id_usuario BIGINT PRIMARY KEY REFERENCES public.tb_usuario (id_usuario)
);

CREATE TABLE public.tb_ti (
    id_usuario BIGINT PRIMARY KEY REFERENCES public.tb_usuario (id_usuario)
);

CREATE TABLE public.tb_limite_gasto_mensal (
    id_limite BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    competencia DATE NOT NULL UNIQUE CHECK (EXTRACT(DAY FROM competencia) = 1),
    limite_media NUMERIC(12, 2) NOT NULL CHECK (limite_media >= 0)
);

CREATE TABLE public.tb_ingrediente (
    id_ingrediente BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    preco_referencia NUMERIC(14, 4) NOT NULL CHECK (preco_referencia >= 0),
    unidade_referencia public.unidade_medida NOT NULL,
    quantidade_referencia NUMERIC(14, 4) NOT NULL CHECK (quantidade_referencia > 0),
    vegetariano BOOLEAN NOT NULL DEFAULT FALSE,
    calorias NUMERIC(12, 3) CHECK (calorias >= 0),
    proteinas NUMERIC(12, 3) CHECK (proteinas >= 0),
    gorduras NUMERIC(12, 3) CHECK (gorduras >= 0),
    carboidratos NUMERIC(12, 3) CHECK (carboidratos >= 0)
);

CREATE TABLE public.tb_ingrediente_alergeno (
    id_ingrediente BIGINT NOT NULL REFERENCES public.tb_ingrediente (id_ingrediente),
    alergeno public.alergeno NOT NULL,
    PRIMARY KEY (id_ingrediente, alergeno)
);

CREATE TABLE public.tb_prato (
    id_prato BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    descricao TEXT,
    porcao_gramas NUMERIC(12, 3) NOT NULL CHECK (porcao_gramas > 0),
    calorias NUMERIC(12, 3) CHECK (calorias >= 0),
    proteinas NUMERIC(12, 3) CHECK (proteinas >= 0),
    gorduras NUMERIC(12, 3) CHECK (gorduras >= 0),
    carboidratos NUMERIC(12, 3) CHECK (carboidratos >= 0),
    modo_de_preparo TEXT,
    foto_url TEXT,
    categoria public.categoria_prato NOT NULL
);

CREATE TABLE public.tb_prato_ingrediente (
    id_prato_ingrediente BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_prato BIGINT NOT NULL REFERENCES public.tb_prato (id_prato),
    id_ingrediente BIGINT NOT NULL REFERENCES public.tb_ingrediente (id_ingrediente),
    quantidade_por_porcao NUMERIC(14, 4) NOT NULL CHECK (quantidade_por_porcao > 0),
    unidade_usada public.unidade_medida NOT NULL
);

CREATE TABLE public.tb_cardapio (
    id_cardapio BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_nutricionista BIGINT NOT NULL REFERENCES public.tb_nutricionista (id_usuario),
    data DATE NOT NULL UNIQUE,
    status public.status_cardapio NOT NULL DEFAULT 'EM_MONTAGEM',
    refeicoes_planejadas INTEGER CHECK (refeicoes_planejadas >= 0)
);

CREATE TABLE public.tb_item_cardapio (
    id_item_cardapio BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_cardapio BIGINT NOT NULL REFERENCES public.tb_cardapio (id_cardapio),
    id_prato BIGINT NOT NULL REFERENCES public.tb_prato (id_prato),
    posicao public.posicao_cardapio NOT NULL,
    custo_aprovado_por_porcao NUMERIC(14, 4) CHECK (custo_aprovado_por_porcao >= 0),
    porcao_aprovada_gramas NUMERIC(12, 3) CHECK (porcao_aprovada_gramas > 0),
    UNIQUE (id_cardapio, posicao)
);

CREATE TABLE public.tb_item_plano_producao (
    id_item_producao BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_item_cardapio BIGINT NOT NULL UNIQUE REFERENCES public.tb_item_cardapio (id_item_cardapio),
    porcoes_previstas INTEGER NOT NULL CHECK (porcoes_previstas >= 0)
);

CREATE TABLE public.tb_registro_operacional (
    id_registro BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_cardapio BIGINT NOT NULL UNIQUE REFERENCES public.tb_cardapio (id_cardapio),
    publico_atendido INTEGER NOT NULL CHECK (publico_atendido >= 0),
    descarte_kg NUMERIC(14, 4) NOT NULL CHECK (descarte_kg >= 0),
    sobras_producao_kg NUMERIC(14, 4) NOT NULL CHECK (sobras_producao_kg >= 0)
);

CREATE TABLE public.tb_avaliacao_cardapio (
    id_avaliacao BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_colaborador BIGINT NOT NULL REFERENCES public.tb_colaborador (id_usuario),
    id_cardapio BIGINT NOT NULL REFERENCES public.tb_cardapio (id_cardapio),
    nota INTEGER NOT NULL,
    comentario TEXT,
    UNIQUE (id_colaborador, id_cardapio)
);

CREATE INDEX idx_cardapio_nutricionista ON public.tb_cardapio (id_nutricionista);
CREATE INDEX idx_item_cardapio_prato ON public.tb_item_cardapio (id_prato);
CREATE INDEX idx_prato_ingrediente_prato ON public.tb_prato_ingrediente (id_prato);
CREATE INDEX idx_prato_ingrediente_ingrediente ON public.tb_prato_ingrediente (id_ingrediente);
CREATE INDEX idx_avaliacao_cardapio_cardapio ON public.tb_avaliacao_cardapio (id_cardapio);

-- O mapeamento permite localizar os registros novos ao revisar os vínculos e atributos preservados na V1.
CREATE TABLE legado_v1.mapa_identificador (
    tabela_v1 TEXT NOT NULL,
    id_v1 UUID NOT NULL,
    id_v2 BIGINT NOT NULL,
    PRIMARY KEY (tabela_v1, id_v1)
);

INSERT INTO public.tb_usuario (nome, email, senha_hash)
SELECT nome, email, password_hash FROM legado_v1.tb_usuario_nutricionista
UNION ALL
SELECT nome, email, password_hash FROM legado_v1.tb_usuario_ti
UNION ALL
SELECT nome, email, password_hash FROM legado_v1.tb_usuario_colaborador;

INSERT INTO legado_v1.mapa_identificador (tabela_v1, id_v1, id_v2)
SELECT 'tb_usuario_nutricionista', antigo.id_usuario_nutricionista, novo.id_usuario
FROM legado_v1.tb_usuario_nutricionista antigo JOIN public.tb_usuario novo USING (email)
UNION ALL
SELECT 'tb_usuario_ti', antigo.id_usuario_ti, novo.id_usuario
FROM legado_v1.tb_usuario_ti antigo JOIN public.tb_usuario novo USING (email)
UNION ALL
SELECT 'tb_usuario_colaborador', antigo.id_usuario_colaborador, novo.id_usuario
FROM legado_v1.tb_usuario_colaborador antigo JOIN public.tb_usuario novo USING (email);

INSERT INTO public.tb_nutricionista (id_usuario, matricula, crn)
SELECT mapa.id_v2, antigo.matricula, antigo.crn
FROM legado_v1.tb_usuario_nutricionista antigo
JOIN legado_v1.mapa_identificador mapa
    ON mapa.tabela_v1 = 'tb_usuario_nutricionista' AND mapa.id_v1 = antigo.id_usuario_nutricionista;

INSERT INTO public.tb_ti (id_usuario)
SELECT id_v2 FROM legado_v1.mapa_identificador WHERE tabela_v1 = 'tb_usuario_ti';

INSERT INTO public.tb_colaborador (id_usuario, matricula)
SELECT mapa.id_v2, antigo.matricula
FROM legado_v1.tb_usuario_colaborador antigo
JOIN legado_v1.mapa_identificador mapa
    ON mapa.tabela_v1 = 'tb_usuario_colaborador' AND mapa.id_v1 = antigo.id_usuario_colaborador;

-- Unidades desconhecidas e referências zeradas ficam no legado para revisão.
WITH ingredientes_validos AS (
    SELECT antigo.*, unidades.unidade
    FROM legado_v1.tb_ingrediente antigo
    JOIN UNNEST(ENUM_RANGE(NULL::public.unidade_medida)) AS unidades(unidade)
        ON UPPER(BTRIM(antigo."unidadeMedida")) = unidades.unidade::TEXT
    WHERE antigo.quantidade > 0
), mapa AS (
    INSERT INTO legado_v1.mapa_identificador (tabela_v1, id_v1, id_v2)
    SELECT 'tb_ingrediente', id_ingrediente, NEXTVAL(PG_GET_SERIAL_SEQUENCE('public.tb_ingrediente', 'id_ingrediente'))
    FROM ingredientes_validos
    RETURNING id_v1, id_v2
)
INSERT INTO public.tb_ingrediente (
    id_ingrediente, nome, preco_referencia, unidade_referencia, quantidade_referencia, vegetariano,
    calorias, proteinas, gorduras, carboidratos
)
OVERRIDING SYSTEM VALUE
SELECT mapa.id_v2, antigo.nome, antigo.preco, antigo.unidade, antigo.quantidade, antigo.vegetariano,
    antigo.calorias, antigo.proteinas, antigo.gorduras, antigo.carboidratos
FROM ingredientes_validos antigo JOIN mapa ON mapa.id_v1 = antigo.id_ingrediente;

WITH pratos_validos AS (
    SELECT antigo.*, categorias.categoria
    FROM legado_v1.tb_prato antigo
    JOIN UNNEST(ENUM_RANGE(NULL::public.categoria_prato)) AS categorias(categoria)
        ON TRANSLATE(UPPER(BTRIM(antigo.categoria_prato)), 'ÇÃ', 'CA') = categorias.categoria::TEXT
), mapa AS (
    INSERT INTO legado_v1.mapa_identificador (tabela_v1, id_v1, id_v2)
    SELECT 'tb_prato', id_prato, NEXTVAL(PG_GET_SERIAL_SEQUENCE('public.tb_prato', 'id_prato'))
    FROM pratos_validos
    RETURNING id_v1, id_v2
)
INSERT INTO public.tb_prato (
    id_prato, nome, descricao, porcao_gramas, calorias, proteinas, gorduras, carboidratos, modo_de_preparo, categoria
)
OVERRIDING SYSTEM VALUE
SELECT mapa.id_v2, antigo.nome, antigo.descricao, antigo.porcao_gramas, antigo.calorias, antigo.proteinas,
    antigo.gorduras, antigo.carboidratos, antigo.modo_de_preparo, antigo.categoria
FROM pratos_validos antigo JOIN mapa ON mapa.id_v1 = antigo.id_prato;

-- A V1 não identifica as posições dos pratos. Só rascunhos sem composição são recriados no schema ativo.
-- Cardápios aprovados ou com composição ficam no legado, junto com tetos diários, receitas, avaliações por prato e alérgenos por prato.
INSERT INTO public.tb_cardapio (id_nutricionista, data, refeicoes_planejadas)
SELECT mapa.id_v2, antigo.data, antigo."quantidadeRefeicoes"
FROM legado_v1.tb_cardapio antigo
JOIN legado_v1.mapa_identificador mapa
    ON mapa.tabela_v1 = 'tb_usuario_nutricionista' AND mapa.id_v1 = antigo.nutricionista
WHERE NOT antigo.aprovado
    AND NOT EXISTS (
        SELECT 1 FROM legado_v1.tb_prato_cardapio item WHERE item.id_cardapio = antigo.id_cardapio
    );

INSERT INTO legado_v1.mapa_identificador (tabela_v1, id_v1, id_v2)
SELECT 'tb_cardapio', antigo.id_cardapio, novo.id_cardapio
FROM legado_v1.tb_cardapio antigo JOIN public.tb_cardapio novo USING (data);
