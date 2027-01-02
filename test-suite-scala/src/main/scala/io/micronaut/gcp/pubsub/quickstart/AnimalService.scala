package io.micronaut.gcp.pubsub.quickstart

//tag::imports[]
import io.micronaut.gcp.pubsub.support.Animal
import jakarta.inject.Singleton
// end::imports[]

// tag::clazz[]
@Singleton
class AnimalService(animalClient: AnimalClient): // <1>

  def someBusinessMethod(animal: Animal): Unit =
    val serializedBody = serialize(animal)
    animalClient.send(serializedBody)

  private def serialize(animal: Animal): Array[Byte] = // <2>
    null
// end::clazz[]
