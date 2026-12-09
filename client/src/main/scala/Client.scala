import Js.native
import com.jamesward.tailwind4s.tw
import org.scalajs.dom
import org.scalajs.dom.{AbortController, HTMLButtonElement, HTMLElement, HTMLTextAreaElement, HttpMethod, ReadableStream, RequestInit}

import scala.scalajs.js
import scala.scalajs.js.JSNumberOps.*
import scala.scalajs.js.typedarray.Uint8Array

/**
 * The page's script: it sends the message in `#prompt-form` to `/api/generate` and shows the words of the event stream
 * it answers with, as they come, in `#response`, with the run's state in `#connection` and its numbers in the metrics.
 */
object Client:

  def main(args: Array[String]): Unit = Page().listen()

/** The page's elements (by their ids) and the generation in progress. */
final class Page:
  // `#connection`'s classes in `UI`, and the state (`generating`, `complete`, `failed`) the stylesheet colors its dot by
  private val connectionClasses = tw"flex shrink-0 items-center gap-2 text-xs font-semibold text-slate-500"
  private val hidden = tw"hidden"
  private val tokenClasses = "word-token " + tw"inline-block"

  private def byId[A <: dom.Element](id: String): A = dom.document.getElementById(id).asInstanceOf[A]

  private val form = byId[SubmittableForm]("prompt-form")
  private val prompt = byId[HTMLTextAreaElement]("prompt")
  private val generate = byId[HTMLButtonElement]("generate")
  private val cancel = byId[HTMLElement]("cancel")
  private val responseBox = byId[HTMLElement]("response")
  private val errorBox = byId[HTMLElement]("error")
  private val responseStatus = byId[HTMLElement]("response-status")
  private val elapsed = byId[HTMLElement]("elapsed")
  private val responseCost = byId[HTMLElement]("response-cost")
  private val connection = byId[HTMLElement]("connection")

  private var controller: js.UndefOr[AbortController] = js.undefined
  private var timer: js.UndefOr[Int] = js.undefined
  private var startedAt = 0.0
  private var choiceCount = 0

  private def metric(id: String, value: String): Unit = byId[HTMLElement](id).textContent = value

  private def setState(state: String, label: String): Unit =
    connection.className = connectionClasses + " " + state
    connection.querySelector(".status-label").textContent = label

  private def showError(message: String): Unit =
    errorBox.textContent = message
    errorBox.classList.remove(hidden)

  private def clearError(): Unit =
    errorBox.textContent = ""
    errorBox.classList.add(hidden)

  private def resetResponse(): Unit =
    responseBox.innerHTML = ""
    choiceCount = 0
    responseCost.textContent = "$0.000000"
    metric("choices", "0")
    metric("latency", "—")
    metric("input-tokens", "0")
    metric("output-tokens", "0")

  private def appendToken(value: String, punctuation: Boolean): Unit =
    val token = dom.document.createElement("span")
    token.setAttribute("class", tokenClasses)
    token.textContent = value
    if !punctuation && responseBox.childNodes.length > 0 then responseBox.appendChild(dom.document.createTextNode(" "))
    responseBox.appendChild(token)
    choiceCount += 1
    metric("choices", "" + choiceCount)

  private def startClock(): Unit =
    startedAt = js.Date.now()
    elapsed.classList.remove(hidden)
    responseCost.classList.remove(hidden)
    timer = dom.window.setInterval(() => elapsed.textContent = ((js.Date.now() - startedAt) / 1000).toFixed(1) + "s", 100)

  private def stopClock(): Unit =
    timer.foreach(dom.window.clearInterval)
    timer = js.undefined

  private def finish(label: String, state: String): Unit =
    stopClock()
    controller = js.undefined
    generate.disabled = false
    cancel.classList.add(hidden)
    responseStatus.textContent = label
    setState(state, label)

  private def dispatch(eventName: String, data: String): Unit = eventName match
    case "word"     => appendToken(data, false)
    case "sentence" => appendToken(".", true)
    case "done" =>
      val summary = js.JSON.parse(data).asInstanceOf[Summary]
      metric("choices", "" + summary.turns)
      metric("latency", (summary.jevLatencyMs / 1000).toFixed(1) + "s")
      metric("input-tokens", "" + summary.inputTokens)
      metric("output-tokens", "" + summary.outputTokens)
      val cost = summary.estimatedCostUsd
      responseCost.textContent = "$" + (if js.typeOf(cost) == "number" then cost.asInstanceOf[Double] else 0.0).toFixed(6)
      finish("Response complete", "complete")
    case "error" =>
      showError(data)
      finish("Generation failed", "failed")
    case _ => ()

  /** One server-sent event: its `event:` line and its `data:` lines. */
  private def parseBlock(block: String): Unit =
    var eventName = "message"
    val data = js.Array[String]()
    block.native.split("\n").native.forEach: line =>
      if line.native.indexOf("event:") == 0 then eventName = line.native.slice(6).native.trim()
      else if line.native.indexOf("data:") == 0 then data.native.push(line.native.slice(5).native.replace(js.RegExp("^ "), "")): Unit
    if data.length > 0 then dispatch(eventName, data.native.join("\n"))

  /** The event stream's blocks (separated by a blank line), each dispatched as it's read. */
  private def consume(stream: ReadableStream[Uint8Array]): js.Promise[Unit] =
    val reader = stream.getReader()
    val decoder = new TextDecoder()
    var buffer = ""
    def read(): js.Promise[Unit] =
      reader.read().`then`[Unit]: chunk =>
        val bytes = if js.isUndefined(chunk.value) then new Uint8Array(0) else chunk.value
        val options = new TextDecodeOptions { val stream = !chunk.done }
        buffer += decoder.decode(bytes, options).native.replace(js.RegExp("\r\n", "g"), "\n")
        var boundary = buffer.native.indexOf("\n\n")
        while boundary >= 0 do
          parseBlock(buffer.native.slice(0, boundary))
          buffer = buffer.native.slice(boundary + 2)
          boundary = buffer.native.indexOf("\n\n")
        if chunk.done then
          if !buffer.native.trim().isEmpty then parseBlock(buffer)
          (): Unit | js.Thenable[Unit]
        else read()
    read()

  private def start(): Unit =
    controller.foreach(_.abort())
    val current = new AbortController()
    controller = current
    resetResponse()
    generate.disabled = true
    cancel.classList.remove(hidden)
    responseStatus.textContent = "Jev is choosing the next word…"
    setState("generating", "Generating")
    startClock()
    val headers = new dom.Headers()
    headers.append("content-type", "text/plain; charset=utf-8")
    headers.append("accept", "text/event-stream")
    val init = new RequestInit {}
    init.method = HttpMethod.POST
    init.headers = headers
    init.body = prompt.value
    init.signal = current.signal
    dom.fetch("/api/generate", init)
      .`then`[Unit]: result =>
        if !result.ok then
          result.text().`then`[Unit]: text =>
            js.Promise.reject(new js.Error(if text.isEmpty then "Could not start generation." else text)): js.Thenable[Unit]
        else if js.isUndefined(result.body) || result.body == null then
          js.Promise.reject(new js.Error("Streaming is not supported by this browser.")): js.Thenable[Unit]
        else
          consume(result.body).`then`[Unit]: _ =>
            if controller.isDefined && errorBox.textContent.isEmpty then finish("Response complete", "complete")
      .`catch`[Unit]: reason =>
        val failure = reason.asInstanceOf[Failure]
        if failure.name.getOrElse("") == "AbortError" then finish("Generation stopped", "")
        else
          showError(failure.message.filter(!_.isEmpty).getOrElse("Generation failed."))
          finish("Generation failed", "failed")

  def listen(): Unit =
    form.addEventListener(
      "submit",
      (event: dom.Event) =>
        event.preventDefault()
        clearError()
        if prompt.value.native.trim().isEmpty then showError("Enter a message for Jev to respond to.")
        else
          start(),
    )
    cancel.addEventListener("click", (_: dom.Event) => controller.foreach(_.abort()))
    prompt.addEventListener(
      "keydown",
      (event: dom.KeyboardEvent) => if (event.ctrlKey || event.metaKey) && event.key == "Enter" then form.requestSubmit(),
    )
