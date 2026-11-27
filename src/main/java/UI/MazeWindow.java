package UI;

import domain.Assignment;
import domain.AssignmentSet;
import domain.CoordinateXY;
import domain.Direction;
import domain.Guard;
import domain.Maze;
import domain.Player;
import domain.PowerUp;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the maze in a window (JFrame) instead of the terminal, colors are in the README
 */
public class MazeWindow extends JPanel {
    private static final int CELL = 40; // size of each cell in pixels
    private static final int MARGIN = 10;

    private final Maze maze;
    private final Map<CoordinateXY, Color> things; // what is on each cell, copied when the window opens

    private MazeWindow(Maze maze, Map<CoordinateXY, Color> things) {
        this.maze = maze;
        this.things = things;
        setPreferredSize(new Dimension(maze.getWidth() * CELL + 2 * MARGIN, maze.getHeight() * CELL + 2 * MARGIN));
        setBackground(Color.GRAY);
    }

    // opens a window with the maze, player can be null (maze not being played or no player yet)
    public static void show(Maze maze, Player player, List<Guard> guards, List<PowerUp> items, List<AssignmentSet> sets) {
        // copy the positions now, the game can keep changing while the window is open
        Map<CoordinateXY, Color> things = new HashMap<>();
        for (PowerUp item : items) {
            things.put(item.getPosition(), Color.YELLOW);
        }
        for (AssignmentSet set : sets) {
            for (Assignment assignment : set.getAssignments()) {
                if (assignment.isOnMap()) {
                    things.put(assignment.getPosition(), Color.GREEN);
                }
            }
        }
        for (Guard guard : guards) {
            things.put(guard.getPosition(), Color.RED);
        }
        if (player != null) {
            things.put(player.getPosition(), Color.BLUE);
        }

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Maze " + maze.getName());
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // closing it doesn't close the game
            frame.add(new MazeWindow(maze, things));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        for (int y = 0; y < maze.getHeight(); y++) {
            for (int x = 0; x < maze.getWidth(); x++) {
                CoordinateXY position = new CoordinateXY(x, y);
                int left = MARGIN + x * CELL;
                int top = MARGIN + y * CELL;

                // floor, the exit is painted different
                g2.setColor(maze.isExit(position) ? new Color(255, 200, 200) : Color.WHITE);
                g2.fillRect(left, top, CELL, CELL);

                // circle if there is something on the cell
                Color color = things.get(position);
                if (color != null) {
                    g2.setColor(color);
                    g2.fillOval(left + CELL / 4, top + CELL / 4, CELL / 2, CELL / 2);
                }

                // walls
                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(3));
                if (maze.getCell(position).hasWall(Direction.UP)) {
                    g2.drawLine(left, top, left + CELL, top);
                }
                if (maze.getCell(position).hasWall(Direction.DOWN)) {
                    g2.drawLine(left, top + CELL, left + CELL, top + CELL);
                }
                if (maze.getCell(position).hasWall(Direction.LEFT)) {
                    g2.drawLine(left, top, left, top + CELL);
                }
                if (maze.getCell(position).hasWall(Direction.RIGHT)) {
                    g2.drawLine(left + CELL, top, left + CELL, top + CELL);
                }
            }
        }
    }
}
