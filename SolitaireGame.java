package solitaire;

import DeckOfCards.CartaInglesa;
import DeckOfCards.Palo;

import java.util.ArrayList;
import java.util.List;

/**
 * Juego de Solitario con Undo usando una Pila.
 */
public class SolitaireGame {
    ArrayList<TableauDeck> tableau = new ArrayList<>();    // 7 columnas
    ArrayList<FoundationDeck> foundation = new ArrayList<>(); // 4 foundations
    FoundationDeck lastFoundationUpdated;
    DrawPile drawPile;                                     // mazo
    WastePile wastePile;                                   // descarte

    // Historial de movimientos para deshacer
    private final Pila<Move> undo = new Pila<>(256);

    public SolitaireGame() {
        drawPile   = new DrawPile();
        wastePile  = new WastePile();
        createTableaux();          // reparte cartas iniciales
        createFoundations();       // crea 4 foundations
        wastePile.addCartas(drawPile.retirarCartas());
    }

    // Waste al Draw para reciclar todo el waste
    public void reloadDrawPile() {
        Pila<CartaInglesa> cards = wastePile.emptyPile();
        if (cards == null || cards.pila_vacia()) return;

        int n = cards.getNumeroDeElementos();
        drawPile.recargar(cards);

        Move m = new Move(Move.Type.RELOAD_WASTE_TO_DRAW);
        m.n = n;
        undo.push(m);
    }

    // Draw al Waste (robar 1 hasta 3 cartas)
    public void drawCards() {
        Pila<CartaInglesa> cards = drawPile.retirarCartas(); // quedan en faceUp
        if (cards == null || cards.pila_vacia()) return;

        int n = cards.getNumeroDeElementos();
        wastePile.addCartas(cards);

        Move m = new Move(Move.Type.DRAW_TO_WASTE);
        m.n = n;
        undo.push(m);
    }

    // Waste al Foundation (1 carta)
    public boolean moveWasteToFoundation() {
        CartaInglesa carta = wastePile.verCarta();
        if (carta == null) return false;

        int fi = carta.getPalo().ordinal();
        if (moveCartaToFoundation(carta)) {
            wastePile.getCarta(); // consumir del waste

            Move m = new Move(Move.Type.WASTE_TO_FOUNDATION);
            m.foundationIndex = fi;
            undo.push(m);
            return true;
        }
        return false;
    }

    // Waste al Tableau (1 carta hasta 7)
    public boolean moveWasteToTableau(int tableauDestino) {
        TableauDeck destino = tableau.get(tableauDestino - 1);
        CartaInglesa carta = wastePile.verCarta();
        if (carta == null) return false;

        if (moveCartaToTableau(carta, destino)) {
            wastePile.getCarta();

            Move m = new Move(Move.Type.WASTE_TO_TABLEAU);
            m.dstCol = tableauDestino - 1;
            undo.push(m);
            return true;
        }
        return false;
    }

    // Tableau al Foundation (1 carta hasta 7)
    public boolean moveTableauToFoundation(int numero) {
        TableauDeck fuente = tableau.get(numero - 1);
        ArrayList<CartaInglesa> snap = fuente.getCards();
        if (snap.isEmpty()) return false;

        // Saber si se va a destapar la carta de abajo
        boolean flipped = false;
        if (snap.size() >= 2) {
            CartaInglesa prev = snap.get(snap.size() - 2);
            flipped = !prev.isFaceup();
        }

        CartaInglesa carta = fuente.removerUltimaCarta();
        if (carta == null) return false;

        int fi = carta.getPalo().ordinal();
        if (moveCartaToFoundation(carta)) {
            Move m = new Move(Move.Type.TABLEAU_TO_FOUNDATION);
            m.srcCol = numero - 1;
            m.foundationIndex = fi;
            m.flippedSource = flipped;
            undo.push(m);
            return true;
        } else {
            // revertir local si fallo
            fuente.agregarCarta(carta);
            return false;
        }
    }

