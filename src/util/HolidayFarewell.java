package util;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Plays a full-screen 3D animated ASCII holiday tree farewell scene at application shutdown
 * with live terminal resize handling and clean terminal restoration.
 */
final class HolidayFarewell {

    private static final int MIN_COLUMNS = 36;
    private static final int MIN_ROWS = 17;
    private static final int MAX_SNOW = 350;
    private static final long FRAME_MILLIS = 72L;
    private static final double TAU = 2 * Math.PI;
    private static final double GOLDEN_ANGLE = 2.39996;
    private static final double BRANCHES_AT = 1.2;
    private static final double GARLAND_AT = 6.2;
    private static final double ORNAMENTS_AT = 8.3;
    private static final double GIFTS_AT = 9.7;
    private static final double LIGHTS_AT = 10.5;
    private static final double STAR_AT = 11.7;
    private static final double MESSAGE_AT = 13.3;
    private static final double END_AT = 18;
    private static final String MESSAGE = "MERRY CHRISTMAS 2027";
    private static final String NEEDLES = "xvVXW%&#@o^+";
    private static final String GARLAND = "~-=#@";
    private static final String CSI = "\u001b[";
    private static final String CLEAR_ALL = CSI + "H" + CSI + "2J" + CSI + "3J";
    private static final String ALT_SCREEN_ON = CSI + "?1049h";
    private static final String ALT_SCREEN_OFF = CSI + "?1049l";
    private static final String HIDE_CURSOR = CSI + "?25l";
    private static final String SHOW_CURSOR = CSI + "?25h";
    private static final String WRAP_OFF = CSI + "?7l";
    private static final String WRAP_ON = CSI + "?7h";
    private static final String SYNC_START = CSI + "?2026h";
    private static final String SYNC_END = CSI + "?2026l";
    private static final File DEV_TTY = new File("/dev/tty");
    private static final String COLOR_TERM = System.getenv("COLORTERM");
    private static final String NIGHT_SKY = CSI + ("truecolor".equalsIgnoreCase(COLOR_TERM)
            || "24bit".equalsIgnoreCase(COLOR_TERM) ? "48;2;8;13;24m" : "48;5;233m");
    private static final int[] MESSAGE_COLORS = {203, 222, 78};
    private static final int[][] GIFTS = {{-225, 522, 34, 203, 124}, {-112, 557, 28, 78, 29},
            {129, 555, 31, 214, 136}, {220, 510, 31, 75, 25}};
    private static final String[] STAR = {"    +    ", "    *    ", "   *@*   ", "**@@@@@**", "  *@@@*  ", "  *   *  "};
    private static final String[] SMALL_STAR = {"  *  ", "*@@@*", " * * "};

    private HolidayFarewell() {
    }

