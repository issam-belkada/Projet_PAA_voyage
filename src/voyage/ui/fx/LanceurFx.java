package voyage.ui.fx;

import javafx.application.Application;

/**
 * Point d'entrée de l'interface graphique JavaFX.
 */
public class LanceurFx {

    /**
     * Lance l'interface graphique.
     *
     * @param args les arguments de la ligne de commande, transmis à JavaFX
     */
    public static void main(String[] args) {
        Application.launch(AppFx.class, args);
    }
}