# Liberação multi-unidade — fase 2

Comandos na VPS, push e deploy exigem ordem explícita do dono para cada passo. A Apoteose fica fechada. A Laureano ainda não abriu. Preserve os dados reais: dump e resultados ficam em local restrito, fora do repositório. Nunca registre credenciais, tokens ou dados de clientes.

O deploy web atualiza balcão e totem. Não há build novo do Electron. A escolha da loja no totem vem depois, no Electron 1.0.6, em release separada.

## Riscos

- **Pedido ou pagamento na loja errada.** Um totem logado na outra loja, ou um QR impresso com o login errado. Defesas: a loja gravada no totem das duas máquinas (Electron 1.0.6, ou o slug na `TOTEM_URL`); o QR conferido no celular antes de ir para a mesa; os testes da 2C.
- **Sem volta para antes da feature.** A `057` tira o `DEFAULT` de `unidade_id`. O rollback vai só até a imagem da fase 1. Anote a tag dela no Registro antes do deploy.
- **O login da Apoteose muda.** O campo Unidade aparece. Avise a equipe antes. O aparelho lembra a última loja usada (`ultimaUnidade`).
- **PIX da Laureano.** A confirmação vai para a loja do pagamento (2C.3). Os meios só ligam depois do pedido de teste.

## Ensaio

Execute com 2A–2C verdes, sob ordem explícita. O dump já vem com 052–055. Os comandos locais usam Bash. Na VPS, em `~/snackbar`:

```bash
bash ./deploy-vps.sh backup
```

O backup é `backups/<data>/<DB_NAME>.sql.gz` (por exemplo, `snackbar_db.sql.gz`). Copie-o para uma pasta restrita fora do repositório:

```bash
scp 'deploy@<ip>:~/snackbar/backups/<data>/snackbar_db.sql.gz' '<pasta-fora-do-repositorio>/snackbar_db.sql.gz'
```

Configure no ambiente `MYSQL_ROOT_PASSWORD` com senha descartável, `JWT_SECRET` com valor descartável, `DB_PASSWORD` igual à senha descartável e `DUMP` com o caminho do arquivo copiado, sem imprimir seus valores. Use o mesmo `JWT_SECRET` nas duas imagens. Nunca use a chave de produção. Garanta que a porta 3307 esteja livre.

```bash
docker run -d --name ensaio-mysql -e MYSQL_ROOT_PASSWORD -e MYSQL_DATABASE=snackbar_ensaio -p 127.0.0.1:3307:3306 mysql:8.0
docker exec ensaio-mysql sh -c 'until mysqladmin ping -h 127.0.0.1 -uroot -p"$MYSQL_ROOT_PASSWORD" --silent; do sleep 2; done'
gunzip -c "$DUMP" | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
```

1. Contagem `-- DEPOIS` antes de migrar. Na raiz do repositório. Guarde no Registro: `total = apoteose` nas 18 tabelas.

   ```bash
   sed -n '/^-- DEPOIS$/,$p' docs/runbooks/multi-unidade-contagem.sql | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
   ```

2. Migrar. Defina `DB_URL='jdbc:mysql://host.docker.internal:3307/snackbar_ensaio'`, `DB_USERNAME=root` e `JWT_SECRET` no ambiente. Suba a imagem da branch. O log mostra 056 e 057 aplicadas, e o backend sobe.

   ```bash
   docker run -d --name ensaio-backend -p 127.0.0.1:8080:8080 --add-host host.docker.internal:host-gateway -e DB_URL -e DB_USERNAME -e DB_PASSWORD -e JWT_SECRET '<imagem-backend-da-branch>'
   docker logs ensaio-backend
   ```

3. Conferências do banco, as da seção Deploy. O “antes” é o passo 1. Esperado: 2, 18 e 0.

   ```bash
   printf '%s\n' "SELECT COUNT(*) FROM DATABASECHANGELOG WHERE id LIKE '%056-%';" | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
   printf '%s\n' "SELECT COUNT(*) FROM DATABASECHANGELOG WHERE id LIKE '%057-drop-default-%';" | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
   printf '%s\n' "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND column_name = 'unidade_id' AND column_default IS NOT NULL;" | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
   sed -n '/^-- DEPOIS$/,$p' docs/runbooks/multi-unidade-contagem.sql | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
   ```

   Nas outras 17 tabelas, `total = apoteose`, com os números iguais aos do “antes”. Em `configuracao_pagamento`, `total = apoteose + 1`: a linha nova é a da Laureano.

