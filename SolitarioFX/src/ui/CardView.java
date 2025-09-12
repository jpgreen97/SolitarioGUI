package ui;

import DeckOfCards.CartaInglesa;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

public class CardView {
    private static final double W = 90, H = 130;

    public static Node backCard() {
        return cardFromImage(CardAssets.backImage());
    }

    public static Node frontCard(CartaInglesa c) {
        return cardFromImage(CardAssets.imageFor(c));
    }

    private static Node cardFromImage(Image img) {
        // bordes redondos
        Rectangle bg = new Rectangle(W, H);
        bg.setFill(Color.WHITE);
        bg.setStroke(Color.web("#111827")); // borde sutil
        bg.setArcWidth(12);
        bg.setArcHeight(12);

        // imagen de la carta
        ImageView iv = new ImageView(img);
        iv.setFitWidth(W);
        iv.setFitHeight(H);
        iv.setPreserveRatio(true);
        iv.setSmooth(true);
        Rectangle clip = new Rectangle(W, H);
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        iv.setClip(clip);

        StackPane root = new StackPane(bg, iv);
        root.setEffect(new DropShadow(10, Color.color(0, 0, 0, 0.35)));
        return root;
    }
}
