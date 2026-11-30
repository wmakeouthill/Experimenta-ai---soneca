package com.snackbar.orquestrador.unidade;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.snackbar.kernel.unidade.CatalogoUnidades;
import com.snackbar.kernel.unidade.UnidadeResumo;

@Repository
public class CatalogoUnidadesJdbc implements CatalogoUnidades {

    private static final String SQL_LISTAR_ATIVAS =
            "SELECT id, slug, nome FROM unidades WHERE ativa = TRUE ORDER BY nome";

    private static final String SQL_BUSCAR_ATIVA =
            "SELECT id, slug, nome FROM unidades WHERE id = ? AND ativa = TRUE";

    private final JdbcTemplate jdbc;
    private final String padraoId;

    public CatalogoUnidadesJdbc(JdbcTemplate jdbc, @Value("${unidade.padrao-id}") String padraoId) {
        this.jdbc = jdbc;
        this.padraoId = padraoId;
    }

    @Override
    public List<UnidadeResumo> listarAtivas() {
        return jdbc.query(SQL_LISTAR_ATIVAS, CatalogoUnidadesJdbc::mapear);
    }

    @Override
    public Optional<UnidadeResumo> buscarAtiva(String id) {
        if (id == null) {
            return Optional.empty();
        }
        List<UnidadeResumo> encontradas = jdbc.query(SQL_BUSCAR_ATIVA, CatalogoUnidadesJdbc::mapear, id);
        if (encontradas.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(encontradas.get(0));
    }

    @Override
    public String padraoId() {
        return padraoId;
    }

    private static UnidadeResumo mapear(ResultSet rs, int linha) throws SQLException {
        return new UnidadeResumo(rs.getString("id"), rs.getString("slug"), rs.getString("nome"));
    }
}
