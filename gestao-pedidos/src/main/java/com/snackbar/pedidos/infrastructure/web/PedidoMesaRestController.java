package com.snackbar.pedidos.infrastructure.web;

import com.snackbar.cardapio.application.dto.AdicionalDTO;
import com.snackbar.kernel.unidade.CatalogoUnidades;
import com.snackbar.kernel.unidade.UnidadeContext;
import com.snackbar.kernel.unidade.UnidadeResumo;
import com.snackbar.pedidos.infrastructure.idempotency.IdempotencyService;
import com.snackbar.pedidos.application.dto.CriarPedidoMesaRequest;
import com.snackbar.pedidos.application.dto.MesaDTO;
import com.snackbar.pedidos.application.dto.MesaPublicaDTO;
import com.snackbar.pedidos.domain.exceptions.MesaNaoEncontradaException;
import com.snackbar.pedidos.application.dto.PedidoMesaComPixDTO;
import com.snackbar.pedidos.application.dto.PagarPedidoMesaComCartaoRequest;
import com.snackbar.pedidos.application.dto.ResultadoPagamentoCartaoDTO;
import com.snackbar.pedidos.application.dto.PedidoPendenteDTO;
import com.snackbar.pedidos.application.dto.CardapioPublicoDTO;
import com.snackbar.pedidos.application.dto.ClientePublicoDTO;
import com.snackbar.pedidos.application.dto.CadastrarClienteRequest;
import com.snackbar.pedidos.application.dto.ProdutoPopularDTO;
import com.snackbar.pedidos.application.dto.StatusPedidoClienteDTO;
import com.snackbar.pedidos.application.usecases.BuscarMesaPorTokenUseCase;
import com.snackbar.pedidos.application.usecases.CriarPedidoMesaComPixUseCase;
import com.snackbar.pedidos.application.usecases.PagarPedidoMesaComCartaoUseCase;
import com.snackbar.pedidos.application.usecases.CriarPedidoMesaUseCase;
import com.snackbar.pedidos.application.usecases.BuscarCardapioPublicoUseCase;
import com.snackbar.pedidos.application.usecases.BuscarProdutosPopularesUseCase;
import com.snackbar.pedidos.application.usecases.BuscarStatusPedidoClienteUseCase;
import com.snackbar.pedidos.application.ports.CardapioServicePort;
import com.snackbar.pedidos.application.ports.ClienteGatewayPort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller REST público para pedidos via mesa (QR Code).
 * Este controller não requer autenticação, pois é acessado pelo cliente via QR
 * code.
 * 
 * FLUXO:
 * 1. Cliente escaneia QR code → valida mesa
 * 2. Cliente se identifica pelo telefone
 * 3. Cliente faz pedido → vai para FILA DE PENDENTES
 * 4. Funcionário aceita o pedido → cria pedido real (via
 * FilaPedidosMesaController)
 * 
 * Suporta idempotência via header X-Idempotency-Key para evitar
 * criação de pedidos duplicados.
 */
@RestController
@RequestMapping("/api/public/mesa")
@RequiredArgsConstructor
public class PedidoMesaRestController {

    private final BuscarMesaPorTokenUseCase buscarMesaPorTokenUseCase;
    private final CriarPedidoMesaUseCase criarPedidoMesaUseCase;
    private final CriarPedidoMesaComPixUseCase criarPedidoMesaComPixUseCase;
    private final PagarPedidoMesaComCartaoUseCase pagarPedidoMesaComCartaoUseCase;
    private final BuscarCardapioPublicoUseCase buscarCardapioPublicoUseCase;
    private final BuscarProdutosPopularesUseCase buscarProdutosPopularesUseCase;
    private final BuscarStatusPedidoClienteUseCase buscarStatusPedidoClienteUseCase;
    private final ClienteGatewayPort clienteGateway;
    private final CardapioServicePort cardapioService;
    private final IdempotencyService idempotencyService;
    private final CatalogoUnidades catalogo;

