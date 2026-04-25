public class Book {

    String id, title, author, genre, publisher, language, isbn;
    int pages;

    public Book(String id) {
        this.id = id;
        System.out.println("Book created: " + id);
    }

    boolean inStore() {return false;}// returns true if the book is held in the library
    boolean hasBeenCheckedout() {return false;} //return true if the book has been checked
    void getTitle() {} // returns the book title if given the ID
    }


