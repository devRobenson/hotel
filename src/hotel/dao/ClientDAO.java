package hotel.dao;

import hotel.metier.RegleMetierException;
import hotel.model.Client;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ClientDAO {

    private final Connection con;

    public ClientDAO(Connection con) {
        this.con = con;
    }

    public int ajouter(Client c) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO client (nom, telephone) VALUES (?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getNom());
            ps.setString(2, c.getTelephone());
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

    public List<Client> lister() throws SQLException {
        List<Client> liste = new ArrayList<>();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nom, telephone FROM client ORDER BY nom")) {
            while (rs.next()) {
                liste.add(new Client(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return liste;
    }

    public Client trouverParId(int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT id, nom, telephone FROM client WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Client(rs.getInt(1), rs.getString(2), rs.getString(3));
                }
            }
        }
        return null;
    }

    public void modifier(Client c) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE client SET nom = ?, telephone = ? WHERE id = ?")) {
            ps.setString(1, c.getNom());
            ps.setString(2, c.getTelephone());
            ps.setInt(3, c.getId());
            ps.executeUpdate();
        }
    }

    /** Suppression bloquée si le client a des réservations. */
    public void supprimer(int id) throws SQLException, RegleMetierException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM reservation WHERE client_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new RegleMetierException(
                        "Suppression impossible : ce client possède des réservations.");
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM client WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
