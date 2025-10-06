package com.duoc.cinesmagenta.infrastructure.jdbc;

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.domain.ports.MovieFilterRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests robustos para JdbcMovieFilterRepository:
 * - Verifica mapeo ResultSet -> Movie.
 * - Cuenta parámetros seteados (setObject/setString/setInt) según filtros presentes.
 * - Evita acoplarse al SQL exacto o al tipo de setter usado.
 *
 * Requiere que exista un ctor:
 *   public JdbcMovieFilterRepository(Supplier<Connection> connectionSupplier)
 */
@ExtendWith(MockitoExtension.class)
class JdbcMovieFilterRepositoryTest {

    /** Cuenta llamadas a setObject + setString + setInt sobre el PreparedStatement. */
    private static int countAllParamSets(PreparedStatement ps) throws Exception {
        // setObject(...)
        ArgumentCaptor<Integer> idxObj = ArgumentCaptor.forClass(Integer.class);
        ArgumentCaptor<Object>  valObj = ArgumentCaptor.forClass(Object.class);
        Mockito.verify(ps, Mockito.atLeast(0)).setObject(idxObj.capture(), valObj.capture());

        // setString(...)
        ArgumentCaptor<Integer> idxStr = ArgumentCaptor.forClass(Integer.class);
        ArgumentCaptor<String>  valStr = ArgumentCaptor.forClass(String.class);
        Mockito.verify(ps, Mockito.atLeast(0)).setString(idxStr.capture(), valStr.capture());

        // setInt(...)
        ArgumentCaptor<Integer> idxInt = ArgumentCaptor.forClass(Integer.class);
        ArgumentCaptor<Integer> valInt = ArgumentCaptor.forClass(Integer.class);
        Mockito.verify(ps, Mockito.atLeast(0)).setInt(idxInt.capture(), valInt.capture());

        return idxObj.getAllValues().size()
                + idxStr.getAllValues().size()
                + idxInt.getAllValues().size();
    }

    @Test
    void generoYRange_mapeaDosFilas_yCuentaTresParametros() throws Exception {
        // arrange
        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);

        // dos filas
        Mockito.when(rs.next()).thenReturn(true, true, false);
        Mockito.when(rs.getInt("id")).thenReturn(501, 502);
        Mockito.when(rs.getString("titulo")).thenReturn("Alpha", "Beta");
        Mockito.when(rs.getString("director")).thenReturn("Dir A", "Dir B");
        Mockito.when(rs.getInt("anio")).thenReturn(2015, 2020);
        Mockito.when(rs.getInt("duracion")).thenReturn(100, 120);
        Mockito.when(rs.getString("genero")).thenReturn("ACCION", "ACCION");

        MovieFilterRepository repo = new JdbcMovieFilterRepository(supplier);

        // act
        List<Movie> out = repo.findBy(
                Optional.of(Genre.ACCION),
                Optional.of(2010),
                Optional.of(2022)
        );

        // assert mapeo
        Assertions.assertEquals(2, out.size());
        Movie m0 = out.get(0);
        Assertions.assertEquals(501, m0.getId());
        Assertions.assertEquals("Alpha", m0.getTitle());
        Assertions.assertEquals("Dir A", m0.getDirector());
        Assertions.assertEquals(2015, m0.getYear());
        Assertions.assertEquals(100, m0.getDurationMinutes());
        Assertions.assertEquals(Genre.ACCION, m0.getGenre());

        Movie m1 = out.get(1);
        Assertions.assertEquals(502, m1.getId());
        Assertions.assertEquals("Beta", m1.getTitle());
        Assertions.assertEquals("Dir B", m1.getDirector());
        Assertions.assertEquals(2020, m1.getYear());
        Assertions.assertEquals(120, m1.getDurationMinutes());
        Assertions.assertEquals(Genre.ACCION, m1.getGenre());

        // 3 parámetros esperados: genre + from + to
        Assertions.assertEquals(3, countAllParamSets(ps));

        Mockito.verify(cn).prepareStatement(Mockito.anyString());
        Mockito.verify(ps).executeQuery();
        Mockito.verify(rs, Mockito.times(3)).next();
        // no uso verifyNoMoreInteractions porque el repo puede cerrar recursos
    }

    @Test
    void soloGenero_parametroUnicoYListaVacia() throws Exception {
        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);
        Mockito.when(rs.next()).thenReturn(false);

        MovieFilterRepository repo = new JdbcMovieFilterRepository(supplier);

        List<Movie> out = repo.findBy(Optional.of(Genre.DRAMA), Optional.empty(), Optional.empty());
        Assertions.assertNotNull(out);
        Assertions.assertTrue(out.isEmpty());

        Assertions.assertEquals(1, countAllParamSets(ps)); // solo genre
    }

    @Test
    void soloFrom_parametroUnicoYListaVacia() throws Exception {
        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);
        Mockito.when(rs.next()).thenReturn(false);

        MovieFilterRepository repo = new JdbcMovieFilterRepository(supplier);

        List<Movie> out = repo.findBy(Optional.empty(), Optional.of(2000), Optional.empty());
        Assertions.assertNotNull(out);
        Assertions.assertTrue(out.isEmpty());

        Assertions.assertEquals(1, countAllParamSets(ps)); // solo from
    }

    @Test
    void soloTo_parametroUnicoYListaVacia() throws Exception {
        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);
        Mockito.when(rs.next()).thenReturn(false);

        MovieFilterRepository repo = new JdbcMovieFilterRepository(supplier);

        List<Movie> out = repo.findBy(Optional.empty(), Optional.empty(), Optional.of(2005));
        Assertions.assertNotNull(out);
        Assertions.assertTrue(out.isEmpty());

        Assertions.assertEquals(1, countAllParamSets(ps)); // solo to
    }

    @Test
    void sinFiltros_noSeteaParametros() throws Exception {
        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);
        Mockito.when(rs.next()).thenReturn(false);

        MovieFilterRepository repo = new JdbcMovieFilterRepository(supplier);

        List<Movie> out = repo.findBy(Optional.empty(), Optional.empty(), Optional.empty());
        Assertions.assertNotNull(out);
        Assertions.assertTrue(out.isEmpty());

        Mockito.verify(ps, Mockito.never()).setObject(Mockito.anyInt(), Mockito.any());
        Mockito.verify(ps, Mockito.never()).setString(Mockito.anyInt(), Mockito.anyString());
        Mockito.verify(ps, Mockito.never()).setInt(Mockito.anyInt(), Mockito.anyInt());
    }

    @Test
    void rangoInvertido_fromMayorQueTo_devuelveListaValida() throws Exception {

        Connection cn = Mockito.mock(Connection.class);
        PreparedStatement ps = Mockito.mock(PreparedStatement.class);
        ResultSet rs = Mockito.mock(ResultSet.class);
        Supplier<Connection> supplier = () -> cn;

        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps);
        Mockito.when(ps.executeQuery()).thenReturn(rs);
        Mockito.when(rs.next()).thenReturn(false);

        MovieFilterRepository repo = new JdbcMovieFilterRepository(supplier);

        List<Movie> out = repo.findBy(Optional.of(Genre.DRAMA), Optional.of(2025), Optional.of(2000));
        Assertions.assertNotNull(out);
        Assertions.assertTrue(out.isEmpty());
    }
}
