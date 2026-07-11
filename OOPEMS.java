// File: OOPEMS.java
// Compile: javac OOPEMS.java
// Run:     java OOPEMS

import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.AbstractTableModel;

/* ------------------------------
   Backend OOP classes
   ------------------------------ */

abstract class User {
    private final String name;
    protected User(String name) { this.name = name; }
    public String getName() { return name; }
}

class Organizer extends User {
    public Organizer(String name) { super(name); }
}

class Participant extends User {
    public Participant(String name) { super(name); }
}

class Event {
    private final int id;
    private final String title;
    private final LocalDate date;
    private final String venue;
    private final int capacity;
    private int booked;
    private final double price;
    private final Organizer organizer;

    public Event(int id, String title, LocalDate date, String venue, int capacity, double price, Organizer organizer) {
        this.id = id; this.title = title; this.date = date; this.venue = venue;
        this.capacity = capacity; this.booked = 0; this.price = price; this.organizer = organizer;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public LocalDate getDate() { return date; }
    public String getVenue() { return venue; }
    public int getCapacity() { return capacity; }
    public synchronized int getBooked() { return booked; }
    public double getPrice() { return price; }
    public Organizer getOrganizer() { return organizer; }

    public synchronized boolean canBook(int seats) { return (booked + seats) <= capacity; }
    public synchronized void bookSeats(int seats) { if(!canBook(seats)) throw new IllegalStateException("Not enough seats"); booked += seats; }
    public synchronized void cancelSeats(int seats) { booked = Math.max(0, booked - seats); }

    @Override
    public String toString() {
        return String.format("%d - %s (%s) | %s | Price: ₹%.2f | %d/%d", id, title, date.toString(), venue, price, booked, capacity);
    }
}

class Booking {
    private final int id;
    private final Event event;
    private final Participant participant;
    private final int seats;
    private final double amount;

    public Booking(int id, Event event, Participant participant, int seats, double amount) {
        this.id = id; this.event = event; this.participant = participant; this.seats = seats; this.amount = amount;
    }
    public int getId() { return id; }
    public Event getEvent() { return event; }
    public Participant getParticipant() { return participant; }
    public int getSeats() { return seats; }
    public double getAmount() { return amount; }

    @Override
    public String toString() {
        return String.format("BID:%d | Event:%d | %s | Seats:%d | Paid:₹%.2f", id, event.getId(), participant.getName(), seats, amount);
    }
}

class EventManager {
    private final LinkedHashMap<Integer, Event> events = new LinkedHashMap<>();
    private final LinkedHashMap<Integer, Booking> bookings = new LinkedHashMap<>();
    private int eventIdGen = 200;
    private int bookingIdGen = 800;

    public Event addEvent(Organizer org, String title, LocalDate date, String venue, int capacity, double price) {
        int id = eventIdGen++;
        Event e = new Event(id, title, date, venue, capacity, price, org);
        events.put(id, e);
        return e;
    }

    public Event getEvent(int id) { return events.get(id); }
    public Collection<Event> getAllEvents() { return events.values(); }
    public Collection<Booking> getAllBookings() { return bookings.values(); }

    public boolean noEvents() { return events.isEmpty(); }
    public boolean noBookings() { return bookings.isEmpty(); }

    public Booking bookEvent(Participant p, int eventId, int seats) {
        Event e = events.get(eventId);
        if (e == null) return null;
        synchronized (e) {
            if (!e.canBook(seats)) return null;
            e.bookSeats(seats);
        }
        double amount = seats * e.getPrice();
        int bid = bookingIdGen++;
        Booking b = new Booking(bid, e, p, seats, amount);
        bookings.put(bid, b);
        return b;
    }

    public boolean cancelBooking(int bookingId) {
        Booking b = bookings.remove(bookingId);
        if (b == null) return false;
        Event e = b.getEvent();
        synchronized (e) {
            e.cancelSeats(b.getSeats());
        }
        return true;
    }
}

/* ------------------------------
   GUI Code (main class named OOPEMS to match file)
   ------------------------------ */

public class OOPEMS extends JFrame {
    private final EventManager manager = new EventManager();

    // UI models
    private final EventTableModel eventTableModel = new EventTableModel();
    private final BookingTableModel bookingTableModel = new BookingTableModel();

    // UI components
    private JTable eventTable;
    private JTable bookingTable;
    private JLabel selectedEventLabel;
    private JTabbedPane tabs;

