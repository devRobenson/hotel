package hotel.service;

import hotel.dao.ChambreDAO;
import hotel.dao.ClientDAO;
import hotel.dao.ReservationDAO;
import hotel.metier.RegleMetierException;
import hotel.model.Chambre;
import hotel.model.Reservation;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Service métier : applique les règles de gestion
 * (départ après arrivée, pas de chevauchement de réservations actives,
 * tarif historique conservé) dans une transaction.
 */
public class HotelService {

    private final Connection con;
    private final ChambreDAO chambreDAO;
    private final ClientDAO clientDAO;
    private final ReservationDAO reservationDAO;

    public HotelService(Connection con) {
        this.con = con;
        this.chambreDAO = new ChambreDAO(con);
        this.clientDAO = new ClientDAO(con);
        this.reservationDAO = new ReservationDAO(con);
    }

    public ChambreDAO chambres() { return chambreDAO; }
    public ClientDAO clients() { return clientDAO; }
    public ReservationDAO reservations() { return reservationDAO; }

    /**
     * Réserve une chambre pour un client.
     * Règles : dates valides, chambre et client existants, pas de
     * chevauchement avec une réservation active. Le tarif de la chambre
     * est figé dans tarif_nuit (tarif historique).
     */
    public Reservation reserver(int chambreId, int clientId,
                                LocalDate arrivee, LocalDate depart)
            throws SQLException, RegleMetierException {
        if (arrivee == null || depart == null) {
            throw new RegleMetierException("Les dates d'arrivée et de départ sont obligatoires.");
        }
        if (!depart.isAfter(arrivee)) {
            throw new RegleMetierException("Le départ doit être après l'arrivée.");
        }
        Chambre chambre = chambreDAO.trouverParId(chambreId);
        if (chambre == null) {
            throw new RegleMetierException("Chambre introuvable.");
        }
        if (clientDAO.trouverParId(clientId) == null) {
            throw new RegleMetierException("Client introuvable.");
        }

        boolean autoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            int chevauchements = reservationDAO.compterChevauchements(
                chambreId, arrivee, depart, 0);
            if (chevauchements > 0) {
                throw new RegleMetierException(
                    "Réservation impossible : la chambre est déjà réservée sur cette période.");
            }
            Reservation r = new Reservation();
            r.setChambreId(chambreId);
            r.setClientId(clientId);
            r.setArrivee(arrivee);
            r.setDepart(depart);
            r.setTarifNuit(chambre.getTarif()); // tarif historique conservé
            r.setStatut("confirmee");
            reservationDAO.ajouter(r);
            con.commit();
            return reservationDAO.trouverParId(r.getId());
        } catch (SQLException | RegleMetierException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(autoCommit);
        }
    }

    /** Annule une réservation (libère la chambre, tarif conservé en base). */
    public void annulerReservation(int id) throws SQLException, RegleMetierException {
        Reservation r = reservationDAO.trouverParId(id);
        if (r == null) {
            throw new RegleMetierException("Réservation introuvable.");
        }
        if ("annulee".equals(r.getStatut())) {
            throw new RegleMetierException("Cette réservation est déjà annulée.");
        }
        reservationDAO.annuler(id);
    }

    /**
     * Indicateur : montant d'un séjour = nombre de nuits × tarif.
     */
    public double calculerMontantSejour(LocalDate arrivee, LocalDate depart, double tarifNuit) {
        if (arrivee == null || depart == null || !depart.isAfter(arrivee)) {
            return 0;
        }
        long nuits = java.time.temporal.ChronoUnit.DAYS.between(arrivee, depart);
        return nuits * tarifNuit;
    }

    /**
     * Indicateur : taux de chambres réservées à une date donnée
     * (en %, 0 si aucune chambre).
     */
    public double tauxOccupation(LocalDate date) throws SQLException {
        int total = reservationDAO.compterChambres();
        if (total == 0) {
            return 0;
        }
        List<Reservation> actives = reservationDAO.listerActivesAdate(date);
        // une chambre ne compte qu'une fois même si plusieurs réservations
        long chambresOccupees = actives.stream().map(Reservation::getChambreId).distinct().count();
        return chambresOccupees * 100.0 / total;
    }

    /** Nombre de réservations actives à une date donnée. */
    public int compterReservationsActivesAdate(LocalDate date) throws SQLException {
        return reservationDAO.listerActivesAdate(date).size();
    }
}
