package hotel.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Socle commun : gestion de la connexion MySQL et initialisation du schéma.
 * Les paramètres sont lus depuis config.properties (jdbc.admin.url,
 * jdbc.url, jdbc.user, jdbc.password).
 */
public class ConnectionBD {

    private final String url;
    private final String utilisateur;
    private final String motDePasse;
    private final String urlAdmin;
    private final String nomBase;

    public ConnectionBD(Properties config) {
        this.url = config.getProperty("jdbc.url");
        this.utilisateur = config.getProperty("jdbc.user", "root");
        this.motDePasse = config.getProperty("jdbc.password", "");
        String admin = config.getProperty("jdbc.admin.url");
        if (admin == null || admin.isEmpty()) {
            admin = urlAdminParDefaut(url);
        }
        this.urlAdmin = admin;
        this.nomBase = nomBase(url);
    }

    /** Charge la configuration depuis un fichier properties. */
    public static ConnectionBD depuisFichier(String chemin) throws IOException {
        Properties p = new Properties();
        Path path = Paths.get(chemin);
        if (!Files.exists(path)) {
            path = Paths.get(System.getProperty("user.dir"), chemin);
        }
        try (InputStream in = new FileInputStream(path.toFile())) {
            p.load(in);
        }
        return new ConnectionBD(p);
    }

    /** Ouvre une connexion à la base configurée. */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    /**
     * Crée la base si nécessaire, crée les tables et insère les données
     * de démonstration si la table chambre est vide.
     */
    public void initialiser() throws SQLException {
        try (Connection admin = DriverManager.getConnection(urlAdmin, utilisateur, motDePasse);
             Statement st = admin.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + nomBase + "`");
        }
        try (Connection con = getConnection();
             Statement st = con.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS chambre (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  numero VARCHAR(20) NOT NULL UNIQUE," +
                "  tarif DOUBLE NOT NULL," +
                "  categorie VARCHAR(50) NOT NULL" +
                ")");
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS client (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  nom VARCHAR(100) NOT NULL," +
                "  telephone VARCHAR(30) NOT NULL" +
                ")");
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS reservation (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  chambre_id INT NOT NULL," +
                "  client_id INT NOT NULL," +
                "  arrivee DATE NOT NULL," +
                "  depart DATE NOT NULL," +
                "  tarif_nuit DOUBLE NOT NULL," +
                "  statut VARCHAR(20) NOT NULL DEFAULT 'confirmee'," +
                "  CONSTRAINT fk_res_chambre FOREIGN KEY (chambre_id) REFERENCES chambre(id)," +
                "  CONSTRAINT fk_res_client FOREIGN KEY (client_id) REFERENCES client(id)" +
                ")");
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM chambre")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    insererDonneesInitiales(st);
                }
            }
        }
    }

    private void insererDonneesInitiales(Statement st) throws SQLException {
        String[][] chambres = {
            {"101", "15000", "Standard"},
            {"102", "15000", "Standard"},
            {"201", "25000", "Confort"},
            {"202", "25000", "Confort"},
            {"301", "40000", "Suite"},
            {"302", "40000", "Suite"}
        };
        for (String[] c : chambres) {
            st.executeUpdate(String.format(
                "INSERT INTO chambre (numero, tarif, categorie) VALUES ('%s', %s, '%s')",
                c[0], c[1], c[2]));
        }
        String[][] clients = {
            {"Awa Diallo", "771234567"},
            {"Moussa Ndiaye", "781112233"},
            {"Fatou Sarr", "770998877"},
            {"Ibrahima Fall", "766655544"},
            {"Marie Ba", "769988776"},
            {"Cheikh Gueye", "765544332"}
        };
        for (String[] cl : clients) {
            st.executeUpdate(String.format(
                "INSERT INTO client (nom, telephone) VALUES ('%s', '%s')", cl[0], cl[1]));
        }
        // Réservations fictives cohérentes et non chevauchantes
        st.executeUpdate(
            "INSERT INTO reservation (chambre_id, client_id, arrivee, depart, tarif_nuit, statut) " +
            "VALUES (1, 1, '2026-12-10', '2026-12-13', 15000, 'confirmee')");
        st.executeUpdate(
            "INSERT INTO reservation (chambre_id, client_id, arrivee, depart, tarif_nuit, statut) " +
            "VALUES (3, 2, '2026-12-11', '2026-12-15', 25000, 'confirmee')");
        st.executeUpdate(
            "INSERT INTO reservation (chambre_id, client_id, arrivee, depart, tarif_nuit, statut) " +
            "VALUES (5, 3, '2026-12-20', '2026-12-22', 40000, 'confirmee')");
    }

    private static String nomBase(String url) {
        int q = url.indexOf('?');
        String propre = q >= 0 ? url.substring(0, q) : url;
        int slash = propre.lastIndexOf('/');
        return slash >= 0 ? propre.substring(slash + 1) : "";
    }

    private static String urlAdminParDefaut(String url) {
        int q = url.indexOf('?');
        String sansParams = q >= 0 ? url.substring(0, q) : url;
        int slash = sansParams.lastIndexOf('/');
        String base = slash >= 0 ? sansParams.substring(0, slash + 1) : sansParams + "/";
        String params = q >= 0 ? url.substring(q) : "";
        return base + params;
    }
}
