package copies.web;

import copies.model.ResultatAnalyse;
import copies.model.ResultatAnalyse.Confiance;

import java.awt.image.BufferedImage;

public class AnalyseurFactice {
    public ResultatAnalyse analyser(BufferedImage image) {
        if (image == null) {
            throw new IllegalArgumentException("Une image est nécessaire.");
        }
        return new ResultatAnalyse("DEMO-COPIE", 14, Confiance.FAIBLE,
                "Simulation — note de test. L’analyseur de vision n’est pas encore raccordé.");
    }
}
