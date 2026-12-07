package util;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

/**
 * ANSI-aware output wrapper that keeps fixed-width pages horizontally centered inside wider
 * terminals and replays the active page cleanly when the terminal window is resized.
 */
final class CenteredTerminalOutput {

    private static final int MAX_RECORDED_BYTES = 262_144;
    private static final File DEV_TTY = new File("/dev/tty");
    private static final Object RESIZE_LOCK = new Object();
    private static final AtomicBoolean RESIZE_PENDING = new AtomicBoolean(false);

    private static volatile int leftMargin;
    private static volatile int lastRenderedColumns = ConsoleUI.PAGE_WIDTH;
    private static volatile boolean animationActive;
    private static byte[] marginSpaces = new byte[0];
    private static CenteredOutputStream centeredOut;
    private static Thread resizeWatcher;

    private CenteredTerminalOutput() {
    }

    /**
     * Installs the centering wrapper on {@code System.out} and starts the terminal resize watcher.
     *
     * @param onPauseBeforeResize callback invoked before replaying the page on resize
     * @param onResumeAfterResize callback invoked after replaying when the pause callback returned true
     */
    static void install(BooleanSupplier onPauseBeforeResize, Runnable onResumeAfterResize) {
        if (centeredOut == null) {
            OutputStream raw = new BufferedOutputStream(new FileOutputStream(FileDescriptor.out), 8192);
            centeredOut = new CenteredOutputStream(raw);
            System.setOut(new PrintStream(centeredOut, true, StandardCharsets.UTF_8));
            startResizeWatcher(onPauseBeforeResize, onResumeAfterResize);
        }
        refreshLeftMargin();
    }

    /**
     * Recomputes the left margin from the current terminal width.
     *
     * @return horizontal left margin in spaces
     */
    static int refreshLeftMargin() {
        int cols = queryTerminalColumns();
        lastRenderedColumns = cols;
        leftMargin = Math.max(0, (cols - ConsoleUI.PAGE_WIDTH) / 2);
        return leftMargin;
    }

    /** @return current horizontal left margin in spaces */
    static int getLeftMargin() { return leftMargin; }

    /** Clears the buffered current-page snapshot. */
    static void resetRecordedPage() { if (centeredOut != null) centeredOut.resetRecordedPage(); }

    /** Marks that the cursor returned to column 1 of a new line after user input. */
    static void markLineStart() { if (centeredOut != null) centeredOut.markLineStart(); }

    /**
     * Toggles whether a multi-frame animation is active to pause page replay recording.
     *
     * @param active true while an animation is running
     */
    static void setAnimationActive(boolean active) {
        animationActive = active;
        if (centeredOut != null) centeredOut.setRecordingEnabled(!active);
    }

    /**
     * Suspends or resumes automatic horizontal margin injection.
     *
     * @param suspended true to bypass margin injection
     */
    static void setSuspended(boolean suspended) {
        if (centeredOut == null) return;
        if (suspended) centeredOut.suspendCentering();
        else centeredOut.resumeCentering();
    }

    /**
     * Writes raw UTF-8 text directly to the underlying terminal stream without margin injection.
     *
     * @param text raw ANSI text to write
     */
    static void writeRaw(String text) {
        if (centeredOut != null) {
            try {
                centeredOut.writeRaw(text.getBytes(StandardCharsets.UTF_8));
                return;
            } catch (IOException ignored) {
            }
        }
        System.out.print(text);
        System.out.flush();
    }

