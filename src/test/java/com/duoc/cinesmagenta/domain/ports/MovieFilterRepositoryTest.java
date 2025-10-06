package com.duoc.cinesmagenta.domain.ports;

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Contract test para MovieFilterRepository.
 * Usa un fake en memoria que respeta el contrato del puerto:
 * - Filtros por género y/o rango de años (vacío => no se aplica).
 * - Resultado ordenado por año y luego título (asc).
 */
class MovieFilterRepositoryTest {

    private MovieFilterRepository repo;

    @BeforeEach
    void setUp() {
        // Seed con variedad de años y géneros
        List<Movie> seed = List.of(
                new Movie(1,  "Memento",             "Christopher Nolan", 2000, 113, Genre.DRAMA),
                new Movie(2,  "Inception",           "Christopher Nolan", 2010, 148, Genre.ACCION),
                new Movie(3,  "Dunkirk",             "Christopher Nolan", 2017, 106, Genre.ACCION),
                new Movie(4,  "Arrival",             "Denis Villeneuve", 2016, 116, Genre.CIENCIA_FICCION),
                new Movie(5,  "Dune",                "Denis Villeneuve", 2021, 155, Genre.CIENCIA_FICCION),
                new Movie(6,  "Prisoners",           "Denis Villeneuve", 2013, 153, Genre.DRAMA),
                new Movie(7,  "Ready Player One",    "Steven Spielberg", 2018, 140, Genre.AVENTURA),
                new Movie(8,  "The Lost World",      "Steven Spielberg", 1997, 129, Genre.AVENTURA),
                new Movie(9,  "Indiana Jones",       "Steven Spielberg", 1981, 115, Genre.AVENTURA),
                new Movie(10, "Another Drama",       "Alguien",          1999, 101, Genre.DRAMA),
                new Movie(11, "Z Title",             "Christopher Nolan", 2010, 100, Genre.ACCION) // mismo año, distinto título
        );
        repo = new InMemoryMovieFilterRepository(seed);
    }

    @Test
    void sinFiltros_retornaTodoOrdenadoPorAnioYLuegoTitulo() {
        List<Movie> out = repo.findBy(Optional.empty(), Optional.empty(), Optional.empty());
        Assertions.assertEquals(11, out.size());
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void soloGenero_filtraYOrdena() {
        List<Movie> out = repo.findBy(Optional.of(Genre.AVENTURA), Optional.empty(), Optional.empty());
        Assertions.assertFalse(out.isEmpty());
        Assertions.assertTrue(out.stream().allMatch(m -> m.getGenre() == Genre.AVENTURA));
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void soloFrom_filtraDesdeAnioIncluido() {
        List<Movie> out = repo.findBy(Optional.empty(), Optional.of(2010), Optional.empty());
        Assertions.assertFalse(out.isEmpty());
        Assertions.assertTrue(out.stream().allMatch(m -> m.getYear() >= 2010));
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void soloTo_filtraHastaAnioIncluido() {
        List<Movie> out = repo.findBy(Optional.empty(), Optional.empty(), Optional.of(2000));
        Assertions.assertFalse(out.isEmpty());
        Assertions.assertTrue(out.stream().allMatch(m -> m.getYear() <= 2000));
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void rangoFromTo_inclusivo_filtraYOrdena() {
        List<Movie> out = repo.findBy(Optional.empty(), Optional.of(2000), Optional.of(2010));
        Assertions.assertFalse(out.isEmpty());
        for (Movie m : out) {
            Assertions.assertTrue(m.getYear() >= 2000 && m.getYear() <= 2010);
        }
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void combinado_generoYRange_filtraAmbos() {
        List<Movie> out = repo.findBy(Optional.of(Genre.CIENCIA_FICCION), Optional.of(2015), Optional.of(2022));
        Assertions.assertFalse(out.isEmpty());
        for (Movie m : out) {
            Assertions.assertEquals(Genre.CIENCIA_FICCION, m.getGenre());
            Assertions.assertTrue(m.getYear() >= 2015 && m.getYear() <= 2022);
        }
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void rangoInvertido_fromMayorQueTo_noLanzaYDevuelveListaValida() {
        // El contrato no especifica estrictamente qué hacer.
        // Al menos garantizamos: no NullPointer y lista válida (probablemente vacía).
        List<Movie> out = repo.findBy(Optional.of(Genre.DRAMA), Optional.of(2025), Optional.of(2000));
        Assertions.assertNotNull(out);
        // La implementación fake devuelve vacío para este caso.
        Assertions.assertTrue(out.isEmpty());
    }

    // ===== Helpers =====

    private void assertOrdenPorAnioLuegoTitulo(List<Movie> out) {
        List<Movie> sorted = new ArrayList<>(out);
        sorted.sort(Comparator
                .comparingInt(Movie::getYear)
                .thenComparing(Movie::getTitle, String.CASE_INSENSITIVE_ORDER));
        Assertions.assertEquals(sorted, out,
                "La lista debe venir ordenada por año y luego por título (ascendente).");
    }

    // ===== Fake en memoria que respeta el contrato =====

    private static class InMemoryMovieFilterRepository implements MovieFilterRepository {
        private final List<Movie> data;

        InMemoryMovieFilterRepository(List<Movie> seed) {
            this.data = Objects.requireNonNull(seed, "seed no puede ser null");
        }

        @Override
        public List<Movie> findBy(Optional<Genre> genre, Optional<Integer> fromYear, Optional<Integer> toYear) {
            // Normaliza límites; si ambos presentes y from > to => retorna vacío
            if (fromYear.isPresent() && toYear.isPresent() && fromYear.get() > toYear.get()) {
                return List.of();
            }

            return data.stream()
                    .filter(m -> genre.map(g -> m.getGenre() == g).orElse(true))
                    .filter(m -> fromYear.map(f -> m.getYear() >= f).orElse(true))
                    .filter(m -> toYear.map(t -> m.getYear() <= t).orElse(true))
                    .sorted(Comparator
                            .comparingInt(Movie::getYear)
                            .thenComparing(Movie::getTitle, String.CASE_INSENSITIVE_ORDER))
                    .collect(Collectors.toList());
        }
    }
}
