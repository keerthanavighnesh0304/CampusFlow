package com.campusflow.ui.util;

import com.campusflow.exception.ValidationException;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwingAsyncTest {

    @Test
    void runsTaskOffEdtInvokesSuccessOnEdtAndPreservesChainedDisableState() throws Exception {
        JButton actionButton = new JButton("Action");
        CountDownLatch chainedDone = new CountDownLatch(1);
        AtomicBoolean taskRanOnEdt = new AtomicBoolean(true);
        AtomicBoolean callbackRanOnEdt = new AtomicBoolean(false);
        AtomicBoolean disabledDuringChainedWorker = new AtomicBoolean(false);

        SwingUtilities.invokeAndWait(() -> SwingAsync.run(
                null,
                () -> {
                    taskRanOnEdt.set(SwingUtilities.isEventDispatchThread());
                    return "ok";
                },
                result -> {
                    callbackRanOnEdt.set(SwingUtilities.isEventDispatchThread());
                    assertTrue(actionButton.isEnabled(), "Controls should be restored before onSuccess runs");
                    SwingAsync.run(
                            null,
                            () -> {
                                Thread.sleep(80);
                                return "reloaded";
                            },
                            reloaded -> {
                                assertTrue(actionButton.isEnabled());
                                chainedDone.countDown();
                            },
                            actionButton
                    );
                    disabledDuringChainedWorker.set(!actionButton.isEnabled());
                },
                actionButton
        ));

        assertTrue(chainedDone.await(5, TimeUnit.SECONDS));
        assertFalse(taskRanOnEdt.get(), "Background task must not run on the EDT");
        assertTrue(callbackRanOnEdt.get(), "onSuccess callback must run on the EDT");
        assertTrue(disabledDuringChainedWorker.get(), "Chained SwingAsync call must keep button disabled");
        assertTrue(actionButton.isEnabled());
    }

    @Test
    void restoresControlsAndRoutesExceptionToOnErrorOnEdt() throws Exception {
        JButton actionButton = new JButton("Submit");
        CountDownLatch errorDone = new CountDownLatch(1);
        AtomicBoolean errorOnEdt = new AtomicBoolean(false);
        AtomicReference<String> message = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> SwingAsync.run(
                null,
                () -> {
                    throw new ValidationException("Invalid input");
                },
                ignored -> {
                },
                err -> {
                    errorOnEdt.set(SwingUtilities.isEventDispatchThread());
                    message.set(SwingAsync.formatErrorMessage(err));
                    assertTrue(actionButton.isEnabled());
                    errorDone.countDown();
                },
                null,
                actionButton
        ));

        assertTrue(errorDone.await(5, TimeUnit.SECONDS));
        assertTrue(errorOnEdt.get());
        assertEquals("Invalid input", message.get());
    }
}
