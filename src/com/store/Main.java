package com.store;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

public class Main extends JFrame {
    private JTable productsTable;
    private DefaultTableModel tableModel;
    private JLabel statsLabel;
    private JComboBox<String> categoryFilter;

    public Main() {
        initializeHibernate();
        setupUI();
        loadProducts();
    }

    private void initializeHibernate() {
        try {
            // Inicializar Hibernate y probar conexión
            if (!HibernateUtil.testConnection()) {
                JOptionPane.showMessageDialog(this, 
                    "No se pudo conectar a la base de datos.\nVerifica que:\n" +
                    "1. MySQL esté ejecutándose\n" +
                    "2. La base de datos 'store_db' exista\n" +
                    "3. Las credenciales sean correctas", 
                    "Error de Conexión", 
                    JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            
            System.out.println("✅ Sistema inicializado con Hibernate");
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, 
                "Error al inicializar el sistema:\n" + e.getMessage(), 
                "Error de Inicialización", 
                JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
            System.exit(1);
        }
    }

    private void setupUI() {
        setTitle("🛍️ Tienda Segunda Mano - Sistema de Gestión de Inventario");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        // Panel principal
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(new Color(245, 245, 245));

        // Header
        mainPanel.add(createHeaderPanel(), BorderLayout.NORTH);
        
        // Centro con tabla y controles
        mainPanel.add(createCenterPanel(), BorderLayout.CENTER);
        
        // Panel de estadísticas
        mainPanel.add(createStatsPanel(), BorderLayout.SOUTH);

        setContentPane(mainPanel);
    }

    private JPanel createHeaderPanel() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(59, 89, 152));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        // Título
        JLabel titleLabel = new JLabel("GESTIÓN DE INVENTARIO");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel, BorderLayout.WEST);

        // Panel de botones
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        buttonPanel.setOpaque(false);

        addStyledButton(buttonPanel, "NUEVO PRODUCTO", new Color(46, 204, 113), e -> showAddProductDialog());
        addStyledButton(buttonPanel, "EDITAR", new Color(52, 152, 219), e -> editSelectedProduct());
        addStyledButton(buttonPanel, "ELIMINAR", new Color(231, 76, 60), e -> deleteSelectedProduct());
        addStyledButton(buttonPanel, "ACTUALIZAR", new Color(155, 89, 182), e -> refreshData());
        addStyledButton(buttonPanel, "GESTIONAR STOCK", new Color(241, 196, 15), e -> showStockManagementDialog());

        headerPanel.add(buttonPanel, BorderLayout.EAST);

