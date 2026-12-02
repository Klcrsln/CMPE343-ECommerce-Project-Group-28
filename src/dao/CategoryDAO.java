package dao;

import database.DatabaseConnection;
import model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

public class CategoryDAO {

    public ArrayList<Category> getAllCategories() {

    ArrayList<Category> categories = new ArrayList<>();

    String sql = "SELECT * FROM categories";

    try (Connection connection = DatabaseConnection.getConnection();
         PreparedStatement statement = connection.prepareStatement(sql);
         ResultSet resultSet = statement.executeQuery()) {

        while (resultSet.next()) {

            Category category = new Category(
                resultSet.getInt("category_id"),
                resultSet.getString("category_name")
            );

            categories.add(category);
        }

    } catch (SQLException e) {
        e.printStackTrace();
    }

    return categories;
}

}