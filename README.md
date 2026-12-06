# HepsiTrend — Terminal-Based E-Commerce Application (Group 28)

## Group Members

- **Ada Kılıçarslan** — Project Integration, Database Setup and Terminal Interface
- **Ramazan Eray Yanlı** — User Management, Registration and Login, Seller Applications, Admin Review, Account Settings and Undo
- **Yunus Nadir Korkut** — Shopping Cart, Checkout, Orders, Coupons, Lucky Wheel and Reports
- **İrem Nur Karahan** — Product Management, Search and Filtering, Product Ratings, Model Documentation and Terminal UI Improvements

In our project, we created HepsiTrend, a terminal-based online shopping application using OOP and MySQL. This project includes seller and customer roles, cash on delivery, product ratings and reporting.

## Project Integration

In this project, the product catalogue, shopping cart, orders and payment, coupon features and ratings are integrated into one console application (Main → Menu → Service → DAO → MySQL).

When the application starts, Main opens the terminal and the sign-in screen. DatabaseInitializer checks the database connection. After the user logs in using AuthService and UserDAO, the RoleMenu component uses polymorphic methods to present a menu specific to the user's role. For example, customers can search for products and add them to their cart through ProductMenu, view the total cost and current stock in CartMenu, finalize an order via CheckoutMenu using a cash-on-delivery option, and redeem any earned spin-the-wheel rewards through CouponMenu.

## Database Setup

The application connects to the `ecommerce_db` database on the local MySQL server via Java Database Connectivity, using the `src/database/DatabaseConnection.java` file with the credentials required for the course (`myuser@localhost` / `1234`).

The `database/ecommerce_db.sql` file sets up all the tables (`users`, `categories`, `products`, `cart_items`, `orders`, `order_items`, `coupons`, `user_coupons`, `ratings`, `admin_actions`) along with demo data. The `database/ecommerce_db_dump.sql` file contains an exported MySQL schema.

## Build and Run

The project is compiled using `javac` into the `out/` folder. The required library files (`mysql-connector-j-8.4.0.jar`, `bcrypt-0.10.2.jar`, `bytes-1.5.0.jar`) are located in the `lib/` folder. After setting up the database, the commands for running the project from the project root directory are as follows:

- **macOS / Linux:**

```bash
./run
```

- **Windows (PowerShell):**

```powershell
.\run.bat
```

## Input Validation and Terminal Interface

To refain crashes caused by inputs, validation is performed at the input stage. If an input is invalid, The user has to enter it again.

On the product catalogue page (`ProductMenu`), if an incorrect sorting value is provided, an error message is showes, and the user is asked to select from the another options.

On the `SellerProductMenu` screen, confirmation checks the data entered when sellers add or update products, including price, tax rate and inventory. Negative prices or negative stock numbers, as well as invalid numbers such as those starting with zero, are not accepted.

The UTF-8 format has been used to ensure that Turkish characters and descriptions of data records are displayed correctly.

The terminal UI, which includes `ConsoleUI`, `ConsoleAnimations` and `TerminalLauncher`, with colorful menus, a navigation bar, automatic terminal clear during next command, animations, and an Easter egg that activates after buying the *Mona Lisa Portrait*.

## User Management — Ramazan Eray Yanlı

HepsiTrend’s user management module covers account creation, login, and role-based menus. User roles are represented by Java classes, while account information is stored in MySQL. Customers can apply to become sellers, and administrators can evaluate these applications. In addition, users can update their profile information and undo the last profile change in the same session by confirming the action.

### AuthService.java - Register and Login

**register(…):** This method takes the user's username, first name, last name, email, and password. It first validates the fields. For example, if the email address is already in use, an error is displayed to the user, and no new account is created. If the information is valid, the password is hashed using BCrypt, and the account is registered with the CUSTOMER role. The method returns the created user object.

**login(…):** It searches for the account based on the username and verifies the entered password against the stored BCrypt hash. If the login is successful, it returns the User object. If the username or password is incorrect, it returns null, and the login screen provides an option to try again.

### UserDAO.java and RoleMenu.java - Finding the User and Opening the Menu

**findByUsername(…):** It uses PreparedStatement to add the username to the query as a parameter. Then, it reads the row returned from MySQL and creates a Customer, Seller or Admin object based on the user's role.

