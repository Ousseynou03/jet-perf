package jet_perf


import java.util.Date
import io.gatling.core.Predef._
import io.gatling.core.scenario.Simulation
import io.gatling.http.Predef._
import jet_perf.SearchScenarioObject.simpleSearch

import scala.concurrent.duration._
import scala.language.postfixOps


class JetSimulation extends Simulation {



  var lastLoginRequest: Long = 0;
  var lastRefreshRequest: Long = 0;
  var accessToken: String = null;
  var refreshToken: String = null;
  var expiresInRefreshToken: Long = 0;
  var expiresInAccessToken: Long = 0;

  private val nbTotalUser: Int = System.getProperty("nbUser", "50").toInt
  private val systemUnderTest: String = System.getProperty("systemUnderTest", "http://jet-ppd") // preprod
  private val rampDuration: FiniteDuration = FiniteDuration.apply(System.getProperty("rampDuration", "1").toInt, System.getProperty("rampUnit", "minutes"))
  private val testDuration: FiniteDuration = FiniteDuration.apply(System.getProperty("testDuration", "10").toInt, System.getProperty("testUnit", "minutes"))

  var httpConf = http
    .baseUrl(systemUnderTest)

  val login = scenario("Login").exec(loginObject.login)
  val searchScenario = scenario("Search")exec(SearchScenarioObject.simpleSearch)



  val scnJetSimulation = scenario("PerfJet")
    .feed(csv("data/dataInput.csv").random)
    .exec(login)
    .forever {
      exec(
        repeat(60) {
          exec(simpleSearch)
            .pause(1.second, 2.seconds)
        }
      )
    }


  setUp(
    scnJetSimulation.inject(
      rampUsers(nbTotalUser) during (rampDuration)
    )

  ).maxDuration(testDuration)
    .protocols(httpConf)
    .assertions(
      global.responseTime.percentile3.lt(2000),
      global.successfulRequests.percent.is(100)
    )


  private def isRefreshTokenExpired(): Boolean = {
    var isExpired: Boolean = true;

    if (expiresInRefreshToken != 0
      && refreshToken != null && refreshToken.nonEmpty) {
      isExpired = lastRefreshRequest + expiresInRefreshToken < new Date().getTime;
    }
    return isExpired;
  }

  private def needLogin(): Boolean = {
    var needLogin: Boolean = true;
    if (accessToken != null && accessToken.nonEmpty) {
      needLogin = isRefreshTokenExpired();
    }
    return needLogin;
  }

  private def needRefresh(): Boolean = {
    var needRefresh: Boolean = false;
    if (accessToken != null && accessToken.nonEmpty
      && expiresInAccessToken != 0
      && !needLogin()
    ) {
      needRefresh = lastLoginRequest + expiresInAccessToken > new Date().getTime;
    }
    return needRefresh;
  }

}
