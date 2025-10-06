
package com.duoc.cinesmagenta.presentation.view;

/////Lisbeth_Bilbao_Semana8

import com.duoc.cinesmagenta.application.usecase.FilterMoviesUseCase;
import com.duoc.cinesmagenta.application.usecase.FindMoviesByDirectorUseCase;
import com.duoc.cinesmagenta.domain.model.Genre;
import com.duoc.cinesmagenta.domain.model.Movie;
import com.duoc.cinesmagenta.infrastructure.jdbc.JdbcMovieDirectorRepository;
import com.duoc.cinesmagenta.infrastructure.jdbc.JdbcMovieFilterRepository;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/**
 * Ventana de diálogo que muestra la lista de películas con filtros avanzados.
 * Permite buscar por género y rango de años o por nombre de director con género opcional.
 *
 * Muestra los resultados en una tabla y ofrece opciones para limpiar filtros y cerrar la ventana.
 *
 * @author Lisbeth
 */

public class ListMoviesDialog extends JDialog {

    // Casos de uso
    private final FilterMoviesUseCase byGenreYearsUC;
    private final FindMoviesByDirectorUseCase byDirectorUC;

    // Tabla compartida
    private JTable table;
    private DefaultTableModel model;

    // TAB 1 (Género + Años)
    private JComboBox<Genre> cmbGenre1;
    private JSpinner spFrom;
    private JSpinner spTo;

    // TAB 2 (Director + Género opcional)
    private JTextField txtDirector;
    private JComboBox<Genre> cmbGenre2; // índice 0 = (cualquiera)

    public ListMoviesDialog(JFrame owner) {
        super(owner, "Listar películas (con filtros)", true);
        this.byGenreYearsUC = new FilterMoviesUseCase(new JdbcMovieFilterRepository());
        this.byDirectorUC   = new FindMoviesByDirectorUseCase(new JdbcMovieDirectorRepository());
        initUI();
        loadAll();
        setSize(980, 560);
        setLocationRelativeTo(owner);
    }

    private void initUI() {
        setLayout(new BorderLayout(10, 10));

        // ── Tabs de filtros ────────────────────────────────────────────────────
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Por género y años", buildGenreYearsTab());
        tabs.addTab("Por director", buildDirectorTab());
        add(tabs, BorderLayout.NORTH);

        // ── Tabla (compartida) ────────────────────────────────────────────────
        model = new DefaultTableModel(new Object[]{"ID","Título","Director","Año","Duración","Género"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(22);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // ── Botonera (abajo) ──────────────────────────────────────────────────
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnClose = new JButton("Cerrar");
        btnClose.addActionListener(e -> dispose());
        south.add(btnClose);
        add(south, BorderLayout.SOUTH);
    }

    // ============ TAB 1: Género + Años =======================================
    private JPanel buildGenreYearsTab() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0;
        p.add(new JLabel("Género:"), c);

        cmbGenre1 = new JComboBox<>(Genre.values());
        cmbGenre1.insertItemAt(null, 0); // "cualquiera"
        cmbGenre1.setSelectedIndex(0);
        c.gridx = 1; c.gridy = 0; c.weightx = 1;
        p.add(cmbGenre1, c);

        int current = Year.now().getValue();
        c.gridx = 2; c.gridy = 0; c.weightx = 0;
        p.add(new JLabel("Desde:"), c);
        spFrom = new JSpinner(new SpinnerNumberModel(1980, 1888, current, 1));
        c.gridx = 3; c.gridy = 0;
        p.add(spFrom, c);

        c.gridx = 4; c.gridy = 0;
        p.add(new JLabel("Hasta:"), c);
        spTo = new JSpinner(new SpinnerNumberModel(current, 1888, current, 1));
        c.gridx = 5; c.gridy = 0;
        p.add(spTo, c);

        JButton btnFilter = new JButton("Filtrar");
        btnFilter.addActionListener(e -> doFilterByGenreYears());
        c.gridx = 6; c.gridy = 0;
        p.add(btnFilter, c);

        JButton btnClear = new JButton("Limpiar");
        btnClear.addActionListener(e -> {
            cmbGenre1.setSelectedIndex(0);
            spFrom.setValue(1980);
            spTo.setValue(Year.now().getValue());
            loadAll();
        });
        c.gridx = 7; c.gridy = 0;
        p.add(btnClear, c);

        return p;
    }

    // ============ TAB 2: Director (+ género opcional) ========================
    private JPanel buildDirectorTab() {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0;
        p.add(new JLabel("Director contiene:"), c);

        txtDirector = new JTextField();
        c.gridx = 1; c.gridy = 0; c.weightx = 1.6;
        p.add(txtDirector, c);

        c.gridx = 2; c.gridy = 0; c.weightx = 0;
        p.add(new JLabel("Género:"), c);

        cmbGenre2 = new JComboBox<>(Genre.values());
        cmbGenre2.insertItemAt(null, 0); // "(cualquiera)"
        cmbGenre2.setSelectedIndex(0);
        c.gridx = 3; c.gridy = 0; c.weightx = 1;
        p.add(cmbGenre2, c);

        JButton btnFilter = new JButton("Filtrar");
        btnFilter.addActionListener(e -> doFilterByDirector());
        c.gridx = 4; c.gridy = 0;
        p.add(btnFilter, c);

        JButton btnClear = new JButton("Limpiar");
        btnClear.addActionListener(e -> {
            txtDirector.setText("");
            cmbGenre2.setSelectedIndex(0);
            loadAll();
        });
        c.gridx = 5; c.gridy = 0;
        p.add(btnClear, c);

        return p;
    }

    private void loadAll() {
        // Por defecto: todo (usando el modo género/años sin filtros)
        fillTable(byGenreYearsUC.execute(Optional.empty(), Optional.empty(), Optional.empty()));
    }

    private void doFilterByGenreYears() {
        Integer from = (Integer) spFrom.getValue();
        Integer to   = (Integer) spTo.getValue();
        if (from > to) {
            JOptionPane.showMessageDialog(this,
                    "El año 'Desde' no puede ser mayor que 'Hasta'.",
                    "Filtro inválido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Genre g = (Genre) cmbGenre1.getSelectedItem();
        List<Movie> data = byGenreYearsUC.execute(
                Optional.ofNullable(g),
                Optional.ofNullable(from),
                Optional.ofNullable(to)
        );
        fillTable(data);
    }

    private void doFilterByDirector() {
        String text = txtDirector.getText() == null ? "" : txtDirector.getText().trim();
        if (text.length() < 2) {
            JOptionPane.showMessageDialog(this,
                    "Ingresa al menos 2 caracteres para buscar por director.",
                    "Dato requerido", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Genre g = (Genre) cmbGenre2.getSelectedItem(); // null = "(cualquiera)"
        List<Movie> data = byDirectorUC.execute(
                Optional.of(text),
                Optional.ofNullable(g)
        );
        fillTable(data);
    }

    private void fillTable(List<Movie> data) {
        model.setRowCount(0);
        for (Movie m : data) {
            model.addRow(new Object[]{
                    m.getId(), m.getTitle(), m.getDirector(), m.getYear(),
                    m.getDurationMinutes(), m.getGenre()
            });
        }
    }
}

