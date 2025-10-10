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
import java.util.List;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import javafx.scene.control.Label;
import javafx.scene.control.Button;

public class BoardController {

    @FXML private Pane drawPane;
    @FXML private Pane wastePane;
    @FXML private HBox foundationsBox;   // 4 foundations
    @FXML private HBox tableauBox;       // 7 columnas
    @FXML private Label timerLabel;
    @FXML private Button undoButton;

    private SolitaireGame game;
    private static final double FACEDOWN_OFFSET = 14; // espaciado de cartas boca abajo
    private static final double FACEUP_OFFSET   = 28; // espaciado de cartas boca arriba
    private Integer dragSourceCol = null;   // columna de origen (tableau)
    private boolean draggingFromWaste = false; // arrastre que inicia desde waste
    private boolean winShown = false;       // no repite la alerta de victoria
    // Timer
    private Timeline timer;
    private long elapsedSeconds = 0;

    @FXML
    private void initialize() {
        // Garantiza 7 paneles para tableau
        tableauBox.getChildren().clear();
        for (int i = 0; i < 7; i++) {
            Pane col = new Pane();
            col.setPrefSize(100, 600);
            col.setMinSize(Pane.USE_PREF_SIZE, Pane.USE_PREF_SIZE);
            col.setMaxSize(Pane.USE_PREF_SIZE, Pane.USE_PREF_SIZE);
            tableauBox.getChildren().add(col);
        }
        onNuevoJuego();
    }

    @FXML
    private void onNuevoJuego() {
        game = new SolitaireGame(); // nuevo modelo
        winShown = false;
        renderAll();                // dibuja todo
        startTimer();               // reinicia timer
        updateUndoUI();             // habilita o deshabilita el boton de deshacer
    }

    @FXML
    private void onDraw() {
        if (drawIsEmpty()) game.reloadDrawPile(); else game.drawCards();
        renderAll();
        updateUndoUI();
    }

    @FXML
    private void onUndo() {
        if (game != null && game.undoLast()) {
            renderAll();
        }
        updateUndoUI();
    }

    private void updateUndoUI() {
        if (undoButton != null) {
            boolean enabled = (game != null && game.canUndo());
            undoButton.setDisable(!enabled);
        }
    }

    private void renderAll() {
        renderDraw();
        renderWaste();
        renderFoundations();
        renderTableau();
        checkWin();
        updateUndoUI();
    }

    private void renderDraw() {
        drawPane.getChildren().clear();
        boolean hayCartas = !drawIsEmpty();
        Node view = CardView.backCard();      // se dibuja siempre por la parte de atras
        view.setOpacity(hayCartas ? 1.0 : 0.35);
        view.setOnMouseClicked(e -> onDraw()); // click para robar/recargar
        drawPane.getChildren().add(view);
    }

