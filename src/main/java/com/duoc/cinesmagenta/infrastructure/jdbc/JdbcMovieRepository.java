package com.duoc.cinesmagenta.infrastructure.jdbc;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.domain.ports.MovieRepository;


import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Implementación JDBC del repositorio de películas.
 * Soporta operaciones CRUD y búsqueda por título usando SQL o procedimientos almacenados.
 * Gestiona errores devolviendo mensajes claros para casos de negocio (SQLSTATE '45000')
 * y códigos comunes de MySQL.
 *
 * Columnas utilizadas: id, titulo, director, anio, duracion, genero.
 *
 * @author Lisbeth
 */

public class JdbcMovieRepository implements MovieRepository {

    private final Supplier<Connection> connectionSupplier;

    /** Constructor de producción: usa ConnectionFactory.get() */
    public JdbcMovieRepository() {
        this(() -> {
            try {
                return ConnectionFactory.get();
            } catch (Exception e) {
                throw new RuntimeException("No se pudo obtener la conexión", e);
            }
        });
    }
    /** Constructor para tests: permite inyectar un Supplier<Connection> (mocks). */
    JdbcMovieRepository(Supplier<Connection> connectionSupplier) {
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public int create(Movie m) {
        String sql = "INSERT INTO Cartelera (titulo, director, anio, duracion, genero) VALUES (?,?,?,?,?)";
        try (Connection cn = connectionSupplier.get();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            System.out.println("[DAO][CREATE] " + m);

            ps.setString(1, m.getTitle());
            ps.setString(2, m.getDirector());
            ps.setInt(3, m.getYear());
            ps.setInt(4, m.getDurationMinutes());
            ps.setString(5, m.getGenre().name());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    System.out.println("[DAO][CREATE] OK id=" + id);
                    return id;
                }
            }
            throw new IllegalStateException("No se obtuvo id generado");
        } catch (SQLException se) {
            throw sqlError("CREATE", se);
        } catch (Exception e) {
            throw new RuntimeException("Error creando película: " + e.getMessage(), e);
        }
    }
    @Override
    public boolean update(Movie m) {
        if (m.getId() == null) {
            throw new IllegalArgumentException("Id requerido");
        }
        final String sql = "{CALL sp_update_pelicula(?,?,?,?,?,?,?)}";
        try (Connection cn = connectionSupplier.get();
             CallableStatement cs = cn.prepareCall(sql)) {

            System.out.println("[DAO][UPDATE-SP] id=" + m.getId());

            cs.setInt(1, m.getId());
            cs.setString(2, m.getTitle());
            cs.setString(3, m.getDirector());
            cs.setInt(4, m.getYear());
            cs.setInt(5, m.getDurationMinutes());
            cs.setString(6, m.getGenre().name()); // Enum -> texto en mayúsculas
            cs.registerOutParameter(7, java.sql.Types.INTEGER);

            cs.execute();
            return cs.getInt(7) == 1;

        } catch (SQLException se) {
            // Centraliza manejo: negocio (45000) vs técnico
            throw sqlError("UPDATE-SP", se);
        } catch (Exception e) {
            throw new RuntimeException("Error actualizando película (SP): " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int id) {
        final String sql = "{CALL sp_delete_pelicula(?,?)}";
        try (Connection cn = connectionSupplier.get();
             CallableStatement cs = cn.prepareCall(sql)) {

            System.out.println("[DAO][DELETE-SP] id=" + id);

            cs.setInt(1, id);
            cs.registerOutParameter(2, java.sql.Types.INTEGER);
            cs.execute();

            return cs.getInt(2) == 1;

        } catch (SQLException se) {
            // Centraliza manejo: negocio (45000) vs técnico
            throw sqlError("DELETE-SP", se);
        } catch (Exception e) {
            throw new RuntimeException("Error eliminando película (SP): " + e.getMessage(), e);
        }
    }


    @Override
    public Optional<Movie> findById(int id) {
        String sql = "SELECT id, titulo, director, anio, duracion, genero FROM Cartelera WHERE id=?";
        try (Connection cn = connectionSupplier.get();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            System.out.println("[DAO][FIND_BY_ID] id=" + id);
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
                return Optional.empty();
            }
        } catch (SQLException se) {
            throw sqlError("FIND_BY_ID", se);
        } catch (Exception e) {
            throw new RuntimeException("Error buscando por id: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Movie> findAll() {
        String sql = "SELECT id, titulo, director, anio, duracion, genero FROM Cartelera ORDER BY titulo";
        try (Connection cn = connectionSupplier.get();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("[DAO][FIND_ALL]");
            List<Movie> out = new ArrayList<>();
            while (rs.next()) out.add(map(rs));
            return out;
        } catch (SQLException se) {
            throw sqlError("FIND_ALL", se);
        } catch (Exception e) {
            throw new RuntimeException("Error listando: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Movie> findByTitleLike(String like) {
        final String CALL_SQL   = "{CALL sp_find_peliculas_by_titulo(?)}";
        final String SELECT_SQL = "SELECT id, titulo, director, anio, duracion, genero " +
                "FROM Cartelera WHERE titulo LIKE ? ORDER BY titulo ASC";
        try (Connection cn = connectionSupplier.get()) {
            try (CallableStatement cs = cn.prepareCall(CALL_SQL)) {
                if (cs == null) throw new SQLFeatureNotSupportedException("Driver returned null CallableStatement");
                cs.setString(1, like);
                try (ResultSet rs = cs.executeQuery()) {
                    List<Movie> out = new ArrayList<>();
                    while (rs.next()) out.add(map(rs));
                    return out;
                }
            } catch (SQLFeatureNotSupportedException | AbstractMethodError | UnsupportedOperationException e) {
                try (PreparedStatement ps = cn.prepareStatement(SELECT_SQL)) {
                    ps.setString(1, like);
                    try (ResultSet rs = ps.executeQuery()) {
                        List<Movie> out = new ArrayList<>();
                        while (rs.next()) out.add(map(rs));
                        return out;
                    }
                }
            }
        } catch (SQLException se) {
            throw sqlError("SEARCH-SP", se);
        } catch (Exception e) {
            throw new RuntimeException("Error buscando por título (SP|SELECT): " + e.getMessage(), e);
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

    // ---- helpers ----

    private RuntimeException sqlError(String op, java.sql.SQLException se) {
        System.out.println("[DAO][" + op + "] SQLState=" + se.getSQLState()
                + " Code=" + se.getErrorCode()
                + " Msg=" + se.getMessage());

        // 1) Errores de NEGOCIO desde los SP (SIGNAL SQLSTATE '45000')
        if ("45000".equals(se.getSQLState())) {
            // Mensaje viene del SIGNAL (ej: "No existe película con ese ID.")
            return new IllegalArgumentException(se.getMessage(), se);
        }

        // 2) Casos técnicos típicos
        if (se.getErrorCode() == 1062) { // duplicado clave única
            return new RuntimeException("Duplicado: ya existe una película con el mismo Título + Director + Año.", se);
        }
        if (se.getErrorCode() == 1146) {
            return new RuntimeException("La tabla 'Cartelera' no existe en la BD.", se);
        }
        if (se.getErrorCode() == 1045) {
            return new RuntimeException("Acceso denegado: revisa usuario/clave o permisos.", se);
        }
        if (se.getErrorCode() == 1048) { // column cannot be null
            return new IllegalArgumentException(
                    "Hay campos obligatorios vacíos. Revisa Título, Director, Año, Duración y Género.", se);
        }
        if (se.getErrorCode() == 3819 || "23000".equals(se.getSQLState())) { // duplicado clave única
            return new RuntimeException("Datos inválidos o fuera de rango (revisa Año, Duración o Género).", se);
        }

        // 3) Fallback genérico
        return new RuntimeException("Error SQL (" + se.getErrorCode() + "): " + se.getMessage(), se);
    }

}
