package com.store;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "name", nullable = false, length = 100)
    @NotBlank(message = "El nombre del producto no puede estar vacío")
    @Size(max = 100, message = "El nombre no puede exceder 100 caracteres")
    private String name;

    @Column(name = "price", nullable = false)
    @Min(value = 0, message = "El precio no puede ser negativo")
    private double price;

    @Column(name = "stock", nullable = false)
    @Min(value = 0, message = "El stock no puede ser negativo")
    private int stock;

    @Column(name = "category", nullable = false)
    @NotBlank(message = "La categoría del producto no puede estar vacía")
    private String category;

    @Column(name = "description", length = 500)
    @NotBlank(message = "La descripción no puede estar vacía")
    @Size(max = 500, message = "La descripción no puede exceder 500 caracteres")
    private String description;

    // Constructor por defecto (requerido por Hibernate)
    public Product() {}

    // Constructor sin id (para nuevos productos)
    public Product(String name, double price, int stock, String category, String description) 
            throws InvalidProductException {
        setName(name);
        setPrice(price);
        setStock(stock);
        setCategory(category);
        setDescription(description);
    }

    // Constructor completo (para productos existentes)
    public Product(int id, String name, double price, int stock, String category, String description) 
            throws InvalidProductException {
        this.id = id;
        setName(name);
        setPrice(price);
        setStock(stock);
        setCategory(category);
        setDescription(description);
    }

    // Getters y Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) throws InvalidProductException {
        ProductValidator.validateName(name);
        this.name = name;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) throws InvalidProductException {
        ProductValidator.validatePrice(price);
        this.price = price;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) throws InvalidProductException {
        ProductValidator.validateStock(stock);
        this.stock = stock;
    }
    
    /**
     * Añade stock de manera segura
     */
    public void addStock(int quantity) throws InvalidProductException {
        ProductValidator.validateStockUpdate(this.stock, quantity);
        this.stock += quantity;
    }
    
    /**
     * Reduce stock de manera segura
     */
    public void reduceStock(int quantity) throws InvalidProductException {
        ProductValidator.validateStockUpdate(this.stock, -quantity);
        this.stock -= quantity;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) throws InvalidProductException {
        ProductValidator.validateCategory(category);
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) throws InvalidProductException {
        ProductValidator.validateDescription(description);
        this.description = description;
    }

    @Override
    public String toString() {
        return String.format("Product{id=%d, name='%s', price=%.2f, stock=%d, category='%s', description='%s'}",
                id, name, price, stock, category, description);
    }
}