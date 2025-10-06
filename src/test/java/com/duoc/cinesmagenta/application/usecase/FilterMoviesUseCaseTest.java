package com.duoc.cinesmagenta.application.usecase;

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.domain.ports.MovieFilterRepository;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mockito;

@ExtendWith(MockitoExtension.class)
class FilterMoviesUseCaseTest {

    @Mock
    private MovieFilterRepository repo;

    @InjectMocks
    private FilterMoviesUseCase useCase;

    private Movie mkMovie(int id, String title, String director, int year, int duration, Genre genre) {
        return new Movie(id, title, director, year, duration, genre);
    }

    @Test
    void execute_sinFiltros_delegaYRetornaListaDelRepo() {
        List<Movie> expected = Arrays.asList(
                mkMovie(1, "A", "Dir A", 2001, 120, Genre.DRAMA),
                mkMovie(2, "B", "Dir B", 2005, 90, Genre.ACCION)
        );

        Mockito.when(repo.findBy(Optional.empty(), Optional.empty(), Optional.empty()))
                .thenReturn(expected);

        List<Movie> result = useCase.execute(Optional.empty(), Optional.empty(), Optional.empty());

        Assertions.assertEquals(expected, result, "Debe devolver exactamente lo que entrega el repositorio");

        ArgumentCaptor<Optional<Genre>> genreCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> fromCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> toCap   = ArgumentCaptor.forClass(Optional.class);

        Mockito.verify(repo, Mockito.times(1)).findBy(genreCap.capture(), fromCap.capture(), toCap.capture());
        Assertions.assertTrue(genreCap.getValue().isEmpty());
        Assertions.assertTrue(fromCap.getValue().isEmpty());
        Assertions.assertTrue(toCap.getValue().isEmpty());
        Mockito.verifyNoMoreInteractions(repo);
    }

    @Test
    void execute_conSoloGenero_delegaConGeneroYVaciosParaAnhos() {
        Optional<Genre> genre = Optional.of(Genre.COMEDIA);
        List<Movie> expected = Collections.singletonList(
                mkMovie(10, "C", "Dir C", 1999, 105, Genre.COMEDIA)
        );

        Mockito.when(repo.findBy(genre, Optional.empty(), Optional.empty()))
                .thenReturn(expected);

        List<Movie> result = useCase.execute(genre, Optional.empty(), Optional.empty());

        Assertions.assertEquals(expected, result);

        ArgumentCaptor<Optional<Genre>> genreCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> fromCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> toCap   = ArgumentCaptor.forClass(Optional.class);
        Mockito.verify(repo, Mockito.times(1)).findBy(genreCap.capture(), fromCap.capture(), toCap.capture());
        Assertions.assertEquals(genre, genreCap.getValue());
        Assertions.assertTrue(fromCap.getValue().isEmpty());
        Assertions.assertTrue(toCap.getValue().isEmpty());
        Mockito.verifyNoMoreInteractions(repo);
    }

    @Test
    void execute_conSoloRango_delegaConRangoYGeneroVacio() {
        Optional<Integer> from = Optional.of(2000);
        Optional<Integer> to   = Optional.of(2010);

        List<Movie> expected = Arrays.asList(
                mkMovie(21, "D", "Dir D", 2001, 110, Genre.AVENTURA),
                mkMovie(22, "E", "Dir E", 2009, 95, Genre.DRAMA)
        );

        Mockito.when(repo.findBy(Optional.empty(), from, to)).thenReturn(expected);

        List<Movie> result = useCase.execute(Optional.empty(), from, to);

        Assertions.assertEquals(expected, result);

        ArgumentCaptor<Optional<Genre>> genreCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> fromCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> toCap   = ArgumentCaptor.forClass(Optional.class);
        Mockito.verify(repo, Mockito.times(1)).findBy(genreCap.capture(), fromCap.capture(), toCap.capture());
        Assertions.assertTrue(genreCap.getValue().isEmpty());
        Assertions.assertEquals(from, fromCap.getValue());
        Assertions.assertEquals(to, toCap.getValue());
        Mockito.verifyNoMoreInteractions(repo);
    }

    @Test
    void execute_conRangoInvertido_delegaIgualSinValidar() {
        // El comentario en la clase dice que la validación vive en la UI.
        Optional<Integer> from = Optional.of(2025);
        Optional<Integer> to   = Optional.of(2000);

        Mockito.when(repo.findBy(Optional.empty(), from, to))
                .thenReturn(Collections.emptyList());

        List<Movie> result = useCase.execute(Optional.empty(), from, to);

        Assertions.assertTrue(result.isEmpty(), "Devuelve lo que entrega el repo (lista vacía)");

        ArgumentCaptor<Optional<Genre>> genreCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> fromCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> toCap   = ArgumentCaptor.forClass(Optional.class);
        Mockito.verify(repo, Mockito.times(1)).findBy(genreCap.capture(), fromCap.capture(), toCap.capture());
        Assertions.assertTrue(genreCap.getValue().isEmpty());
        Assertions.assertEquals(from, fromCap.getValue());
        Assertions.assertEquals(to, toCap.getValue());
        Mockito.verifyNoMoreInteractions(repo);
    }

    // ======= CASOS EXTRA QUE PEDISTE =======

    @Test
    void execute_combinado_generoYRange_delegaConAmbosFiltros() {
        Optional<Genre> genre = Optional.of(Genre.DRAMA);
        Optional<Integer> from = Optional.of(2000);
        Optional<Integer> to   = Optional.of(2010);

        List<Movie> expected = Arrays.asList(
                mkMovie(31, "F", "Dir F", 2001, 100, Genre.DRAMA),
                mkMovie(32, "G", "Dir G", 2007, 130, Genre.DRAMA)
        );

        Mockito.when(repo.findBy(genre, from, to)).thenReturn(expected);

        List<Movie> result = useCase.execute(genre, from, to);

        Assertions.assertEquals(expected, result, "Debe delegar y devolver exactamente lo del repositorio");

        ArgumentCaptor<Optional<Genre>> genreCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> fromCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Integer>> toCap   = ArgumentCaptor.forClass(Optional.class);
        Mockito.verify(repo, Mockito.times(1)).findBy(genreCap.capture(), fromCap.capture(), toCap.capture());
        Assertions.assertEquals(genre, genreCap.getValue());
        Assertions.assertEquals(from, fromCap.getValue());
        Assertions.assertEquals(to, toCap.getValue());
        Mockito.verifyNoMoreInteractions(repo);
    }

    @Test
    void execute_preservaOrdenDeLista_entregadoPorRepositorio() {
        // Si el repo garantiza orden (p.ej., por año), el caso de uso no debe alterarlo.
        Optional<Genre> genre = Optional.of(Genre.ACCION);
        Optional<Integer> from = Optional.of(1990);
        Optional<Integer> to   = Optional.of(2005);

        List<Movie> ordered = Arrays.asList(
                mkMovie(41, "X", "Dir X", 1995, 99, Genre.ACCION),
                mkMovie(42, "Y", "Dir Y", 2000, 101, Genre.ACCION),
                mkMovie(43, "Z", "Dir Z", 2005, 120, Genre.ACCION)
        );

        Mockito.when(repo.findBy(genre, from, to)).thenReturn(ordered);

        List<Movie> result = useCase.execute(genre, from, to);

        // Mismo contenido y mismo orden.
        Assertions.assertEquals(ordered, result, "La lista debe conservar el orden original del repositorio");


        Mockito.verify(repo, Mockito.times(1)).findBy(genre, from, to);
        Mockito.verifyNoMoreInteractions(repo);
    }
}
