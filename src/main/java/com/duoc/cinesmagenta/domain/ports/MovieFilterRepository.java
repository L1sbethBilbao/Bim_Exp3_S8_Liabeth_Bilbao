package com.duoc.cinesmagenta.domain.ports;

//////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import java.util.List;
import java.util.Optional;

/**
 * Define el contrato para filtrar películas según distintos criterios.
 * Permite buscar por género y por rango de años opcionalmente.
 *
 * @author Lisbeth
 */

public interface MovieFilterRepository {


    List<Movie> findBy(Optional<Genre> genre, Optional<Integer> fromYear, Optional<Integer> toYear);
}