    // Colors & fonts
    private final Color bgColor = new Color(245, 247, 250);
    private final Color panelColor = new Color(255, 255, 255);
    private final Color accent = new Color(12, 138, 136);
    private final Color dark = new Color(33, 37, 41);
    private final Font normalFont = new Font("Segoe UI", Font.PLAIN, 14);
    private final Font headerFont = new Font("Segoe UI", Font.BOLD, 18);

    public OOPEMS() {
        super("Event Management System - GUI (OOP)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 640);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);
        initBackendSampleData();
        initUI();
    }

    private void initBackendSampleData() {
        Organizer o = new Organizer("Admin");
        manager.addEvent(o, "Tech Talk", LocalDate.parse("2025-12-01"), "Aud A", 60, 120.0);
        manager.addEvent(o, "Concert Night", LocalDate.parse("2025-12-10"), "Hall B", 150, 300.0);
        refreshModels();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(bgColor);
        setContentPane(root);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(accent);
        header.setBorder(new EmptyBorder(12, 18, 12, 18));
        JLabel title = new JLabel("Event Management System");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        header.add(title, BorderLayout.WEST);
        JLabel subtitle = new JLabel("OOP - Java Swing");
        subtitle.setForeground(Color.WHITE);
        subtitle.setFont(normalFont);
        header.add(subtitle, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Split pane
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setDividerLocation(420);
        split.setBackground(bgColor);
        root.add(split, BorderLayout.CENTER);

        // Left panel
        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(bgColor);
        left.setBorder(new EmptyBorder(12,12,12,8));
        left.add(buildEventsPanel(), BorderLayout.CENTER);
        split.setLeftComponent(left);

        // Right tabs
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(bgColor);
        right.setBorder(new EmptyBorder(12,8,12,12));
        right.add(buildRightTabs(), BorderLayout.CENTER);
        split.setRightComponent(right);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setBackground(bgColor);
        JLabel credit = new JLabel("Developed for OOAD Project");
        credit.setForeground(dark);
        footer.add(credit);
        root.add(footer, BorderLayout.SOUTH);
    }

    private JComponent buildEventsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(panelColor);
        panel.setBorder(createCardBorder());

        // Title
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel h = new JLabel("Events");
        h.setFont(headerFont);
        h.setBorder(new EmptyBorder(8,8,8,8));
        top.add(h, BorderLayout.WEST);

        JButton refresh = new JButton("Refresh");
        styleButton(refresh);
        refresh.addActionListener(e -> refreshModels());
        JPanel rc = new JPanel(new FlowLayout(FlowLayout.RIGHT,6,6));
        rc.setOpaque(false);
        rc.add(refresh);
        top.add(rc, BorderLayout.EAST);

        panel.add(top, BorderLayout.NORTH);

        // Table
        eventTable = new JTable(eventTableModel);
        eventTable.setFont(normalFont);
        eventTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        JScrollPane sp = new JScrollPane(eventTable);
        panel.add(sp, BorderLayout.CENTER);

        // Bottom info
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(8,8,8,8));
        selectedEventLabel = new JLabel("Select an event to see details");
        bottom.add(selectedEventLabel, BorderLayout.WEST);

        panel.add(bottom, BorderLayout.SOUTH);

        eventTable.getSelectionModel().addListSelectionListener((ListSelectionEvent e) -> {
            int r = eventTable.getSelectedRow();
            if (r >= 0) selectedEventLabel.setText(eventTableModel.getEventAt(r).toString());
            else selectedEventLabel.setText("Select an event to see details");
        });

        return panel;
    }

    private JComponent buildRightTabs() {
        tabs = new JTabbedPane();
        tabs.setFont(normalFont);

        JPanel home = buildHomePanel();
        JPanel addEvent = buildAddEventPanel();
        JPanel bookEvent = buildBookEventPanel();
        JPanel bookings = buildBookingsPanel();

        tabs.addTab("Home", wrapCard(home));
        tabs.addTab("", wrapCard(addEvent));
        tabs.addTab("", wrapCard(bookEvent));
        tabs.addTab("", wrapCard(bookings));

        tabs.setSelectedIndex(0);
        return tabs;
    }

    private JPanel buildHomePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12,12,12,12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel welcome = new JLabel("<html><h2>Welcome</h2>Use the buttons below to navigate</html>");
        gbc.gridwidth = 2;
        gbc.gridx = 0; gbc.gridy = 0;
        p.add(welcome, gbc);

