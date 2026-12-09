import sbt.*

object AppDependencies {

  private val bootstrapVersion = "10.9.0"
  private val mongoVersion     = "2.14.0"
  private val domainVersion    = "13.0.0"
  private val circeVersion = "0.14.17"

  private val compile: Seq[ModuleID] = Seq(
    "uk.gov.hmrc"             %% "bootstrap-backend-play-30" % bootstrapVersion,
    "uk.gov.hmrc.mongo"       %% "hmrc-mongo-play-30"        % mongoVersion,
    "uk.gov.hmrc"             %% "domain-play-30"            % domainVersion,
    "org.apache.pekko"        %% "pekko-connectors-csv"      % "1.0.2",
    "org.typelevel"           %% "cats-core"                 % "2.13.0",
    // CVE-2026-27830: pekko-quartz-scheduler -> quartz -> c3p0 pulls in com.mchange:c3p0. This should be removed when
    // pekko deps >= 1.2.x/1.3.x & scheduler upgrades to Quartz >= 2.5.0 which removes the c3p0 dependency
    ("io.github.samueleresca" %% "pekko-quartz-scheduler"    % "1.2.2-pekko-1.0.x")
      .exclude("com.mchange", "c3p0")
      .exclude("com.mchange", "mchange-commons-java")
  )

  private val test: Seq[ModuleID] = Seq(
    "uk.gov.hmrc"       %% "bootstrap-test-play-30"  % bootstrapVersion,
    "uk.gov.hmrc.mongo" %% "hmrc-mongo-test-play-30" % mongoVersion,
    "org.apache.pekko"  %% "pekko-testkit"           % "1.0.3",
    "uk.gov.hmrc"       %% "domain-test-play-30"     % domainVersion,
    // TODO: DO I NEED ALL OF THESE DEPS?
    "io.circe"          %% "circe-core"                    % circeVersion,
    "io.circe"          %% "circe-generic"                 % circeVersion,
    "io.circe"          %% "circe-parser"                  % circeVersion,
  ).map(_ % Test)

  def apply(): Seq[ModuleID] = compile ++ test

}
