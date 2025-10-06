package com.duoc.cinesmagenta.presentation.view;

import com.duoc.cinesmagenta.presentation.controller.MovieController;

import java.awt.BorderLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Objects;
import java.util.function.BiFunction;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Ventana principal de la aplicación Cines Magenta.
 * <p>
 * Gestiona la barra de herramientas, el panel central (formulario/lista),
 * la apertura de diálogos y una barra de menú para navegación.
 * Incluye factories inyectables para facilitar tests y un modo silencioso
 * (sin mostrar diálogos) controlado por la propiedad de sistema {@code ui.tests.silent}.
 * </p>
 *
 * <ul>
 *   <li>Botones: Agregar, Listar, Modificar y Eliminar.</li>
 *   <li>Menú: Archivo (Salir), Películas (Listar, Agregar, Modificar, Eliminar).</li>
 *   <li>Atajos: Ctrl+L (Listar), Ctrl+N (Agregar), Ctrl+M (Modificar), Supr (Eliminar), Ctrl+Q (Salir).</li>
 *   <li>En la vista de listado se ofrecen controles de acción: <b>Buscar</b>, <b>Refrescar</b>,
 *       <b>Guardar cambios</b> y <b>Eliminar seleccionado</b> (propios del panel de lista).</li>
 * </ul>
 *
 * <p><b>Nota de pruebas:</b> Los ítems del menú delegan a los mismos handlers
 * de los botones utilizando {@link JButton#doClick()}, evitando duplicación
 * de lógica y permitiendo tests de UI sin base de datos.</p>
 *
 * @author Lisbeth
 * @since 1.0.0
 */
public class MainFrame extends JFrame {

    private final MovieController controller;

    // Factories moqueables para tests (creación de diálogos)
    private final BiFunction<JFrame, MovieController, JDialog> deleteDialogFactory;
    private final BiFunction<JFrame, MovieController, JDialog> updateDialogFactory;
    private final BiFunction<JFrame, MovieController, JDialog> filtersDialogFactory;

    // Panel central único y reutilizable
    private final JPanel content = new JPanel(new BorderLayout());

    // Botones (útiles en tests)
    private JButton btnAgregar;
    private JButton btnListar;
    private JButton btnModificar;
    private JButton btnEliminar;

    // ====== Constructores =====================================================

    /**
     * Crea el frame principal usando factories por defecto para los diálogos.
     *
     * @param controller controlador de películas (no nulo)
     */
    public MainFrame(final MovieController controller) {
        this(
                controller,
                // Usa helpers por reflexión: se adaptan a (owner, controller) | (owner) | ()
                (owner, c) -> makeDialog(DeleteMovieDialog.class, owner, c),
                (owner, c) -> makeDialog(UpdateMovieDialog.class, owner, c),
                (owner, c) -> makeDialog(ListMoviesDialog.class,  owner, c)
        );
    }

    /**
     * Crea el frame principal con factories inyectables (útil para tests).
     *
     * @param controller     controlador de películas (no nulo)
     * @param deleteFactory  factory para el diálogo de eliminación
     * @param updateFactory  factory para el diálogo de modificación
     * @param filtersFactory factory para el diálogo de listado/filtrado
     */
    public MainFrame(
            final MovieController controller,
            final BiFunction<JFrame, MovieController, JDialog> deleteFactory,
            final BiFunction<JFrame, MovieController, JDialog> updateFactory,
            final BiFunction<JFrame, MovieController, JDialog> filtersFactory
    ) {
        super("Cines Magenta");
        this.controller = Objects.requireNonNull(controller, "controller");
        this.deleteDialogFactory = Objects.requireNonNull(deleteFactory, "deleteFactory");
        this.updateDialogFactory = Objects.requireNonNull(updateFactory, "updateFactory");
        this.filtersDialogFactory = Objects.requireNonNull(filtersFactory, "filtersFactory");

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        final JToolBar toolbar = buildToolbar();
        add(toolbar, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);

        // === Barra de menú (navegación adicional, no cambia el flujo de botones) ===
        buildMenuBar();

        // Vista inicial: formulario
        showForm(content);

        pack();
        setLocationRelativeTo(null);
    }

    // ====== Toolbar y handlers ===============================================

    /**
     * Construye la barra de herramientas con los cuatro botones principales.
     *
     * @return barra de herramientas configurada
     */
    private JToolBar buildToolbar() {
        final JToolBar tb = new JToolBar();
        tb.setFloatable(false);

        btnAgregar   = new JButton("Agregar");
        btnListar    = new JButton("Listar");
        btnModificar = new JButton("Modificar");
        btnEliminar  = new JButton("Eliminar");

        btnAgregar.addActionListener(e -> showForm(content));
        btnListar.addActionListener(e -> onListar());
        btnModificar.addActionListener(e -> openUpdateDialog());
        btnEliminar.addActionListener(e -> openDeleteDialog());

        tb.add(btnAgregar);
        tb.add(btnListar);
        tb.add(btnModificar);
        tb.add(btnEliminar);

        return tb;
    }

    /**
     * Acción del botón (y del menú) Listar:
     * <ul>
     *   <li>Si ya está visible la lista, abre el diálogo de filtros.</li>
     *   <li>Si no, cambia el panel central a la lista.</li>
     * </ul>
     */
    private void onListar() {
        if (isListingVisible()) {
            openFiltersDialog();
        } else {
            showList(content);
        }
    }

    // ====== Barra de menú =====================================================

    /**
     * Construye y asigna la barra de menú de la aplicación.
     * <p>
     * No altera el flujo actual: cada ítem de menú delega en los mismos botones
     * mediante {@code doClick()}, evitando duplicación de lógica.
     * </p>
     * <ul>
     *   <li>Archivo → Salir (Ctrl+Q) → {@link #dispose()}.</li>
     *   <li>Películas → Listar (Ctrl+L), Agregar (Ctrl+N), Modificar (Ctrl+M), Eliminar (Supr).</li>
     * </ul>
     * <p>
     * Además, cada {@code JMenuItem} define {@code setName(...)} para ser
     * localizado fácilmente en pruebas automatizadas.
     * </p>
     *
     * @since 1.0.0
     */
    private void buildMenuBar() {
        final JMenuBar menuBar = new JMenuBar();

        // ===== Archivo =====
        final JMenu mArchivo = new JMenu("Archivo");

        final JMenuItem miSalir = new JMenuItem("Salir");
        miSalir.setName("miSalir");
        miSalir.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        miSalir.addActionListener(e -> dispose()); // no System.exit() para no interferir con tests
        mArchivo.add(miSalir);

        // ===== Películas =====
        final JMenu mPeliculas = new JMenu("Películas");

        final JMenuItem miListar = new JMenuItem("Listar…");
        miListar.setName("miListar");
        miListar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK));
        miListar.addActionListener(e -> getBtnListar().doClick());

        final JMenuItem miAgregar = new JMenuItem("Agregar…");
        miAgregar.setName("miAgregar");
        miAgregar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
        miAgregar.addActionListener(e -> getBtnAgregar().doClick());

        final JMenuItem miModificar = new JMenuItem("Modificar…");
        miModificar.setName("miModificar");
        miModificar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_M, InputEvent.CTRL_DOWN_MASK));
        miModificar.addActionListener(e -> getBtnModificar().doClick());

        final JMenuItem miEliminar = new JMenuItem("Eliminar…");
        miEliminar.setName("miEliminar");
        miEliminar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0));
        miEliminar.addActionListener(e -> getBtnEliminar().doClick());

        mPeliculas.add(miListar);
        mPeliculas.add(miAgregar);
        mPeliculas.add(miModificar);
        mPeliculas.add(miEliminar);

        menuBar.add(mArchivo);
        menuBar.add(mPeliculas);

        setJMenuBar(menuBar);
    }

    // ====== Mostrar paneles centrales ========================================

    /** Muestra el formulario inicial (MovieFormPanel). */
    private void showForm(final JPanel target) {
        target.removeAll();
        final MovieFormPanel formPanel = makePanel(MovieFormPanel.class, controller);
        target.add(formPanel, BorderLayout.CENTER);
        target.revalidate();
        target.repaint();
    }

    /** Muestra la lista (MovieListPanel). */
    private void showList(final JPanel target) {
        target.removeAll();
        final MovieListPanel listPanel = makePanel(MovieListPanel.class, controller);
        target.add(listPanel, BorderLayout.CENTER);
        target.revalidate();
        target.repaint();
    }

    /** Devuelve true si la vista actual en "content" es la lista. */
    private boolean isListingVisible() {
        if (content.getComponentCount() == 0) return false;
        return content.getComponent(0) instanceof MovieListPanel;
    }

    /**
     * Si la vista actual es la lista, la refresca (reconstruye MovieListPanel).
     * Visible por package para que el test pueda invocarla sin reflexión.
     *
     * @param target panel central a refrescar si corresponde
     */
    void refreshIfListing(final JPanel target) {
        if (target.getComponentCount() > 0 && target.getComponent(0) instanceof MovieListPanel) {
            showList(target);
        }
    }

    // ====== Diálogos (con modo silencioso para tests) =========================

    private void openDeleteDialog() {
        final JDialog dlg = deleteDialogFactory.apply(this, controller);
        maybeShow(dlg);
    }

    private void openUpdateDialog() {
        final JDialog dlg = updateDialogFactory.apply(this, controller);
        maybeShow(dlg);
    }

    private void openFiltersDialog() {
        final JDialog dlg = filtersDialogFactory.apply(this, controller);
        maybeShow(dlg);
    }

    private void maybeShow(final JDialog dlg) {
        if (!isSilentUi()) {
            dlg.setModal(true);
            dlg.setLocationRelativeTo(this);
            dlg.setVisible(true);
        }
    }

    private static boolean isSilentUi() {
        // En tests: System.setProperty("ui.tests.silent", "true");
        return Boolean.getBoolean("ui.tests.silent");
    }

    // ====== Accesores útiles en tests ========================================

    JPanel getContentPanel() { return content; }
    JButton getBtnAgregar()  { return btnAgregar; }
    JButton getBtnListar()   { return btnListar; }
    JButton getBtnModificar(){ return btnModificar; }
    JButton getBtnEliminar() { return btnEliminar; }

    // ===== Helpers universales para construir diálogos y paneles ==============

    private static <D extends JDialog> D makeDialog(
            final Class<D> type, final JFrame owner, final MovieController c
    ) {
        try {
            try { return type.getConstructor(JFrame.class, MovieController.class).newInstance(owner, c); }
            catch (NoSuchMethodException ignore) { /* siguiente */ }

            try { return type.getConstructor(JFrame.class).newInstance(owner); }
            catch (NoSuchMethodException ignore) { /* siguiente */ }

            try { return type.getConstructor().newInstance(); }
            catch (NoSuchMethodException ignore) { /* sin más opciones */ }

            throw new IllegalStateException("No hay constructor compatible para " + type.getName());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Error creando diálogo " + type.getName(), e);
        }
    }

    private static <P extends java.awt.Component> P makePanel(
            final Class<P> type, final MovieController c
    ) {
        try {
            try { return type.getConstructor(MovieController.class).newInstance(c); }
            catch (NoSuchMethodException ignore) { /* siguiente */ }

            try { return type.getConstructor().newInstance(); }
            catch (NoSuchMethodException ignore) { /* sin más opciones */ }

            throw new IllegalStateException("No hay constructor compatible para " + type.getName());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Error creando panel " + type.getName(), e);
        }
    }

    // ===== Utilidad opcional para ejecutar en EDT =============================

    /**
     * Ejecuta una tarea en el Event Dispatch Thread (EDT).
     * Si ya estamos en el EDT, la ejecuta inmediatamente; en caso contrario,
     * invoca y espera hasta su finalización.
     *
     * @param r tarea a ejecutar
     * @throws RuntimeException si la invocación en EDT falla
     */
    public static void runOnEdt(final Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(r);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }
}
