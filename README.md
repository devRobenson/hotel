# Gestion d'hôtel — Application Java Swing + MySQL

Application de bureau de gestion d'hôtel (TP) : chambres, clients,
réservations, annulations, indicateurs (montant séjour, taux d'occupation),
export CSV.

## Structure

```
src/hotel/
  Main.java                  point d'entrée
  TestHotel.java             tests console des règles métier
  db/ConnectionBD.java       connexion MySQL + création schéma/données
  db/ExporterCSV.java        export CSV (socle commun)
  metier/RegleMetierException.java
  model/    Chambre, Client, Reservation
  dao/      ChambreDAO, ClientDAO, ReservationDAO
  service/  HotelService (règles de gestion, transactions, indicateurs)
  ui/       FenetrePrincipale + PanneauChambres/Clients/Reservations/Synthese
lib/        mysql-connector-j-8.4.0.jar
config.properties.example
build.bat / run.bat / test.bat
```

## Prérequis

- JDK 11+
- MySQL Server 8.0 (le projet utilise une instance dédiée sur le port **3307**,
  lancée par `start-db.bat`, données dans `../mysql-data` ;
  pour utiliser le service MySQL80 sur 3306, adaptez `config.properties`)

## Installation

1. `start-db.bat` — démarre MySQL sur le port 3307 (premier lancement :
   initialise `../mysql-data`, root sans mot de passe).
2. `copy config.properties.example config.properties` (adapter si besoin).
3. `build.bat` — compile dans `classes/`.
4. `run.bat` — lance l'interface graphique.
5. `test.bat` — lance les tests console.

La base `hotel_gestion` et les tables (`chambre`, `client`, `reservation`)
sont créées automatiquement au premier lancement, avec des données fictives.

## Règles de gestion implémentées

- Départ strictement après arrivée.
- Pas de chevauchement de réservations actives (`statut = 'confirmee'`),
  vérifié dans une transaction.
- `tarif_nuit` figé à la réservation (tarif historique conservé).
- Suppression d'une chambre bloquée si réservations actives ;
  suppression d'une réservation possible seulement après annulation.
- Indicateurs : montant = nuits × tarif ; taux d'occupation à une date.
