package jet_perf

import java.nio.charset.StandardCharsets
import java.util.Date
import io.gatling.core.Predef._
import io.gatling.core.body.StringBody
import io.gatling.core.scenario.Simulation
import io.gatling.http.Predef._

import scala.concurrent.duration._
import scala.language.postfixOps


class JetSimulation extends Simulation with SimulationConfig {

  val ACCESS_TOKEN_KEY = "access_token"
  val REFRESH_TOKEN_KEY = "refresh_token"
  val NEXT_LOGIN_KEY = "next_login"
  val NEXT_REFRESH_KEY = "next_refresh"

  var lastLoginRequest: Long = 0;
  var lastRefreshRequest: Long = 0;
  var accessToken: String = null;
  var refreshToken: String = null;
  var expiresInRefreshToken: Long = 0;
  var expiresInAccessToken: Long = 0;

  private val nbTotalUser: Int = System.getProperty("nbUser", "50").toInt
  private val systemUnderTest: String = System.getProperty("systemUnderTest", "http://jet-ppd") // preprod
  private val keycloakUrl: String = System.getProperty("keycloakUrl", "https://ssotest.interne.galerieslafayette.com")
  private val userLogin: String = System.getProperty("login", "loginToSet")
  private val userPassword: String = System.getProperty("password", "passwordToSet")
  private val rampDuration: FiniteDuration = FiniteDuration.apply(System.getProperty("rampDuration", "1").toInt, System.getProperty("rampUnit", "minutes"))
  private val testDuration: FiniteDuration = FiniteDuration.apply(System.getProperty("testDuration", "10").toInt, System.getProperty("testUnit", "minutes"))

  var httpConf = http
    .baseUrl(systemUnderTest)

  val login = exec(
    http("Login")
      .post(session =>
        keycloakUrl + "/auth/realms/GL-ENTREPRISE/protocol/openid-connect/token"
      )
      .header("Content-Type", "application/x-www-form-urlencoded")
      .body(StringBody("grant_type=password&username=" + userLogin + "&password=" + userPassword + "&client_id=jet-portal&client_secret=559dcbd4-6e5c-44b5-9c56-787c7316c8d1", StandardCharsets.UTF_8))
      .check(status.is(200))
      .check(jsonPath("$.access_token").saveAs(ACCESS_TOKEN_KEY))
//      .check(jsonPath("$.expires_in").saveAs(NEXT_LOGIN_KEY))
//      .check(jsonPath("$.refresh_token").saveAs(REFRESH_TOKEN_KEY))
//      .check(jsonPath("$.refresh_expires_in").saveAs(NEXT_REFRESH_KEY))
  )
//    .exec(session => {
//    accessToken = session.get(ACCESS_TOKEN_KEY).as[String]
//    refreshToken = session.get(REFRESH_TOKEN_KEY).as[String]
//    expiresInAccessToken= session.get(NEXT_LOGIN_KEY).as[String].toLong
//    expiresInRefreshToken= session.get(NEXT_REFRESH_KEY).as[String].toLong
//    lastLoginRequest = new Date().getTime()
//    lastRefreshRequest = new Date().getTime()
//    session
//  })
//  val refresh = exec(
//    http("Refresh")
//      .post(session =>
//        keycloakUrl + "/auth/realms/GL-POM/protocol/openid-connect/token"
//      )
//      .header("Content-Type", "application/x-www-form-urlencoded")
//      .body(new StringBody(session => "grant_type=refresh_token&refresh_token=" + session.get(REFRESH_TOKEN_KEY).as[String]))
//      .check(status.is(200))
//      .check(jsonPath("$.access_token").saveAs(ACCESS_TOKEN_KEY))
//      .check(jsonPath("$.expires_in").saveAs(NEXT_LOGIN_KEY))
//      .check(jsonPath("$.refresh_token").saveAs(REFRESH_TOKEN_KEY))
//      .check(jsonPath("$.refresh_expires_in").saveAs(NEXT_REFRESH_KEY))
//  )
//    .exec(session => {
//    accessToken = session.get(ACCESS_TOKEN_KEY).as[String]
//    refreshToken = session.get(REFRESH_TOKEN_KEY).as[String]
//    expiresInAccessToken= session.get(NEXT_LOGIN_KEY).as[Long]
//    expiresInRefreshToken= session.get(REFRESH_TOKEN_KEY).as[Long]
//    lastLoginRequest = new Date().getTime()
//    lastRefreshRequest = new Date().getTime()
//    session
//  })


  val scn = scenario("PerfJet")
    .feed(csv("data/dataInput.csv").random)
    .exec(login)
    .forever {
      exec(
        repeat(60) {
          exec(new SearchScenario().simpleSearch)
            .pause(1.second, 2.seconds)
        }
      )
    }


  setUp(
    scn.inject(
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
