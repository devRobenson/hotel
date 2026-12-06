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
- MySQL Server 8.0 sur `localhost:3306`

## Installation

1. `copy config.properties.example config.properties` puis renseigner `jdbc.password`.
2. `build.bat` — compile dans `classes/`.
3. `run.bat` — lance l'interface graphique.
4. `test.bat` — lance les tests console.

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
