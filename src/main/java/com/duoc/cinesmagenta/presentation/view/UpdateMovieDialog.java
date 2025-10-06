package com.duoc.cinesmagenta.presentation.view;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.application.dto.MovieRequest;
import com.duoc.cinesmagenta.application.dto.MovieResponse;
import com.duoc.cinesmagenta.presentation.controller.MovieController;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Year;
import java.util.Optional;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * Diálogo para modificar una película existente.
 * Permite cargar por ID, editar campos (título, director, año, duración y género)
 * con validaciones simples, y guardar los cambios.
 *
 * Botones: Cargar, Guardar cambios, Limpiar y Cancelar.
 *
 * @author Lisbeth
 */

public class UpdateMovieDialog extends JDialog {

    private final MovieController controller;

    private final JTextField txtId = new JTextField(8);
    private final JTextField txtTitulo = new JTextField(24);
    private final JTextField txtDirector = new JTextField(24);

    private final JSpinner spAnio = new JSpinner(
            new SpinnerNumberModel(Year.now().getValue(), 1888, Year.now().getValue() + 1, 1)
    );

    private final JSpinner spDuracion = new JSpinner(
            new SpinnerNumberModel(90, 1, 999, 1)
    );

    private final JComboBox<String> cbGenero = new JComboBox<>(new String[]{
            "ACCION","DRAMA","COMEDIA","AVENTURA","ANIMACION","CIENCIA_FICCION","TERROR","ROMANCE"
    });

    private final JButton btnCargar   = new JButton("Cargar");
    private final JButton btnGuardar  = new JButton("Guardar cambios");
    private final JButton btnLimpiar  = new JButton("Limpiar");
    private final JButton btnCancelar = new JButton("Cancelar");

    private static final int MAX_DIRECTOR = 120; // usa 50 si tu BD sigue con VARCHAR(50)

    // ---- Wrappers para testear sin UI real ----
    protected void showMessage(String msg) {
        JOptionPane.showMessageDialog(this, msg);
    }
    protected void showMessage(String msg, String title, int type) {
        JOptionPane.showMessageDialog(this, msg, title, type);
    }
    // -------------------------------------------

