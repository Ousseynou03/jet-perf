package jet_perf


import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.language.postfixOps

object loginObject {

  val ACCESS_TOKEN_KEY = "access_token"

  val keycloakUrl: String = System.getProperty("keycloakUrl", "https://ssotest.interne.galerieslafayette.com")
  val userLogin: String = System.getProperty("login", "loginToSet")
  val userPassword: String = System.getProperty("password", "passwordToSet")


  val login =
    exec(
      http("Login")
        .post(keycloakUrl + "/auth/realms/GL-ENTREPRISE/protocol/openid-connect/token")
        .header("Content-Type", "application/x-www-form-urlencoded")
        .body(StringBody(
          "grant_type=password&username=$userLogin&password=$userPassword&client_id=jet-portal&client_secret=559dcbd4-6e5c-44b5-9c56-787c7316c8d1"
        ))
        .check(status.is(200))
        .check(jsonPath("$.access_token").saveAs(ACCESS_TOKEN_KEY))
    )


}