        JButton btnEvents = new JButton("Events");
        styleLargePrimaryButton(btnEvents);
        btnEvents.addActionListener(e -> tabs.setSelectedIndex(1));
        gbc.gridwidth = 1;
        gbc.gridy = 1; gbc.gridx = 0;
        p.add(btnEvents, gbc);

        JButton btnAdd = new JButton("Add Event");
        styleLargePrimaryButton(btnAdd);
        btnAdd.addActionListener(e -> tabs.setSelectedIndex(1));
        gbc.gridx = 1;
        p.add(btnAdd, gbc);

        JButton btnBook = new JButton("Book Event");
        styleLargePrimaryButton(btnBook);
        btnBook.addActionListener(e -> tabs.setSelectedIndex(2));
        gbc.gridy = 2; gbc.gridx = 0;
        p.add(btnBook, gbc);

        JButton btnBookings = new JButton("Bookings");
        styleLargePrimaryButton(btnBookings);
        btnBookings.addActionListener(e -> tabs.setSelectedIndex(3));
        gbc.gridx = 1;
        p.add(btnBookings, gbc);

        return p;
    }

    /*  FIX 1: BLACK TEXT BUTTONS  */
    private void styleLargePrimaryButton(JButton b) {
        b.setBackground(accent);
        b.setForeground(Color.BLACK);   // <-- FIXED
        b.setFont(new Font("Segoe UI", Font.BOLD, 16));
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(true);
        b.setPreferredSize(new Dimension(220,60));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(8,110,108)),
                BorderFactory.createEmptyBorder(12,18,12,18)
        ));
    }

    private JPanel buildAddEventPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8,8,8,8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField tfOrg = new JTextField();
        JTextField tfTitle = new JTextField();
        JTextField tfDate = new JTextField();
        JTextField tfVenue = new JTextField();
        JTextField tfCap = new JTextField();
        JTextField tfPrice = new JTextField();

        gbc.gridx = 0; gbc.gridy = 0; p.add(new JLabel("Organizer Name:"), gbc);
        gbc.gridx = 1; p.add(tfOrg, gbc);

        gbc.gridy = 1; gbc.gridx = 0; p.add(new JLabel("Title:"), gbc);
        gbc.gridx = 1; p.add(tfTitle, gbc);

        gbc.gridy = 2; gbc.gridx = 0; p.add(new JLabel("Date (YYYY-MM-DD):"), gbc);
        gbc.gridx = 1; p.add(tfDate, gbc);

        gbc.gridy = 3; gbc.gridx = 0; p.add(new JLabel("Venue:"), gbc);
        gbc.gridx = 1; p.add(tfVenue, gbc);

        gbc.gridy = 4; gbc.gridx = 0; p.add(new JLabel("Capacity:"), gbc);
        gbc.gridx = 1; p.add(tfCap, gbc);

        gbc.gridy = 5; gbc.gridx = 0; p.add(new JLabel("Price:"), gbc);
        gbc.gridx = 1; p.add(tfPrice, gbc);

        JButton addBtn = new JButton("Add Event");
        stylePrimaryButton(addBtn);
        gbc.gridy = 6; gbc.gridx = 1;
        p.add(addBtn, gbc);

        addBtn.addActionListener(e -> {
            try {
                Organizer org = new Organizer(tfOrg.getText());
                LocalDate d = LocalDate.parse(tfDate.getText());
                int cap = Integer.parseInt(tfCap.getText());
                double price = Double.parseDouble(tfPrice.getText());

                Event ev = manager.addEvent(org, tfTitle.getText(), d, tfVenue.getText(), cap, price);
                refreshModels();
                JOptionPane.showMessageDialog(this, "Event added! ID=" + ev.getId());

                tabs.setSelectedIndex(0);
            } catch (Exception ex) {
                showError("Invalid input: " + ex.getMessage());
            }
        });

        return p;
    }

    private JPanel buildBookEventPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10,10,10,10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField tfName = new JTextField();
        JTextField tfSeats = new JTextField();

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        p.add(new JLabel("Select event from left"), gbc);

        gbc.gridwidth = 1; gbc.gridy = 1;
        p.add(new JLabel("Participant Name:"), gbc);
        gbc.gridx = 1; p.add(tfName, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        p.add(new JLabel("Seats:"), gbc);
        gbc.gridx = 1; p.add(tfSeats, gbc);

        JButton btnBook = new JButton("Book (simulate payment)");
        stylePrimaryButton(btnBook);
        gbc.gridx = 1; gbc.gridy = 3;
        p.add(btnBook, gbc);

        btnBook.addActionListener(e -> {
            int r = eventTable.getSelectedRow();
            if (r < 0) { showError("Select event."); return; }
            Event ev = eventTableModel.getEventAt(r);
            try {
                int seats = Integer.parseInt(tfSeats.getText());
                Participant pUser = new Participant(tfName.getText());
                Booking b = manager.bookEvent(pUser, ev.getId(), seats);
                refreshModels();
                showInfo("Booked! ID=" + b.getId());
                tabs.setSelectedIndex(0);
            } catch (Exception ex) {
                showError("Invalid input: " + ex.getMessage());
            }
        });

        return p;
    }

    private JPanel buildBookingsPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);

        bookingTable = new JTable(bookingTableModel);
        JScrollPane sp = new JScrollPane(bookingTable);
        p.add(sp, BorderLayout.CENTER);

        JButton cancel = new JButton("Cancel Booking");
        styleButton(cancel);
        cancel.addActionListener(e -> {
            int r = bookingTable.getSelectedRow();
            if (r < 0) { showError("Select booking."); return; }
            Booking b = bookingTableModel.getBookingAt(r);
            manager.cancelBooking(b.getId());
            refreshModels();
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        top.add(cancel);
        p.add(top, BorderLayout.NORTH);

        return p;
    }

    /* FIX 2: BLACK TEXT ON SMALL PRIMARY BUTTONS */
    private void stylePrimaryButton(JButton b) {
        b.setBackground(accent);
        b.setForeground(Color.BLACK);   // <-- FIXED
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(true);
        b.setBorder(BorderFactory.createEmptyBorder(8,12,8,12));
    }

    private void styleButton(JButton b) {
        b.setBackground(new Color(240,240,240));
        b.setForeground(Color.BLACK);  // ensure visibility
        b.setFont(normalFont);
        b.setBorder(BorderFactory.createLineBorder(Color.GRAY));
    }

    private Border createCardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200,200,200)),
                BorderFactory.createEmptyBorder(8,8,8,8)
        );
    }

    private JComponent wrapCard(JComponent inner) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(panelColor);
        p.setBorder(createCardBorder());
        p.add(inner, BorderLayout.CENTER);
        return p;
    }

    private void refreshModels() {
        eventTableModel.setEvents(new ArrayList<>(manager.getAllEvents()));
        bookingTableModel.setBookings(new ArrayList<>(manager.getAllBookings()));
    }

    private void showError(String s) { JOptionPane.showMessageDialog(this,s,"Error",JOptionPane.ERROR_MESSAGE); }
    private void showInfo(String s) { JOptionPane.showMessageDialog(this,s,"Info",JOptionPane.INFORMATION_MESSAGE); }

    /* MODELS */

    class EventTableModel extends AbstractTableModel {
        private final String[] cols = {"ID","Title","Date","Venue","Price","Booked/Cap"};
        private List<Event> data = new ArrayList<>();

        public void setEvents(List<Event> list) { data = list; fireTableDataChanged(); }
        public Event getEventAt(int r){ return data.get(r); }

        public int getRowCount(){ return data.size(); }
        public int getColumnCount(){ return cols.length; }
        public String getColumnName(int c){ return cols[c]; }

        public Object getValueAt(int r,int c){
            Event e = data.get(r);
            switch(c){
                case 0: return e.getId();
                case 1: return e.getTitle();
                case 2: return e.getDate();
                case 3: return e.getVenue();
                case 4: return e.getPrice();
                case 5: return e.getBooked()+"/"+e.getCapacity();
            }
            return "";
        }
    }

    class BookingTableModel extends AbstractTableModel {
        private final String[] cols = {"BID","Event","Title","User","Seats","Paid"};
        private List<Booking> data = new ArrayList<>();

        public void setBookings(List<Booking> list){ data=list; fireTableDataChanged(); }
        public Booking getBookingAt(int r){ return data.get(r); }

        public int getRowCount(){ return data.size(); }
        public int getColumnCount(){ return cols.length; }
        public String getColumnName(int c){ return cols[c]; }

        public Object getValueAt(int r,int c){
            Booking b = data.get(r);
            switch(c){
                case 0: return b.getId();
                case 1: return b.getEvent().getId();
                case 2: return b.getEvent().getTitle();
                case 3: return b.getParticipant().getName();
                case 4: return b.getSeats();
                case 5: return b.getAmount();
            }
            return "";
        }
    }

    public static void main(String[] args){
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored){}
            new OOPEMS().setVisible(true);
        });
    }
}
