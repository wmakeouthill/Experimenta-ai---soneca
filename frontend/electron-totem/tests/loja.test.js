'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');

const {
  LOJAS_FIXAS,
  lerLojaSalva,
  salvarLoja,
  urlComLoja,
  buscarLojas,
  perguntarLoja,
} = require('../loja');

const BASE = 'https://experimentaaisoneca.app/autoatendimento';

function arquivoTemporario() {
  return path.join(fs.mkdtempSync(path.join(os.tmpdir(), 'totem-loja-')), 'totem-config.json');
}

function respostaJson(corpo, ok = true) {
  return async () => ({ ok, json: async () => corpo });
}

test('sem arquivo ou com JSON quebrado, nao ha loja salva', () => {
  const arquivo = arquivoTemporario();
  assert.equal(lerLojaSalva(arquivo), null);
  fs.writeFileSync(arquivo, '{quebrado');
  assert.equal(lerLojaSalva(arquivo), null);
  fs.writeFileSync(arquivo, JSON.stringify({ unidade: '' }));
  assert.equal(lerLojaSalva(arquivo), null);
});

test('salvar e ler a loja devolve o mesmo slug', () => {
  const arquivo = arquivoTemporario();
  salvarLoja(arquivo, 'laureano');
  assert.equal(lerLojaSalva(arquivo), 'laureano');
});

test('urlComLoja poe o slug e troca um slug antigo', () => {
  assert.equal(urlComLoja(BASE, 'laureano'), `${BASE}?unidade=laureano`);
  assert.equal(urlComLoja(`${BASE}?unidade=apoteose`, 'laureano'), `${BASE}?unidade=laureano`);
});

test('buscarLojas usa a lista da API', async () => {
  let chamada;
  const lojas = await buscarLojas(BASE, async (url, opcoes) => {
    chamada = { url: String(url), opcoes };
    return respostaJson([
      { id: '1', slug: 'apoteose', nome: 'Praça da Apoteose' },
      { id: '3', slug: 'nova', nome: 'Loja Nova' },
    ])();
  });
  assert.equal(chamada.url, 'https://experimentaaisoneca.app/api/public/unidades');
  assert.ok(chamada.opcoes.signal);
  assert.deepEqual(lojas, [
    { slug: 'apoteose', nome: 'Praça da Apoteose' },
    { slug: 'nova', nome: 'Loja Nova' },
  ]);
});

test('buscarLojas cai na lista fixa sem rede, com erro HTTP ou lista vazia', async () => {
  assert.equal(await buscarLojas(BASE, async () => { throw new Error('offline'); }), LOJAS_FIXAS);
  assert.equal(await buscarLojas(BASE, respostaJson([], true)), LOJAS_FIXAS);
  assert.equal(await buscarLojas(BASE, respostaJson([{ slug: 'x', nome: 'X' }], false)), LOJAS_FIXAS);
  assert.equal(await buscarLojas(BASE, respostaJson({ erro: 'x' })), LOJAS_FIXAS);
});

test('perguntarLoja devolve o slug do botao e null no Cancelar', async () => {
  let opcoesVistas;
  const dialogo = resposta => ({
    showMessageBox: async (...args) => {
      opcoesVistas = args.at(-1);
      return { response: resposta };
    },
  });

  assert.equal(await perguntarLoja(dialogo(1), null, LOJAS_FIXAS, null), 'laureano');
  assert.deepEqual(opcoesVistas.buttons, ['Praça da Apoteose', 'Praça da Laureano', 'Cancelar']);
  assert.equal(opcoesVistas.cancelId, 2);

  assert.equal(await perguntarLoja(dialogo(2), null, LOJAS_FIXAS, 'laureano'), null);
  assert.equal(opcoesVistas.defaultId, 1);
  assert.match(opcoesVistas.detail, /Praça da Laureano/);
});
