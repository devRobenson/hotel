package hotel.dao;

import hotel.model.Reservation;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReservationDAO {

    private final Connection con;

    public ReservationDAO(Connection con) {
        this.con = con;
    }

    public int ajouter(Reservation r) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO reservation (chambre_id, client_id, arrivee, depart, tarif_nuit, statut) " +
                "VALUES (?, ?, ?, ?, ?, ?)",
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getChambreId());
            ps.setInt(2, r.getClientId());
            ps.setDate(3, Date.valueOf(r.getArrivee()));
            ps.setDate(4, Date.valueOf(r.getDepart()));
            ps.setDouble(5, r.getTarifNuit());
            ps.setString(6, r.getStatut());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    r.setId(rs.getInt(1));
                    return r.getId();
                }
            }
        }
        return -1;
    }

    private static final String SELECT_JOIN =
        "SELECT r.id, r.chambre_id, r.client_id, r.arrivee, r.depart, r.tarif_nuit, r.statut, " +
        "c.numero, cl.nom " +
        "FROM reservation r " +
        "JOIN chambre c ON c.id = r.chambre_id " +
        "JOIN client cl ON cl.id = r.client_id ";

    public List<Reservation> lister() throws SQLException {
        List<Reservation> liste = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                SELECT_JOIN + "ORDER BY r.arrivee DESC, r.id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapper(rs));
            }
        }
        return liste;
    }

    public Reservation trouverParId(int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT_JOIN + "WHERE r.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapper(rs);
                }
            }
        }
        return null;
    }

    /**
     * Compte les réservations actives ('confirmee') d'une chambre qui
     * chevauchent la période [arrivee, depart[. excludeId permet
     * d'exclure une réservation lors d'une modification.
     */
    public int compterChevauchements(int chambreId, LocalDate arrivee, LocalDate depart,
                                     int excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservation " +
            "WHERE chambre_id = ? AND statut = 'confirmee' " +
            "AND arrivee < ? AND depart > ?";
        if (excludeId > 0) {
            sql += " AND id <> ?";
        }
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, chambreId);
            ps.setDate(2, Date.valueOf(depart));
            ps.setDate(3, Date.valueOf(arrivee));
            if (excludeId > 0) {
                ps.setInt(4, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Annule une réservation (statut -> 'annulee'), tarif historique conservé. */
    public void annuler(int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE reservation SET statut = 'annulee' WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /**
     * Supprime une réservation. Autorisée uniquement si elle est annulée ;
     * une réservation active doit d'abord être annulée.
     */
    public void supprimer(int id) throws SQLException, hotel.metier.RegleMetierException {
        Reservation r = trouverParId(id);
        if (r == null) {
            throw new hotel.metier.RegleMetierException("Réservation introuvable.");
        }
        if (!"annulee".equals(r.getStatut())) {
            throw new hotel.metier.RegleMetierException(
                "Suppression impossible : la réservation est active. Annulez-la d'abord.");
        }
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM reservation WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Réservations actives occupant une chambre à une date donnée. */
    public List<Reservation> listerActivesAdate(LocalDate date) throws SQLException {
        List<Reservation> liste = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                SELECT_JOIN + "WHERE r.statut = 'confirmee' AND r.arrivee <= ? AND r.depart > ? " +
                "ORDER BY c.numero")) {
            ps.setDate(1, Date.valueOf(date));
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public int compterChambres() throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM chambre")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Reservation mapper(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt(1));
        r.setChambreId(rs.getInt(2));
        r.setClientId(rs.getInt(3));
        Date a = rs.getDate(4);
        Date d = rs.getDate(5);
        r.setArrivee(a == null ? null : a.toLocalDate());
        r.setDepart(d == null ? null : d.toLocalDate());
        r.setTarifNuit(rs.getDouble(6));
        r.setStatut(rs.getString(7));
        r.setChambreNumero(rs.getString(8));
        r.setClientNom(rs.getString(9));
        return r;
    }
}
