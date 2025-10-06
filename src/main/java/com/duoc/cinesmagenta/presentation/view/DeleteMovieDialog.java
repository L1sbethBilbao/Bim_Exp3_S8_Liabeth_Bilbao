package com.duoc.cinesmagenta.presentation.view;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.presentation.controller.MovieController;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/**
 * Ventana de diálogo para eliminar películas del sistema.
 * Permite ingresar un ID, validar su existencia y confirmar la eliminación.
 *
 * Incluye botones para eliminar, limpiar el campo y cancelar la acción.
 *
 * @author Lisbeth
 */

public class DeleteMovieDialog extends JDialog {

    private final MovieController controller;

    private final JSpinner spId = new JSpinner(
            new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1)
    );

    private final JButton btnEliminar = new JButton("Eliminar");
    private final JButton btnLimpiar  = new JButton("Limpiar");
    private final JButton btnCancelar = new JButton("Cancelar");

    protected void showMessage(String msg, String title, int type) {
        JOptionPane.showMessageDialog(this, msg, title, type);
    }
    protected int confirm(String msg, String title, int optionType) {
        return JOptionPane.showConfirmDialog(this, msg, title, optionType);
    }

    public DeleteMovieDialog(JFrame owner, MovieController controller) {
        super(owner, "Eliminar Película", true);
        this.controller = controller;

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 8, 6, 8);
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0;
        form.add(new JLabel("ID:"), gc);
        gc.gridx = 1; gc.gridy = 0; gc.weightx = 1;
        form.add(spId, gc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actions.add(btnEliminar);
        actions.add(btnLimpiar);
        actions.add(btnCancelar);

        setLayout(new BorderLayout(8, 8));
        add(form, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);

        btnEliminar.addActionListener(e -> onDelete());
        btnLimpiar.addActionListener(e -> spId.setValue(1));
        btnCancelar.addActionListener(e -> dispose());

        pack();
        setLocationRelativeTo(owner);
    }

    private void onDelete() {
        try {
            int id = (Integer) spId.getValue();

            // validar existencia ANTES de confirmar
            if (!controller.existsById(id)) {
                showMessage("No existe película con ID " + id + ".", "Validación",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }

            int r = confirm("¿Eliminar ID " + id + "?", "Confirmar",
                    JOptionPane.YES_NO_OPTION);
            if (r != JOptionPane.YES_OPTION) return;

            boolean ok = controller.delete(id);
            showMessage(ok ? "Película eliminada" : "No se eliminó", "Resultado",
                    ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
            if (ok) dispose();

        } catch (IllegalArgumentException ex) {
            showMessage(ex.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            showMessage("Error al eliminar: " + ex.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }



}