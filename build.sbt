import sbt.url
import xerial.sbt.Sonatype.GitHubHosting

name := "plasma-toolkit"
organization := "io.github.k-singh"
version := "1.1.0"

val scala212 = "2.12.20"
val scala213 = "2.13.16"

scalaVersion := scala212
crossScalaVersions := Seq(scala212, scala213)
ThisBuild / version      := "1.1.0"
libraryDependencies ++= Seq(
  "org.scorexfoundation" %% "sigma-state" % "6.0.2",
  "org.ergoplatform" %% "ergo-wallet" % "6.0.0",
  "org.ergoplatform" %% "ergo-appkit" % "6.0.0",
  "org.scalatest" %% "scalatest" % "3.2.14" % "test",
  "com.squareup.okhttp3" % "okhttp" % "3.12.0",
  "com.google.code.findbugs" % "jsr305" % "3.0.2",
  "io.gsonfire" % "gson-fire" % "1.8.3" % "compile",
  "io.swagger.core.v3" % "swagger-annotations" % "2.0.0",
  "com.squareup.retrofit2" % "retrofit" % "2.6.2",
  "com.squareup.retrofit2" % "converter-scalars" % "2.6.2",
  "com.squareup.retrofit2" % "converter-gson" % "2.6.2"
)
libraryDependencies ++= Seq(
  "javax.xml.bind" % "jaxb-api" % "2.4.0-b180830.0359",
  "org.ethereum" % "leveldbjni-all"     % "1.18.3",
  "org.iq80.leveldb" % "leveldb" % "0.12",
)

resolvers ++= Seq(
  "Sonatype Releases" at "https://oss.sonatype.org/content/repositories/releases/",
  "SonaType" at "https://oss.sonatype.org/content/groups/public",
  "Repo for leveldbjni-all" at "https://gitlab.com/api/v4/projects/61211221/packages/maven",
  "Typesafe maven releases" at "https://dl.bintray.com/typesafe/maven-releases/",
  "Sonatype Snapshots" at "https://oss.sonatype.org/content/repositories/snapshots/"
)



assemblyMergeStrategy in assembly := {
  case "logback.xml" => MergeStrategy.first
  case x if x.endsWith("module-info.class") => MergeStrategy.discard
  case PathList("org", "bouncycastle", xs @ _*) => MergeStrategy.first
  case PathList("org", "iq80", "leveldb", xs @ _*) => MergeStrategy.first
  case PathList("org", "bouncycastle", xs @ _*) => MergeStrategy.first
  case PathList("javax", "activation", xs @ _*) => MergeStrategy.last
  case PathList("javax", "annotation", xs @ _*) => MergeStrategy.last
  case other => (assemblyMergeStrategy in assembly).value(other)
}


assemblyJarName in assembly := s"plasma-${version.value}.jar"
assemblyOutputPath in assembly := file(s"./plasma-${version.value}.jar/")

