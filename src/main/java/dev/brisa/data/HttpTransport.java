package dev.brisa.data;

import java.io.IOException;
import java.net.URI;

/// Minimal HTTP GET abstraction so clients can be tested against recorded responses.
@FunctionalInterface
public interface HttpTransport {

    /// Performs a GET request. Non-2xx statuses are returned, not thrown.
    ///
    /// @throws IOException on network failure or interruption
    Response get(URI uri) throws IOException;

    record Response(int status, String body) {

        public boolean isSuccess() {
            return status >= 200 && status < 300;
        }
    }
}
