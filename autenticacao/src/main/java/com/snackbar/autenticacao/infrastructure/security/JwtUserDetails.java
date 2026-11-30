package com.snackbar.autenticacao.infrastructure.security;

/**
 * @deprecated Use {@link com.snackbar.kernel.security.JwtUserDetails} instead.
 *             Esta classe foi movida para o kernel-compartilhado para evitar
 *             dependências circulares.
 */
@Deprecated
public class JwtUserDetails extends com.snackbar.kernel.security.JwtUserDetails {
    public JwtUserDetails(String email, String id) {
        super(email, id, null);
    }
}
