package com.duoc.cinesmagenta.infrastructure.jdbc;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.domain.ports.MovieDirectorRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Implementación JDBC para buscar películas por nombre de director y género opcional.
 * Realiza consultas sobre la tabla <code>Cartelera</code> de forma segura y sin distinguir mayúsculas o minúsculas.
 *
 * Columnas utilizadas: id, titulo, director, anio, duracion, genero.
 *
 * @author Lisbeth
 */
public class JdbcMovieDirectorRepository implements MovieDirectorRepository {

    private final Supplier<Connection> connectionSupplier;

    public JdbcMovieDirectorRepository() {
        this(() -> {
            try {
                return ConnectionFactory.get();
            } catch (Exception e) {
                throw new RuntimeException("No se pudo obtener la conexión", e);
            }
        });
    }

    JdbcMovieDirectorRepository(Supplier<Connection> connectionSupplier) {
        this.connectionSupplier = Objects.requireNonNull(connectionSupplier);
    }

    @Override
    public List<Movie> findByDirector(Optional<String> directorLike, Optional<Genre> genre) {
        StringBuilder sb = new StringBuilder(
                "SELECT id, titulo, director, anio, duracion, genero FROM Cartelera WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        directorLike.map(String::trim)
                .filter(s -> !s.isEmpty())
                .ifPresent(s -> {
                    sb.append(" AND LOWER(director) LIKE ?");
                    params.add("%" + s.toLowerCase(Locale.ROOT) + "%");
                });

        genre.ifPresent(g -> { sb.append(" AND genero = ?"); params.add(g.name()); });

        sb.append(" ORDER BY anio, titulo");

        try (Connection cn = connectionSupplier.get();
             PreparedStatement ps = cn.prepareStatement(sb.toString())) {

            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));

            try (ResultSet rs = ps.executeQuery()) {
                List<Movie> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(new Movie(
                            rs.getInt("id"),
                            rs.getString("titulo"),
                            rs.getString("director"),
                            rs.getInt("anio"),
                            rs.getInt("duracion"),
                            Genre.valueOf(rs.getString("genero"))
                    ));
                }
                return out;
            }
        } catch (SQLException se) {
            throw new RuntimeException("Error al buscar por director (SELECT): " + se.getMessage(), se);
        }
    }
}