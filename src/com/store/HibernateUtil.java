package com.store;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.hibernate.query.Query;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Set;
import jakarta.validation.ConstraintViolation;

public class HibernateUtil {
    private static SessionFactory sessionFactory;
    private static Validator validator;

    static {
        try {
            Configuration configuration = new Configuration();
            
            // Configuración de la base de datos
            configuration.setProperty("hibernate.connection.driver_class", "com.mysql.cj.jdbc.Driver");
            configuration.setProperty("hibernate.connection.url", "jdbc:mysql://localhost:3306/store_db");
            configuration.setProperty("hibernate.connection.username", "root");
            configuration.setProperty("hibernate.connection.password", "Movistar04");
            
            // Configuración de Hibernate
            configuration.setProperty("hibernate.dialect", "org.hibernate.dialect.MySQLDialect");
            configuration.setProperty("hibernate.show_sql", "true");
            configuration.setProperty("hibernate.format_sql", "true");
            configuration.setProperty("hibernate.hbm2ddl.auto", "update");
            configuration.setProperty("hibernate.connection.pool_size", "10");
            configuration.setProperty("hibernate.validator.apply_to_ddl", "true");
            configuration.setProperty("hibernate.validator.autoregister_listeners", "true");
            
            configuration.addAnnotatedClass(Product.class);
            
            // Construir SessionFactory
            sessionFactory = configuration.buildSessionFactory();
            
            // INICIALIZAR VALIDADOR BEAN VALIDATION
            try (ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory()) {
                validator = validatorFactory.getValidator();
            }
            
            System.out.println("✅ Hibernate configurado correctamente con validación");
            
        } catch (Throwable ex) {
            System.err.println("❌ Error inicializando SessionFactory: " + ex);
            ex.printStackTrace();
            throw new ExceptionInInitializerError(ex);
        }
    } 

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            throw new IllegalStateException("SessionFactory no ha sido inicializada");
        }
        return sessionFactory;
    }

    public static Validator getValidator() {
        return validator;
    }

    public static Session openSession() {
        return getSessionFactory().openSession();
    }

    // MÉTODO PARA VALIDAR PRODUCTO CON BEAN VALIDATION - MEJORADO
    public static void validateProduct(Product product) throws InvalidProductException {
        // PRIMERO VALIDACIONES MANUALES CRÍTICAS
        if (product.getPrice() < 0) {
            throw new InvalidProductException(" El precio no puede ser negativo");
        }
        if (product.getStock() < 0) {
            throw new InvalidProductException(" El stock no puede ser negativo");
        }
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new InvalidProductException(" El nombre del producto no puede estar vacío");
        }
        
        // LUEGO VALIDACIÓN BEAN VALIDATION
        Set<ConstraintViolation<Product>> violations = validator.validate(product);
        
        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ConstraintViolation<Product> violation : violations) {
                sb.append("❌ ").append(violation.getMessage()).append("\n");
            }
            throw new InvalidProductException(sb.toString().trim());
        }
        
        // FINALMENTE VALIDACIÓN MANUAL ADICIONAL
        ProductValidator.validate(product);
    }

    // Métodos CRUD para Product (ACTUALIZADOS CON VALIDACIÓN MEJORADA)
    public static void addProduct(Product product) throws Exception {
        // VALIDAR ANTES DE GUARDAR
        validateProduct(product);
        
        Transaction transaction = null;
        try (Session session = openSession()) {
            transaction = session.beginTransaction();
            session.persist(product);
            transaction.commit();
            System.out.println(" Producto agregado exitosamente: " + product.getName());
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println(" Error agregando producto: " + e.getMessage());
            throw e;
        }
    }

    public static void updateProduct(Product product) throws Exception {
        // VALIDAR ANTES DE ACTUALIZAR
        validateProduct(product);
        
        Transaction transaction = null;
        try (Session session = openSession()) {
            transaction = session.beginTransaction();
            session.merge(product);
            transaction.commit();
            System.out.println(" Producto actualizado exitosamente: " + product.getName());
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println(" Error actualizando producto: " + e.getMessage());
            throw e;
        }
    }

    public static boolean deleteProduct(int productId) throws Exception {
        Transaction transaction = null;
        try (Session session = openSession()) {
            transaction = session.beginTransaction();
            Product product = session.get(Product.class, productId);
            if (product != null) {
                session.remove(product);
                transaction.commit();
                System.out.println(" Producto eliminado exitosamente ID: " + productId);
                return true;
            }
            return false;
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println(" Error eliminando producto: " + e.getMessage());
            throw e;
        }
    }

    public static Product getProductById(int productId) throws Exception {
        try (Session session = openSession()) {
            return session.get(Product.class, productId);
        }
    }

    @SuppressWarnings("unchecked")
    public static List<Product> getAllProducts() throws Exception {
        try (Session session = openSession()) {
            Query<Product> query = session.createQuery("FROM Product WHERE price >= 0 AND stock >= 0", Product.class);
            return query.list();
        }
    }

    // MÉTODO MEJORADO PARA GESTIÓN DE STOCK
    public static void addToStock(int productId, int quantity) throws Exception {
        if (quantity == 0) {
            throw new InvalidProductException(" La cantidad no puede ser cero");
        }
        
        Transaction transaction = null;
        try (Session session = openSession()) {
            transaction = session.beginTransaction();
            Product product = session.get(Product.class, productId);
            if (product != null) {
                int newStock;
                if (quantity > 0) {
                    newStock = product.getStock() + quantity;
                } else {
                    // Verificar que no quede stock negativo al reducir
                    int reduction = -quantity;
                    if (product.getStock() < reduction) {
                        throw new InvalidProductException(
                            " No hay suficiente stock. Stock actual: " + product.getStock() + 
                            ", intentas reducir: " + reduction
                        );
                    }
                    newStock = product.getStock() - reduction;
                }
                
                // Validar que el nuevo stock no sea negativo
                if (newStock < 0) {
                    throw new InvalidProductException("❌ El stock resultante no puede ser negativo: " + newStock);
                }
                
                product.setStock(newStock);
                
                // VALIDAR DESPUÉS DE MODIFICAR STOCK
                validateProduct(product);
                
                session.merge(product);
                transaction.commit();
                System.out.println(" Stock actualizado. Producto: " + product.getName() + ", Nuevo stock: " + newStock);
            } else {
                throw new InvalidProductException(" Producto no encontrado");
            }
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println(" Error actualizando stock: " + e.getMessage());
            throw e;
        }
    }

    public static void updateStock(int productId, int newStock) throws Exception {
        // Validar inmediatamente que el nuevo stock no sea negativo
        if (newStock < 0) {
            throw new InvalidProductException(" El stock no puede ser negativo: " + newStock);
        }
        
        Transaction transaction = null;
        try (Session session = openSession()) {
            transaction = session.beginTransaction();
            Product product = session.get(Product.class, productId);
            if (product != null) {
                product.setStock(newStock);
                
                // VALIDAR DESPUÉS DE MODIFICAR STOCK
                validateProduct(product);
                
                session.merge(product);
                transaction.commit();
                System.out.println(" Stock establecido. Producto: " + product.getName() + ", Stock: " + newStock);
            } else {
                throw new InvalidProductException(" Producto no encontrado");
            }
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println(" Error estableciendo stock: " + e.getMessage());
            throw e;
        }
    }

    // MÉTODO NUEVO: OBTENER SOLO PRODUCTOS VÁLIDOS
    @SuppressWarnings("unchecked")
    public static List<Product> getValidProducts() throws Exception {
        try (Session session = openSession()) {
            Query<Product> query = session.createQuery(
                "FROM Product WHERE price >= 0 AND stock >= 0 ORDER BY name", Product.class);
            return query.list();
        }
    }

    // MÉTODO NUEVO: LIMPIAR PRODUCTOS INVÁLIDOS
    public static int cleanInvalidProducts() throws Exception {
        Transaction transaction = null;
        int deletedCount = 0;
        try (Session session = openSession()) {
            transaction = session.beginTransaction();
            
            // Eliminar productos con precio negativo o stock negativo
            Query<?> query = session.createQuery(
                "DELETE FROM Product WHERE price < 0 OR stock < 0");
            deletedCount = query.executeUpdate();
            
            transaction.commit();
            if (deletedCount > 0) {
                System.out.println(" Productos inválidos eliminados: " + deletedCount);
            }
            return deletedCount;
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println(" Error limpiando productos inválidos: " + e.getMessage());
            throw e;
        }
    }

    // Método para probar la conexión
    public static boolean testConnection() {
        try (Session session = openSession()) {
            session.createQuery("FROM Product", Product.class).setMaxResults(1).list();
            System.out.println(" Conexión a la base de datos exitosa");
            return true;
        } catch (Exception e) {
            System.err.println(" Error de conexión: " + e.getMessage());
            return false;
        }
    }

    public static void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            try {
                sessionFactory.close();
                System.out.println(" SessionFactory cerrado correctamente");
            } catch (Exception e) {
                System.err.println(" Error cerrando SessionFactory: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}