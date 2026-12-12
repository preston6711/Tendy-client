package dev.tendy.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the current song from the Spotify desktop app (no login) and fetches timed lyrics
 * from lrclib.net. All of it runs off the render thread.
 */
public final class Spotify {
    public record Track(String artist, String title, long positionMs, long durationMs,
                        boolean playing, long readAt) {
        public long now() {
            return playing ? positionMs + (System.nanoTime() - readAt) / 1_000_000L : positionMs;
        }

        String id() {
            return artist + "\n" + title;
        }
    }

    public record Line(long timeMs, String text) {}

    private static final Pattern LRC = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\](.*)");
    private static final String WINDOWS_SCRIPT = """
            param([int]$ParentId)
            [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
            Add-Type -AssemblyName System.Runtime.WindowsRuntime
            $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
                $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
                $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
            function Await($op, $type) {
                $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
                $task.Wait(-1) | Out-Null
                $task.Result
            }
            $managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
            $propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]
            $manager = Await ($managerType::RequestAsync()) $managerType
            while (Get-Process -Id $ParentId -ErrorAction SilentlyContinue) {
                $line = ''
                try {
                    $s = $manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
                    if ($s) {
                        $p = Await ($s.TryGetMediaPropertiesAsync()) $propsType
                        $t = $s.GetTimelineProperties()
                        $playing = [int]($s.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing')
                        $pos = $t.Position.TotalMilliseconds
                        if ($playing) { $pos += ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalMilliseconds }
                        $line = "{0}`t{1}`t{2}`t{3}`t{4}" -f $p.Artist, $p.Title, [long]$pos, [long]$t.EndTime.TotalMilliseconds, $playing
                    }
                } catch {}
                [Console]::WriteLine($line)
                Start-Sleep -Seconds 1
            }
            """;
    private static final String MAC_SCRIPT = """
            if application "Spotify" is running then
              tell application "Spotify"
                if player state is stopped then return ""
                set t to current track
                set p to 0
                if player state is playing then set p to 1
                return (artist of t) & tab & (name of t) & tab & (round (player position * 1000)) & tab & (duration of t) & tab & p
              end tell
            end if
            return ""
            """;

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    private static volatile Thread worker;
    private static volatile Process process;
    public static volatile Track track;
    public static volatile List<Line> lyrics = List.of();
    public static volatile String status = "Waiting for Spotify...";
    private static volatile String lyricsFor = "";

    static void sync(boolean wanted) {
        if (wanted && worker == null) {
            Thread thread = new Thread(Spotify::run, "tendy-spotify");
            thread.setDaemon(true);
            worker = thread;
            thread.start();
        } else if (!wanted && worker != null) {
            stop();
        }
    }

    static void stop() {
        Thread thread = worker;
        worker = null;
        if (thread != null) thread.interrupt();
        Process running = process;
        if (running != null) running.destroy();
        track = null;
        lyrics = List.of();
        lyricsFor = "";
        status = "Waiting for Spotify...";
    }

    private static boolean active() {
        return worker == Thread.currentThread();
    }

    private static void run() {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        try {
            if (os.contains("win")) {
                runWindows();
            } else {
                while (active()) {
                    if (os.contains("mac")) {
                        read(new ProcessBuilder("osascript", "-e", MAC_SCRIPT), 1);
                    } else {
                        read(new ProcessBuilder("playerctl", "-p", "spotify", "metadata", "--format",
                                "{{artist}}\t{{title}}\t{{position}}\t{{mpris:length}}\t{{status}}"), 1000);
                    }
                    Thread.sleep(1000);
                }
            }
        } catch (InterruptedException ignored) {
            // Module switched off.
        } catch (IOException e) {
            TendyClient.LOGGER.warn("Could not read Spotify", e);
            if (active()) status = "Can't read Spotify (see log)";
        }
    }

    private static void runWindows() throws IOException {
        Path script = FabricLoader.getInstance().getConfigDir().resolve("tendy-spotify.ps1");
        Files.writeString(script, WINDOWS_SCRIPT);
        read(new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                "-File", script.toString(), "-ParentId", Long.toString(ProcessHandle.current().pid())), 1);
        if (active()) status = "Spotify reader stopped. Toggle to retry";
    }

    /** Runs a command and handles each line of output. {@code unit} converts its times to milliseconds. */
    private static void read(ProcessBuilder builder, int unit) throws IOException {
        Process running = builder.redirectError(ProcessBuilder.Redirect.DISCARD).start();
        process = running;
        boolean any = false;
        try (BufferedReader out = new BufferedReader(
                new InputStreamReader(running.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while (active() && (line = out.readLine()) != null) {
                any = true;
                accept(line, unit);
            }
        } finally {
            running.destroy();
        }
        if (!any && active()) accept("", unit);
    }

    private static void accept(String line, int unit) {
        String[] part = line.split("\t");
        Track next = null;
        if (part.length == 5 && !part[1].isBlank()) {
            try {
                boolean playing = part[4].equals("1") || part[4].equals("Playing");
                next = new Track(part[0], part[1], Long.parseLong(part[2]) / unit,
                        Long.parseLong(part[3]) / unit, playing, System.nanoTime());
            } catch (NumberFormatException ignored) {
                // Spotify returned an incomplete line.
            }
        }
        track = next;
        if (next == null) {
            status = "Waiting for Spotify...";
        } else if (!next.id().equals(lyricsFor)) {
            fetch(next);
        } else if (!lyrics.isEmpty()) {
            status = "";
        }
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static void fetch(Track wanted) {
        String id = wanted.id();
        lyricsFor = id;
        lyrics = List.of();
        status = "Finding lyrics...";
        URI uri = URI.create("https://lrclib.net/api/search?track_name=" + encode(wanted.title())
                + "&artist_name=" + encode(wanted.artist().split(",")[0]));
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15))
                .header("User-Agent", "TendyClient/1.1").build();
        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).whenComplete((response, error) -> {
            if (!id.equals(lyricsFor)) return; // The song changed while we were waiting.
            List<Line> found = List.of();
            try {
                if (error == null && response.statusCode() == 200) found = choose(response.body(), wanted);
            } catch (RuntimeException e) {
                TendyClient.LOGGER.warn("Unexpected lyrics response", e);
            }
            lyrics = found;
            status = error != null ? "Lyrics service unreachable" : found.isEmpty() ? "No timed lyrics found" : "";
        });
    }

    /** Picks the timed result whose length is closest to the song that is playing. */
    private static List<Line> choose(String body, Track wanted) {
        String best = null;
        double closest = Double.MAX_VALUE;
        for (JsonElement element : JsonParser.parseString(body).getAsJsonArray()) {
            JsonObject result = element.getAsJsonObject();
            JsonElement synced = result.get("syncedLyrics");
            JsonElement length = result.get("duration");
            if (synced == null || synced.isJsonNull() || length == null || length.isJsonNull()) continue;
            double off = Math.abs(length.getAsDouble() - wanted.durationMs() / 1000.0);
            if (off < closest) {
                closest = off;
                best = synced.getAsString();
            }
        }
        if (best == null || (wanted.durationMs() > 0 && closest > 5)) return List.of();
        List<Line> lines = new ArrayList<>();
        best.lines().forEach(raw -> {
            Matcher m = LRC.matcher(raw);
            if (m.matches()) {
                long time = Long.parseLong(m.group(1)) * 60_000
                        + Math.round(Double.parseDouble(m.group(2)) * 1000);
                lines.add(new Line(time, m.group(3).trim()));
            }
        });
        return List.copyOf(lines);
    }
}