**RoleMenu.show(User user):** It calls the getMenuOptions() method of the logged-in user. For example, if the object is a Customer, the "Seller Application" option opens; if it is a Seller, "My Products" opens. Because Seller and Admin inherit from the Customer class, they can also use the shared shopping options. This structure is one of the examples of polymorphism in the project.

### Seller Application and Admin Review

**UserDAO.submitSellerApplication(…):** It gets the customer's ID and the application status displayed on the screen. It changes the status of a customer who has not applied before or was rejected to PENDING. Until the review is complete, the user stays a customer and cannot send the same application again.

**SellerApplicationDAO.review(…):** It checks whether the application selected by the admin is still current. If approved, the user's role is updated to SELLER, and the application status becomes APPROVED. If rejected, the user remains a customer and is free to reapply. The user's new status and the admin's decision record are saved within the same database transaction. In this way, if the decision cannot be saved, the role change is also rolled back.

### Admin User Management

**ReportDAO.listUsers():** It lists the users’ names, emails, roles and seller application statuses. The admin can see this information from the "View All Users" menu.

**SellerApplicationDAO.revokeSeller(…):** The admin can change an approved seller back to a customer role from the "Revoke Seller Role" menu. The method saves the role change and the admin's action to the database. The application checks the current seller permission when adding, editing and deleting products. Therefore, a user whose permission is removed cannot change their products even if their session is still open.

**AdminActionDAO.undo(…):** It checks the admin's own last reversible decision. For instance, if the admin approved an application by mistake and no new decision was made for that application in the meantime, the user's previous role and application status can be restored. When the operation is completed successfully, the decision record is marked as undone.

### AccountSettingsService.java - Profile Editing and Undo

**updateProfile(…):** It updates the user's first name, last name, and email address. For example, someone who only wants to change their email can leave the other fields empty. When the user confirms saving, the new information is written to MySQL. The old and new values are kept in a ProfileChange object so that they can be undone later.

**undoProfile(…):** It reverts the last profile change in the current session. First, it shows on the screen which information will be restored. If the user confirms, the old values are written to MySQL. For example, if an incorrect email was saved, the user can go back to their previous address.

## Product Management — İrem Nur Karahan

### ProductDAO.java - Database Operations

It performs database operations involving products, categories and product ratings using parameters to prevent SQL injection.

**SELECT:** In the product table, there are only category_id and seller_id, not their names. We aim to display information from the products, categories and users tables on the screen, so we connect them using JOIN.

**listCategories():** It returns the categories from the database. We chose LinkedHashMap because it preserves the order. Ordered IDs are placed into it one by one. For example, (1 → Home and Furniture).

**search():** This method performs searching, filtering and sorting.

- If a user enters a term, it searches using the LIKE operator.
- If the user enters % or _, we use ESCAPE.
- If a category or seller is chosen, it appends "AND..." using StringBuilder.
- If a customer is viewing the page, it retrieves only products with is_active=TRUE belonging to sellers. If an admin is viewing the page, it also retrieves deleted products (both true and false).
- We cannot write ORDER BY ?. That is why we use a switch statement to allow only four columns (price, rating_avg, stock, name). This prevents harmful SQL queries from outside.
- It adds each row to the list after converting it into a Product object using map().

**map(ResultSet r):** It is a helper method. It reads one row from the database and converts it into a Java object.

**insert():** It adds new products. In the query, there is a check (WHERE user_id = ? AND role = 'SELLER'). This means that even if a customer or an admin manages to get here, they are not allowed to add a product to the database. Finally, it returns the product_id, which is automatically assigned by MySQL.

**update():** It updates product information. The WHERE conditions include the seller_id. Because of this, sellers cannot change other sellers' products.

**delete():** In this part, we use soft deletion. Instead of deleting the product from the database, we make it inactive (is_active = FALSE). This is because the product may have been purchased in previous orders. Deleting this product from the database could corrupt past order records.

**hasPurchased():** It checks whether the user has purchased the product by joining the orders and order_items tables. If the customer has purchased it, it returns true; otherwise, it returns false.

There are two hasPurchased methods: one creates its own connection, while the other uses the saveRating transaction connection.

