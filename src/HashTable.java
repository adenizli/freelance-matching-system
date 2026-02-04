/**
 * Generic hash table implementation using open hashing (separate chaining).
 * Automatically rehashes when load factor exceeds 0.5.
 * 
 * @param <Payload> the type of elements stored in the hash table
 */
public class HashTable<Payload> {
    /**
     * Available hashing methods for the hash table.
     */
    enum HashingMethods {
        OpenHashing
    }

    /**
     * Configuration constants for the hash table.
     */
    static class Config {
        static final int INITIAL_HASH_TABLE_SIZE = 11;
    }

    final HashingMethods hashingMethod;
    DoublyLinkedList<Payload>[] table;
    int tableSize;
    int numberOfElements;

    /**
     * Creates a new hash table with the specified hashing method.
     * 
     * @param hashingMethod the hashing method to use
     */
    public HashTable(HashingMethods hashingMethod) {
        this.tableSize = HashTable.Config.INITIAL_HASH_TABLE_SIZE;
        this.table = new DoublyLinkedList[this.tableSize];
        this.hashingMethod = hashingMethod;
    }

    /**
     * Inserts a key-value pair into the hash table.
     * 
     * @param s the key string
     * @param p the payload to store
     */
    public void insert(String s, Payload p) {
        int hash = this.hashFunction(s);
        if (this.table[hash] == null) {
            this.table[hash] = new DoublyLinkedList<>();
        }

        this.table[hash].add(p);
        numberOfElements++;
        handleLoadFactor();
    }

    /**
     * Checks load factor and triggers rehashing if necessary.
     */
    public void handleLoadFactor() {
        double loadFactor = (double) numberOfElements / tableSize;
        if (loadFactor >= 0.5) {
            rehash();
        }
    }

    /**
     * Finds and returns the payload associated with the given key.
     * 
     * @param key the key to search for
     * @return the payload, or null if not found
     */
    public Payload find(String key) {
        int hash = this.hashFunction(key);
        DoublyLinkedList<Payload> list = this.table[hash];
        if (list == null) return null;

        DoublyLinkedListNode<Payload> currentElement = list.getHead();

        while (currentElement != null) {
            Indexable p = (Indexable) currentElement.getPayload();

            if (p.key().equals(key)) return (Payload) p;

            currentElement = currentElement.next;
        }
        return null;
    }

    /**
     * Returns the number of elements in the hash table.
     * 
     * @return the size
     */
    public int size() {
        return this.numberOfElements;
    }

    /**
     * Computes hash code for a string using polynomial rolling hash.
     * 
     * @param s the string to hash
     * @return the hash code
     */
    private int hashFunction(String s) {
        int hash = 0;
        int prime = 31; // Prime number for Horner's method

        for (int i = 0; i < s.length(); i++) {
            hash = (hash * prime + s.charAt(i)) % tableSize;
        }

        return hash;
    }

    /**
     * Doubles the table size and rehashes all elements.
     */
    private void rehash() {
        int prevTableSize = tableSize;
        DoublyLinkedList<Payload>[] prevTable = this.table;

        this.tableSize = this.tableSize * 2;
        this.numberOfElements = 0;
        this.table = new DoublyLinkedList[tableSize];

        int currentIndex = 0;
        while (currentIndex < prevTableSize) {
            DoublyLinkedList<Payload> list = prevTable[currentIndex];
            currentIndex++;
            if (list == null) continue;

            DoublyLinkedListNode<Payload> currentElement = list.getHead();
            while (currentElement != null) {
                Payload p = currentElement.getPayload();
                String key = ((Indexable) p).key();
                this.insert(key, p);
                currentElement = currentElement.next;
            }

        }
    }

    /**
     * Removes the element with the specified key from the hash table.
     * 
     * @param key the key of the element to remove
     */
    public void remove(String key) {
        int hash = this.hashFunction(key);
        DoublyLinkedList<Payload> list = this.table[hash];
        if (list == null) return;

        DoublyLinkedListNode<Payload> currentElement = list.getHead();
        while (currentElement != null) {
            Payload p = currentElement.getPayload();
            if (((Indexable) p).key().equals(key)) {
                list.remove(currentElement);
                numberOfElements--;
                return;
            }
            currentElement = currentElement.next;
        }
    }

}
