@echo off
cd /d %~dp0
if not exist classes mkdir classes
echo Compilation...
javac -encoding UTF-8 -cp "lib\mysql-connector-j-8.4.0.jar" -d classes ^
  src\hotel\Main.java ^
  src\hotel\TestHotel.java ^
  src\hotel\db\ConnectionBD.java ^
  src\hotel\db\ExporterCSV.java ^
  src\hotel\metier\RegleMetierException.java ^
  src\hotel\model\Chambre.java ^
  src\hotel\model\Client.java ^
  src\hotel\model\Reservation.java ^
  src\hotel\dao\ChambreDAO.java ^
  src\hotel\dao\ClientDAO.java ^
  src\hotel\dao\ReservationDAO.java ^
  src\hotel\service\HotelService.java ^
  src\hotel\ui\FenetrePrincipale.java ^
  src\hotel\ui\PanneauChambres.java ^
  src\hotel\ui\PanneauClients.java ^
  src\hotel\ui\PanneauReservations.java ^
  src\hotel\ui\PanneauSynthese.java ^
  src\hotel\web\ServeurWeb.java
if %errorlevel%==0 (echo OK - lancez run.bat ou test.bat) else (echo ERREUR de compilation)
