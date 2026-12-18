package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support;

import app.krista.extension.executor.ExtensionResponse;
import app.krista.extension.executor.ExtensionResponseBuilder;

import java.util.Map;

/**
 * Builds {@link ExtensionResponse} consistently.
 *
 * <p>Note that a non-OK {@code Result Code} is still a <b>success</b> response here: the whole point
 * of the error contract is that the conversation branches on the code rather than on a thrown
 * exception. {@link #failure} is reserved for a genuine fault — bad input the platform let through,
 * or an unexpected exception.
 */
public final class ExtensionResponses {

    private ExtensionResponses() {
    }

    public static ExtensionResponse ok(Map<String, Object> values) {
        return new ExtensionResponseBuilder().success(values).build();
    }

    public static ExtensionResponse failure(String message, ExtensionResponse.Error.ExceptionType type) {
        ExtensionResponse.Error error =
                new ExtensionResponse.Error(message, System.currentTimeMillis(), type, "");
        return new ExtensionResponseBuilder().failure(error).build();
    }
}
