package hotel.model;

public class Chambre {
    private int id;
    private String numero;
    private double tarif;
    private String categorie;

    public Chambre() {}

    public Chambre(int id, String numero, double tarif, String categorie) {
        this.id = id;
        this.numero = numero;
        this.tarif = tarif;
        this.categorie = categorie;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public double getTarif() { return tarif; }
    public void setTarif(double tarif) { this.tarif = tarif; }
    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }

    @Override
    public String toString() {
        return numero + " - " + categorie + " (" + tarif + " FCFA/nuit)";
    }
}
