package jet_perf

import java.util.concurrent.TimeUnit

import io.gatling.core.Predef._
import io.gatling.http.Predef._



object SearchScenarioObject {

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
            "Bearer " + session(loginObject.ACCESS_TOKEN_KEY).as[String]
          })
          .check(status.is(200))
          .check(bodyString.transform(_.size > 1).is(true))
      )

}
