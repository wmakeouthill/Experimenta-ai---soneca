# Electron Totem

Electron separado para o totem de autoatendimento.

Ele carrega a rota `/autoatendimento`, roda em fullscreen por padrao, injeta um teclado virtual para telas touch e expoe uma ponte TEF mockada em `window.totemAPI`.

## Rodar em desenvolvimento

1. Suba o frontend em outra janela:

```bash
cd frontend
npm start
```

2. Rode o Electron do totem:

```bash
cd frontend/electron-totem
npm run dev
```

Por padrao, o totem abre `http://localhost:4200/autoatendimento`.

Para usar outro endereco:

```bash
set TOTEM_URL=http://localhost:8080/autoatendimento
npm run dev
```

## Variaveis uteis

- `TOTEM_URL`: URL exata carregada pelo totem. Pula a escolha da loja (veja abaixo).
- `TOTEM_FULLSCREEN_ENABLED`: `true` ou `false`.
- `TOTEM_KIOSK_ENABLED`: `true` trava mais o app para uso real.
- `TOTEM_MOBILE_EMULATION_ENABLED`: aplica user-agent mobile, bloqueia selecao de texto e permite arrastar para rolar com mouse.
- `TOTEM_VIRTUAL_KEYBOARD_ENABLED`: liga/desliga teclado virtual.

## Loja do totem (Apoteose ou Laureano)

Da versão 1.0.6 em diante, o próprio totem guarda a loja. Na primeira abertura ele pergunta “Qual
loja é este totem?”, com um botão por loja. A escolha fica em
`%APPDATA%\Experimenta ai do Soneca Totem\totem-config.json`, e o totem abre a tela de login com
essa loja já marcada no campo Unidade. Cancelar fecha o totem; ele pergunta de novo na próxima
abertura. A lista de lojas vem do site. Sem internet, aparecem a Praça da Apoteose e a Praça da
Laureano.

A loja escolhida só vale na tela de login. O usuário TOTEM loga uma vez e o login dura 365 dias. Até
lá, o totem fica na loja em que logou. Os usuários são os mesmos nas duas lojas.

**Trocar a loja (Ctrl+Shift+L).** Com um teclado ligado e sem venda ou pagamento TEF em curso:

1. Aperte **Ctrl+Shift+L**. A janela mostra a loja atual.
2. Clique na loja nova. **Cancelar** ou **Esc** não muda nada.
3. O totem apaga o login e o carrinho em aberto e volta à tela de login. Confira o campo Unidade e
   entre com o usuário TOTEM.

**Ao atualizar da 1.0.5 ou anterior.** Na primeira abertura depois de instalar, o totem pergunta a
loja uma vez. Responda a loja da máquina. O login guardado continua, então um totem já logado segue
na loja do login. Se a resposta for diferente da loja do login, use **Ctrl+Shift+L**.

### Endereço fixo (`TOTEM_URL`)

`TOTEM_URL` define o endereço exato e manda sobre a escolha. Com ela, o totem não pergunta a loja e
o **Ctrl+Shift+L** só avisa que o endereço é fixo. Ela serve para apontar o totem para outro
servidor, e para as versões até a 1.0.5, que não têm a escolha. Uma máquina que já tem a variável
segue com ela depois de atualizar; para passar a escolher pelo totem, apague a variável (abaixo).

O final `?unidade=<slug>` diz qual loja vem marcada no login. Os slugs são `apoteose` (Praça da
Apoteose) e `laureano` (Praça da Laureano), sempre em minúsculas. Sem slug, o login marca a última
loja usada naquela máquina; sem essa memória, a Praça da Apoteose. Só o slug não muda a loja de um
totem logado: para trocar, apague também o login (passo 4).

Passo a passo, na máquina do totem, com um teclado ligado e sem venda ou pagamento TEF em curso:

1. Feche o totem com **Alt+F4**. No modo quiosque não há botão de fechar. Se não fechar, use o
   Gerenciador de Tarefas (**Ctrl+Shift+Esc**) e finalize “Experimenta ai do Soneca Totem”. Se houver
   versão baixada, ela instala neste fechamento.
2. Abra o PowerShell **no mesmo usuário do Windows que roda o totem**, sem “Executar como
   administrador”. O `setx` grava a variável só para o usuário que o roda. Rode a linha da loja:

   ```powershell
   setx TOTEM_URL "https://experimentaaisoneca.app/autoatendimento?unidade=apoteose"
   setx TOTEM_URL "https://experimentaaisoneca.app/autoatendimento?unidade=laureano"
   ```

   O Windows responde “ÊXITO: o valor especificado foi salvo.”.
