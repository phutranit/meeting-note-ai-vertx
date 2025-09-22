package com.momo.meeting;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class DrivePollerVerticle extends AbstractVerticle {

  private final String dir;
  private final int pollSeconds;
  private final JsonObject config;
  private final AtomicBoolean busy = new AtomicBoolean(false);

  public DrivePollerVerticle(String dir, int pollSeconds, JsonObject config) {
    this.dir = dir;
    this.pollSeconds = pollSeconds;
    this.config = config;
  }

  @Override
  public void start(Promise<Void> startPromise) {
    try {
      Files.createDirectories(Path.of(dir));
    } catch (Exception e) {
      startPromise.fail(e);
      return;
    }

    vertx.setPeriodic(pollSeconds * 1000L, t -> scanOnce());
    scanOnce();
    System.out.println("👀 DrivePollerVerticle started, watching dir=" + dir);
    startPromise.complete();
  }

  private void scanOnce() {
    if (!busy.compareAndSet(false, true)) return;
    try (Stream<Path> files = Files.list(Path.of(dir))) {
      List<Path> reports = files
              .filter(p -> p.getFileName().toString().endsWith("_report.txt"))
              .filter(p -> !Files.exists(Path.of(p.toString() + ".done")))
              .collect(Collectors.toList());

      if (reports.isEmpty()) {
        System.out.println(">>> No *_report.txt found in " + dir);
        return;
      }

      System.out.println("📝 Found " + reports.size() + " report files");
      StringBuilder combined = new StringBuilder();

      for (Path p : reports) {
        String fname = p.getFileName().toString();
        String userTag = fname.replace("_report.txt", ""); // ví dụ: phu.tran1

        System.out.println("   + " + fname + " (tag=" + userTag + ")");
        String content = Files.readString(p, StandardCharsets.UTF_8);

        combined.append("\n[Reporter: @").append(userTag).append("]\n");
        combined.append(content).append("\n");

        // Mark file done
        try { Files.createFile(Path.of(p.toString() + ".done")); } catch (Exception ignored) {}
      }

      processCombinedTranscript(combined.toString());

    } catch (Exception e) {
      e.printStackTrace();
    } finally {
      busy.set(false);
    }
  }


  private void processCombinedTranscript(String transcript) {
    AiSummarizer ai = new AiSummarizer(
            vertx,
            config.getJsonObject("openai").getString("apiKey")
    );
    GoogleChatClient chat = new GoogleChatClient(
            vertx,
            config.getJsonObject("google").getJsonObject("chat").getString("webhook")
    );

    ai.summarize(transcript)
            .compose(summary -> {
              // Lấy ngày hiện tại
              String today = java.time.LocalDate.now()
                      .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));

              // Bọc 1 header duy nhất + ngày
              String message = "*Meeting Summary - " + today + "*\n\n" + summary;
              return chat.post(message);
            });
  }
}
