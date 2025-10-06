package com.duoc.cinesmagenta.domain.model;

import java.time.Year;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Cobertura enfocada a:
 *  - equals(Object): todas las ramas (mismo objeto, distinto tipo, id null, ids diferentes, mismo id).
 *  - hashCode(): consistencia con equals para ids iguales (devuelve constante 31, pero debe ser igual).
 *  - Constructor: validaciones de título, director, año, duración y género (todas las excepciones).
 */
class MovieTest {

    // Para evitar adivinar un nombre del enum, tomamos el primero disponible.
    // Si prefieres uno específico (p.ej. Genre.ACCION).
    private static final Genre ANY_GENRE = Genre.values()[0];

    // ---------- Helpers ----------
    private static Movie mk(Integer id) {
        return new Movie(
                id,
                "Titulo",
                "Director",
                Year.now().getValue(),
                100,
                ANY_GENRE
        );
    }

    // ---------- equals / hashCode ----------

    @Test
    @DisplayName("equals: mismo objeto → true")
    void equals_mismoObjeto_true() {
        Movie a = mk(1);
        assertEquals(a, a);
    }

    @Test
    @DisplayName("equals: objeto de otro tipo → false")
    void equals_otroTipo_false() {
        Movie a = mk(1);
        assertNotEquals(a, "no soy una Movie");
    }

    @Test
    @DisplayName("equals: id == null → false (aunque el otro también tenga id null)")
    void equals_idNull_false_incluso_si_ambos_null() {
        Movie a = mk(null);
        Movie b = mk(null);
        assertNotEquals(a, b);
    }

    @Test
    @DisplayName("equals: ids diferentes (no null) → false")
    void equals_idsDiferentes_false() {
        Movie a = mk(1);
        Movie b = mk(2);
        assertNotEquals(a, b);
    }

    @Test
    @DisplayName("equals: mismo id (no null) → true y hashCode consistente")
    void equals_mismoId_true_y_hashCode_consistente() {
        Movie a = mk(7);
        Movie b = mk(7);
        assertEquals(a, b);
        // hashCode() devuelve 31 (constante), pero debe ser igual si equals es true
        assertEquals(a.hashCode(), b.hashCode());
    }

    // ---------- Constructor: casos válidos / inválidos ----------

    @Test
    @DisplayName("Constructor válido no lanza excepción")
    void constructor_valido_ok() {
        assertDoesNotThrow(() ->
                new Movie(1, "Titulo", "Director",
                        Year.now().getValue(), 90, ANY_GENRE));
    }