        return headerPanel;
    }

    private void addStyledButton(JPanel panel, String text, Color color, ActionListener listener) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setBackground(color);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color.darker(), 2),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Efecto hover
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(color.brighter());
            }
            
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(color);
            }
        });
        
        button.addActionListener(listener);
        panel.add(button);
    }

    private JPanel createCenterPanel() {
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBackground(Color.WHITE);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Panel de filtros y búsqueda
        centerPanel.add(createFilterPanel(), BorderLayout.NORTH);

        // Tabla de productos
        String[] columnNames = {"ID", "Nombre", "Precio (€)", "Stock", "Categoría", "Descripción"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        productsTable = new JTable(tableModel);
        customizeTable();

        JScrollPane scrollPane = new JScrollPane(productsTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200)));
        centerPanel.add(scrollPane, BorderLayout.CENTER);

        return centerPanel;
    }

    private JPanel createFilterPanel() {
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        filterPanel.setBackground(Color.WHITE);

        // Filtro por categoría
        JLabel filterLabel = new JLabel("Filtrar por categoría:");
        filterLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));

        String[] categories = {"Todas", "Muebles", "Música", "Electrónica", "Ropa", "Decoración", 
                              "Libros", "Hogar", "Deportes", "Juguetes", "Joyería"};
        categoryFilter = new JComboBox<>(categories);
        categoryFilter.addActionListener(e -> filterByCategory());

        // Búsqueda
        JTextField searchField = new JTextField(20);
        searchField.putClientProperty("JTextField.placeholderText", "Buscar productos...");
        JButton searchButton = new JButton("🔍 Buscar");
        searchButton.addActionListener(e -> searchProducts(searchField.getText()));

        // Limpiar filtros
        JButton clearFilterButton = new JButton("🧹 Limpiar");
        clearFilterButton.addActionListener(e -> {
            categoryFilter.setSelectedIndex(0);
            searchField.setText("");
            loadProducts();
        });

        filterPanel.add(filterLabel);
        filterPanel.add(categoryFilter);
        filterPanel.add(new JLabel("Buscar:"));
        filterPanel.add(searchField);
        filterPanel.add(searchButton);
        filterPanel.add(clearFilterButton);

        return filterPanel;
    }

    private void customizeTable() {
        productsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productsTable.setRowHeight(30);
        productsTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        productsTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        productsTable.setShowGrid(true);
        productsTable.setGridColor(new Color(240, 240, 240));
        productsTable.setDefaultRenderer(Object.class, new CustomTableCellRenderer());
    }

    private JPanel createStatsPanel() {
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 10));
        statsPanel.setBackground(new Color(240, 240, 240));
        statsPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        statsLabel = new JLabel("Cargando estadísticas...");
        statsLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        statsLabel.setForeground(new Color(52, 73, 94));

        statsPanel.add(statsLabel);
        return statsPanel;
    }

    private void loadProducts() {
        try {
            // Primero limpiar productos inválidos
            HibernateUtil.cleanInvalidProducts();
            
            // Luego cargar solo productos válidos
            List<Product> products = HibernateUtil.getValidProducts();
            updateTable(products);
            updateStatistics(products);
        } catch (Exception e) {
            showError("Error al cargar productos: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void updateTable(List<Product> products) {
        tableModel.setRowCount(0);
        for (Product product : products) {
            Object[] row = {
                product.getId(),
                product.getName(),
                String.format("%.2f", product.getPrice()),
                product.getStock(),
                product.getCategory(),
                product.getDescription()
            };
            tableModel.addRow(row);
        }
    }

    private void updateStatistics(List<Product> products) {
        int totalProducts = products.size();
        long lowStock = products.stream().filter(p -> p.getStock() < 3).count();
        double totalValue = products.stream()
                .mapToDouble(p -> p.getPrice() * p.getStock())
                .sum();

        String stats = String.format(
            "Estadísticas: %d productos | %d con stock bajo | Valor total: %.2f€",
            totalProducts, lowStock, totalValue
        );
        statsLabel.setText(stats);
    }

    private void showAddProductDialog() {
        ProductDialog dialog = new ProductDialog(this, "Agregar Nuevo Producto", null);
        dialog.setVisible(true);
        if (dialog.isSuccess()) {
            loadProducts();
        }
    }

    private void editSelectedProduct() {
        int selectedRow = productsTable.getSelectedRow();
        if (selectedRow == -1) {
            showError("Por favor seleccione un producto para editar");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);
        try {
            Product product = HibernateUtil.getProductById(productId);
            if (product != null) {
                ProductDialog dialog = new ProductDialog(this, "Editar Producto", product);
                dialog.setVisible(true);
                if (dialog.isSuccess()) {
                    loadProducts();
                }
            } else {
                showError("Producto no encontrado");
            }
        } catch (Exception e) {
            showError("Error al obtener producto: " + e.getMessage());
        }
    }

    private void deleteSelectedProduct() {
        int selectedRow = productsTable.getSelectedRow();
        if (selectedRow == -1) {
            showError("Por favor seleccione un producto para eliminar");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);
        String productName = (String) tableModel.getValueAt(selectedRow, 1);

        int confirm = JOptionPane.showConfirmDialog(this,
            "¿Está seguro de que desea eliminar el producto:\n\"" + productName + "\"?",
            "Confirmar Eliminación",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                boolean deleted = HibernateUtil.deleteProduct(productId);
                if (deleted) {
                    loadProducts();
                    JOptionPane.showMessageDialog(this, "Producto eliminado exitosamente!", "Éxito", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    showError("No se pudo eliminar el producto");
                }
            } catch (Exception e) {
                showError("Error al eliminar producto: " + e.getMessage());
            }
        }
    }

    private void showStockManagementDialog() {
        int selectedRow = productsTable.getSelectedRow();
        if (selectedRow == -1) {
            showError("Por favor seleccione un producto para gestionar stock");
            return;
        }

        int productId = (int) tableModel.getValueAt(selectedRow, 0);
        String productName = (String) tableModel.getValueAt(selectedRow, 1);
        int currentStock = (int) tableModel.getValueAt(selectedRow, 3);

        StockDialog dialog = new StockDialog(this, productName, productId, currentStock);
        dialog.setVisible(true);
        if (dialog.isSuccess()) {
            loadProducts();
        }
    }

    private void filterByCategory() {
        String selectedCategory = (String) categoryFilter.getSelectedItem();
        if ("Todas".equals(selectedCategory)) {
            loadProducts();
        } else {
            try {
                List<Product> allProducts = HibernateUtil.getAllProducts();
                List<Product> filteredProducts = allProducts.stream()
                    .filter(p -> p.getCategory().equals(selectedCategory))
                    .toList();
                updateTable(filteredProducts);
                updateStatistics(filteredProducts);
            } catch (Exception e) {
                showError("Error al filtrar productos: " + e.getMessage());
            }
        }
    }

    private void searchProducts(String searchText) {
        if (searchText == null || searchText.trim().isEmpty()) {
            loadProducts();
            return;
        }

        try {
            List<Product> allProducts = HibernateUtil.getAllProducts();
            List<Product> filteredProducts = allProducts.stream()
                .filter(p -> p.getName().toLowerCase().contains(searchText.toLowerCase()) ||
                           p.getDescription().toLowerCase().contains(searchText.toLowerCase()) ||
                           p.getCategory().toLowerCase().contains(searchText.toLowerCase()))
                .toList();
            updateTable(filteredProducts);
            updateStatistics(filteredProducts);
        } catch (Exception e) {
            showError("Error al buscar productos: " + e.getMessage());
        }
    }

    private void refreshData() {
        loadProducts();
        JOptionPane.showMessageDialog(this, "Datos actualizados", "Información", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // Diálogo para gestión de productos
    private class ProductDialog extends JDialog {
        private boolean success = false;
        private Product product;
        private JTextField nameField;
        private JTextField priceField;
        private JTextField stockField;
        private JComboBox<String> categoryCombo;
        private JTextArea descriptionArea;
        
        public ProductDialog(JFrame parent, String title, Product existingProduct) {
            super(parent, title, true);
            this.product = existingProduct;
            initializeDialog();
        }
        
        private void initializeDialog() {
            setSize(500, 400);
            setLocationRelativeTo(getParent());
            setLayout(new BorderLayout(10, 10));

            JPanel formPanel = createFormPanel();
            JPanel buttonPanel = createButtonPanel();

            add(formPanel, BorderLayout.CENTER);
            add(buttonPanel, BorderLayout.SOUTH);
        }
        
        private JPanel createFormPanel() {
            JPanel formPanel = new JPanel(new GridLayout(6, 2, 10, 10));
            formPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

            nameField = new JTextField();
            priceField = new JTextField();
            stockField = new JTextField();
            categoryCombo = new JComboBox<>(new String[]{
                "Muebles", "Música", "Electrónica", "Ropa", "Decoración", 
                "Libros", "Hogar", "Deportes", "Juguetes", "Joyería"
            });
            descriptionArea = new JTextArea(3, 20);

            // Rellenar datos si es edición
            if (product != null) {
                nameField.setText(product.getName());
                priceField.setText(String.valueOf(product.getPrice()));
                stockField.setText(String.valueOf(product.getStock()));
                categoryCombo.setSelectedItem(product.getCategory());
                descriptionArea.setText(product.getDescription());
            }

            formPanel.add(new JLabel("Nombre:*"));
            formPanel.add(nameField);
            formPanel.add(new JLabel("Precio (€):*"));
            formPanel.add(priceField);
            formPanel.add(new JLabel("Stock:*"));
            formPanel.add(stockField);
            formPanel.add(new JLabel("Categoría:*"));
            formPanel.add(categoryCombo);
            formPanel.add(new JLabel("Descripción:*"));
            formPanel.add(new JScrollPane(descriptionArea));

            return formPanel;
        }
        
        private JPanel createButtonPanel() {
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton saveButton = new JButton("💾 Guardar");
            JButton cancelButton = new JButton("❌ Cancelar");

            saveButton.addActionListener(e -> saveProduct());
            cancelButton.addActionListener(e -> dispose());

            buttonPanel.add(saveButton);
            buttonPanel.add(cancelButton);
            
            return buttonPanel;
        }
        
        private void saveProduct() {
            try {
                // Validar campos vacíos
                if (nameField.getText().trim().isEmpty()) {
                    throw new InvalidProductException("El nombre del producto no puede estar vacío");
                }
                if (priceField.getText().trim().isEmpty()) {
                    throw new InvalidProductException("El precio no puede estar vacío");
                }
                if (stockField.getText().trim().isEmpty()) {
                    throw new InvalidProductException("El stock no puede estar vacío");
                }
                if (descriptionArea.getText().trim().isEmpty()) {
                    throw new InvalidProductException("La descripción no puede estar vacía");
                }

                // Convertir y validar tipos de datos
                double price;
                int stock;
                
                try {
                    price = Double.parseDouble(priceField.getText());
                } catch (NumberFormatException e) {
                    throw new InvalidProductException("El precio debe ser un número válido");
                }
                
                try {
                    stock = Integer.parseInt(stockField.getText());
                } catch (NumberFormatException e) {
                    throw new InvalidProductException("El stock debe ser un número entero válido");
                }

                // Crear o actualizar producto
                if (product == null) {
                    // Nuevo producto
                    Product newProduct = new Product(
                        nameField.getText().trim(),
                        price,
                        stock,
                        (String) categoryCombo.getSelectedItem(),
                        descriptionArea.getText().trim()
                    );
                    HibernateUtil.addProduct(newProduct);
                } else {
                    // Producto existente
                    product.setName(nameField.getText().trim());
                    product.setPrice(price);
                    product.setStock(stock);
                    product.setCategory((String) categoryCombo.getSelectedItem());
                    product.setDescription(descriptionArea.getText().trim());
                    HibernateUtil.updateProduct(product);
                }
                
                success = true;
                dispose();
                JOptionPane.showMessageDialog(ProductDialog.this, 
                    "Producto guardado exitosamente!", 
                    "Éxito", 
                    JOptionPane.INFORMATION_MESSAGE);
                    
            } catch (InvalidProductException ex) {
                showError(ex.getMessage());
            } catch (NumberFormatException ex) {
                showError("Por favor ingrese valores numéricos válidos");
            } catch (Exception ex) {
                showError("Error al guardar producto: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
        
        public boolean isSuccess() { return success; }
    }

    // Diálogo para gestión de stock
    private class StockDialog extends JDialog {
        private boolean success = false;
        private int productId;
        private int currentStock;
        private JComboBox<String> actionCombo;
        private JTextField quantityField;
        
        public StockDialog(JFrame parent, String productName, int productId, int currentStock) {
            super(parent, "Gestión de Stock - " + productName, true);
            this.productId = productId;
            this.currentStock = currentStock;
            initializeDialog();
        }
        
        private void initializeDialog() {
            setSize(400, 250);
            setLocationRelativeTo(getParent());
            setLayout(new BorderLayout(10, 10));

            JPanel formPanel = createFormPanel();
            JPanel buttonPanel = createButtonPanel();

            add(formPanel, BorderLayout.CENTER);
            add(buttonPanel, BorderLayout.SOUTH);
        }
        
        private JPanel createFormPanel() {
            JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
            formPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

            JLabel currentStockLabel = new JLabel("Stock actual:");
            JLabel currentStockValue = new JLabel(String.valueOf(currentStock));
            currentStockValue.setFont(new Font("Segoe UI", Font.BOLD, 14));

            JLabel actionLabel = new JLabel("Acción:");
            actionCombo = new JComboBox<>(new String[]{
                "Añadir stock", "Reducir stock", "Establecer stock"
            });
            
            JLabel quantityLabel = new JLabel("Cantidad:");
            quantityField = new JTextField();

            formPanel.add(currentStockLabel);
            formPanel.add(currentStockValue);
            formPanel.add(actionLabel);
            formPanel.add(actionCombo);
            formPanel.add(quantityLabel);
            formPanel.add(quantityField);
            formPanel.add(new JLabel());
            formPanel.add(new JLabel());

            return formPanel;
        }
        
        private JPanel createButtonPanel() {
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton applyButton = new JButton("✅ Aplicar");
            JButton cancelButton = new JButton("❌ Cancelar");

            applyButton.addActionListener(e -> updateStock());
            cancelButton.addActionListener(e -> dispose());

            buttonPanel.add(applyButton);
            buttonPanel.add(cancelButton);
            
            return buttonPanel;
        }
        
        private void updateStock() {
            try {
                // Validar cantidad
                if (quantityField.getText().trim().isEmpty()) {
                    throw new InvalidProductException("❌ La cantidad no puede estar vacía");
                }

                int quantity;
                try {
                    quantity = Integer.parseInt(quantityField.getText());
                } catch (NumberFormatException e) {
                    throw new InvalidProductException("❌ La cantidad debe ser un número entero válido");
                }

                String action = (String) actionCombo.getSelectedItem();
                
                switch (action) {
                    case "Añadir stock":
                        if (quantity <= 0) {
                            throw new InvalidProductException("❌ La cantidad a añadir debe ser mayor a 0");
                        }
                        HibernateUtil.addToStock(productId, quantity);
                        break;
                    case "Reducir stock":
                        if (quantity <= 0) {
                            throw new InvalidProductException("❌ La cantidad a reducir debe ser mayor a 0");
                        }
                        HibernateUtil.addToStock(productId, -quantity);
                        break;
                    case "Establecer stock":
                        if (quantity < 0) {
                            throw new InvalidProductException("❌ El stock no puede ser negativo");
                        }
                        HibernateUtil.updateStock(productId, quantity);
                        break;
                }
                
                success = true;
                dispose();
                JOptionPane.showMessageDialog(StockDialog.this, 
                    "✅ Stock actualizado exitosamente!", 
                    "Éxito", 
                    JOptionPane.INFORMATION_MESSAGE);
                    
            } catch (InvalidProductException ex) {
                showError(ex.getMessage());
            } catch (NumberFormatException ex) {
                showError("❌ Por favor ingrese una cantidad válida");
            } catch (Exception ex) {
                showError("❌ Error al actualizar stock: " + ex.getMessage());
                ex.printStackTrace();
            }
        }
        
        public boolean isSuccess() { return success; }
    }

    // Renderer personalizado para la tabla
    private static class CustomTableCellRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 248, 248));
            }
            
            // Resaltar stock bajo
            if (column == 3 && value instanceof Integer) {
                int stock = (Integer) value;
                if (stock < 3) {
                    c.setBackground(new Color(255, 230, 230));
                    c.setForeground(Color.RED);
                    setFont(getFont().deriveFont(Font.BOLD));
                } else if (stock < 10) {
                    c.setBackground(new Color(255, 255, 200));
                    c.setForeground(new Color(153, 102, 0));
                } else {
                    c.setBackground(new Color(230, 255, 230));
                    c.setForeground(Color.BLACK);
                }
            } else {
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 248, 248));
                }
                c.setForeground(Color.BLACK);
            }

            // Alinear contenido
            setHorizontalAlignment(column == 0 || column == 2 || column == 3 ? JLabel.RIGHT : JLabel.LEFT);

            return c;
        }
    }

    @Override
    public void dispose() {
        HibernateUtil.shutdown();
        super.dispose();
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            UIManager.put("Table.selectionBackground", new Color(52, 152, 219));
            UIManager.put("Table.selectionForeground", Color.WHITE);
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(() -> {
            new Main().setVisible(true);
        });
    }
}