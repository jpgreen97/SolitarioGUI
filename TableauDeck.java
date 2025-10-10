package solitaire;

import DeckOfCards.CartaInglesa;
import java.util.ArrayList;
import java.util.Iterator;

/**
 * Columna del Tableau
 */
public class TableauDeck {
    ArrayList<CartaInglesa> cartas = new ArrayList<>();

    // Carga las cartas iniciales y voltea la ultima
    public void inicializar(ArrayList<CartaInglesa> cartas) {
        this.cartas = cartas;
        CartaInglesa ultima = cartas.getLast();
        ultima.makeFaceUp();
    }

    // Quita todas las cartas desde la primera boca arriba con valor <= value, devuelve ese bloque (orden base->tope)
    public ArrayList<CartaInglesa> removeStartingAt(int value) {
        ArrayList<CartaInglesa> removed = new ArrayList<>();
        Iterator<CartaInglesa> iterator = cartas.iterator();
        while (iterator.hasNext()) {
            CartaInglesa next = iterator.next();
            if (next.isFaceup() && next.getValor() <= value) {
                removed.add(next);
                iterator.remove();
            }
        }
        return removed;
    }

    // Mira la primera carta valida con valor <= value (boca arriba)
    public CartaInglesa viewCardStartingAt(int value) {
        for (CartaInglesa next : cartas) {
            if (next.isFaceup() && next.getValor() <= value) {
                return next;
            }
        }
        return null;
    }

    // Agrega 1 carta si respeta reglas del tableau, descendente por valor, color alterno o rey en columna vacia
    public boolean agregarCarta(CartaInglesa carta) {
        if (sePuedeAgregarCarta(carta)) {
            carta.makeFaceUp();
            cartas.add(carta);
            return true;
        }
        return false;
    }

    // Ultima carta sin quitarla
    CartaInglesa verUltimaCarta() {
        return cartas.isEmpty() ? null : cartas.getLast();
    }

    // Quita la ultima carta y voltea la nueva ultima
    CartaInglesa removerUltimaCarta() {
        if (cartas.isEmpty()) return null;
        CartaInglesa ultima = cartas.remove(cartas.size() - 1);
        if (!cartas.isEmpty()) cartas.getLast().makeFaceUp();
        return ultima;
    }

    // Muestra todas las cartas (o '---' si esta vacio)
    @Override
    public String toString() {
        if (cartas.isEmpty()) return "---";
        StringBuilder builder = new StringBuilder();
        for (CartaInglesa carta : cartas) builder.append(carta.toString());
        return builder.toString();
    }

    public boolean agregarBloqueDeCartas(ArrayList<CartaInglesa> cartasRecibidas) {
        if (cartasRecibidas.isEmpty()) return false;
        CartaInglesa primera = cartasRecibidas.getFirst();
        if (sePuedeAgregarCarta(primera)) {
            cartas.addAll(cartasRecibidas);
            return true;
        }
        return false;
    }
    // Verifica si la columna esta vacia
    public boolean isEmpty() {
        return cartas.isEmpty();
    }

    // Reglas para agregar cartas dependiendo delcolor, valor descendente o rey en columna vacia
    public boolean sePuedeAgregarCarta(CartaInglesa cartaInicialDePrueba) {
        if (!cartas.isEmpty()) {
            CartaInglesa ultima = cartas.getLast();
            return !ultima.getColor().equals(cartaInicialDePrueba.getColor())
                    && ultima.getValor() == cartaInicialDePrueba.getValor() + 1;
        } else {
            return cartaInicialDePrueba.getValor() == 13; // Rey en vacío
        }
    }
    // Quita la ultima carta del tableau sin voltear la que queda arriba usando el deshacer
    public CartaInglesa quitarUltimaSinVoltear() {
        if (cartas.isEmpty()) return null;
        return cartas.remove(cartas.size() - 1);
    }
    // Agrega una carta al final para revertir un movimiento
    public void agregarCartaForzada(CartaInglesa carta) {
        if (carta == null) return;
        carta.makeFaceUp();
        cartas.add(carta);
    }
    // Agrega un bloque completo de cartas usado al deshacer movimientos
    public void agregarBloqueForzado(ArrayList<CartaInglesa> bloque) {
        if (bloque == null || bloque.isEmpty()) return;
        cartas.addAll(bloque);
    }
    // Devuelve todas las cartas actuales del tableau para la interfaz grafica
    public ArrayList<CartaInglesa> getCards() {
        return cartas;
    }
}
