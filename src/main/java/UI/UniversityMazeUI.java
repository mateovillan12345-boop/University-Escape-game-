package UI;

import domain.Assignment;
import domain.AssignmentSet;
import domain.Difficulty;
import domain.Direction;
import domain.Guard;
import domain.Maze;
import domain.Player;
import domain.PowerType;
import domain.PowerUp;
import domain.UseMode;
import exceptions.GameException;
import exceptions.GameException.MovementBlockedException;
import exceptions.GameException.PowerUpUnavailableException;
import logicGame.GameInterface;

import java.awt.GraphicsEnvironment;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.function.Supplier;

/**
 * Console UI, reads the input and prints things it only calls GameInterface
 */
public class UniversityMazeUI {
    private static final String CANCEL_WORD = "cancel";

    private final GameInterface controller;
    private final Scanner scanner;

    // The user typed "cancel" in the middle of a flow
    private static final class CancelledException extends RuntimeException {
    }

    // The input was closed (e.g. Ctrl+D), nothing else can be read
    private static final class InputEndedException extends RuntimeException {
    }

    // A validation step of the logic layer that may reject the value
    @FunctionalInterface
    private interface Check<T> {
        void validate(T value) throws GameException;
    }

    // Small groups of values that are asked and validated together
    private record NameAndSeed(String name, int seed) {
    }

    private record Size(int height, int width) {
    }

    private record Point(int x, int y) {
    }

    public UniversityMazeUI(GameInterface controller) {
        this.controller = controller;
        this.scanner = new Scanner(System.in);
    }

    /** Main loop: reads commands until the user types exit */
    public void start() {
        System.out.println("University Escape - type help for commands, exit to quit");
        boolean running = true;
        while (running) {
            try {
                String command = readLine("\n> ").toLowerCase();
                if (command.equals("exit")) {
                    running = false;
                } else if (!command.isEmpty()) {
                    processCommand(command);
                }
            } catch (CancelledException e) {
                System.out.println("you are already in the menu");
            } catch (InputEndedException e) {
                running = false;
            }
        }
        System.out.println("bye");
    }

    private void processCommand(String command) {
        try {
            switch (command) {
                case "help" -> printHelp();
                case "status" -> printStatus();
                case "mazes" -> printMazes();
                case "addmaze" -> addMazeFlow();
                case "removemaze" -> removeMazeFlow();
                case "showmaze" -> showMazeFlow();
                case "addplayer" -> addPlayerFlow();
                case "removeplayer" -> removePlayerFlow();
                case "move" -> movePlayerFlow();
                case "w", "a", "s", "d" -> movePlayer(parseDirection(command));
                case "usepower" -> usePowerFlow();
                case "addguard" -> addGuardFlow();
                case "removeguard" -> removeGuardFlow();
                case "removeallguards" -> removeAllGuardsFlow();
                case "additem" -> addItemFlow();
                case "removeitem" -> removeItemFlow();
                case "removeallitems" -> removeAllItemsFlow();
                case "addset" -> addSetFlow();
                case "removeset" -> removeSetFlow();
                case "removeallinset" -> removeAllInSetFlow();
                case "addassignment" -> addAssignmentFlow();
                case "removeassignment" -> removeAssignmentFlow();
                default -> System.out.println("unknown command, type help to see them");
            }
        } catch (GameException e) {
            showError(e);
        } catch (CancelledException e) {
            System.out.println("cancelled");
        } catch (InputEndedException e) {
            throw e;
        } catch (RuntimeException e) {
            // Safety net: should never happen because the logic validates first, but the game must not crash
            System.out.println("something went wrong (" + e.getMessage() + "), try again");
        }
    }

    // Maze flows

