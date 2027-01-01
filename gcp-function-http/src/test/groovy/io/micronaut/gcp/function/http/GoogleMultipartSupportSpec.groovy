package io.micronaut.gcp.function.http

import io.micronaut.core.bind.ArgumentBinder
import io.micronaut.core.convert.ConversionContext
import io.micronaut.core.type.Argument
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import io.micronaut.http.multipart.CompletedFileUpload
import io.micronaut.http.multipart.StreamingFileUpload
import spock.lang.Specification

import java.util.concurrent.Executor

class GoogleMultipartSupportSpec extends Specification {

    private static final Executor DIRECT = { Runnable r -> r.run() } as Executor

    void "a part does not bind to an argument that is not a file upload"() {
        expect:
        !GoogleMultipartSupport.bindFileUpload(Argument.of(String), "file", new MockGoogleHttpPart("file.txt", "Some text", "text/plain"), DIRECT).present
    }

    void "an unreadable part is rejected as a bad request for #type.simpleName"() {
        when:
        GoogleMultipartSupport.bindFileUpload(Argument.of(type), "file", new UnreadablePart(), DIRECT)

        then:
        HttpStatusException e = thrown()
        e.status == HttpStatus.BAD_REQUEST
        e.message == "Unable to read part [file]: boom"

        where:
        type << [CompletedFileUpload, StreamingFileUpload]
    }

    void "a streaming upload can be read when the part length is unknown"() {
        when:
        StreamingFileUpload upload = GoogleMultipartSupport.streamingFileUpload("file", new UnknownLengthPart(), DIRECT)

        then:
        upload.filename == "file.txt"
        upload.asInputStream().text == "Some text"
    }

    void "#binder.class.simpleName does not bind a request of another runtime"() {
        given:
        def context = ConversionContext.of(binder.argumentType())

        expect:
        binder.bind(context, HttpRequest.GET("/")).is(ArgumentBinder.BindingResult.UNSATISFIED)

        where:
        binder << [new GoogleCompletedFileUploadBinder(), new GoogleStreamingFileUploadBinder()]
    }

    void "a form field without a filename does not bind to #type.simpleName"() {
        expect:
        !GoogleMultipartSupport.bindFileUpload(Argument.of(type), "file", new MockGoogleHttpPart(null, "Some text", "text/plain"), DIRECT).present

        where:
        type << [CompletedFileUpload, StreamingFileUpload]
    }

    void "an invalid part content type is a bad request and opens no stream for #type.simpleName"() {
        given:
        def part = new CountingPart("test.txt", "Some text", "invalid")

        when:
        GoogleMultipartSupport.bindFileUpload(Argument.of(type), "file", part, DIRECT)

        then:
        HttpStatusException e = thrown()
        e.status == HttpStatus.BAD_REQUEST
        part.opened == 0

        where:
        type << [CompletedFileUpload, StreamingFileUpload]
    }

    static class CountingPart extends MockGoogleHttpPart {
        int opened

        CountingPart(String fileName, String text, String contentType) {
            super(fileName, text, contentType)
        }

        @Override
        InputStream getInputStream() throws IOException {
            opened++
            return super.getInputStream()
        }
    }

    static class UnreadablePart extends MockGoogleHttpPart {
        UnreadablePart() {
            super("file.txt", "", "text/plain")
        }

        @Override
        InputStream getInputStream() throws IOException {
            throw new IOException("boom")
        }
    }

    static class UnknownLengthPart extends MockGoogleHttpPart {
        UnknownLengthPart() {
            super("file.txt", "Some text", "text/plain")
        }

        @Override
        long getContentLength() {
            return -1
        }
    }
}
