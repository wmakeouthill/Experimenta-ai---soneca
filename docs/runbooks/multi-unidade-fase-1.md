# Liberação multi-unidade — fase 1

Comandos na VPS, push e deploy exigem ordem explícita do dono para cada passo. Trabalhe com a loja fechada e preserve os dados reais: dump e resultados ficam em local restrito, fora do repositório. Nunca registre credenciais, tokens ou dados de clientes.

## Ensaio

Execute após integrar 1A–1E e confirmar as suítes verdes. Na VPS, em `~/snackbar`, com ordem explícita:

```bash
bash ./deploy-vps.sh backup
```

O backup é `backups/<data>/<DB_NAME>.sql.gz` (por exemplo, `snackbar_db.sql.gz`). Em uma máquina de ensaio, copie-o para uma pasta restrita fora do repositório:

```bash
scp 'deploy@<ip>:~/snackbar/backups/<data>/snackbar_db.sql.gz' '<pasta-fora-do-repositorio>/snackbar_db.sql.gz'
```

Os comandos locais abaixo usam Bash. Configure no ambiente `MYSQL_ROOT_PASSWORD` com senha descartável, `JWT_SECRET` com valor descartável, `DB_PASSWORD` igual à senha descartável e `DUMP` com o caminho do arquivo copiado, sem imprimir seus valores. Use o mesmo `JWT_SECRET` nas duas versões do backend; nunca use a chave de produção. Garanta que a porta 3307 esteja livre.

```bash
docker run -d --name ensaio-mysql -e MYSQL_ROOT_PASSWORD -e MYSQL_DATABASE=snackbar_ensaio -p 127.0.0.1:3307:3306 mysql:8.0
docker exec ensaio-mysql sh -c 'until mysqladmin ping -h 127.0.0.1 -uroot -p"$MYSQL_ROOT_PASSWORD" --silent; do sleep 2; done'
gunzip -c "$DUMP" | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
```

1. Defina `DB_URL='jdbc:mysql://host.docker.internal:3307/snackbar_ensaio'`, `DB_USERNAME=root` e `JWT_SECRET` no ambiente. Suba a imagem do commit de produção; use acesso apropriado ao registry. Faça login como operador e guarde o token de forma privada, sem imprimi-lo. O banco ainda não tem as migrações 052–055.

   ```bash
   docker run -d --name ensaio-backend -p 127.0.0.1:8080:8080 --add-host host.docker.internal:host-gateway -e DB_URL -e DB_USERNAME -e DB_PASSWORD -e JWT_SECRET 'ghcr.io/<organização>/snackbar-backend:<commit-de-producao>'
   ```

2. Na raiz do repositório, execute somente `-- ANTES` e guarde as 18 contagens no Registro:

   ```bash
   sed -n '/^-- ANTES$/,/^-- DEPOIS$/{ /^-- DEPOIS$/d; p; }' docs/runbooks/multi-unidade-contagem.sql | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
   ```

3. Pare a versão antiga e suba a imagem construída da branch com as mesmas variáveis. Confira no log a aplicação de 052–055 e a inicialização do backend.

   ```bash
   docker rm -f ensaio-backend
   docker run -d --name ensaio-backend -p 127.0.0.1:8080:8080 --add-host host.docker.internal:host-gateway -e DB_URL -e DB_USERNAME -e DB_PASSWORD -e JWT_SECRET '<imagem-backend-da-branch>'
   docker logs ensaio-backend
   ```

