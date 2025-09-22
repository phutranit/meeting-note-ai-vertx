
# Meeting Note AI Assistant (Vert.x demo)

Google Meet (transcript) → AI summary + action items → push to Google Chat group (Hangouts).

## How it works
- Polls a local folder for new transcript `.txt` files (simulating Google Drive export after a Meet).
- Calls OpenAI to generate an Overview and Action Items.
- Posts the formatted message to a Google Chat webhook.
- Marks processed files with a `.done` suffix so they won't be re-processed.

> For Hackathon demo: drop your transcript text file into `data/` and run.

## Setup

1. **Java 17 + Maven** required.
2. Set environment variables:
```
export OPENAI_API_KEY=sk-xxxxx
export GOOGLE_CHAT_WEBHOOK=https://chat.googleapis.com/v1/spaces/XXXX/messages?key=XXXX&token=XXXX
export TRANSCRIPT_DIR=/mnt/data/meeting-note-ai-vertx/data
export POLL_SECONDS=10
```
3. Build & run:
```
cd /mnt/data/meeting-note-ai-vertx
mvn -q -e -DskipTests package
mvn exec:java
```

You should see the service scanning `/mnt/data/meeting-note-ai-vertx/data`, summarizing any new `.txt` file, and posting the message to your Google Chat group.

## Files
- `src/main/java/com/momo/meeting/MainVerticle.java` – boots the poller.
- `src/main/java/com/momo/meeting/DrivePollerVerticle.java` – scans folder for new transcripts.
- `src/main/java/com/momo/meeting/AiSummarizer.java` – calls OpenAI Chat Completions.
- `src/main/java/com/momo/meeting/GoogleChatClient.java` – posts to Chat webhook.
- `data/transcript_sample.txt` – sample transcript.

## Notes
- This demo uses a local folder to keep the hackathon flow simple and reliable. After the event, replace the poller with Google Drive API change notifications or a Google Apps Script that forwards newly created Meet transcript files to this backend.
- Model used: `gpt-4o-mini` (adjust if needed).
