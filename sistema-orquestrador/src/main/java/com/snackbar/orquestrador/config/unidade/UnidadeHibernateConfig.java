package com.snackbar.orquestrador.config.unidade;

import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UnidadeHibernateConfig {

    @Bean
    HibernatePropertiesCustomizer unidadeTenantIdentifierResolver(UnidadeTenantResolver resolver) {
        return propriedades -> propriedades.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, resolver);
    }
}