4. Ensaiar a implantação. Com `ng serve` da branch apontado para o backend do ensaio:

   - [ ] `GET /api/public/unidades` retorna Praça da Apoteose e Praça da Laureano. `/login` mostra o campo Unidade.

     ```bash
     curl --fail http://localhost:8080/api/public/unidades
     ```

   - [ ] Admin na Laureano. “Copiar cardápio” da Apoteose retorna 201. O número da Laureano fica igual ao da Apoteose em `produtos` e em `adicionais`. Em `categorias` também, salvo nome repetido na origem.

     ```bash
     printf '%s\n' 'SELECT unidade_id, COUNT(*) FROM produtos GROUP BY unidade_id;' | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
     printf '%s\n' 'SELECT unidade_id, COUNT(*) FROM adicionais GROUP BY unidade_id;' | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
     printf '%s\n' 'SELECT unidade_id, COUNT(*) FROM categorias GROUP BY unidade_id;' | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
     ```

   - [ ] Cadastre uma mesa na Laureano. Pegue o `qr_code_token` sem registrá-lo. Abra `/pedido-mesa/<token>`. O cardápio é o da Laureano, com os preços dela.
   - [ ] Abra uma sessão na Laureano e faça um pedido no balcão. Ele aparece só no painel da Laureano. O `unidade_id` é `00000000-0000-0000-0000-000000000002`.

     ```bash
     printf '%s\n' 'SELECT unidade_id FROM pedidos ORDER BY data_pedido DESC LIMIT 1;' | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
     ```

5. Ensaiar o rollback. Pare a branch e suba a imagem da fase 1 que está em produção, sobre o banco já migrado. A tag é `<tag da fase 1>`. A imagem de antes da feature não entra neste passo: ela não grava `unidade_id`.

   ```bash
   docker rm -f ensaio-backend
   docker run -d --name ensaio-backend -p 127.0.0.1:8080:8080 --add-host host.docker.internal:host-gateway -e DB_URL -e DB_USERNAME -e DB_PASSWORD -e JWT_SECRET 'ghcr.io/<organização>/snackbar-backend:<tag da fase 1>'
   docker logs ensaio-backend
   printf '%s\n' "UPDATE unidades SET ativa = FALSE WHERE id = '00000000-0000-0000-0000-000000000002';" | docker exec -i ensaio-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" snackbar_ensaio'
   ```

   - [ ] `GET /api/public/unidades` retorna só a Apoteose.
   - [ ] O QR da mesa do passo 4 dá 404 em `GET /api/public/mesa/<token>`, e a página mostra “Mesa não encontrada ou indisponível”. O pedido por ele não entra: 404 sem `X-Unidade` e 400 com o id da Laureano. O `GET /api/public/mesa/<token>/cardapio` continua 200, porque a rota da mesa resolve a unidade pelo token e só expõe o cardápio público.
   - [ ] Um pedido de balcão na Apoteose retorna 2xx. O `unidade_id` é `00000000-0000-0000-0000-000000000001`. Isso prova que a fase 1 grava a coluna sem o `DEFAULT`.

6. Ao terminar, remova os containers com os volumes, que guardam os dados reais, e apague o dump local, após conferir que `DUMP` aponta para a cópia fora do repositório. Registre a data e “dump apagado”.

   ```bash
   docker rm -f -v ensaio-backend ensaio-mysql
   rm -- "$DUMP"
   ```

Pare aqui. O push, o deploy e a implantação só seguem com ordem explícita do dono, cada um.

## Deploy

Pré-requisitos:

- o Registro da fase 1 completo, sem incidente aberto;
- o Ensaio da fase 2 registrado;
- a suíte da 2C.3 Step 3 verde no commit que vai subir (`mvn test -Dskip.frontend.build=true` na raiz, BUILD SUCCESS);
- a imagem `ghcr.io/<organização>/snackbar-backend:<tag da fase 1>` existe no registry. Confira antes do deploy com `docker manifest inspect ghcr.io/<organização>/snackbar-backend:<tag da fase 1>`. Ela é o único alvo de rollback depois da 057.

