package com.snackbar.cardapio.application.usecases;

import com.snackbar.cardapio.application.dto.CopiarCardapioResponse;
import com.snackbar.cardapio.application.ports.*;
import com.snackbar.cardapio.domain.entities.Adicional;
import com.snackbar.cardapio.domain.entities.Categoria;
import com.snackbar.cardapio.domain.entities.Produto;
import com.snackbar.kernel.domain.exceptions.ConflitoException;
import com.snackbar.kernel.domain.exceptions.ValidationException;
import com.snackbar.kernel.unidade.CatalogoUnidades;
import com.snackbar.kernel.unidade.UnidadeContext;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CopiarCardapioUseCase {
    private final CategoriaRepositoryPort categorias;
    private final ProdutoRepositoryPort produtos;
    private final AdicionalRepositoryPort adicionais;
    private final ProdutoAdicionalRepositoryPort vinculos;
    private final CatalogoUnidades unidades;
    private final TransactionTemplate leitura;

    public CopiarCardapioUseCase(CategoriaRepositoryPort categorias, ProdutoRepositoryPort produtos,
            AdicionalRepositoryPort adicionais, ProdutoAdicionalRepositoryPort vinculos,
            CatalogoUnidades unidades, PlatformTransactionManager transactionManager) {
        this.categorias = categorias;
        this.produtos = produtos;
        this.adicionais = adicionais;
        this.vinculos = vinculos;
        this.unidades = unidades;
        this.leitura = new TransactionTemplate(transactionManager);
        this.leitura.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.leitura.setReadOnly(true);
    }

    @Transactional
    public CopiarCardapioResponse executar(String unidadeOrigemId) {
        if (unidades.buscarAtiva(unidadeOrigemId).isEmpty() || UnidadeContext.atual().equals(unidadeOrigemId)) {
            throw new ValidationException("Unidade de origem inválida");
        }
        // shortcut: duas cópias simultâneas para o mesmo destino podem duplicar o cardápio; lock por unidade se virar problema
        if (!produtos.buscarTodos().isEmpty() || !adicionais.buscarTodos().isEmpty()) {
            throw new ConflitoException("A unidade já tem cardápio");
        }

        // A transação externa mantém o EntityManager do destino suspenso durante a leitura da origem.
        CardapioLido origem = UnidadeContext.executarComo(unidadeOrigemId, () -> leitura.execute(status -> {
            List<Produto> lista = produtos.buscarTodos();
            Map<String, List<String>> porProduto = new HashMap<>();
            lista.forEach(produto -> porProduto.put(produto.getId(), vinculos.buscarIdsAdicionaisDoProduto(produto.getId())));
            return new CardapioLido(categorias.buscarTodas(), lista, adicionais.buscarTodos(), porProduto);
        }));

        Set<String> nomes = new HashSet<>();
        categorias.buscarTodas().forEach(categoria -> nomes.add(categoria.getNome()));
        int criadas = 0;
        for (Categoria categoria : origem.categorias()) {
            if (nomes.add(categoria.getNome())) {
                Categoria copia = Categoria.criar(categoria.getNome(), categoria.getDescricao());
                if (!categoria.estaAtiva()) copia.desativar();
                categorias.salvar(copia);
                criadas++;
            }
        }
        Map<String, String> ids = new HashMap<>();
        for (Adicional adicional : origem.adicionais()) {
            Adicional copia = Adicional.criar(adicional.getNome(), adicional.getDescricao(), adicional.getPreco(), adicional.getCategoria());
            if (!adicional.estaDisponivel()) copia.marcarComoIndisponivel();
            ids.put(adicional.getId(), adicionais.salvar(copia).getId());
        }
        for (Produto produto : origem.produtos()) {
            Produto copia = Produto.criar(produto.getNome(), produto.getDescricao(), produto.getPreco(), produto.getCategoria(), produto.getFoto());
            if (!produto.estaDisponivel()) copia.marcarComoIndisponivel();
            String id = produtos.salvar(copia).getId();
            for (String adicionalId : origem.adicionaisPorProduto().get(produto.getId())) {
                vinculos.vincular(id, ids.get(adicionalId));
            }
        }
        return new CopiarCardapioResponse(criadas, origem.produtos().size(), origem.adicionais().size());
    }

    private record CardapioLido(List<Categoria> categorias, List<Produto> produtos, List<Adicional> adicionais,
            Map<String, List<String>> adicionaisPorProduto) {}
}
