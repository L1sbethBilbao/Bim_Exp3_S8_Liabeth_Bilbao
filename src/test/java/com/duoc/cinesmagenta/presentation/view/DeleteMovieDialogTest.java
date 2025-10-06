package com.duoc.cinesmagenta.presentation.view;

import com.duoc.cinesmagenta.presentation.controller.MovieController;
import org.junit.jupiter.api.*;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Tests de DeleteMovieDialog sin mostrar UI real.
 * - Usa un test double para interceptar showMessage/confirm.
 * - Ejecuta acciones en el EDT con invokeAndWait.
 */
class DeleteMovieDialogTest {

    /** Subclase para test: captura mensajes y simula confirmaciones. */
    static class TestableDeleteMovieDialog extends DeleteMovieDialog {
        String lastMsg;
        String lastTitle;
        int lastType = -1;
        int nextConfirm = JOptionPane.YES_OPTION; // configurable por test

        TestableDeleteMovieDialog(JFrame owner, MovieController controller) {
            super(owner, controller);
        }

        @Override
        protected void showMessage(String msg, String title, int type) {
            this.lastMsg = msg;
            this.lastTitle = title;
            this.lastType = type;
            // No llama a JOptionPane real
        }

        @Override
        protected int confirm(String msg, String title, int optionType) {
            this.lastMsg = msg;
            this.lastTitle = title;
            this.lastType = optionType;
            return nextConfirm;
        }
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
        // Crea un owner simple para el diálogo
        AtomicReference<JFrame> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}
            JFrame f = new JFrame("owner");
            ref.set(f);
        });
        owner = ref.get();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (owner != null) {
            SwingUtilities.invokeAndWait(() -> {
                owner.dispose();
            });
        }
    }

    @Test
    void idNoExiste_muestraValidacion_yNoElimina() throws Exception {
        when(controller.existsById(7)).thenReturn(false);

        TestableDeleteMovieDialog dialog = createDialog();
        JButton btnEliminar = findButtonByText(dialog, "Eliminar");
        assertNotNull(btnEliminar);

        // Setea ID=7 y clic en Eliminar
        SwingUtilities.invokeAndWait(() -> {
            setSpinnerValue(dialog, 7);
            btnEliminar.doClick();
        });

        assertEquals("Validación", dialog.lastTitle);
        assertTrue(dialog.lastMsg.contains("No existe película con ID 7"));
        verify(controller, never()).delete(anyInt());
        assertTrue(dialog.isDisplayable(), "No debe cerrarse el diálogo");
    }

    @Test
    void existe_confirmNo_noElimina() throws Exception {
        when(controller.existsById(5)).thenReturn(true);

        TestableDeleteMovieDialog dialog = createDialog();
        dialog.nextConfirm = JOptionPane.NO_OPTION;

        JButton btnEliminar = findButtonByText(dialog, "Eliminar");
        SwingUtilities.invokeAndWait(() -> {
            setSpinnerValue(dialog, 5);
            btnEliminar.doClick();
        });

        verify(controller, never()).delete(anyInt());
        assertTrue(dialog.isDisplayable());
        // última interacción fue la confirmación
        assertEquals("Confirmar", dialog.lastTitle);
    }

    @Test
    void existe_confirmSi_deleteTrue_muestraOk_yDispose() throws Exception {
        when(controller.existsById(9)).thenReturn(true);
        when(controller.delete(9)).thenReturn(true);

        TestableDeleteMovieDialog dialog = createDialog();
        dialog.nextConfirm = JOptionPane.YES_OPTION;

        JButton btnEliminar = findButtonByText(dialog, "Eliminar");
        SwingUtilities.invokeAndWait(() -> {
            setSpinnerValue(dialog, 9);
            btnEliminar.doClick();
        });

        verify(controller).delete(9);
        assertEquals("Resultado", dialog.lastTitle);
        assertEquals(JOptionPane.INFORMATION_MESSAGE, dialog.lastType);
        // Debe estar dispuesto (cerrado)
        assertFalse(dialog.isDisplayable(), "El diálogo debe haber hecho dispose()");
    }

    @Test
    void existe_confirmSi_deleteFalse_muestraWarning_noDispose() throws Exception {
        when(controller.existsById(11)).thenReturn(true);
        when(controller.delete(11)).thenReturn(false);

        TestableDeleteMovieDialog dialog = createDialog();
        dialog.nextConfirm = JOptionPane.YES_OPTION;

        JButton btnEliminar = findButtonByText(dialog, "Eliminar");
        SwingUtilities.invokeAndWait(() -> {
            setSpinnerValue(dialog, 11);
            btnEliminar.doClick();
        });

        verify(controller).delete(11);
        assertEquals("Resultado", dialog.lastTitle);
        assertEquals(JOptionPane.WARNING_MESSAGE, dialog.lastType);
        assertTrue(dialog.isDisplayable(), "No debe cerrarse si delete=false");
    }

    @Test
    void existsById_lanzaIllegalArgumentException_muestraValidacion() throws Exception {
        when(controller.existsById(3)).thenThrow(new IllegalArgumentException("id inválido"));

        TestableDeleteMovieDialog dialog = createDialog();
        JButton btnEliminar = findButtonByText(dialog, "Eliminar");

        SwingUtilities.invokeAndWait(() -> {
            setSpinnerValue(dialog, 3);
            btnEliminar.doClick();
        });

        assertEquals("Validación", dialog.lastTitle);
        assertTrue(dialog.lastMsg.contains("id inválido"));
    }

    @Test
    void delete_lanzaException_muestraError() throws Exception {
        when(controller.existsById(4)).thenReturn(true);
        when(controller.delete(4)).thenThrow(new RuntimeException("falló"));

        TestableDeleteMovieDialog dialog = createDialog();
        dialog.nextConfirm = JOptionPane.YES_OPTION;

        JButton btnEliminar = findButtonByText(dialog, "Eliminar");
        SwingUtilities.invokeAndWait(() -> {
            setSpinnerValue(dialog, 4);
            btnEliminar.doClick();
        });

        assertEquals("Error", dialog.lastTitle);
        assertTrue(dialog.lastMsg.contains("Error al eliminar: falló"));
        assertTrue(dialog.isDisplayable());
    }

    // ----------------- helpers -----------------

    /** Crea el diálogo en el EDT y lo devuelve. */
    private TestableDeleteMovieDialog createDialog() throws Exception {
        AtomicReference<TestableDeleteMovieDialog> ref = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> ref.set(new TestableDeleteMovieDialog(owner, controller)));
        return ref.get();
    }

    /** Busca botón por texto dentro del diálogo. */
    private static JButton findButtonByText(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton b && text.equals(b.getText())) return b;
            if (c instanceof Container child) {
                JButton found = findButtonByText(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    /** Setea el valor del spinner de ID recorriendo el árbol (primer JSpinner encontrado). */
    private static void setSpinnerValue(Container root, int value) {
        JSpinner spinner = findFirstSpinner(root);
        assertNotNull(spinner, "No se encontró el JSpinner de ID");
        spinner.setValue(value);
    }

    private static JSpinner findFirstSpinner(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JSpinner s) return s;
            if (c instanceof Container child) {
                JSpinner found = findFirstSpinner(child);
                if (found != null) return found;
            }
        }
        return null;
    }
}
