package com.duoc.cinesmagenta.infrastructure.jdbc;

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JdbcMovieDirectorRepositoryTest {

    @Test
    void findByDirector_mapeaDosFilas_yRespetaFiltros() throws Exception {
        // Mocks JDBC
        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);

        // next(): true, true, false  -> 2 filas
        Mockito.when(rs.next()).thenReturn(true, true, false);

        // Valores por fila (el repositorio llama en orden secuencial)
        Mockito.when(rs.getInt("id")).thenReturn(101, 102);
        Mockito.when(rs.getString("titulo")).thenReturn("Arrival", "Dune");
        Mockito.when(rs.getString("director")).thenReturn("Denis Villeneuve", "Denis Villeneuve");
        Mockito.when(rs.getInt("anio")).thenReturn(2016, 2021);
        Mockito.when(rs.getInt("duracion")).thenReturn(116, 155);
        Mockito.when(rs.getString("genero")).thenReturn("CIENCIA_FICCION", "CIENCIA_FICCION");

        // SUT con supplier (usa el ctor package-private)
        JdbcMovieDirectorRepository repo = new JdbcMovieDirectorRepository(supplier);

        List<Movie> out = repo.findByDirector(
                Optional.of("denis"),            // debe meter LIKE %denis% en lower(director)
                Optional.of(Genre.CIENCIA_FICCION)
        );

        // Asserts de mapeo
        Assertions.assertEquals(2, out.size());

        Movie m0 = out.get(0);
        Assertions.assertEquals(101, m0.getId());
        Assertions.assertEquals("Arrival", m0.getTitle());
        Assertions.assertEquals("Denis Villeneuve", m0.getDirector());
        Assertions.assertEquals(2016, m0.getYear());
        Assertions.assertEquals(116, m0.getDurationMinutes());
        Assertions.assertEquals(Genre.CIENCIA_FICCION, m0.getGenre());

        Movie m1 = out.get(1);
        Assertions.assertEquals(102, m1.getId());
        Assertions.assertEquals("Dune", m1.getTitle());
        Assertions.assertEquals("Denis Villeneuve", m1.getDirector());
        Assertions.assertEquals(2021, m1.getYear());
        Assertions.assertEquals(155, m1.getDurationMinutes());
        Assertions.assertEquals(Genre.CIENCIA_FICCION, m1.getGenre());

        // Verifica ORDEN de parámetros según tu implementación:
        // Primero LIKE del director, luego género.
        InOrder inOrder = Mockito.inOrder(ps);
        inOrder.verify(ps).setObject(1, "%denis%");
        inOrder.verify(ps).setObject(2, "CIENCIA_FICCION");

        Mockito.verify(cn).prepareStatement(Mockito.anyString());
        Mockito.verify(ps).executeQuery();
        Mockito.verify(rs, Mockito.times(3)).next();

    }

    @Test
    void findByDirector_soloDirectorLike_parametroUnicoYListaVacia() throws Exception {
        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);
        Mockito.when(rs.next()).thenReturn(false); // sin filas

        JdbcMovieDirectorRepository repo = new JdbcMovieDirectorRepository(supplier);

        List<Movie> out = repo.findByDirector(Optional.of("nolan"), Optional.empty());

        Assertions.assertNotNull(out);
        Assertions.assertTrue(out.isEmpty());

        // Solo 1 parámetro: LIKE del director
        Mockito.verify(ps).setObject(1, "%nolan%");
        Mockito.verify(ps, Mockito.never()).setObject(Mockito.eq(2), Mockito.any());
        Mockito.verify(ps, Mockito.never()).setObject(Mockito.eq(3), Mockito.any());
    }

    @Test
    void findByDirector_soloGenero_parametroUnicoYListaVacia() throws Exception {
        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);
        Mockito.when(rs.next()).thenReturn(false);

        JdbcMovieDirectorRepository repo = new JdbcMovieDirectorRepository(supplier);

        List<Movie> out = repo.findByDirector(Optional.empty(), Optional.of(Genre.DRAMA));

        Assertions.assertNotNull(out);
        Assertions.assertTrue(out.isEmpty());

        // Solo 1 parámetro: género
        Mockito.verify(ps).setObject(1, "DRAMA");
        Mockito.verify(ps, Mockito.never()).setObject(Mockito.eq(2), Mockito.any());
        Mockito.verify(ps, Mockito.never()).setObject(Mockito.eq(3), Mockito.any());
    }
}