Janela: a Apoteose fechada. A Laureano ainda não abriu. A atualização reinicia o backend, e um pedido em voo pode falhar. A `057` só tira o `DEFAULT`. No MySQL 8 isso muda metadado e não reescreve tabela. A janela é a mesma da fase 1.

Na VPS, em `~/snackbar`, use `DB_ROOT_PASSWORD` e `DB_NAME` já carregados no ambiente, sem imprimir valores. Primeiro veja a tag em uso. Ela é a da fase 1. Anote no Registro: é o alvo do rollback (`<tag da fase 1>`).

```bash
docker compose -f docker-compose.prod.yml images backend frontend
```

Disponibilize uma cópia de `docs/runbooks/multi-unidade-contagem.sql` na VPS. Rode só a consulta `-- DEPOIS` e guarde no Registro como “antes”.

```bash
sed -n '/^-- DEPOIS$/,$p' multi-unidade-contagem.sql > depois.sql
docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}" < depois.sql
```

Na máquina de deploy, com ordem explícita, suba a 2A e a 2B no mesmo commit:

```powershell
.\deploy-vps.ps1 -Vps deploy@<ip>
```

O script builda e publica as imagens, marca as atuais como `:anterior`, executa `bash ./deploy-vps.sh backup` e `bash ./deploy-vps.sh atualizar`, e verifica o health.

Conferências no banco. Esperado: 2, 18 e 0. Os changesets da 056 são `056-insert-unidade-laureano` e `056-config-pagamento-laureano`. A 057 tem um `057-drop-default-` por tabela com `unidade_id`.

```bash
printf '%s\n' "SELECT COUNT(*) FROM DATABASECHANGELOG WHERE id LIKE '%056-%';" | docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}"
printf '%s\n' "SELECT COUNT(*) FROM DATABASECHANGELOG WHERE id LIKE '%057-drop-default-%';" | docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}"
printf '%s\n' "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND column_name = 'unidade_id' AND column_default IS NOT NULL;" | docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}"
docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}" < depois.sql
```

Nas outras 17 tabelas, `total = apoteose`, com os números iguais aos do “antes”. Em `configuracao_pagamento`, `total = apoteose + 1`: a linha nova é a da Laureano.

Smoke da Apoteose, cinco minutos:

- [ ] No balcão, o login mostra o campo Unidade com “Praça da Apoteose”, e o cabeçalho também.
- [ ] O totem aberto antes do deploy segue sem relogar.
- [ ] Um QR de mesa impresso abre o cardápio da Apoteose.
- [ ] Os relatórios abrem na Apoteose, e “Todas” mostra o mesmo total, com a Laureano vazia.
- [ ] Um pedido de teste, cancelado em seguida, aparece só no painel da Apoteose.

Totem da Apoteose. Hoje ele não precisa de nada. Ele está logado na Apoteose e só pede login de novo quando o login de 365 dias vence ou o usuário TOTEM é desativado. Com o Electron 1.0.6, na primeira abertura depois de atualizar, ele pergunta a loja uma vez: responda “Praça da Apoteose”. O login segue o mesmo. Isso garante que um relogin não caia na Laureano. Detalhes na seção “Loja do totem” em `frontend/electron-totem/README.md`.

## Implantação da Laureano

Quem faz é o admin, pela tela. Pode ser em outro dia, antes da abertura.

