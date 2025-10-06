package com.duoc.cinesmagenta.presentation.view;

import com.duoc.cinesmagenta.application.dto.MovieRequest;
import com.duoc.cinesmagenta.application.dto.MovieResponse;
import com.duoc.cinesmagenta.presentation.controller.MovieController;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

import javax.swing.*;
import java.awt.*;
import java.time.Year;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MovieFormPanelTest {

    /**
     * Subclase testeable que intercepta los mensajes para no mostrar JOptionPanes reales
     * y poder verificar qué se le mostró al usuario.
     */
    static class TestableMovieFormPanel extends MovieFormPanel {
        String lastMsg, lastTitle;
        int lastType = -1;

        TestableMovieFormPanel(MovieController c) {
            super(c);
        }


        protected void showMessage(String msg, String title, int type) {
            this.lastMsg = msg;
            this.lastTitle = title;
            this.lastType = type;
        }
    }

    private JFrame frame;
    private MovieController mockController;
    private TestableMovieFormPanel formPanel;

    @BeforeAll
    static void skipIfHeadless() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Skipping Swing tests in headless environment");
    }

    @BeforeEach
    void setUp() throws Exception {
        mockController = mock(MovieController.class);
        AtomicReference<TestableMovieFormPanel> panelRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            frame = new JFrame("Test Frame");
            formPanel = new TestableMovieFormPanel(mockController);
            panelRef.set(formPanel);
            frame.add(formPanel);
            frame.pack();
            frame.setVisible(true);
        });
        formPanel = panelRef.get();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (frame != null) {
            SwingUtilities.invokeAndWait(frame::dispose);
        }
    }

    // ---------- Pruebas de Funcionalidad ----------

    @Test
    void onClear_resetsFieldsToDefaults() throws Exception {
        // 1. Arrange: Llenar el formulario con datos no predeterminados
        JTextField txtTitle = findTextField(formPanel, "Título de la película");
        JTextField txtDirector = findTextField(formPanel, "Director(es) – máx. 120 caracteres");
        String yearTooltip = "Año (1888 a " + (Year.now().getValue() + 1) + ")";
        JSpinner spYear = findSpinner(formPanel, yearTooltip);
        JSpinner spDuration = findSpinner(formPanel, "Duración (1 a 999 minutos)");
        JComboBox<?> cboGenre = findComboBox(formPanel);
        JButton btnClear = findButton(formPanel, "Limpiar");

        SwingUtilities.invokeAndWait(() -> {
            txtTitle.setText("Una Película");
            txtDirector.setText("Un Director");
            spYear.setValue(2000);
            spDuration.setValue(120);
            cboGenre.setSelectedItem("TERROR");
        });

        // 2. Act: Hacer clic en el botón "Limpiar"
        SwingUtilities.invokeAndWait(btnClear::doClick);

        // 3. Assert: Verificar que los campos se reiniciaron
        assertEquals("", txtTitle.getText());
        assertEquals("", txtDirector.getText());
        assertEquals(Year.now().getValue(), spYear.getValue());
        assertEquals(90, spDuration.getValue());
        assertEquals("ACCION", cboGenre.getSelectedItem());
    }

    @Test
    void onSave_withEmptyTitle_showsValidationMessage() throws Exception {
        // 1. Arrange: Dejar el título vacío
        fillForm("","Director Válido", 2023, 100, "DRAMA");
        JButton btnSave = findButton(formPanel, "Guardar");

        // 2. Act: Hacer clic en "Guardar"
        SwingUtilities.invokeAndWait(btnSave::doClick);

        // 3. Assert: Verificar el mensaje de validación y que no se llamó al controlador
        assertEquals("Título y Director son obligatorios.", formPanel.lastMsg);
        assertEquals("Validación", formPanel.lastTitle);
        assertEquals(JOptionPane.WARNING_MESSAGE, formPanel.lastType);
        verifyNoInteractions(mockController);
    }

    @Test
    void onSave_withDirectorTooLong_showsValidationMessage() throws Exception {
        // 1. Arrange: Poner un nombre de director muy largo
        String longDirector = "a".repeat(121); // MAX_DIRECTOR es 120
        fillForm("Título", longDirector, 2023, 100, "DRAMA");
        JButton btnSave = findButton(formPanel, "Guardar");

        // 2. Act: Hacer clic en "Guardar"
        SwingUtilities.invokeAndWait(btnSave::doClick);

        // 3. Assert: Verificar el mensaje de validación
        assertEquals("Director supera 120 caracteres.", formPanel.lastMsg);
        assertEquals("Validación", formPanel.lastTitle);
        verifyNoInteractions(mockController);
    }

    @Test
    void onSave_success_callsControllerAndClearsForm() throws Exception {
        // 1. Arrange: Llenar el formulario con datos válidos y preparar el mock
        fillForm("Inception", "Christopher Nolan", 2010, 148, "CIENCIA_FICCION");
        JButton btnSave = findButton(formPanel, "Guardar");

        MovieResponse response = new MovieResponse();
        response.id = 123;
        when(mockController.create(any(MovieRequest.class))).thenReturn(response);

        // 2. Act: Hacer clic en "Guardar"
        SwingUtilities.invokeAndWait(btnSave::doClick);

        // 3. Assert: Verificar que se llamó al controlador con los datos correctos
        ArgumentCaptor<MovieRequest> captor = ArgumentCaptor.forClass(MovieRequest.class);
        verify(mockController, times(1)).create(captor.capture());

        MovieRequest capturedRequest = captor.getValue();
        assertEquals("Inception", capturedRequest.title);
        assertEquals("Christopher Nolan", capturedRequest.director);
        assertEquals(2010, capturedRequest.year);
        assertEquals(148, capturedRequest.durationMinutes);
        assertEquals("CIENCIA_FICCION", capturedRequest.genre);

        // Verificar mensaje de éxito
        assertEquals("Guardada id=123", formPanel.lastMsg);
        assertEquals("OK", formPanel.lastTitle);

        // Verificar que el formulario se limpió
        assertEquals("", findTextField(formPanel, "Título de la película").getText());
    }

    @Test
    void onSave_controllerThrowsIllegalArgumentException_showsValidationMessage() throws Exception {
        // 1. Arrange: Llenar el formulario y configurar el mock para que lance una excepción
        fillForm("Título Válido", "Director Válido", 2020, 110, "ACCION");
        when(mockController.create(any(MovieRequest.class)))
                .thenThrow(new IllegalArgumentException("Error de negocio simulado"));
        JButton btnSave = findButton(formPanel, "Guardar");

        // 2. Act: Hacer clic en "Guardar"
        SwingUtilities.invokeAndWait(btnSave::doClick);

        // 3. Assert: Verificar que se mostró el mensaje de la excepción
        assertEquals("Error de negocio simulado", formPanel.lastMsg);
        assertEquals("Validación", formPanel.lastTitle);
        assertEquals(JOptionPane.WARNING_MESSAGE, formPanel.lastType);
    }

    @Test
    void onSave_controllerThrowsRuntimeException_showsErrorMessage() throws Exception {
        // 1. Arrange: Llenar el formulario y configurar el mock para que lance una excepción genérica
        fillForm("Título Válido", "Director Válido", 2020, 110, "ACCION");
        when(mockController.create(any(MovieRequest.class)))
                .thenThrow(new RuntimeException("Error de base de datos"));
        JButton btnSave = findButton(formPanel, "Guardar");

        // 2. Act: Hacer clic en "Guardar"
        SwingUtilities.invokeAndWait(btnSave::doClick);

        // 3. Assert: Verificar que se mostró el mensaje de error genérico
        assertEquals("Error al guardar: Error de base de datos", formPanel.lastMsg);
        assertEquals("Error", formPanel.lastTitle);
        assertEquals(JOptionPane.ERROR_MESSAGE, formPanel.lastType);
    }


    // ---------- Métodos de Ayuda (Helpers) ----------

    private void fillForm(String title, String director, int year, int duration, String genre) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            findTextField(formPanel, "Título de la película").setText(title);
            findTextField(formPanel, "Director(es) – máx. 120 caracteres").setText(director);
            String yearTooltip = "Año (1888 a " + (Year.now().getValue() + 1) + ")";
            findSpinner(formPanel, yearTooltip).setValue(year);
            findSpinner(formPanel, "Duración (1 a 999 minutos)").setValue(duration);
            findComboBox(formPanel).setSelectedItem(genre);
        });
    }

    private static JTextField findTextField(Container root, String toolTip) {
        return findComponent(root, JTextField.class, toolTip);
    }

    private static JSpinner findSpinner(Container root, String toolTip) {
        return findComponent(root, JSpinner.class, toolTip);
    }

    private static JComboBox<?> findComboBox(Container root) {

        return findComponent(root, JComboBox.class, null);
    }

    private static JButton findButton(Container root, String text) {
        List<JButton> buttons = new java.util.ArrayList<>();
        collectComponents(root, JButton.class, buttons);
        return buttons.stream()
                .filter(b -> text.equals(b.getText()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Botón con texto '" + text + "' no encontrado."));
    }

    private static <T extends JComponent> T findComponent(Container root, Class<T> type, String toolTip) {
        List<T> components = new java.util.ArrayList<>();
        collectComponents(root, type, components);
        return components.stream()
                .filter(c -> toolTip == null || toolTip.equals(c.getToolTipText()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Componente no encontrado: " + type.getSimpleName() + " con tooltip: " + toolTip));
    }

    private static <T extends Component> void collectComponents(Container root, Class<T> type, List<T> out) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) {
                out.add(type.cast(c));
            }
            if (c instanceof Container) {
                collectComponents((Container) c, type, out);
            }
        }
    }
}