package solitaire;

import DeckOfCards.CartaInglesa;

/**
 * descarte (Waste Pile) del Solitario.
 * Usa una pila para manejar las cartas.
 */
public class WastePile {
    private Pila<CartaInglesa> cartas; // Pila que guarda las cartas del descarte

    public WastePile() {
        cartas = new Pila<>(64); // Inicializa la pila con capacidad para 64 cartas
    }

    // Agrega un conjunto de cartas al descarte
    public void addCartas(Pila<CartaInglesa> nuevas) {
        if (nuevas == null || nuevas.pila_vacia()) return; // Si no hay cartas, no hace nada
        CartaInglesa c;
        while ((c = nuevas.pop()) != null) { // Saca cada carta de la pila recibida
            cartas.push(c); // Y la apila en el descarte
        }
    }

    // Vacia el descarte y devuelve sus cartas como una pila
    public Pila<CartaInglesa> emptyPile() {
        Pila<CartaInglesa> pile = new Pila<>(cartas.getNumeroDeElementos());
        while (!cartas.pila_vacia()) { // Mueve todas las cartas a una nueva pila
            pile.push(cartas.pop());
        }
        return pile; // Devuelve la pila resultante
    }

    // Devuelve la carta superior sin retirarla
    public CartaInglesa verCarta() {
        return cartas.peek(); // Solo mira la carta de arriba
    }

    // Retira y devuelve la carta superior
    public CartaInglesa getCarta() {
        return cartas.pop(); // Saca la carta de arriba del descarte
    }

    // Muestra la carta superior en texto
    @Override
    public String toString() {
        if (cartas.pila_vacia()) return "---"; // Si no hay cartas, muestra vacio
        CartaInglesa top = cartas.peek(); // Toma la carta superior
        top.makeFaceUp(); // Asegura que este boca arriba
        return top.toString(); // Devuelve su representación en texto
    }
}
