package com.duoc.cinesmagenta.presentation.view;

import com.duoc.cinesmagenta.application.usecase.FilterMoviesUseCase;
import com.duoc.cinesmagenta.application.usecase.FindMoviesByDirectorUseCase;
import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ListMoviesDialogTest {

    @org.mockito.Mock
    private FilterMoviesUseCase mockFilterUC;
    @org.mockito.Mock
    private FindMoviesByDirectorUseCase mockDirectorUC;

    /** Dialog de pruebas, con helpers para inyectar y acceder por reflexión (con setAccessible). */
    static class TestableListMoviesDialog extends ListMoviesDialog {
        TestableListMoviesDialog(JFrame owner) { super(owner); }

        void inject(FilterMoviesUseCase f, FindMoviesByDirectorUseCase d) {
            try {
                Field f1 = ListMoviesDialog.class.getDeclaredField("byGenreYearsUC");
                f1.setAccessible(true);
                f1.set(this, f);
                Field f2 = ListMoviesDialog.class.getDeclaredField("byDirectorUC");
                f2.setAccessible(true);
                f2.set(this, d);
            } catch (Exception e) { throw new RuntimeException(e); }
        }

        JTable table() {
            try {
                Field t = ListMoviesDialog.class.getDeclaredField("table");
                t.setAccessible(true);
                return (JTable) t.get(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }

        JSpinner spFrom() {
            try {
                Field f = ListMoviesDialog.class.getDeclaredField("spFrom");
                f.setAccessible(true);
                return (JSpinner) f.get(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }

        JSpinner spTo() {
            try {
                Field f = ListMoviesDialog.class.getDeclaredField("spTo");
                f.setAccessible(true);
                return (JSpinner) f.get(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }

        JTextField txtDirector() {
            try {
                Field f = ListMoviesDialog.class.getDeclaredField("txtDirector");
                f.setAccessible(true);
                return (JTextField) f.get(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }

        void call(String privateMethodName) {
            try {
                Method m = ListMoviesDialog.class.getDeclaredMethod(privateMethodName);
                m.setAccessible(true);
                m.invoke(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
    }

    private Movie mk(int id, String t, String d, int y, int mins, Genre g) {
        return new Movie(id, t, d, y, mins, g);
    }

    private TestableListMoviesDialog newDialogInjected() {
        TestableListMoviesDialog dlg = new TestableListMoviesDialog(new JFrame());
        dlg.setVisible(false); // no abrir UI en tests
        dlg.inject(mockFilterUC, mockDirectorUC);
        return dlg;
    }

    //  Nuevo test: verifica loadAll() con filtros vacíos (NO el constructor).
    @Test
    void loadAll_conFiltrosVacios_invocaUseCaseYLlenaTabla() {
        List<Movie> expected = Arrays.asList(
                mk(1, "A", "D1", 2001, 120, Genre.DRAMA),
                mk(2, "B", "D2", 2010, 100, Genre.ACCION)
        );
        when(mockFilterUC.execute(Optional.empty(), Optional.empty(), Optional.empty()))
                .thenReturn(expected);

        TestableListMoviesDialog dlg = newDialogInjected();

        // Invocamos el método privado loadAll() ya con mocks inyectados
        dlg.call("loadAll");

        JTable table = dlg.table();
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        Assertions.assertEquals(2, model.getRowCount());
        Assertions.assertEquals("A", model.getValueAt(0, 1));
        Assertions.assertEquals("B", model.getValueAt(1, 1));

        verify(mockFilterUC).execute(Optional.empty(), Optional.empty(), Optional.empty());
        verifyNoMoreInteractions(mockFilterUC);
    }

    @Test
    void doFilterByGenreYears_llenaTablaConResultados() {
        List<Movie> data = Arrays.asList(
                mk(1, "A", "Dir1", 2001, 120, Genre.DRAMA),
                mk(2, "B", "Dir2", 2010, 90, Genre.ACCION)
        );
        when(mockFilterUC.execute(any(), any(), any())).thenReturn(data);

        TestableListMoviesDialog dlg = newDialogInjected();
        dlg.call("doFilterByGenreYears");

        JTable table = dlg.table();
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        Assertions.assertEquals(2, model.getRowCount());
        Assertions.assertEquals("A", model.getValueAt(0, 1));
        Assertions.assertEquals("B", model.getValueAt(1, 1));
    }

    @Test
    void doFilterByGenreYears_muestraMensajeSiDesdeMayorQueHasta() {
        TestableListMoviesDialog dlg = newDialogInjected();

        dlg.spFrom().setValue(2025);
        dlg.spTo().setValue(2000);

        try (MockedStatic<JOptionPane> jop = mockStatic(JOptionPane.class)) {
            jop.when(() -> JOptionPane.showMessageDialog(any(), any(), any(), anyInt()))
                    .then(inv -> null);

            dlg.call("doFilterByGenreYears");

            jop.verify(() -> JOptionPane.showMessageDialog(
                    any(),
                    org.mockito.ArgumentMatchers.contains("Desde"),
                    any(),
                    eq(JOptionPane.WARNING_MESSAGE)
            ));
        }
    }

    @Test
    void doFilterByDirector_muestraMensajeSiTextoMuyCorto() {
        TestableListMoviesDialog dlg = newDialogInjected();
        dlg.txtDirector().setText("a"); // muy corto

        try (MockedStatic<JOptionPane> jop = mockStatic(JOptionPane.class)) {
            jop.when(() -> JOptionPane.showMessageDialog(any(), any(), any(), anyInt()))
                    .then(inv -> null);

            dlg.call("doFilterByDirector");

            jop.verify(() -> JOptionPane.showMessageDialog(
                    any(),
                    org.mockito.ArgumentMatchers.contains("2 caracteres"),
                    any(),
                    eq(JOptionPane.INFORMATION_MESSAGE)
            ));
        }
    }

    @Test
    void doFilterByDirector_llenaTablaConResultados() {
        List<Movie> data = Collections.singletonList(
                mk(5, "Matrix", "Wachowski", 1999, 136, Genre.CIENCIA_FICCION)
        );
        when(mockDirectorUC.execute(any(), any())).thenReturn(data);

        TestableListMoviesDialog dlg = newDialogInjected();
        dlg.txtDirector().setText("wa"); // válido

        dlg.call("doFilterByDirector");

        JTable table = dlg.table();
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        Assertions.assertEquals(1, model.getRowCount());
        Assertions.assertEquals("Matrix", model.getValueAt(0, 1));

        verify(mockDirectorUC).execute(any(), any());
    }
}
