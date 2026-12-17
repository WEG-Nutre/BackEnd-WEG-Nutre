-- Rejeita ingredientes repetidos sem alterar receitas já registradas.
ALTER TABLE public.tb_prato_ingrediente
    ADD CONSTRAINT uq_prato_ingrediente_receita UNIQUE (id_prato, id_ingrediente);

-- NULL representa um ingrediente ainda não classificado.
ALTER TABLE public.tb_ingrediente
    ADD COLUMN contem_acucar BOOLEAN;

ALTER TABLE public.tb_prato
    ADD COLUMN contem_acucar BOOLEAN;