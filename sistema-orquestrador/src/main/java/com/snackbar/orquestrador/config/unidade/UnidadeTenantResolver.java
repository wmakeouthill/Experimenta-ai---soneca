package com.snackbar.orquestrador.config.unidade;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.stereotype.Component;

import com.snackbar.kernel.unidade.UnidadeContext;

@Component
public class UnidadeTenantResolver implements CurrentTenantIdentifierResolver<String> {

    @Override
    public String resolveCurrentTenantIdentifier() {
        return UnidadeContext.atual();
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }

    @Override
    public boolean isRoot(String tenant) {
        return UnidadeContext.RAIZ.equals(tenant);
    }
}
