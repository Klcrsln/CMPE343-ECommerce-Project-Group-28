package util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Launches the application in a dedicated OS terminal tab or window on macOS, Windows and Linux
 * unless {@code --in-terminal} or {@code --inline} is specified.
 */
public final class TerminalLauncher {

    private static final String IN_TERMINAL_FLAG = "--in-terminal";
    private static final String INLINE_FLAG = "--inline";
    private static final String ENV_IN_TERMINAL = "HEPSITREND_IN_TERMINAL";
    private static final String[] FORWARDED_ENV_KEYS = {"DB_URL", "DB_USER", "DB_PASSWORD"};

    private TerminalLauncher() {
    }

    /**
     * Attempts to spawn the application inside a separate terminal tab/window when not already running in one.
     *
     * @param args command-line arguments passed to {@code Main}
     * @return {@code true} if a new terminal session was launched and the current process should exit;
     *         {@code false} if execution should continue in the current console
     */
    public static boolean relaunchIfNeeded(String[] args) {
        if ("1".equals(System.getenv(ENV_IN_TERMINAL))) {
            configureTerminalViewport();
            return false;
        }
        if (args != null) {
            for (String arg : args) {
                if (IN_TERMINAL_FLAG.equalsIgnoreCase(arg) || INLINE_FLAG.equalsIgnoreCase(arg)) {
                    configureTerminalViewport();
                    return false;
                }
            }
        }

        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            boolean launched;
            if (os.contains("mac")) {
                launched = launchOnMac();
            } else if (os.contains("win")) {
                launched = launchOnWindows();
            } else {
                launched = launchOnLinux();
            }

            if (launched) {
                System.out.println("✓ HepsiTrend launched in a dedicated Terminal session.");
                System.out.println("  (Tip: pass --inline to run inside the current console instead.)");
                return true;
            }
        } catch (Exception ignored) {
            // Fall back cleanly to the current console if no GUI terminal is available.
        }

