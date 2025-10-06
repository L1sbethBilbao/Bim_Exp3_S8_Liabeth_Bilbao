package com.duoc.cinesmagenta.domain.ports;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import java.util.List;
import java.util.Optional;

/**
 * Define el contrato para buscar películas según su director.
 * Permite filtrar por nombre parcial del director y, opcionalmente, por género.
 *
 * @author Lisbeth
 */

public interface MovieDirectorRepository {


    List<Movie> findByDirector(Optional<String> directorLike, Optional<Genre> genre);
}