    private static void startResizeWatcher(BooleanSupplier onPauseBeforeResize, Runnable onResumeAfterResize) {
        if (resizeWatcher != null && resizeWatcher.isAlive()) {
            return;
        }
        if (System.console() == null && !"1".equals(System.getenv("HEPSITREND_IN_TERMINAL"))) {
            return;
        }
        installWinchSignal();
        resizeWatcher = new Thread(() -> {
            while (true) {
                try {
                    synchronized (RESIZE_LOCK) {
                        while (!RESIZE_PENDING.get()) {
                            RESIZE_LOCK.wait();
                        }
                    }
                    do {
                        RESIZE_PENDING.set(false);
                        Thread.sleep(75L);
                    } while (RESIZE_PENDING.get());

                    if (animationActive || centeredOut == null || centeredOut.isSuspended()
                            || !centeredOut.hasRecordedPage()) {
                        continue;
                    }
                    int newCols = queryTerminalColumns();
                    if (newCols == lastRenderedColumns) {
                        continue;
                    }
                    boolean shouldResume = onPauseBeforeResize != null && onPauseBeforeResize.getAsBoolean();
                    lastRenderedColumns = newCols;
                    leftMargin = Math.max(0, (newCols - ConsoleUI.PAGE_WIDTH) / 2);
                    centeredOut.replayCurrentPage();
                    if (shouldResume && onResumeAfterResize != null) {
                        onResumeAfterResize.run();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (IOException ignored) {
                }
            }
        }, "hepsitrend-resize-watcher");
        resizeWatcher.setDaemon(true);
        resizeWatcher.start();
    }

    private static void installWinchSignal() {
        try {
            Class<?> signalClass = Class.forName("sun.misc.Signal");
            Class<?> handlerClass = Class.forName("sun.misc.SignalHandler");
            Object winch = signalClass.getConstructor(String.class).newInstance("WINCH");
            Object handler = Proxy.newProxyInstance(
                    handlerClass.getClassLoader(),
                    new Class<?>[]{handlerClass},
                    (proxy, method, args) -> {
                        if ("handle".equals(method.getName())) {
                            RESIZE_PENDING.set(true);
                            synchronized (RESIZE_LOCK) {
                                RESIZE_LOCK.notifyAll();
                            }
                        }
                        return null;
                    }
            );
            signalClass.getMethod("handle", signalClass, handlerClass).invoke(null, winch, handler);
        } catch (Throwable ignored) {
        }
    }

    private static int queryTerminalColumns() {
        if (System.console() == null && !"1".equals(System.getenv("HEPSITREND_IN_TERMINAL"))) {
            return ConsoleUI.PAGE_WIDTH;
        }
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (!os.contains("win")) {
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
                        String[] parts = line == null ? new String[0] : line.trim().split("\\s+");
                        if (parts.length == 2) {
                            int columns = Integer.parseInt(parts[1]);
                            if (columns > 0) {
                                return columns;
                            }
                        }
                    }
                }
            } catch (IOException | NumberFormatException | SecurityException ignored) {
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                if (process != null && process.isAlive()) {
                    process.destroy();
                }
            }
        }
        String envCols = System.getenv("COLUMNS");
        if (envCols != null && !envCols.isBlank()) {
            try {
                int parsed = Integer.parseInt(envCols.trim());
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return "1".equals(System.getenv("HEPSITREND_IN_TERMINAL")) ? 132 : ConsoleUI.PAGE_WIDTH;
    }

    private static final class CenteredOutputStream extends OutputStream {

        private static final int STATE_NORMAL = 0;
        private static final int STATE_ESC = 1;
        private static final int STATE_CSI = 2;
        private static final int STATE_OSC = 3;
        private static final int STATE_OSC_ESC = 4;

        private final OutputStream delegate;
        private final ByteArrayOutputStream recordedPage = new ByteArrayOutputStream(8192);
        private boolean atLineStart = true;
        private int state = STATE_NORMAL;
        private int suspendedDepth;
        private boolean recordingEnabled = true;

        CenteredOutputStream(OutputStream delegate) {
            this.delegate = delegate;
        }

        synchronized void markLineStart() {
            if (!atLineStart && recordingEnabled && suspendedDepth == 0 && recordedPage.size() < MAX_RECORDED_BYTES) {
                recordedPage.write('\n');
            }
            atLineStart = true;
        }

        synchronized void resetRecordedPage() { recordedPage.reset(); }
        synchronized boolean hasRecordedPage() { return recordedPage.size() > 0; }
        synchronized boolean isSuspended() { return suspendedDepth > 0; }

        synchronized void setRecordingEnabled(boolean enabled) {
            recordingEnabled = enabled;
            if (!enabled) recordedPage.reset();
        }

        synchronized void suspendCentering() { suspendedDepth++; }

        synchronized void resumeCentering() {
            if (suspendedDepth > 0) suspendedDepth--;
            atLineStart = true;
            state = STATE_NORMAL;
        }

        synchronized void writeRaw(byte[] bytes) throws IOException {
            delegate.write(bytes);
            delegate.flush();
        }

        synchronized void replayCurrentPage() throws IOException {
            if (suspendedDepth > 0 || recordedPage.size() == 0) {
                return;
            }
            byte[] snapshot = recordedPage.toByteArray();
            delegate.write("\u001B[?7l\u001B[H\u001B[2J\u001B[3J".getBytes(StandardCharsets.UTF_8));
            atLineStart = true;
            state = STATE_NORMAL;
            for (byte b : snapshot) {
                writeByteCentered(b & 0xFF);
            }
            delegate.write("\u001B[?7h".getBytes(StandardCharsets.UTF_8));
            delegate.flush();
        }

        @Override
        public synchronized void write(int b) throws IOException {
            if (suspendedDepth > 0) {
                delegate.write(b);
                return;
            }
            int ch = b & 0xFF;
            if (recordingEnabled && recordedPage.size() < MAX_RECORDED_BYTES) {
                recordedPage.write(ch);
            }
            writeByteCentered(ch);
        }

        @Override
        public synchronized void write(byte[] b, int off, int len) throws IOException {
            if (suspendedDepth > 0) {
                delegate.write(b, off, len);
                return;
            }
            for (int i = 0; i < len; i++) {
                write(b[off + i]);
            }
        }

        @Override
        public synchronized void flush() throws IOException {
            delegate.flush();
        }

        private void writeByteCentered(int ch) throws IOException {
            switch (state) {
                case STATE_NORMAL:
                    if (ch == 0x1B) {
                        state = STATE_ESC;
                        delegate.write(ch);
                    } else if (ch == '\n' || ch == '\r') {
                        atLineStart = true;
                        delegate.write(ch);
                    } else {
                        if (atLineStart) {
                            writeMargin();
                            atLineStart = false;
                        }
                        delegate.write(ch);
                    }
                    break;
                case STATE_ESC:
                    delegate.write(ch);
                    if (ch == '[') {
                        state = STATE_CSI;
                    } else if (ch == ']') {
                        state = STATE_OSC;
                    } else {
                        state = STATE_NORMAL;
                    }
                    break;
                case STATE_CSI:
                    delegate.write(ch);
                    if (ch >= 0x40 && ch <= 0x7E) {
                        state = STATE_NORMAL;
                        if (ch == 'H' || ch == 'f' || ch == 'J') {
                            atLineStart = true;
                        }
                    }
                    break;
                case STATE_OSC:
                    delegate.write(ch);
                    if (ch == 0x07) {
                        state = STATE_NORMAL;
                    } else if (ch == 0x1B) {
                        state = STATE_OSC_ESC;
                    }
                    break;
                case STATE_OSC_ESC:
                    delegate.write(ch);
                    state = STATE_NORMAL;
                    break;
                default:
                    state = STATE_NORMAL;
                    delegate.write(ch);
            }
        }

        private void writeMargin() throws IOException {
            int margin = leftMargin;
            if (margin <= 0) {
                return;
            }
            byte[] spaces = marginSpaces;
            if (spaces.length < margin) {
                spaces = new byte[margin];
                Arrays.fill(spaces, (byte) ' ');
                marginSpaces = spaces;
            }
            delegate.write(spaces, 0, margin);
        }
    }
}