3. Confira o que ficou gravado:

   ```powershell
   [Environment]::GetEnvironmentVariable('TOTEM_URL', 'User')
   ```

4. Faça este passo só para trocar a máquina de loja ou para ver a tela de login. Ele apaga o login
   guardado. Com o totem fechado, rode:

   ```powershell
   Remove-Item -Recurse -Force "$env:APPDATA\Experimenta ai do Soneca Totem\Local Storage"
   ```

   Vão embora só o login e um carrinho que tenha ficado aberto. Não apague o resto da pasta. O
   `.env`, o `totem-config.json` e as `tef-confirmacoes-pendentes` ficam nela.
5. Abra o totem pelo atalho de sempre (área de trabalho ou menu Iniciar), ou reinicie o Windows. Um
   PowerShell que já estava aberto antes do `setx` não enxerga a variável. Não abra o totem por ele.
6. Confira. Se a tela de login aparecer, o campo Unidade tem de vir com a loja certa. Se vier outra
   loja, o slug está errado: volte ao passo 1. Se o totem abrir direto no cardápio, ele segue na loja
   do login anterior. Para ter certeza da loja, faça o passo 4.

Erros comuns:

- O `setx` rodou em outro usuário do Windows, ou como administrador com outra conta.
- O slug tem erro, por exemplo `Apoteose` ou `apotheose`. Não aparece erro: o login só marca a última
  loja usada, ou a Apoteose.

Para desfazer, rode a linha abaixo e reabra o totem. Na 1.0.6, ele volta a usar a loja escolhida no
totem (ou pergunta, se nenhuma foi escolhida). Até a 1.0.5, ele abre
`https://experimentaaisoneca.app/autoatendimento`, sem slug:

```powershell
[Environment]::SetEnvironmentVariable('TOTEM_URL', $null, 'User')
```

Uma alternativa ao `setx` é a linha `TOTEM_URL=...` no `.env` de
`%APPDATA%\Experimenta ai do Soneca Totem\`. Se os dois existirem, vale a variável do Windows.

## TEF (cartao presencial)

A ponte TEF fica em `window.totemAPI` (preload) e delega para um driver plugavel
resolvido no processo main (`tef/index.js`).

Selecao do driver:

- `TOTEM_TEF_DRIVER`: `mock` (default), `paygo` ou `auttar`.

### Driver mock (dev/CI)

- `TOTEM_TEF_MOCK_RESULT`: `APROVADO` (default), `NEGADO`, `TIMEOUT` ou `ERRO`.
- `TOTEM_TEF_MOCK_DELAY_MS`: atraso simulado (default 1200).
- `TOTEM_TEF_MOCK_BANDEIRA` / `TOTEM_TEF_MOCK_ULTIMOS_DIGITOS`: dados do cartao simulado.
- Retrocompatibilidade: sem `TOTEM_TEF_DRIVER`, `TOTEM_TEF_MOCK_ENABLED=false`
  responde `NAO_CONFIGURADO` (comportamento antigo).

### Driver paygo (teste/homologacao com PinPad)

Esqueleto pronto aguardando o spike do PayGo Web (mecanismo de comunicacao local).
Sem endpoint/cliente configurado, responde `NAO_CONFIGURADO`.

- `TOTEM_TEF_PAYGO_ENDPOINT`: endereco do intermediador PayGo local (obrigatoria).
- `TOTEM_TEF_PAYGO_PONTO_CAPTURA`: identificacao do ponto de captura.
- `TOTEM_TEF_PAYGO_TIMEOUT_MS`: timeout da transacao (default 90000).
- `TOTEM_TEF_PAYGO_ADQUIRENTE`: adquirente configurada no PayGo (ex.: `GETNET`).

### Driver auttar (producao Getnet)

Caminho oficial do TEF Getnet. Integra pelo **WebSocket do CTFClient** (`tipointegracao=websocket`
em `configCTFClient.xml`) — JSON puro, sem FFI, sem sidecar e sem troca de arquivos. Usa o
`WebSocket` global do Node 22, entao nao ha dependencia nova.

Fluxo de pagamento: envia a operacao do meio escolhido, e — so quando o CTF aprova (`retorno = 0`) —
envia a **confirmacao** (operacao 6). Se a confirmacao falhar, ou se a transacao cair por timeout ou
erro de comunicacao, dispara o **desfazimento total** (operacao 191), que derruba as transacoes nao
confirmadas da fase de recebimento.

Operacoes usadas (Guia Rapido de Integracao WebSocket v01.17):

| Meio | Operacao |
| --- | --- |
| `CARTAO_CREDITO` | 112 (credito a vista) |
| `CARTAO_DEBITO` | 101 |
| `CARTAO_VOUCHER` | 106 |
| `PIX` | 422 |

- `TOTEM_TEF_AUTTAR_URL`: WebSocket do CTFClient, ex.: `ws://127.0.0.1:2500` (obrigatoria).
- `TOTEM_TEF_AUTTAR_TIMEOUT_MS`: timeout da transacao (default 90000).
- `TOTEM_TEF_AUTTAR_VERSAO_AC`: versao da automacao enviada em cada requisicao (opcional).

