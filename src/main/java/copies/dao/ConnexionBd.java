package copies.dao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

public final class ConnexionBd {
    private ConnexionBd() {
    }

    public static Connection getConnection() throws SQLException {
        Path fichier = fichierConfiguration();
        try {
            DocumentBuilderFactory fabrique = DocumentBuilderFactory.newDefaultInstance();
            fabrique.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            fabrique.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            fabrique.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Element base = fabrique.newDocumentBuilder().parse(fichier.toFile()).getDocumentElement();

            String pilote = valeur(base, "driver");
            String url = valeur(base, "url");
            String utilisateur = valeur(base, "username");
            String motDePasse = valeur(base, "password");

            Class.forName(pilote);
            return DriverManager.getConnection(url, utilisateur, motDePasse);
        } catch (IOException | SAXException | ParserConfigurationException e) {
            throw new SQLException("Impossible de lire la configuration JDBC dans " + fichier, e);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Pilote JDBC introuvable. Vérifiez la balise <driver> et WEB-INF/lib.", e);
        }
    }

    private static Path fichierConfiguration() {
        String chemin = System.getProperty("skaneo.database.config");
        if (chemin != null && !chemin.isBlank()) {
            return Path.of(chemin).toAbsolutePath();
        }
        String tomcat = System.getProperty("catalina.base");
        if (tomcat != null) {
            Path fichier = Path.of(tomcat, "conf", "database.xml");
            if (Files.isRegularFile(fichier)) {
                return fichier;
            }
        }
        return Path.of("database.xml").toAbsolutePath();
    }

    private static String valeur(Element base, String nom) throws SQLException {
        NodeList balises = base.getElementsByTagName(nom);
        if (balises.getLength() != 1) {
            throw new SQLException("Une seule balise <" + nom + "> est attendue dans database.xml.");
        }
        String texte = balises.item(0).getTextContent();
        if (texte.isBlank()) {
            throw new SQLException("La balise <" + nom + "> est vide dans database.xml.");
        }
        return nom.equals("password") ? texte : texte.strip();
    }
}
