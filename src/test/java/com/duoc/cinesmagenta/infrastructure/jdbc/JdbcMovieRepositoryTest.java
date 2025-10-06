package com.duoc.cinesmagenta.infrastructure.jdbc;

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.sql.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.function.Supplier;

/**
 * Tests unitarios de JdbcMovieRepository SIN tocar BD real.
 * Requiere la clase helper MockJdbc en:
 * test/java/com/duoc/cinesmagenta/infrastructure/jdbc/MockJdbc.java
 */
public class JdbcMovieRepositoryTest {

    // ==============
    // CREATE (INSERT)
    // ==============
    @Test
    void create_ok_returnsGeneratedId() throws Exception {
        final String INSERT_SQL =
                "INSERT INTO Cartelera (titulo, director, anio, duracion, genero) VALUES (?,?,?,?,?)";

        var b = MockJdbc.forInsertReturningKeys(INSERT_SQL);
        when(b.ps.executeUpdate()).thenReturn(1);
        when(b.rsKeys.next()).thenReturn(true);
        when(b.rsKeys.getInt(1)).thenReturn(42);

        var repo = new JdbcMovieRepository(b.supplier);
        int id = repo.create(new Movie(null, "Matrix", "Lana", 1999, 136, Genre.CIENCIA_FICCION));

        assertEquals(42, id);
        verify(b.ps).setString(1, "Matrix");
        verify(b.ps).setString(2, "Lana");
        verify(b.ps).setInt(3, 1999);
        verify(b.ps).setInt(4, 136);
        verify(b.ps).setString(5, Genre.CIENCIA_FICCION.name());
    }

    // ==========================
    // UPDATE (SP con OUT param)
    // ==========================
    @Test
    void update_ok_outParamIsOne() throws Exception {
        final String CALL_SQL = "{CALL sp_update_pelicula(?,?,?,?,?,?,?)}";

        var b = MockJdbc.forCallableExec(CALL_SQL);
        // OUT param (pos 7) => 1
        doAnswer(inv -> null).when(b.cs).registerOutParameter(eq(7), anyInt());
        when(b.cs.getInt(7)).thenReturn(1);

        var repo = new JdbcMovieRepository(b.supplier);
        var ok = repo.update(new Movie(5, "A", "B", 2001, 101, Genre.DRAMA));

        assertTrue(ok);
        verify(b.cs).setInt(1, 5);
        verify(b.cs).setString(2, "A");
        verify(b.cs).setString(3, "B");
        verify(b.cs).setInt(4, 2001);
        verify(b.cs).setInt(5, 101);
        verify(b.cs).setString(6, "DRAMA");
        verify(b.cs).registerOutParameter(7, java.sql.Types.INTEGER);
        verify(b.cs).execute();
    }

    // ==========================
    // DELETE (SP con OUT param)
    // ==========================
    @Test
    void delete_ok_outParamIsOne() throws Exception {
        final String CALL_SQL = "{CALL sp_delete_pelicula(?,?)}";

        var b = MockJdbc.forCallableExec(CALL_SQL);
        doAnswer(inv -> null).when(b.cs).registerOutParameter(eq(2), anyInt());
        when(b.cs.getInt(2)).thenReturn(1);

        var repo = new JdbcMovieRepository(b.supplier);
        assertTrue(repo.delete(99));

        verify(b.cs).setInt(1, 99);
        verify(b.cs).registerOutParameter(2, java.sql.Types.INTEGER);
        verify(b.cs).execute();
    }

    // ==================
    // FIND BY ID (SELECT)
    // ==================
    @Test
    void findById_empty() throws Exception {
        final String SELECT =
                "SELECT id, titulo, director, anio, duracion, genero FROM Cartelera WHERE id=?";

        var b = MockJdbc.forPreparedQuery(SELECT);
        when(b.rs.next()).thenReturn(false);

        var repo = new JdbcMovieRepository(b.supplier);
        assertTrue(repo.findById(123).isEmpty());
        verify(b.ps).setInt(1, 123);
        verify(b.ps).executeQuery();
    }

    @Test
    void findById_ok() throws Exception {
        final String SELECT =
                "SELECT id, titulo, director, anio, duracion, genero FROM Cartelera WHERE id=?";

        var b = MockJdbc.forPreparedQuery(SELECT);
        when(b.rs.next()).thenReturn(true);
        when(b.rs.getInt("id")).thenReturn(7);
        when(b.rs.getString("titulo")).thenReturn("Seven");
        when(b.rs.getString("director")).thenReturn("Fincher");
        when(b.rs.getInt("anio")).thenReturn(1995);
        when(b.rs.getInt("duracion")).thenReturn(127);
        when(b.rs.getString("genero")).thenReturn(Genre.DRAMA.name());

        var repo = new JdbcMovieRepository(b.supplier);
        var opt = repo.findById(7);

        assertTrue(opt.isPresent());
        assertEquals("Seven", opt.get().getTitle());
        verify(b.ps).setInt(1, 7);
        verify(b.ps).executeQuery();
    }