    public UpdateMovieDialog(JFrame owner, MovieController controller) {
        super(owner, "Modificar Película", true);
        this.controller = controller;

        // Forzar formato sin separadores (ni puntos) en los spinners
        spAnio.setEditor(new JSpinner.NumberEditor(spAnio, "####")); // 4 dígitos, sin separador
        spDuracion.setEditor(new JSpinner.NumberEditor(spDuracion, "###")); // sin separador

        // Edición estricta para Duración (evita texto inválido y “autoajustes”)
        javax.swing.JFormattedTextField durTF =
                ((javax.swing.JSpinner.NumberEditor) spDuracion.getEditor()).getTextField();
        javax.swing.text.NumberFormatter durFmt =
                (javax.swing.text.NumberFormatter) durTF.getFormatter();
        durFmt.setCommitsOnValidEdit(true);

        // (Opcional) Mismo criterio para Año
        javax.swing.JFormattedTextField yTF =
                ((javax.swing.JSpinner.NumberEditor) spAnio.getEditor()).getTextField();
        javax.swing.text.NumberFormatter yFmt =
                (javax.swing.text.NumberFormatter) yTF.getFormatter();
        yFmt.setAllowsInvalid(false);
        yFmt.setCommitsOnValidEdit(true);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 8, 6, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;

        // ID + botón Cargar
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        form.add(new JLabel("ID:"), gc);
        JPanel idRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        idRow.add(txtId);
        idRow.add(btnCargar);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1;
        form.add(idRow, gc);
        row++;

        // Título
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        form.add(new JLabel("Título:"), gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1;
        form.add(txtTitulo, gc);
        row++;

        // Director
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        form.add(new JLabel("Director:"), gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1;
        form.add(txtDirector, gc);
        row++;

        // Año
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        form.add(new JLabel("Año:"), gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1;
        form.add(spAnio, gc);
        row++;

        // Duración
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        form.add(new JLabel("Duración (min):"), gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1;
        form.add(spDuracion, gc);
        row++;

        // Género
        gc.gridx = 0; gc.gridy = row; gc.weightx = 0;
        form.add(new JLabel("Género:"), gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1;
        form.add(cbGenero, gc);
        row++;

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.add(btnGuardar);
        actions.add(btnLimpiar);
        actions.add(btnCancelar);

        setLayout(new BorderLayout(8, 8));
        add(form, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);

        btnCargar.addActionListener(e -> onLoad());
        btnGuardar.addActionListener(e -> onUpdate());
        btnLimpiar.addActionListener(e -> clear());
        btnCancelar.addActionListener(e -> dispose());

        pack();
        setLocationRelativeTo(owner);
    }

    private void clear() {
        txtId.setText("");
        txtTitulo.setText("");
        txtDirector.setText("");
        spAnio.setValue(Year.now().getValue());
        spDuracion.setValue(90);
        cbGenero.setSelectedIndex(0);

        txtId.setEnabled(true);
        btnCargar.setEnabled(true);
    }

    private void onLoad() {
        try {
            int id = Integer.parseInt(txtId.getText().trim());
            if (id <= 0) {
                showMessage("El ID debe ser mayor que 0.", "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Optional<MovieResponse> opt = controller.getByIdOpt(id);
            if (opt.isEmpty()) {
                showMessage("No existe película con ID " + id + ".", "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }

            MovieResponse m = opt.get();
            txtTitulo.setText(m.title);
            txtDirector.setText(m.director);
            spAnio.setValue(m.year);
            spDuracion.setValue(m.durationMinutes);
            cbGenero.setSelectedItem(m.genre);

            txtId.setEnabled(false);
            btnCargar.setEnabled(false);

        } catch (NumberFormatException ex) {
            showMessage("El ID debe ser numérico.", "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            showMessage("Error al cargar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onUpdate() {
        try {
            int id = Integer.parseInt(txtId.getText().trim());
            String titulo = txtTitulo.getText().trim();
            String director = txtDirector.getText().trim();
            int anio = (Integer) spAnio.getValue();

            // Leer EXACTAMENTE lo que el usuario escribió en el spinner de Duración
            String rawDur = ((javax.swing.JSpinner.NumberEditor) spDuracion.getEditor())
                    .getTextField().getText().trim();
            int duracion;
            try {
                duracion = Integer.parseInt(rawDur);
            } catch (NumberFormatException nfe) {
                showMessage("Duración debe ser un número entre 1 y 999.", "Validación", JOptionPane.WARNING_MESSAGE);
                ((javax.swing.JSpinner.NumberEditor) spDuracion.getEditor()).getTextField().requestFocusInWindow();
                ((javax.swing.JSpinner.NumberEditor) spDuracion.getEditor()).getTextField().selectAll();
                return;
            }
            if (duracion < 1 || duracion > 999) {
                showMessage("La duración no puede superar 999 minutos.", "Validación", JOptionPane.WARNING_MESSAGE);
                ((javax.swing.JSpinner.NumberEditor) spDuracion.getEditor()).getTextField().requestFocusInWindow();
                ((javax.swing.JSpinner.NumberEditor) spDuracion.getEditor()).getTextField().selectAll();
                return;
            }

            String generoTxt = ((String) cbGenero.getSelectedItem()).toUpperCase();

            if (id <= 0) {
                showMessage("El ID debe ser mayor que 0.", "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (titulo.isBlank() || director.isBlank() || generoTxt.isBlank()) {
                showMessage("Título, Director y Género son obligatorios.", "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (director.length() > MAX_DIRECTOR) {
                showMessage("Director supera " + MAX_DIRECTOR + " caracteres. Acórtalo o separa en varios campos.",
                        "Validación", JOptionPane.WARNING_MESSAGE);
                return;
            }

            MovieRequest req = new MovieRequest();
            req.id = id;
            req.title = titulo;
            req.director = director;
            req.year = anio;
            req.durationMinutes = duracion; // usa el valor validado
            req.genre = generoTxt;

            boolean ok = controller.update(req);
            showMessage(ok ? "Película actualizada" : "No se actualizó");
            if (ok) dispose();

        } catch (IllegalArgumentException ex) {
            showMessage(ex.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            showMessage("Error al modificar: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
