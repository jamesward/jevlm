import WordGeneration.*
import zio.*
import zio.http.*
import zio.stream.*
import zio.test.*

object MainRoutesSpec extends ZIOSpecDefault:
  private val fakeGenerator = new WordGenerator:
    def stream(prompt: Prompt): ZStream[Any, Nothing, ServerSentEvent[String]] =
      ZStream(
        ServerSentEvent("Hello", eventType = Some("word")),
        ServerSentEvent(".", eventType = Some("sentence")),
        ServerSentEvent("{}", eventType = Some("done")),
      )

  private def run(request: Request): UIO[Response] =
    ZIO.scoped(Main.routes.provide(fakeGenerator).runZIO(request))

  def spec = suite("Main routes")(
    test("streams generated actions as server-sent events") {
      for
        response <- run(Request.post("/api/generate", Body.fromString("Say hello")))
        body <- response.body.asString.orDie
      yield assertTrue(
        response.status.code == Status.Ok.code,
        body.contains("event: word"),
        body.contains("data: Hello"),
        body.contains("event: sentence"),
        body.contains("event: done"),
      )
    },
    test("serves the page with its compiled stylesheet and script") {
      for
        page <- run(Request.get("/")).flatMap(_.body.asString.orDie)
        css <- run(Request.get("/static/jevlm.css"))
        cssBody <- css.body.asString.orDie
        js <- run(Request.get("/static/jevlm.js"))
        jsBody <- js.body.asString.orDie
      yield assertTrue(
        page.contains("""href="/static/jevlm.css""""),
        page.contains("""src="/static/jevlm.js""""),
        css.status.code == Status.Ok.code,
        cssBody.contains(".bg-cyan-300"), // the page's
        cssBody.contains(".inline-block"), // the script's
        cssBody.contains(".word-token"), // the stylesheet's own
        js.status.code == Status.Ok.code,
        jsBody.contains("/api/generate"),
      )
    },
    test("rejects an empty prompt before invoking generation") {
      for
        response <- run(Request.post("/api/generate", Body.fromString("   ")))
        body <- response.body.asString.orDie
      yield assertTrue(
        response.status.code == Status.BadRequest.code,
        body == "Enter a message for Jev to respond to.",
      )
    },
  )
