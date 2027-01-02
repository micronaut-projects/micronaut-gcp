import { ApplicationContext } from "java:io.micronaut.context";
import { MockPubSubEngine } from "java:io.micronaut.gcp.pubsub";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Map } from "java:java.util";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { MultipleProjectClient } from "../client/MultipleProjectClient";
import { Animal } from "../support/Animal";
import { TestPublisher } from "../TestPublisher";

// The samples that all subscribe to "animals", each in an application context of its own
@MicronautTest({ startApplication: false })
export class SubscribersTest {

    @Test
    async simpleSubscriber(): Promise<void> {
        await this.assertAcknowledged("SimpleSubscriberTest");
    }

    @Test
    async simpleSubscriberOfAnotherProject(): Promise<void> {
        const context = this.run("SimpleSubscriberTest");
        try {
            await context.getBean(MultipleProjectClient).sendEU(new Animal("dog"));
            Assertions.assertEquals(MockPubSubEngine.ACK, await context.getBean(MockPubSubEngine).reply("eu-project", "animals"));
        } finally {
            context.close();
        }
    }

    @Test
    async customHeaderSubscriber(): Promise<void> {
        await this.assertAcknowledged("CustomHeaderSubscriberTest");
    }

    @Test
    async customConfigurationSubscriber(): Promise<void> {
        await this.assertAcknowledged("CustomConfigurationSubscriberTest", "custom");
    }

    // The listener fails, and its error handler acknowledges the message
    @Test
    async errorHandlingSubscriber(): Promise<void> {
        await this.assertAcknowledged("ErrorHandlingSubscriberTest");
    }

    private run(specName: string): ApplicationContext {
        return ApplicationContext.run(Map.of("spec.name", specName, "gcp.project-id", "gcp-test-suite"));
    }

    private async assertAcknowledged(specName: string, configuration = ""): Promise<void> {
        const context = this.run(specName);
        try {
            const engine = context.getBean(MockPubSubEngine);
            Assertions.assertEquals(configuration, engine.subscriber("animals").getSubscriberConfiguration());
            await context.getBean(TestPublisher).sendAnimalWithCode(new Animal("dog"), 42);
            Assertions.assertEquals(MockPubSubEngine.ACK, await engine.reply("animals"));
        } finally {
            context.close();
        }
    }
}