4. Marque a checklist §5.1 no Registro:

   - [ ] Execute `-- DEPOIS` e compare: em cada tabela, `total antes = total depois = apoteose`.

     ```bash
     sed -n '/^-- DEPOIS$/,$p' docs/runbooks/multi-unidade-contagem.sql | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
     ```

   - [ ] `GET /api/public/unidades` retorna somente Praça da Apoteose. Com `ng serve` apontado para o backend do ensaio, `/login` aparece sem campo de unidade.

     ```bash
     curl --fail http://localhost:8080/api/public/unidades
     ```

   - [ ] O token antigo, sem relogar, em `GET /api/pedidos` retorna 200 e pedidos da Apoteose. Mantenha o token privado ao fazer a chamada.
   - [ ] Obtenha de `mesas` um `qr_code_token` real sem registrá-lo; abra `/pedido-mesa/<token>` e confira o cardápio da Apoteose. Faça um pedido. Se necessário, mude para `POS_PAGO` apenas no ensaio; confira que o último pedido tem o ID da Apoteose:

     ```bash
     printf '%s\n' 'SELECT unidade_id FROM pedidos ORDER BY data_pedido DESC LIMIT 1;' | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
     ```

   - [ ] Pare a branch e volte à imagem de produção com as mesmas variáveis. O Liquibase antigo ignora 052–055 e o backend sobe; crie pedido no balcão e confira pelo mesmo SELECT que `unidade_id` é `00000000-0000-0000-0000-000000000001`. Isso ensaia o rollback.

     ```bash
     docker rm -f ensaio-backend
     docker run -d --name ensaio-backend -p 127.0.0.1:8080:8080 --add-host host.docker.internal:host-gateway -e DB_URL -e DB_USERNAME -e DB_PASSWORD -e JWT_SECRET 'ghcr.io/<organização>/snackbar-backend:<commit-de-producao>'
     docker logs ensaio-backend
     ```

   - [ ] Confirme que as suítes das fases 0–1E estão verdes e que as asserções de caracterização não mudaram; confira o diff da pasta e inspecione alterações de setup:

     ```bash
     git diff --stat <referencia-da-fase-0> -- sistema-orquestrador/src/test/java/com/snackbar/orquestrador/caracterizacao
     git diff <referencia-da-fase-0> -- sistema-orquestrador/src/test/java/com/snackbar/orquestrador/caracterizacao
     ```

5. Ao terminar, remova os containers do ensaio e apague o dump local, após conferir que `DUMP` aponta para a cópia fora do repositório. Registre a data e “dump apagado”.

   ```bash
   docker rm -f -v ensaio-backend ensaio-mysql
   rm -- "$DUMP"
   ```

## Deploy

O `main` tem de estar em `fbcda23` (fase 1, sem 056/057). O merge não pode ser squash. A fase 2 entra depois, em outro merge e outro deploy, pelo runbook dela. A tag da imagem publicada nesse deploy (`fbcda23`) é a `<tag da fase 1>` do runbook da fase 2. Faça na janela de loja fechada: a atualização reinicia o backend e um pedido em voo pode falhar. O script exige árvore limpa e `HEAD` igual a `origin/main`; push e deploy dependem de ordens explícitas separadas. O Electron usa a URL de produção: o deploy web atualiza balcão e totem, sem novo build Electron.

Na VPS, em `~/snackbar`, use `DB_ROOT_PASSWORD` e `DB_NAME` já carregados no ambiente, sem imprimir valores. Disponibilize uma cópia do SQL na VPS e separe suas consultas em `antes.sql` e `depois.sql`; não execute ambas antes da migração.

```bash
sed -n '/^-- ANTES$/,/^-- DEPOIS$/{ /^-- DEPOIS$/d; p; }' multi-unidade-contagem.sql > antes.sql
sed -n '/^-- DEPOIS$/,$p' multi-unidade-contagem.sql > depois.sql
docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}" < antes.sql
```

Guarde as contagens no Registro. Na máquina de deploy, com ordem explícita:

```powershell
.\deploy-vps.ps1 -Vps deploy@<ip>
```

O script builda e publica as imagens, marca as atuais como `:anterior`, executa `bash ./deploy-vps.sh backup` e `bash ./deploy-vps.sh atualizar`, e verifica o health. Na VPS, confira os changesets 052–055 e execute a contagem posterior:

```bash
printf '%s\n' 'SELECT id FROM DATABASECHANGELOG ORDER BY ORDEREXECUTED DESC LIMIT 10;' | docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}"
docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}" < depois.sql
```

Em cada tabela, `total antes = total depois = apoteose`. Registre os resultados e faça o smoke de cinco minutos:

- [ ] Login no balcão sem campo de unidade; cabeçalho mostra “Praça da Apoteose”.
- [ ] Totem aberto antes do deploy continua funcionando sem relogar.
- [ ] QR de mesa já impresso abre o cardápio no celular.
- [ ] Primeiro pedido do dia, ou pedido de teste cancelado em seguida, aparece no painel.

## Rollback

Acione se a contagem divergir, o backend não ficar healthy, ou login ou pedido falhar no smoke. Na VPS, em `~/snackbar`, com ordem explícita:

