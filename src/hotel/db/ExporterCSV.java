package hotel.db;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import javax.swing.JTable;
import javax.swing.table.TableModel;

/**
 * Socle commun : export CSV d'un JTable ou de lignes génériques.
 */
public class ExporterCSV {

    /** Exporte le contenu visible d'un JTable dans un fichier CSV. */
    public static void exporterTable(JTable table, String cheminFichier) throws IOException {
        TableModel model = table.getModel();
        try (PrintWriter pw = new PrintWriter(new FileWriter(cheminFichier))) {
            StringBuilder sb = new StringBuilder();
            for (int col = 0; col < model.getColumnCount(); col++) {
                if (col > 0) sb.append(';');
                sb.append(echapper(model.getColumnName(col)));
            }
            pw.println(sb);
            for (int row = 0; row < model.getRowCount(); row++) {
                sb.setLength(0);
                for (int col = 0; col < model.getColumnCount(); col++) {
                    if (col > 0) sb.append(';');
                    Object val = model.getValueAt(row, col);
                    sb.append(echapper(val == null ? "" : val.toString()));
                }
                pw.println(sb);
            }
        }
    }

    /** Exporte des lignes génériques (en-tête + données). */
    public static void exporterLignes(String[] entetes, java.util.List<String[]> lignes, String cheminFichier)
            throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(cheminFichier))) {
            pw.println(String.join(";", entetes));
            for (String[] ligne : lignes) {
                pw.println(String.join(";", ligne));
            }
        }
    }

    /** Formate une date pour le CSV (ISO). */
    public static String date(LocalDate d) {
        return d == null ? "" : d.toString();
    }

    private static String echapper(String s) {
        if (s.contains(";") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