    private void addMazeFlow() throws GameException {
        NameAndSeed id = askUntilValid(
                () -> new NameAndSeed(readLine("maze name: "), readInt("seed: ")),
                value -> controller.checkNewMazeName(value.name(), value.seed()));
        Size size = askUntilValid(
                () -> new Size(readInt("height (max 10): "), readInt("width (max 10): ")),
                value -> controller.checkMazeSize(value.height(), value.width()));
        boolean random = readYesNo("random maze? (y/n, n = empty): ");

        Maze preview = controller.previewMaze(id.name(), id.seed(), size.height(), size.width(), random);
        // preview in the window (flow diagram: preview maze -> confirm)
        if (!GraphicsEnvironment.isHeadless()) {
            MazeWindow.show(preview, null, List.of(), List.of(), List.of());
        }
        if (readYesNo("add this maze? (y/n): ")) {
            controller.addMaze(preview);
            System.out.println("maze added");
            if (controller.isCurrentMaze(preview.getName())) {
                System.out.println("(this is the current maze now)");
            }
        } else {
            System.out.println("maze not added");
        }
    }

    private void removeMazeFlow() throws GameException {
        Maze maze = askUntilValid(() -> readLine("maze to remove: "), controller::findMaze, controller::findMaze);
        boolean current = controller.isCurrentMaze(maze.getName());
        String warning = current ? " (current maze, everything in it gets deleted)" : "";
        if (readYesNo("remove " + maze.getName() + "?" + warning + " (y/n): ")) {
            controller.removeMaze(maze.getName());
            System.out.println("maze removed");
        } else {
            System.out.println("nothing removed");
        }
    }

