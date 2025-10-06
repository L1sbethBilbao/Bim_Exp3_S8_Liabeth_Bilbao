package com.duoc.cinesmagenta.application.usecase;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.domain.ports.MovieFilterRepository;

import java.util.List;
import java.util.Optional;

/**
 * Caso de uso para filtrar películas según género y rango de años.
 * Recibe los criterios opcionales y delega la búsqueda al repositorio.
 *
 * @author Lisbeth
 */

public class FilterMoviesUseCase {

    private final MovieFilterRepository repo;

    public FilterMoviesUseCase(MovieFilterRepository repo) {
        this.repo = repo;
    }

    public List<Movie> execute(Optional<Genre> genre, Optional<Integer> fromYear, Optional<Integer> toYear) {
        // Sanitiza mínimos: si from > to, el diálogo ya avisará; aquí solo delegamos.
        return repo.findBy(genre, fromYear, toYear);
    }
}