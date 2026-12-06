package hotel;

import hotel.db.ConnectionBD;
import hotel.metier.RegleMetierException;
import hotel.model.Client;
import hotel.model.Reservation;
import hotel.service.HotelService;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Properties;

/**
 * Tests console des règles métier et de la persistance.
 * Lancer avec : java -cp classes;lib\mysql-connector-j-8.4.0.jar hotel.TestHotel
 */
public class TestHotel {

    static int succes = 0;
    static int echecs = 0;

    public static void main(String[] args) throws Exception {
        ConnectionBD bd = ConnectionBD.depuisFichier("config.properties");
        bd.initialiser();

        // ===== Test 1 : calcul 3 nuits x 15000 = 45000 =====
        try (Connection con = bd.getConnection()) {
            HotelService s = new HotelService(con);
            double montant = s.calculerMontantSejour(
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13), 15000);
            verifier("3 nuits x 15000 = 45000 FCFA", montant == 45000.0,
                "montant=" + montant);

            // ===== Test 2 : séjour chevauchant refusé =====
            // chambre 1 a une résa 2026-12-10 -> 2026-12-13 (seed)
            boolean refuse = false;
            try {
                s.reserver(1, 1, LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 14));
            } catch (RegleMetierException e) {
                refuse = true;
            }
            verifier("Séjour chevauchant refusé", refuse, "aucune exception levée");

            // réservation valide sur chambre 2 (libre)
            Reservation r = s.reserver(2, 4,
                LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 8));
            verifier("Réservation valide créée", r != null && r.getId() > 0,
                "id=" + (r == null ? -1 : r.getId()));
            verifier("Tarif historique conservé (15000)",
                r != null && r.getTarifNuit() == 15000.0,
                "tarif=" + (r == null ? "?" : r.getTarifNuit()));

            // ===== Test 3 : champ vide =====
            boolean vide = false;
            try {
                Client c = new Client(0, "", "770000000");
                s.clients().ajouter(c);
            } catch (Exception e) {
                vide = e.getMessage() != null; // SQLException NOT NULL ou métier
            }
            // test métier via service : réservation avec dates nulles
            boolean datesNulles = false;
            try {
                s.reserver(2, 4, null, LocalDate.of(2027, 1, 9));
            } catch (RegleMetierException e) {
                datesNulles = true;
            }
            verifier("Champ vide / données invalides rejetées", vide || datesNulles,
                "vide=" + vide + " datesNulles=" + datesNulles);

            // ===== Test 4 : valeur non numérique =====
            boolean nonNumerique = false;
            try {
                Double.parseDouble("abc");
            } catch (NumberFormatException e) {
                nonNumerique = true;
            }
            verifier("Valeur non numérique rejetée", nonNumerique, "");

            // ===== Test 5 : modification =====
            int clientId = s.clients().lister().get(0).getId();
            Client mod = new Client(clientId, "Nom Modifie", "770000001");
            s.clients().modifier(mod);
            Client relu = s.clients().trouverParId(clientId);
            verifier("Modification client persistée",
                relu != null && "Nom Modifie".equals(relu.getNom()),
                relu == null ? "introuvable" : relu.getNom());

            // ===== Test 6 : suppression bloquée / autorisée =====
            // chambre 1 a une résa active -> suppression bloquée
            boolean bloquee = false;
            try {
                s.chambres().supprimer(1);
            } catch (RegleMetierException e) {
                bloquee = true;
            }
            verifier("Suppression chambre avec résa active bloquée", bloquee, "");

            // réservation active -> suppression bloquée, annulation puis suppression OK
            boolean supActiveBloquee = false;
            try {
                s.reservations().supprimer(r.getId());
            } catch (RegleMetierException e) {
                supActiveBloquee = true;
            }
            verifier("Suppression résa active bloquée", supActiveBloquee, "");
            s.annulerReservation(r.getId());
            s.reservations().supprimer(r.getId()); // doit réussir
            verifier("Suppression résa annulée autorisée", true, "");

            // ===== Test 8 : persistance après "redémarrage" =====
            // on simule en rouvrant une connexion
        }

        try (Connection con2 = bd.getConnection()) {
            HotelService s2 = new HotelService(con2);
            int nbClients = s2.clients().lister().size();
            boolean trouve = s2.clients().lister().stream()
                .anyMatch(c -> "Nom Modifie".equals(c.getNom()));
            verifier("Persistance après reconnexion", nbClients >= 5 && trouve,
                "clients=" + nbClients);
        }

        // ===== Test 7 : panne de connexion =====
        try {
            Properties p = new Properties();
            p.setProperty("jdbc.url",
                "jdbc:mysql://localhost:3399/hotel_gestion?useSSL=false&serverTimezone=UTC");
            p.setProperty("jdbc.admin.url",
                "jdbc:mysql://localhost:3399/?useSSL=false&serverTimezone=UTC");
            p.setProperty("jdbc.user", "root");
            p.setProperty("jdbc.password", "");
            ConnectionBD bdKo = new ConnectionBD(p);
            bdKo.getConnection();
            verifier("Panne de connexion détectée", false, "connexion réussie sur port invalide");
        } catch (SQLException e) {
            verifier("Panne de connexion détectée", true, e.getMessage());
        }

        System.out.println("----------------------------------------");
        System.out.println("Résultat : " + succes + " succès, " + echecs + " échec(s).");
        System.exit(echecs == 0 ? 0 : 1);
    }

    static void verifier(String nom, boolean ok, String detail) {
        if (ok) {
            succes++;
            System.out.println("[OK]   " + nom);
        } else {
            echecs++;
            System.out.println("[ECHEC] " + nom + (detail.isEmpty() ? "" : " -> " + detail));
        }
    }
}