Sem a URL, responde `NAO_CONFIGURADO`.

> **Antes do primeiro teste com o CTFClient real:** o instalador nao vem com credencial.
> `estabelecimento`, `loja` e `terminal` no `configCTFClient.xml`, mais o login/senha/CNPJ da
> operacao 801 (ou o codigo de ativacao Multi-EC), precisam vir da Auttar. Homologacao aponta para
> `201.87.167.97:1996` com `homologacao=true`, e o terminal ainda precisa ser ativado no Portal
> Auttar (TEF / Cadastro / Terminal Loja).

### CTFClient falso (dev sem kit/credencial)

```bash
node scripts/fake-ctfclient.js --porta 2500 --resultado APROVADO
```

`--resultado` aceita `APROVADO`, `NEGADO`, `CANCELADO` ou `TIMEOUT` (nao responde); `--atraso <ms>`
simula a demora do PinPad. Em outro terminal, rode o totem com `TOTEM_TEF_DRIVER=auttar` e
`TOTEM_TEF_AUTTAR_URL=ws://127.0.0.1:2500`.

### Confirmacoes pendentes (venda aprovada que o backend nao gravou)

Entre a aprovacao no CTF e o POST `confirmarCartao` o dinheiro ja saiu do cartao e o backend ainda
nao sabe de nada. Se o totem cair nesse intervalo, a venda ficaria capturada e sem registro — passou
do ponto em que o desfazimento (191) resolve.

Por isso o processo principal grava a confirmacao em
`<userData>/tef-confirmacoes-pendentes/<correlationId>.json` assim que a transacao e aprovada, e so
apaga quando o renderer avisa que o backend gravou. O arquivo tem duas partes:

```json
{
  "confirmacao": { "correlationId": "...", "aprovado": true, "nsuTef": "...", "comprovanteCliente": "..." },
  "estorno": { "correlationId": "...", "nsu": "...", "dataTransacao": "AAMMDD", "valorCentavos": 4579 }
}
```

`confirmacao` e exatamente o corpo do POST `confirmarCartao`. `estorno` sao os campos que a
operacao 128 exige — o unico caminho de volta depois que o dinheiro foi capturado.

Na abertura seguinte o totem reenvia o que sobrou; o endpoint de confirmacao e idempotente por
`correlationId`, entao reenvio repetido nao cobra de novo. Resposta 5xx ou rede fora mantem o
arquivo para a proxima abertura. Resposta 4xx e recusa definitiva: o renderer chama
`cancelarPagamentoTef` com o bloco `estorno` (operacao 128 na adquirente) e so entao baixa a
pendencia. Vale para o reenvio na abertura e para a venda ao vivo — os dois passam pelo mesmo
`confirmarComEstorno`.

Nao existe opcode de abortar transacao em curso no protocolo WebSocket: so 128 (cancelamento de
venda ja capturada) e 191 (desfazimento, antes da confirmacao). Por isso a tela `CARTAO_PROCESSANDO`
nao tem botao de cancelar — quem cancela e o cliente na propria PinPad (retorno 6) ou o timeout do
driver.

### Comprovante (via do cliente)

O CTF devolve `cupomCliente` / `cupomEstabelecimento` / `cupomReduzido` como listas de `{ "linha" }`.
O driver junta `cupomCliente` (com fallback para `cupomReduzido`) em `comprovanteCliente`, que segue
para o backend e aparece na tela de sucesso do totem. So a via do cliente e capturada: o totem nao
tem impressora nem operador para a via do estabelecimento.

### PinPad recomendado

Gertec PPC930 (padrao ABECS, USB) — serve tanto ao PayGo quanto ao Auttar/Getnet.
Alternativas: Ingenico Lane 3000, Verifone P200.

### Teste rapido no console

No console da tela do totem:

```js
await window.totemAPI.iniciarPagamentoTef({
  correlationId: 'teste-1',
  valorCentavos: 2500,
  meio: 'CARTAO_CREDITO'
});
```

## Impressao