    /**
     * Valida o token da mesa e retorna os dados da mesa.
     * Endpoint público acessado quando cliente escaneia QR code.
     */
    @GetMapping("/{token}")
    public ResponseEntity<MesaPublicaDTO> validarMesa(@NonNull @PathVariable String token) {
        MesaDTO mesa = buscarMesaPorTokenUseCase.executar(token);
        UnidadeResumo unidade = catalogo.buscarAtiva(UnidadeContext.atual())
                .orElseThrow(() -> MesaNaoEncontradaException.porToken(token));
        return ResponseEntity.ok(new MesaPublicaDTO(mesa, unidade.id(), unidade.nome()));
    }

    /**
     * Retorna o cardápio público para a mesa.
     * Contém categorias ativas e produtos disponíveis.
     */
    @GetMapping("/{token}/cardapio")
    public ResponseEntity<CardapioPublicoDTO> buscarCardapio(@NonNull @PathVariable String token) {
        // Primeiro valida se a mesa existe e está ativa
        buscarMesaPorTokenUseCase.executar(token);
        CardapioPublicoDTO cardapio = buscarCardapioPublicoUseCase.executar();
        return ResponseEntity.ok(cardapio);
    }

    /**
     * Adicionais disponíveis de um produto, para o cliente montar o item.
     * A rota autenticada /api/produtos/{id}/adicionais dava 401 no celular do cliente.
     */
    @GetMapping("/{token}/produtos/{produtoId}/adicionais")
    public ResponseEntity<List<AdicionalDTO>> listarAdicionaisDoProduto(
            @NonNull @PathVariable String token,
            @NonNull @PathVariable String produtoId) {
        buscarMesaPorTokenUseCase.executar(token);
        return ResponseEntity.ok(cardapioService.listarAdicionaisDisponiveisDoProduto(produtoId));
    }