    public boolean moveTableauToTableau(int tableauFuente, int tableauDestino) {
        TableauDeck fuente = tableau.get(tableauFuente - 1);
        if (fuente.isEmpty()) return false;
        TableauDeck destino = tableau.get(tableauDestino - 1);

        int valorNecesario = destino.isEmpty() ? 13 : destino.verUltimaCarta().getValor() - 1;
        CartaInglesa cartaInicial = fuente.viewCardStartingAt(valorNecesario);
        if (cartaInicial == null || !destino.sePuedeAgregarCarta(cartaInicial)) return false;

        // tamaño del bloque a mover
        ArrayList<CartaInglesa> snap = fuente.getCards();
        int startIdx = -1;
        for (int i = 0; i < snap.size(); i++) {
            if (snap.get(i) == cartaInicial) { startIdx = i; break; }
        }
        int blockSize = (startIdx == -1) ? 0 : (snap.size() - startIdx);

        // Saber si se va destapar la de abajo
        boolean flipped = false;
        if (startIdx - 1 >= 0) {
            CartaInglesa prev = snap.get(startIdx - 1);
            flipped = !prev.isFaceup();
        }

        ArrayList<CartaInglesa> bloque = fuente.removeStartingAt(valorNecesario);
        if (destino.agregarBloqueDeCartas(bloque)) {
            if (!fuente.isEmpty()) {
                fuente.verUltimaCarta().makeFaceUp();
            }
            Move m = new Move(Move.Type.TABLEAU_TO_TABLEAU);
            m.srcCol = tableauFuente - 1;
            m.dstCol = tableauDestino - 1;
            m.blockSize = blockSize;
            m.flippedSource = flipped;
            undo.push(m);
            return true;
        } else {
            // si falla, regresar bloque
            for (CartaInglesa c : bloque) fuente.agregarCarta(c);
            return false;
        }
    }

    private boolean moveCartaToTableau(CartaInglesa carta, TableauDeck destino) {
        return destino.agregarCarta(carta); // valida color alterno y valor descendente
    }
    private boolean moveCartaToFoundation(CartaInglesa carta) {
        int cualFoundation = carta.getPalo().ordinal();
        FoundationDeck destino = foundation.get(cualFoundation);
        lastFoundationUpdated = destino;
        return destino.agregarCarta(carta); // valida mismo palo y valor ascendente
    }

