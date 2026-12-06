package hotel;

import hotel.db.ConnectionBD;
import hotel.service.HotelService;
import hotel.ui.FenetrePrincipale;
import java.sql.Connection;
import javax.swing.JOptionPane;

/** Point d'entrée de l'application de gestion d'hôtel. */
public class Main {

    public static void main(String[] args) {
        try {
            ConnectionBD bd = ConnectionBD.depuisFichier("config.properties");
            bd.initialiser();
            Connection con = bd.getConnection();
            HotelService service = new HotelService(con);
            FenetrePrincipale fenetre = new FenetrePrincipale(service);
            fenetre.setVisible(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null,
                "Impossible de se connecter à la base de données.\n" + ex.getMessage(),
                "Erreur", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
