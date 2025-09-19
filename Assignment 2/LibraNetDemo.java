import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;

abstract class LibraryItem {
    protected int id;
    protected String title;
    protected String author;
    protected boolean available = true;
    protected BorrowRecord currentBorrow;

    public LibraryItem(int id, String title, String author) {
        this.id = id;
        this.title = title;
        this.author = author;
    }

    public boolean isAvailable() { return available; }
    public int getId() { return id; }
    public String getTitle() { return title; }
    public abstract void showDetails();
}

class Book extends LibraryItem {
    private int pageCount;

    public Book(int id, String title, String author, int pageCount) {
        super(id, title, author);
        this.pageCount = pageCount;
    }

    public int getPageCount() { return pageCount; }

    @Override
    public void showDetails() {
        System.out.println("📖 " + title + " by " + author + " (" + pageCount + " pages)");
    }
}

class AudioBook extends LibraryItem implements Playable {
    private Duration duration;

    public AudioBook(int id, String title, String author, Duration duration) {
        super(id, title, author);
        this.duration = duration;
    }

    @Override
    public void play() {
        System.out.println("🔊 Playing: " + title + " [" + duration + "]");
    }

    @Override
    public Duration getPlaybackDuration() { return duration; }

    @Override
    public void showDetails() {
        System.out.println("🎧 " + title + " by " + author + " (" + duration + ")");
    }
}

class EMagazine extends LibraryItem {
    private int issueNumber;

    public EMagazine(int id, String title, String author, int issueNumber) {
        super(id, title, author);
        this.issueNumber = issueNumber;
    }

    public void archiveIssue() {
        System.out.println("🗂️ Archived issue #" + issueNumber + " of " + title);
    }

    @Override
    public void showDetails() {
        System.out.println("📰 " + title + " (Issue " + issueNumber + ")");
    }
}

interface Playable {
    void play();
    Duration getPlaybackDuration();
}

class BorrowRecord {
    int itemId;
    String borrowerId;
    LocalDate borrowedOn;
    int allowedDays;
    LocalDate returnedOn;

    public BorrowRecord(int itemId, String borrowerId, int allowedDays) {
        this.itemId = itemId;
        this.borrowerId = borrowerId;
        this.borrowedOn = LocalDate.now();
        this.allowedDays = allowedDays;
    }
}

class FineRecord {
    BigDecimal amount;
    int itemId;
    String borrowerId;
    LocalDate date;

    public FineRecord(BigDecimal amount, int itemId, String borrowerId, LocalDate date) {
        this.amount = amount;
        this.itemId = itemId;
        this.borrowerId = borrowerId;
        this.date = date;
    }

    @Override
    public String toString() {
        return "💰 Fine: " + amount + " | Item: " + itemId + " | Borrower: " + borrowerId + " | Date: " + date;
    }
}

class Library {
    private Map<Integer, LibraryItem> catalog = new HashMap<>();
    private Map<String, List<FineRecord>> fines = new HashMap<>();
    private BigDecimal finePerDay = BigDecimal.valueOf(10);

    public void addItem(LibraryItem item) { catalog.put(item.getId(), item); }

    public void borrowItem(int itemId, String borrowerId, String duration) {
        LibraryItem item = catalog.get(itemId);
        if (item == null) throw new IllegalArgumentException("❌ Item not found.");
        if (!item.isAvailable()) throw new IllegalStateException("❌ Already borrowed.");

        int days = parseDuration(duration);
        item.currentBorrow = new BorrowRecord(itemId, borrowerId, days);
        item.available = false;
        System.out.println("✅ Borrowed " + item.getTitle() + " for " + days + " day(s). Due on " +
                LocalDate.now().plusDays(days));
    }

    public void returnItem(int itemId, LocalDate returnDate) {
        LibraryItem item = catalog.get(itemId);
        if (item == null || item.currentBorrow == null) throw new IllegalArgumentException("❌ Invalid return.");

        BorrowRecord record = item.currentBorrow;
        record.returnedOn = returnDate;
        item.available = true;

        LocalDate due = record.borrowedOn.plusDays(record.allowedDays);
        if (returnDate.isAfter(due)) {
            long overdueDays = Duration.between(due.atStartOfDay(), returnDate.atStartOfDay()).toDays();
            BigDecimal fine = finePerDay.multiply(BigDecimal.valueOf(overdueDays));
            fines.computeIfAbsent(record.borrowerId, k -> new ArrayList<>())
                 .add(new FineRecord(fine, itemId, record.borrowerId, returnDate));
            System.out.println("⚠️ Overdue by " + overdueDays + " day(s). Fine: " + fine);
        } else {
            System.out.println("✅ Returned on time.");
        }
        item.currentBorrow = null;
    }

    public List<LibraryItem> searchByType(Class<?> type) {
        List<LibraryItem> results = new ArrayList<>();
        for (LibraryItem item : catalog.values()) if (type.isInstance(item)) results.add(item);
        return results;
    }

    public void printFines(String borrowerId) {
        fines.getOrDefault(borrowerId, List.of()).forEach(System.out::println);
    }

    private int parseDuration(String duration) {
        try {
            if (duration.endsWith("d")) return Integer.parseInt(duration.replace("d", ""));
            if (duration.endsWith("w")) return Integer.parseInt(duration.replace("w", "")) * 7;
            if (duration.contains(":")) {
                Duration d = Duration.parse("PT" + duration.replace(":", "H") + "M");
                return (int) Math.max(1, d.toDays());
            }
            if (duration.contains("hour")) {
                String num = duration.split(" ")[0];
                return Math.max(1, Integer.parseInt(num) / 24);
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("❌ Invalid duration: " + duration);
        }
        return 1;
    }

    public void printCatalog() {
        System.out.println("\n📚 Catalog:");
        catalog.values().forEach(LibraryItem::showDetails);
    }
}

public class LibraNetDemo {
    public static void main(String[] args) {
        Library lib = new Library();

        lib.addItem(new Book(1, "Clean Code", "Robert C. Martin", 464));
        lib.addItem(new AudioBook(2, "Effective Java", "Joshua Bloch", Duration.ofHours(10)));
        lib.addItem(new EMagazine(3, "Science Monthly", "Various", 2025));

        lib.printCatalog();

        try {
            lib.borrowItem(1, "student-1001", "5d");
            lib.borrowItem(1, "student-1002", "2d");
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }

        Book book = (Book) lib.searchByType(Book.class).get(0);
        System.out.println("Pages: " + book.getPageCount());

        AudioBook ab = (AudioBook) lib.searchByType(AudioBook.class).get(0);
        ab.play();

        EMagazine mag = (EMagazine) lib.searchByType(EMagazine.class).get(0);
        mag.archiveIssue();

        lib.returnItem(1, LocalDate.now().plusDays(8));
        lib.printFines("student-1001");
    }
}