Mesmo esquema do Electron da lanchonete, com uma diferenca: la o renderer fala com um
servidor HTTP local (`localhost:3001`); aqui vai direto por IPC, porque o totem ja tem a
ponte `window.totemAPI`. Nao ha express, CORS nem rate limit para manter.

Fluxo de um cupom:

1. renderer pede `GET /api/impressao/configuracao` (tipo da impressora e devicePath, do banco);
2. renderer pede `POST /api/impressao/cupom-fiscal/formatar` com o `pedidoId`; o backend
   devolve `dadosEscPosBase64` — o mesmo endpoint que a lanchonete usa, sem nada especifico
   de totem;
3. renderer chama `window.totemAPI.imprimir({ dadosBase64, tipoImpressora, devicePath })`;
4. `print/index.js` valida o devicePath, converte para ESC/POS e manda para a impressora.

A via do cliente do TEF pula o passo 2: o texto ja vem montado pelo CTF e o conversor aceita
conteudo cru. As duas impressoes saem em sequencia — simultaneas embaralhariam bytes no papel.

**Impressao nao e caminho de dinheiro.** Quando qualquer coisa aqui roda, a venda ja foi
aprovada pela adquirente e gravada no backend. Por isso nada em `print/index.js` nem no
`ImpressaoTotemService` lanca: impressora sem papel, sem cabo ou sem configuracao vira
`{ sucesso: false }` e o pedido continua pago. O oposto do TEF, onde falha precisa estornar.

### Codigo compartilhado com a lanchonete

`print/index.js` requer o core de impressao de `frontend/electron/` (ESC/POS, spooler do
Windows, USB direto, rede, COM) por caminho relativo. Esse core e Node puro, sem dependencia
npm — as tres deps do Electron da lanchonete sao `express` (o servidor HTTP, que o totem nao
usa) e `node-thermal-printer` + `jimp` (so o logo, que o totem ainda nao imprime).

O instalador copia esse core para `resources/print-core`. Em desenvolvimento o totem
continua lendo os mesmos arquivos diretamente de `frontend/electron/`.

Cuidado: `frontend/electron/electron/` e uma copia antiga de `core/` e `infrastructure/`, sem
o `utils/`. A raiz viva e `frontend/electron/`.

### Testes automatizados

```bash
npm test        # unit tests dos drivers (node --test, sem hardware)
npm run check   # verificacao de sintaxe
```

## Atualização do aplicativo Windows

O totem instalado por NSIS consulta `https://experimentaaisoneca.app/updates/totem/latest.yml`
ao abrir e a cada seis horas. Se houver versão maior, baixa o instalador em segundo plano.
O operador usa **Ctrl+Shift+U** com um teclado conectado para verificar ou instalar a versão
baixada. Um aviso no canto da tela mostra o progresso, e o atalho informa a versão instalada e a porcentagem. Após uma troca de versão, o app confirma a nova versão ao abrir. O atalho pede confirmação para reiniciar e instalar entre vendas, sem pagamento TEF em andamento. Se o operador não usar o atalho, a versão baixada instala automaticamente no encerramento normal diário do totem. A primeira instalação deste NSIS é manual nas máquinas antigas.

O totem carrega as telas do site. Mudanças no Angular/backend entram no deploy web normal.
Quando uma versão termina de baixar, um aviso breve mostra o número da versão. Na abertura após instalar, outro aviso confirma a versão em uso; nenhum deles oferece toque para reiniciar durante uma compra.
Quem já instalou o Totem 1.0.1 precisa usar **Ctrl+Shift+U → Reiniciar e instalar** uma vez para chegar à versão mais recente; depois disso, as versões baixadas instalam no encerramento normal.
Mudanças em `main.js`, `preload.js`, TEF ou impressão local pedem uma release Electron separada.
O procedimento de publicação e o requisito de assinatura estão em
[`../electron/README.md`](../electron/README.md). Use `-App totem` no script de publicação.

Para uma release local, aumente a versão em `package.json`, então rode (o certificado é o mesmo do balcão):

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ..\electron\build-assinado.ps1 -App totem
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ..\electron\publicar-atualizacao.ps1 -App totem -SshTarget deploy@177.153.39.90 -IdentityFile "$env:USERPROFILE\.ssh\kinghost_deploy_ed25519"
```

O instalador usa Electron 44 porque o driver Auttar depende do `WebSocket` global do Node 22+.
No app instalado, coloque as variáveis `TOTEM_*` necessárias em `.env` dentro do diretório
`userData` do Electron (`%APPDATA%\Experimenta ai do Soneca Totem\` no Windows); no desenvolvimento,
o arquivo continua em `frontend/electron-totem/.env`. Credenciais não entram no instalador.
