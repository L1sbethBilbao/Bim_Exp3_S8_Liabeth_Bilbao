package com.duoc.cinesmagenta.application.usecase;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.domain.ports.MovieRepository;

/**
 * Caso de uso para eliminar una película por su identificador.
 * Llama al repositorio para borrar el registro y devuelve el resultado.
 *
 * @author Lisbeth
 */

public class DeleteMovieUseCase {
    private final MovieRepository repo;

    public DeleteMovieUseCase(MovieRepository repo) { this.repo = repo; }

    public boolean execute(int id) {
        return repo.delete(id);
    }
}