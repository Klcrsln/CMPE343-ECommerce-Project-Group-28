package util;

import model.Order;
import model.OrderItem;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Interactive Swing/Graphics2D particle-study Easter egg launched when a customer purchases
 * a "Mona Lisa" item. Disposes cleanly when closed without affecting the terminal session.
 */
public final class MonaLisaEasterEgg {

    private static final String ASSET_PATH = "assets/monalisa.png";

    private MonaLisaEasterEgg() {
    }

    /**
     * Standalone preview entry point for testing the Mona Lisa particle window directly.
     *
     * @param args unused command-line arguments
     */
    public static void main(String[] args) {
        launchWindow();
    }

    /**
     * Checks whether the completed order includes a "Mona Lisa" item and opens the particle window if supported.
     *
     * @param order completed customer order
     * @return true if the Easter egg was triggered
     */
    public static boolean triggerIfPurchased(Order order) {
        if (order == null || order.getItems() == null) return false;
        for (OrderItem item : order.getItems()) {
            String name = item.getProductNameSnapshot();
            if (name != null && name.toLowerCase(Locale.ROOT).contains("mona lisa")) return launchWindow();
        }
        return false;
    }

    /**
     * Opens the interactive Mona Lisa particle animation window if a display and image asset are available.
     *
     * @return true if the animation window was scheduled to open
     */
    public static boolean launchWindow() {
        if (GraphicsEnvironment.isHeadless()) return false;
        BufferedImage portrait = loadPortraitImage();
        if (portrait == null) return false;

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("HepsiTrend Masterpiece Collection — Mona Lisa");
            ParticleCanvas canvas = new ParticleCanvas(portrait);
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setContentPane(canvas);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent e) { canvas.stopAnimation(); }
            });
            canvas.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "closeEasterEgg");
            canvas.getActionMap().put("closeEasterEgg", new AbstractAction() {
                private static final long serialVersionUID = 1L;
                @Override public void actionPerformed(ActionEvent e) { frame.dispose(); }
            });
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setAlwaysOnTop(true);
            frame.setVisible(true);
            frame.toFront();
            frame.requestFocus();
            Timer releaseTop = new Timer(800, e -> frame.setAlwaysOnTop(false));
            releaseTop.setRepeats(false);
            releaseTop.start();
        });
        return true;
    }

    private static BufferedImage loadPortraitImage() {
        try {
            File file = new File(ASSET_PATH);
            if (!file.isFile()) {
                File codeDir = new File(MonaLisaEasterEgg.class.getProtectionDomain()
                        .getCodeSource().getLocation().toURI()).getParentFile();
                if (codeDir != null) {
                    file = new File(codeDir, ASSET_PATH);
                }
            }
            return file.isFile() ? ImageIO.read(file) : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static final class ParticleCanvas extends JPanel implements ActionListener {
        private static final long serialVersionUID = 1L;
        private static final int WIDTH = 1000;
        private static final int HEIGHT = 820;
        private static final int SAMPLE_STEP = 3;

        private enum Phase { ASSEMBLE, HOLD, EXPLODE, PAUSE }

        private Phase phase = Phase.ASSEMBLE;
        private final List<Particle> particles = new ArrayList<>();
        private final List<Star> stars = new ArrayList<>();
        private final Random random = new Random();
        private final Timer timer;
        private long lastTime = System.nanoTime();
        private long phaseStart = System.currentTimeMillis();
        private final double imageX;
        private final double imageY;
        private final double imageW;
        private final double imageH;
        private double mouseX = -1000;
        private double mouseY = -1000;

        ParticleCanvas(BufferedImage source) {
            setPreferredSize(new Dimension(WIDTH, HEIGHT));
            setBackground(new Color(5, 6, 10));
            setFocusable(true);

            int w = source.getWidth();
            int h = source.getHeight();
            double scale = Math.min(460.0 / w, 670.0 / h);
            imageW = w * scale;
            imageH = h * scale;
            imageX = (WIDTH - imageW) / 2.0;
            imageY = (HEIGHT - imageH) / 2.0 - 8;

            buildParticles(source, w, h, scale);
            createStars();

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) { mouseX = e.getX(); mouseY = e.getY(); }
                @Override public void mouseDragged(MouseEvent e) { mouseMoved(e); }
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { restart(); }
            });
            timer = new Timer(16, this);
            timer.start();
        }

        void stopAnimation() {
            timer.stop();
        }

        private void buildParticles(BufferedImage source, int w, int h, double scale) {
            for (int y = 0; y < h; y += SAMPLE_STEP) {
                for (int x = 0; x < w; x += SAMPLE_STEP) {
                    Color original = new Color(source.getRGB(x, y));
                    float brightness = (original.getRed() * 0.299f
                            + original.getGreen() * 0.587f
                            + original.getBlue() * 0.114f) / 255f;
                    if (brightness < 0.045f && random.nextDouble() < 0.30) {
                        continue;
                    }
                    double tx = imageX + x * scale;
                    double ty = imageY + y * scale;
                    particles.add(new Particle(tx, ty, makeGold(original, brightness), random));
                }
            }
        }

        private static Color makeGold(Color c, float brightness) {
            int r = clamp((int) (c.getRed() * 0.42 + 190 * brightness + 38));
            int g = clamp((int) (c.getGreen() * 0.30 + 125 * brightness + 25));
            int b = clamp((int) (c.getBlue() * 0.18 + 35 * brightness + 8));
            return new Color(r, g, b);
        }

        private static int clamp(int n) {
            return Math.max(0, Math.min(255, n));
        }

        private void createStars() {
            for (int i = 0; i < 180; i++) {
                stars.add(new Star(random.nextDouble() * WIDTH, random.nextDouble() * HEIGHT,
                        0.4 + random.nextDouble() * 1.2, random.nextDouble() * Math.PI * 2));
            }
        }

        private void restart() {
            phase = Phase.ASSEMBLE;
            phaseStart = System.currentTimeMillis();
            for (Particle p : particles) {
                p.scatter(random, WIDTH, HEIGHT);
            }
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            long now = System.nanoTime();
            double dt = Math.min(2.0, (now - lastTime) / 16_666_667.0);
            lastTime = now;
            update(dt);
            repaint();
        }

        private void update(double dt) {
            long elapsed = System.currentTimeMillis() - phaseStart;
            switch (phase) {
                case ASSEMBLE:
                    for (Particle p : particles) p.assemble(dt, mouseX, mouseY);
                    if (elapsed > 3800) changePhase(Phase.HOLD);
                    break;
                case HOLD:
                    for (Particle p : particles) p.idle(dt, mouseX, mouseY);
                    if (elapsed > 4200) changePhase(Phase.EXPLODE);
                    break;
                case EXPLODE:
                    for (Particle p : particles) p.explode(dt);
                    if (elapsed > 2600) changePhase(Phase.PAUSE);
                    break;
                case PAUSE:
                    for (Particle p : particles) p.drift(dt);
                    if (elapsed > 650) restart();
                    break;
            }
        }

        private void changePhase(Phase next) {
            phase = next;
            phaseStart = System.currentTimeMillis();
            if (next == Phase.EXPLODE) {
                for (Particle p : particles) p.startExplosion(random);
            } else if (next == Phase.ASSEMBLE) {
                for (Particle p : particles) p.scatter(random, WIDTH, HEIGHT);
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
            drawBackground(g);
            drawFrameGlow(g);
            for (Particle p : particles) p.draw(g);
            drawCaption(g);
            g.dispose();
        }

        private void drawBackground(Graphics2D g) {
            g.setPaint(new GradientPaint(0, 0, new Color(8, 9, 14), 0, HEIGHT, new Color(2, 3, 6)));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            long t = System.currentTimeMillis();
            for (Star s : stars) {
                float alpha = (float) (0.18 + 0.35 * (0.5 + 0.5 * Math.sin(t / 700.0 + s.phase)));
                g.setColor(new Color(255, 194, 105, (int) (alpha * 255)));
                g.fill(new Ellipse2D.Double(s.x, s.y, s.size, s.size));
            }
            g.setColor(new Color(170, 105, 35, 13));
            g.fillOval((int) imageX - 90, (int) imageY - 60, (int) imageW + 180, (int) imageH + 120);
        }

        private void drawFrameGlow(Graphics2D g) {
            if (phase == Phase.EXPLODE || phase == Phase.PAUSE) return;
            int x = (int) imageX - 9, y = (int) imageY - 9;
            int w = (int) imageW + 18, h = (int) imageH + 18;
            g.setColor(new Color(229, 165, 75, 35));
            g.setStroke(new BasicStroke(5f));
            g.drawRect(x, y, w, h);
            g.setColor(new Color(236, 183, 105, 100));
            g.setStroke(new BasicStroke(1f));
            g.drawRect(x, y, w, h);
        }

        private void drawCaption(Graphics2D g) {
            g.setFont(new Font("Serif", Font.PLAIN, 17));
            g.setColor(new Color(220, 178, 112, 190));
            String title = "M O N A   L I S A";
            FontMetrics fm = g.getFontMetrics();
            g.drawString(title, (WIDTH - fm.stringWidth(title)) / 2, HEIGHT - 32);
            g.setFont(new Font("Monospaced", Font.PLAIN, 10));
            g.setColor(new Color(160, 139, 105, 125));
            String sub = "LEONARDO DA VINCI  |  PARTICLE STUDY  |  CLICK TO REPLAY  •  ESC TO CLOSE";
            g.drawString(sub, (WIDTH - g.getFontMetrics().stringWidth(sub)) / 2, HEIGHT - 14);
        }
    }

    private static final class Star {
        final double x, y, size, phase;
        Star(double x, double y, double size, double phase) {
            this.x = x; this.y = y; this.size = size; this.phase = phase;
        }
    }

    private static final class Particle {
        double x, y, tx, ty, vx, vy, size, phase;
        Color color;
        float alpha;

        Particle(double tx, double ty, Color color, Random r) {
            this.tx = tx;
            this.ty = ty;
            this.color = color;
            this.size = 1.15 + r.nextDouble() * 1.15;
            this.phase = r.nextDouble() * Math.PI * 2;
            scatter(r, ParticleCanvas.WIDTH, ParticleCanvas.HEIGHT);
        }

        void scatter(Random r, int w, int h) {
            double angle = r.nextDouble() * Math.PI * 2;
            double radius = 180 + r.nextDouble() * 430;
            x = w / 2.0 + Math.cos(angle) * radius;
            y = h / 2.0 + Math.sin(angle) * radius;
            vx = (r.nextDouble() - 0.5) * 3.5;
            vy = (r.nextDouble() - 0.5) * 3.5;
            alpha = 0.08f;
        }

        void assemble(double dt, double mx, double my) {
            x += (tx - x) * Math.min(0.24, 0.085 * dt);
            y += (ty - y) * Math.min(0.24, 0.085 * dt);
            alpha = Math.min(1f, alpha + 0.032f * (float) dt);
            repel(mx, my, 70, 1.8, dt);
        }

        void idle(double dt, double mx, double my) {
            double wave = Math.sin(System.currentTimeMillis() / 500.0 + phase) * 0.28;
            x += (tx + wave - x) * 0.018 * dt;
            y += (ty + Math.cos(phase + System.currentTimeMillis() / 650.0) * 0.3 - y) * 0.018 * dt;
            repel(mx, my, 75, 2.6, dt);
            alpha = Math.min(1f, alpha + 0.02f * (float) dt);
        }

        void repel(double mx, double my, double radius, double force, double dt) {
            double dx = x - mx, dy = y - my;
            double d2 = dx * dx + dy * dy;
            if (d2 < radius * radius && d2 > 0.1) {
                double d = Math.sqrt(d2);
                double f = (1 - d / radius) * force * dt;
                x += dx / d * f;
                y += dy / d * f;
            }
        }

        void startExplosion(Random r) {
            double angle = r.nextDouble() * Math.PI * 2, speed = 2.0 + r.nextDouble() * 8.0;
            vx = Math.cos(angle) * speed; vy = Math.sin(angle) * speed - (r.nextDouble() * 2.2);
        }

        void explode(double dt) {
            x += vx * dt; y += vy * dt;
            vx *= Math.pow(0.995, dt); vy = vy * Math.pow(0.995, dt) + 0.018 * dt;
            alpha = Math.max(0f, alpha - 0.0015f * (float) dt);
        }

        void drift(double dt) {
            x += vx * dt; y += vy * dt; alpha = Math.max(0f, alpha - 0.004f * (float) dt);
        }

        void draw(Graphics2D g) {
            if (alpha <= 0.01f) return;
            int a = Math.max(0, Math.min(255, (int) (alpha * 210)));
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), a));
            int d = Math.max(2, (int) Math.round(size));
            g.fillRect((int) x, (int) y, d, d);
        }
    }
}
