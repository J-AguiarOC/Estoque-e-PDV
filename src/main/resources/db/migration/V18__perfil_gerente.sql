-- novo perfil GERENTE (poderes do ADMIN, exceto gerir ADMINs e outros GERENTEs)
ALTER TABLE usuarios DROP CONSTRAINT ck_usuarios_perfil;
ALTER TABLE usuarios ADD CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('ADMIN','GERENTE','ESTOQUE','VENDAS','CAIXA'));