**saveRating():** It performs rating operations in a single transaction (setAutoCommit(false)).

- First, it checks hasPurchased. If the product has not been purchased, the operation is canceled (rollback).
- If the product has been purchased, it writes the score to the ratings table.
- If a customer rates a purchased product again, it updates the existing row instead of creating a new one (ON DUPLICATE KEY UPDATE).
- AVG() calculates the average score. COUNT(*) recalculates and updates the number of votes.
- If all operations work correctly, it commits; otherwise, it rolls back.

### ProductService.java - Rules and Corrections

It is an intermediate layer between the menu and ProductDAO. It prevents incorrect data from being entered into the database.

**categories():** It retrieves categories from ProductDAO and passes them to the menu.

**browse():** It retrieves active products for the customer catalogue.

**listAll():** For admins, it retrieves all products, including deleted ones.

**listOwn(sellerId):** For sellers, it retrieves their own active products.

**add() and update():** They check all fields before sending them to the database using validate(). They convert both the price and VAT from double to BigDecimal using money(). trim() removes any spaces at the beginning and end of the product name.

**delete():** It calls the DAO to perform a soft deletion of the seller's own product.

**rate():** It checks the score and comments, then sends them to the DAO. The score must range from 1 to 5, and comments must be at most 500 characters long.

**money(double):** It converts the number to BigDecimal with HALF_UP rounding to prevent cent-level errors in financial calculations.

**validate():** It checks all the rules. The name cannot be empty and must be at most 150 characters long. The price must be at least 0.01 TL, the condition can only be NEW or SECOND_HAND, and VAT must be between 0 and 100. Stock cannot be less than 0. If any of these conditions are not satisfied, it throws IllegalArgumentException.

### ProductMenu.java - Customer's Product Screen

This is the terminal screen where customers search for products and make purchases.

**show(User user):** This is the main screen loop. It keeps the search term, page number, selected category and sort order in its own memory. It shows products in pages of 12. Users can change pages, search, filter, sort, add products to their shopping cart or rate them.

**printTable and printTableSlice:** They display the product table on the screen (ID, name, category, seller, status, star rating, inventory and price). printTableSlice displays only the section on the current page.

**renderFilterBar:** It draws the information bar above the table, which includes the currently active category, search term and sort order.

**choseSort and chooseCategory:** These are helper methods that allow users to choose a sort type (name, price, stock, ascending or descending) or category.

**addToChart(User user):** It gets the product ID and quantity from the user and then adds the product to the cart by calling CartService.

**rate(User user):** It gets a rating between 1 and 5 and an optional comment from the user, then saves them using productService.rate().

### sellerProductMenu.java - Seller's Product Screen

This is the screen where authorized sellers manage their own products.

**show(User seller):** It lists the seller's own active products and presents add, update and delete options.

**add(User seller):** It records the category, name, price, condition (NEW/SECOND_HAND), inventory and VAT using ProductService.add().

**update(User seller):** It verifies that the entered product belongs to the seller using findOwn. Then, it asks for the new values. If the seller leaves a field blank and presses Enter, the old value is preserved.

**delete(User seller):** It finds the product, receives confirmation from the user (y/n), and makes it inactive using ProductService.delete().

**chooseCategory, readCondition, findOwn:** These are helper methods for selecting a valid category, choosing new or second-hand items and checking that products belong to the seller.

### PriceQuote.java

This class holds all the price information about the shopping cart or order in a single object.

It includes six BigDecimal fields: subtotal, VAT, firstOrderDiscount, couponDiscount, shippingFee and total.

All these fields are defined as private final. This means that the values cannot be changed after the object is created and can only be read using getter methods.

First, the price summary is displayed to the user on the payment screen. Then, while the order is being saved, it is checked again to see whether the price has changed.

**print():** This method shows the price breakdown on the terminal in a regular "ORDER SUMMARY" box.

- If the first-order discount or coupon discount is greater than 0, it is displayed in green; otherwise, it is not shown.
- If the shipping fee is 0, it displays "FREE". Otherwise, it shows the shipping price. At the very bottom, it prints the total amount to be paid.

**printLine():** It is a helper method that aligns the lines in the summary box. It places the title on the left and the colored price value on the right.

### Coupon.java

