package com.duoc.cinesmagenta.infrastructure.jdbc;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.domain.ports.MovieFilterRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Implementación JDBC para filtrar películas por género y rango de años.
 * Ejecuta consultas seguras sobre la tabla <code>Cartelera</code> utilizando parámetros opcionales.
 *
 * Columnas utilizadas: id, titulo, director, anio, duracion, genero.
 *
 * @author Lisbeth
 */

public class JdbcMovieFilterRepository implements MovieFilterRepository {

    private final Supplier<Connection> connectionSupplier;

    /** Usa ConnectionFactory.get() por defecto . */
    public JdbcMovieFilterRepository() {
        this(() -> {
            try {
                return ConnectionFactory.get();
            } catch (Exception e) {
                throw new RuntimeException("No se pudo obtener la conexión", e);
            }
        });
    }

    /** Visible para tests (inyectar mock de conexión). */
    JdbcMovieFilterRepository(Supplier<Connection> connectionSupplier) {
        this.connectionSupplier = Objects.requireNonNull(connectionSupplier);
    }

    @Override
    public List<Movie> findBy(Optional<Genre> genre, Optional<Integer> fromYear, Optional<Integer> toYear) {
        StringBuilder sb = new StringBuilder(
                "SELECT id, titulo, director, anio, duracion, genero FROM Cartelera WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        genre.ifPresent(g -> { sb.append(" AND genero = ?"); params.add(g.name()); });
        fromYear.ifPresent(y -> { sb.append(" AND anio >= ?"); params.add(y); });
        toYear.ifPresent(y -> { sb.append(" AND anio <= ?"); params.add(y); });

        sb.append(" ORDER BY anio, titulo");

        try (Connection cn = connectionSupplier.get();
             PreparedStatement ps = cn.prepareStatement(sb.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                List<Movie> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(map(rs));
                }
                return out;
            }
        } catch (SQLException se) {
            throw new RuntimeException("Error al filtrar películas (SELECT): " + se.getMessage(), se);
        }
    }

    private Movie map(ResultSet rs) throws SQLException {
        return new Movie(
                rs.getInt("id"),
                rs.getString("titulo"),
                rs.getString("director"),
                rs.getInt("anio"),
                rs.getInt("duracion"),
                Genre.valueOf(rs.getString("genero"))
        );

    }
}