```bash
TAG=anterior docker compose -f docker-compose.prod.yml up -d --no-deps backend frontend
```

Não desfaz a migração: a fase 1 é compatível com o código anterior, compatibilidade que deve ser comprovada no ensaio. Restaurar o dump de `backups/` é último recurso, apenas se o banco corromper; perde os pedidos feitos após o backup.

## Registro

- Ensaio: 2026-11-30, local, executado pelo agente sob ordem do dono, com o dump da VPS guardado fora do repositório. Produção em `9dd4ffa`, imagem local `prod-9dd4ffa`. Branch em `b3fbc71`, imagem local `branch-b3fbc71`. Migrações 052–055 aplicadas (23 changesets, último `055-config-pagamento-por-unidade`), nenhum ERROR no log, health 200 em 26 s.
- Contagens do ensaio, `total antes = total depois = apoteose` nas 18 tabelas:

  | Tabela | Total | Tabela | Total |
  |---|---|---|---|
  | categorias | 11 | sessoes_trabalho | 52 |
  | produtos | 69 | movimentacoes_caixa | 11 |
  | adicionais | 13 | pagamentos | 0 |
  | produtos_adicionais | 465 | configuracao_pagamento | 1 |
  | itens_estoque | 3 | config_impressora | 1 |
  | mesas | 6 | config_animacao | 1 |
  | pedidos | 2071 | historico_conversas_chat | 0 |
  | pedidos_pendentes_mesa | 0 | cliente_favoritos | 1 |
  | contas_mesa | 0 | cliente_avaliacoes | 0 |

- Checklist §5.1:
  - Contagens DEPOIS: ok, iguais às de ANTES e todas da Apoteose.
  - `GET /api/public/unidades`: ok, só Praça da Apoteose. `/login` via `ng serve` contra o backend do ensaio aparece sem campo de unidade.
  - Token antigo sem relogar: ok, 34 rotas com 200 (pedidos, relatórios, cardápio, mesas, sessões, config). As únicas diferenças contra a produção já existiam antes da branch: `updatedAt` com a hora da consulta em pedidos e a ordem de `meiosPagamento`, que vem de um `HashSet`.
  - Pedido de mesa pelo QR: ok, cardápio da Apoteose, pedido aceito no balcão com `unidade_id` da Apoteose. SSE de status sem parâmetro: ABERTA e ping.
  - Rollback para `prod-9dd4ffa`: ok, health 200 e pedido de balcão 201 com `00000000-0000-0000-0000-000000000001`. Ao voltar para a branch, o Liquibase não reaplicou nenhum changeset.
  - Suítes e caracterização: diff da pasta `caracterizacao` contra `c16c8cb` vazio. Frontend com karma 97/97 e `ng build` ok. Backend: `mvn test` inteiro em `b3fbc71` com BUILD SUCCESS, 258 testes, 0 falhas, 0 erros e 0 ignorados.
  - Dump apagado em 2026-11-30, junto com os containers do ensaio.
- Deploy: 2026-11-30, 11:29 BRT, com a loja fechada, executado pelo agente sob ordem do dono via `.\deploy-vps.ps1 -Vps deploy@<ip>`. Produção saiu de `9dd4ffa` para `9944218`; as imagens anteriores ficaram como `:anterior`. Backup em `backups/2026-11-30_112917/snackbar_db.sql.gz`. Migrações 052–055 aplicadas (23 changesets, último `055-config-pagamento-por-unidade`), backend e frontend healthy, nenhum ERROR no log.
  - Contagens: antes iguais às do ensaio, nas 18 tabelas, porque não houve pedido desde o dump; depois `total antes = total depois = apoteose` em todas.
  - Automático: ok. `GET /api/public/unidades` retorna só Praça da Apoteose; `status-loja` ABERTA.
  - Smoke humano de cinco minutos: não feito na fase 1. O dono mandou seguir direto para a fase 2, cujo smoke da Apoteose cobre os mesmos itens.
  - Pegadinha: o `multi-unidade-contagem.sql` vindo de checkout no Windows tem CRLF e o `sed` gera `antes.sql` e `depois.sql` vazios. Rode `sed -i 's/\r$//' multi-unidade-contagem.sql` na VPS antes de separar.
- Rollback: não acionado.
