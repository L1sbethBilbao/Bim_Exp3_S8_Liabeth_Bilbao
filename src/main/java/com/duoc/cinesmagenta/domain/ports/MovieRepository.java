package com.duoc.cinesmagenta.domain.ports;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.model.Movie;
import java.util.List;
import java.util.Optional;

/**
 * Define las operaciones principales para gestionar películas en el sistema.
 * Incluye métodos para crear, actualizar, eliminar, buscar y listar registros.
 *
 * @author Lisbeth
 */

public interface MovieRepository {
    int create(Movie movie);
    boolean update(Movie movie);
    boolean delete(int id);
    Optional<Movie> findById(int id);
    List<Movie> findAll();
    List<Movie> findByTitleLike(String like);
}