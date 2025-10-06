package com.duoc.cinesmagenta.application.usecase;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.application.dto.MovieResponse;
import com.duoc.cinesmagenta.application.mapper.MovieMapper;
import com.duoc.cinesmagenta.domain.ports.MovieRepository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Caso de uso para listar todas las películas registradas.
 * Obtiene los datos del repositorio y los convierte a formato de respuesta.
 *
 * @author Lisbeth
 */

public class ListMoviesUseCase {
    private final MovieRepository repo;

    public ListMoviesUseCase(MovieRepository repo) { this.repo = repo; }

    public List<MovieResponse> execute() {
        return repo.findAll().stream()
                .map(MovieMapper::toResponse)
                .collect(Collectors.toList());
    }
}