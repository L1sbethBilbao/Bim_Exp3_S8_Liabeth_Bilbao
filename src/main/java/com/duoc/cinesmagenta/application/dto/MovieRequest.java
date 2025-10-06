package com.duoc.cinesmagenta.application.dto;

/////Lisbeth_Bilbao_Semana_8_modificada

/**
 * Representa los datos necesarios para crear o actualizar una película.
 * Contiene información básica como título, director, año, duración y género.
 *
 * @author Lisbeth
 */

public class MovieRequest {
    public Integer id;
    public String title;
    public String director;
    public int year;
    public int durationMinutes;
    public String genre;
}