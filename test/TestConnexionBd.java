import copies.dao.ConnexionBd;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.Properties;
import java.util.logging.Logger;

/** Vérifie le chargement XML avec un pilote local, sans connexion réseau. */
public class TestConnexionBd {
    private static final String UTILISATEUR = "opérateur-test";
    private static final String MOT_DE_PASSE = "test&mot<de>passe";

    public static void main(String[] args) throws Exception {
        String ancienChemin = System.getProperty("skaneo.database.config");
        String ancienTomcat = System.getProperty("catalina.base");
        Path dossier = Files.createTempDirectory("skaneo-config-test-");
        try {
            Path conf = Files.createDirectories(dossier.resolve("tomcat/conf"));
            Path prive = Files.createDirectories(conf.resolve("SKANEO-copies"));
            Files.writeString(prive.resolve("database.xml"), "<database><ip>ancien-format</ip></database>");
            String urlCommune = "jdbc:skaneo-test:commun?premier=1&second=2";
            Files.writeString(conf.resolve("database.xml"), configuration(urlCommune));
            System.setProperty("catalina.base", conf.getParent().toString());

            Path explicite = dossier.resolve("explicite.xml");
            Files.writeString(explicite, configuration("jdbc:skaneo-test:explicite"));
            System.setProperty("skaneo.database.config", explicite.toString());
            verifierConnexion("jdbc:skaneo-test:explicite");
            System.out.println("OK chemin explicite prioritaire sur les fichiers Tomcat");

            System.clearProperty("skaneo.database.config");
            verifierConnexion(urlCommune);
            System.out.println("OK XML commun, paramètres URL et identifiants conservés");
            System.out.println("OK ancien dossier privé ignoré");

            System.setProperty("skaneo.database.config", dossier.resolve("absent.xml").toString());
            verifierRefus("configuration explicite absente, sans repli");

            Path invalide = dossier.resolve("invalide.xml");
            System.setProperty("skaneo.database.config", invalide.toString());
            Files.writeString(invalide, configuration(urlCommune)
                    .replace("<url>" + xml(urlCommune) + "</url>", ""));
            verifierRefus("balise URL manquante");

            Files.writeString(invalide, configuration(urlCommune)
                    .replace("</database>", "<url>jdbc:skaneo-test:doublon</url></database>"));
            verifierRefus("balise URL répétée");

            Files.writeString(invalide, configuration(urlCommune)
                    .replace(PiloteFactice.class.getName(), "pilote.inexistant.Driver"));
            verifierRefus("pilote configuré introuvable");

            Path entite = dossier.resolve("entite.txt");
            Files.writeString(entite, "ne-pas-charger");
            Files.writeString(invalide, "<!DOCTYPE database [<!ENTITY externe SYSTEM \""
                    + entite.toUri() + "\">]>" + configuration(urlCommune)
                    .replace(xml(MOT_DE_PASSE), "&externe;"));
            verifierRefus("DTD et entité externe refusées");
        } finally {
            restaurer("skaneo.database.config", ancienChemin);
            restaurer("catalina.base", ancienTomcat);
            try (var chemins = Files.walk(dossier)) {
                for (Path chemin : chemins.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(chemin);
                }
            }
        }
    }

    private static String configuration(String url) {
        return "<database><driver>" + PiloteFactice.class.getName() + "</driver>"
                + "<url>" + xml(url) + "</url>"
                + "<username>" + UTILISATEUR + "</username>"
                + "<password>" + xml(MOT_DE_PASSE) + "</password></database>";
    }

    private static String xml(String texte) {
        return texte.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void verifierConnexion(String url) throws SQLException {
        try (Connection connexion = ConnexionBd.getConnection()) {
            verifier(connexion != null, "Connexion absente");
            verifier(url.equals(PiloteFactice.derniereUrl), "Mauvaise URL JDBC");
            verifier(UTILISATEUR.equals(PiloteFactice.identifiants.getProperty("user")), "Utilisateur modifié");
            verifier(MOT_DE_PASSE.equals(PiloteFactice.identifiants.getProperty("password")), "Mot de passe modifié");
        }
    }

    private static void verifierRefus(String nom) throws SQLException {
        int appelsAvant = PiloteFactice.appels;
        try (Connection connexion = ConnexionBd.getConnection()) {
            throw new AssertionError("Configuration acceptée : " + nom);
        } catch (SQLException attendu) {
            verifier(PiloteFactice.appels == appelsAvant, "Connexion tentée malgré une configuration invalide");
            System.out.println("OK " + nom);
        }
    }

    private static void verifier(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void restaurer(String nom, String valeur) {
        if (valeur == null) System.clearProperty(nom);
        else System.setProperty(nom, valeur);
    }

    public static final class PiloteFactice implements Driver {
        private static String derniereUrl;
        private static Properties identifiants;
        private static int appels;

        static {
            try {
                DriverManager.registerDriver(new PiloteFactice());
            } catch (SQLException e) {
                throw new ExceptionInInitializerError(e);
            }
        }

        @Override
        public Connection connect(String url, Properties infos) {
            if (!acceptsURL(url)) return null;
            derniereUrl = url;
            identifiants = new Properties();
            identifiants.putAll(infos);
            appels++;
            return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[] { Connection.class }, (proxy, methode, arguments) -> {
                        if (methode.getName().equals("close")) return null;
                        throw new UnsupportedOperationException(methode.getName());
                    });
        }

        @Override public boolean acceptsURL(String url) { return url != null && url.startsWith("jdbc:skaneo-test:"); }
        @Override public DriverPropertyInfo[] getPropertyInfo(String url, Properties infos) { return new DriverPropertyInfo[0]; }
        @Override public int getMajorVersion() { return 1; }
        @Override public int getMinorVersion() { return 0; }
        @Override public boolean jdbcCompliant() { return false; }
        @Override public Logger getParentLogger() { return Logger.getLogger("skaneo-test"); }
    }
}
