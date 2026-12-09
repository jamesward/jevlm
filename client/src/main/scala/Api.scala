import org.scalajs.dom

import scala.scalajs.js
import scala.scalajs.js.typedarray.Uint8Array

// The server's API as the page reads it, and the browser APIs scalajs-dom doesn't type.

/** The `done` event's data: `WordGenerator.Summary`'s JSON. */
@js.native
trait Summary extends js.Object:
  val turns: Double = js.native
  val jevLatencyMs: Double = js.native
  val inputTokens: Double = js.native
  val outputTokens: Double = js.native
  val estimatedCostUsd: js.Any = js.native // a number, or absent

/** `TextDecoder`, which decodes the event stream's bytes. */
@js.native
@js.annotation.JSGlobal
class TextDecoder() extends js.Object:
  def decode(input: Uint8Array, options: TextDecodeOptions): String = js.native

trait TextDecodeOptions extends js.Object:
  val stream: Boolean

/** `HTMLFormElement.requestSubmit()`, which submits the form as its submit button would. */
@js.native
trait SubmittableForm extends dom.HTMLFormElement:
  def requestSubmit(): Unit = js.native

/** What a failed fetch or stream read rejects with (an `Error` or `DOMException`). */
@js.native
trait Failure extends js.Object:
  val name: js.UndefOr[String] = js.native
  val message: js.UndefOr[String] = js.native
