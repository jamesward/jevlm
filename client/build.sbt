name := "jev-word-stream-client"

libraryDependencies += "org.scala-js" % "scalajs-dom_sjs1_3" % "2.8.1"

// its classes checked against the server's theme, without a stylesheet of its own: the server's has their CSS, from
// the linked script (one of its resources)
tailwind4sSource := (LocalRootProject / baseDirectory).value / "src" / "main" / "tailwind"
tailwind4sCompile / skip := true

// one script, `jevlm/jevlm.js`, in a directory the server takes its resources from
Compile / scalaJSModuleInitializers +=
  org.scalajs.linker.interface.ModuleInitializer.mainMethodWithArgs("Client", "main").withModuleID("jevlm")
// the release link (`fullLinkJS`, what goes in the server's jar): minified, without a source map
Compile / fullLinkJS / scalaJSLinkerConfig ~= (_.withSourceMap(false).withMinify(true))
Compile / fullLinkJS / scalaJSLinkerOutputDirectory := target.value / "linked" / "jevlm"

// it has no tests, and Scala.js runs tests unforked: the root's `fork` is for the server
fork := false

publish / skip := true
