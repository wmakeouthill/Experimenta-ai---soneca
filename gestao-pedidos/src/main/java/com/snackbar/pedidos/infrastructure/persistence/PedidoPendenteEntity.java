package com.snackbar.pedidos.infrastructure.persistence;

import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Entidade JPA para pedidos pendentes (mesa ou totem).
 * 
 * Pedidos criados por clientes via QR code (MESA) ou pelo totem (TOTEM)
 * ficam nesta tabela aguardando aceitação por um funcionário. Ao serem
 * aceitos, são convertidos para pedidos reais.
 * 
 * tipo = MESA: mesaToken, mesaId, numeroMesa preenchidos; clienteId opcional.
 * tipo = TOTEM: mesaToken, mesaId, numeroMesa, clienteId nulos; nomeCliente para chamar.
 */
@Entity
@Table(name = "pedidos_pendentes_mesa")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PedidoPendenteEntity implements Persistable<String> {

    public static final String TIPO_MESA = "MESA";
    public static final String TIPO_TOTEM = "TOTEM";

    @Id
    @Column(length = 36)
    private String id;

    @TenantId
    @Column(name = "unidade_id", nullable = false, updatable = false, length = 36)
    private String unidadeId;

    /** Origem do pedido: MESA (QR code) ou TOTEM (auto atendimento). */
    @Column(name = "tipo", nullable = false, length = 10)
    @Builder.Default
    private String tipo = TIPO_MESA;

    @Column(name = "mesa_token", length = 100)
    private String mesaToken;

    @Column(name = "mesa_id", length = 36)
    private String mesaId;

    @Column(name = "numero_mesa")
    private Integer numeroMesa;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private com.snackbar.pedidos.domain.entities.Piso piso;

    @Column(name = "cliente_id", length = 36)
    private String clienteId;

    @Column(name = "nome_cliente", nullable = false, length = 200)
    private String nomeCliente;

    @Column(name = "telefone_cliente", length = 20)
    private String telefoneCliente;

    @Column(columnDefinition = "TEXT")
    private String observacoes;

    @Column(name = "valor_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "data_hora_solicitacao", nullable = false)
    private LocalDateTime dataHoraSolicitacao;

    @Column(name = "pedido_real_id", length = 36)
    private String pedidoRealId;

    @Column(name = "aguardando_pagamento", nullable = false)
    @Builder.Default
    private boolean aguardandoPagamento = false;

    @Column(name = "pagamento_correlation_id", length = 100)
    private String pagamentoCorrelationId;

    /** Preenchido quando o funcionário rejeita: a linha sai da fila, mas o status do cliente mostra o motivo. */
    @Column(name = "rejeitado_em")
    private LocalDateTime rejeitadoEm;

    @Column(name = "motivo_rejeicao", length = 500)
    private String motivoRejeicao;

    @OneToMany(mappedBy = "pedidoPendente", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private Set<ItemPedidoPendenteEntity> itens = new HashSet<>();

    @OneToMany(mappedBy = "pedidoPendente", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private Set<MeioPagamentoPendenteEntity> meiosPagamento = new HashSet<>();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Transient
    @Builder.Default
    private boolean novo = true;

    @Override
    public boolean isNew() {
        return novo;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.novo = false;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Adiciona um item ao pedido pendente.
     */
    public void adicionarItem(ItemPedidoPendenteEntity item) {
        itens.add(item);
        item.setPedidoPendente(this);
    }

    /**
     * Adiciona um meio de pagamento ao pedido pendente.
     */
    public void adicionarMeioPagamento(MeioPagamentoPendenteEntity meioPagamento) {
        meiosPagamento.add(meioPagamento);
        meioPagamento.setPedidoPendente(this);
    }
}
