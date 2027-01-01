package copies.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class JetonFormulaire {
    private static final String ATTRIBUT = "copies.csrf";
    private static final SecureRandom ALEA = new SecureRandom();

    private JetonFormulaire() { }

    public static String obtenir(HttpSession session) {
        synchronized (session) {
            String jeton = (String) session.getAttribute(ATTRIBUT);
            if (jeton == null) {
                byte[] octets = new byte[32];
                ALEA.nextBytes(octets);
                jeton = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
                session.setAttribute(ATTRIBUT, jeton);
            }
            return jeton;
        }
    }

    static boolean verifier(HttpServletRequest requete) {
        HttpSession session = requete.getSession(false);
        String[] recus = requete.getParameterValues("csrf");
        if (session == null || recus == null || recus.length != 1 || recus[0] == null) return false;
        Object attendu = session.getAttribute(ATTRIBUT);
        return attendu instanceof String jeton && MessageDigest.isEqual(
                jeton.getBytes(StandardCharsets.UTF_8), recus[0].getBytes(StandardCharsets.UTF_8));
    }
}
