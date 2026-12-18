-- Na V5, NULL indica classificação pendente. Não é possível deduzir a presença de açúcar.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM public.tb_ingrediente WHERE contem_acucar IS NULL)
        OR EXISTS (SELECT 1 FROM public.tb_prato WHERE contem_acucar IS NULL) THEN
        RAISE EXCEPTION 'A V6 encontrou registros sem classificação de açúcar. Preencha contem_acucar com TRUE ou FALSE em tb_ingrediente e tb_prato antes de migrar.';
    END IF;
END;
$$;

ALTER TABLE public.tb_ingrediente
    ALTER COLUMN contem_acucar SET NOT NULL;

ALTER TABLE public.tb_prato
    ALTER COLUMN contem_acucar SET NOT NULL;
