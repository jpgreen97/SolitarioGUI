package solitaire;

import DeckOfCards.CartaInglesa;
import DeckOfCards.Palo;


public class FoundationDeck {
    private Palo palo;                     // Palo que representa esta base
    private Pila<CartaInglesa> cartas;     // Pila de cartas del foundation

    public FoundationDeck(Palo palo) {
        this.palo = palo;
        this.cartas = new Pila<>(13); // Cada palo tiene 13 cartas
    }

    // Agregar una carta siguiendo las reglas del foundation
    public boolean agregarCarta(CartaInglesa carta) {
        if (!carta.tieneElMismoPalo(palo)) return false; // Solo acepta el mismo palo
        if (cartas.pila_vacia() && carta.getValorBajo() == 1) { // Empieza con As
            cartas.push(carta);
            return true;
        }
        CartaInglesa ultima = cartas.peek(); // Mira la carta superior
        if (ultima.getValorBajo() + 1 == carta.getValorBajo()) { // Debe ir en orden ascendente
            cartas.push(carta);
            return true;
        }
        return false; // No cumple las reglas
    }

    // Devuelve la carta superior sin quitarla
    public CartaInglesa getUltimaCarta() {
        if (cartas == null || cartas.pila_vacia()) return null;
        return cartas.peek();
    }

    // Verifica si el foundation está vacio
    public boolean estaVacio() {
        return cartas.pila_vacia();
    }

    // Convierte las cartas a texto
    @Override
    public String toString() {
        if (cartas.pila_vacia()) return "---"; // Si no hay cartas, muestra vacio
        StringBuilder sb = new StringBuilder();
        Pila<CartaInglesa> copia = new Pila<>(cartas.getNumeroDeElementos());
        CartaInglesa c;
        while ((c = cartas.pop()) != null) { // Copia todas las cartas
            sb.append(c.toString());
            copia.push(c);
        }
        while ((c = copia.pop()) != null) { // Restaura el orden original
            cartas.push(c);
        }
        return sb.toString();
    }

    // Saca la carta superior del foundation
    public CartaInglesa removerUltimaCarta() {
        if (cartas == null || cartas.pila_vacia()) return null;
        return cartas.pop();
    }
}
