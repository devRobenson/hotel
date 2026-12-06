package hotel.ui;

import hotel.db.ExporterCSV;
import hotel.metier.RegleMetierException;
import hotel.model.Client;
import hotel.service.HotelService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Onglet Clients : formulaire + CRUD + tableau + recherche + statut. */
public class PanneauClients extends JPanel {

    private final HotelService service;
    private final JTextField txtNom = new JTextField(15);
    private final JTextField txtTelephone = new JTextField(15);
    private final JTextField txtRecherche = new JTextField(15);
    private final JLabel lblStatut = new JLabel(" ");
    private final JTable table;
    private final DefaultTableModel modele;
    private int idSelectionne = -1;

    public PanneauClients(HotelService service) {
        super(new BorderLayout(5, 5));
        this.service = service;

        JPanel form = new JPanel(new GridLayout(2, 2, 5, 5));
        form.add(new JLabel("Nom :")); form.add(txtNom);
        form.add(new JLabel("Téléphone :")); form.add(txtTelephone);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnAjouter = new JButton("Ajouter");
        JButton btnModifier = new JButton("Modifier");
        JButton btnSupprimer = new JButton("Supprimer");
        JButton btnVider = new JButton("Nouveau");
        JButton btnExporter = new JButton("Exporter CSV");
        boutons.add(btnAjouter); boutons.add(btnModifier); boutons.add(btnSupprimer);
        boutons.add(btnVider); boutons.add(btnExporter);

        modele = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Téléphone"}, 0) {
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
            Client c = lireFormulaire();
            service.clients().ajouter(c);
            statut("Client " + c.getNom() + " ajouté.");
            rafraichir(); viderFormulaire();
        } catch (RegleMetierException ex) {
            statut("Erreur : " + ex.getMessage());
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void modifier() {
        if (idSelectionne < 0) { statut("Sélectionnez un client dans le tableau."); return; }
        try {
            Client c = lireFormulaire();
            c.setId(idSelectionne);
            service.clients().modifier(c);
            statut("Client modifié.");
            rafraichir(); viderFormulaire();
        } catch (RegleMetierException ex) {
            statut("Erreur : " + ex.getMessage());
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void supprimer() {
        if (idSelectionne < 0) { statut("Sélectionnez un client dans le tableau."); return; }
        try {
            service.clients().supprimer(idSelectionne);
            statut("Client supprimé.");
            rafraichir(); viderFormulaire();
        } catch (RegleMetierException ex) {
            statut("Erreur : " + ex.getMessage());
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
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

    private Client lireFormulaire() throws RegleMetierException {
        String nom = txtNom.getText().trim();
        String tel = txtTelephone.getText().trim();
        if (nom.isEmpty()) throw new RegleMetierException("Le nom est obligatoire.");
        if (tel.isEmpty()) throw new RegleMetierException("Le téléphone est obligatoire.");
        return new Client(idSelectionne, nom, tel);
    }

    private void remplirFormulaireDepuisSelection() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        row = table.convertRowIndexToModel(row);
        idSelectionne = (Integer) modele.getValueAt(row, 0);
        txtNom.setText((String) modele.getValueAt(row, 1));
        txtTelephone.setText((String) modele.getValueAt(row, 2));
    }

    private void viderFormulaire() { txtNom.setText(""); txtTelephone.setText(""); }

    private void filtrer() {
        TableRowSorter<DefaultTableModel> sorter =
            (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        String texte = txtRecherche.getText().trim();
        sorter.setRowFilter(texte.isEmpty() ? null
            : javax.swing.RowFilter.regexFilter("(?i).*" + texte + ".*"));
    }

    public void rafraichir() {
        try {
            List<Client> liste = service.clients().lister();
            modele.setRowCount(0);
            for (Client c : liste) {
                modele.addRow(new Object[]{c.getId(), c.getNom(), c.getTelephone()});
            }
            statut(liste.isEmpty() ? "Aucun client." : liste.size() + " client(s).");
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void statut(String msg) { lblStatut.setText("  " + msg); }
}