    public boolean undoLast() {
        Move m = undo.pop();
        if (m == null) return false;

        switch (m.type) {
            case DRAW_TO_WASTE: {
                // Regresar n cartas del waste al draw (boca abajo)
                for (int i = 0; i < m.n; i++) {
                    CartaInglesa c = wastePile.getCarta();
                    if (c == null) break;
                    c.makeFaceDown();
                    Pila<CartaInglesa> uno = new Pila<>(1);
                    uno.push(c);
                    drawPile.recargar(uno);
                }
                return true;
            }
            case RELOAD_WASTE_TO_DRAW: {
                // Regresar n cartas del draw al waste (boca arriba)
                for (int i = 0; i < m.n; i++) {
                    Pila<CartaInglesa> uno = drawPile.getCartas(1);
                    CartaInglesa c = (uno != null) ? uno.pop() : null;
                    if (c == null) break;
                    c.makeFaceUp();
                    Pila<CartaInglesa> p = new Pila<>(1);
                    p.push(c);
                    wastePile.addCartas(p);
                }
                return true;
            }
            case WASTE_TO_FOUNDATION: {
                // Quitar del foundation y devolver al waste
                CartaInglesa c = foundation.get(m.foundationIndex).removerUltimaCarta();
                if (c != null) {
                    c.makeFaceUp();
                    Pila<CartaInglesa> p = new Pila<>(1);
                    p.push(c);
                    wastePile.addCartas(p);
                }
                return true;
            }
            case WASTE_TO_TABLEAU: {
                // Quitar del tableau y devolver al waste
                CartaInglesa c = tableau.get(m.dstCol).quitarUltimaSinVoltear();
                if (c != null) {
                    c.makeFaceUp();
                    Pila<CartaInglesa> p = new Pila<>(1);
                    p.push(c);
                    wastePile.addCartas(p);
                }
                return true;
            }
            case TABLEAU_TO_FOUNDATION: {
                // Quitar del foundation y devolver a la columna
                CartaInglesa c = foundation.get(m.foundationIndex).removerUltimaCarta();
                if (c != null) {
                    TableauDeck src = tableau.get(m.srcCol);
                    src.agregarCartaForzada(c);
                    // Si se destapa en el movimiento de deshacer, aqui se asegura que se vuelva a poner boca abajo o sea sin descubrir
                    if (m.flippedSource) {
                        List<CartaInglesa> snap = src.getCards();
                        if (snap.size() >= 2) {
                            snap.get(snap.size() - 2).makeFaceDown();
                        }
                    }
                }
                return true;
            }
            case TABLEAU_TO_TABLEAU: {
                TableauDeck src = tableau.get(m.srcCol);
                TableauDeck dst = tableau.get(m.dstCol);

                ArrayList<CartaInglesa> bloque = new ArrayList<>();
                for (int i = 0; i < m.blockSize; i++) {
                    CartaInglesa c = dst.quitarUltimaSinVoltear();
                    if (c != null) bloque.add(0, c); // reconstruir base a tope
                }
                src.agregarBloqueForzado(bloque);
                // Si se destapo en el movimiento de deshacer se tapa esa carta
                if (m.flippedSource) {
                    List<CartaInglesa> snap = src.getCards();
                    if (snap.size() > bloque.size()) {
                        snap.get(snap.size() - bloque.size() - 1).makeFaceDown();
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean canUndo() {
        return undo != null && !undo.pila_vacia();
    }

    public boolean isGameOver() {
        boolean gameOver = true;
        for (FoundationDeck f : foundation) {
            if (f.estaVacio()) {
                gameOver = false;
            } else {
                CartaInglesa ultimaCarta = f.getUltimaCarta();
                if (ultimaCarta.getValor() != 13) gameOver = false;
            }
        }
        return gameOver;
    }

    private void createFoundations() {
        for (Palo palo : Palo.values()) {
            foundation.add(new FoundationDeck(palo));
        }
    }

    // Reparte a 7 columnas, la ultima carta de cada columna se voltea
    private void createTableaux() {
        for (int i = 0; i < 7; i++) {
            TableauDeck tableauDeck = new TableauDeck();
            Pila<CartaInglesa> pilaCartas = drawPile.getCartas(i + 1); // consume del draw
            ArrayList<CartaInglesa> listaParaTableau = pilaToArrayListBottomToTop(pilaCartas);
            tableauDeck.inicializar(listaParaTableau);
            tableau.add(tableauDeck);
        }
    }

    // Convierte pila (tope primero) a lista en orden base a tope
    private static ArrayList<CartaInglesa> pilaToArrayListBottomToTop(Pila<CartaInglesa> pila) {
        ArrayList<CartaInglesa> lista = new ArrayList<>();
        CartaInglesa c;
        while ((c = pila.pop()) != null) {
            lista.add(0, c); // insertar al inicio para invertir
        }
        return lista;
    }

    public DrawPile getDrawPile() { return drawPile; }
    public ArrayList<TableauDeck> getTableau() { return tableau; }
    public WastePile getWastePile() { return wastePile; }
    public CartaInglesa getFoundationTop(int index) {
        if (index < 0 || index >= foundation.size()) return null;
        return foundation.get(index).getUltimaCarta();
    }

    private static class Move {
        enum Type {
            DRAW_TO_WASTE,
            RELOAD_WASTE_TO_DRAW,
            WASTE_TO_TABLEAU,
            WASTE_TO_FOUNDATION,
            TABLEAU_TO_TABLEAU,
            TABLEAU_TO_FOUNDATION
        }
        final Type type;
        Move(Type t) { this.type = t; }
        int n;
        int srcCol = -1, dstCol = -1;
        int foundationIndex = -1;
        int blockSize = 0;
        boolean flippedSource = false;
    }
}
