package com.duoc.cinesmagenta.presentation.view;

import org.junit.jupiter.api.Test;

import javax.swing.table.TableModel;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MovieTableModelTest {

    private static Class<?> dtoClass() {
        try {
            return Class.forName("com.duoc.cinesmagenta.application.dto.MovieResponse");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("No se encontró MovieResponse (DTO).", e);
        }
    }

    private static Object newDto(int id, String titulo, String director, int anio, int duracion, String genero) {
        Class<?> dto = dtoClass();
        // Intento 1: ctor (int,String,String,int,int,String)
        for (Constructor<?> c : dto.getDeclaredConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            if (p.length == 6
                    && isIntLike(p[0]) && p[1] == String.class && p[2] == String.class
                    && isIntLike(p[3]) && isIntLike(p[4]) && p[5] == String.class) {
                try {
                    c.setAccessible(true);
                    return c.newInstance(id, titulo, director, anio, duracion, genero);
                } catch (Exception ignore) {}
            }
        }
        // Intento 2: ctor vacío + set de fields comunes
        try {
            Object o = dto.getDeclaredConstructor().newInstance();
            setIfExists(o, "id", id);
            setIfExists(o, "codigo", id);
            setIfExists(o, "titulo", titulo);
            setIfExists(o, "title", titulo);
            setIfExists(o, "director", director);
            setIfExists(o, "anio", anio);
            setIfExists(o, "year", anio);
            setIfExists(o, "duracion", duracion);
            setIfExists(o, "durationMinutes", duracion);
            setIfExists(o, "genero", genero);
            setIfExists(o, "genre", genero);
            return o;
        } catch (Exception e) {
            throw new IllegalStateException("No pude instanciar MovieResponse por reflexión.", e);
        }
    }

    private static boolean isIntLike(Class<?> c) {
        return c == int.class || c == Integer.class;
    }

    private static void setIfExists(Object target, String field, Object value) {
        try {
            Field f = target.getClass().getDeclaredField(field);
            f.setAccessible(true);
            f.set(target, value);
        } catch (NoSuchFieldException ignored) {
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static Field listFieldInModel() {
        for (Field f : MovieTableModel.class.getDeclaredFields()) {
            if (List.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new IllegalStateException("No se encontró un campo List<?> en MovieTableModel.");
    }

    private static MovieTableModel newModelWith(List<?> data) {
        try {
            MovieTableModel m = new MovieTableModel(); // ctor por defecto
            Field list = listFieldInModel();
            list.set(m, new ArrayList<>(data));
            return m;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void rowCount_listaVaciaYConDatos() {
        MovieTableModel m1 = newModelWith(Collections.emptyList());
        assertEquals(0, m1.getRowCount());

        MovieTableModel m2 = newModelWith(Arrays.asList(
                newDto(1, "A", "D1", 2000, 100, "DRAMA"),
                newDto(2, "B", "D2", 2010,  90, "ACCION"),
                newDto(3, "C", "D3", 2020,  80, "COMEDIA")
        ));
        assertEquals(3, m2.getRowCount());
    }

    @Test
    void getColumnClass_todasLasColumnas_coherenteConLosValores() {
        MovieTableModel m = newModelWith(Collections.singletonList(
                newDto(10, "Alpha", "Dir", 1999, 110, "DRAMA")
        ));
        for (int c = 0; c < m.getColumnCount(); c++) {
            Object cell = m.getValueAt(0, c);
            Class<?> expected = (cell == null ? Object.class : cell.getClass());
            assertEquals(expected, m.getColumnClass(c), "columnClass incoherente en col " + c);
        }
    }

    @Test
    void getValueAt_todasLasColumnas_devuelveDatosEsperados() {
        Object dto = newDto(10, "Alpha", "Dir", 1999, 110, "DRAMA");
        MovieTableModel m = newModelWith(Collections.singletonList(dto));

        assertEquals(10,      m.getValueAt(0, 0));
        assertEquals("Alpha", m.getValueAt(0, 1));
        assertEquals("Dir",   m.getValueAt(0, 2));
        assertEquals(1999,    m.getValueAt(0, 3));
        assertEquals(110,     m.getValueAt(0, 4));
        assertEquals("DRAMA", m.getValueAt(0, 5));
    }

    @Test
    void isCellEditable_y_setValueAt_siEditable_reflejaCambios_siNoEditable_noCambia() {
        Object dto = newDto(10, "Alpha", "Dir", 1999, 110, "DRAMA");
        MovieTableModel m = newModelWith(Collections.singletonList(dto));

        for (int c = 0; c < m.getColumnCount(); c++) {
            final int col = c; // <- FIX: variable efectivamente final para lambdas

            Object before = m.getValueAt(0, col);
            boolean editable = m.isCellEditable(0, col);

            if (editable) {
                Object newVal = valueCompatible(before);
                assertDoesNotThrow(() -> m.setValueAt(newVal, 0, col),
                        "setValueAt lanza excepción en col " + col);
                assertEquals(newVal, m.getValueAt(0, col),
                        "setValueAt no se reflejó en getValueAt col " + col);
            } else {
                Object newVal = valueCompatible(before);
                try {
                    m.setValueAt(newVal, 0, col);
                } catch (Exception ignored) { }
                assertEquals(before, m.getValueAt(0, col),
                        "col " + col + " no editable debería conservar valor");
            }
        }
    }

    @Test
    void reemplazarDatos_porReflexion_actualizaLectura() throws Exception {
        MovieTableModel m = newModelWith(Collections.emptyList());
        assertEquals(0, m.getRowCount());

        Field list = listFieldInModel();
        @SuppressWarnings("unchecked")
        List<Object> backing = (List<Object>) list.get(m);
        backing.clear();
        backing.add(newDto(1, "A", "D1", 2000, 100, "DRAMA"));

        assertEquals(1, m.getRowCount());
        assertEquals("A", m.getValueAt(0, 1));
    }

    private static Object valueCompatible(Object before) {
        if (before == null) return null;
        if (before instanceof Integer i) return i + 1;
        if (before instanceof String s)  return s + "_X";
        return before;
    }
}
