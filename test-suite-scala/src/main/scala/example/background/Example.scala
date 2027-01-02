package example.background

import com.google.cloud.functions.BackgroundFunction
import com.google.cloud.functions.Context
import io.micronaut.gcp.function.GoogleFunctionInitializer
import jakarta.inject.Inject
import jakarta.inject.Singleton

import java.util
import scala.compiletime.uninitialized

class Example extends GoogleFunctionInitializer // <1>
  with BackgroundFunction[PubSubMessage]: // <2>

  @Inject
  var loggingService: LoggingService = uninitialized // <3>

  override def accept(message: PubSubMessage, context: Context): Unit =
    loggingService.logMessage(message)

class PubSubMessage:
  var data: String = uninitialized
  var attributes: util.Map[String, String] = uninitialized
  var messageId: String = uninitialized
  var publishTime: String = uninitialized

@Singleton
class LoggingService:

  def logMessage(message: PubSubMessage): Unit =
    // log the message
    ()
