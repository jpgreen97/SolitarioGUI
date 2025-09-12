package ui;

import DeckOfCards.CartaInglesa;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import solitaire.*;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import java.util.ArrayList;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import javafx.scene.control.Label;


public class BoardController {

    @FXML private Pane drawPane;
    @FXML private Pane wastePane;
    @FXML private HBox foundationsBox;   // 4 foundations
    @FXML private HBox tableauBox;       // 7 columnas
    private SolitaireGame game;
    private DeckOfCards.CartaInglesa[] foundationTops = new DeckOfCards.CartaInglesa[4];
    private static final double FACEDOWN_OFFSET = 14;
    private static final double FACEUP_OFFSET   = 28;
    private Integer selectedCol = null; // para mover bloque entre columnas
    // Estado de drag y drop
    private Integer dragSourceCol = null;
    private boolean draggingFromWaste = false;
    private boolean winShown = false;


    @FXML
    private void initialize() {
        // Asegura 7 columnas por si el FXML cambia
        tableauBox.getChildren().clear(); {
            for (int i = 0; i < 7; i++) {
                Pane col = new Pane();
                col.setPrefSize(100, 600);
                col.setMinSize(Pane.USE_PREF_SIZE, Pane.USE_PREF_SIZE);
                col.setMaxSize(Pane.USE_PREF_SIZE, Pane.USE_PREF_SIZE);
                tableauBox.getChildren().add(col);
            }
        }
        onNuevoJuego();
    }

    @FXML
    private void onNuevoJuego() {
        game = new SolitaireGame();
        selectedCol = null;
        java.util.Arrays.fill(foundationTops, null);
        winShown = false;
        renderAll();
        startTimer();
    }

    @FXML
    private void onDraw() {
        if (drawIsEmpty()) game.reloadDrawPile(); else game.drawCards();
        renderAll();
    }

    private void renderAll() {
        renderDraw();
        renderWaste();
        renderFoundations();
        renderTableau();
        checkWin();
    }

    private void renderDraw() {
        drawPane.getChildren().clear();
        boolean hayCartas = !drawIsEmpty();
        Node view = CardView.backCard(); // carta boca abajo
        view.setOpacity(hayCartas ? 1.0 : 0.35);
        view.setOnMouseClicked(e -> onDraw());
        drawPane.getChildren().add(view);
    }

    private void renderWaste() {
        wastePane.getChildren().clear();
        var top = game.getWastePile().verCarta();
        if (top == null) {
            wastePane.getChildren().add(baseSlot());
            return;
        }

        var node = CardView.frontCard(top);

        // Iniciar arrastre desde wasteeee
        node.setOnDragDetected(e -> {
            draggingFromWaste = true;
            Dragboard db = node.startDragAndDrop(TransferMode.MOVE);
            db.setDragView(node.snapshot(null, null));
            ClipboardContent cc = new ClipboardContent();
            cc.putString("WASTE");
            db.setContent(cc);
            e.consume();
        });

        // Al terminar el drag limpiar estado
        wastePane.setOnDragDone(e -> {
            draggingFromWaste = false;
            e.consume();
        });

        wastePane.getChildren().add(node);
    }

    private void renderFoundations() {
        for (int i = 0; i < 4; i++) {
            Pane slot = (Pane) foundationsBox.getChildren().get(i);
            slot.getChildren().clear();
            // leer el tope real del modelo
            CartaInglesa top = foundationTopByIndex(i);
            if (top != null) slot.getChildren().add(CardView.frontCard(top));
            else             slot.getChildren().add(baseSlot());

            slot.setOnDragOver(e -> {
                if (draggingFromWaste || dragSourceCol != null) {
                    e.acceptTransferModes(TransferMode.MOVE);
                }
                e.consume();
            });
            slot.setOnDragDropped(e -> {
                boolean ok = false;
                if (draggingFromWaste) {
                    ok = game.moveWasteToFoundation();
                    draggingFromWaste = false;
                } else if (dragSourceCol != null) {
                    ok = game.moveTableauToFoundation(dragSourceCol + 1); // API 1..7
                    dragSourceCol = null;
                }
                e.setDropCompleted(ok);
                renderAll();
                e.consume();
            });
        }
    }

