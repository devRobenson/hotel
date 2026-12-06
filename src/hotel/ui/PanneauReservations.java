package hotel.ui;

import hotel.db.ExporterCSV;
import hotel.metier.RegleMetierException;
import hotel.model.Chambre;
import hotel.model.Client;
import hotel.model.Reservation;
import hotel.service.HotelService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Onglet Réservations : réservation, annulation, suppression, historique. */
public class PanneauReservations extends JPanel {

    private final HotelService service;
    private final JComboBox<Chambre> cmbChambre = new JComboBox<>();
    private final JComboBox<Client> cmbClient = new JComboBox<>();
    private final JSpinner spnArrivee = new JSpinner(new SpinnerDateModel());
    private final JSpinner spnDepart = new JSpinner(new SpinnerDateModel());
    private final JTextField txtRecherche = new JTextField(15);
    private final JLabel lblStatut = new JLabel(" ");
    private final JTable table;
    private final DefaultTableModel modele;
    private int idSelectionne = -1;

    public PanneauReservations(HotelService service) {
        super(new BorderLayout(5, 5));
        this.service = service;

        JPanel form = new JPanel(new GridLayout(4, 2, 5, 5));
        form.add(new JLabel("Chambre :")); form.add(cmbChambre);
        form.add(new JLabel("Client :")); form.add(cmbClient);
        form.add(new JLabel("Arrivée :")); form.add(spnArrivee);
        form.add(new JLabel("Départ :")); form.add(spnDepart);
        JSpinner.DateEditor editeur = new JSpinner.DateEditor(spnArrivee, "yyyy-MM-dd");
        spnArrivee.setEditor(editeur);
        spnDepart.setEditor(new JSpinner.DateEditor(spnDepart, "yyyy-MM-dd"));
        spnArrivee.setValue(new Date());
        spnDepart.setValue(java.sql.Date.valueOf(LocalDate.now().plusDays(1)));

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnReserver = new JButton("Réserver");
        JButton btnAnnuler = new JButton("Annuler séjour");
        JButton btnSupprimer = new JButton("Supprimer");
        JButton btnExporter = new JButton("Exporter CSV");
        boutons.add(btnReserver); boutons.add(btnAnnuler);
        boutons.add(btnSupprimer); boutons.add(btnExporter);

        modele = new DefaultTableModel(
            new Object[]{"ID", "Chambre", "Client", "Arrivée", "Départ",
                        "Nuits", "Tarif/nuit", "Montant", "Statut"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(modele);
        table.setRowSorter(new TableRowSorter<>(modele));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                idSelectionne = row >= 0
                    ? (Integer) modele.getValueAt(table.convertRowIndexToModel(row), 0) : -1;
            }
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

        btnReserver.addActionListener(e -> reserver());
        btnAnnuler.addActionListener(e -> annuler());
        btnSupprimer.addActionListener(e -> supprimer());
        btnExporter.addActionListener(e -> exporter());

        chargerListes();
        rafraichir();
    }

    private LocalDate dateSpinner(JSpinner spn) {
        return ((Date) spn.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void reserver() {
        if (cmbChambre.getSelectedIndex() < 0 || cmbClient.getSelectedIndex() < 0) {
            statut("Sélectionnez une chambre et un client."); return;
        }
        try {
            Chambre ch = (Chambre) cmbChambre.getSelectedItem();
            Client cl = (Client) cmbClient.getSelectedItem();
            Reservation r = service.reserver(ch.getId(), cl.getId(),
                dateSpinner(spnArrivee), dateSpinner(spnDepart));
            statut("Réservation n°" + r.getId() + " confirmée : " + ch.getNumero()
                + " pour " + cl.getNom() + " — " + r.getNombreNuits() + " nuit(s), "
                + String.format("%.0f", r.getMontant()) + " FCFA.");
            rafraichir();
        } catch (RegleMetierException ex) {
            statut("Refusé : " + ex.getMessage());
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void annuler() {
        if (idSelectionne < 0) { statut("Sélectionnez une réservation."); return; }
        try {
            service.annulerReservation(idSelectionne);
            statut("Réservation annulée.");
            rafraichir();
        } catch (RegleMetierException ex) {
            statut("Erreur : " + ex.getMessage());
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void supprimer() {
        if (idSelectionne < 0) { statut("Sélectionnez une réservation."); return; }
        try {
            service.reservations().supprimer(idSelectionne);
            statut("Réservation supprimée.");
            rafraichir();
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

    /** Recharge les listes déroulantes chambres/clients (appelé au changement d'onglet). */
    public void chargerListesPubliques() { chargerListes(); }

    private void chargerListes() {
        try {
            cmbChambre.removeAllItems();
            for (Chambre c : service.chambres().lister()) cmbChambre.addItem(c);
            cmbClient.removeAllItems();
            for (Client c : service.clients().lister()) cmbClient.addItem(c);
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void filtrer() {
        TableRowSorter<DefaultTableModel> sorter =
            (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        String texte = txtRecherche.getText().trim();
        sorter.setRowFilter(texte.isEmpty() ? null
            : javax.swing.RowFilter.regexFilter("(?i).*" + texte + ".*"));
    }

    public void rafraichir() {
        try {
            List<Reservation> liste = service.reservations().lister();
            modele.setRowCount(0);
            for (Reservation r : liste) {
                modele.addRow(new Object[]{
                    r.getId(), r.getChambreNumero(), r.getClientNom(),
                    r.getArrivee(), r.getDepart(), r.getNombreNuits(),
                    String.format("%.0f", r.getTarifNuit()),
                    String.format("%.0f", r.getMontant()), r.getStatut()});
            }
            statut(liste.isEmpty() ? "Aucune réservation." : liste.size() + " réservation(s).");
        } catch (SQLException ex) {
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void statut(String msg) { lblStatut.setText("  " + msg); }
}
