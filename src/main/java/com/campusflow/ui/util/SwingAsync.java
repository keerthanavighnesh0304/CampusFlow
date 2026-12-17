package com.campusflow.ui.util;

import com.campusflow.exception.CampusFlowException;

import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Executes service and database operations off the Swing Event Dispatch Thread (EDT)
 * using {@link SwingWorker}, managing busy UI state and surfacing {@link CampusFlowException}
 * errors safely back on the EDT.
 */
public final class SwingAsync {

    private SwingAsync() {
    }

    /**
     * Runs a background task with default error dialog handling and optional controls disabled while running.
     */
    public static <T> void run(Component parent,
                               Callable<T> backgroundTask,
                               Consumer<T> onSuccess,
                               JComponent... busyControls) {
        run(parent, backgroundTask, onSuccess, null, null, busyControls);
    }

    /**
     * Runs a background task on a {@link SwingWorker} thread, disabling {@code busyControls}
     * until completion and invoking callbacks strictly on the EDT.
     */
    public static <T> void run(Component parent,
                               Callable<T> backgroundTask,
                               Consumer<T> onSuccess,
                               Consumer<Throwable> onError,
                               Runnable onFinally,
                               JComponent... busyControls) {
        Runnable launch = () -> {
            setControlsEnabled(busyControls, false);
            Window window = resolveWindow(parent);
            if (window != null) {
                window.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            }

            SwingWorker<T, Void> worker = new SwingWorker<>() {
                @Override
                protected T doInBackground() throws Exception {
                    return backgroundTask.call();
                }

                @Override
                protected void done() {
                    T result = null;
                    Throwable failure = null;
                    try {
                        result = get();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        failure = ex;
                    } catch (ExecutionException ex) {
                        failure = ex.getCause() != null ? ex.getCause() : ex;
                    } finally {
                        if (window != null) {
                            window.setCursor(Cursor.getDefaultCursor());
                        }
                        setControlsEnabled(busyControls, true);
                        if (onFinally != null) {
                            onFinally.run();
                        }
                    }

                    if (failure != null) {
                        handleFailure(parent, failure, onError);
                    } else if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                }
            };
            worker.execute();
        };

        if (SwingUtilities.isEventDispatchThread()) {
            launch.run();
        } else {
            SwingUtilities.invokeLater(launch);
        }
    }

    public static void showInfo(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showError(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String title, String message) {
        int result = JOptionPane.showConfirmDialog(
                parent, message, title, JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return result == JOptionPane.YES_OPTION;
    }

    /**
     * Converts domain and unexpected exceptions into user-friendly error messages.
     */
    public static String formatErrorMessage(Throwable throwable) {
        if (throwable instanceof CampusFlowException) {
            return throwable.getMessage();
        }
        String message = throwable.getMessage();
        if (message != null && !message.isBlank()) {
            return "Unexpected error: " + message;
        }
        return "An unexpected error occurred while processing your request.";
    }

    private static void handleFailure(Component parent, Throwable cause, Consumer<Throwable> onError) {
        if (onError != null) {
            onError.accept(cause);
        } else {
            showError(parent, "Operation Failed", formatErrorMessage(cause));
        }
    }

    private static void setControlsEnabled(JComponent[] controls, boolean enabled) {
        if (controls == null) {
            return;
        }
        for (JComponent control : controls) {
            if (control != null) {
                control.setEnabled(enabled);
            }
        }
    }

    private static Window resolveWindow(Component component) {
        if (component == null) {
            return null;
        }
        return component instanceof Window w ? w : SwingUtilities.getWindowAncestor(component);
    }
}
