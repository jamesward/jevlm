// Jev Word Stream: the server (the root project) and its page script, Scala.js (`client`, not published). The root's
// bare settings are what both share (sbt 2 applies them to every project); `client/build.sbt` has the client's.

scalaVersion := "3.10.1"

scalacOptions ++= Seq(
  "-language:strictEquality",
  "-deprecation",
  "-Werror",
)

fork := true

addCommandAlias("dev", "~runReload")

// Agent Skills are extracted for coding agents and stay off the application classpath.
skillsJarsOutputDir := Some(file(".kiro/skills"))
libraryDependencies += "com.jamesward" % "skills" % "0.0.31" % Skills

// sbt-dotenv: the forked test JVM gets `.env`'s variables (TYPESAFE_API_KEY), so the live
// integration spec runs locally; `.env` is gitignored.
Test / envFileName := ".env"
Test / envVars := (Test / envFromFile).value

lazy val client = (project in file("client"))
  .enablePlugins(ScalaJSPlugin, Tailwind4sPlugin)

// The server: its stylesheet is compiled by tailwind4s from src/main/tailwind/jevlm.css, for the classes of its page
// and of the client's linked script (one of its resources); both are served as /static.
lazy val root = (project in file("."))
  .enablePlugins(JavaAppPackaging, Tailwind4sPlugin)
  .aggregate(client)
  .settings(
    name := "jev-word-stream",
    Compile / mainClass := Some("Main"),
    // `run` and `dev` run the server alone, not the client too
    run / aggregate := false,
    runReload / aggregate := false,
    libraryDependencies ++= Seq(
      "com.jamesward" %% "zio-decisions" % "0.2.0",

      "dev.zio" %% "zio-test" % ("dev.zio" %% "zio").version % Test,
      "dev.zio" %% "zio-test-sbt" % ("dev.zio" %% "zio").version % Test,
      "com.jamesward" %% "zio-evals" % "0.4.0" % Test,
    ),
    tailwind4sTarget := (Compile / resourceManaged).value / "jevlm",
    // the client's script, linked for release, as the resource `jevlm/jevlm.js`
    Compile / unmanagedResourceDirectories +=
      (client / Compile / fullLinkJS / scalaJSLinkerOutputDirectory).value.getParentFile,
    Compile / unmanagedResources := (Compile / unmanagedResources).dependsOn(client / Compile / fullLinkJS).value,
  )