This class represents a discount coupon. It holds information about the coupon code, discount type, discount amount, minimum order amount and validity dates. New fields and two helper methods were added to this class for the Wheel of Fortune and screen display.

**wheelWeight field (getWheelWeight/setWheelWeight):** This field determines the probability of the coupon appearing on the Wheel of Fortune. A higher value increases the chance. If the value is 0, the coupon is not placed on the wheel.

**isPercent():** This method checks whether the discount is a percentage (PERCENT). If the discount type is a percentage, it returns true. Otherwise, if it is a fixed discount (FIXED), it returns false.

**getDiscountLabel():** It produces text to display the coupon discount briefly and clearly to the user. First, it removes unnecessary zeros (stripTrailingZeros). If the coupon is a percentage such as 10%, it returns a label like this; if it is a fixed value such as 25 TL, it returns a label like this.

### Order.java

It represents orders recorded in the database. It stores information such as order quantities, shipping price, delivery address, cash on delivery and order items.

**firstOrderDiscount field (getFirstOrderDiscount/setFirstOrderDiscount):** The firstOrderDiscount field of type BigDecimal has been added to store the 5% welcome discount, which is the first-order discount. Thanks to this, the first-order discount can be stored separately from the coupon discount. It can also be displayed separately on both the receipt and order history. Additionally, Javadoc comments have been added to explain the class and what all its methods do.

### Other Model Javadocs (OrderItem.java, CartItem.java, UserCoupon.java, Rating.java)

Javadoc comments have been added to these classes, their fields, and their getter and setter methods. These improve readability.

### ConsoleUI.java

This class is the common UI design library used by all menus in the application.

**page(pageTtile, breadcrumb) and clearScreen():** clearScreen() clears the screen when a new screen is opened. page() draws a top bar like a website, displaying the brand name, logged-in username and role badge.

Below the navigation bar, users can see the breadcrumb trail, which displays the page number and a notification message if one exists.

**menuGrid() and menuOption():** The menu displays the options in an organized two-column box instead of a flat list. At the bottom, it shows the "Back" or "Exit" (0) option.

**visibleLength, fit, fitRight, center, splitRow:** visibleLength() uses ANSI_PATTERN to remove the color codes and calculates the character count. The fit, center and splitRow methods align the text using its actual length.

**success, error, info:** These display success messages in green, errors in red and information messages in blue. These messages are also stored in memory for a short time. Thanks to this, even if the screen is cleared, messages continue to appear.

**stars, progressBar, roleBadge, emptyState:**

- stars() shows product scores using star icons.
- progressBar() draws a progress bar showing how much is left to qualify for free shipping.
- roleBadge() creates colored labels based on the user's role (admin, customer, seller).
- emptyState() shows an information box to users when the shopping cart or search results are empty.

### ConsoleAnimations.java

It includes terminal animations.

- playStartup() shows the ASCII logo and loading bar while the application is opening.
- playOrderProcessing() plays a short animation while an order is being confirmed.
- playWheel(prizes, winnerIndex) displays the Wheel of Fortune slowing down and then stopping on the winning coupon.
- playShutdown() displays the shutdown screen.

### InputHandler.java

It uses a single UTF-8 Scanner to safely read data from the user. It consists of readString, readInt, readPositiveInt, readDouble, readYesNo and waitForEnter methods. If the user enters an invalid value, it catches the error (NumberFormatException) and asks again.

### TerminalLauncher.java, run.bat and run

TerminalLauncher.java opens the application in a separate terminal to prevent problems with colors and UTF-8 characters, and transfers the database settings to the new window.

The run.bat and run files compile all the Java code using UTF-8 and run the application with a single command.

### Updating Menu Screens (Main.java and src/menu/*.java)

All menu screens (Main, RoleMenu, CartMenu, CheckoutMenu, CouponMenu, ReportMenu, AccountSettingsMenu, SellerReviewMenu) have been updated with the new ConsoleUI design.

## Shopping Cart, Checkout, Orders, Coupons and Reports — Yunus Nadir Korkut

### CartDao.java

**getCartItemsByUserId:** This section of the code takes the userId and returns a list (List<CartItem>) of the products in the customer's cart.

**Database request (SELECT JOIN):** In the cart (cart_items), we only keep the quantity of the product, but we need to merge three tables. Thus, we use JOIN to connect cart_items, products and users.

