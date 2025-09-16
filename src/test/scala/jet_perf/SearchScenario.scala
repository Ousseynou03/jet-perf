package jet_perf

import java.util.concurrent.TimeUnit

import io.gatling.core.Predef._
import io.gatling.http.Predef._

import scala.concurrent.duration.FiniteDuration
import scala.util.Random


class SearchScenario() {

  val headers = Map(
    "Pragma" -> "no-cache"
  )

  val simpleSearch = exec(
        http("Recherche de tickets")
          .get(session =>
            "/jet-app/tickets?"+session("REQUEST").as[String]
          )
          .headers(headers)
          .header("Authorization", session=> {
            "Bearer " + session(JetSimulationObject.ACCESS_TOKEN_KEY).as[String]
          })
          .check(status.is(200))
          .check(bodyString.transform(_.size > 1).is(true))
      )

}

object JetSimulationObject extends JetSimulation{

}
