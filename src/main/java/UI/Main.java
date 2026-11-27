package UI;

import logicGame.GameController;
import logicGame.GameInterface;

public class Main {
    public static void main(String[] args) {
        //instantiating logic/interface
        GameInterface controller = new GameController();

        //instantiating ui
        UniversityMazeUI ui = new UniversityMazeUI(controller);
        ui.start();
    }
}