package hotel.ui;

import hotel.model.Reservation;
import hotel.service.HotelService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import javax.swing.JTable;

/** Onglet Synthèse : indicateurs (nuits × tarif, taux d'occupation). */
public class PanneauSynthese extends JPanel {

    private final HotelService service;
    private final JSpinner spnDate = new JSpinner(new SpinnerDateModel());
    private final JTextField txtNuits = new JTextField(6);
    private final JTextField txtTarif = new JTextField(10);
    private final JLabel lblTaux = new JLabel("Taux d'occupation : -");
    private final JLabel lblReservations = new JLabel("Réservations actives : -");
    private final JLabel lblMontant = new JLabel("Montant du séjour : -");
    private final JLabel lblStatut = new JLabel(" ");
    private final JTable table;
    private final DefaultTableModel modele;

    public PanneauSynthese(HotelService service) {
        super(new BorderLayout(5, 5));
        this.service = service;
        spnDate.setEditor(new JSpinner.DateEditor(spnDate, "yyyy-MM-dd"));
        spnDate.setValue(new Date());

        // --- Indicateurs ---
        JPanel indicateurs = new JPanel(new GridLayout(0, 1, 3, 3));
        JPanel pDate = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pDate.add(new JLabel("Date :"));
        pDate.add(spnDate);
        JButton btnCalculer = new JButton("Calculer les indicateurs");
        pDate.add(btnCalculer);
        indicateurs.add(pDate);
        indicateurs.add(lblTaux);
        indicateurs.add(lblReservations);

        JPanel pMontant = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pMontant.add(new JLabel("Nombre de nuits :"));
        pMontant.add(txtNuits);
        pMontant.add(new JLabel("Tarif/nuit (FCFA) :"));
        pMontant.add(txtTarif);
        JButton btnMontant = new JButton("Calculer le montant");
        pMontant.add(btnMontant);
        indicateurs.add(pMontant);
        indicateurs.add(lblMontant);

        // --- Détail des réservations actives à la date ---
        modele = new DefaultTableModel(
            new Object[]{"Chambre", "Client", "Arrivée", "Départ", "Tarif/nuit", "Montant"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        table = new JTable(modele);

        add(indicateurs, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(lblStatut, BorderLayout.SOUTH);

        btnCalculer.addActionListener(e -> calculerIndicateurs());
        btnMontant.addActionListener(e -> calculerMontant());
        calculerIndicateurs();
    }

    private LocalDate dateSelectionnee() {
        return ((Date) spnDate.getValue()).toInstant()
            .atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private void calculerIndicateurs() {
        LocalDate date = dateSelectionnee();
        try {
            int totalChambres = service.reservations().compterChambres();
            if (totalChambres == 0) {
                lblTaux.setText("Taux d'occupation : aucune chambre enregistrée");
                lblReservations.setText("Réservations actives : 0");
                modele.setRowCount(0);
                statut("Aucune donnée disponible.");
                return;
            }
            double taux = service.tauxOccupation(date);
            int nbRes = service.compterReservationsActivesAdate(date);
            lblTaux.setText(String.format(
                "Taux d'occupation au %s : %.1f%% (%d/%d chambres)",
                date, taux, Math.round(taux * totalChambres / 100.0), totalChambres));
            lblReservations.setText("Réservations actives au " + date + " : " + nbRes
                + (nbRes == 0 ? " (aucune donnée)" : ""));
            List<Reservation> actives = service.reservations().listerActivesAdate(date);
            modele.setRowCount(0);
            for (Reservation r : actives) {
                modele.addRow(new Object[]{r.getChambreNumero(), r.getClientNom(),
                    r.getArrivee(), r.getDepart(),
                    String.format("%.0f", r.getTarifNuit()),
                    String.format("%.0f", r.getMontant())});
            }
            statut(actives.isEmpty() ? "Aucune réservation active à cette date."
                : actives.size() + " réservation(s) active(s).");
        } catch (SQLException ex) {
            lblTaux.setText("Taux d'occupation : erreur");
            lblReservations.setText("Réservations actives : erreur");
            statut("Erreur base : " + ex.getMessage());
        }
    }

    private void calculerMontant() {
        try {
            int nuits = Integer.parseInt(txtNuits.getText().trim());
            double tarif = Double.parseDouble(txtTarif.getText().trim());
            if (nuits <= 0 || tarif <= 0) {
                lblMontant.setText("Montant du séjour : valeurs invalides");
                return;
            }
            double montant = service.calculerMontantSejour(
                LocalDate.now(), LocalDate.now().plusDays(nuits), tarif);
            lblMontant.setText(String.format(
                "Montant du séjour (%d nuit(s) x %.0f FCFA) : %.0f FCFA",
                nuits, tarif, montant));
        } catch (NumberFormatException ex) {
            lblMontant.setText("Montant du séjour : saisie non numérique");
        }
    }

    private void statut(String msg) { lblStatut.setText("  " + msg); }
}
