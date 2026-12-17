-- Não remove duplicatas: se houver linhas repetidas, o Flyway interrompe a migração.
ALTER TABLE public.tb_prato_ingrediente
    ADD CONSTRAINT uq_prato_ingrediente_receita UNIQUE (id_prato, id_ingrediente);
