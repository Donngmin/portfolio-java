import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.util.*;

public class Portfolio {
    record Performance(String title, String videoId) {
        Performance {
            title = title.strip();
            if (title.isEmpty()) throw new IllegalArgumentException("공연 제목이 비어 있습니다.");
            if (!videoId.matches("[A-Za-z0-9_-]{11}"))
                throw new IllegalArgumentException("영상 ID는 영문, 숫자, -, _로 된 11자여야 합니다.");
        }

        static Performance fromLink(String title, String link) {
            URI uri = URI.create(link.strip());
            String host = Objects.toString(uri.getHost(), "").toLowerCase(Locale.ROOT);
            String path = Objects.toString(uri.getRawPath(), "");
            String id = "";
            if (Set.of("http", "https").contains(Objects.toString(uri.getScheme(), ""))) {
                if (host.equals("youtu.be") && path.startsWith("/")) {
                    id = path.substring(1);
                } else if (Set.of("youtube.com", "www.youtube.com", "m.youtube.com").contains(host)) {
                    if (path.equals("/watch")) {
                        for (String part : Objects.toString(uri.getRawQuery(), "").split("&")) {
                            if (part.startsWith("v=")) { id = part.substring(2); break; }
                        }
                    } else if (path.matches("/(shorts|embed|live)/[^/]+")) {
                        id = path.substring(path.lastIndexOf('/') + 1);
                    }
                }
            }
            return new Performance(title, id);
        }
    }

    static class Program {
        private final Map<String, Performance> videos = new LinkedHashMap<>();

        void add(Performance video) {
            if (videos.putIfAbsent(video.videoId(), video) != null)
                throw new IllegalArgumentException("이미 등록한 공연 영상입니다.");
        }

        List<Performance> entries() { return List.copyOf(videos.values()); }
    }

    static class Page {
        private final String template;
        Page(String template) { this.template = template; }

        String render(Program program) {
            StringBuilder cards = new StringBuilder();
            for (Performance video : program.entries()) {
                String title = video.title().replace("&", "&amp;").replace("<", "&lt;")
                        .replace(">", "&gt;").replace("\"", "&quot;");
                cards.append("""
                    <div class="performance">
                      <iframe class="band-player" title="%s" src="https://www.youtube-nocookie.com/embed/%s"
                        loading="lazy" referrerpolicy="strict-origin-when-cross-origin" allowfullscreen></iframe>
                      <a href="https://www.youtube.com/watch?v=%s">%s · YouTube에서 보기 ↗</a>
                    </div>
                    """.formatted(title, video.videoId(), video.videoId(), title));
            }
            return template.replace("<!-- PERFORMANCES -->",
                    cards.isEmpty() ? "<p>등록된 공연 영상이 없습니다.</p>" : cards.toString());
        }
    }

    public static void main(String[] args) throws Exception {
        Path data = Path.of(args.length > 0 ? args[0] : "performances.tsv");
        Path output = Path.of(args.length > 1 ? args[1] : "docs/index.html");
        Program program = new Program();
        int row = 0;
        for (String line : Files.readAllLines(data, StandardCharsets.UTF_8)) {
            row++;
            if (line.isBlank()) continue;
            try {
                String[] fields = line.split("\t", -1);
                if (fields.length != 2) throw new IllegalArgumentException("제목과 주소를 탭으로 구분하세요.");
                program.add(Performance.fromLink(fields[0], fields[1]));
            } catch (IllegalArgumentException e) {
                System.err.println(row + "행: " + e.getMessage());
                System.exit(1);
            }
        }
        Page page = new Page(Files.readString(Path.of("template.html")));
        Files.writeString(output, page.render(program));
        System.out.println("생성 완료: " + output + " (공연 " + program.entries().size() + "개)");
    }
}