    // =================
    // FIND ALL (SELECT)
    // =================
    @Test
    void findAll_ok() throws Exception {
        final String SELECT =
                "SELECT id, titulo, director, anio, duracion, genero FROM Cartelera ORDER BY titulo";

        var b = MockJdbc.forPreparedQuery(SELECT);
        // 2 filas
        when(b.rs.next()).thenReturn(true, true, false);
        when(b.rs.getInt("id")).thenReturn(1, 2);
        when(b.rs.getString("titulo")).thenReturn("A", "B");
        when(b.rs.getString("director")).thenReturn("DirA", "DirB");
        when(b.rs.getInt("anio")).thenReturn(2000, 2001);
        when(b.rs.getInt("duracion")).thenReturn(100, 101);
        when(b.rs.getString("genero")).thenReturn(Genre.ACCION.name(), Genre.DRAMA.name());

        var repo = new JdbcMovieRepository(b.supplier);
        List<Movie> list = repo.findAll();

        assertEquals(2, list.size());
        assertEquals("A", list.get(0).getTitle());
        assertEquals("B", list.get(1).getTitle());
        verify(b.ps).executeQuery();
    }

    // ==========================================
    // FIND BY TITLE LIKE (SP) y Fallback SELECT
    // ==========================================
    @Test
    void findByTitleLike_ok_viaSP() throws Exception {
        final String CALL_SQL = "{CALL sp_find_peliculas_by_titulo(?)}";

        var b = MockJdbc.forCallableQuery(CALL_SQL);
        when(b.rs.next()).thenReturn(true, false);
        when(b.rs.getInt("id")).thenReturn(10);
        when(b.rs.getString("titulo")).thenReturn("Matrix");
        when(b.rs.getString("director")).thenReturn("Lana Wachowski");
        when(b.rs.getInt("anio")).thenReturn(1999);
        when(b.rs.getInt("duracion")).thenReturn(136);
        when(b.rs.getString("genero")).thenReturn(Genre.CIENCIA_FICCION.name());

        var repo = new JdbcMovieRepository(b.supplier);
        var list = repo.findByTitleLike("%Mat%");

        assertEquals(1, list.size());
        var m = list.get(0);
        assertEquals(10, m.getId());
        assertEquals("Matrix", m.getTitle());

        verify(b.cs).setString(1, "%Mat%");
        verify(b.cs).executeQuery();

        verify(b.cn, never()).prepareStatement(anyString());
    }

    @Test
    void findByTitleLike_ok_fallbackSelect() throws Exception {
        final String CALL_SQL   = "{CALL sp_find_peliculas_by_titulo(?)}";
        final String SELECT_SQL = "SELECT id, titulo, director, anio, duracion, genero " +
                "FROM Cartelera WHERE titulo LIKE ? ORDER BY titulo ASC";

        // Forzar fallback: el driver/mocks "no soportan" callables
        var b = new MockJdbc.Bundle();
        b.cn = mock(java.sql.Connection.class);
        when(b.cn.prepareCall(CALL_SQL)).thenThrow(new AbstractMethodError("no callables here"));

        // Configurar SELECT
        b.ps = mock(PreparedStatement.class);
        b.rs = mock(ResultSet.class);
        when(b.cn.prepareStatement(SELECT_SQL)).thenReturn(b.ps);
        when(b.ps.executeQuery()).thenReturn(b.rs);

        when(b.rs.next()).thenReturn(true, false);
        when(b.rs.getInt("id")).thenReturn(11);
        when(b.rs.getString("titulo")).thenReturn("Memento");
        when(b.rs.getString("director")).thenReturn("Christopher Nolan");
        when(b.rs.getInt("anio")).thenReturn(2000);
        when(b.rs.getInt("duracion")).thenReturn(113);
        when(b.rs.getString("genero")).thenReturn(Genre.DRAMA.name());

        b.supplier = () -> b.cn;

        var repo = new JdbcMovieRepository(b.supplier);
        var list = repo.findByTitleLike("%Me%");

        assertEquals(1, list.size());
        assertEquals("Memento", list.get(0).getTitle());

        verify(b.ps).setString(1, "%Me%");
        verify(b.ps).executeQuery();
    }