    private void showMazeFlow() throws GameException {
        Maze maze = askUntilValid(() -> readLine("maze name: "), controller::findMaze, controller::findMaze);
        boolean current = controller.isCurrentMaze(maze.getName());

        // without a screen (e.g. a server) the window can't open, so we only show the data
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("can't open a window here, maze data:");
            if (current) {
                printMazeData();
            } else {
                System.out.println(maze);
            }
        } else if (current) {
            Player player = controller.hasPlayer() ? controller.getPlayer() : null;
            MazeWindow.show(maze, player, controller.getGuards(), controller.getItems(), controller.getSets());
            System.out.println("maze opened in a new window");
        } else {
            // not the maze being played, so only the walls
            MazeWindow.show(maze, null, List.of(), List.of(), List.of());
            System.out.println("maze opened in a new window");
        }
    }

    // Player flows

    private void addPlayerFlow() throws GameException {
        controller.checkMazeExists();
        if (controller.hasPlayer()) {
            System.out.println("there is already a player, remove it first");
            return;
        }
        String name = askUntilValid(() -> readLine("player name: "), controller::checkPlayerName);
        printMazeData();
        Point start = askUntilValid(() -> readPoint("start"), value -> controller.checkPlayerPosition(value.x(), value.y()));

        System.out.println("player " + name + " at (" + start.x() + ", " + start.y() + ")");
        if (readYesNo("create? (y/n): ")) {
            controller.addPlayer(name, start.x(), start.y());
            System.out.println("player added, use w a s d to move");
        } else {
            System.out.println("ok, not created");
        }
    }

    private void removePlayerFlow() throws GameException {
        Player player = controller.getPlayer();
        if (readYesNo("remove " + player.getName() + "? (y/n): ")) {
            controller.removePlayer();
            System.out.println("player removed");
        } else {
            System.out.println("nothing removed");
        }
    }

    private void movePlayerFlow() throws GameException {
        controller.checkPlayerExists();
        boolean moved = false;
        while (!moved) {
            Direction direction = readOption("direction (up/down/left/right or w/a/s/d): ", directions());
            try {
                movePlayer(direction);
                moved = true;
            } catch (MovementBlockedException e) {
                showError(e);
            }
        }
    }

    // Moves and then compares the state before and after to tell the user what happened
    private void movePlayer(Direction direction) throws GameException {
        String mazeBefore = controller.getCurrentMaze().getName();
        int healthBefore = controller.getPlayer().getHealth();
        int collectedBefore = controller.countCollectedAssignments();

        controller.movePlayer(direction);

        Player player = controller.getPlayer();
        Maze maze = controller.getCurrentMaze();
        if (!maze.getName().equals(mazeBefore)) {
            System.out.println("you escaped!! next maze: " + maze.getName());
        } else {
            if (controller.countCollectedAssignments() > collectedBefore) {
                System.out.println("got an assignment");
            }
            if (player.getHealth() < healthBefore) {
                System.out.println("caught by a guard, -" + (healthBefore - player.getHealth()) + " health");
            }
            if (maze.isExit(player.getPosition())) {
                System.out.println("exit is closed, you need half of the assignments first");
            }
        }
        System.out.println("position " + player.getPosition() + " | health " + player.getHealth() + " | points " + player.getPoints() + " | moves " + controller.getMovesLeft()
                + " | assignments " + controller.countCollectedAssignments() + "/" + controller.countAllAssignments());
    }

    private void usePowerFlow() throws GameException {
        Player player = controller.getPlayer();
        if (player.getStoredPowers().isEmpty()) {
            System.out.println("backpack is empty");
            return;
        }
        System.out.println(storedPowersText(player));
        PowerUp used = null;
        while (used == null) {
            PowerType type = readOption("which power? (speed/heal/invisibility): ", powerTypes());
            try {
                used = controller.useStoredPower(type);
            } catch (PowerUpUnavailableException e) {
                showError(e);
            }
        }
        System.out.println(used.getType() + " is active");
    }

    // Guard flows

    private void addGuardFlow() throws GameException {
        controller.checkPlayerExists();
        printMazeData();
        Point position = askUntilValid(() -> readPoint("guard"), value -> controller.checkGuardPosition(value.x(), value.y()));
        int damage = askUntilValid(() -> readInt("damage: "), controller::checkGuardDamage);
        int health = askUntilValid(() -> readInt("health: "), controller::checkGuardHealth);

        System.out.println("guard (" + position.x() + "," + position.y() + ") dmg " + damage + " hp " + health);
        if (readYesNo("create? (y/n): ")) {
            Guard guard = controller.addGuard(position.x(), position.y(), damage, health);
            System.out.println("guard added, id " + guard.getId());
        } else {
            System.out.println("ok, not created");
        }
    }

    private void removeGuardFlow() throws GameException {
        controller.checkMazeExists();
        if (controller.getGuards().isEmpty()) {
            System.out.println("no guards");
            return;
        }
        controller.getGuards().forEach(guard -> System.out.println("  " + guard));
        Guard guard = askUntilValid(() -> readInt("guard id: "), controller::findGuard, controller::findGuard);
        if (readYesNo("remove guard " + guard.getId() + "? (y/n): ")) {
            controller.removeGuard(guard.getId());
            System.out.println("removed");
        } else {
            System.out.println("nothing removed");
        }
    }

    private void removeAllGuardsFlow() throws GameException {
        controller.checkMazeExists();
        if (readYesNo("remove all guards? (y/n): ")) {
            controller.removeAllGuards();
            System.out.println("guards removed");
        } else {
            System.out.println("nothing removed");
        }
    }

    // Item flows

    private void addItemFlow() throws GameException {
        controller.checkPlayerExists();
        printMazeData();
        Point position = askUntilValid(() -> readPoint("item"), value -> controller.checkItemPosition(value.x(), value.y()));
        PowerType type = readOption("type (speed/heal/invisibility): ", powerTypes());
        UseMode mode = readOption("mode (instant/collectible): ", useModes());

        System.out.println(type + " " + mode + " at (" + position.x() + "," + position.y() + ")");
        if (readYesNo("create? (y/n): ")) {
            PowerUp item = controller.addItem(position.x(), position.y(), type, mode);
            System.out.println("item added, id " + item.getId());
        } else {
            System.out.println("ok, not created");
        }
    }

    private void removeItemFlow() throws GameException {
        controller.checkMazeExists();
        if (controller.getItems().isEmpty()) {
            System.out.println("no items");
            return;
        }
        controller.getItems().forEach(item -> System.out.println("  " + item));
        PowerUp item = askUntilValid(() -> readInt("item id: "), controller::findItem, controller::findItem);
        if (readYesNo("remove item " + item.getId() + "? (y/n): ")) {
            controller.removeItem(item.getId());
            System.out.println("removed");
        } else {
            System.out.println("nothing removed");
        }
    }

    private void removeAllItemsFlow() throws GameException {
        controller.checkMazeExists();
        if (readYesNo("remove all items? (y/n): ")) {
            controller.removeAllItems();
            System.out.println("items removed");
        } else {
            System.out.println("nothing removed");
        }
    }

    // Set flows

    private void addSetFlow() throws GameException {
        controller.checkMazeExists();
        String name = askUntilValid(() -> readLine("set name: "), controller::checkSetName);
        controller.addSet(name);
        System.out.println("set created");
    }

    private void removeSetFlow() throws GameException {
        controller.checkMazeExists();
        AssignmentSet set = askUntilValid(() -> readLine("set name: "), controller::findSet, controller::findSet);
        if (readYesNo("remove set " + set.getName() + "? (y/n): ")) {
            controller.removeSet(set.getName());
            System.out.println("set removed");
        } else {
            System.out.println("nothing removed");
        }
    }

    private void removeAllInSetFlow() throws GameException {
        controller.checkMazeExists();
        AssignmentSet set = askUntilValid(() -> readLine("set name: "), controller::findSet, controller::findSet);
        if (readYesNo("remove all assignments of " + set.getName() + "? (y/n): ")) {
            controller.removeAllInSet(set.getName());
            System.out.println("done");
        } else {
            System.out.println("nothing removed");
        }
    }

    // Assignment flows

    private void addAssignmentFlow() throws GameException {
        controller.checkPlayerExists();
        AssignmentSet set = askUntilValid(() -> readLine("set name: "), controller::findSet, controller::findSet);
        String name = askUntilValid(() -> readLine("assignment name: "),
                value -> controller.checkAssignmentName(set.getName(), value));
        String description = askUntilValid(() -> readLine("description: "), controller::checkDescription);
        Difficulty difficulty = readOption("difficulty (easy/medium/hard): ", difficulties());

        System.out.println(name + " - " + difficulty + " - " + set.getName());
        if (readYesNo("create? (y/n): ")) {
            Assignment assignment = controller.addAssignment(set.getName(), name, description, difficulty);
            System.out.println("assignment added at " + assignment.getPosition());
        } else {
            System.out.println("ok, not created");
        }
    }

    private void removeAssignmentFlow() throws GameException {
        controller.checkMazeExists();
        AssignmentSet set = askUntilValid(() -> readLine("set name: "), controller::findSet, controller::findSet);
        Assignment assignment = askUntilValid(() -> readLine("assignment name: "),
                value -> controller.findAssignment(set.getName(), value),
                value -> controller.findAssignment(set.getName(), value));
        if (readYesNo("remove " + assignment.getName() + "? (y/n): ")) {
            controller.removeAssignment(set.getName(), assignment.getName());
            System.out.println("removed");
        } else {
            System.out.println("nothing removed");
        }
    }

    // Output

    // data of the current maze (name, size, exit and where everything is), to see its shape use showmaze
    private void printMazeData() throws GameException {
        Maze maze = controller.getCurrentMaze();
        System.out.println(maze.getName() + " | width " + maze.getWidth() + " (x 0-" + (maze.getWidth() - 1)
                + ") | height " + maze.getHeight() + " (y 0-" + (maze.getHeight() - 1) + ") | seed " + maze.getSeed()
                + " | exit " + maze.getExitPosition());
        if (controller.hasPlayer()) {
            System.out.println("player at " + controller.getPlayer().getPosition());
        }
        for (Guard guard : controller.getGuards()) {
            System.out.println("guard " + guard.getId() + " at " + guard.getPosition());
        }
        for (PowerUp item : controller.getItems()) {
            System.out.println("item " + item.getId() + " (" + item.getType() + ") at " + item.getPosition());
        }
        for (AssignmentSet set : controller.getSets()) {
            for (Assignment assignment : set.getAssignments()) {
                if (assignment.isOnMap()) {
                    System.out.println("assignment " + assignment.getName() + " at " + assignment.getPosition());
                }
            }
        }
    }

    private void printStatus() throws GameException {
        printMazeData();
        if (controller.hasPlayer()) {
            Player player = controller.getPlayer();
            System.out.println(player);
            System.out.println(storedPowersText(player));
            System.out.println("active: " + player.getActivePowers());
            System.out.println("moves left: " + controller.getMovesLeft());
        }
        System.out.println("assignments: " + controller.countCollectedAssignments() + "/" + controller.countAllAssignments());
        for (AssignmentSet set : controller.getSets()) {
            System.out.println("  " + set);
        }
    }

    private void printMazes() {
        if (controller.getMazes().isEmpty()) {
            System.out.println("no mazes yet");
        }
        for (Maze maze : controller.getMazes()) {
            String current = controller.isCurrentMaze(maze.getName()) ? "  (current)" : "";
            System.out.println("  " + maze + current);
        }
    }

    private String storedPowersText(Player player) {
        StringBuilder text = new StringBuilder("backpack:");
        for (PowerType type : PowerType.values()) {
            text.append(' ').append(type.name().toLowerCase()).append(" x").append(player.countStoredPowers(type));
        }
        return text.toString();
    }

    private void showError(GameException error) {
        System.out.println("error: " + error.getMessage());
    }

    private void printHelp() {
        System.out.println("""
                commands:
                addmaze, removemaze, showmaze, mazes
                addplayer, removeplayer, move (or w a s d), usepower, status
                addguard, removeguard, removeallguards
                additem, removeitem, removeallitems
                addset, removeset, removeallinset
                addassignment, removeassignment
                exit
                (cancel = back to menu)
                get half of the assignments and go to the exit (E)""");
    }

    // Input

    // Asks for a value until the logic layer accepts it
    private <T> T askUntilValid(Supplier<T> reader, Check<T> check) {
        T value = null;
        boolean valid = false;
        while (!valid) {
            value = reader.get();
            try {
                check.validate(value);
                valid = true;
            } catch (GameException e) {
                showError(e);
            }
        }
        return value;
    }

    // Same idea, but the logic returns what was found (e.g. the maze for a name)
    @FunctionalInterface
    private interface Finder<T, R> {
        R find(T value) throws GameException;
    }

    private <T, R> R askUntilValid(Supplier<T> reader, Check<T> check, Finder<T, R> finder) throws GameException {
        return finder.find(askUntilValid(reader, check));
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new InputEndedException();
        }
        String line = scanner.nextLine().trim();
        if (line.equalsIgnoreCase(CANCEL_WORD)) {
            throw new CancelledException();
        }
        return line;
    }

    private int readInt(String prompt) {
        Integer result = null;
        while (result == null) {
            String text = readLine(prompt);
            try {
                result = Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("that is not a number, try again");
            }
        }
        return result;
    }

    private Point readPoint(String what) {
        return new Point(readInt(what + " x: "), readInt(what + " y: "));
    }

    private boolean readYesNo(String prompt) {
        Map<String, Boolean> answers = new LinkedHashMap<>();
        answers.put("yes", true);
        answers.put("y", true);
        answers.put("no", false);
        answers.put("n", false);
        return readOption(prompt, answers);
    }

    // Reads one of the words in options (case does not matter) and returns its value
    private <T> T readOption(String prompt, Map<String, T> options) {
        T result = null;
        while (result == null) {
            String text = readLine(prompt).toLowerCase();
            result = options.get(text);
            if (result == null) {
                System.out.println("not valid, options: " + String.join(", ", options.keySet()));
            }
        }
        return result;
    }

    private Direction parseDirection(String text) {
        return directions().get(text);
    }

    private Map<String, Direction> directions() {
        Map<String, Direction> result = new LinkedHashMap<>();
        result.put("up", Direction.UP);
        result.put("down", Direction.DOWN);
        result.put("left", Direction.LEFT);
        result.put("right", Direction.RIGHT);
        result.put("w", Direction.UP);
        result.put("s", Direction.DOWN);
        result.put("a", Direction.LEFT);
        result.put("d", Direction.RIGHT);
        return result;
    }

    private Map<String, PowerType> powerTypes() {
        Map<String, PowerType> result = new LinkedHashMap<>();
        for (PowerType type : PowerType.values()) {
            result.put(type.name().toLowerCase(), type);
        }
        return result;
    }

    private Map<String, UseMode> useModes() {
        Map<String, UseMode> result = new LinkedHashMap<>();
        for (UseMode mode : UseMode.values()) {
            result.put(mode.name().toLowerCase(), mode);
        }
        return result;
    }

    private Map<String, Difficulty> difficulties() {
        Map<String, Difficulty> result = new LinkedHashMap<>();
        for (Difficulty difficulty : Difficulty.values()) {
            result.put(difficulty.name().toLowerCase(), difficulty);
        }
        return result;
    }
}
