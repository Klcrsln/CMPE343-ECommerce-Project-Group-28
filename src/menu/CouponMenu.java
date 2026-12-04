package menu;

import model.Coupon;
import model.UserCoupon;
import service.CouponService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * "My Coupons" screen: owned coupons, coupon history and the coupon wheel.
 */
public final class CouponMenu {

    private static final CouponService couponService = new CouponService();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private CouponMenu() {
    }

    /**
     * Shows the user's coupons and wheel spins until the user goes back.
     *
     * @param userId signed-in user's ID
     */
    public static void show(int userId) {
        while (true) {
            try {
                ConsoleUI.title("MY COUPONS");
                int spins = couponService.countAvailableSpins(userId);
                System.out.println("🎡 Wheel spins available: " + spins + "  (every completed order gives +1 spin)");
                printCoupons(couponService.getAllUserCoupons(userId));

                System.out.println();
                ConsoleUI.menuOption(1, "Spin the wheel");
                ConsoleUI.menuOption(2, "Wheel prizes and chances");
                ConsoleUI.menuOption(0, "Back");
                switch (InputHandler.readInt("Choose an option: ")) {
                    case 1:
                        spin(userId);
                        break;
                    case 2:
                        printPrizes(couponService.getWheelCoupons());
                        break;
                    case 0:
                        return;
                    default:
                        ConsoleUI.error("Invalid choice. Select an option shown above.");
                }
            } catch (SQLException e) {
                ConsoleUI.error("Database error: " + e.getMessage());
                return;
            }
        }
    }

    /**
     * Uses one spin: shows the prizes, plays the wheel animation and announces the coupon won.
     *
     * @param userId signed-in user's ID
     */
    public static void spin(int userId) {
        try {
            if (couponService.countAvailableSpins(userId) == 0) {
                ConsoleUI.error("You have no wheel spins. Complete an order to earn one.");
                return;
            }
            List<Coupon> prizes = couponService.getWheelCoupons();
            printPrizes(prizes);

            Coupon won = couponService.spinWheel(userId);
            List<String> labels = new ArrayList<>();
            int winnerIndex = 0;
            for (int i = 0; i < prizes.size(); i++) {
                labels.add(prizes.get(i).getCode());
                if (prizes.get(i).getCouponId() == won.getCouponId()) {
                    winnerIndex = i;
                }
            }
            System.out.println("\nSpinning the wheel...");
            ConsoleUI.playWheel(labels, winnerIndex);
            ConsoleUI.success("You won " + won.getCode() + " (" + won.getDiscountLabel() + " off)! "
                    + "Use it on any order from the checkout screen.");
        } catch (IllegalStateException e) {
            ConsoleUI.error(e.getMessage());
        } catch (SQLException e) {
            ConsoleUI.error("Could not spin the wheel: " + e.getMessage());
        }
    }

    private static void printPrizes(List<Coupon> prizes) {
        int total = 0;
        for (Coupon c : prizes) {
            total += c.getWheelWeight();
        }
        String divider = "─".repeat(52);
        System.out.println("\n" + ConsoleUI.YELLOW + ConsoleUI.BOLD + "  WHEEL PRIZES (every spin wins a coupon)" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                + ConsoleUI.fit("Coupon", 10) + " │ "
                + ConsoleUI.fit("Discount", 10) + " │ "
                + ConsoleUI.fit("Min Subtotal", 14) + " │ "
                + "Chance" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        for (Coupon c : prizes) {
            System.out.println(ConsoleUI.YELLOW + ConsoleUI.fit(c.getCode(), 10) + ConsoleUI.RESET + " │ "
                    + ConsoleUI.GREEN + ConsoleUI.fit(c.getDiscountLabel(), 10) + ConsoleUI.RESET + " │ "
                    + ConsoleUI.fit(String.format("%.2f TL", c.getMinOrderAmount()), 14) + " │ "
                    + String.format("%%%.0f", c.getWheelWeight() * 100.0 / total));
        }
        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
    }

    private static void printCoupons(List<UserCoupon> coupons) {
        List<UserCoupon> active = new ArrayList<>();
        List<UserCoupon> used = new ArrayList<>();
        for (UserCoupon uc : coupons) {
            (uc.isUsed() ? used : active).add(uc);
        }

        String divider = "─".repeat(66);
        System.out.println("\n" + ConsoleUI.GREEN + ConsoleUI.BOLD + "  READY TO USE" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        if (active.isEmpty()) {
            System.out.println("  No coupons yet. Spin the wheel to win one!");
        } else {
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                    + ConsoleUI.fit("ID", 5) + " │ "
                    + ConsoleUI.fit("Coupon", 10) + " │ "
                    + ConsoleUI.fit("Discount", 10) + " │ "
                    + ConsoleUI.fit("Min Subtotal", 14) + " │ "
                    + "Won At" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            for (UserCoupon uc : active) {
                Coupon c = uc.getCouponDetails();
                System.out.println(ConsoleUI.YELLOW + ConsoleUI.fit(String.valueOf(uc.getUserCouponId()), 5) + ConsoleUI.RESET + " │ "
                        + ConsoleUI.fit(c.getCode(), 10) + " │ "
                        + ConsoleUI.GREEN + ConsoleUI.fit(c.getDiscountLabel(), 10) + ConsoleUI.RESET + " │ "
                        + ConsoleUI.fit(String.format("%.2f TL", c.getMinOrderAmount()), 14) + " │ "
                        + format(uc.getAssignedAt()));
            }
        }
        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);

        if (!used.isEmpty()) {
            System.out.println("\n" + ConsoleUI.MAGENTA + ConsoleUI.BOLD + "  USED COUPONS" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                    + ConsoleUI.fit("Coupon", 10) + " │ "
                    + ConsoleUI.fit("Discount", 10) + " │ "
                    + "Used At" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            for (UserCoupon uc : used) {
                Coupon c = uc.getCouponDetails();
                System.out.println(ConsoleUI.fit(c.getCode(), 10) + " │ "
                        + ConsoleUI.fit(c.getDiscountLabel(), 10) + " │ "
                        + format(uc.getUsedAt()));
            }
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        }
    }

    private static String format(LocalDateTime time) {
        return time == null ? "-" : time.format(DATE);
    }
}
