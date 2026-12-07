package hotel.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import hotel.metier.RegleMetierException;
import hotel.model.Chambre;
import hotel.model.Client;
import hotel.model.Reservation;
import hotel.service.HotelService;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Serveur web embarqué (JDK) : expose l'API REST de l'application
 * et les fichiers statiques du frontend (dossier web/).
 */
public class ServeurWeb {

    private final HotelService service;
    private final Path webRoot;
    private final HttpServer server;

    public ServeurWeb(HotelService service, Path webRoot, int port) throws IOException {
        this.service = service;
        this.webRoot = webRoot;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext("/api/", new ApiHandler());
        this.server.createContext("/", new StaticHandler());
    }

    public void demarrer() {
        server.start();
        System.out.println("Serveur web sur http://localhost:" + server.getAddress().getPort());
    }

    // ------------------------------------------------------------------ API

    private class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            String chemin = ex.getRequestURI().getPath();
            String methode = ex.getRequestMethod();
            try {
                if ("/api/chambres".equals(chemin)) {
                    if ("GET".equals(methode)) json(ex, chambresJson());
                    else if ("POST".equals(methode)) ajouterChambre(ex);
                    else erreur(ex, 405, "Méthode non supportée");
                } else if ("/api/chambres/modifier".equals(chemin)) {
                    postSeulement(ex, ServeurWeb.this::modifierChambre);
                } else if ("/api/chambres/supprimer".equals(chemin)) {
                    postSeulement(ex, ServeurWeb.this::supprimerChambre);
                } else if ("/api/clients".equals(chemin)) {
                    if ("GET".equals(methode)) json(ex, clientsJson());
                    else if ("POST".equals(methode)) ajouterClient(ex);
                    else erreur(ex, 405, "Méthode non supportée");
                } else if ("/api/clients/modifier".equals(chemin)) {
                    postSeulement(ex, ServeurWeb.this::modifierClient);
                } else if ("/api/clients/supprimer".equals(chemin)) {
                    postSeulement(ex, ServeurWeb.this::supprimerClient);
                } else if ("/api/reservations".equals(chemin)) {
                    if ("GET".equals(methode)) json(ex, reservationsJson());
                    else if ("POST".equals(methode)) ajouterReservation(ex);
                    else erreur(ex, 405, "Méthode non supportée");
                } else if ("/api/reservations/annuler".equals(chemin)) {
                    postSeulement(ex, ServeurWeb.this::annulerReservation);
                } else if ("/api/reservations/supprimer".equals(chemin)) {
                    postSeulement(ex, ServeurWeb.this::supprimerReservation);
                } else if ("/api/synthese".equals(chemin)) {
                    if ("GET".equals(methode)) synthese(ex);
                    else erreur(ex, 405, "Méthode non supportée");
                } else {
                    erreur(ex, 404, "Endpoint inconnu : " + chemin);
                }
            } catch (RegleMetierException e) {
                erreur(ex, 422, e.getMessage());
            } catch (SQLException e) {
                erreur(ex, 500, "Erreur base : " + e.getMessage());
            } catch (Exception e) {
                erreur(ex, 500, "Erreur : " + e.getMessage());
            }
        }

        private void postSeulement(HttpExchange ex, ThrowingHandler h)
                throws IOException, RegleMetierException, SQLException {
            if (!"POST".equals(ex.getRequestMethod())) {
                erreur(ex, 405, "Méthode non supportée");
                return;
            }
            h.handle(ex);
        }
    }

    private interface ThrowingHandler {
        void handle(HttpExchange ex) throws IOException, RegleMetierException, SQLException;
    }

    // ------------------------------------------------------- Handlers métier

    private void ajouterChambre(HttpExchange ex) throws IOException, SQLException {
        Map<String, String> p = params(ex);
        Chambre c = new Chambre();
        c.setNumero(p.getOrDefault("numero", "").trim());
        c.setCategorie(p.getOrDefault("categorie", "").trim());
        c.setTarif(parseDouble(p.get("tarif"), "tarif"));
        if (c.getNumero().isEmpty() || c.getCategorie().isEmpty() || c.getTarif() <= 0) {
            erreur(ex, 422, "Champs invalides : numero, tarif (>0) et categorie requis.");
            return;
        }
        int id = service.chambres().ajouter(c);
        json(ex, "{\"id\":" + id + ",\"message\":\"Chambre ajoutée\"}");
    }

    private void modifierChambre(HttpExchange ex) throws IOException, SQLException {
        Map<String, String> p = params(ex);
        int id = parseInt(p.get("id"), "id");
        Chambre c = new Chambre(id, p.getOrDefault("numero", "").trim(),
            parseDouble(p.get("tarif"), "tarif"),
            p.getOrDefault("categorie", "").trim());
        service.chambres().modifier(c);
        json(ex, "{\"message\":\"Chambre modifiée\"}");
    }

    private void supprimerChambre(HttpExchange ex) throws IOException, SQLException, RegleMetierException {
        Map<String, String> p = params(ex);
        service.chambres().supprimer(parseInt(p.get("id"), "id"));
        json(ex, "{\"message\":\"Chambre supprimée\"}");
    }

    private void ajouterClient(HttpExchange ex) throws IOException, SQLException {
        Map<String, String> p = params(ex);
        Client c = new Client(0, p.getOrDefault("nom", "").trim(),
            p.getOrDefault("telephone", "").trim());
        if (c.getNom().isEmpty() || c.getTelephone().isEmpty()) {
            erreur(ex, 422, "Nom et téléphone requis.");
            return;
        }
        int id = service.clients().ajouter(c);
        json(ex, "{\"id\":" + id + ",\"message\":\"Client ajouté\"}");
    }

    private void modifierClient(HttpExchange ex) throws IOException, SQLException {
        Map<String, String> p = params(ex);
        Client c = new Client(parseInt(p.get("id"), "id"),
            p.getOrDefault("nom", "").trim(), p.getOrDefault("telephone", "").trim());
        service.clients().modifier(c);
        json(ex, "{\"message\":\"Client modifié\"}");
    }

    private void supprimerClient(HttpExchange ex) throws IOException, SQLException, RegleMetierException {
        Map<String, String> p = params(ex);
        service.clients().supprimer(parseInt(p.get("id"), "id"));
        json(ex, "{\"message\":\"Client supprimé\"}");
    }

    private void ajouterReservation(HttpExchange ex) throws IOException, SQLException, RegleMetierException {
        Map<String, String> p = params(ex);
        LocalDate arrivee = LocalDate.parse(p.getOrDefault("arrivee", ""));
        LocalDate depart = LocalDate.parse(p.getOrDefault("depart", ""));
        Reservation r = service.reserver(
            parseInt(p.get("chambre_id"), "chambre_id"),
            parseInt(p.get("client_id"), "client_id"), arrivee, depart);
        json(ex, "{\"id\":" + r.getId() + ",\"montant\":" + r.getMontant()
            + ",\"message\":\"Réservation confirmée\"}");
    }

    private void annulerReservation(HttpExchange ex) throws IOException, SQLException, RegleMetierException {
        Map<String, String> p = params(ex);
        service.annulerReservation(parseInt(p.get("id"), "id"));
        json(ex, "{\"message\":\"Réservation annulée\"}");
    }

    private void supprimerReservation(HttpExchange ex) throws IOException, SQLException, RegleMetierException {
        Map<String, String> p = params(ex);
        service.reservations().supprimer(parseInt(p.get("id"), "id"));
        json(ex, "{\"message\":\"Réservation supprimée\"}");
    }

    private void synthese(HttpExchange ex) throws IOException, SQLException {
        String q = ex.getRequestURI().getQuery();
        Map<String, String> paramsQuery = parseQuery(q);
        LocalDate date = paramsQuery.containsKey("date")
            ? LocalDate.parse(paramsQuery.get("date")) : LocalDate.now();
        int total = service.reservations().compterChambres();
        double taux = service.tauxOccupation(date);
        int nb = service.compterReservationsActivesAdate(date);
        List<Reservation> actives = service.reservations().listerActivesAdate(date);
        StringBuilder sb = new StringBuilder();
        sb.append("{\"date\":\"").append(date).append("\",")
          .append("\"totalChambres\":").append(total).append(",")
          .append("\"taux\":").append(taux).append(",")
          .append("\"nbReservations\":").append(nb).append(",")
          .append("\"reservations\":[");
        for (int i = 0; i < actives.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(reservationJson(actives.get(i)));
        }
        sb.append("]}");
        json(ex, sb.toString());
    }

    // ------------------------------------------------------------- JSON out

    private String chambresJson() throws SQLException {
        StringBuilder sb = new StringBuilder("[");
        List<Chambre> liste = service.chambres().lister();
        for (int i = 0; i < liste.size(); i++) {
            if (i > 0) sb.append(',');
            Chambre c = liste.get(i);
            sb.append("{\"id\":").append(c.getId())
              .append(",\"numero\":\"").append(esc(c.getNumero())).append("\"")
              .append(",\"tarif\":").append(c.getTarif())
              .append(",\"categorie\":\"").append(esc(c.getCategorie())).append("\"")
              .append(",\"label\":\"").append(esc(c.toString())).append("\"}");
        }
        return sb.append(']').toString();
    }

    private String clientsJson() throws SQLException {
        StringBuilder sb = new StringBuilder("[");
        List<Client> liste = service.clients().lister();
        for (int i = 0; i < liste.size(); i++) {
            if (i > 0) sb.append(',');
            Client c = liste.get(i);
            sb.append("{\"id\":").append(c.getId())
              .append(",\"nom\":\"").append(esc(c.getNom())).append("\"")
              .append(",\"telephone\":\"").append(esc(c.getTelephone())).append("\"")
              .append(",\"label\":\"").append(esc(c.toString())).append("\"}");
        }
        return sb.append(']').toString();
    }

    private String reservationsJson() throws SQLException {
        StringBuilder sb = new StringBuilder("[");
        List<Reservation> liste = service.reservations().lister();
        for (int i = 0; i < liste.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(reservationJson(liste.get(i)));
        }
        return sb.append(']').toString();
    }

    private String reservationJson(Reservation r) {
        return "{\"id\":" + r.getId()
            + ",\"chambre_id\":" + r.getChambreId()
            + ",\"client_id\":" + r.getClientId()
            + ",\"chambre\":\"" + esc(r.getChambreNumero()) + "\""
            + ",\"client\":\"" + esc(r.getClientNom()) + "\""
            + ",\"arrivee\":\"" + r.getArrivee() + "\""
            + ",\"depart\":\"" + r.getDepart() + "\""
            + ",\"nuits\":" + r.getNombreNuits()
            + ",\"tarif_nuit\":" + r.getTarifNuit()
            + ",\"montant\":" + r.getMontant()
            + ",\"statut\":\"" + esc(r.getStatut()) + "\"}";
    }

    // -------------------------------------------------------- Utilitaires

    private void json(HttpExchange ex, String contenu) throws IOException {
        byte[] data = contenu.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(200, data.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(data); }
    }

    private void erreur(HttpExchange ex, int code, String message) throws IOException {
        jsonCode(ex, code, "{\"erreur\":\"" + esc(message) + "\"}");
    }

    private void jsonCode(HttpExchange ex, int code, String contenu) throws IOException {
        byte[] data = contenu.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(data); }
    }

    private Map<String, String> params(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parseQuery(body);
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        for (String paire : query.split("&")) {
            int eq = paire.indexOf('=');
            try {
                if (eq >= 0) {
                    map.put(URLDecoder.decode(paire.substring(0, eq), StandardCharsets.UTF_8),
                            URLDecoder.decode(paire.substring(eq + 1), StandardCharsets.UTF_8));
                } else {
                    map.put(URLDecoder.decode(paire, StandardCharsets.UTF_8), "");
                }
            } catch (Exception ignored) {}
        }
        return map;
    }

    private int parseInt(String s, String champ) {
        try {
            return Integer.parseInt(s == null ? "" : s.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valeur non numérique pour " + champ);
        }
    }

    private double parseDouble(String s, String champ) {
        try {
            return Double.parseDouble(s == null ? "" : s.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valeur non numérique pour " + champ);
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\r");
    }

    // ------------------------------------------------------------- Statique

    private class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            String path = ex.getRequestURI().getPath();
            if ("/".equals(path)) path = "/index.html";
            Path fichier = webRoot.resolve(path.substring(1)).normalize();
            if (!fichier.startsWith(webRoot) || !Files.isRegularFile(fichier)) {
                reponse(ex, 404, "text/plain; charset=utf-8", "Introuvable");
                return;
            }
            String nom = fichier.getFileName().toString();
            String type;
            if ("index.html".equals(nom)) type = "text/html; charset=utf-8";
            else if ("app.js".equals(nom)) type = "text/javascript; charset=utf-8";
            else if ("style.css".equals(nom)) type = "text/css; charset=utf-8";
            else type = "application/octet-stream";
            reponse(ex, 200, type, Files.readString(fichier, StandardCharsets.UTF_8));
        }
    }

    private void reponse(HttpExchange ex, int code, String type, String contenu) throws IOException {
        byte[] data = contenu.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(data); }
    }

    /** Point d'entrée du serveur web. */
    public static void main(String[] args) {
        try {
            hotel.db.ConnectionBD bd =
                hotel.db.ConnectionBD.depuisFichier("config.properties");
            bd.initialiser();
            java.sql.Connection con = bd.getConnection();
            ServeurWeb serveur = new ServeurWeb(
                new HotelService(con), Paths.get("web"), 8080);
            serveur.demarrer();
        } catch (Exception e) {
            System.err.println("Erreur : " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
