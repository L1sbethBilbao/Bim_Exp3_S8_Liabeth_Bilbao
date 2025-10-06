package com.duoc.cinesmagenta.application.usecase;

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.domain.ports.MovieDirectorRepository;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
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
class FindMoviesByDirectorUseCaseTest {

    @Mock
    private MovieDirectorRepository repo;

    @InjectMocks
    private FindMoviesByDirectorUseCase useCase;

    private Movie mkMovie(int id, String title, String director, int year, int duration, Genre genre) {
        return new Movie(id, title, director, year, duration, genre);
    }

    @Test
    void execute_sinFiltros_delegaYRetornaListaDelRepo() {
        List<Movie> expected = Arrays.asList(
                mkMovie(1, "A", "Nolan", 2008, 152, Genre.ACCION),
                mkMovie(2, "B", "Villeneuve", 2016, 116, Genre.CIENCIA_FICCION)
        );

        Mockito.when(repo.findByDirector(Optional.empty(), Optional.empty()))
                .thenReturn(expected);

        List<Movie> result = useCase.execute(Optional.empty(), Optional.empty());

        Assertions.assertEquals(expected, result, "Debe devolver lo que entrega el repositorio");

        ArgumentCaptor<Optional<String>> dirCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Genre>> genCap  = ArgumentCaptor.forClass(Optional.class);
        Mockito.verify(repo, Mockito.times(1)).findByDirector(dirCap.capture(), genCap.capture());
        Assertions.assertTrue(dirCap.getValue().isEmpty());
        Assertions.assertTrue(genCap.getValue().isEmpty());
        Mockito.verifyNoMoreInteractions(repo);
    }

    @Test
    void execute_soloDirector_delegaConDirectorYGeneroVacio() {
        Optional<String> directorLike = Optional.of("nolan");
        List<Movie> expected = Arrays.asList(
                mkMovie(10, "Memento", "Christopher Nolan", 2000, 113, Genre.DRAMA),
                mkMovie(11, "Inception", "Christopher Nolan", 2010, 148, Genre.ACCION)
        );

        Mockito.when(repo.findByDirector(directorLike, Optional.empty()))
                .thenReturn(expected);

        List<Movie> result = useCase.execute(directorLike, Optional.empty());

        Assertions.assertEquals(expected, result);

        ArgumentCaptor<Optional<String>> dirCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Genre>> genCap  = ArgumentCaptor.forClass(Optional.class);
        Mockito.verify(repo, Mockito.times(1)).findByDirector(dirCap.capture(), genCap.capture());
        Assertions.assertEquals(directorLike, dirCap.getValue());
        Assertions.assertTrue(genCap.getValue().isEmpty());
        Mockito.verifyNoMoreInteractions(repo);
    }

    @Test
    void execute_soloGenero_delegaConGeneroYDirectorVacio() {
        Optional<Genre> genre = Optional.of(Genre.DRAMA);
        List<Movie> expected = Collections.singletonList(
                mkMovie(20, "Drama X", "Cualquier Director", 1999, 101, Genre.DRAMA)
        );

        Mockito.when(repo.findByDirector(Optional.empty(), genre))
                .thenReturn(expected);

        List<Movie> result = useCase.execute(Optional.empty(), genre);

        Assertions.assertEquals(expected, result);

        ArgumentCaptor<Optional<String>> dirCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Genre>> genCap  = ArgumentCaptor.forClass(Optional.class);
        Mockito.verify(repo, Mockito.times(1)).findByDirector(dirCap.capture(), genCap.capture());
        Assertions.assertTrue(dirCap.getValue().isEmpty());
        Assertions.assertEquals(genre, genCap.getValue());
        Mockito.verifyNoMoreInteractions(repo);
    }

    @Test
    void execute_combinado_directorYGenero_delegaConAmbosFiltros_yVerificaCoherencia() {
        Optional<String> directorLike = Optional.of("denis");
        Optional<Genre> genre = Optional.of(Genre.CIENCIA_FICCION);

        List<Movie> expected = Arrays.asList(
                mkMovie(30, "Arrival", "Denis Villeneuve", 2016, 116, Genre.CIENCIA_FICCION),
                mkMovie(31, "Dune", "Denis Villeneuve", 2021, 155, Genre.CIENCIA_FICCION)
        );

        Mockito.when(repo.findByDirector(directorLike, genre))
                .thenReturn(expected);

        List<Movie> result = useCase.execute(directorLike, genre);

        // 1) Igual a lo que entrega el repo
        Assertions.assertEquals(expected, result, "Debe delegar y devolver exactamente lo del repositorio");

        // 2) Delegación exacta
        ArgumentCaptor<Optional<String>> dirCap = ArgumentCaptor.forClass(Optional.class);
        ArgumentCaptor<Optional<Genre>> genCap  = ArgumentCaptor.forClass(Optional.class);
        Mockito.verify(repo, Mockito.times(1)).findByDirector(dirCap.capture(), genCap.capture());
        Assertions.assertEquals(directorLike, dirCap.getValue());
        Assertions.assertEquals(genre, genCap.getValue());

        // 3) COHERENCIA: todos los resultados deben contener el texto del director (case-insensitive)
        //    y respetar el género solicitado.
        String needle = directorLike.get().toLowerCase(Locale.ROOT);
        for (Movie m : result) {
            Assertions.assertTrue(
                    containsIgnoreCase(m.getDirector(), needle),
                    "El director '" + m.getDirector() + "' debe contener '" + needle + "' (case-insensitive)"
            );
            Assertions.assertEquals(
                    genre.get(), m.getGenre(),
                    "El género de la película debe ser " + genre.get()
            );
        }

        Mockito.verifyNoMoreInteractions(repo);
    }

    @Test
    void execute_preservaOrdenDeLista_entregadoPorRepositorio() {
        Optional<String> directorLike = Optional.of("spiel");
        Optional<Genre> genre = Optional.of(Genre.AVENTURA);

        List<Movie> ordered = Arrays.asList(
                mkMovie(40, "Indiana Jones", "Steven Spielberg", 1981, 115, Genre.AVENTURA),
                mkMovie(41, "The Lost World", "Steven Spielberg", 1997, 129, Genre.AVENTURA),
                mkMovie(42, "Ready Player One", "Steven Spielberg", 2018, 140, Genre.AVENTURA)
        );

        Mockito.when(repo.findByDirector(directorLike, genre)).thenReturn(ordered);

        List<Movie> result = useCase.execute(directorLike, genre);

        // Mismo contenido y mismo orden.
        Assertions.assertEquals(ordered, result, "La lista debe conservar el orden original del repositorio");
        // (Opcionalmente súper estricto): Assertions.assertSame(ordered, result);

        Mockito.verify(repo, Mockito.times(1)).findByDirector(directorLike, genre);
        Mockito.verifyNoMoreInteractions(repo);
    }

    // ---- helpers ----
    private boolean containsIgnoreCase(String haystack, String needleLower) {
        if (haystack == null) return false;
        return haystack.toLowerCase(Locale.ROOT).contains(needleLower);
    }
}
