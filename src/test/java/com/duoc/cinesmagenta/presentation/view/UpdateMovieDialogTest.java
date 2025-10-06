package com.duoc.cinesmagenta.presentation.view;

import com.duoc.cinesmagenta.application.dto.MovieResponse;
import com.duoc.cinesmagenta.presentation.controller.MovieController;
import org.junit.jupiter.api.*;

import javax.swing.*;
import java.awt.*;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UpdateMovieDialogTest {

    /** Subclase testeable: intercepta los mensajes y evita JOptionPane real */
    static class TestableUpdateMovieDialog extends UpdateMovieDialog {
        String lastMsg, lastTitle; int lastType = -1;
        TestableUpdateMovieDialog(JFrame owner, MovieController c) { super(owner, c); }
        @Override protected void showMessage(String msg) { this.lastMsg = msg; this.lastTitle = null; this.lastType = -1; }
        @Override protected void showMessage(String msg, String title, int type) { this.lastMsg = msg; this.lastTitle = title; this.lastType = type; }
    }

    private JFrame owner;
    private MovieController controller;

    @BeforeAll
    static void skipIfHeadless() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Skipping Swing dialog tests in headless env");
    }

    @BeforeEach
    void setUp() throws Exception {
        controller = mock(MovieController.class);
        AtomicReference<JFrame> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) {}
            ref.set(new JFrame("owner"));
        });
        owner = ref.get();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (owner != null) SwingUtilities.invokeAndWait(owner::dispose);
    }

    // ---------- onLoad ----------

    @Test
    void onLoad_idNoNumerico_muestraValidacion() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        JTextField txtId = getNthTextField(dlg, 0);
        JButton btnCargar = findButton(dlg, "Cargar");

        SwingUtilities.invokeAndWait(() -> {
            txtId.setText("abc");
            btnCargar.doClick();
        });

        assertEquals("Validación", dlg.lastTitle);
        assertEquals("El ID debe ser numérico.", dlg.lastMsg);
        verifyNoInteractions(controller);
    }

    @Test
    void onLoad_idInexistente_muestraValidacion() throws Exception {
        when(controller.getByIdOpt(77)).thenReturn(Optional.empty());

        TestableUpdateMovieDialog dlg = create(owner, controller);
        JTextField txtId = getNthTextField(dlg, 0);
        JButton btnCargar = findButton(dlg, "Cargar");

        SwingUtilities.invokeAndWait(() -> {
            txtId.setText("77");
            btnCargar.doClick();
        });

        assertEquals("Validación", dlg.lastTitle);
        assertEquals("No existe película con ID 77.", dlg.lastMsg);
    }

    @Test
    void onLoad_ok_rellenaCampos_yBloqueaId() throws Exception {
        MovieResponse r = new MovieResponse();
        r.id = 5; r.title = "Matrix"; r.director = "Lana"; r.year = 1999; r.durationMinutes = 136; r.genre = "CIENCIA_FICCION";
        when(controller.getByIdOpt(5)).thenReturn(Optional.of(r));

        TestableUpdateMovieDialog dlg = create(owner, controller);

        JTextField txtId       = getNthTextField(dlg, 0);
        JTextField txtTitulo   = getNthTextField(dlg, 1);
        JTextField txtDirector = getNthTextField(dlg, 2);
        JSpinner spAnio        = getNthSpinner(dlg, 0);
        JSpinner spDur         = getNthSpinner(dlg, 1);
        JComboBox<?> cbGenero  = getFirstCombo(dlg);
        JButton btnCargar      = findButton(dlg, "Cargar");

        SwingUtilities.invokeAndWait(() -> {
            txtId.setText("5");
            btnCargar.doClick();
        });

        assertEquals("Matrix", txtTitulo.getText());
        assertEquals("Lana", txtDirector.getText());
        assertEquals(1999, ((Number)spAnio.getValue()).intValue());
        assertEquals(136,  ((Number)spDur.getValue()).intValue());
        assertEquals("CIENCIA_FICCION", cbGenero.getSelectedItem());
        assertFalse(txtId.isEnabled());
        assertFalse(btnCargar.isEnabled());
    }

    // ---------- onUpdate ----------

    @Test
    void onUpdate_idCero_muestraValidacion() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        fillForm(dlg, 0, "T", "D", 2000, 100, "DRAMA");
        JButton btnGuardar = findButton(dlg, "Guardar cambios");

        SwingUtilities.invokeAndWait(btnGuardar::doClick);

        assertEquals("Validación", dlg.lastTitle);
        assertEquals("El ID debe ser mayor que 0.", dlg.lastMsg);
        verifyNoInteractions(controller);
    }

    @Test
    void onUpdate_camposObligatoriosVacios() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        fillForm(dlg, 5, "", "  ", 2000, 100, "DRAMA");
        JButton btnGuardar = findButton(dlg, "Guardar cambios");

        SwingUtilities.invokeAndWait(btnGuardar::doClick);

        assertEquals("Validación", dlg.lastTitle);
        assertEquals("Título, Director y Género son obligatorios.", dlg.lastMsg);
        verifyNoInteractions(controller);
    }

    @Test
    void onUpdate_duracionTextoInvalido() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        fillForm(dlg, 5, "T", "D", 2000, 100, "DRAMA");
        JSpinner spDur = getNthSpinner(dlg, 1);
        JFormattedTextField tf = ((JSpinner.NumberEditor) spDur.getEditor()).getTextField();
        JButton btnGuardar = findButton(dlg, "Guardar cambios");

        SwingUtilities.invokeAndWait(() -> {
            tf.setText("abc");
            btnGuardar.doClick();
        });

        // Sólo mensaje; el título puede ser null si el wrapper usa showMessage(msg)
        assertEquals("Duración debe ser un número entre 1 y 999.", dlg.lastMsg);
        verifyNoInteractions(controller);
    }

    @Test
    void onUpdate_duracionFueraDeRango() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        fillForm(dlg, 5, "T", "D", 2000, 100, "DRAMA");
        JSpinner spDur = getNthSpinner(dlg, 1);
        JFormattedTextField tf = ((JSpinner.NumberEditor) spDur.getEditor()).getTextField();
        JButton btnGuardar = findButton(dlg, "Guardar cambios");

        SwingUtilities.invokeAndWait(() -> {
            tf.setText("0"); // fuera de rango
            btnGuardar.doClick();
        });

        // Sólo mensaje; el título puede ser null si el wrapper usa showMessage(msg)
        assertEquals("La duración no puede superar 999 minutos.", dlg.lastMsg);
        verifyNoInteractions(controller);
    }

    @Test
    void onUpdate_ok_updateTrue_cierra() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        fillForm(dlg, 7, "Matrix", "Lana", 1999, 136, "CIENCIA_FICCION");
        when(controller.update(any())).thenReturn(true);

        JButton btnGuardar = findButton(dlg, "Guardar cambios");
        SwingUtilities.invokeAndWait(btnGuardar::doClick);

        verify(controller).update(any());
        assertEquals("Película actualizada", dlg.lastMsg);
        assertFalse(dlg.isDisplayable(), "Debe cerrarse al actualizar OK");
    }

    @Test
    void onUpdate_ok_updateFalse_noCierra() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        fillForm(dlg, 8, "T", "D", 2000, 120, "DRAMA");
        when(controller.update(any())).thenReturn(false);

        JButton btnGuardar = findButton(dlg, "Guardar cambios");
        SwingUtilities.invokeAndWait(btnGuardar::doClick);

        verify(controller).update(any());
        assertEquals("No se actualizó", dlg.lastMsg);
        assertTrue(dlg.isDisplayable(), "No debe cerrarse si update=false");
    }

    @Test
    void onUpdate_controllerIllegalArgument_muestraValidacion() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        fillForm(dlg, 5, "T", "D", 2000, 100, "DRAMA");
        when(controller.update(any())).thenThrow(new IllegalArgumentException("negocio"));

        JButton btnGuardar = findButton(dlg, "Guardar cambios");
        SwingUtilities.invokeAndWait(btnGuardar::doClick);

        assertEquals("Validación", dlg.lastTitle);
        assertEquals("negocio", dlg.lastMsg);
    }

    @Test
    void onUpdate_controllerRuntime_muestraError() throws Exception {
        TestableUpdateMovieDialog dlg = create(owner, controller);
        fillForm(dlg, 5, "T", "D", 2000, 100, "DRAMA");
        when(controller.update(any())).thenThrow(new RuntimeException("falló"));

        JButton btnGuardar = findButton(dlg, "Guardar cambios");
        SwingUtilities.invokeAndWait(btnGuardar::doClick);

        assertEquals("Error", dlg.lastTitle);
        assertEquals("Error al modificar: falló", dlg.lastMsg);
    }

    // ---------- helpers ----------

    private static TestableUpdateMovieDialog create(JFrame owner, MovieController c) throws Exception {
        AtomicReference<TestableUpdateMovieDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new TestableUpdateMovieDialog(owner, c)));
        return ref.get();
    }

    /** Devuelve el N-ésimo JTextField encontrado en un recorrido en profundidad (0=id, 1=título, 2=director). */
    private static JTextField getNthTextField(Container root, int index) {
        java.util.List<JTextField> list = new java.util.ArrayList<>();
        collectTextFields(root, list);
        return list.get(index);
    }

    /** Devuelve el N-ésimo JSpinner (0=año, 1=duración). */
    private static JSpinner getNthSpinner(Container root, int index) {
        java.util.List<JSpinner> list = new java.util.ArrayList<>();
        collectSpinners(root, list);
        return list.get(index);
    }

    /** Primer JComboBox (género). */
    private static JComboBox<?> getFirstCombo(Container root) {
        JComboBox<?> combo = findFirstCombo(root);
        if (combo == null) throw new IllegalStateException("No se encontró JComboBox en el diálogo");
        return combo;
    }

    private static void collectTextFields(Container root, java.util.List<JTextField> out) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTextField tf) out.add(tf);
            if (c instanceof Container child) collectTextFields(child, out);
        }
    }

    private static void collectSpinners(Container root, java.util.List<JSpinner> out) {
        for (Component c : root.getComponents()) {
            if (c instanceof JSpinner sp) out.add(sp);
            if (c instanceof Container child) collectSpinners(child, out);
        }
    }

    private static JComboBox<?> findFirstCombo(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JComboBox<?> cb) return cb;
            if (c instanceof Container child) {
                JComboBox<?> found = findFirstCombo(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JButton findButton(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) return b;
            if (c instanceof Container child) {
                JButton f = findButton(child, text);
                if (f != null) return f;
            }
        }
        return null;
    }

    private static void fillForm(UpdateMovieDialog dlg, int id, String titulo, String director,
                                 int anio, int dur, String genero) throws Exception {
        JTextField txtId       = getNthTextField(dlg, 0);
        JTextField txtTitulo   = getNthTextField(dlg, 1);
        JTextField txtDirector = getNthTextField(dlg, 2);
        JSpinner spAnio        = getNthSpinner(dlg, 0);
        JSpinner spDur         = getNthSpinner(dlg, 1);
        JComboBox<?> cbGenero  = getFirstCombo(dlg);

        SwingUtilities.invokeAndWait(() -> {
            txtId.setText(Integer.toString(id));
            txtTitulo.setText(titulo);
            txtDirector.setText(director);
            spAnio.setValue(anio);
            spDur.setValue(dur);
            cbGenero.setSelectedItem(genero);
        });
    }
}
