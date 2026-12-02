
package dao;

import database.DatabaseConnection;
import model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

public class ProductDAO {

    // Get all products from database
    public ArrayList<Product> getAllProducts() {

        ArrayList<Product> products = new ArrayList<>();

        String sql = "SELECT * FROM products";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Product product = new Product(
                    resultSet.getInt("product_id"),
                    resultSet.getInt("seller_id"),
                    resultSet.getInt("category_id"),
                    resultSet.getString("name"),
                    resultSet.getBigDecimal("price"),
                    resultSet.getString("product_condition"),
                    resultSet.getBigDecimal("rating_avg"),
                    resultSet.getInt("rating_count"),
                    resultSet.getBigDecimal("vat_rate"),
                    resultSet.getInt("stock"),
                    resultSet.getBoolean("is_active"),
                    resultSet.getTimestamp("created_at")
                );

                products.add(product);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return products;
    }

    // Add a new product to database
    
public int addProduct(Product product) {

    String sql = "INSERT INTO products "
            + "(seller_id, category_id, name, price, "
            + "product_condition, vat_rate, stock, is_active) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(
                 sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {

        statement.setInt(1, product.getSellerId());
        statement.setInt(2, product.getCategoryId());
        statement.setString(3, product.getName());
        statement.setBigDecimal(4, product.getPrice());
        statement.setString(5, product.getProductCondition());
        statement.setBigDecimal(6, product.getVatRate());
        statement.setInt(7, product.getStock());
        statement.setBoolean(8, product.isActive());

        int rowsAffected = statement.executeUpdate();

        if (rowsAffected > 0) {
            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        }

        return -1;

    } catch (SQLException e) {
        e.printStackTrace();
        return -1;
    }
}

    public boolean updateProduct(Product product) {

    String sql = "UPDATE products SET "
            + "category_id = ?, "
            + "name = ?, "
            + "price = ?, "
            + "product_condition = ?, "
            + "vat_rate = ?, "
            + "stock = ?, "
            + "is_active = ? "
            + "WHERE product_id = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, product.getCategoryId());
        statement.setString(2, product.getName());
        statement.setBigDecimal(3, product.getPrice());
        statement.setString(4, product.getProductCondition());
        statement.setBigDecimal(5, product.getVatRate());
        statement.setInt(6, product.getStock());
        statement.setBoolean(7, product.isActive());
        statement.setInt(8, product.getProductId());

        int rowsAffected = statement.executeUpdate();

        return rowsAffected > 0;

    } catch (SQLException e) {
        e.printStackTrace();
        return false;
    }
}
// Delete a product from database
public boolean deleteProduct(int productId) {

    String sql = "DELETE FROM products WHERE product_id = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, productId);

        int rowsAffected = statement.executeUpdate();

        return rowsAffected > 0;

    } catch (SQLException e) {
        e.printStackTrace();
        return false;
    }
}

// Search products by name
public ArrayList<Product> searchProducts(String keyword) {

    ArrayList<Product> products = new ArrayList<>();

    String sql = "SELECT * FROM products WHERE name LIKE ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setString(1, "%" + keyword + "%");

        try (ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Product product = new Product(
                    resultSet.getInt("product_id"),
                    resultSet.getInt("seller_id"),
                    resultSet.getInt("category_id"),
                    resultSet.getString("name"),
                    resultSet.getBigDecimal("price"),
                    resultSet.getString("product_condition"),
                    resultSet.getBigDecimal("rating_avg"),
                    resultSet.getInt("rating_count"),
                    resultSet.getBigDecimal("vat_rate"),
                    resultSet.getInt("stock"),
                    resultSet.getBoolean("is_active"),
                    resultSet.getTimestamp("created_at")
                );

                products.add(product);
            }
        }

    } catch (SQLException e) {
        e.printStackTrace();
    }

    return products;
}

// Get products by category
public ArrayList<Product> getProductsByCategory(int categoryId) {

    ArrayList<Product> products = new ArrayList<>();

    String sql = "SELECT * FROM products WHERE category_id = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, categoryId);

        try (ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Product product = new Product(
                    resultSet.getInt("product_id"),
                    resultSet.getInt("seller_id"),
                    resultSet.getInt("category_id"),
                    resultSet.getString("name"),
                    resultSet.getBigDecimal("price"),
                    resultSet.getString("product_condition"),
                    resultSet.getBigDecimal("rating_avg"),
                    resultSet.getInt("rating_count"),
                    resultSet.getBigDecimal("vat_rate"),
                    resultSet.getInt("stock"),
                    resultSet.getBoolean("is_active"),
                    resultSet.getTimestamp("created_at")
                );

                products.add(product);
            }
        }

    } catch (SQLException e) {
        e.printStackTrace();
    }

    return products;
}

// Get products by seller
public ArrayList<Product> getProductsBySeller(int sellerId) {

    ArrayList<Product> products = new ArrayList<>();

    String sql = "SELECT * FROM products WHERE seller_id = ?";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql)) {

        statement.setInt(1, sellerId);

        try (ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Product product = new Product(
                    resultSet.getInt("product_id"),
                    resultSet.getInt("seller_id"),
                    resultSet.getInt("category_id"),
                    resultSet.getString("name"),
                    resultSet.getBigDecimal("price"),
                    resultSet.getString("product_condition"),
                    resultSet.getBigDecimal("rating_avg"),
                    resultSet.getInt("rating_count"),
                    resultSet.getBigDecimal("vat_rate"),
                    resultSet.getInt("stock"),
                    resultSet.getBoolean("is_active"),
                    resultSet.getTimestamp("created_at")
                );

                products.add(product);
            }
        }

    } catch (SQLException e) {
        e.printStackTrace();
    }

    return products;
}

}
