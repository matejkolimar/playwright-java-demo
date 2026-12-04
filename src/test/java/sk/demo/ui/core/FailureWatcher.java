package sk.demo.ui.core;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/** Tells BaseTest whether the test failed, before contexts are closed, so we keep artifacts only for failures. */
public class FailureWatcher implements AfterTestExecutionCallback {
    @Override
    public void afterTestExecution(ExtensionContext ctx) {
        Object instance = ctx.getRequiredTestInstance();
        if (instance instanceof BaseTest test) {
            test.finishTest(ctx.getExecutionException().isPresent(), ctx.getRequiredTestMethod().getName());
        }
    }
}
