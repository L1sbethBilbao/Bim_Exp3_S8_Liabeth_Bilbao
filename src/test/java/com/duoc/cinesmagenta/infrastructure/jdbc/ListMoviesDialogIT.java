package com.duoc.cinesmagenta.infrastructure.jdbc;

import com.duoc.cinesmagenta.application.usecase.FilterMoviesUseCase;
import com.duoc.cinesmagenta.application.usecase.FindMoviesByDirectorUseCase;
import com.duoc.cinesmagenta.presentation.view.ListMoviesDialog;

import java.awt.GraphicsEnvironment;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.function.Supplier;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ListMoviesDialogIT {

    static class TestableListMoviesDialog extends ListMoviesDialog {
        TestableListMoviesDialog(JFrame owner) { super(owner); }
        void inject(FilterMoviesUseCase byGenreYearsUC, FindMoviesByDirectorUseCase byDirectorUC) {
            try {
                Field f1 = ListMoviesDialog.class.getDeclaredField("byGenreYearsUC");
                f1.setAccessible(true);
                f1.set(this, byGenreYearsUC);
                Field f2 = ListMoviesDialog.class.getDeclaredField("byDirectorUC");
                f2.setAccessible(true);
                f2.set(this, byDirectorUC);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
        JTable table() {
            try {
                Field t = ListMoviesDialog.class.getDeclaredField("table");
                t.setAccessible(true);
                return (JTable) t.get(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
        void setDirectorText(String s) {
            try {
                Field f = ListMoviesDialog.class.getDeclaredField("txtDirector");
                f.setAccessible(true);
                Object txt = f.get(this);
                txt.getClass().getMethod("setText", String.class).invoke(txt, s);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
        void setFromTo(Integer from, Integer to) {
            try {
                Field fFrom = ListMoviesDialog.class.getDeclaredField("spFrom");
                Field fTo   = ListMoviesDialog.class.getDeclaredField("spTo");
                fFrom.setAccessible(true);
                fTo.setAccessible(true);
                Object spFrom = fFrom.get(this);
                Object spTo   = fTo.get(this);
                spFrom.getClass().getMethod("setValue", Object.class).invoke(spFrom, from);
                spTo.getClass().getMethod("setValue", Object.class).invoke(spTo, to);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
        void callDoFilterByGenreYears() {
            try {
                Method m = ListMoviesDialog.class.getDeclaredMethod("doFilterByGenreYears");
                m.setAccessible(true);
                m.invoke(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
        void callDoFilterByDirector() {
            try {
                Method m = ListMoviesDialog.class.getDeclaredMethod("doFilterByDirector");
                m.setAccessible(true);
                m.invoke(this);
            } catch (Exception e) { throw new RuntimeException(e); }
        }
    }

    @Test
    void visual_mockIntegration_abreYFiltraConReposJDBCReales_sinBD() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "Salta en modo headless");

        Connection cn = Mockito.mock(Connection.class);

        // 1) loadAll / primer filtro vacío -> 2 filas
        PreparedStatement ps1 = Mockito.mock(PreparedStatement.class);
        ResultSet rs1 = Mockito.mock(ResultSet.class);
        Mockito.when(rs1.next()).thenReturn(true, true, false);
        Mockito.when(rs1.getInt("id")).thenReturn(1, 2);
        Mockito.when(rs1.getString("titulo")).thenReturn("Alpha", "Beta");
        Mockito.when(rs1.getString("director")).thenReturn("Dir A", "Dir B");
        Mockito.when(rs1.getInt("anio")).thenReturn(2001, 2010);
        Mockito.when(rs1.getInt("duracion")).thenReturn(100, 120);
        Mockito.when(rs1.getString("genero")).thenReturn("DRAMA", "ACCION");
        Mockito.when(ps1.executeQuery()).thenReturn(rs1);

        // 2) Filtro género/años -> 1 fila
        PreparedStatement ps2 = Mockito.mock(PreparedStatement.class);
        ResultSet rs2 = Mockito.mock(ResultSet.class);
        Mockito.when(rs2.next()).thenReturn(true, false);
        Mockito.when(rs2.getInt("id")).thenReturn(3);
        Mockito.when(rs2.getString("titulo")).thenReturn("Gamma");
        Mockito.when(rs2.getString("director")).thenReturn("Dir C");
        Mockito.when(rs2.getInt("anio")).thenReturn(2016);
        Mockito.when(rs2.getInt("duracion")).thenReturn(90);
        Mockito.when(rs2.getString("genero")).thenReturn("DRAMA");
        Mockito.when(ps2.executeQuery()).thenReturn(rs2);

        // 3) Filtro director -> 1 fila
        PreparedStatement ps3 = Mockito.mock(PreparedStatement.class);
        ResultSet rs3 = Mockito.mock(ResultSet.class);
        Mockito.when(rs3.next()).thenReturn(true, false);
        Mockito.when(rs3.getInt("id")).thenReturn(4);
        Mockito.when(rs3.getString("titulo")).thenReturn("Delta");
        Mockito.when(rs3.getString("director")).thenReturn("Denis Villeneuve");
        Mockito.when(rs3.getInt("anio")).thenReturn(2021);
        Mockito.when(rs3.getInt("duracion")).thenReturn(155);
        Mockito.when(rs3.getString("genero")).thenReturn("CIENCIA_FICCION");
        Mockito.when(ps3.executeQuery()).thenReturn(rs3);

        // Orden esperado: filtro vacío -> filtro por rango -> filtro por director
        Mockito.when(cn.prepareStatement(Mockito.anyString())).thenReturn(ps1, ps2, ps3);

        Supplier<Connection> supplier = () -> cn;

        FilterMoviesUseCase byGenreYearsUC =
                new FilterMoviesUseCase(new JdbcMovieFilterRepository(supplier));
        FindMoviesByDirectorUseCase byDirectorUC =
                new FindMoviesByDirectorUseCase(new JdbcMovieDirectorRepository(supplier));

        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame("IT Test");
            frame.setSize(800, 600);

            TestableListMoviesDialog dlg = new TestableListMoviesDialog(frame);
            dlg.inject(byGenreYearsUC, byDirectorUC);
            dlg.setModal(false);
            dlg.setLocationRelativeTo(null);
            dlg.setVisible(true);

            DefaultTableModel model = (DefaultTableModel) dlg.table().getModel();

            //  Fuerzo la primera carga con NUESTROS use cases (equivale a loadAll pero ya inyectados)
            dlg.callDoFilterByGenreYears();

            // Ahora sí: 2 filas (Alpha, Beta)
            assertEquals(2, model.getRowCount());
            assertEquals("Alpha", model.getValueAt(0, 1));
            assertEquals("Beta",  model.getValueAt(1, 1));

            // Filtro por género/años → 1 fila (Gamma)
            dlg.setFromTo(2015, 2020);
            dlg.callDoFilterByGenreYears();
            assertEquals(1, model.getRowCount());
            assertEquals("Gamma", model.getValueAt(0, 1));

            // Filtro por director → 1 fila (Delta)
            dlg.setDirectorText("den");
            dlg.callDoFilterByDirector();
            assertEquals(1, model.getRowCount());
            assertEquals("Delta", model.getValueAt(0, 1));

            dlg.dispose();
            frame.dispose();
        });
    }
}