        configureTerminalViewport();
        return false;
    }

    /**
     * Sets the terminal title and requests a comfortable browser-width viewport where supported.
     */
    private static void configureTerminalViewport() {
        System.out.print("\u001B]0;HepsiTrend — Online Marketplace\u0007");
        System.out.flush();
    }

    private static boolean launchOnMac() throws IOException {
        Path outDir = ensureLauncherDir();
        Path script = outDir.resolve("hepsitrend-session.command");

        String workDir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().toString();
        String javaBin = resolveJavaBinary(false);
        String classPath = resolveClassPath(workDir);

        StringBuilder sb = new StringBuilder();
        sb.append("#!/usr/bin/env bash\n");
        sb.append("cd ").append(shQuote(workDir)).append(" || exit 1\n");
        sb.append("export ").append(ENV_IN_TERMINAL).append("=1\n");
        for (String key : FORWARDED_ENV_KEYS) {
            String val = System.getenv(key);
            if (val != null && !val.isEmpty()) {
                sb.append("export ").append(key).append("=").append(shQuote(val)).append("\n");
            }
        }
        sb.append("printf '\\033]0;HepsiTrend — Online Marketplace\\007'\n");
        sb.append("printf '\\033[8;42;132t'\n");
        sb.append("clear\n");
        sb.append(shQuote(javaBin))
                .append(" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp ")
                .append(shQuote(classPath))
                .append(" Main ").append(IN_TERMINAL_FLAG).append("\n");
        sb.append("echo ''\n");
        sb.append("read -r -p '  Session closed. Press [Enter] to close this tab...'\n");

        Files.writeString(script, sb.toString(), StandardCharsets.UTF_8);
        File scriptFile = script.toFile();
        if (!scriptFile.setExecutable(true, false)) {
            scriptFile.setExecutable(true);
        }

        Process process = new ProcessBuilder("open", "-a", "Terminal", script.toAbsolutePath().toString())
                .start();
        try {
            return process.waitFor() == 0;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static boolean launchOnWindows() throws IOException {
        Path outDir = ensureLauncherDir();
        String workDir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().toString();
        String javaBin = resolveJavaBinary(true);
        String classPath = resolveClassPath(workDir);
        String wtExe = findWindowsTerminal();

        Path bat = outDir.resolve("hepsitrend-session.bat");
        StringBuilder sb = new StringBuilder();
        sb.append("@echo off\r\n");
        sb.append("chcp 65001 >nul\r\n");
        sb.append("title HepsiTrend - Online Marketplace\r\n");
        if (wtExe == null) {
            sb.append("mode con: cols=132 lines=42 >nul 2>nul\r\n");
        }
        sb.append("cd /d \"").append(workDir.replace("\"", "")).append("\"\r\n");
        sb.append("set \"").append(ENV_IN_TERMINAL).append("=1\"\r\n");
        for (String key : FORWARDED_ENV_KEYS) {
            String val = System.getenv(key);
            if (val != null && !val.isEmpty()) {
                sb.append("set \"").append(key).append("=").append(val.replace("\"", "")).append("\"\r\n");
            }
        }
        sb.append("cls\r\n");
        sb.append("\"").append(javaBin).append("\"")
                .append(" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8")
                .append(" -cp \"").append(classPath).append("\" Main ").append(IN_TERMINAL_FLAG).append("\r\n");
        sb.append("echo.\r\n");
        sb.append("pause\r\n");

        Files.writeString(bat, sb.toString(), StandardCharsets.UTF_8);

        if (wtExe != null) {
            new ProcessBuilder(
                    wtExe, "-w", "0", "new-tab",
                    "--title", "HepsiTrend — Online Marketplace",
                    "cmd.exe", "/c", bat.toAbsolutePath().toString()
            ).start();
            return true;
        }

        new ProcessBuilder(
                "cmd.exe", "/c", "start",
                "HepsiTrend - Online Marketplace",
                "cmd.exe", "/c", bat.toAbsolutePath().toString()
        ).start();
        return true;
    }

    private static boolean launchOnLinux() throws IOException {
        String display = System.getenv("DISPLAY");
        String wayland = System.getenv("WAYLAND_DISPLAY");
        if ((display == null || display.isBlank()) && (wayland == null || wayland.isBlank())) {
            return false;
        }

        Path outDir = ensureLauncherDir();
        Path script = outDir.resolve("hepsitrend-session.sh");
        String workDir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().toString();
        String javaBin = resolveJavaBinary(false);
        String classPath = resolveClassPath(workDir);

        StringBuilder sb = new StringBuilder();
        sb.append("#!/usr/bin/env bash\n");
        sb.append("cd ").append(shQuote(workDir)).append(" || exit 1\n");
        sb.append("export ").append(ENV_IN_TERMINAL).append("=1\n");
        sb.append("printf '\\033]0;HepsiTrend — Online Marketplace\\007'\n");
        sb.append("printf '\\033[8;42;132t'\n");
        sb.append("clear\n");
        sb.append(shQuote(javaBin))
                .append(" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp ")
                .append(shQuote(classPath))
                .append(" Main ").append(IN_TERMINAL_FLAG).append("\n");
        sb.append("echo ''\n");
        sb.append("read -r -p '  Session closed. Press [Enter] to close this tab...'\n");

        Files.writeString(script, sb.toString(), StandardCharsets.UTF_8);
        script.toFile().setExecutable(true, false);

        String cmdPath = script.toAbsolutePath().toString();
        String[][] candidates = {
                {"gnome-terminal", "--tab", "--title=HepsiTrend", "--", cmdPath},
                {"konsole", "--new-tab", "-e", cmdPath},
                {"xfce4-terminal", "--tab", "--title=HepsiTrend", "-e", cmdPath},
                {"x-terminal-emulator", "-e", cmdPath}
        };

        for (String[] candidate : candidates) {
            if (isOnPath(candidate[0])) {
                List<String> command = new ArrayList<>();
                for (String part : candidate) {
                    command.add(part);
                }
                new ProcessBuilder(command).start();
                return true;
            }
        }
        return false;
    }

    private static Path ensureLauncherDir() throws IOException {
        Path out = Paths.get(System.getProperty("user.dir", "."), "out");
        Files.createDirectories(out);
        return out;
    }

    private static String resolveJavaBinary(boolean windows) {
        String javaHome = System.getProperty("java.home");
        if (javaHome != null && !javaHome.isBlank()) {
            Path bin = Paths.get(javaHome, "bin", windows ? "java.exe" : "java");
            if (Files.exists(bin)) {
                return bin.toAbsolutePath().toString();
            }
        }
        return windows ? "java.exe" : "java";
    }

    private static String resolveClassPath(String workDir) {
        String raw = System.getProperty("java.class.path", "");
        if (raw.isBlank()) {
            return workDir + File.separator + "out" + File.pathSeparator + workDir + File.separator + "lib" + File.separator + "*";
        }
        String[] parts = raw.split(java.util.regex.Pattern.quote(File.pathSeparator));
        StringBuilder resolved = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            if (resolved.length() > 0) {
                resolved.append(File.pathSeparator);
            }
            if (part.endsWith("*")) {
                String dirPart = part.substring(0, part.length() - 1);
                Path base = dirPart.isEmpty() ? Paths.get(workDir) : Paths.get(dirPart);
                if (!base.isAbsolute()) {
                    base = Paths.get(workDir).resolve(base);
                }
                resolved.append(base.normalize().toAbsolutePath()).append(File.separator).append("*");
            } else {
                Path path = Paths.get(part);
                if (!path.isAbsolute()) {
                    path = Paths.get(workDir).resolve(path);
                }
                resolved.append(path.normalize().toAbsolutePath());
            }
        }
        return resolved.toString();
    }

    private static String findWindowsTerminal() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            Path wt = Paths.get(localAppData, "Microsoft", "WindowsApps", "wt.exe");
            if (Files.exists(wt)) {
                return wt.toAbsolutePath().toString();
            }
        }
        return isOnPath("wt.exe") ? "wt.exe" : null;
    }

    private static boolean isOnPath(String binary) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isBlank()) {
            return false;
        }
        for (String dir : pathEnv.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            if (dir != null && !dir.isBlank() && Files.exists(Paths.get(dir, binary))) {
                return true;
            }
        }
        return false;
    }

    private static String shQuote(String value) {
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }
}
