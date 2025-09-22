package com.momo.meeting;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.config.ConfigRetriever;
import io.vertx.config.ConfigRetrieverOptions;
import io.vertx.config.ConfigStoreOptions;
import io.vertx.core.VertxOptions;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.dns.AddressResolverOptions;
import io.vertx.core.json.JsonObject;

public class MainVerticle extends AbstractVerticle {

  public static void main(String[] args) {
    System.setProperty("java.net.preferIPv4Stack", "true");
    System.setProperty("java.net.preferIPv6Addresses", "false");
    System.setProperty("vertx.disableDnsResolver", "true");

    System.out.println(">>> MainVerticle.main() starting...");

    // Tăng DNS timeout và giảm số lần retry AAAA
    AddressResolverOptions resolverOptions = new AddressResolverOptions()
            .setQueryTimeout(20000)   // 20s DNS query timeout
            .setMaxQueries(1)         // chỉ query 1 lần (tránh AAAA + A lặp nhiều)
            .setOptResourceEnabled(false);
    VertxOptions options = new VertxOptions()
            .setAddressResolverOptions(
                    new AddressResolverOptions()
                            .setQueryTimeout(60000)
                            .setHostsValue(Buffer.buffer(""))  // disable custom hosts
                            .setServers(java.util.Collections.emptyList()) // disable Netty DNS servers
            );
    Vertx.vertx(options).deployVerticle(new MainVerticle(), ar -> {
      if (ar.succeeded()) {
        System.out.println(">>> MainVerticle deployed OK");
      } else {
        System.err.println(">>> Failed to deploy MainVerticle: " + ar.cause());
        ar.cause().printStackTrace();
      }
    });
  }

  @Override
  public void start(Promise<Void> startPromise) {
    ConfigStoreOptions fileStore = new ConfigStoreOptions()
            .setType("file")
            .setFormat("hocon")
            .setConfig(new JsonObject().put("path", "application.conf")); // nằm trong classpath

    ConfigRetriever retriever = ConfigRetriever.create(vertx,
            new ConfigRetrieverOptions().addStore(fileStore));

    retriever.getConfig(ar -> {
      if (ar.failed()) {
        System.err.println("❌ Failed to load config: " + ar.cause().getMessage());
        startPromise.fail(ar.cause());
      } else {
        JsonObject config = ar.result();
        String transcriptDir = config.getJsonObject("transcript").getString("dir", "data");
        int pollSeconds = config.getJsonObject("transcript").getInteger("pollSeconds", 15);

        vertx.deployVerticle(new DrivePollerVerticle(transcriptDir, pollSeconds, config))
                .onSuccess(id -> {
                  System.out.println("✅ Service started (dir=" + transcriptDir + ", poll=" + pollSeconds + "s)");
                  startPromise.complete();
                })
                .onFailure(err -> {
                  System.err.println("❌ Failed to deploy DrivePollerVerticle: " + err.getMessage());
                  err.printStackTrace();
                  startPromise.fail(err);
                });
      }
    });
  }
}
