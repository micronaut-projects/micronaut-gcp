package example

import com.google.cloud.functions.invoker.runner.Invoker
import io.micronaut.core.io.socket.SocketUtils

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import scala.util.Using

/**
 * Runs a function as Google Cloud does: the Functions Framework creates it with its no-argument constructor and passes
 * the event on to it.
 */
object FunctionsFramework:

  /**
   * @return The status of the response
   */
  def send(function: Class[?], signatureType: String, json: String, headers: (String, String)*): Int =
    val port = SocketUtils.findAvailableTcpPort()
    val invoker = Invoker(port, function.getName, signatureType, function.getClassLoader)
    invoker.startTestServer()
    try
      val request = HttpRequest.newBuilder(URI.create(s"http://localhost:$port/"))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(json))
      headers.foreach(request.header(_, _))
      Using.resource(HttpClient.newHttpClient()): client =>
        client.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode
    finally
      invoker.stopServer()
