package hotel.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Reservation {
    private int id;
    private int chambreId;
    private int clientId;
    private LocalDate arrivee;
    private LocalDate depart;
    private double tarifNuit;
    private String statut;
    // Libellés pour l'affichage
    private String chambreNumero;
    private String clientNom;

    public Reservation() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getChambreId() { return chambreId; }
    public void setChambreId(int chambreId) { this.chambreId = chambreId; }
    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }
    public LocalDate getArrivee() { return arrivee; }
    public void setArrivee(LocalDate arrivee) { this.arrivee = arrivee; }
    public LocalDate getDepart() { return depart; }
    public void setDepart(LocalDate depart) { this.depart = depart; }
    public double getTarifNuit() { return tarifNuit; }
    public void setTarifNuit(double tarifNuit) { this.tarifNuit = tarifNuit; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getChambreNumero() { return chambreNumero; }
    public void setChambreNumero(String chambreNumero) { this.chambreNumero = chambreNumero; }
    public String getClientNom() { return clientNom; }
    public void setClientNom(String clientNom) { this.clientNom = clientNom; }

    /** Nombre de nuits du séjour (départ - arrivée). */
    public long getNombreNuits() {
        if (arrivee == null || depart == null) return 0;
        return ChronoUnit.DAYS.between(arrivee, depart);
    }

    /** Montant total = nombre de nuits × tarif nuit historique. */
    public double getMontant() {
        return getNombreNuits() * tarifNuit;
    }

    /** Vrai si la réservation occupe la chambre à la date donnée. */
    public boolean occupeALaDate(LocalDate date) {
        return "confirmee".equals(statut)
            && !date.isBefore(arrivee)
            && date.isBefore(depart);
    }

    @Override
    public String toString() {
        return "Reservation{" + id + ", ch." + chambreNumero + ", " + clientNom
            + ", " + arrivee + "->" + depart + ", " + statut + "}";
    }
}