    private void renderWaste() {
        wastePane.getChildren().clear();
        var top = game.getWastePile().verCarta(); // carta superior del waste
        if (top == null) {
            wastePane.getChildren().add(baseSlot());
            return;
        }

        var node = CardView.frontCard(top); // visible

        // Inicia drag desde waste
        node.setOnDragDetected(e -> {
            draggingFromWaste = true;
            Dragboard db = node.startDragAndDrop(TransferMode.MOVE);
            db.setDragView(node.snapshot(null, null));
            ClipboardContent cc = new ClipboardContent();
            cc.putString("WASTE");
            db.setContent(cc);
            e.consume();
        });

        // Limpia estado al terminar drag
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

            CartaInglesa top = safeFoundationTop(i); // tope foundation i
            if (top != null) slot.getChildren().add(CardView.frontCard(top));
            else             slot.getChildren().add(baseSlot());

            // Acepta drop desde waste o tableau
            slot.setOnDragOver(e -> {
                if (draggingFromWaste || dragSourceCol != null) {
                    e.acceptTransferModes(TransferMode.MOVE);
                }
                e.consume();
            });
            slot.setOnDragDropped(e -> {
                boolean ok = false;
                if (draggingFromWaste) {
                    ok = game.moveWasteToFoundation();     // modelo decide palo
                    draggingFromWaste = false;
                } else if (dragSourceCol != null) {
                    ok = game.moveTableauToFoundation(dragSourceCol + 1); // 1..7
                    dragSourceCol = null;
                }
                e.setDropCompleted(ok);
                renderAll();
                updateUndoUI();
                e.consume();
            });
        }
    }

    // Obtiene tope del foundation
    private CartaInglesa safeFoundationTop(int idx) {
        try {
            return game.getFoundationTop(idx);
        } catch (Throwable t) {
            return fallbackReflection(idx);
        }
    }

    @SuppressWarnings("unchecked")
    private CartaInglesa fallbackReflection(int idx) {
        try {
            java.lang.reflect.Field f = SolitaireGame.class.getDeclaredField("foundation");
            f.setAccessible(true);
            Object raw = f.get(game);
            if (raw instanceof List) {
                List<?> list = (List<?>) raw;
                if (idx >= 0 && idx < list.size()) {
                    Object fd = list.get(idx);
                    var m = fd.getClass().getDeclaredMethod("getUltimaCarta");
                    m.setAccessible(true);
                    Object r = m.invoke(fd);
                    if (r instanceof CartaInglesa) return (CartaInglesa) r;
                }
            }
        } catch (Exception ignore) {}
        return null;
    }

    private void renderTableau() {
        for (int i = 0; i < 7; i++) {
            Pane col = (Pane) tableauBox.getChildren().get(i);
            col.getChildren().clear();

            List<CartaInglesa> cartas = game.getTableau().get(i).getCards();
            if (cartas.isEmpty()) {
                Pane slot = baseSlot();
                slot.setMouseTransparent(true);
                col.getChildren().add(slot);
            }

            double y = 0;
            int last = cartas.size() - 1;

            for (int idx = 0; idx < cartas.size(); idx++) {
                CartaInglesa c = cartas.get(idx);
                boolean up = cIsFaceUp(c);
                if (!up && idx == last) up = true; // garantiza ultima boca arriba

                Node node = up ? CardView.frontCard(c) : CardView.backCard();
                node.setLayoutX(0);
                node.setLayoutY(y);

                final int colIndex = i;

                // Arrastre solo si esta boca arriba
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
                    node.setOnDragDetected(null);
                }

                col.getChildren().add(node);
                y += up ? FACEUP_OFFSET : FACEDOWN_OFFSET;
            }
            // Acepta drop desde waste o desde otra columna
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
                    ok = game.moveWasteToTableau(target + 1);     // 1..7
                    draggingFromWaste = false;
                } else if (dragSourceCol != null) {
                    ok = game.moveTableauToTableau(dragSourceCol + 1, target + 1);
                    dragSourceCol = null;
                }
                e.setDropCompleted(ok);
                renderAll();
                updateUndoUI();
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
            } catch (Exception e) { break; }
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
        try { return !game.getDrawPile().hayCartas(); }
        catch (Throwable t) { return "-E-".equals(game.getDrawPile().toString()); }
    }

    private void checkWin() {
        if (winShown || game == null) return;
        if (game.isGameOver()) {
            winShown = true;
            Platform.runLater(() -> {
                Alert a = new Alert(Alert.AlertType.INFORMATION);
                a.setTitle("Solitario");
                a.setHeaderText("Ganaste!!");
                a.setContentText("Todas las cartas llegaron a los foundations.");
                if (drawPane != null && drawPane.getScene() != null) {
                    a.initOwner(drawPane.getScene().getWindow());
                }
                a.showAndWait();
            });
        }
    }

    private void startTimer() {
        stopTimer();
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
        if (timer != null) { timer.stop(); timer = null; }
    }

    private void setTimerText(long s) {
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        String text = (h > 0) ? String.format("%d:%02d:%02d", h, m, sec)
                : String.format("%02d:%02d", m, sec);
        if (timerLabel != null) timerLabel.setText(text);
    }
    // panel visual para espacios vacíos
    private Pane baseSlot() {
        Pane p = new Pane();
        p.setPrefSize(90, 130);
        p.setStyle("-fx-background-color: white; -fx-border-color: #aaa; -fx-border-radius: 6; -fx-background-radius: 6;");
        return p;
    }
}
