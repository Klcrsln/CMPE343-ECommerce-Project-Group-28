package menu;

import model.Coupon;
import model.UserCoupon;
import service.CouponService;
import util.ConsoleAnimations;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Rewards and Lucky Coupon Wheel hub: active vouchers, redeemed history, prize probability bars and wheel animation.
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
                ConsoleUI.page("Coupons & Lucky Wheel", "Home > Storefront > My Coupons & Wheel");
                int spins = couponService.countAvailableSpins(userId);
                String spinStatus = spins > 0
                        ? ConsoleUI.GREEN + ConsoleUI.BOLD + "✦ Available Wheel Spins: " + spins
                        + "  —  Spin now for a guaranteed discount voucher!" + ConsoleUI.RESET
                        : ConsoleUI.MUTED + "○ Available Wheel Spins: 0  —  Every completed order earns +1 Lucky Wheel spin!"
                        + ConsoleUI.RESET;
                ConsoleUI.banner(spinStatus);

                printCoupons(couponService.getAllUserCoupons(userId));

                ConsoleUI.menuGrid(
                        "REWARDS & WHEEL",
                        Arrays.asList(
                                "Spin the Lucky Wheel (" + spins + " available)",
                                "View Wheel Prizes & Win Probabilities"
                        ),
                        "Back to Dashboard"
                );

                switch (InputHandler.readInt("Choose an option: ")) {
                    case 1:
                        spin(userId);
                        break;
                    case 2:
                        ConsoleUI.page("Wheel Prizes & Odds", "Home > Storefront > Coupons > Prize Odds");
                        printPrizes(couponService.getWheelCoupons());
                        InputHandler.waitForEnter();
                        break;
                    case 0:
                        return;
                    default:
                        ConsoleUI.error("Invalid choice. Please select 1, 2, or 0.");
                }
            } catch (SQLException e) {
                ConsoleUI.error("Database error: " + e.getMessage());
                InputHandler.waitForEnter();
                return;
            }
        }
    }

    /**
     * Uses one spin: plays the sliding 5-card Lucky Wheel carousel animation and presents the won coupon voucher.
     *
     * @param userId signed-in user's ID
     */
    public static void spin(int userId) {
        try {
            if (couponService.countAvailableSpins(userId) == 0) {
                ConsoleUI.error("You have no wheel spins right now. Complete an order to earn +1 spin!");
                return;
            }
            List<Coupon> prizes = couponService.getWheelCoupons();
            ConsoleUI.page("Lucky Coupon Wheel", "Home > Storefront > Coupons > Spin");
            printPrizes(prizes);

            Coupon won = couponService.spinWheel(userId);
            int winnerIndex = 0;
            for (int i = 0; i < prizes.size(); i++) {
                if (prizes.get(i).getCouponId() == won.getCouponId()) {
                    winnerIndex = i;
                    break;
                }
            }

            ConsoleAnimations.playWheel(prizes, winnerIndex);
            printVoucherCard(won);
            ConsoleUI.success("Saved voucher " + won.getCode() + " (" + won.getDiscountLabel() + " off) to your account!");
            InputHandler.waitForEnter("Press [Enter] to continue...");
        } catch (IllegalStateException e) {
            ConsoleUI.error(e.getMessage());
            InputHandler.waitForEnter();
        } catch (SQLException e) {
            ConsoleUI.error("Could not spin the wheel: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }

    private static void printVoucherCard(Coupon won) {
        int inner = 68;
        String pad = "                          ";
        System.out.println();
        System.out.println(pad + ConsoleUI.GREEN + "┌" + "─ ".repeat(inner / 2) + "┐" + ConsoleUI.RESET);
        System.out.println(pad + ConsoleUI.GREEN + "│" + ConsoleUI.RESET
                + ConsoleUI.center(ConsoleUI.BRAND + ConsoleUI.BOLD
                + "✂  HEPSITREND REWARD VOUCHER  —  " + won.getCode() + ConsoleUI.RESET, inner)
                + ConsoleUI.GREEN + "│" + ConsoleUI.RESET);
        System.out.println(pad + ConsoleUI.GREEN + "│" + ConsoleUI.RESET
                + ConsoleUI.center(ConsoleUI.GREEN + ConsoleUI.BOLD + won.getDiscountLabel() + " DISCOUNT"
                + ConsoleUI.RESET + ConsoleUI.MUTED
                + String.format("   (Min Subtotal: %.2f TL)", won.getMinOrderAmount()) + ConsoleUI.RESET, inner)
                + ConsoleUI.GREEN + "│" + ConsoleUI.RESET);
        System.out.println(pad + ConsoleUI.GREEN + "└" + "─ ".repeat(inner / 2) + "┘" + ConsoleUI.RESET);
    }

    private static void printPrizes(List<Coupon> prizes) {
        int total = 0;
        for (Coupon c : prizes) {
            total += c.getWheelWeight();
        }
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println();
        System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.YELLOW + ConsoleUI.BOLD
                + "LUCKY WHEEL PRIZE POOL (100% WIN GUARANTEE) " + ConsoleUI.RESET
                + ConsoleUI.MUTED + "─".repeat(inner - 46) + "┐" + ConsoleUI.RESET);

        String header = "  "
                + ConsoleUI.fit("Voucher Code", 16) + " │ "
                + ConsoleUI.fit("Discount", 14) + " │ "
                + ConsoleUI.fitRight("Min Subtotal", 16) + " │ "
                + ConsoleUI.fit("Win Probability", 44);
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.CYAN + ConsoleUI.BOLD + ConsoleUI.fit(header, inner) + ConsoleUI.RESET
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);

        for (Coupon c : prizes) {
            double pct = total > 0 ? c.getWheelWeight() * 100.0 / total : 0;
            int bars = (int) Math.round(pct / 4.0);
            String oddsBar = ConsoleUI.BRAND + "█".repeat(Math.max(1, bars))
                    + ConsoleUI.MUTED + "░".repeat(Math.max(0, 25 - Math.max(1, bars))) + ConsoleUI.RESET
                    + String.format("  %4.0f%%", pct);
            String row = "  "
                    + ConsoleUI.YELLOW + ConsoleUI.BOLD + ConsoleUI.fit(c.getCode(), 16) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET
                    + ConsoleUI.GREEN + ConsoleUI.BOLD + ConsoleUI.fit(c.getDiscountLabel() + " OFF", 14) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET
                    + ConsoleUI.fitRight(String.format("%.2f TL", c.getMinOrderAmount()), 16)
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET
                    + oddsBar;
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit(row, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        }
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }

    private static void printCoupons(List<UserCoupon> coupons) {
        List<UserCoupon> active = new ArrayList<>();
        List<UserCoupon> used = new ArrayList<>();
        for (UserCoupon uc : coupons) {
            (uc.isUsed() ? used : active).add(uc);
        }

        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println();
        System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.GREEN + ConsoleUI.BOLD + "ACTIVE VOUCHERS ("
                + active.size() + ") " + ConsoleUI.RESET
                + ConsoleUI.MUTED + "─".repeat(Math.max(2, inner - 22 - String.valueOf(active.size()).length()))
                + "┐" + ConsoleUI.RESET);

        if (active.isEmpty()) {
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.center(ConsoleUI.MUTED + "No active vouchers yet — spin the Lucky Wheel to win one!" + ConsoleUI.RESET, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        } else {
            String header = "  "
                    + ConsoleUI.fit("ID", 6) + " │ "
                    + ConsoleUI.fit("Voucher Code", 16) + " │ "
                    + ConsoleUI.fit("Discount", 14) + " │ "
                    + ConsoleUI.fitRight("Min Subtotal", 16) + " │ "
                    + "Won On";
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.CYAN + ConsoleUI.BOLD + ConsoleUI.fit(header, inner) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);
            for (UserCoupon uc : active) {
                Coupon c = uc.getCouponDetails();
                String row = "  "
                        + ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + uc.getUserCouponId(), 6) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.BOLD + ConsoleUI.fit(c.getCode(), 16) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.GREEN + ConsoleUI.BOLD
                        + ConsoleUI.fit(c.getDiscountLabel() + " OFF", 14) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET
                        + ConsoleUI.fitRight(String.format("%.2f TL", c.getMinOrderAmount()), 16)
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + format(uc.getAssignedAt());
                System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                        + ConsoleUI.fit(row, inner)
                        + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            }
        }
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);

        if (!used.isEmpty()) {
            System.out.println();
            System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.MAGENTA + ConsoleUI.BOLD + "REDEEMED VOUCHERS ("
                    + used.size() + ") " + ConsoleUI.RESET
                    + ConsoleUI.MUTED + "─".repeat(Math.max(2, inner - 24 - String.valueOf(used.size()).length()))
                    + "┐" + ConsoleUI.RESET);
            for (UserCoupon uc : used) {
                Coupon c = uc.getCouponDetails();
                String row = "  " + ConsoleUI.MUTED + ConsoleUI.fit(c.getCode(), 16) + " │ "
                        + ConsoleUI.fit(c.getDiscountLabel() + " OFF", 14) + " │ Redeemed on "
                        + format(uc.getUsedAt()) + ConsoleUI.RESET;
                System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                        + ConsoleUI.fit(row, inner)
                        + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
        }
    }

    private static String format(LocalDateTime time) {
        return time == null ? "-" : time.format(DATE);
    }
}
