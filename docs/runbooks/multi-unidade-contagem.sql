-- ANTES
SELECT 'categorias' AS tabela, COUNT(*) AS total FROM categorias
UNION ALL
SELECT 'produtos' AS tabela, COUNT(*) AS total FROM produtos
UNION ALL
SELECT 'adicionais' AS tabela, COUNT(*) AS total FROM adicionais
UNION ALL
SELECT 'produtos_adicionais' AS tabela, COUNT(*) AS total FROM produtos_adicionais
UNION ALL
SELECT 'itens_estoque' AS tabela, COUNT(*) AS total FROM itens_estoque
UNION ALL
SELECT 'mesas' AS tabela, COUNT(*) AS total FROM mesas
UNION ALL
SELECT 'pedidos' AS tabela, COUNT(*) AS total FROM pedidos
UNION ALL
SELECT 'pedidos_pendentes_mesa' AS tabela, COUNT(*) AS total FROM pedidos_pendentes_mesa
UNION ALL
SELECT 'contas_mesa' AS tabela, COUNT(*) AS total FROM contas_mesa
UNION ALL
SELECT 'sessoes_trabalho' AS tabela, COUNT(*) AS total FROM sessoes_trabalho
UNION ALL
SELECT 'movimentacoes_caixa' AS tabela, COUNT(*) AS total FROM movimentacoes_caixa
UNION ALL
SELECT 'pagamentos' AS tabela, COUNT(*) AS total FROM pagamentos
UNION ALL
SELECT 'configuracao_pagamento' AS tabela, COUNT(*) AS total FROM configuracao_pagamento
UNION ALL
SELECT 'config_impressora' AS tabela, COUNT(*) AS total FROM config_impressora
UNION ALL
SELECT 'config_animacao' AS tabela, COUNT(*) AS total FROM config_animacao
UNION ALL
SELECT 'historico_conversas_chat' AS tabela, COUNT(*) AS total FROM historico_conversas_chat
UNION ALL
SELECT 'cliente_favoritos' AS tabela, COUNT(*) AS total FROM cliente_favoritos
UNION ALL
SELECT 'cliente_avaliacoes' AS tabela, COUNT(*) AS total FROM cliente_avaliacoes;

-- DEPOIS
SELECT 'categorias' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM categorias
UNION ALL
SELECT 'produtos' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM produtos
UNION ALL
SELECT 'adicionais' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM adicionais
UNION ALL
SELECT 'produtos_adicionais' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM produtos_adicionais
UNION ALL
SELECT 'itens_estoque' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM itens_estoque
UNION ALL
SELECT 'mesas' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM mesas
UNION ALL
SELECT 'pedidos' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM pedidos
UNION ALL
SELECT 'pedidos_pendentes_mesa' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM pedidos_pendentes_mesa
UNION ALL
SELECT 'contas_mesa' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM contas_mesa
UNION ALL
SELECT 'sessoes_trabalho' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM sessoes_trabalho
UNION ALL
SELECT 'movimentacoes_caixa' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM movimentacoes_caixa
UNION ALL
SELECT 'pagamentos' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM pagamentos
UNION ALL
SELECT 'configuracao_pagamento' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM configuracao_pagamento
UNION ALL
SELECT 'config_impressora' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM config_impressora
UNION ALL
SELECT 'config_animacao' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM config_animacao
UNION ALL
SELECT 'historico_conversas_chat' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM historico_conversas_chat
UNION ALL
SELECT 'cliente_favoritos' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM cliente_favoritos
UNION ALL
SELECT 'cliente_avaliacoes' AS tabela, COUNT(*) AS total, COALESCE(SUM(unidade_id = '00000000-0000-0000-0000-000000000001'), 0) AS apoteose FROM cliente_avaliacoes;