1. Login de admin em “Praça da Laureano”. O cabeçalho mostra ela.
2. Cardápio. “Copiar cardápio” da Apoteose. O toast conta categorias, produtos e adicionais. Um 409 quer dizer que a Laureano já tem produto. Confira o que existe antes de apagar qualquer coisa.
3. Ajustes. Preços. O que a Laureano não vende fica indisponível. O estoque é lançado à mão, porque a cópia não o traz.
4. Impressora. Administração → Impressora, com o nome “Praça da Laureano”. Sem isso, o cupom sai com o padrão.
5. Pagamentos. A loja começa com tudo desligado e pré-pago. Para o teste, o modo mesa fica pós-pago e os meios ficam desligados.
6. Mesas. Cadastre e imprima os QR com o login na Laureano. O número pode repetir o da Apoteose. Um QR no celular abre o cardápio com “Praça da Laureano”.
7. Máquinas.
   - Balcão: o operador escolhe “Praça da Laureano” no login.
   - Totem, com o Electron 1.0.6: numa máquina nova, escolha “Praça da Laureano” na pergunta da primeira abertura. Numa máquina já usada na Apoteose, aperte Ctrl+Shift+L e escolha “Praça da Laureano”; isso apaga o login dela. Antes de entrar, o campo Unidade tem de vir com “Praça da Laureano”. Detalhes, e o caminho pela `TOTEM_URL`, na seção “Loja do totem” em `frontend/electron-totem/README.md`.

   - Toda máquina da Apoteose usada nesta implantação (passos 1 a 6) fica lembrando a Laureano (`ultimaUnidade`). Nela, faça logout e um login em “Praça da Apoteose” antes de devolvê-la ao balcão.
   - O TEF da máquina segue o `frontend/electron-totem/README.md`.
8. Pedido de teste, num dia antes da abertura. A sessão volta a 1 no dia seguinte. Abra uma sessão na Laureano. Faça um pedido no balcão, um de mesa pelo QR e um no totem, em dinheiro. Os três aparecem no painel da Laureano e não no da Apoteose. O cupom sai na impressora da Laureano. Cancele os pedidos e finalize a sessão.
9. Pagamentos de verdade. Ligue os meios como estão na Apoteose. A conta e o CNPJ são os mesmos. Não há cadastro novo no gateway: a confirmação acha a loja pelo `txid` (2C.3). Se o dono quiser testar o PIX com dinheiro real, use um produto barato e confira que o pedido cai na fila da Laureano.

## Rollback

Acione se uma migração falhar ou o backend não ficar healthy, se uma conferência da seção Deploy divergir, se o smoke da Apoteose falhar, ou se um pedido aparecer na loja errada.

O rollback depois da `057` volta para a imagem da fase 1. Nunca volta para uma imagem anterior à feature. Essa imagem não grava `unidade_id` e quebra com o `DEFAULT` já removido.

Na VPS, em `~/snackbar`, com ordem explícita, nesta ordem:

1. Imagem. Use a `<tag da fase 1>` anotada no Registro antes do deploy.

   ```bash
   TAG=<tag da fase 1> docker compose -f docker-compose.prod.yml up -d --no-deps backend frontend
   ```

   Use `TAG=anterior` só se o `deploy-vps.ps1` rodou uma vez desde a fase 1. Uma segunda execução do script troca o `:anterior`. A imagem de antes da feature não serve.

2. Desative a Laureano e deslogue as máquinas dela. A imagem da fase 1, com a Laureano ativa, ainda mostra o campo Unidade. Ela não trata config ausente nem cópia de cardápio.

   ```bash
   printf '%s\n' "UPDATE unidades SET ativa = FALSE WHERE id = '00000000-0000-0000-0000-000000000002';" | docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}"
   ```

   - O login da Apoteose volta a não ter o campo Unidade.
   - Os dados da Laureano ficam guardados.
   - Os QR dela abrem “Mesa não encontrada ou indisponível” e não aceitam pedido.

3. A `056` e a `057` ficam no banco. A imagem da fase 1 grava a coluna, e o ensaio prova isso.

Para voltar depois, suba o conserto e reative a Laureano:

```bash
printf '%s\n' "UPDATE unidades SET ativa = TRUE WHERE id = '00000000-0000-0000-0000-000000000002';" | docker exec -i snackbar-mysql mysql -uroot -p"${DB_ROOT_PASSWORD}" "${DB_NAME}"
```

Restaurar o dump de `backups/` é o último recurso, só se o banco corromper. Ele perde os pedidos das duas lojas feitos depois do backup.

## Registro

A 2D.2, o deploy e a implantação preenchem esta seção.

