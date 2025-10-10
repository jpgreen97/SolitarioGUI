package solitaire;

import DeckOfCards.CartaInglesa;
import DeckOfCards.Mazo;

/**
 * Representa el mazo de cartas (Draw Pile) del Solitario.
 * Usa una pila para almacenar y repartir cartas.
 */
public class DrawPile {
    private Pila<CartaInglesa> cartas; // Pila con las cartas del mazo
    private int cuantasCartasSeEntregan = 3; // Numero de cartas que se reparten por turno

    public DrawPile() {
        Mazo mazo = new Mazo(); // Crea un mazo completo
        cartas = new Pila<>(64); // Capacidad suficiente para todas las cartas
        for (CartaInglesa c : mazo.getCartas()) {
            c.makeFaceDown(); // Todas las cartas empiezan boca abajo
            cartas.push(c);   // Se apilan en el mazo
        }
    }

    // Retira una cantidad especifica de cartas del mazo
    public Pila<CartaInglesa> getCartas(int cantidad) {
        Pila<CartaInglesa> retiradas = new Pila<>(cantidad);
        for (int i = 0; i < cantidad && !cartas.pila_vacia(); i++) {
            retiradas.push(cartas.pop()); // Saca cartas del mazo
        }
        return retiradas;
    }

    // Saca hasta N cartas del mazo y las voltea boca arriba
    public Pila<CartaInglesa> retirarCartas() {
        int max = Math.min(cuantasCartasSeEntregan, cartas.getNumeroDeElementos());
        Pila<CartaInglesa> retiradas = new Pila<>(max);
        for (int i = 0; i < max && !cartas.pila_vacia(); i++) {
            CartaInglesa c = cartas.pop(); // Saca carta del mazo
            c.makeFaceUp();                // La voltea boca arriba
            retiradas.push(c);             // La coloca en la nueva pila
        }
        return retiradas;
    }

    // Indica si el mazo tiene cartas
    public boolean hayCartas() {
        return !cartas.pila_vacia();
    }

    // Recarga el mazo con cartas provenientes del descarte
    public void recargar(Pila<CartaInglesa> nuevas) {
        if (nuevas == null || nuevas.pila_vacia()) return;
        CartaInglesa c;
        while ((c = nuevas.pop()) != null) {
            c.makeFaceDown(); // Todas deben quedar boca abajo al recargar
            cartas.push(c);   // Se apilan en el mazo nuevamente
        }
    }

    // Devuelve una representacion simple del estado del mazo
    @Override
    public String toString() {
        return cartas.pila_vacia() ? "-E-" : "@"; // "-E-" si esta vacio, "@" si tiene cartas
    }
}