    /**
     * Plays the closing holiday tree animation inside the alternate screen buffer until completion
     * or user skip input, restoring terminal state on exit.
     */
    static void play() {
        if (Thread.currentThread().isInterrupted() || "dumb".equals(System.getenv("TERM"))
                || (System.console() == null && !"1".equals(System.getenv("HEPSITREND_IN_TERMINAL")))) {
            return;
        }
        int[] size = terminalSize();
        if (Thread.currentThread().isInterrupted() || size[0] < MIN_COLUMNS || size[1] < MIN_ROWS) {
            return;
        }

        ConsoleUI.clearScreen();
        ConsoleUI.setCenteringSuspended(true);
        Object resizeLock = new Object();
        AtomicBoolean resizePending = new AtomicBoolean(false);
        Object winchRegistration = installResizeSignal(resizeLock, resizePending);

        Scene scene = new Scene(size[0], size[1]);
        boolean wasTooSmall = false;
        Thread shutdownHook = new Thread(() -> {
            System.out.print(SYNC_END + WRAP_ON + ALT_SCREEN_OFF + SHOW_CURSOR + ConsoleUI.RESET + CLEAR_ALL);
            System.out.flush();
        }, "hepsitrend-farewell-cleanup");
        try {
            Runtime.getRuntime().addShutdownHook(shutdownHook);
        } catch (IllegalStateException ignored) {
        }
        System.out.print(ALT_SCREEN_ON + HIDE_CURSOR + WRAP_OFF + NIGHT_SKY + CLEAR_ALL);
        System.out.flush();
        drainPendingInput();

        long started = System.nanoTime();
        try {
            boolean firstFrame = true;
            while (!Thread.currentThread().isInterrupted()) {
                double time = (System.nanoTime() - started) / 1_000_000_000.0;
                if (time >= END_AT || hasUserPressedKey()) {
                    break;
                }
                long frameStart = System.nanoTime();
                resizePending.set(false);
                int[] current = terminalSize();
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }

                if (current[0] < MIN_COLUMNS || current[1] < MIN_ROWS) {
                    if (!wasTooSmall) {
                        System.out.print(WRAP_OFF + NIGHT_SKY + CLEAR_ALL + ConsoleUI.RESET);
                        System.out.flush();
                        wasTooSmall = true;
                    }
                } else {
                    boolean resized = firstFrame || wasTooSmall || scene.resize(current[0], current[1]);
                    firstFrame = false;
                    wasTooSmall = false;
                    String frame = scene.renderFrame(time, resized);

                    if (resizePending.getAndSet(false)) {
                        int[] updated = terminalSize();
                        if (updated[0] >= MIN_COLUMNS && updated[1] >= MIN_ROWS) {
                            scene.resize(updated[0], updated[1]);
                            frame = scene.renderFrame(time, true);
                        } else {
                            System.out.print(WRAP_OFF + NIGHT_SKY + CLEAR_ALL + ConsoleUI.RESET);
                            System.out.flush();
                            wasTooSmall = true;
                            frame = null;
                        }
                    }

                    if (frame != null) {
                        System.out.print(frame);
                        System.out.flush();
                    }
                }

                long elapsedMillis = (System.nanoTime() - frameStart) / 1_000_000L;
                long waitMillis = FRAME_MILLIS - elapsedMillis;
                if (waitMillis > 0) {
                    synchronized (resizeLock) {
                        if (!resizePending.get()) {
                            resizeLock.wait(waitMillis);
                        }
                    }
                    if (resizePending.get()) {
                        Thread.sleep(16L);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            try {
                Runtime.getRuntime().removeShutdownHook(shutdownHook);
            } catch (IllegalStateException ignored) {
            }
            drainPendingInput();
            restoreResizeSignal(winchRegistration);
            System.out.print(SYNC_END + WRAP_ON + ALT_SCREEN_OFF + SHOW_CURSOR + ConsoleUI.RESET + CLEAR_ALL);
            System.out.flush();
            ConsoleUI.setCenteringSuspended(false);
        }
    }

    private static void drainPendingInput() {
        try {
            while (System.in.available() > 0) {
                if (System.in.read() < 0) break;
            }
        } catch (IOException ignored) {
        }
    }

    private static boolean hasUserPressedKey() {
        try {
            return System.in.available() > 0;
        } catch (IOException e) {
            return false;
        }
    }

    private static Object installResizeSignal(Object resizeLock, AtomicBoolean resizePending) {
        try {
            Class<?> signalClass = Class.forName("sun.misc.Signal");
            Class<?> handlerClass = Class.forName("sun.misc.SignalHandler");
            Object winch = signalClass.getConstructor(String.class).newInstance("WINCH");
            Object handler = Proxy.newProxyInstance(
                    handlerClass.getClassLoader(),
                    new Class<?>[]{handlerClass},
                    (proxy, method, args) -> {
                        if ("handle".equals(method.getName())) {
                            resizePending.set(true);
                            synchronized (resizeLock) {
                                resizeLock.notifyAll();
                            }
                        }
                        return null;
                    }
            );
            Object previous = signalClass.getMethod("handle", signalClass, handlerClass)
                    .invoke(null, winch, handler);
            return new Object[]{signalClass, handlerClass, winch, previous};
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void restoreResizeSignal(Object registration) {
        if (!(registration instanceof Object[])) {
            return;
        }
        try {
            Object[] parts = (Object[]) registration;
            Class<?> signalClass = (Class<?>) parts[0];
            Class<?> handlerClass = (Class<?>) parts[1];
            signalClass.getMethod("handle", signalClass, handlerClass)
                    .invoke(null, parts[2], parts[3]);
        } catch (Throwable ignored) {
        }
    }

    private static int[] terminalSize() {
        int[] fallback = "1".equals(System.getenv("HEPSITREND_IN_TERMINAL"))
                ? new int[]{120, 30}
                : new int[]{80, 24};
        if (System.getProperty("os.name", "").startsWith("Windows")) {
            return fallback;
        }
        Process process = null;
        try {
            ProcessBuilder builder = new ProcessBuilder("stty", "size");
            builder.redirectInput(DEV_TTY.canRead()
                    ? ProcessBuilder.Redirect.from(DEV_TTY)
                    : ProcessBuilder.Redirect.INHERIT);
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            process = builder.start();
            if (process.waitFor(150, TimeUnit.MILLISECONDS) && process.exitValue() == 0) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line = reader.readLine();
                    String[] size = line == null ? new String[0] : line.trim().split("\\s+");
                    if (size.length == 2) {
                        int rows = Integer.parseInt(size[0]);
                        int columns = Integer.parseInt(size[1]);
                        if (rows > 0 && columns > 0) {
                            return new int[]{columns, rows};
                        }
                    }
                }
            }
        } catch (IOException | NumberFormatException | SecurityException ignored) {
            // Use the default dimensions when the terminal cannot report its size.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (process != null && process.isAlive()) {
                process.destroy();
            }
        }
        return fallback;
    }

    private static double radiusAt(double y) {
        return 7 + 201 * Math.pow(y, .95);
    }

    private static double smooth(double value) {
        double x = Math.max(0, Math.min(1, value));
        return x * x * (3 - 2 * x);
    }

    private static final class Scene {

        private int columns;
        private int rows;
        private int width;
        private int height;
        private int firstColumn;
        private int firstRow;
        private double xScale;
        private double yScale;
        private char[] characters;
        private int[] colors;
        private double[] depth;
        private final List<Point> tree = new ArrayList<>();
        private final double[][] snow = new double[MAX_SNOW][4];
        private double sine;
        private double cosine;

        Scene(int columns, int rows) {
            applyViewport(columns, rows);
            Random random = new Random(343);
            makeTree(random);
            for (double[] flake : snow) {
                flake[0] = random.nextDouble();
                flake[1] = random.nextDouble();
                flake[2] = .022 + random.nextDouble() * .066;
                flake[3] = random.nextDouble() * TAU;
            }
        }

        boolean resize(int newColumns, int newRows) {
            if (newColumns == columns && newRows == rows) {
                return false;
            }
            applyViewport(newColumns, newRows);
            return true;
        }

        private void applyViewport(int newColumns, int newRows) {
            columns = newColumns;
            rows = newRows;
            height = Math.max(1, Math.min(68, rows - 2));
            width = Math.max(1, Math.min(200, columns - 1));
            firstColumn = Math.max(1, (columns - width) / 2 + 1);
            firstRow = Math.max(1, (rows - height - 1) / 2 + 1);
            yScale = (height - 1) / 640.0;
            xScale = Math.min((width - 1) / 565.0, yScale * 1.63);
            characters = new char[width * height];
            colors = new int[characters.length];
            depth = new double[characters.length];
        }

        private void makeTree(Random random) {
            for (int row = 0; row < 65; row++) {
                double y = row / 64.0;
                double radius = radiusAt(y);
                int count = Math.max(10, (int) (radius * .62));
                for (int i = 0; i < count; i++) {
                    char needle = NEEDLES.charAt(random.nextInt(NEEDLES.length()));
                    int color = i % 23 == 0 ? 253 : i % 7 == 0 ? 120 : 77;
                    double spread = radius * (.84 + random.nextDouble() * .15);
                    tree.add(new Point(y * 450 + 48, spread, i * TAU / count, needle, color,
                            BRANCHES_AT + (1 - y) * 4.6, 0));
                }
            }
            for (int tier = 0; tier < 23; tier++) {
                double y = .03 + tier / 22.0 * .95;
                int branches = (int) (7 + y * 12);
                for (int branch = 0; branch < branches; branch++) {
                    double angle = branch * TAU / branches + tier * GOLDEN_ANGLE;
                    for (int i = 0; i < 10; i++) {
                        double reach = Math.pow(random.nextDouble(), .55);
                        double radius = radiusAt(y) * reach * (1 + random.nextDouble() * .15);
                        double droop = -7 * reach + 18 * reach * reach;
                        char glyph = NEEDLES.charAt(random.nextInt(NEEDLES.length()));
                        int color = reach > .8 && i % 5 == 0 ? 253 : 77;
                        tree.add(new Point(y * 450 + 48 + droop, radius, angle + random.nextDouble() * .18,
                                glyph, color, BRANCHES_AT + (1 - y) * 4.6 + reach * .3, 0));
                    }
                }
            }
            for (int i = 0; i < 620; i++) {
                double progress = i / 619.0;
                double y = .98 - progress * .92;
                double angle = y * TAU * 3.6;
                char glyph = GARLAND.charAt(i % GARLAND.length());
                tree.add(new Point(y * 450 + 48, radiusAt(y) + 13, angle, glyph, 222,
                        GARLAND_AT + progress * 2.1, 3));
            }
            for (int i = 0; i < 27; i++) {
                double y = .17 + i / 27.0 * .78;
                tree.add(new Point(y * 450 + 48, radiusAt(y) + 9, i * GOLDEN_ANGLE, '@',
                        i % 4 == 0 ? 220 : 203, ORNAMENTS_AT + (1 - y) * 1.5, 7));
            }
            for (int i = 0; i < 120; i++) {
                double y = .06 + i / 120.0 * .92;
                tree.add(new Point(y * 450 + 48, radiusAt(y) + 16, i * GOLDEN_ANGLE, '*', 230,
                        LIGHTS_AT + random.nextDouble() * 1.1, 4));
            }
        }

        String renderFrame(double time, boolean fullClear) {
            Arrays.fill(characters, ' ');
            Arrays.fill(depth, Double.NEGATIVE_INFINITY);
            sine = Math.sin(time * Math.PI / 10);
            cosine = Math.cos(time * Math.PI / 10);
            drawSnow(time);
            if (time >= BRANCHES_AT) {
                for (int y = 455; y <= 525; y += 8) {
                    for (int x = -12; x <= 12; x += 6) {
                        plot(x, y, -20, '#', 137, 0);
                    }
                }
            }
            for (Point point : tree) {
                if (time >= point.birth) {
                    drawPoint(point, time);
                }
            }
            drawGifts(time);
            if (time >= STAR_AT) {
                drawStar(time);
            }
            drawMessage(time);
            return buildFrame(fullClear);
        }

        private void drawSnow(double time) {
            int flakeCount = Math.min(snow.length, Math.max(45, characters.length / 27));
            for (int i = 0; i < flakeCount; i++) {
                double[] flake = snow[i];
                double x = (flake[0] + Math.sin(time * .3 + flake[3]) * .018 + 1) % 1;
                double y = (flake[1] + time * flake[2]) % 1;
                put((int) (x * width), (int) (y * height), -1000,
                        i % 8 == 0 ? '+' : i % 4 == 0 ? '*' : '.', i % 8 == 0 ? 253 : i % 4 == 0 ? 248 : 242);
            }
            double radius = Math.min(width / 2.0 - 1, 396 * xScale);
            for (int row = (int) (475 * yScale); row < height; row++) {
                double y = (row / yScale - 556) / 87;
                int side = (int) (radius * Math.sqrt(Math.max(0, 1 - y * y)));
                for (int x = -side; x <= side; x++) {
                    double edge = Math.hypot(x / radius, y);
                    int noise = Math.floorMod((x * 73856093) ^ (row * 19349663), 37);
                    int color = 236 + (int) (11 * smooth((1 - edge) * 2)) + noise % 3;
                    put(width / 2 + x, row, -1100, noise < 4 ? '+' : noise < 15 ? '-' : '.', color);
                }
            }
        }

        private void drawPoint(Point point, double time) {
            double sine = Math.sin(point.angle);
            double cosine = Math.cos(point.angle);
            double age = time - point.birth;
            double radius = point.radius * (.92 + .08 * smooth(age / .35));
            double x = radius * cosine;
            double z = radius * sine;
            double viewZ = z * this.cosine - x * this.sine;
            char glyph = point.glyph;
            int color = point.color;
            if (point.offset == 0 && age < .26) {
                glyph = '#';
                color = 255;
            } else if (point.offset == 0 && color == 77 && viewZ < radius * .45) {
                color = 71;
            } else if (point.offset == 4 && Math.sin(time * 2 + point.angle) > .35) {
                glyph = 'o';
                color = 221;
            }
            plot(x, point.y, z, glyph, color, point.offset);
            if (point.offset == 7 && height >= 32) {
                plot(x + this.cosine * 8, point.y, z + this.sine * 8, '%', color, point.offset);
                plot(x, point.y + 10, z, '%', color == 203 ? 167 : 178, point.offset);
            }
        }

        private void drawGifts(double time) {
            for (int i = 0; i < GIFTS.length; i++) {
                double reveal = smooth((time - GIFTS_AT - i * .25) / .5);
                if (reveal == 0) {
                    continue;
                }
                int[] gift = GIFTS[i];
                int center = width / 2 + (int) Math.round(gift[0] * xScale);
                int bottom = (int) Math.round(gift[1] * yScale);
                int side = Math.max(1, (int) Math.round(gift[2] * xScale));
                int tall = Math.max(1, (int) Math.round((gift[2] + 24) * yScale * reveal));
                double yaw = (time - GIFTS_AT) * (.85 + i * .09) + .4 + i * .7;
                for (int face = 0; face < 4; face++) {
                    double angle = yaw + face * Math.PI / 2;
                    double forward = Math.cos(angle);
                    double sideways = Math.sin(angle);
                    if (forward <= 0) continue;
                    int shade = forward > .7 ? gift[3] : gift[4];
                    for (int x = -side; x <= side; x++) {
                        int column = center + (int) Math.round(x * forward + side * sideways);
                        double z = side * forward - x * sideways;
                        int base = bottom + (int) Math.round(z * .22);
                        for (int y = 0; y <= tall; y++) {
                            boolean ribbon = x == 0 || y == tall / 2;
                            char glyph = y == tall ? '@' : (x + y) % 2 == 0 ? '#' : '%';
                            put(column, base - y, 300 + z, ribbon ? '=' : glyph, ribbon ? 222 : shade);
                        }
                    }
                }
                int bow = Math.max(1, (int) Math.round(Math.abs(Math.cos(yaw)) * side / 2));
                put(center - bow, bottom - tall - 1, 315, '@', 230);
                put(center + bow, bottom - tall - 1, 315, '@', 230);
            }
        }

        private void drawStar(double time) {
            double ignition = time - STAR_AT;
            int row = (int) Math.round(39 * yScale);
            int center = width / 2;
            int color = ignition < .25 ? 255 : Math.sin(time * 2.4) > .3 ? 230 : 222;
            String[] shape = height >= 34 ? STAR : SMALL_STAR;
            for (int ray = 0; ray < 8; ray++) {
                double angle = ray * Math.PI / 4;
                for (int distance = 6; distance <= height / 4; distance += 2) {
                    int x = (int) Math.round(Math.cos(angle) * distance * 1.4);
                    int y = (int) Math.round(Math.sin(angle) * distance * .65);
                    put(center + x, row + y, -700, "-\\|/".charAt(ray % 4), distance < 9 ? 179 : 58);
                }
            }
            for (int y = 0; y < shape.length; y++) {
                String line = shape[y];
                for (int x = 0; x < line.length(); x++) {
                    char glyph = line.charAt(x);
                    if (glyph != ' ') {
                        put(center + x - line.length() / 2, row + y - shape.length / 2, 1000, glyph, color);
                    }
                }
            }
        }

        private void drawMessage(double time) {
            int shown = Math.min(MESSAGE.length(), Math.max(0, (int) ((time - MESSAGE_AT) * 7)));
            int spacing = width >= 43 ? 2 : 1;
            int left = (width - 1 - (MESSAGE.length() - 1) * spacing) / 2;
            for (int x = left - 1; shown > 0 && x <= width - left; x++) {
                put(x, height - 2, 1500, ' ', 250);
            }
            for (int i = 0; i < shown; i++) {
                int color = MESSAGE_COLORS[((int) (i / 2.0 + time * .6)) % MESSAGE_COLORS.length];
                put(left + i * spacing, height - 2, 2000, MESSAGE.charAt(i), color);
            }
        }

        private void plot(double x, double y, double z, char glyph, int color, double offset) {
            double rotatedX = x * cosine + z * sine;
            double rotatedZ = z * cosine - x * sine;
            int column = width / 2 + (int) Math.round(rotatedX * xScale);
            int row = (int) Math.round((y + rotatedZ * .21) * yScale);
            put(column, row, rotatedZ + offset, glyph, color);
        }

        private void put(int column, int row, double z, char glyph, int color) {
            if (column < 0 || column >= width || row < 0 || row >= height) {
                return;
            }
            int index = row * width + column;
            if (z >= depth[index]) {
                depth[index] = z;
                characters[index] = glyph;
                colors[index] = color;
            }
        }

        private String buildFrame(boolean fullClear) {
            StringBuilder frame = new StringBuilder(width * height + 512);
            frame.append(SYNC_START).append(WRAP_OFF).append(HIDE_CURSOR).append(NIGHT_SKY);
            if (fullClear) {
                frame.append(CLEAR_ALL);
            }
            for (int r = 1; r < firstRow; r++) {
                frame.append(CSI).append(r).append(";1H").append(CSI).append("2K");
            }
            String leftPad = firstColumn > 1 ? " ".repeat(firstColumn - 1) : "";
            for (int row = 0; row < height; row++) {
                frame.append(CSI).append(firstRow + row).append(";1H");
                if (!leftPad.isEmpty()) {
                    frame.append(leftPad);
                }
                int color = -1;
                int end = (row + 1) * width;
                for (int index = row * width; index < end; index++) {
                    if (characters[index] != ' ' && colors[index] != color) {
                        color = colors[index];
                        frame.append(CSI).append("38;5;").append(color).append('m');
                    }
                    frame.append(characters[index]);
                }
                frame.append(CSI).append('K');
            }
            for (int r = firstRow + height; r <= rows; r++) {
                frame.append(CSI).append(r).append(";1H").append(CSI).append("2K");
            }
            frame.append(ConsoleUI.RESET).append(SYNC_END);
            return frame.toString();
        }
    }

    private static final class Point {
        private final double y;
        private final double radius;
        private final double angle;
        private final char glyph;
        private final int color;
        private final double birth;
        private final int offset;
        Point(double y, double radius, double angle, char glyph, int color, double birth, int offset) {
            this.y = y;
            this.radius = radius;
            this.angle = angle;
            this.glyph = glyph;
            this.color = color;
            this.birth = birth;
            this.offset = offset;
        }
    }
}