    private CartaInglesa foundationTopByIndex(int idx) {
        try {
            java.lang.reflect.Field f = SolitaireGame.class.getDeclaredField("foundation");
            f.setAccessible(true);
            @SuppressWarnings("unchecked")
            ArrayList<FoundationDeck> list = (ArrayList<FoundationDeck>) f.get(game);
            if (idx >= 0 && idx < list.size()) {
                return list.get(idx).getUltimaCarta();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void renderTableau() {
        for (int i = 0; i < 7; i++) {
            Pane col = (Pane) tableauBox.getChildren().get(i);
            col.getChildren().clear();

            var cartas = game.getTableau().get(i).getCards();
            if (cartas.isEmpty()) {
                Pane slot = baseSlot();
                slot.setMouseTransparent(true);
                col.getChildren().add(slot);
            }

            double y = 0;
            int last = cartas.size() - 1;
            int idx = 0;

            for (var c : cartas) {
                boolean up = cIsFaceUp(c);
                if (!up && idx == last) up = true;

                Node node = up ? CardView.frontCard(c) : CardView.backCard();
                node.setLayoutX(0);
                node.setLayoutY(y);

                final int colIndex = i;

                // Arrastrar si la carta esta boca arriba
                if (up) {
                    node.setOnDragDetected(e -> {
                        dragSourceCol = colIndex;
                        Dragboard db = node.startDragAndDrop(TransferMode.MOVE);
                        db.setDragView(node.snapshot(null, null));
                        ClipboardContent cc = new ClipboardContent();
                        cc.putString("TABLEAU");
                        db.setContent(cc);
                        e.consume();
                    });
                } else {
                    // cartas boca abajo no inician drag
                    node.setOnDragDetected(null);
                }

                col.getChildren().add(node);
                y += up ? FACEUP_OFFSET : FACEDOWN_OFFSET;
                idx++;
            }

            final int target = i;
            col.setOnDragOver(e -> {
                if (draggingFromWaste || dragSourceCol != null) {
                    e.acceptTransferModes(TransferMode.MOVE);
                }
                e.consume();
            });
            col.setOnDragDropped(e -> {
                boolean ok = false;
                if (draggingFromWaste) {
                    ok = game.moveWasteToTableau(target + 1); // API 1..7
                    draggingFromWaste = false;
                } else if (dragSourceCol != null) {
                    ok = game.moveTableauToTableau(dragSourceCol + 1, target + 1); // API 1..7
                    dragSourceCol = null;
                }
                e.setDropCompleted(ok);
                renderAll();
                e.consume();
            });
        }
    }

    private boolean cIsFaceUp(DeckOfCards.CartaInglesa c) {
        for (Class<?> k = c.getClass(); k != null; k = k.getSuperclass()) {
            try {
                var m = k.getDeclaredMethod("isFaceUp");
                m.setAccessible(true);
                Object r = m.invoke(c);
                if (r instanceof Boolean) return (Boolean) r;
            } catch (NoSuchMethodException ignore) {
            } catch (Exception e) {
                break;
            }
        }
        for (Class<?> k = c.getClass(); k != null; k = k.getSuperclass()) {
            try {
                var f = k.getDeclaredField("faceUp");
                f.setAccessible(true);
                Object r = f.get(c);
                if (r instanceof Boolean) return (Boolean) r;
            } catch (NoSuchFieldException ignore) {
                try {
                    var f2 = k.getDeclaredField("faceup");
                    f2.setAccessible(true);
                    Object r2 = f2.get(c);
                    if (r2 instanceof Boolean) return (Boolean) r2;
                } catch (NoSuchFieldException ignore2) {
                } catch (Exception e2) { break; }
            } catch (Exception e) { break; }
        }
        return false;
    }

    private boolean drawIsEmpty() {
        return "-E-".equals(game.getDrawPile().toString());
    }

    private void checkWin() {
        if (winShown || game == null) return;
        if (game.isGameOver()) {
            winShown = true;
            Platform.runLater(() -> {
                Alert a = new Alert(Alert.AlertType.INFORMATION);
                a.setTitle("Solitario");
                a.setHeaderText("¡Ganaste! ");
                a.setContentText("Todas las cartas llegaron al foundations.");
                if (drawPane != null && drawPane.getScene() != null) {
                    a.initOwner(drawPane.getScene().getWindow());
                }
                a.showAndWait();
            });
        }
    }

    private void startTimer() {
        stopTimer();   // por si habia uno corriendo
        elapsedSeconds = 0;
        setTimerText(0);
        timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            elapsedSeconds++;
            setTimerText(elapsedSeconds);
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    private void setTimerText(long s) {
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        String text = (h > 0) ? String.format("%d:%02d:%02d", h, m, sec)
                : String.format("%02d:%02d", m, sec);
        if (timerLabel != null) timerLabel.setText(text);
    }


    @FXML private Label timerLabel;
    private Timeline timer;
    private long elapsedSeconds = 0;

    private Pane baseSlot() {
        Pane p = new Pane();
        p.setPrefSize(90, 130);
        p.setStyle("-fx-background-color: white; -fx-border-color: #aaa; -fx-border-radius: 6; -fx-background-radius: 6;");
        return p;
    }
}
