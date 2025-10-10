package ui;

import DeckOfCards.CartaInglesa;
import DeckOfCards.Palo;
import javafx.scene.image.Image;

import java.io.InputStream;
import java.util.*;

public class CardAssets {
    private static final Map<String, Image> CACHE = new HashMap<>();
    private static final String FOLDER = "/cartas/";

    public static Image backImage() {
        return load(FOLDER + "back.png");
    }

    public static Image imageFor(CartaInglesa c) {
        for (String path : candidatePaths(c)) {
            Image img = tryLoad(path);
            if (img != null) return img;
        }
        System.out.println("CardAssets PNG no encontrado para: valor=" + c.getValor()
                + " palo=" + safeEnumName(c.getPalo())
                + "  intentos=" + Arrays.toString(candidatePaths(c)));
        return backImage();
    }

    private static String rankName(int v) {
        if (v == 1 || v == 14) return "ace";
        switch (v) {
            case 11: return "jack";
            case 12: return "queen";
            case 13: return "king";
            default: return String.valueOf(v);
        }
    }

    private static String suitName(Palo p) {
        String n = safeEnumName(p).toLowerCase(Locale.ROOT);
        if (n.contains("treb") || n.contains("club"))    return "clubs";
        if (n.contains("pica") || n.contains("spade"))   return "spades";
        if (n.contains("cor")  || n.contains("heart"))   return "hearts";
        if (n.contains("diam") || n.contains("diamond")) return "diamonds";
        return "spades";
    }

    private static String safeEnumName(Palo p) {
        try { return p.name(); } catch (Throwable t) { return String.valueOf(p); }
    }

    private static String[] candidatePaths(CartaInglesa c) {
        String base = rankName(c.getValor()) + "_of_" + suitName(c.getPalo());
        return new String[] {
                FOLDER + base + ".png",
                FOLDER + base + "2.png",
                FOLDER + base + ".jpg",
                FOLDER + base + ".PNG",
                FOLDER + base + "2.jpg",
                FOLDER + base + "2.PNG",
        };
    }

    private static Image tryLoad(String path) {
        Image cached = CACHE.get(path);
        if (cached != null) return cached;
        try (InputStream is = CardAssets.class.getResourceAsStream(path)) {
            if (is == null) return null;
            Image img = new Image(is);
            CACHE.put(path, img);
            return img;
        } catch (Exception e) {
            return null;
        }
    }

    private static Image load(String path) {
        Image cached = CACHE.get(path);
        if (cached != null) return cached;
        try (InputStream is = CardAssets.class.getResourceAsStream(path)) {
            if (is == null) throw new RuntimeException("No se encontró: " + path);
            Image img = new Image(is);
            CACHE.put(path, img);
            return img;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