    /**
     * Busca cliente por telefone.
     * Retorna 404 se cliente não encontrado (para redirecionar para cadastro).
     */
    @GetMapping("/{token}/cliente/{telefone}")
    public ResponseEntity<ClientePublicoDTO> buscarClientePorTelefone(
            @NonNull @PathVariable String token,
            @NonNull @PathVariable String telefone) {
        // Valida se a mesa existe
        buscarMesaPorTokenUseCase.executar(token);

        return clienteGateway.buscarPorTelefone(telefone)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Cadastra novo cliente via mesa.
     * Endpoint público para auto-cadastro do cliente.
     */
    @PostMapping("/{token}/cliente")
    public ResponseEntity<ClientePublicoDTO> cadastrarCliente(
            @NonNull @PathVariable String token,
            @Valid @RequestBody CadastrarClienteRequest request) {
        // Valida se a mesa existe
        buscarMesaPorTokenUseCase.executar(token);

        // Verifica se já existe cliente com este telefone
        var clienteExistente = clienteGateway.buscarPorTelefone(request.getTelefone());
        if (clienteExistente.isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        ClientePublicoDTO novoCliente = clienteGateway.cadastrar(
                request.getNome(), request.getTelefone(), request.getSenha());
        return ResponseEntity.status(HttpStatus.CREATED).body(novoCliente);
    }

    /**
     * Cria um pedido via mesa (QR Code).
     * O pedido vai para uma fila de pendentes e aguarda aceitação de um
     * funcionário.
     * Endpoint público que não requer autenticação.
     * 
     * Suporta idempotência via header X-Idempotency-Key para evitar
     * criação de pedidos duplicados em caso de retry.
     * 
     * @param request        Dados do pedido
     * @param idempotencyKey Chave de idempotência opcional
     * @return PedidoPendenteDTO com os dados do pedido na fila
     */
    @PostMapping("/pedido")
    public ResponseEntity<PedidoPendenteDTO> criarPedido(
            @Valid @RequestBody CriarPedidoMesaRequest request,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey) {

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            return idempotencyService.executeIdempotent(
                    idempotencyKey,
                    "POST /api/public/mesa/pedido",
                    () -> criarPedidoMesaUseCase.executar(request.mesaToken(), request),
                    PedidoPendenteDTO.class);
        }

        PedidoPendenteDTO pedidoPendente = criarPedidoMesaUseCase.executar(request.mesaToken(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoPendente);
    }

    /**
     * Cria um pedido-mesa PRE_PAGO com cobranca PIX. O pedido fica oculto ate a
     * aprovacao do pagamento. Retorna os dados do QR Code para o cliente pagar.
     */
    @PostMapping("/pedido/pix")
    public ResponseEntity<PedidoMesaComPixDTO> criarPedidoComPix(
            @Valid @RequestBody CriarPedidoMesaRequest request,
            @RequestHeader("X-Correlation-Id") String correlationId) {
        PedidoMesaComPixDTO resposta = criarPedidoMesaComPixUseCase.executar(correlationId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    /**
     * Paga um pedido-mesa PRE_PAGO com cartao digital de forma sincrona.
     */
    @PostMapping("/pedido/cartao")
    public ResponseEntity<ResultadoPagamentoCartaoDTO> pagarComCartao(
            @Valid @RequestBody PagarPedidoMesaComCartaoRequest request,
            @RequestHeader("X-Correlation-Id") String correlationId) {
        ResultadoPagamentoCartaoDTO resposta = pagarPedidoMesaComCartaoUseCase.executar(correlationId, request);
        HttpStatus status = resposta.aprovado() ? HttpStatus.CREATED : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(status).body(resposta);
    }

    /**
     * Busca o status de um pedido do cliente.
     * Retorna o status atual do pedido (na fila ou já aceito).
     * Endpoint público para polling do cliente.
     */
    @GetMapping("/pedido/{pedidoId}/status")
    public ResponseEntity<StatusPedidoClienteDTO> buscarStatusPedido(@NonNull @PathVariable String pedidoId) {
        return buscarStatusPedidoClienteUseCase.executar(pedidoId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Retorna os produtos mais pedidos.
     * Baseado na quantidade de vezes que o produto aparece em pedidos.
     */
    @GetMapping("/{token}/produtos/mais-pedidos")
    public ResponseEntity<List<ProdutoPopularDTO>> buscarMaisPedidos(
            @NonNull @PathVariable String token,
            @RequestParam(defaultValue = "8") int limite) {
        buscarMesaPorTokenUseCase.executar(token);
        List<ProdutoPopularDTO> produtos = buscarProdutosPopularesUseCase.buscarMaisPedidos(limite);
        return ResponseEntity.ok(produtos);
    }

    /**
     * Retorna os produtos mais pedidos por um cliente específico.
     * Baseado no histórico de pedidos do cliente.
     */
    @GetMapping("/{token}/produtos/mais-pedidos-cliente/{clienteId}")
    public ResponseEntity<List<ProdutoPopularDTO>> buscarMaisPedidosCliente(
            @NonNull @PathVariable String token,
            @NonNull @PathVariable String clienteId,
            @RequestParam(defaultValue = "8") int limite) {
        buscarMesaPorTokenUseCase.executar(token);
        List<ProdutoPopularDTO> produtos = buscarProdutosPopularesUseCase.buscarMaisPedidosPorCliente(clienteId,
                limite);
        return ResponseEntity.ok(produtos);
    }

    /**
     * Retorna os produtos mais bem avaliados.
     * Baseado na média de avaliações dos clientes.
     */
    @GetMapping("/{token}/produtos/bem-avaliados")
    public ResponseEntity<List<ProdutoPopularDTO>> buscarBemAvaliados(
            @NonNull @PathVariable String token,
            @RequestParam(defaultValue = "8") int limite) {
        buscarMesaPorTokenUseCase.executar(token);
        List<ProdutoPopularDTO> produtos = buscarProdutosPopularesUseCase.buscarBemAvaliados(limite);
        return ResponseEntity.ok(produtos);
    }

    /**
     * Retorna os produtos mais favoritados.
     * Baseado na quantidade de clientes que favoritaram cada produto.
     */
    @GetMapping("/{token}/produtos/mais-favoritados")
    public ResponseEntity<List<ProdutoPopularDTO>> buscarMaisFavoritados(
            @NonNull @PathVariable String token,
            @RequestParam(defaultValue = "20") int limite) {
        buscarMesaPorTokenUseCase.executar(token);
        List<ProdutoPopularDTO> produtos = buscarProdutosPopularesUseCase.buscarMaisFavoritados(limite);
        return ResponseEntity.ok(produtos);
    }
}
