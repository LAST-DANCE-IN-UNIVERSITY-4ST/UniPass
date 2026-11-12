package vn.unipass.service.impl;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.AbstractResource;

/**
 * A file that is still arriving from the storage service: the API forwards its bytes to the browser as they come, instead of
 * holding the whole file in memory first. The length is known from the storage response header. Read it once.
 * Source: .vibe/UNI-86/SPECS.md Q4 (C1: two hops in a row), PLAN.md D2.
 */
final class StreamedStorageResource extends AbstractResource {

    private final InputStream body;
    private final long contentLength;
    private final String filename;

    StreamedStorageResource(InputStream body, long contentLength, String filename) {
        this.body = body;
        this.contentLength = contentLength;
        this.filename = filename;
    }

    @Override
    public String getDescription() {
        return "streamed storage file [" + filename + "]";
    }

    @Override
    public String getFilename() {
        return filename;
    }

    @Override
    public long contentLength() {
        return contentLength;
    }

    // The default exists() opens and closes the stream to probe it, which would end the transfer before it starts.
    @Override
    public boolean exists() {
        return true;
    }

    @Override
    public boolean isOpen() {
        return true;
    }

    @Override
    public InputStream getInputStream() throws IOException {
        return body;
    }
}
