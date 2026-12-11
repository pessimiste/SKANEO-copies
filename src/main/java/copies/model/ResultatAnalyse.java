package copies.model;

public record ResultatAnalyse(String jeton, Integer note, Confiance confiance, String message) {
    public enum Confiance { BONNE, FAIBLE, ECHEC }
}