**Transforming data into Java objects (while (rs.next())):** This reads every row from the database, creates a CartItem object and fills it with the product name, quantity, price and VAT.

**Ending (return items):** This section of the code puts the prepared cart products into the items list and sends it to CartService to display on the screen.

**lockAndGetCartItemsByUserId:** During checkout, this section retrieves the user's products from the database and locks these rows until the process finishes. Why is this important? During checkout, it prevents concurrent changes to the cart and stock conflicts.

**itemExists:** This checks whether a product (productId) exists in the user's (userId) cart. If the product is in the cart, it returns true. If not, it returns false.

**addOrUpdateItem:** It adds (INSERT) new products to the cart. If the same product already exists, it adds the requested quantity to the existing quantity. This prevents the same product from appearing twice in the cart.

**updateQuanntity:** This updates (UPDATE) the existing quantity in the cart to the new quantity (newQuantity). This only works when the user chooses to change the quantity of the product. After updating the quantity, it checks whether the cart product quantity equals the requested quantity. If the update is successful, it returns true; otherwise, it returns false.

**removeItem:** This deletes a specific product (productId) from the user's (userId) cart in the database (DELETE).

**clearCart:** It deletes the entire contents of the user's cart at once and leaves the cart empty. It works when the user wants to clear the entire cart or after checkout is completed.

### CartService.java

**Constants and validateIds:** These set the free shipping threshold to 500.00 TL and the shipping fee to 49.90 TL. During these processes, the product IDs and other IDs are checked to ensure that they are greater than 0.

**addToCart:** It compares the existing quantity in the cart plus the quantity to be added (currentInCart + quantity) with the current stock. If there is enough stock, it adds the product to the cart; otherwise, it displays an error.

**removeFromCart:** It removes specified products from the user's cart.

**getCartItems:** It retrieves a list containing product prices, VAT and stock information.

The CartService class manages the user's operations and rules and performs financial calculations with the precision of BigDecimal.

**calculateSubtotal(List<CartItem> items):** This calculates the value of products excluding VAT. The CartItem object multiplies the quantity by the unit price (calculateLineSubtotal) and adds the values together for financial precision using the RoundingMode.HALF_UP rule.

**calculateTotalVat(List<CartItem> items):** It calculates the VAT amount of the products. Each product has its own VAT rate (vatRate). Thus, we calculate every line separately (calculateLineVat), add these values together and round the result.

**calculateShippingFee(BigDecimal subtotal):** This calculates the shipping fee based on the subtotal excluding VAT. If the cart is empty, the shipping fee is 0.00 TL. If the subtotal is over 500.00 TL excluding VAT, the system offers free shipping. If it is under 500.00 TL, it applies the standard shipping fee (STANDARD_SHIPPING_FEE).

**getProductStock(Connection conn, int productId):** This reliably checks the latest stock quantity when we add or update the quantity of a product.

It also connects the products and users tables using JOIN and checks whether the product is active (p.is_active = TRUE) and whether the seller has the SELLER role (u.role = 'SELLER'). If these conditions are not met, the system prevents the user from adding these products to the cart by throwing an IllegalArgumentException.

**getCurrentQuantityInCart(Connection conn, int userId, int productId):** This checks how many units of a product are in the user's cart. It checks the cart_items table using user_id and product_id parameters. If the product already exists, it returns the product quantity; otherwise, it returns 0 for the stock limit check.

### CartMenu.java

Before the user proceeds to payment, CartMenu checks and displays the cart and allows the user to manage it through the terminal.

**show(int userId):** Using CartService, it retrieves the products in the cart. If the cart is empty, it displays an information screen. If there are products, it calculates the total VAT and allows the user to update the cart, remove products and choose cash on delivery (COD).

**renderShippingBanner(BigDecimal subtotal, boolean firstOrder):** This shows the user how close they are to 500.00 TL (FREE_SHIPPING_TARGET) for free shipping and displays benefits such as the 5% welcome discount and free shipping.

**renderStockAlerts(List<CartItem> items):** It checks whether products are no longer sold by the seller, are inactive (!item.isActive()), or have less stock than the quantity in the cart. This allows us to inform the user by displaying red error messages.

