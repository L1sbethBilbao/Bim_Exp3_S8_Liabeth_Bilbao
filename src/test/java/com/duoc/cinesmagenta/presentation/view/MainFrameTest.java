package com.duoc.cinesmagenta.presentation.view;

import com.duoc.cinesmagenta.presentation.controller.MovieController;

import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.util.function.BiFunction;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class MainFrameTest {

    private MovieController controller;

    // Tipamos las factories con genéricos
    private BiFunction<JFrame, MovieController, JDialog> deleteFactory;
    private BiFunction<JFrame, MovieController, JDialog> updateFactory;
    private BiFunction<JFrame, MovieController, JDialog> filtersFactory;

    private MainFrame frame;

    @BeforeAll
    static void silentUi() {
        // Evita mostrar diálogos en los tests de UI
        System.setProperty("ui.tests.silent", "true");

        // IMPORTANTÍSIMO: no fuerces headless aquí.
        // Si en algún entorno ya viene en headless, los tests se saltarán con Assumptions.
        System.clearProperty("java.awt.headless");
    }

    @BeforeEach
    void setUp() throws Exception {
        // Si el entorno está en headless DE VERDAD (sin display), no ejecutamos los tests de Swing
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(),
                "Entorno headless: se omiten tests de Swing que crean JFrame/JDialog");

        controller = mock(MovieController.class);

        // usar SPY de una lambda tipada
        deleteFactory = spy(new BiFunction<JFrame, MovieController, JDialog>() {
            @Override public JDialog apply(JFrame owner, MovieController c) {
                return new JDialog((JFrame) null, true); // no se muestra: ui.tests.silent=true
            }
        });
        updateFactory = spy(new BiFunction<JFrame, MovieController, JDialog>() {
            @Override public JDialog apply(JFrame owner, MovieController c) {
                return new JDialog((JFrame) null, true);
            }
        });
        filtersFactory = spy(new BiFunction<JFrame, MovieController, JDialog>() {
            @Override public JDialog apply(JFrame owner, MovieController c) {
                return new JDialog((JFrame) null, true);
            }
        });

        frame = invokeAndGet(() -> new MainFrame(
                controller,
                deleteFactory,
                updateFactory,
                filtersFactory
        ));
    }

    @AfterEach
    void tearDown() throws Exception {
        if (frame != null) {
            invoke(() -> frame.dispose());
        }
    }

    @Test
    void ventana_debe_iniciar_mostrando_el_panel_de_formulario() {
        JPanel content = frame.getContentPanel();
        assertEquals(1, content.getComponentCount(), "Debe haber un componente central");
        assertTrue(content.getComponent(0) instanceof MovieFormPanel,
                "El componente central inicial debe ser MovieFormPanel");
    }

    @Test
    void la_barra_de_herramientas_y_todos_sus_botones_deben_existir() {
        assertNotNull(frame.getBtnAgregar());
        assertNotNull(frame.getBtnListar());
        assertNotNull(frame.getBtnModificar());
        assertNotNull(frame.getBtnEliminar());

        assertEquals("Agregar", frame.getBtnAgregar().getText());
        assertEquals("Listar", frame.getBtnListar().getText());
        assertEquals("Modificar", frame.getBtnModificar().getText());
        assertEquals("Eliminar", frame.getBtnEliminar().getText());
    }

    @Test
    void hacer_click_en_Listar_y_luego_en_Agregar_debe_cambiar_los_paneles_correctamente() throws Exception {
        click(frame.getBtnListar());
        JPanel content = frame.getContentPanel();
        assertTrue(content.getComponent(0) instanceof MovieListPanel, "Debe mostrarse el listado");

        click(frame.getBtnAgregar());
        assertTrue(content.getComponent(0) instanceof MovieFormPanel, "Debe volver al formulario");
    }

    @Test
    void hacer_click_en_Listar_dos_veces_debe_abrir_el_dialogo_de_filtros() throws Exception {
        click(frame.getBtnListar()); // lista visible
        click(frame.getBtnListar()); // debe abrir filtros

        verify(filtersFactory, times(1)).apply(any(JFrame.class), eq(controller));
    }

    @Test
    void hacer_click_en_Modificar_debe_abrir_el_dialogo_de_actualizacion() throws Exception {
        click(frame.getBtnModificar());
        verify(updateFactory, times(1)).apply(any(JFrame.class), eq(controller));
    }

    @Test
    void hacer_click_en_Eliminar_debe_abrir_el_dialogo_de_eliminacion() throws Exception {
        click(frame.getBtnEliminar());
        verify(deleteFactory, times(1)).apply(any(JFrame.class), eq(controller));
    }

    @Test
    void refreshIfListing_refresca_si_lista_es_visible() throws Exception {
        click(frame.getBtnListar());
        JPanel content = frame.getContentPanel();
        assertTrue(content.getComponent(0) instanceof MovieListPanel);

        Object before = content.getComponent(0);
        invoke(() -> frame.refreshIfListing(content));
        Object after = content.getComponent(0);

        assertTrue(after instanceof MovieListPanel, "Debe seguir siendo MovieListPanel");
        assertNotSame(before, after, "Debe reconstruir la instancia del listado");
    }

    // ====== NUEVOS TESTS: Menú de navegación (sin BD) ========================

    @Test
    void menu_existe_y_items_delegan_a_los_mismos_botones() throws Exception {
        JMenuBar bar = frame.getJMenuBar();
        assertNotNull(bar, "Debe existir la barra de menú");

        JMenuItem miListar    = findItemByName(bar, "miListar");
        JMenuItem miAgregar   = findItemByName(bar, "miAgregar");
        JMenuItem miModificar = findItemByName(bar, "miModificar");
        JMenuItem miEliminar  = findItemByName(bar, "miEliminar");

        assertNotNull(miListar);
        assertNotNull(miAgregar);
        assertNotNull(miModificar);
        assertNotNull(miEliminar);

        // Contadores simples: añadimos listeners a los botones para ver que el menú los dispara
        final int[] hits = {0,0,0,0};
        frame.getBtnListar().addActionListener(e -> hits[0]++);
        frame.getBtnAgregar().addActionListener(e -> hits[1]++);
        frame.getBtnModificar().addActionListener(e -> hits[2]++);
        frame.getBtnEliminar().addActionListener(e -> hits[3]++);

        doClick(miListar);
        doClick(miAgregar);
        doClick(miModificar);
        doClick(miEliminar);

        assertTrue(hits[0] > 0, "Listar del menú debe delegar al botón Listar");
        assertTrue(hits[1] > 0, "Agregar del menú debe delegar al botón Agregar");
        assertTrue(hits[2] > 0, "Modificar del menú debe delegar al botón Modificar");
        assertTrue(hits[3] > 0, "Eliminar del menú debe delegar al botón Eliminar");

        // Aceleradores definidos
        assertNotNull(miListar.getAccelerator());
        assertNotNull(miAgregar.getAccelerator());
        assertNotNull(miModificar.getAccelerator());
        assertNotNull(miEliminar.getAccelerator());
    }

    @Test
    void menu_archivo_salir_cierra_la_ventana_con_dispose() throws Exception {
        JMenuItem miSalir = findItemByName(frame.getJMenuBar(), "miSalir");
        assertNotNull(miSalir);

        assertTrue(frame.isDisplayable(), "La ventana debe estar visible (displayable) al inicio");
        doClick(miSalir);
        invoke(() -> { /* drenar EDT */ });
        assertFalse(frame.isDisplayable(), "La ventana debe estar liberada tras Salir");
    }

    // ================ Helpers =================

    private static void click(final JButton button)
            throws InvocationTargetException, InterruptedException {
        invoke(button::doClick);
    }

    private static void doClick(final JMenuItem item)
            throws InvocationTargetException, InterruptedException {
        invoke(item::doClick);
    }

    private static JMenuItem findItemByName(final JMenuBar bar, final String name) {
        for (int i = 0; i < bar.getMenuCount(); i++) {
            if (bar.getMenu(i) == null) continue;
            for (int j = 0; j < bar.getMenu(i).getItemCount(); j++) {
                JMenuItem it = bar.getMenu(i).getItem(j);
                if (it != null && name.equals(it.getName())) {
                    return it;
                }
            }
        }
        return null;
    }

    private static <T> T invokeAndGet(final SupplierWithException<T> supplier)
            throws InvocationTargetException, InterruptedException {
        final Object[] box = new Object[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                box[0] = supplier.get();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        @SuppressWarnings("unchecked")
        T out = (T) box[0];
        return out;
    }

    private static void invoke(final Runnable r)
            throws InvocationTargetException, InterruptedException {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            SwingUtilities.invokeAndWait(r);
        }
    }

    @FunctionalInterface
    private interface SupplierWithException<T> {
        T get() throws Exception;
    }
}