- Ensaio: 2026-11-30, local, executado pelo agente sob ordem do dono, com um dump novo da VPS (`mysqldump --single-transaction`, só leitura) guardado fora do repositório. Produção ainda na `051`. O banco passou pela imagem da fase 1, `branch-b3fbc71` (local), que aplicou 052–055 (23 changesets). Imagem da branch `branch-139f554`, com o código do `HEAD` `5297309`; depois dela só mudou documentação. `<tag da fase 1>` do ensaio: `branch-b3fbc71`.
- Contagens antes de migrar: `total = apoteose` nas 18 tabelas, iguais às do Registro da fase 1 (2071 pedidos).
- Conferências do banco: 056 = 2, 057 = 18, `column_default` = 0, nenhum ERROR no log. Contagem depois: 17 tabelas iguais e só da Apoteose; `configuracao_pagamento` com 2 linhas, 1 de cada unidade, criada pela 056.
- Implantação ensaiada: `GET /api/public/unidades` com as duas lojas e `/login` com o campo Unidade, sem erro no console. Cópia do cardápio 201 (11 categorias, 69 produtos, 13 adicionais), mesmas contagens nas duas unidades. Preço editado na Laureano sem mudar o da Apoteose. Mesa nova da Laureano com o cardápio dela (69 produtos, nenhum da Apoteose). Sessão aberta, pedido de balcão 201, visível só no painel da Laureano, com `unidade_id` `00000000-0000-0000-0000-000000000002`.
- Rollback ensaiado com a imagem da fase 1 e a Laureano inativa: nenhum changeset novo; `GET /api/public/unidades` só com a Apoteose; o QR da Laureano dá 404 na mesa, e o pedido por ele dá 404 sem header e 400 com `X-Unidade`, sem pendente criado; o JSON do cardápio dela segue 200. Pedido de balcão na Apoteose 201 com `00000000-0000-0000-0000-000000000001`. A imagem da branch com a Laureano inativa responde igual, sem changeset novo.
- Dump apagado em 2026-11-30, junto com os containers e volumes do ensaio.
- Deploy: 2026-11-30, 11:49 BRT, com a loja fechada, executado pelo agente sob ordem do dono via `.\deploy-vps.ps1 -Vps deploy@<ip>`. Produção saiu de `9944218` para `0924b0c`, com `mvn test` verde no merge (281 testes). `<tag da fase 1>` anotada antes do deploy: `9944218` (backend `14a96c53d4f4`, frontend `cac406100597`, hoje também `:anterior` na VPS; as duas imagens conferidas no GHCR). Backup em `backups/2026-11-30_114933/snackbar_db.sql.gz`. Backend e frontend healthy, nenhum ERROR no log.
  - Banco: 056 = 2, 057 = 18, `column_default` = 0; `unidades` com `apoteose` e `laureano`, as duas ativas.
  - Contagens: antes iguais às do Registro da fase 1, nas 18 tabelas, todas só da Apoteose. Depois, as 17 tabelas iguais e só da Apoteose; `configuracao_pagamento` com 2 linhas (1 da Apoteose).
  - Automático: ok. `GET /api/public/unidades` com as duas lojas; `status-loja` ABERTA na Apoteose e FECHADA na Laureano; `/login/` e `/autoatendimento?unidade=apoteose` 200.
  - Smoke humano da Apoteose: **pendente**. A loja do totem da Apoteose também segue **pendente**: 1.0.6 instalada e “Praça da Apoteose” respondida na primeira abertura.
- Electron Totem 1.0.6, com a escolha da loja e o Ctrl+Shift+L: publicado em 2026-11-30, 12:14 BRT, pelo agente sob ordem do dono, a partir de `e209bdd`. O build foi assinado com o mesmo certificado das versões anteriores, e o `loja.js` foi conferido no `app.asar`. O feed `updates/totem/latest.yml` saiu de 1.0.5 para 1.0.6. Pelo HTTPS, o instalador e o blockmap respondem 200, com o mesmo tamanho do build local. Instalação nos totens: **pendente**.
  - Balcão: segue na 1.0.7, com feed de 2026-10-01. O Electron do balcão não muda desde `058ed4f`, e a fase 2 chegou a ele pelo deploy web. Não há release nova.
- Implantação da Laureano: data, responsável, cardápio, impressora, mesas, máquinas, pedido de teste, meios: **pendente**.
- Rollback, se houver: motivo, horário, imagem usada e resultado: **pendente**.
