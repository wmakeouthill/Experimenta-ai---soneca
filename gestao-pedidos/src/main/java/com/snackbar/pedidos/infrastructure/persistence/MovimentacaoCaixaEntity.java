package com.snackbar.pedidos.infrastructure.persistence;

import com.snackbar.pedidos.domain.entities.TipoMovimentacaoCaixa;
import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "movimentacoes_caixa")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovimentacaoCaixaEntity implements Persistable<String> {
    @Id
    private String id;

    @TenantId
    @Column(name = "unidade_id", nullable = false, updatable = false, length = 36)
    private String unidadeId;
    
    @Column(nullable = false, length = 36)
    private String sessaoId;
    
    @Column(length = 36)
    private String usuarioId;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoMovimentacaoCaixa tipo;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;
    
    @Column(length = 255)
    private String descricao;
    
    @Column(nullable = false)
    private LocalDateTime dataMovimentacao;
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Transient
    @Builder.Default
    private boolean novo = true;

    @Override
    public boolean isNew() {
        return novo;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.novo = false;
    }
}

