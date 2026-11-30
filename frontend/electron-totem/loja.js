'use strict';

// Loja do totem: escolhida uma vez, salva no userData e mandada ao login como ?unidade=<slug>.
const fs = require('fs');

// Sem rede na abertura, ainda da para escolher entre as lojas conhecidas.
const LOJAS_FIXAS = Object.freeze([
  { slug: 'apoteose', nome: 'Praça da Apoteose' },
  { slug: 'laureano', nome: 'Praça da Laureano' },
]);

function lerLojaSalva(arquivo) {
  try {
    const slug = JSON.parse(fs.readFileSync(arquivo, 'utf8')).unidade;
    return typeof slug === 'string' && slug ? slug : null;
  } catch {
    return null;
  }
}

function salvarLoja(arquivo, slug) {
  fs.writeFileSync(arquivo, JSON.stringify({ unidade: slug }, null, 2));
}

function urlComLoja(base, slug) {
  const url = new URL(base);
  url.searchParams.set('unidade', slug);
  return url.toString();
}

async function buscarLojas(base, fetchImpl = fetch) {
  try {
    const resposta = await fetchImpl(new URL('/api/public/unidades', base), {
      signal: AbortSignal.timeout(5000),
    });
    if (!resposta.ok) {
      return LOJAS_FIXAS;
    }
    const lojas = (await resposta.json())
      .filter(loja => typeof loja?.slug === 'string' && typeof loja?.nome === 'string')
      .map(({ slug, nome }) => ({ slug, nome }));
    return lojas.length ? lojas : LOJAS_FIXAS;
  } catch {
    return LOJAS_FIXAS;
  }
}

// Devolve o slug escolhido, ou null no Cancelar/Esc.
async function perguntarLoja(dialog, janela, lojas, atual) {
  const indiceAtual = lojas.findIndex(loja => loja.slug === atual);
  const nomeAtual = indiceAtual >= 0 ? lojas[indiceAtual].nome : atual;
  const opcoes = {
    type: 'question',
    title: 'Loja do totem',
    message: atual ? 'Trocar a loja deste totem?' : 'Qual loja é este totem?',
    detail: atual
      ? `Loja atual: ${nomeAtual}. Ao escolher, o login e o carrinho em aberto são apagados ` +
        'e o totem volta à tela de login. Use sem venda ou pagamento em andamento.'
      : 'A escolha fica salva neste computador. Para trocar depois, use Ctrl+Shift+L.',
    buttons: [...lojas.map(loja => loja.nome), 'Cancelar'],
    defaultId: Math.max(indiceAtual, 0),
    cancelId: lojas.length,
    noLink: true,
  };
  const { response } = janela
    ? await dialog.showMessageBox(janela, opcoes)
    : await dialog.showMessageBox(opcoes);
  return lojas[response]?.slug ?? null;
}

module.exports = { LOJAS_FIXAS, lerLojaSalva, salvarLoja, urlComLoja, buscarLojas, perguntarLoja };
