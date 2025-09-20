import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;  // Explicit import for JTextField.
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.ButtonGroup;
import javax.swing.table.DefaultTableModel;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Date;  // This is java.util.Date.
import java.util.TimerTask;

// Import the SQL package (we use specific classes from here).
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;

public class StockTradingSimulator extends JFrame {
    
    private JTabbedPane tabbedPane;
    private JPanel marketPanel, tradePanel, portfolioPanel;
    
    private JTable stockTable;
    private DefaultTableModel stockTableModel;
    private JLabel clockLabel, newsTickerLabel;
    
    private JComboBox<String> stockComboBox;
    private JRadioButton buyRadioButton, sellRadioButton;
    private ButtonGroup orderTypeGroup;
    private JTextField quantityField;
    private JButton placeOrderButton;
    private JLabel tradeMessageLabel;
    
    private JTable portfolioTable;
    private DefaultTableModel portfolioTableModel;
    private JTable orderHistoryTable;
    private DefaultTableModel orderHistoryTableModel;
    
    private List<Stock> marketStocks;
    
    // Use fully qualified java.util.Timer to avoid ambiguity with javax.swing.Timer.
    private java.util.Timer marketTimer, clockTimer, newsTimer;
    private Random random = new Random();
    
    private String[] newsMessages = {
        "Market opens higher amid positive earnings.",
        "Tech stocks rally strongly today!",
        "Global economic outlook improves.",
        "Investors eye upcoming Fed announcement.",
        "Energy sector experiences volatility.",
        "New breakthrough in AI technology shakes markets."
    };

    public StockTradingSimulator() {
        DatabaseHelper.initializeDatabase();
        marketStocks = DatabaseHelper.getStocks();
        if (marketStocks.isEmpty()) {
            // Insert default stock data using java.util.Date.
            DatabaseHelper.insertStock(new Stock("AAPL", "Apple Inc.", 150.00, new Date()));
            DatabaseHelper.insertStock(new Stock("GOOG", "Alphabet Inc.", 2800.00, new Date()));
            DatabaseHelper.insertStock(new Stock("AMZN", "Amazon.com Inc.", 3400.00, new Date()));
            DatabaseHelper.insertStock(new Stock("MSFT", "Microsoft Corporation", 300.00, new Date()));
            DatabaseHelper.insertStock(new Stock("TSLA", "Tesla Inc.", 700.00, new Date()));
            marketStocks = DatabaseHelper.getStocks();
        }
        initComponents();
        startTimers();
    }
    