    @Test
    @DisplayName("Constructor: título null → IAE")
    void constructor_titulo_null() {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, null, "Director",
                        Year.now().getValue(), 90, ANY_GENRE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    @DisplayName("Constructor: título en blanco → IAE")
    void constructor_titulo_blanco(String blank) {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, blank, "Director",
                        Year.now().getValue(), 90, ANY_GENRE));
    }

    @Test
    @DisplayName("Constructor: director null → IAE")
    void constructor_director_null() {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, "Titulo", null,
                        Year.now().getValue(), 90, ANY_GENRE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    @DisplayName("Constructor: director en blanco → IAE")
    void constructor_director_blanco(String blank) {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, "Titulo", blank,
                        Year.now().getValue(), 90, ANY_GENRE));
    }

    @Test
    @DisplayName("Constructor: año < 1888 → IAE")
    void constructor_anio_menor_1888() {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, "Titulo", "Director",
                        1800, 90, ANY_GENRE));
    }

    @Test
    @DisplayName("Constructor: año > año actual → IAE")
    void constructor_anio_mayor_actual() {
        int futuro = Year.now().getValue() + 1;
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, "Titulo", "Director",
                        futuro, 90, ANY_GENRE));
    }

    @Test
    @DisplayName("Constructor: duración negativa → IAE")
    void constructor_duracion_negativa() {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, "Titulo", "Director",
                        Year.now().getValue(), -1, ANY_GENRE));
    }

    @Test
    @DisplayName("Constructor: duración > 999 → IAE")
    void constructor_duracion_mayor_999() {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, "Titulo", "Director",
                        Year.now().getValue(), 1000, ANY_GENRE));
    }

    @Test
    @DisplayName("Constructor: género null → IAE")
    void constructor_genero_null() {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, "Titulo", "Director",
                        Year.now().getValue(), 90, null));
    }


    // --- COBERTURA EXPLÍCITA DE equals(Object) ---
    @Test
    void equals_null_false() {
        Movie a = mk(1);
        assertFalse(a.equals(null)); // rama instanceof false
    }

    @Test
    void equals_mismo_objeto_true() {
        Movie a = mk(1);
        assertTrue(a.equals(a)); // rama this == o
    }

    @Test
    void equals_otro_tipo_false() {
        Movie a = mk(1);
        assertFalse(a.equals("no-movie")); // rama instanceof false
    }

    @Test
    void equals_ids_diferentes_false() {
        Movie a = mk(1);
        Movie b = mk(2);
        assertFalse(a.equals(b)); // id !=
    }

    @Test
    void equals_id_null_en_izquierda_false() {
        Movie a = mk(null);
        Movie b = mk(5);
        assertFalse(a.equals(b)); // id == null
    }

    @Test
    void equals_id_null_en_derecha_false() {
        Movie a = mk(5);
        Movie b = mk(null);
        assertFalse(a.equals(b)); // m.id == null → Objects.equals false
    }

    @Test
    void equals_ids_iguales_true_y_hashCode_consistente() {
        Movie a = mk(7);
        Movie b = mk(7);
        assertTrue(a.equals(b));                 // true
        assertEquals(a.hashCode(), b.hashCode()); // consistencia
    }

    // --- BORDES DEL CONSTRUCTOR (para subir ramas del 72%) ---
    @Test
    void constructor_borde_anio_1888_valido() {
        assertDoesNotThrow(() -> new Movie(1, "T", "D", 1888, 10, ANY_GENRE));
    }

    @Test
    void constructor_borde_anio_actual_valido() {
        int current = Year.now().getValue();
        assertDoesNotThrow(() -> new Movie(1, "T", "D", current, 10, ANY_GENRE));
    }

    @Test
    @DisplayName("Constructor: duración == 0 → IAE")
    void constructor_borde_duracion_0_invalido() {
        assertThrows(IllegalArgumentException.class, () ->
                new Movie(1, "T", "D", Year.now().getValue(), 0, ANY_GENRE)
        );
    }

    @Test
    @DisplayName("Constructor: duración == 1 válido")
    void constructor_borde_duracion_1_valido() {
        assertDoesNotThrow(() ->
                new Movie(1, "T", "D", Year.now().getValue(), 1, ANY_GENRE)
        );
    }

    @Test
    void constructor_borde_duracion_999_valido() {
        assertDoesNotThrow(() -> new Movie(1, "T", "D", Year.now().getValue(), 999, ANY_GENRE));
    }

    // ===== Helpers válidos para tu modelo =====
    private Genre g() {
        // Toma cualquier valor definido en el enum (el primero).
        // Esto evita adivinar el nombre exacto del enum (ACTION, DRAMA, etc.)
        return Genre.values()[0];
    }

    private Movie m(Integer id) {
        // Ajusta los literales si tu constructor tiene más validaciones
        return new Movie(id, "A", "B", 2000, 120, g());
    }

    // ==========================
// TESTS DE EQUALS/HASHCODE
// ==========================
    @Test
    void equals_sameObject_returnsTrue() {
        Movie a = m(1);
        assertTrue(a.equals(a));
    }

    @Test
    void equals_nullObject_returnsFalse() {
        Movie a = m(1);
        assertFalse(a.equals(null));
    }

    @Test
    void equals_differentType_returnsFalse() {
        Movie a = m(1);
        String notMovie = "no soy película";
        assertFalse(a.equals(notMovie));
    }

    @Test
    void equals_nullId_returnsFalse() {
        Movie a = m(null);
        Movie b = m(1);
        assertFalse(a.equals(b));
    }

    @Test
    void equals_sameId_returnsTrue() {
        Movie a = m(10);
        Movie b = m(10);
        assertTrue(a.equals(b));
        assertTrue(b.equals(a));
        assertEquals(31, a.hashCode());
    }

    @Test
    void equals_differentId_returnsFalse() {
        Movie a = m(10);
        Movie b = m(11);
        assertFalse(a.equals(b));
        assertFalse(b.equals(a));
    }

}
