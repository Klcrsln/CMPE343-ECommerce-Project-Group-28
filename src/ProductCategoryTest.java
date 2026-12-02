
import dao.ProductDAO;
import dao.CategoryDAO;
import model.Product;
import model.Category;

import java.math.BigDecimal;
import java.util.ArrayList;

public class ProductCategoryTest {

    public static void main(String[] args) {

        ProductDAO productDAO = new ProductDAO();
        CategoryDAO categoryDAO = new CategoryDAO();

        // Get all products
        ArrayList<Product> products = productDAO.getAllProducts();

        System.out.println("Total Products: " + products.size());

        // Get all categories
        ArrayList<Category> categories = categoryDAO.getAllCategories();

        System.out.println("\nCategories:");

        for (Category category : categories) {
            System.out.println(category.getCategoryName());
        }

        // Create a test product
        Product newProduct = new Product(
            0,
            2,
            3,
            "Test Product",
            new BigDecimal("250.00"),
            "NEW",
            BigDecimal.ZERO,
            0,
            new BigDecimal("20.00"),
            10,
            true,
            null
        );

        // Add the product to database
        boolean added = productDAO.addProduct(newProduct);

        if (added) {
            System.out.println("\nProduct added successfully!");
        } else {
            System.out.println("\nProduct could not be added!");
        }

        // Check the new product count
        products = productDAO.getAllProducts();

        System.out.println("Updated Product Count: " + products.size());

        Product productToUpdate = products.get(0);

productToUpdate.setName("Updated Test Product");
productToUpdate.setPrice(new BigDecimal("350.00"));
productToUpdate.setStock(20);

boolean updated = productDAO.updateProduct(productToUpdate);

if (updated) {
    System.out.println("\nProduct updated successfully!");
} else {
    System.out.println("\nProduct could not be updated!");
}

// Test delete product
ArrayList<Product> currentProducts = productDAO.getAllProducts();

Product testProduct = null;

for (Product product : currentProducts) {
    if (product.getName().equals("Test Product")) {
        testProduct = product;
        break;
    }
}

if (testProduct != null) {
    boolean deleted = productDAO.deleteProduct(testProduct.getProductId());

    if (deleted) {
        System.out.println("\nTest Product deleted successfully!");
    } else {
        System.out.println("\nTest Product could not be deleted!");
    }
} else {
    System.out.println("\nTest Product not found!");
}

// Test product search
ArrayList<Product> searchResults = productDAO.searchProducts("Laptop");

System.out.println("\nSearch Results for Laptop:");

for (Product product : searchResults) {
    System.out.println(
        product.getName() + " - " + product.getPrice() + " TL"
    );
}

System.out.println("Found Products: " + searchResults.size());
   
// Test products by category
ArrayList<Product> categoryProducts =
        productDAO.getProductsByCategory(1);

System.out.println("\nElectronics Products:");

for (Product product : categoryProducts) {
    System.out.println(
        product.getName() + " - " + product.getPrice() + " TL"
    );
}

System.out.println("Products in Category: " + categoryProducts.size());
    
// Test products by seller
ArrayList<Product> sellerProducts =
        productDAO.getProductsBySeller(2);

System.out.println("\nSeller Products:");

for (Product product : sellerProducts) {
    System.out.println(
        product.getName() + " - " + product.getPrice() + " TL"
    );
}

System.out.println("Products by Seller: " + sellerProducts.size());
    }
}
