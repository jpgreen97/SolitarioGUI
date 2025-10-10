package solitaire;

/**
 * Clase donde esta la Pila .
 * ultimo en entrar, primero en salir.
 */
public class Pila<T> {
    private T[] pila;    // Arreglo que almacena los elementos
    private int tope = -1; // indice del ultimo elemento

    // Crea una pila vacía con el tamaño indicado
    public Pila(int size) {
        pila = (T[]) new Object[size];
        this.tope = -1;
    }

    // Inserta un elemento en la parte superior de la pila
    public void push(T dato) {
        if (pila_llena()) {
            System.out.println("Desbordamiento"); // No hay espacio
        } else {
            tope++;
            pila[tope] = dato;
        }
    }

    // Saca y devuelve el elemento del tope
    public T pop() {
        T dato = null;
        if (pila_vacia()) {
            System.out.println("Subdesbordamiento"); // No hay elementos
        } else {
            dato = pila[tope];
            tope--; // Reduce el tope
        }
        return dato;
    }

    // Devuelve el elemento del tope sin sacarlo
    public T peek() {
        if (pila_vacia()) return null;
        return pila[tope];
    }

    // Verifica si la pila esta llena
    public boolean pila_llena() {
        return tope == pila.length - 1;
    }

    // Verifica si la pila esta vacia
    public boolean pila_vacia() {
        return tope == -1;
    }

    // Devuelve la cantidad de elementos en la pila
    public int getNumeroDeElementos() {
        return tope + 1;
    }
}
