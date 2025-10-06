package com.duoc.cinesmagenta.application.usecase;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.domain.ports.MovieDirectorRepository;
import java.util.List;
import java.util.Optional;

/**
 * Caso de uso para buscar películas por nombre de director y, opcionalmente, por género.
 * Envía los filtros al repositorio para obtener la lista de resultados.
 *
 * @author Lisbeth
 */

public class FindMoviesByDirectorUseCase {

    private final MovieDirectorRepository repo;

    public FindMoviesByDirectorUseCase(MovieDirectorRepository repo) {
        this.repo = repo;
    }

    public List<Movie> execute(Optional<String> directorLike, Optional<Genre> genre) {
        return repo.findByDirector(directorLike, genre);
    }
}