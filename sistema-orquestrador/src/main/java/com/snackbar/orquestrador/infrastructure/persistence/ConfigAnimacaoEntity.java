package com.snackbar.orquestrador.infrastructure.persistence;

import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.time.LocalDateTime;

@Entity
@Table(name = "config_animacao")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigAnimacaoEntity implements Persistable<String> {
    @Id
    @Column(length = 36)
    private String id;

    @TenantId
    @Column(name = "unidade_id", nullable = false, updatable = false, length = 36)
    private String unidadeId;
    
    @Column(name = "animacao_ativada", nullable = false)
    private boolean animacaoAtivada;
    
    @Column(name = "intervalo_animacao", nullable = false)
    private int intervaloAnimacao;
    
    @Column(name = "duracao_animacao", nullable = false)
    private int duracaoAnimacao;
    
    @Column(name = "video1_url", columnDefinition = "LONGTEXT")
    private String video1Url;
    
    @Column(name = "video2_url", columnDefinition = "LONGTEXT")
    private String video2Url;

    @Column(name = "reels_json", columnDefinition = "LONGTEXT")
    private String reelsJson;
    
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

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.novo = false;
    }

    public void markAsPersisted() {
        this.novo = false;
    }
}

