# Eight cognitive games

[Documentation home](README.md) · [Android](android/README.md) · [Web](web/README.md)

The Games menu includes all eight modes below. Content is available offline once required configuration/photos have been cached. The first four use validated caregiver/AI configs from Room when available and bundled NER-themed fallback rounds otherwise. Identify Family needs valid cached cards/photos; it does not invent relatives when the cache is empty.

| Game | Stable game_mode | Cognitive domain | Rules and difficulty |
| --- | --- | --- | --- |
| Memory | MEMORY | MEMORY | Familiar details and recognition rounds; 2-up/1-down |
| Attention | ATTENTION | ATTENTION | Find a target/difference; 2-up/1-down |
| Daily routine | ROUTINE | ROUTINE | Recall sensible everyday steps; 2-up/1-down |
| Patterns | PATTERN | PATTERN | Continue a pattern; 2-up/1-down |
| Identify Family | FAMILY_FACE | FAMILY_FACE | Cached photo with four shuffled choices; 2-up/1-down |
| Word list · Delayed | WORDLIST_DELAYED | MEMORY | Study n words, three-second gap, choose n of n+2; n=1–6 |
| Picture sequence · Forward | PICTURES_FORWARD | MEMORY | Watch n distinct pictures sequentially, tap in order from n+2 choices; n=2–6 |
| N-back · Pictures · 1 back | NBACK_PICTURES_1 | MEMORY | Compare each picture with the immediately previous picture; fixed 1-back |

## Adaptive quizzes and family

Two consecutive correct answers raise the played level; one incorrect answer lowers it, clamped to 1–10. Domain state persists locally; changes queue adaptive_parameter.updated for web auto-adjust. An active quiz keeps a stable question/media snapshot while sync updates the cache. Generated payload parsing handles supported options/answer, target, sequence and grid forms; invalid/missing dynamic configs fall back rather than requiring online generation.

Family question types are who the person is or the person's relationship. Three distractors accompany the correct answer. Missing/unreadable photos are handled with an explanation; verify the family form/schema compatibility noted in the [web guide](web/README.md).

## Word list

Words are 4–8 letters. Study at your own pace, tap I'm ready, wait three seconds, choose exactly n words and Check. The answer is correct only when the full selected set equals the original set. Correct raises n by one; incorrect lowers it by one, within 1–6. Next round is explicit. The gap pauses in the background. Its saved level is independent of the original Memory staircase.

## Picture sequence

Start at n=2 on first use; later entries resume the independently saved level. Pictures appear one at a time for two seconds each. During recall the original sequence is hidden; choose each picture in order, Undo if necessary, then Check. Correct means exact full sequence equality. Correct raises n by one; wrong lowers it, within 2–6. Next round is explicit; presentation pauses when not resumed.

Ten compact bundled images are reused; presentation is 112 dp, choices 80 dp inside 112 dp buttons, selected-order thumbnails 48 dp. On wrong feedback the correct order is shown. No internet image fetch is needed.

## N-back

One warm-up picture is unscored. Each new picture is compared only with the immediately previous one, not the first picture. Same/Different is self-paced, with gentle feedback and explicit Next. Sessions contain twelve comparisons, six same and six different in shuffled order, followed by results/Play again. Difficulty remains 1-back; accuracy does not silently change it to 2-back.

## Speech and recording

The four original quizzes and Identify Family speak only when their circular Listen button is tapped. Prompt/feedback changes do not auto-speak. The other three games have no TTS controls. This is separate from reminder alarms, which announce automatically.

Answers record correctness, response latency and played level in Room/outbox. New uploads preserve game_mode and available latency_ms. The three newer games report within MEMORY but stay distinguishable by mode; they do not upload changes to the original Memory adaptive parameter. Local Room session rows themselves do not have a dedicated game_mode column; pending telemetry does.

Old Memory results already uploaded without mode stay legacy/unspecified. Do not fabricate their original game or missing response times. One scored answer can be one session record. See [sync architecture](architecture.md).

Sources: [Android game implementation](../android/app/src/main/java/com/sih26003/smriti/ui/games), [menu](../android/app/src/main/java/com/sih26003/smriti/MainActivity.kt), [web catalog](../web/src/lib/game-modes.ts).

