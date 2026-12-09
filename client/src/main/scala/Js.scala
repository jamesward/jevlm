import scala.scalajs.js

/**
 * JavaScript's own string and array methods, typed. The script uses these rather than Scala's collections and regular
 * expressions, whose classes would be most of the linked script.
 */
object Js:

  @js.native
  trait StringMethods extends js.Object:
    def trim(): String = js.native
    def split(separator: String): js.Array[String] = js.native
    def slice(start: Int): String = js.native
    def slice(start: Int, end: Int): String = js.native
    def indexOf(s: String): Int = js.native
    def replace(pattern: js.RegExp, replacement: String): String = js.native

  @js.native
  trait ArrayMethods[A] extends js.Object:
    def forEach(f: js.Function1[A, Unit]): Unit = js.native
    def push(a: A): Int = js.native
    def join(separator: String): String = js.native

  // a JavaScript string or array is its own methods' receiver: the view costs nothing at runtime
  extension (s: String) inline def native: StringMethods = s.asInstanceOf[StringMethods]
  extension [A](as: js.Array[A]) inline def native: ArrayMethods[A] = as.asInstanceOf[ArrayMethods[A]]
