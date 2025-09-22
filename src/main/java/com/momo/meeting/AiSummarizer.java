package com.momo.meeting;

import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.codec.BodyCodec;
import io.vertx.core.json.JsonObject;
import io.vertx.core.json.JsonArray;

public class AiSummarizer {
  private final WebClient client;
  private final String apiKey;

  public AiSummarizer(Vertx vertx, String apiKey) {
    this.client = WebClient.create(vertx);
    this.apiKey = apiKey;
  }

  public Future<String> summarize(String transcript) {

      String prompt =
              "Bạn là trợ lý AI. Hãy đọc transcript cuộc họp và trả về kết quả đúng format dưới đây, không thêm lời giải thích:\n\n"
                      + "\uD83D\uDCCC *Meeting Summary*\n\n"
                      + "*Overview*\n"
                      + "- Tối đa 3-6 gạch đầu dòng, ngắn gọn, súc tích\n\n"
                      + "*Action Items*\n"
                      + "1. **[Tên người]** → [Công việc] (Deadline nếu có)\n"
                      + "2. **[Tên người]** → [Công việc] (Deadline nếu có)\n\n"
                      + "Yêu cầu:\n"
                      + "- Viết bằng tiếng Việt, rõ ràng, dễ đọc\n"
                      + "- Dùng markdown đơn giản (in đậm, bullet, số thứ tự)\n"
                      + "- Không thêm phần mở đầu/kết luận ngoài format trên\n"
                      + "- Không bọc bằng JSON, không dùng thẻ HTML\n\n"
                      + "Transcript:\n"
                      + transcript;

      JsonObject payload = new JsonObject()
            .put("model", "gpt-4o-mini")
            .put("messages", new JsonArray()
                    .add(new JsonObject().put("role", "user").put("content", prompt)));

    Promise<String> promise = Promise.promise();

    client.postAbs("https://gpt5.shupremium.com/v1/chat/completions")
            .bearerTokenAuthentication(apiKey)
            .as(BodyCodec.jsonObject())
            .sendJsonObject(payload, ar -> {
              if (ar.failed()) {
                promise.fail(ar.cause());
                return;
              }
              var res = ar.result();
              if (res.statusCode() != 200) {
                promise.fail("OpenAI error " + res.statusCode() + ": " + res.bodyAsString());
                return;
              }
              String content = res.body().getJsonArray("choices").getJsonObject(0).getJsonObject("message").getString("content");
              promise.complete(content);
            });

    return promise.future();
  }
}
