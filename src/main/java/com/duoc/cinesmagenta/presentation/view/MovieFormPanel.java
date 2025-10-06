package com.duoc.cinesmagenta.presentation.view;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.application.dto.MovieRequest;
import com.duoc.cinesmagenta.application.dto.MovieResponse;
import com.duoc.cinesmagenta.presentation.controller.MovieController;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.Year;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * Formulario de alta de películas.
 * Permite ingresar título, director, año, duración y género, valida los datos
 * y envía la creación al controlador.
 *
 * Contiene botones para guardar y limpiar el formulario.
 *
 * @author Lisbeth
 */

public class MovieFormPanel extends JPanel {

    private static final int MAX_DIRECTOR = 120;

    private final JTextField txtTitle    = new JTextField(30);
    private final JTextField txtDirector = new JTextField(30);

    private final JSpinner spYear = new JSpinner(
            new SpinnerNumberModel(Year.now().getValue(), 1888, Year.now().getValue() + 1, 1)
    );
    private final JSpinner spDuration = new JSpinner(
            new SpinnerNumberModel(90, 1, 999, 1)
    );
    private final JComboBox<String> cboGenre = new JComboBox<>(new String[]{
            "ACCION","DRAMA","COMEDIA","AVENTURA","ANIMACION","CIENCIA_FICCION","TERROR","ROMANCE"
    });

    public MovieFormPanel(MovieController controller) {
        super(new BorderLayout());

        // ----- Formulario -----
        JPanel form = new JPanel();
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel lblTitle    = new JLabel("Título:");
        JLabel lblDirector = new JLabel("Director:");
        JLabel lblYear     = new JLabel("Año:");
        JLabel lblDuration = new JLabel("Duración (min):");
        JLabel lblGenre    = new JLabel("Género:");

        // Spinners bien visibles
        spYear.setEditor(new JSpinner.NumberEditor(spYear, "####"));
        Dimension spinSize = new Dimension(80, spYear.getPreferredSize().height);
        spYear.setPreferredSize(spinSize);
        spDuration.setPreferredSize(spinSize);

        // Formato SIN separadores y edición estricta en Duración
        spDuration.setEditor(new JSpinner.NumberEditor(spDuration, "###"));
        javax.swing.JFormattedTextField durTF =
                ((JSpinner.NumberEditor) spDuration.getEditor()).getTextField();
        javax.swing.text.NumberFormatter durFmt =
                (javax.swing.text.NumberFormatter) durTF.getFormatter();
        durFmt.setAllowsInvalid(false);     // no permite texto inválido (letras, etc.)
        durFmt.setCommitsOnValidEdit(true); // confirma tan pronto como sea válido

        // Tooltips útiles
        txtTitle.setToolTipText("Título de la película");
        txtDirector.setToolTipText("Director(es) – máx. " + MAX_DIRECTOR + " caracteres");
        spYear.setToolTipText("Año (1888 a " + (Year.now().getValue() + 1) + ")");
        spDuration.setToolTipText("Duración (1 a 999 minutos)");
        cboGenre.setToolTipText("Selecciona un género válido");

        GroupLayout gl = new GroupLayout(form);
        form.setLayout(gl);
        gl.setAutoCreateGaps(true);
        gl.setAutoCreateContainerGaps(true);

        gl.setHorizontalGroup(
                gl.createSequentialGroup()
                        .addGroup(gl.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                .addComponent(lblTitle)
                                .addComponent(lblDirector)
                                .addComponent(lblYear)
                                .addComponent(lblDuration)
                                .addComponent(lblGenre))
                        .addGroup(gl.createParallelGroup(GroupLayout.Alignment.LEADING, true)
                                .addComponent(txtTitle)
                                .addComponent(txtDirector)
                                .addComponent(spYear, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addComponent(spDuration, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addComponent(cboGenre))
        );

        gl.setVerticalGroup(
                gl.createSequentialGroup()
                        .addGroup(gl.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                .addComponent(lblTitle).addComponent(txtTitle))
                        .addGroup(gl.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                .addComponent(lblDirector).addComponent(txtDirector))
                        .addGroup(gl.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                .addComponent(lblYear).addComponent(spYear))
                        .addGroup(gl.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                .addComponent(lblDuration).addComponent(spDuration))
                        .addGroup(gl.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                .addComponent(lblGenre).addComponent(cboGenre))
        );

        add(form, BorderLayout.CENTER);

        // ----- Botones -----
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnSave  = new JButton("Guardar");
        JButton btnClear = new JButton("Limpiar");
        actions.add(btnSave);
        actions.add(btnClear);
        add(actions, BorderLayout.SOUTH);

        btnSave.addActionListener(e -> onSave(controller));
        btnClear.addActionListener(e -> onClear());
    }

    // Método wrapper para hacer la clase testeable
    protected void showMessage(String msg, String title, int type) {
        JOptionPane.showMessageDialog(this, msg, title, type);
    }

    private void onSave(MovieController controller) {
        try {
            MovieRequest r = new MovieRequest();
            r.id = null; // alta
            r.title = txtTitle.getText().trim();
            r.director = txtDirector.getText().trim();
            r.year = (Integer) spYear.getValue();

            // --- VALIDACIÓN ESTRICTA DE DURACIÓN ---
            String rawDur = ((JSpinner.NumberEditor) spDuration.getEditor())
                    .getTextField().getText().trim();
            int durTyped;
            try {
                durTyped = Integer.parseInt(rawDur);
            } catch (NumberFormatException nfe) {
                showMessage("Duración debe ser un número entre 1 y 999.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                ((JSpinner.NumberEditor) spDuration.getEditor()).getTextField().requestFocusInWindow();
                ((JSpinner.NumberEditor) spDuration.getEditor()).getTextField().selectAll();
                return;
            }
            if (durTyped < 1 || durTyped > 999) {
                showMessage("La duración no puede superar 999 minutos.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                ((JSpinner.NumberEditor) spDuration.getEditor()).getTextField().requestFocusInWindow();
                ((JSpinner.NumberEditor) spDuration.getEditor()).getTextField().selectAll();
                return;
            }
            r.durationMinutes = durTyped;


            r.genre = ((String) cboGenre.getSelectedItem()); // ya viene en mayúsculas

            // Validaciones de UI
            if (r.title.isEmpty() || r.director.isEmpty()) {
                showMessage("Título y Director son obligatorios.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (r.director.length() > MAX_DIRECTOR) {
                showMessage("Director supera " + MAX_DIRECTOR + " caracteres.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }

            MovieResponse saved = controller.create(r);
            showMessage("Guardada id=" + saved.id,
                    "OK", JOptionPane.INFORMATION_MESSAGE);
            onClear();

        } catch (IllegalArgumentException ex) { // primero lo específico
            showMessage(ex.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) { // luego lo genérico
            showMessage("Error al guardar: " + (ex.getMessage() == null ? "Error inesperado." : ex.getMessage()),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onClear() {
        txtTitle.setText("");
        txtDirector.setText("");
        spYear.setValue(Year.now().getValue());
        spDuration.setValue(90);
        cboGenre.setSelectedIndex(0);
        txtTitle.requestFocus();
    }
}