**renderCartTable(List<CartItem> items):** This creates a table containing the product ID, product name, quantity, stock, price and VAT rate.

### CheckoutService.java

This system converts the user's cart into an order in the database to make cash-on-delivery (COD) payments reliable. It checks first-order discounts, coupons and stock changes.

**Constants and First Controls:** For first-time customers, we have a special 5% discount (FIRST_ORDER_RATE = 0.05), and the maximum order amount is 99,999,999.99 TL (MAX_ORDER_AMOUNT).

**isFirstOrder(int userId):** orderDAO.countOrders checks whether the user has placed an order before or whether this is their first order. If the number of orders is 0, it returns true, and the user can receive the discount.

**quote(BigDecimal subtotal, BigDecimal vat, Coupon coupon, boolean firstOrder):** In this section of the code, we consider the subtotal, VAT, coupon and first-order discount, calculate them in order and put them into a PriceQuote object.

1. We calculate the total including VAT (subtotal + vat).
2. If this is the user's first order, we calculate a 5% discount on the product total including VAT.
3. If the user has a coupon, we calculate the coupon discount (couponService.calculateDiscount) and apply it.
4. If it is the user's first order, the user does not pay for shipping. If it is not their first order, we calculate the shipping fee (CartService) and the total price.

**processCheckout(int userId, Integer userCouponId, String deliveryAddress, BigDecimal expectedTotal):** It checks and performs all payment and stock update steps in a single transaction (conn.setAutoCommit(false)). If there is a problem, it rolls back all changes.

1. **Address verification:** It checks whether the user's address is empty or exceeds the maximum length of 500 characters.
2. **Deadlock mechanism:** To prevent concurrent process conflicts, our system locks the user record and cart rows. Then, to prevent deadlocks, we sort the products in the cart by their productId.
3. **Current price and stock calculations:** It calculates the current prices and VAT rates of the locked products. If the current price and the total confirmed by the user (expectedTotal) do not match, it terminates the process.
4. **Coupon usage and order registration:** If a coupon is selected, it is locked and marked as used using markCouponAsUsedAtomically. Then, the payment type and the order status (DELIVERED) are recorded, and the order items (order_items) are written to the database.
5. **Stock decrement and cart clearing:** After purchasing the products, it decreases the stock quantities (orderDAO.decrementStock), and cartDAO.clearCart clears the entire cart after checkout is completed.

**lockAndValidateProduct(Connection conn, int productId, int quantity):** During checkout, this checks whether the seller still has the SELLER role, whether the product is still active (is_active = 1), and whether stock >= quantity to prevent errors.

### PriceQuote.java

**PriceQuote:** This collects all the pricing information from the cart and checkout in one data model object.

**Stored values:** It keeps the subtotal excluding VAT, total VAT, 5% first-order discount, coupon discount, shipping fee and the total amount for cash on delivery (COD).

**print() and printline():** They display the calculated prices and order summary in the terminal. Active discounts are shown in green, and free shipping has a fee of 0.

### CheckoutMenu.java

CheckoutMenu brings together the classes, coupons and address verification and provides a terminal-based COD payment system.

**show(int userId):**

1. **Preliminary checks and coupons:** It checks whether the cart is empty and whether the products are still active. Secondly, it informs the user about benefits such as the 5% discount and free shipping, and opens the chooseCoupon screen for selection.
2. **Address and confirmation:** PriceQuote displays the cart summary, and the user enters a delivery address with a maximum length of 500 characters for COD.
3. **Order processing and prize:** checkoutService.processCheckout registers the order, ConsoleAnimations.playOrderProcessing() plays an animation, and a receipt is generated. The user is then directed to the CouponMenu.spin screen for the Lucky Wheel when eligible.

**renderCheckoutSteps(int activeStep) and stepPill(...):** These show the payment process using dynamic steps.

**chooseCoupon(int userId, BigDecimal subtotal, BigDecimal vat, boolean firstOrder):** It checks the user's coupon eligibility based on the minimum cart amount and displays a list.

**printReceipt(Order order):** After all the ordering steps are completed, this code prepares a receipt including the order number, COD and delivery address.

### CouponDAO.java

CouponDAO is designed to manage discount coupons (user_coupons) and ensure reliability during checkout and Lucky Wheel operations.

