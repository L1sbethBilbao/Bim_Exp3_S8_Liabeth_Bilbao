package com.duoc.cinesmagenta.domain.ports;

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import java.text.Normalizer;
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
 * Contract test para MovieDirectorRepository.
 * Usa un fake en memoria para validar:
 * - Filtro por directorLike (parcial, case-insensitive, con trim).
 * - Filtro por género (opcional).
 * - Combinación director + género.
 * - Orden por año y luego título (asc).
 */
class MovieDirectorRepositoryTest {

    private MovieDirectorRepository repo;

    @BeforeEach
    void setUp() {
        // Seed variado; incluye empate de año para probar orden por título
        List<Movie> seed = List.of(
                new Movie(1,  "Memento",             "Christopher Nolan", 2000, 113, Genre.DRAMA),
                new Movie(2,  "Inception",           "Christopher Nolan", 2010, 148, Genre.ACCION),
                new Movie(3,  "Z Title",             "Christopher Nolan", 2010, 100, Genre.ACCION),
                new Movie(4,  "Dunkirk",             "Christopher Nolan", 2017, 106, Genre.ACCION),
                new Movie(5,  "Arrival",             "Denis Villeneuve", 2016, 116, Genre.CIENCIA_FICCION),
                new Movie(6,  "Dune",                "Denis Villeneuve", 2021, 155, Genre.CIENCIA_FICCION),
                new Movie(7,  "Prisoners",           "Denis Villeneuve", 2013, 153, Genre.DRAMA),
                new Movie(8,  "Ready Player One",    "Steven Spielberg", 2018, 140, Genre.AVENTURA),
                new Movie(9,  "The Lost World",      "Steven Spielberg", 1997, 129, Genre.AVENTURA),
                new Movie(10, "Indiana Jones",       "Steven Spielberg", 1981, 115, Genre.AVENTURA),
                new Movie(11, "Otro Drama",          "Álvaro Pérez",     1999, 101, Genre.DRAMA) // acento para probar normalización
        );
        repo = new InMemoryMovieDirectorRepository(seed);
    }

    @Test
    void sinFiltros_retornaTodoOrdenadoPorAnioYLuegoTitulo() {
        List<Movie> out = repo.findByDirector(Optional.empty(), Optional.empty());
        Assertions.assertEquals(11, out.size());
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void soloDirectorLike_caseInsensitive_yTrim() {
        // '  nOlAn  ' -> debe coincidir con "Christopher Nolan"
        List<Movie> out = repo.findByDirector(Optional.of("  nOlAn  "), Optional.empty());
        Assertions.assertFalse(out.isEmpty());
        // coherencia: todos los directores contienen 'nolan' (case-insensitive)
        for (Movie m : out) {
            Assertions.assertTrue(containsIgnoreCaseNormalized(m.getDirector(), "nolan"));
        }
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void soloGenero_filtraYOrdena() {
        List<Movie> out = repo.findByDirector(Optional.empty(), Optional.of(Genre.AVENTURA));
        Assertions.assertFalse(out.isEmpty());
        Assertions.assertTrue(out.stream().allMatch(m -> m.getGenre() == Genre.AVENTURA));
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void combinado_directorYGenero_filtraAmbos_yCoherencia() {
        List<Movie> out = repo.findByDirector(Optional.of("denis"), Optional.of(Genre.CIENCIA_FICCION));
        Assertions.assertFalse(out.isEmpty());
        for (Movie m : out) {
            Assertions.assertTrue(containsIgnoreCaseNormalized(m.getDirector(), "denis"));
            Assertions.assertEquals(Genre.CIENCIA_FICCION, m.getGenre());
        }
        assertOrdenPorAnioLuegoTitulo(out);
    }

    @Test
    void sinResultados_listaVacia() {
        List<Movie> out = repo.findByDirector(Optional.of("xxx-no-existe"), Optional.of(Genre.TERROR));
        Assertions.assertNotNull(out);
        Assertions.assertTrue(out.isEmpty());
    }

    @Test
    void empateDeAnio_usaTituloParaOrdenSecundario() {
        // Para Nolan en 2010 tenemos "Inception" y "Z Title"; debe ir primero "Inception"
        List<Movie> out = repo.findByDirector(Optional.of("nolan"), Optional.of(Genre.ACCION));
        Assertions.assertTrue(out.size() >= 2);
        // filtra solo los de 2010 para el chequeo fino
        List<Movie> y2010 = out.stream().filter(m -> m.getYear() == 2010).toList();
        // orden esperado por título ascendente
        List<String> titulos = y2010.stream().map(Movie::getTitle).toList();
        List<String> sorted = new ArrayList<>(titulos);
        sorted.sort(String.CASE_INSENSITIVE_ORDER);
        Assertions.assertEquals(sorted, titulos,
                "En empate de año, debe ordenar por título ascendente");
    }

    // ===== Helpers de aserción =====

    private void assertOrdenPorAnioLuegoTitulo(List<Movie> out) {
        List<Movie> sorted = new ArrayList<>(out);
        sorted.sort(Comparator
                .comparingInt(Movie::getYear)
                .thenComparing(Movie::getTitle, String.CASE_INSENSITIVE_ORDER));

        Assertions.assertEquals(sorted, out,
                "La lista debe venir ordenada por año y luego por título (ascendente).");
    }

    private boolean containsIgnoreCaseNormalized(String text, String needle) {
        if (text == null || needle == null) return false;
        String t = normalize(text).toLowerCase(Locale.ROOT);
        String n = normalize(needle).toLowerCase(Locale.ROOT);
        return t.contains(n);
    }

    private String normalize(String s) {
        // Normaliza diacríticos (Á, É, Í, Ó, Ú, Ñ) para comparar de forma robusta
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    // ===== Fake en memoria que respeta el contrato del puerto =====

    private static class InMemoryMovieDirectorRepository implements MovieDirectorRepository {
        private final List<Movie> data;

        InMemoryMovieDirectorRepository(List<Movie> seed) {
            this.data = Objects.requireNonNull(seed, "seed no puede ser null");
        }

        @Override
        public List<Movie> findByDirector(Optional<String> directorLike, Optional<Genre> genre) {
            final String needle = directorLike
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(s -> normalizeStatic(s).toLowerCase(Locale.ROOT))
                    .orElse(null);

            return data.stream()
                    .filter(m -> {
                        boolean okDirector = (needle == null) ||
                                (m.getDirector() != null &&
                                        normalizeStatic(m.getDirector()).toLowerCase(Locale.ROOT).contains(needle));
                        boolean okGenre = genre.map(g -> m.getGenre() == g).orElse(true);
                        return okDirector && okGenre;
                    })
                    .sorted(Comparator
                            .comparingInt(Movie::getYear)
                            .thenComparing(Movie::getTitle, String.CASE_INSENSITIVE_ORDER))
                    .collect(Collectors.toList());
        }

        private static String normalizeStatic(String s) {
            return Normalizer.normalize(s, Normalizer.Form.NFD)
                    .replaceAll("\\p{M}+", "");
        }
    }
}
