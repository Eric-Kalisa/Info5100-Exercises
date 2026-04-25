
import org.w3c.dom.*;
import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;

public class BookParserFull {

    public static void main(String[] args) {
        try {
            // Step 1: Create files
            createXML("books.xml");
            createJSON("books.json");

            // Step 2: Parse initial files
            System.out.println("===== INITIAL XML =====");
            parseXML("books.xml");

            System.out.println("\n===== INITIAL JSON =====");
            parseJSON("books.json");

            // Step 3: Add new entries
            System.out.println("\n===== UPDATED XML =====");
            addBookToXML("books.xml");

            System.out.println("\n===== UPDATED JSON =====");
            addBookToJSON("books.json");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ================= CREATE XML =================
    public static void createXML(String filePath) throws Exception {
        DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document doc = builder.newDocument();

        Element root = doc.createElement("BookShelf");
        doc.appendChild(root);

        // Add 3 books
        addBookXML(doc, root, "Clean Code", "2008", "464",
                new String[]{"Robert C. Martin"});

        addBookXML(doc, root, "Effective Java", "2018", "416",
                new String[]{"Joshua Bloch"});

        addBookXML(doc, root, "Design Patterns", "1994", "395",
                new String[]{"Erich Gamma", "Richard Helm", "Ralph Johnson", "John Vlissides"});

        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.transform(new DOMSource(doc), new StreamResult(new File(filePath)));
    }

    private static void addBookXML(Document doc, Element root,
                                   String titleVal, String yearVal,
                                   String pagesVal, String[] authorsArr) {

        Element book = doc.createElement("Book");

        Element title = doc.createElement("title");
        title.appendChild(doc.createTextNode(titleVal));

        Element year = doc.createElement("publishedYear");
        year.appendChild(doc.createTextNode(yearVal));

        Element pages = doc.createElement("numberOfPages");
        pages.appendChild(doc.createTextNode(pagesVal));

        Element authors = doc.createElement("authors");

        for (String a : authorsArr) {
            Element author = doc.createElement("author");
            author.appendChild(doc.createTextNode(a));
            authors.appendChild(author);
        }

        book.appendChild(title);
        book.appendChild(year);
        book.appendChild(pages);
        book.appendChild(authors);

        root.appendChild(book);
    }

    // ================= PARSE XML =================
    public static void parseXML(String filePath) throws Exception {
        DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document doc = builder.parse(new File(filePath));

        NodeList books = doc.getElementsByTagName("Book");

        for (int i = 0; i < books.getLength(); i++) {
            Element b = (Element) books.item(i);

            System.out.println("Title: " + b.getElementsByTagName("title").item(0).getTextContent());
            System.out.println("Year: " + b.getElementsByTagName("publishedYear").item(0).getTextContent());
            System.out.println("Pages: " + b.getElementsByTagName("numberOfPages").item(0).getTextContent());

            NodeList authors = b.getElementsByTagName("author");
            System.out.print("Authors: ");
            for (int j = 0; j < authors.getLength(); j++) {
                System.out.print(authors.item(j).getTextContent() + " ");
            }
            System.out.println("\n------------------");
        }
    }

    // ================= ADD XML BOOK =================
    public static void addBookToXML(String filePath) throws Exception {
        DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document doc = builder.parse(new File(filePath));

        Element root = doc.getDocumentElement();

        addBookXML(doc, root, "AI for Beginners", "2024", "300",
                new String[]{"John Smith", "Jane Doe"});

        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.transform(new DOMSource(doc), new StreamResult(new File(filePath)));

        parseXML(filePath); // confirm
    }

    // ================= CREATE JSON =================
    public static void createJSON(String filePath) throws Exception {
        JSONObject root = new JSONObject();
        JSONArray books = new JSONArray();

        books.put(createBookJSON("Clean Code", 2008, 464,
                new String[]{"Robert C. Martin"}));

        books.put(createBookJSON("Effective Java", 2018, 416,
                new String[]{"Joshua Bloch"}));

        books.put(createBookJSON("Design Patterns", 1994, 395,
                new String[]{"Erich Gamma", "Richard Helm", "Ralph Johnson", "John Vlissides"}));

        root.put("BookShelf", new JSONObject().put("Book", books));

        Files.write(Paths.get(filePath), root.toString(2).getBytes());
    }

    private static JSONObject createBookJSON(String title, int year, int pages, String[] authorsArr) {
        JSONObject book = new JSONObject();
        book.put("title", title);
        book.put("publishedYear", year);
        book.put("numberOfPages", pages);

        JSONArray authors = new JSONArray();
        for (String a : authorsArr) {
            authors.put(a);
        }

        book.put("authors", authors);
        return book;
    }

    // ================= PARSE JSON =================
    public static void parseJSON(String filePath) throws Exception {
        String content = new String(Files.readAllBytes(Paths.get(filePath)));
        JSONObject obj = new JSONObject(content);

        JSONArray books = obj.getJSONObject("BookShelf").getJSONArray("Book");

        for (int i = 0; i < books.length(); i++) {
            JSONObject b = books.getJSONObject(i);

            System.out.println("Title: " + b.getString("title"));
            System.out.println("Year: " + b.getInt("publishedYear"));
            System.out.println("Pages: " + b.getInt("numberOfPages"));

            JSONArray authors = b.getJSONArray("authors");
            System.out.print("Authors: ");
            for (int j = 0; j < authors.length(); j++) {
                System.out.print(authors.getString(j) + " ");
            }
            System.out.println("\n------------------");
        }
    }

    // ================= ADD JSON BOOK =================
    public static void addBookToJSON(String filePath) throws Exception {
        String content = new String(Files.readAllBytes(Paths.get(filePath)));
        JSONObject obj = new JSONObject(content);

        JSONArray books = obj.getJSONObject("BookShelf").getJSONArray("Book");

        books.put(createBookJSON("Machine Learning Guide", 2025, 500,
                new String[]{"Andrew Ng"}));

        Files.write(Paths.get(filePath), obj.toString(2).getBytes());

        parseJSON(filePath); // confirm
    }
}