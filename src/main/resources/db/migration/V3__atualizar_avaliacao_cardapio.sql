LOCK TABLE public.tb_avaliacao_cardapio IN ACCESS EXCLUSIVE MODE;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM public.tb_avaliacao_cardapio) THEN
        RAISE EXCEPTION
            'A V3 encontrou avaliações existentes. Defina a conversão da nota e o local de cada avaliação antes de migrar.';
    END IF;
END;
$$;

CREATE TYPE public.avaliacao_enum AS ENUM ('RUIM', 'MEDIO', 'BOM');

CREATE TYPE public.local_refeicao AS ENUM ('WEG_1', 'WEG_2');

ALTER TABLE public.tb_avaliacao_cardapio
    DROP COLUMN nota,
    ADD COLUMN avaliacao public.avaliacao_enum NOT NULL,
    ADD COLUMN local public.local_refeicao NOT NULL;