**getAvailableUserCoupons(Connection conn, int userId):** It lists unused (is_used = FALSE) and active (is_active = TRUE) coupons and checks their validity (valid_from <= NOW() <= valid_until).

**getAllUserCoupons(Connection conn, int userId):** This section creates a list of coupons ordered from newest to oldest.

**getAndLockUserCoupon(Connection conn, int userId, int userCouponId):** During checkout, this code locks the coupon in the database and checks whether it belongs to the user and is still valid.

**markCouponAsUsedAtomically(Connection conn, int userCouponId, int userId):** During checkout, this section marks the coupon as used (is_used = TRUE), saves when the coupon was used (used_at = NOW()), and prevents the same coupon from being used twice.

**getWheelCoupons(Connection conn):** Active coupons with a weight greater than 0 (wheel_weight > 0) can enter the wheel and are returned in order.

**lockOldestUnspunOrder(Connection conn, int userId):** This section locks the oldest order with an unused wheel spin (FOR UPDATE). Thus, the user cannot spin the wheel twice by opening two sessions.

**markOrderSpun:** After the user spins the wheel, this code records that the wheel has been spun (wheel_spun = TRUE) so that the user cannot spin twice for the same order.

**assignCouponToUserOncePerOrder:** This code prevents the user from receiving two coupons from the same order.

**mapUserCoupon:** It maps coupon data from a database row into an object.

### CouponService.java

CouponService lists users' coupons, calculates coupon discounts, manages Lucky Wheel prizes and considers their winning weights.

**getUserAvailableCoupons(int userId):** This retrieves the user's existing and currently available coupons.

**getAllUserCoupons(int userId):** This lists all of the user's coupons from newest to oldest.

**getWheelCoupons() and countAvailableSpins(int userId):** These retrieve active wheel prizes and show how many times the user can spin the wheel.

**calculateDiscount:** If the cart amount is below the coupon's minimum amount, the system does not allow the user to use the coupon.

**spinWheel(int userId):** This code finds an unused spin opportunity for the user, automatically selects a prize and assigns it to the user's account.

**pickWeighted(List<Coupon> prizes):** It selects a random prize based on its weight. If the weight is higher, the prize is more likely to be selected.

### CouponMenu.java

CouponMenu enables users to see discount coupons, Lucky Wheel probabilities and the number of available spins.

**show(int userId):** This retrieves the number of available spins and displays the user's coupon wallet. Option 1 means spinning the wheel, and option 2 shows the winning probabilities.

**spin(int userId) and printVoucherCard(Coupon won):** If the user has the right to spin the wheel (couponService.spinWheel), a prize coupon is selected. We can then play the wheel animation (ConsoleAnimations.playWheel) and show its details on the screen.

**printCoupons(List<UserCoupon> coupons):** This displays two groups of coupons: available coupons and used coupons.

### OrderDAO.java

OrderDAO works after checkout is approved. It creates a new order, saves the product rows (order_items), and reduces the stock of the products that have been purchased.

**countOrders(Connection conn, int userId):** This counts all of the user's orders to determine eligibility for the 5% discount.

**lockUser(Connection conn, int userId):** During checkout, it locks the user's database record with FOR UPDATE. Thus, we can prevent conflicts if a user opens two sessions and tries to purchase products from both.

**insertOrder(Connection conn, Order order):** This summarizes order information (such as shipping fee and COD), saves it in the orders table and returns the automatically generated order number (orderId).

**insertOrderItems(Connection conn, int orderId, List<OrderItem> items):** This writes all product information into order_items and performs the operation in a batch (addBatch / executeBatch).

**decrementStock(Connection conn, int productId, int quantity):** When the order is completed, this code checks whether the product is still active (is_active = TRUE) and reduces the product quantity after ensuring that stock >= quantity.

### ReportDAO.java

ReportDAO enables users to see their purchase history and sellers to see their sales history.

**purchaseHistory(int userId):** This section of the code displays the user's detailed purchase history from newest to oldest.

**sellerSales(int sellerId):** This section of the code joins order_items, orders, products and users and displays a list for sellers to see their sales history.

**query(String sql, Integer param, int columns):** It executes the given SQL query using parameters and displays the database results in a table.