    /* -----------------------------------------------------------
       Helper privado para invocar el método privado sqlError(...)
       ----------------------------------------------------------- */
    private RuntimeException invokeSqlError(JdbcMovieRepository repo, String op, SQLException se) {
        try {
            Method m = JdbcMovieRepository.class.getDeclaredMethod("sqlError", String.class, SQLException.class);
            m.setAccessible(true);
            return (RuntimeException) m.invoke(repo, op, se);
        } catch (Exception ex) {
            throw new RuntimeException("No se pudo invocar sqlError por reflexión", ex);
        }
    }

    /* Repositorio con Supplier que nunca se usa */
    private JdbcMovieRepository newRepoForSqlError() {
        Supplier<java.sql.Connection> neverUsed = () -> { throw new AssertionError("No debe usarse conexión en estos tests"); };
        return new JdbcMovieRepository(neverUsed);
    }

/* -------------------
   Casos de prueba
   ------------------- */

    @Test
    void sqlError_sqlState45000_devuelveIllegalArgument_conMensajeDeSP() {
        JdbcMovieRepository repo = newRepoForSqlError();
        SQLException se = new SQLException("No existe película con ese ID.", "45000", 0);

        RuntimeException out = invokeSqlError(repo, "DELETE", se);

        Assertions.assertTrue(out instanceof IllegalArgumentException);
        Assertions.assertEquals("No existe película con ese ID.", out.getMessage());
        Assertions.assertSame(se, out.getCause());
    }

    @Test
    void sqlError_1062_duplicado_devuelveRuntimeConMensajeAmigable() {
        JdbcMovieRepository repo = newRepoForSqlError();
        SQLException se = new SQLException("Duplicate entry ...", "23000", 1062);

        RuntimeException out = invokeSqlError(repo, "CREATE", se);

        Assertions.assertEquals("Duplicado: ya existe una película con el mismo Título + Director + Año.", out.getMessage());
        Assertions.assertSame(se, out.getCause());
    }

    @Test
    void sqlError_1146_tablaNoExiste() {
        JdbcMovieRepository repo = newRepoForSqlError();
        SQLException se = new SQLException("Table 'Cartelera' doesn't exist", "42S02", 1146);

        RuntimeException out = invokeSqlError(repo, "LIST", se);

        Assertions.assertEquals("La tabla 'Cartelera' no existe en la BD.", out.getMessage());
        Assertions.assertSame(se, out.getCause());
    }

    @Test
    void sqlError_1045_accesoDenegado() {
        JdbcMovieRepository repo = newRepoForSqlError();
        SQLException se = new SQLException("Access denied", "28000", 1045);

        RuntimeException out = invokeSqlError(repo, "CONNECT", se);

        Assertions.assertEquals("Acceso denegado: revisa usuario/clave o permisos.", out.getMessage());
        Assertions.assertSame(se, out.getCause());
    }

    @Test
    void sqlError_3819_datosInvalidos() {
        JdbcMovieRepository repo = newRepoForSqlError();
        SQLException se = new SQLException("Check constraint", "HY000", 3819);

        RuntimeException out = invokeSqlError(repo, "CREATE", se);

        Assertions.assertEquals("Datos inválidos o fuera de rango (revisa Año, Duración o Género).", out.getMessage());
        Assertions.assertSame(se, out.getCause());
    }

    @Test
    void sqlError_sqlState23000_datosInvalidos() {
        JdbcMovieRepository repo = newRepoForSqlError();

        SQLException se = new SQLException("Integrity constraint violation", "23000", 0);

        RuntimeException out = invokeSqlError(repo, "UPDATE", se);

        Assertions.assertEquals("Datos inválidos o fuera de rango (revisa Año, Duración o Género).", out.getMessage());
        Assertions.assertSame(se, out.getCause());
    }

    @Test
    void sqlError_1048_columnaNoPuedeSerNull_devuelveIllegalArgument() {
        JdbcMovieRepository repo = newRepoForSqlError();
        SQLException se = new SQLException("Column 'titulo' cannot be null", "23000", 1048);

        RuntimeException out = invokeSqlError(repo, "CREATE", se);

        Assertions.assertTrue(out instanceof IllegalArgumentException);
        Assertions.assertEquals("Hay campos obligatorios vacíos. Revisa Título, Director, Año, Duración y Género.", out.getMessage());
        Assertions.assertSame(se, out.getCause());
    }

    @Test
    void sqlError_fallbackGenerico_devuelveMensajeConCodigo() {
        JdbcMovieRepository repo = newRepoForSqlError();
        SQLException se = new SQLException("Algo raro pasó", "99999", 9999);

        RuntimeException out = invokeSqlError(repo, "ANY", se);

        Assertions.assertEquals("Error SQL (9999): Algo raro pasó", out.getMessage());
        Assertions.assertSame(se, out.getCause());
    }



}
