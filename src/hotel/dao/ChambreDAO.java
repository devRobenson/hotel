package hotel.dao;

import hotel.metier.RegleMetierException;
import hotel.model.Chambre;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ChambreDAO {

    private final Connection con;

    public ChambreDAO(Connection con) {
        this.con = con;
    }

    public int ajouter(Chambre c) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO chambre (numero, tarif, categorie) VALUES (?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getNumero());
            ps.setDouble(2, c.getTarif());
            ps.setString(3, c.getCategorie());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    c.setId(rs.getInt(1));
                    return c.getId();
                }
            }
        }
        return -1;
    }

    public List<Chambre> lister() throws SQLException {
        List<Chambre> liste = new ArrayList<>();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, numero, tarif, categorie FROM chambre ORDER BY numero")) {
            while (rs.next()) {
                liste.add(new Chambre(rs.getInt(1), rs.getString(2),
                    rs.getDouble(3), rs.getString(4)));
            }
        }
        return liste;
    }

    public Chambre trouverParId(int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT id, numero, tarif, categorie FROM chambre WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Chambre(rs.getInt(1), rs.getString(2),
                        rs.getDouble(3), rs.getString(4));
                }
            }
        }
        return null;
    }

    public void modifier(Chambre c) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE chambre SET numero = ?, tarif = ?, categorie = ? WHERE id = ?")) {
            ps.setString(1, c.getNumero());
            ps.setDouble(2, c.getTarif());
            ps.setString(3, c.getCategorie());
            ps.setInt(4, c.getId());
            ps.executeUpdate();
        }
    }

    /**
     * Supprime une chambre. Bloquée s'il existe des réservations actives
     * (statut 'confirmee') pour cette chambre.
     */
    public void supprimer(int id) throws SQLException, RegleMetierException {
        int actives = compterReservationsActives(id);
        if (actives > 0) {
            throw new RegleMetierException(
                "Suppression impossible : " + actives + " réservation(s) active(s) sur cette chambre.");
        }
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM reservation WHERE chambre_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM chambre WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public int compterReservationsActives(int chambreId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM reservation WHERE chambre_id = ? AND statut = 'confirmee'")) {
            ps.setInt(1, chambreId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
