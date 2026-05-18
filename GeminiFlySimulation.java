import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.net.URI;
import java.net.http.*;
import java.util.Random;
import java.util.regex.*;

public class GeminiFlySimulation extends JPanel implements ActionListener {

    private final int WIDTH = 700;
    private final int HEIGHT = 500;

    private int flyX = 350;
    private int flyY = 250;
    private final int flySize = 25;

    private int foodX = 100, foodY = 100;
    private int dangerX = 550, dangerY = 120;
    private int lightX = 350, lightY = 400;

    private final int stimulusSize = 35;
    private final int speed = 15;

    private String status = "Starting Gemini AI fly simulation...";
    private String lastAction = "STAY";

    private Timer timer;
    private Random random = new Random();
    private int tick = 0;

    public GeminiFlySimulation() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.WHITE);

        timer = new Timer(250, this);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        tick++;

        // Call Gemini every 4 ticks to avoid too many API calls
        if (tick % 4 == 0) {
            lastAction = askGeminiForAction();
        }

        moveFly(lastAction);
        checkWalls();

        if (distance(flyX, flyY, foodX, foodY) < 35) {
            randomizeFood();
            status = "Fly reached food! New food appeared.";
        }

        repaint();
    }

    private String askGeminiForAction() {
        try {
            String apiKey = System.getenv("GEMINI_API_KEY");

            if (apiKey == null || apiKey.isEmpty()) {
                status = "Missing GEMINI_API_KEY. Using random action.";
                return randomAction();
            }

            String prompt =
                    "You are the AI brain of a fly in a simulation. " +
                    "Choose only one action from this exact list: UP, DOWN, LEFT, RIGHT, STAY. " +
                    "Do not explain. Return only the action word. " +
                    "Goal: move toward food, avoid danger, and stay inside the screen. " +
                    "Fly position: (" + flyX + "," + flyY + "). " +
                    "Food position: (" + foodX + "," + foodY + "). " +
                    "Danger position: (" + dangerX + "," + dangerY + "). " +
                    "Light position: (" + lightX + "," + lightY + "). " +
                    "Screen size: " + WIDTH + " by " + HEIGHT + ".";

            String jsonBody = """
            {
              "contents": [
                {
                  "parts": [
                    {
                      "text": "%s"
                    }
                  ]
                }
              ]
            }
            """.formatted(escapeJson(prompt));

            String endpoint =
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
                            + apiKey;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            String body = response.body();
            String action = extractAction(body);

            status = "Gemini chose: " + action;
            return action;

        } catch (Exception ex) {
            status = "Gemini API error. Using random action.";
            return randomAction();
        }
    }

    private String extractAction(String responseBody) {
        String upper = responseBody.toUpperCase();

        Pattern pattern = Pattern.compile("\\b(UP|DOWN|LEFT|RIGHT|STAY)\\b");
        Matcher matcher = pattern.matcher(upper);

        if (matcher.find()) {
            return matcher.group(1);
        }

        return randomAction();
    }

    private void moveFly(String action) {
        switch (action) {
            case "UP":
                flyY -= speed;
                break;
            case "DOWN":
                flyY += speed;
                break;
            case "LEFT":
                flyX -= speed;
                break;
            case "RIGHT":
                flyX += speed;
                break;
            case "STAY":
                break;
            default:
                wander();
        }
    }

    private void wander() {
        flyX += random.nextInt(21) - 10;
        flyY += random.nextInt(21) - 10;
    }

    private String randomAction() {
        String[] actions = {"UP", "DOWN", "LEFT", "RIGHT", "STAY"};
        return actions[random.nextInt(actions.length)];
    }

    private void checkWalls() {
        if (flyX < 0) flyX = 0;
        if (flyX > WIDTH - flySize) flyX = WIDTH - flySize;
        if (flyY < 30) flyY = 30;
        if (flyY > HEIGHT - flySize - 40) flyY = HEIGHT - flySize - 40;
    }

    private void randomizeFood() {
        foodX = random.nextInt(WIDTH - 100) + 30;
        foodY = random.nextInt(HEIGHT - 130) + 40;
    }

    private double distance(int x1, int y1, int x2, int y2) {
        int dx = x2 - x1;
        int dy = y2 - y1;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        g.setColor(Color.GREEN);
        g.fillOval(foodX, foodY, stimulusSize, stimulusSize);
        g.setColor(Color.BLACK);
        g.drawString("Food", foodX, foodY - 5);

        g.setColor(Color.RED);
        g.fillOval(dangerX, dangerY, stimulusSize, stimulusSize);
        g.setColor(Color.BLACK);
        g.drawString("Danger", dangerX, dangerY - 5);

        g.setColor(Color.YELLOW);
        g.fillOval(lightX, lightY, stimulusSize, stimulusSize);
        g.setColor(Color.BLACK);
        g.drawString("Light", lightX, lightY - 5);

        g.setColor(Color.BLACK);
        g.fillOval(flyX, flyY, flySize, flySize);

        g.setColor(Color.LIGHT_GRAY);
        g.fillOval(flyX - 10, flyY - 5, 18, 15);
        g.fillOval(flyX + 15, flyY - 5, 18, 15);

        g.setColor(Color.BLACK);
        g.drawString("Gemini AI Fly Simulation", 20, 20);
        g.drawString("Last action: " + lastAction, 20, HEIGHT - 45);
        g.drawString("Status: " + status, 20, HEIGHT - 20);
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Gemini AI Fly Simulation");
        GeminiFlySimulation panel = new GeminiFlySimulation();

        frame.add(panel);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}