    private void initComponents() {
        setTitle("Stock Trading Simulator");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        tabbedPane = new JTabbedPane();
        
        initMarketPanel();
        tabbedPane.addTab("Market", marketPanel);
        
        initTradePanel();
        tabbedPane.addTab("Trade", tradePanel);
        
        initPortfolioPanel();
        tabbedPane.addTab("Portfolio", portfolioPanel);
        
        add(tabbedPane, BorderLayout.CENTER);
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void initMarketPanel() {
        marketPanel = new JPanel(new BorderLayout());
        JPanel topPanel = new JPanel(new BorderLayout());
        clockLabel = new JLabel("", JLabel.LEFT);
        clockLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        newsTickerLabel = new JLabel("", JLabel.RIGHT);
        newsTickerLabel.setFont(new Font("SansSerif", Font.ITALIC, 14));
        topPanel.add(clockLabel, BorderLayout.WEST);
        topPanel.add(newsTickerLabel, BorderLayout.EAST);
        marketPanel.add(topPanel, BorderLayout.NORTH);
        
        String[] stockColumns = { "Symbol", "Name", "Price ($)", "Last Update" };
        stockTableModel = new DefaultTableModel(stockColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { 
                return false; 
            }
        };
        stockTable = new JTable(stockTableModel);
        stockTable.setFont(new Font("SansSerif", Font.PLAIN, 14));
        stockTable.setRowHeight(25);
        JScrollPane scrollPane = new JScrollPane(stockTable);
        marketPanel.add(scrollPane, BorderLayout.CENTER);
        
        refreshMarketTable();
    }
    
    private void initTradePanel() {
        tradePanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        JLabel stockLabel = new JLabel("Select Stock:");
        stockLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        gbc.gridx = 0; gbc.gridy = 0;
        tradePanel.add(stockLabel, gbc);
        
        stockComboBox = new JComboBox<>();
        for (Stock s : marketStocks) {
            stockComboBox.addItem(s.symbol);
        }
        gbc.gridx = 1; gbc.gridy = 0;
        tradePanel.add(stockComboBox, gbc);
        
        JLabel typeLabel = new JLabel("Order Type:");
        typeLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        gbc.gridx = 0; gbc.gridy = 1;
        tradePanel.add(typeLabel, gbc);
        
        buyRadioButton  = new JRadioButton("Buy", true);
        sellRadioButton = new JRadioButton("Sell");
        orderTypeGroup  = new ButtonGroup();
        orderTypeGroup.add(buyRadioButton);
        orderTypeGroup.add(sellRadioButton);
        JPanel radioPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        radioPanel.add(buyRadioButton);
        radioPanel.add(sellRadioButton);
        gbc.gridx = 1; gbc.gridy = 1;
        tradePanel.add(radioPanel, gbc);
        
        JLabel qtyLabel = new JLabel("Quantity:");
        qtyLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        gbc.gridx = 0; gbc.gridy = 2;
        tradePanel.add(qtyLabel, gbc);
        
        quantityField = new JTextField(10);
        gbc.gridx = 1; gbc.gridy = 2;
        tradePanel.add(quantityField, gbc);
        
        placeOrderButton = new JButton("Place Order");
        gbc.gridx = 0; gbc.gridy = 3;
        gbc.gridwidth = 2;
        tradePanel.add(placeOrderButton, gbc);
        
        tradeMessageLabel = new JLabel("", JLabel.CENTER);
        tradeMessageLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        gbc.gridx = 0; gbc.gridy = 4;
        gbc.gridwidth = 2;
        tradePanel.add(tradeMessageLabel, gbc);
        
        placeOrderButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                placeOrder();
            }
        });
    }
    
    private void initPortfolioPanel() {
        portfolioPanel = new JPanel(new BorderLayout());
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        
        JPanel portPanel = new JPanel(new BorderLayout());
        JLabel portLabel = new JLabel("Your Portfolio", JLabel.CENTER);
        portLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        portPanel.add(portLabel, BorderLayout.NORTH);
        
        String[] portColumns = { "Stock Symbol", "Shares Owned", "Avg. Price ($)" };
        portfolioTableModel = new DefaultTableModel(portColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { 
                return false; 
            }
        };
        portfolioTable = new JTable(portfolioTableModel);
        portfolioTable.setFont(new Font("SansSerif", Font.PLAIN, 14));
        portfolioTable.setRowHeight(25);
        JScrollPane portScrollPane = new JScrollPane(portfolioTable);
        portPanel.add(portScrollPane, BorderLayout.CENTER);
        
        JPanel orderPanel = new JPanel(new BorderLayout());
        JLabel orderLabel = new JLabel("Order History", JLabel.CENTER);
        orderLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        orderPanel.add(orderLabel, BorderLayout.NORTH);
        
        String[] orderColumns = { "Time", "Stock", "Type", "Quantity", "Price ($)" };
        orderHistoryTableModel = new DefaultTableModel(orderColumns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { 
                return false;
            }
        };
        orderHistoryTable = new JTable(orderHistoryTableModel);
        orderHistoryTable.setFont(new Font("SansSerif", Font.PLAIN, 14));
        orderHistoryTable.setRowHeight(25);
        JScrollPane orderScrollPane = new JScrollPane(orderHistoryTable);
        orderPanel.add(orderScrollPane, BorderLayout.CENTER);
        
        splitPane.setTopComponent(portPanel);
        splitPane.setBottomComponent(orderPanel);
        splitPane.setDividerLocation(250);
        portfolioPanel.add(splitPane, BorderLayout.CENTER);
        
        refreshPortfolioTable();
        refreshOrderHistoryTable();
    }
    
    private void startTimers() {
        marketTimer = new java.util.Timer();
        marketTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                updateMarketPrices();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        refreshMarketTable();
                    }
                });
            }
        }, 5000, 5000);
        
        clockTimer = new java.util.Timer();
        clockTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        updateClock();
                    }
                });
            }
        }, 0, 1000);
        
        newsTimer = new java.util.Timer();
        newsTimer.schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        updateNewsTicker();
                    }
                });
            }
        }, 0, 7000);
    }
    
    private void updateClock() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        clockLabel.setText("Current Time: " + sdf.format(new Date()));
    }
    
    private void updateNewsTicker() {
        int idx = random.nextInt(newsMessages.length);
        newsTickerLabel.setText("News: " + newsMessages[idx]);
    }
    
    // Simulate price fluctuations and update the database.
    private void updateMarketPrices() {
        for (Stock stock : marketStocks) {
            double changePercent = (random.nextDouble() * 4) - 2; // -2% to +2%
            double changeAmount = stock.price * changePercent / 100;
            stock.price += changeAmount;
            if (stock.price < 1) {
                stock.price = 1;
            }
            stock.lastUpdate = new Date();
            DatabaseHelper.updateStockPrice(stock.symbol, stock.price, stock.lastUpdate);
        }
        marketStocks = DatabaseHelper.getStocks();
    }
    
    private void refreshMarketTable() {
        stockTableModel.setRowCount(0);
        DecimalFormat df = new DecimalFormat("#.##");
        List<Stock> stocks = DatabaseHelper.getStocks();
        for (Stock s : stocks) {
            Object[] row = { s.symbol, s.name, df.format(s.price), new SimpleDateFormat("HH:mm:ss").format(s.lastUpdate) };
            stockTableModel.addRow(row);
        }
    }
    
    private void placeOrder() {
        String selectedStockSymbol = (String) stockComboBox.getSelectedItem();
        boolean isBuy = buyRadioButton.isSelected();
        String qtyText = quantityField.getText().trim();
        if (qtyText.isEmpty()) {
            tradeMessageLabel.setForeground(Color.RED);
            tradeMessageLabel.setText("Enter quantity.");
            return;
        }
        int quantity;
        try {
            quantity = Integer.parseInt(qtyText);
            if (quantity <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            tradeMessageLabel.setForeground(Color.RED);
            tradeMessageLabel.setText("Invalid quantity.");
            return;
        }
        
        Stock selectedStock = null;
        for (Stock s : marketStocks) {
            if (s.symbol.equals(selectedStockSymbol)) {
                selectedStock = s;
                break;
            }
        }
        if (selectedStock == null) {
            tradeMessageLabel.setForeground(Color.RED);
            tradeMessageLabel.setText("Stock not found.");
            return;
        }
        
        double currentPrice = selectedStock.price;
        Date orderTime = new Date();
        String orderType = isBuy ? "Buy" : "Sell";
        
        PortfolioEntry entry = DatabaseHelper.getPortfolioEntry(selectedStockSymbol);
        if (!isBuy) {
            if (entry == null || entry.shares < quantity) {
                tradeMessageLabel.setForeground(Color.RED);
                tradeMessageLabel.setText("Not enough shares to sell.");
                return;
            }
        }
        
        Order order = new Order(orderTime, selectedStockSymbol, orderType, quantity, currentPrice);
        DatabaseHelper.insertOrder(order);
        
        if (isBuy) {
            if (entry == null) {
                DatabaseHelper.updatePortfolio(selectedStockSymbol, quantity, currentPrice * quantity);
            } else {
                DatabaseHelper.updatePortfolio(selectedStockSymbol, entry.shares + quantity, entry.totalCost + currentPrice * quantity);
            }
        } else {
            int newShares = entry.shares - quantity;
            if (newShares == 0) {
                DatabaseHelper.updatePortfolio(selectedStockSymbol, 0, 0.0);
            } else {
                double avgPrice = entry.totalCost / entry.shares;
                DatabaseHelper.updatePortfolio(selectedStockSymbol, newShares, entry.totalCost - avgPrice * quantity);
            }
        }
        
        tradeMessageLabel.setForeground(new Color(0, 128, 0));
        tradeMessageLabel.setText(orderType + " order placed for " + quantity + " shares of " + selectedStockSymbol + ".");
        quantityField.setText("");
        refreshPortfolioTable();
        refreshOrderHistoryTable();
    }
    
    private void refreshPortfolioTable() {
        portfolioTableModel.setRowCount(0);
        DecimalFormat df = new DecimalFormat("#.##");
        List<PortfolioEntry> list = DatabaseHelper.getPortfolio();
        for (PortfolioEntry pe : list) {
            double avgPrice = pe.totalCost / pe.shares;
            Object[] row = { pe.stockSymbol, pe.shares, df.format(avgPrice) };
            portfolioTableModel.addRow(row);
        }
    }
    
    private void refreshOrderHistoryTable() {
        orderHistoryTableModel.setRowCount(0);
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        DecimalFormat df = new DecimalFormat("#.##");
        List<Order> orders = DatabaseHelper.getOrders();
        for (Order order : orders) {
            Object[] row = { sdf.format(order.orderTime), order.stockSymbol, order.orderType, order.quantity, df.format(order.price) };
            orderHistoryTableModel.addRow(row);
        }
    }
    
    // Inner classes for Stock, Order, and PortfolioEntry.
    public static class Stock {
        String symbol;
        String name;
        double price;
        Date lastUpdate;
        public Stock(String symbol, String name, double price, Date lastUpdate) {
            this.symbol = symbol;
            this.name = name;
            this.price = price;
            this.lastUpdate = lastUpdate;
        }
    }
    
    public static class Order {
        Date orderTime;
        String stockSymbol;
        String orderType;
        int quantity;
        double price;
        public Order(Date orderTime, String stockSymbol, String orderType, int quantity, double price) {
            this.orderTime = orderTime;
            this.stockSymbol = stockSymbol;
            this.orderType  = orderType;
            this.quantity   = quantity;
            this.price      = price;
        }
    }
    
    public static class PortfolioEntry {
        String stockSymbol;
        int shares;
        double totalCost;
        public PortfolioEntry(String stockSymbol, int shares, double totalCost) {
            this.stockSymbol = stockSymbol;
            this.shares = shares;
            this.totalCost = totalCost;
        }
    }
    
    // Static inner class for JDBC operations.
    public static class DatabaseHelper {
        private static final String DB_URL = "jdbc:mysql://localhost:3306/stocktrading?serverTimezone=UTC";
        private static final String DB_USER = "root";
        private static final String DB_PASSWORD = "password008@"; // Update with your MySQL password
        
        static {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
            }
        }
        
        public static void initializeDatabase() {
            try (Connection conn = getConnection();
                 Statement stmt = conn.createStatement()) {
                String createStocks = "CREATE TABLE IF NOT EXISTS stocks ("
                        + "symbol VARCHAR(10) PRIMARY KEY,"
                        + "name VARCHAR(100),"
                        + "price DOUBLE,"
                        + "last_update TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"
                        + ");";
                stmt.execute(createStocks);
                
                String createOrders = "CREATE TABLE IF NOT EXISTS orders ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY,"
                        + "order_time DATETIME,"
                        + "stock_symbol VARCHAR(10),"
                        + "order_type VARCHAR(10),"
                        + "quantity INT,"
                        + "price DOUBLE"
                        + ");";
                stmt.execute(createOrders);
                
                String createPortfolio = "CREATE TABLE IF NOT EXISTS portfolio ("
                        + "stock_symbol VARCHAR(10) PRIMARY KEY,"
                        + "shares INT,"
                        + "total_cost DOUBLE"
                        + ");";
                stmt.execute(createPortfolio);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        
        private static Connection getConnection() throws SQLException {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        }
        
        public static List<Stock> getStocks() {
            List<Stock> list = new ArrayList<>();
            try (Connection conn = getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT symbol, name, price, last_update FROM stocks")) {
                while (rs.next()) {
                    String symbol = rs.getString("symbol");
                    String name = rs.getString("name");
                    double price = rs.getDouble("price");
                    Date lastUpdate = rs.getTimestamp("last_update");
                    list.add(new Stock(symbol, name, price, lastUpdate));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return list;
        }
        
        public static void updateStockPrice(String symbol, double price, Date lastUpdate) {
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("UPDATE stocks SET price = ?, last_update = ? WHERE symbol = ?")) {
                pstmt.setDouble(1, price);
                pstmt.setTimestamp(2, new Timestamp(lastUpdate.getTime()));
                pstmt.setString(3, symbol);
                pstmt.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        
        public static void insertStock(Stock stock) {
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("INSERT INTO stocks (symbol, name, price, last_update) VALUES (?, ?, ?, ?)")) {
                pstmt.setString(1, stock.symbol);
                pstmt.setString(2, stock.name);
                pstmt.setDouble(3, stock.price);
                pstmt.setTimestamp(4, new Timestamp(stock.lastUpdate.getTime()));
                pstmt.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        
        public static void insertOrder(Order order) {
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("INSERT INTO orders (order_time, stock_symbol, order_type, quantity, price) VALUES (?, ?, ?, ?, ?)")) {
                pstmt.setTimestamp(1, new Timestamp(order.orderTime.getTime()));
                pstmt.setString(2, order.stockSymbol);
                pstmt.setString(3, order.orderType);
                pstmt.setInt(4, order.quantity);
                pstmt.setDouble(5, order.price);
                pstmt.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        
        public static List<Order> getOrders() {
            List<Order> list = new ArrayList<>();
            try (Connection conn = getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT order_time, stock_symbol, order_type, quantity, price FROM orders ORDER BY order_time")) {
                while (rs.next()) {
                    Date orderTime = rs.getTimestamp("order_time");
                    String stockSymbol = rs.getString("stock_symbol");
                    String orderType = rs.getString("order_type");
                    int quantity = rs.getInt("quantity");
                    double price = rs.getDouble("price");
                    list.add(new Order(orderTime, stockSymbol, orderType, quantity, price));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return list;
        }
        
        public static void updatePortfolio(String stockSymbol, int shares, double totalCost) {
            try (Connection conn = getConnection()) {
                PreparedStatement checkStmt = conn.prepareStatement("SELECT * FROM portfolio WHERE stock_symbol = ?");
                checkStmt.setString(1, stockSymbol);
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next()) {
                    PreparedStatement updateStmt = conn.prepareStatement("UPDATE portfolio SET shares = ?, total_cost = ? WHERE stock_symbol = ?");
                    updateStmt.setInt(1, shares);
                    updateStmt.setDouble(2, totalCost);
                    updateStmt.setString(3, stockSymbol);
                    updateStmt.executeUpdate();
                    updateStmt.close();
                } else {
                    PreparedStatement insertStmt = conn.prepareStatement("INSERT INTO portfolio (stock_symbol, shares, total_cost) VALUES (?, ?, ?)");
                    insertStmt.setString(1, stockSymbol);
                    insertStmt.setInt(2, shares);
                    insertStmt.setDouble(3, totalCost);
                    insertStmt.executeUpdate();
                    insertStmt.close();
                }
                rs.close();
                checkStmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        
        public static PortfolioEntry getPortfolioEntry(String stockSymbol) {
            try (Connection conn = getConnection();
                 PreparedStatement stmt = conn.prepareStatement("SELECT stock_symbol, shares, total_cost FROM portfolio WHERE stock_symbol = ?")) {
                stmt.setString(1, stockSymbol);
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    return new PortfolioEntry(rs.getString("stock_symbol"), rs.getInt("shares"), rs.getDouble("total_cost"));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return null;
        }
        
        public static List<PortfolioEntry> getPortfolio() {
            List<PortfolioEntry> list = new ArrayList<>();
            try (Connection conn = getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT stock_symbol, shares, total_cost FROM portfolio")) {
                while (rs.next()) {
                    String stockSymbol = rs.getString("stock_symbol");
                    int shares = rs.getInt("shares");
                    double totalCost = rs.getDouble("total_cost");
                    list.add(new PortfolioEntry(stockSymbol, shares, totalCost));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return list;
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new StockTradingSimulator();
            }
        });
    }
}
