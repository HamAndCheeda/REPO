package com.urbandash;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class UrbanDashRacer extends Application {

    // --- Config ---
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final int LANE_COUNT = 4;
    private static final int LANE_WIDTH = 100;
    private static final int START_X = (WIDTH - (LANE_COUNT * LANE_WIDTH)) / 2;

    // --- Game State ---
    private enum GameState { MENU, PLAYING, UPGRADES, GAMEOVER }
    private GameState currentState = GameState.MENU;

    // --- Physics & Entities ---
    private PlayerCar player;
    private List<GameObject> entities = new ArrayList<>(); // Includes obstacles and power-ups
    private List<AICar> opponents = new ArrayList<>(); // NEW: List of AI opponents

    // --- Inputs ---
    private boolean up, down, left, right;

    // --- RPG/Meta Data ---
    private int coins = 0;
    private int engineLevel = 1;
    private int maxSpeed = 5;
    private String currentGpsCoords = "40.7128,-74.0060"; // Default: NYC

    // --- Procedural Themeing (NEW) ---
    private Color roadColor, barrierColor, ambientColor;
    private int aiCount = 3;
    private double trackDensity = 0.05;

    // --- UI Elements ---
    private Stage mainStage;
    private Canvas canvas;
    private GraphicsContext gc;

    // --- Procedural Generation ---
    private Random trackRNG;
    private double scrollDistance = 0; // Distance scrolled since last chunk generation

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        this.mainStage = stage;
        stage.setTitle("Urban Dash Racer - JavaFX V2");

        canvas = new Canvas(WIDTH, HEIGHT);
        gc = canvas.getGraphicsContext2D();

        Scene scene = new Scene(new VBox(canvas), WIDTH, HEIGHT);
        scene.setOnKeyPressed(e -> handleInput(e.getCode(), true));
        scene.setOnKeyReleased(e -> handleInput(e.getCode(), false));

        stage.setScene(scene);
        showMainMenu();
        stage.show();

        // Game Loop
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (currentState == GameState.PLAYING) {
                    update();
                    render();
                }
            }
        }.start();
    }

    // --- GAME LOOP LOGIC ---

    private void update() {
        double speed = player.getSpeed();

        // 1. Player Movement & Input
        if (up) player.accelerate();
        if (down) player.brake();
        if (left) player.turn(-1);
        if (right) player.turn(1);
        player.update();

        // 2. AI Opponent Logic (NEW)
        for (AICar ai : opponents) {
            ai.update(speed, entities, player);
            ai.y += speed; // Scroll the AI car with the world
            
            // Check collision with player
            if (player.collidesWith(ai)) {
                player.crash();
                currentState = GameState.GAMEOVER;
                showGameOver("Collision with opponent!");
                return;
            }
        }

        // 3. World Scroll & Generation
        scrollDistance += speed;
        if (scrollDistance > 100) {
            scrollDistance = 0;
            spawnMapElements();
        }

        // 4. Entity Update & Collision
        for (int i = 0; i < entities.size(); i++) {
            GameObject obj = entities.get(i);
            obj.y += speed;

            // Player Collision Check
            if (player.collidesWith(obj)) {
                if (obj.type == GameObject.Type.OBSTACLE) {
                    player.crash();
                    currentState = GameState.GAMEOVER;
                    showGameOver("Crashed into a barrier!");
                    return;
                } else if (obj.type == GameObject.Type.COIN) {
                    coins += 10;
                } else if (obj.type == GameObject.Type.NITRO) {
                    player.activateNitro();
                }
                entities.remove(i--);
            }
            
            // AI Collision Check (AI's own update handles steering around obstacles)
            for (AICar ai : opponents) {
                if (ai.collidesWith(obj)) {
                    // Only remove power-ups if AI collects them
                    if (obj.type != GameObject.Type.OBSTACLE) {
                        entities.remove(i--);
                    }
                }
            }
            
            // Remove off-screen entities
            if (obj.y > HEIGHT) entities.remove(i--);
        }
    }

    private void render() {
        // 1. Draw World Background
        gc.setFill(ambientColor); // Ambient color for theme
        gc.fillRect(0, 0, WIDTH, HEIGHT);

        // 2. Draw Roads and Barriers (Simplified for endless runner perspective)
        gc.setFill(roadColor);
        gc.fillRect(START_X, 0, LANE_COUNT * LANE_WIDTH, HEIGHT);

        // Draw Lane Lines
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(5);
        for (int i = 1; i < LANE_COUNT; i++) {
            double x = START_X + i * LANE_WIDTH;
            gc.strokeLine(x, 0, x, HEIGHT);
        }
        
        // Draw Side Barriers
        gc.setFill(barrierColor);
        gc.fillRect(0, 0, START_X, HEIGHT);
        gc.fillRect(START_X + LANE_COUNT * LANE_WIDTH, 0, WIDTH - (START_X + LANE_COUNT * LANE_WIDTH), HEIGHT);


        // 3. Draw Entities (Obstacles, Power-ups)
        for (GameObject obj : entities) obj.draw(gc);
        
        // 4. Draw AI Opponents
        for (AICar ai : opponents) ai.draw(gc);

        // 5. Draw Player
        player.draw(gc);

        // 6. HUD
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 20));
        gc.fillText("Theme: " + getColorThemeName(), 10, 30);
        gc.fillText("COINS: " + coins, 10, 50);
        gc.fillText("SPEED: " + (int)(player.currentSpeed * 20) + " km/h", 10, 70);
    }

    // --- PROCEDURAL GENERATION (THEME & SEED) ---

    private String getColorThemeName() {
        if (roadColor.equals(Color.DIMGRAY)) return "NYC Grid";
        if (roadColor.equals(Color.BLACK)) return "Neon Tokyo";
        if (roadColor.equals(Color.SADDLEBROWN)) return "Desert Mesa";
        return "Default";
    }

    private void setupThemeFromSeed(long seed) {
        // Use a simple modulo of the seed to select a theme
        int themeIndex = (int) (Math.abs(seed) % 3);

        switch (themeIndex) {
            case 0: // NYC Grid (High Density, Standard Speed)
                roadColor = Color.DIMGRAY;
                barrierColor = Color.SADDLEBROWN;
                ambientColor = Color.DARKGRAY;
                trackDensity = 0.08;
                aiCount = 2;
                break;
            case 1: // Neon Tokyo (Low Density, High Speed)
                roadColor = Color.BLACK;
                barrierColor = Color.DARKVIOLET;
                ambientColor = Color.DARKBLUE;
                trackDensity = 0.03;
                aiCount = 4;
                break;
            case 2: // Desert Mesa (Medium Density, Low Speed)
                roadColor = Color.SADDLEBROWN;
                barrierColor = Color.PERU;
                ambientColor = Color.ORANGE;
                trackDensity = 0.05;
                aiCount = 1;
                break;
        }
    }

    private void initGame(String gpsCoordinates) {
        // Hash the GPS string to create a consistent seed
        long seed = gpsCoordinates.hashCode();
        trackRNG = new Random(seed);

        // Apply theme based on seed
        setupThemeFromSeed(seed);

        player = new PlayerCar(WIDTH / 2 - 20, HEIGHT - 150, maxSpeed);
        entities.clear();
        opponents.clear();

        // Spawn initial AI opponents (NEW)
        for (int i = 0; i < aiCount; i++) {
            AICar ai = new AICar(START_X + (i % LANE_COUNT) * LANE_WIDTH + 25, 100 + i * 150, 4, i % LANE_COUNT, Color.BLUE);
            opponents.add(ai);
        }

        currentState = GameState.PLAYING;
        canvas.requestFocus();
    }

    private void spawnMapElements() {
        // Procedural Logic: Seed and density determine spawning
        // trackDensity is now used for probability
        
        // Spawn Obstacle
        if (trackRNG.nextDouble() < trackDensity) {
            int lane = trackRNG.nextInt(LANE_COUNT);
            entities.add(new GameObject(START_X + lane * LANE_WIDTH + 25, -100, 50, 50, Color.RED, GameObject.Type.OBSTACLE));
        }

        // Spawn Coin (1/3 the density of obstacles)
        if (trackRNG.nextDouble() < trackDensity / 3.0) {
            int lane = trackRNG.nextInt(LANE_COUNT);
            entities.add(new GameObject(START_X + lane * LANE_WIDTH + 35, -100, 30, 30, Color.GOLD, GameObject.Type.COIN));
        }

        // Spawn Nitro (1/10 the density of obstacles)
        if (trackRNG.nextDouble() < trackDensity / 10.0) {
            int lane = trackRNG.nextInt(LANE_COUNT);
            entities.add(new GameObject(START_X + lane * LANE_WIDTH + 35, -100, 30, 30, Color.CYAN, GameObject.Type.NITRO));
        }
    }

    // --- INPUT HANDLING (Omitted for brevity, same as V1) ---

    private void handleInput(KeyCode code, boolean isPressed) {
        switch (code) {
            case UP: case W: up = isPressed; break;
            case DOWN: case S: down = isPressed; break;
            case LEFT: case A: left = isPressed; break;
            case RIGHT: case D: right = isPressed; break;
            default: break;
        }
    }

    // --- UI MENUS (Omitted for brevity, same as V1 with slight modification) ---

    private void showMainMenu() {
        // ... (Main Menu UI creation, similar to V1)
        currentState = GameState.MENU;
        VBox root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #222;");

        Label title = new Label("URBAN DASH RACER");
        title.setFont(Font.font("Impact", 40));
        title.setTextFill(Color.WHITE);

        TextField gpsInput = new TextField(currentGpsCoords);
        gpsInput.setMaxWidth(200);
        gpsInput.setPromptText("Enter GPS (e.g., 51.5074,-0.1278)");

        Button btnRace = new Button("IMPORT MAP & RACE");
        btnRace.setStyle("-fx-base: #4CAF50; -fx-font-size: 18px;");
        btnRace.setOnAction(e -> {
            currentGpsCoords = gpsInput.getText();
            initGame(currentGpsCoords);
            mainStage.getScene().setRoot(new VBox(canvas));
            canvas.requestFocus();
        });

        Button btnGarage = new Button("GARAGE (UPGRADES)");
        btnGarage.setOnAction(e -> showGarage());

        root.getChildren().addAll(title, new Label("Enter GPS Coords for Unique Tracks:"), gpsInput, btnRace, btnGarage);
        mainStage.getScene().setRoot(root);
    }

    private void showGarage() {
        // ... (Garage UI creation, similar to V1)
        VBox root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #333;");

        Label title = new Label("GARAGE");
        title.setFont(Font.font("Arial", 30));
        title.setTextFill(Color.WHITE);

        Label stats = new Label("Coins: " + coins + " | Engine Lvl: " + engineLevel);
        stats.setTextFill(Color.GOLD);

        Button btnUpgrade = new Button("Upgrade Engine (50 Coins)");
        btnUpgrade.setOnAction(e -> {
            if (coins >= 50) {
                coins -= 50;
                engineLevel++;
                maxSpeed++;
                stats.setText("Coins: " + coins + " | Engine Lvl: " + engineLevel);
            }
        });

        Button btnBack = new Button("Back to Menu");
        btnBack.setOnAction(e -> showMainMenu());

        root.getChildren().addAll(title, stats, btnUpgrade, btnBack);
        mainStage.getScene().setRoot(root);
    }

    private void showGameOver(String reason) {
        VBox root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: rgba(0,0,0,0.8);");

        Label title = new Label("GAME OVER");
        title.setFont(Font.font("Impact", 50));
        title.setTextFill(Color.RED);
        
        Label reasonLabel = new Label(reason);
        reasonLabel.setTextFill(Color.WHITE);

        Button btnRetry = new Button("Try Again");
        btnRetry.setOnAction(e -> initGame(currentGpsCoords));

        Button btnMenu = new Button("Main Menu");
        btnMenu.setOnAction(e -> showMainMenu());

        root.getChildren().addAll(title, reasonLabel, btnRetry, btnMenu);
        mainStage.getScene().setRoot(root);
    }

    // --- GAME CLASSES ---

    // Simple Axis-Aligned Bounding Box (AABB) Collision
    static class Rect {
        double x, y, w, h;
        public Rect(double x, double y, double w, double h) {
            this.x = x; this.y = y; this.w = w; this.h = h;
        }
        public boolean intersects(Rect other) {
            return x < other.x + other.w && x + w > other.x &&
                   y < other.y + other.h && y + h > other.y;
        }
    }

    // NEW: AICar Class for Opponent Logic
    class AICar extends Rect {
        double currentSpeed;
        int currentLane;
        Color color;
        private Random aiRNG = new Random();

        public AICar(double x, double y, double initialSpeed, int lane, Color c) {
            super(x, y, 40, 70);
            this.currentSpeed = initialSpeed;
            this.currentLane = lane;
            this.color = c;
        }

        public boolean collidesWith(GameObject obj) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'collidesWith'");
        }

        public void update(double worldSpeed, List<GameObject> obstacles, PlayerCar player) {
            // Adjust speed relative to player speed to stay in the race (rubber-banding)
            if (worldSpeed > currentSpeed) currentSpeed += 0.05;
            if (worldSpeed < currentSpeed) currentSpeed -= 0.05;

            // Simple Obstacle Avoidance: Look ahead
            for (GameObject obj : obstacles) {
                // Check if obstacle is in the current lane and dangerously close (y-range)
                if (obj.y > this.y && obj.y < this.y + 200) {
                    if (obj.x >= this.x - 10 && obj.x <= this.x + this.w + 10) {
                        // Obstacle in front! Choose a random new lane
                        int newLane = aiRNG.nextInt(LANE_COUNT);
                        if (newLane != currentLane) {
                            currentLane = newLane;
                            break; // Avoid checking other obstacles once a move is planned
                        }
                    }
                }
            }

            // Move towards the center of the current lane
            double targetX = START_X + currentLane * LANE_WIDTH + (LANE_WIDTH - w) / 2.0;
            if (x < targetX) x += 2;
            if (x > targetX) x -= 2;

            // AI's effective speed is the difference between its speed and world scroll
            this.y -= (currentSpeed - worldSpeed);
        }

        public void draw(GraphicsContext gc) {
            gc.setFill(color);
            gc.fillRect(x, y, w, h);
            // Simple cockpit design for AI
            gc.setFill(Color.LIGHTGRAY);
            gc.fillRect(x + 5, y + 20, w - 10, 15);
        }
    }

    // PlayerCar and GameObject are simplified/reused from V1
    class PlayerCar extends Rect {
        double currentSpeed = 0;
        double topSpeed;
        boolean nitroActive = false;
        long nitroEndTime = 0;

        public PlayerCar(double x, double y, double topSpeed) {
            super(x, y, 40, 70);
            this.topSpeed = topSpeed;
        }

        public void accelerate() {
            if (currentSpeed < topSpeed) currentSpeed += 0.1;
            if (nitroActive && System.currentTimeMillis() < nitroEndTime) currentSpeed = topSpeed * 1.5;
            else nitroActive = false;
        }

        public void brake() {
            if (currentSpeed > 0) currentSpeed -= 0.2;
        }

        public void turn(int direction) {
            if (currentSpeed > 0.1) this.x += direction * 4;
        }

        public void update() {
            if (currentSpeed > 0) currentSpeed -= 0.05;
            if (currentSpeed < 0) currentSpeed = 0;

            if (x < START_X) x = START_X;
            if (x > START_X + LANE_COUNT * LANE_WIDTH - w) x = START_X + LANE_COUNT * LANE_WIDTH - w;
        }

        public void activateNitro() {
            nitroActive = true;
            nitroEndTime = System.currentTimeMillis() + 2000;
        }

        public double getSpeed() { return currentSpeed; }

        public void draw(GraphicsContext gc) {
            gc.setFill(nitroActive ? Color.YELLOWGREEN : Color.YELLOW);
            gc.fillRect(x, y, w, h);
            gc.setFill(Color.BLACK);
            gc.fillRect(x - 5, y + 10, 5, 15);
            gc.fillRect(x + w, y + 10, 5, 15);
            gc.fillRect(x - 5, y + 45, 5, 15);
            gc.fillRect(x + w, y + 45, 5, 15);
        }

        public void crash() { currentSpeed = 0; }

        public boolean collidesWith(Rect other) {
            return this.intersects(other);
        }
    }

    static class GameObject extends Rect {
        enum Type { OBSTACLE, COIN, NITRO }
        Type type;
        Color color;

        public GameObject(double x, double y, double w, double h, Color c, Type t) {
            super(x, y, w, h);
            this.color = c;
            this.type = t;
        }

        public void draw(GraphicsContext gc) {
            gc.setFill(color);
            if (type == Type.COIN) {
                gc.fillOval(x, y, w, h);
            } else {
                gc.fillRect(x, y, w, h);
            }
        }
    }
}
