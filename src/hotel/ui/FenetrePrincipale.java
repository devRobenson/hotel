package hotel.ui;

import hotel.service.HotelService;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;

/** Fenêtre principale avec onglets : référentiels et opérations. */
public class FenetrePrincipale extends JFrame {

    private final PanneauChambres panneauChambres;
    private final PanneauClients panneauClients;
    private final PanneauReservations panneauReservations;
    private final PanneauSynthese panneauSynthese;

    public FenetrePrincipale(HotelService service) {
        super("Gestion d'hôtel");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);

        panneauChambres = new PanneauChambres(service);
        panneauClients = new PanneauClients(service);
        panneauReservations = new PanneauReservations(service);
        panneauSynthese = new PanneauSynthese(service);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Chambres", panneauChambres);
        onglets.addTab("Clients", panneauClients);
        onglets.addTab("Réservations", panneauReservations);
        onglets.addTab("Synthèse", panneauSynthese);
        onglets.addChangeListener(e -> {
            // rafraîchit les listes déroulantes après modification des référentiels
            panneauReservations.chargerListesPubliques();
            panneauReservations.rafraichir();
        });

        add(onglets);
    }

    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            try {
                hotel.db.ConnectionBD bd =
                    hotel.db.ConnectionBD.depuisFichier("config.properties");
                bd.initialiser();
                java.sql.Connection con = bd.getConnection();
                new FenetrePrincipale(new HotelService(con)).setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null,
                    "Impossible de se connecter à la base de données.\n" + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
