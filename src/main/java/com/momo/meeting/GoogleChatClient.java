package com.momo.meeting;

import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.codec.BodyCodec;
import io.vertx.core.json.JsonObject;

public class GoogleChatClient {
    private final WebClient client;
    private final String webhook;

    public GoogleChatClient(Vertx vertx, String webhook) {
        this.client = WebClient.create(vertx);
        this.webhook = webhook;
    }

    public Future<Void> post(String text) {
        Promise<Void> promise = Promise.promise();
        JsonObject payload = new JsonObject().put("text", text);

        client.postAbs(webhook)
                .as(BodyCodec.string())
                .sendJsonObject(payload, ar -> {
                    if (ar.failed()) {
                        promise.fail(ar.cause());
                        return;
                    }
                    if (ar.result().statusCode() >= 300) {
                        promise.fail("Chat webhook error " + ar.result().statusCode() + ": " + ar.result().bodyAsString());
                        return;
                    }
                    promise.complete();
                });

        return promise.future();
    }
}
