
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
    public boolean addProduct(Product product) {

        String sql = "INSERT INTO products "
                + "(seller_id, category_id, name, price, "
                + "product_condition, vat_rate, stock, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, product.getSellerId());
            statement.setInt(2, product.getCategoryId());
            statement.setString(3, product.getName());
            statement.setBigDecimal(4, product.getPrice());
            statement.setString(5, product.getProductCondition());
            statement.setBigDecimal(6, product.getVatRate());
            statement.setInt(7, product.getStock());
            statement.setBoolean(8, product.isActive());

            int rowsAffected = statement.executeUpdate();

            return rowsAffected > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}
