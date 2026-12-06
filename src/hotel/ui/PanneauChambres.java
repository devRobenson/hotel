package hotel.ui;

import hotel.db.ExporterCSV;
import hotel.metier.RegleMetierException;
import hotel.model.Chambre;
import hotel.service.HotelService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Onglet Chambres : formulaire + CRUD + tableau + recherche + statut. */
public class PanneauChambres extends JPanel {

    private final HotelService service;
    private final JTextField txtNumero = new JTextField(10);
    private final JTextField txtTarif = new JTextField(10);
    private final JComboBox<String> cmbCategorie = new JComboBox<>(
        new String[]{"Standard", "Confort", "Suite"});
    private final JTextField txtRecherche = new JTextField(15);
    private final JLabel lblStatut = new JLabel(" ");
    private final JTable table;
    private final DefaultTableModel modele;
    private int idSelectionne = -1;

    public PanneauChambres(HotelService service) {
        super(new BorderLayout(5, 5));
        this.service = service;

        // --- Formulaire ---
        JPanel form = new JPanel(new GridLayout(3, 2, 5, 5));
        form.add(new JLabel("Numéro :")); form.add(txtNumero);
        form.add(new JLabel("Tarif (FCFA/nuit) :")); form.add(txtTarif);
        form.add(new JLabel("Catégorie :")); form.add(cmbCategorie);

        // --- Boutons CRUD ---
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnAjouter = new JButton("Ajouter");
        JButton btnModifier = new JButton("Modifier");
        JButton btnSupprimer = new JButton("Supprimer");
        JButton btnVider = new JButton("Nouveau");
        JButton btnExporter = new JButton("Exporter CSV");
        boutons.add(btnAjouter); boutons.add(btnModifier); boutons.add(btnSupprimer);
        boutons.add(btnVider); boutons.add(btnExporter);

        // --- Tableau ---
        modele = new DefaultTableModel(
            new Object[]{"ID", "Numéro", "Tarif", "Catégorie"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(modele);
        table.setRowSorter(new TableRowSorter<>(modele));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) remplirFormulaireDepuisSelection();
        });

        JPanel recherche = new JPanel(new FlowLayout(FlowLayout.LEFT));
        recherche.add(new JLabel("Recherche :"));
        recherche.add(txtRecherche);
        txtRecherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filtrer(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filtrer(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filtrer(); }
        });

        add(form, BorderLayout.NORTH);
        add(boutons, BorderLayout.CENTER);
        add(new JScrollPane(table), BorderLayout.SOUTH);
        // réorganise : formulaire + boutons en haut, tableau au centre
        removeAll();
        JPanel haut = new JPanel(new BorderLayout());
        JPanel centre = new JPanel(new BorderLayout());
        centre.add(form, BorderLayout.NORTH);
        centre.add(boutons, BorderLayout.SOUTH);
        haut.add(centre, BorderLayout.NORTH);
        haut.add(recherche, BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(lblStatut, BorderLayout.SOUTH);

        btnAjouter.addActionListener(e -> ajouter());
        btnModifier.addActionListener(e -> modifier());
        btnSupprimer.addActionListener(e -> supprimer());
        btnVider.addActionListener(e -> { viderFormulaire(); idSelectionne = -1; });
        btnExporter.addActionListener(e -> exporter());

        rafraichir();
    }

    private void ajouter() {
        try {
            Chambre c = lireFormulaire();
            service.chambres().ajouter(c);
            statut("Chambre " + c.getNumero() + " ajoutée.");
            rafraichir(); viderFormulaire();
        } catch (RegleMetierException | SQLException ex) {
            statut("Erreur : " + ex.getMessage());
        } catch (NumberFormatException ex) {
            statut("Erreur : le tarif doit être un nombre.");
        }
    }

    private void modifier() {
        if (idSelectionne < 0) { statut("Sélectionnez une chambre dans le tableau."); return; }
        try {
            Chambre c = lireFormulaire();
            c.setId(idSelectionne);
            service.chambres().modifier(c);
            statut("Chambre " + c.getNumero() + " modifiée.");
            rafraichir(); viderFormulaire();
        } catch (RegleMetierException | SQLException ex) {
            statut("Erreur : " + ex.getMessage());
        } catch (NumberFormatException ex) {
            statut("Erreur : le tarif doit être un nombre.");
        }
    }

    private void supprimer() {
        if (idSelectionne < 0) { statut("Sélectionnez une chambre dans le tableau."); return; }
        try {
            service.chambres().supprimer(idSelectionne);
            statut("Chambre supprimée.");
            rafraichir(); viderFormulaire();
        } catch (RegleMetierException | SQLException ex) {
            statut("Erreur : " + ex.getMessage());
        }
    }

    private void exporter() {
        JFileChooser fc = new JFileChooser();
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                ExporterCSV.exporterTable(table, fc.getSelectedFile().getAbsolutePath());
                statut("Export CSV effectué.");
            } catch (IOException ex) {
                statut("Erreur export : " + ex.getMessage());
            }
        }
    }

    private Chambre lireFormulaire() throws RegleMetierException {
        String numero = txtNumero.getText().trim();
        String tarifTxt = txtTarif.getText().trim();
        String categorie = (String) cmbCategorie.getSelectedItem();
        if (numero.isEmpty()) throw new RegleMetierException("Le numéro est obligatoire.");
        if (tarifTxt.isEmpty()) throw new RegleMetierException("Le tarif est obligatoire.");
        double tarif;
        try {
            tarif = Double.parseDouble(tarifTxt);
        } catch (NumberFormatException e) {
            throw new RegleMetierException("Le tarif doit être un nombre valide.");
        }
        if (tarif <= 0) throw new RegleMetierException("Le tarif doit être positif.");
        if (categorie == null || categorie.trim().isEmpty())
            throw new RegleMetierException("La catégorie est obligatoire.");
        return new Chambre(idSelectionne, numero, tarif, categorie.trim());
    }

    private void remplirFormulaireDepuisSelection() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        row = table.convertRowIndexToModel(row);
        idSelectionne = (Integer) modele.getValueAt(row, 0);
        txtNumero.setText((String) modele.getValueAt(row, 1));
        txtTarif.setText(String.valueOf(modele.getValueAt(row, 2)));
        cmbCategorie.setSelectedItem((String) modele.getValueAt(row, 3));
    }

    private void viderFormulaire() {
        txtNumero.setText(""); txtTarif.setText("");
        cmbCategorie.setSelectedIndex(0);
    }

    private void filtrer() {
        TableRowSorter<DefaultTableModel> sorter =
            (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        String texte = txtRecherche.getText().trim();
        if (texte.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(javax.swing.RowFilter.regexFilter("(?i).*" + texte + ".*"));
        }
    }

    public void rafraichir() {
        try {
            List<Chambre> liste = service.chambres().lister();
            modele.setRowCount(0);
            for (Chambre c : liste) {
                modele.addRow(new Object[]{c.getId(), c.getNumero(), c.getTarif(), c.getCategorie()});
            }
            statut(liste.isEmpty() ? "Aucune chambre." : liste.size() + " chambre(s).");
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void statut(String msg) { lblStatut.setText("  " + msg); }
}
