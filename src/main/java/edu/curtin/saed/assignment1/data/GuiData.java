package edu.curtin.saed.assignment1.data;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.application.Platform;


// guiData being tracked across the whole simulation, locks are commented
public class GuiData {

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    
    private final AtomicInteger activeFlights = new AtomicInteger(0);
    private final AtomicInteger currentServices = new AtomicInteger(0);
    private final AtomicInteger totalCompletedTrips = new AtomicInteger(0);
    private final Label flightStatusLabel;
    private final Label serviceStatusLabel;
    private final Label completedTripsLabel;
    private final TextArea textArea;
    private final GridArea gridArea;

    public GuiData(TextArea textArea, GridArea gridArea, Label flightStatusLabel,
            Label serviceStatusLabel, Label completedTripsLabel) {
        this.textArea = textArea;
        this.gridArea = gridArea;
        this.flightStatusLabel = flightStatusLabel;
        this.serviceStatusLabel = serviceStatusLabel;
        this.completedTripsLabel = completedTripsLabel;
    }

    // --- READ ACCESS METHODS ---
    // These methods no longer need locks as AtomicInteger is thread-safe.
    public AtomicInteger getActiveFlights() {
        return activeFlights;
    }

    public AtomicInteger getCurrentServices() {
        return currentServices;
    }

    public AtomicInteger getTotalCompletedTrips() {
        return totalCompletedTrips;
    }

    // For non-thread-safe objects, locking is still necessary.
    public GridArea getGridArea() {
        lock.readLock().lock();
        try {
            return gridArea;
        } finally {
            lock.readLock().unlock();
        }
    }

    public TextArea getTextArea() {
        lock.readLock().lock();
        try {
            return textArea;
        } finally {
            lock.readLock().unlock();
        }
    }

    // --- WRITE ACCESS METHODS ---
    // These methods directly update gui values.

    public void updateStatusLabels() {
        // All UI updates MUST happen on the JavaFX Application Thread.
        Platform.runLater(() -> {
            flightStatusLabel.setText("Active Flights: " + activeFlights.get());
            serviceStatusLabel.setText("In Service: " + currentServices.get());
            completedTripsLabel.setText("Completed Trips: " + totalCompletedTrips.get());
        });
    }

    public void updateIconPosition(double x, double y, String iconCaption) {
        lock.writeLock().lock();
        try {
            for (GridAreaIcon icon : this.gridArea.getIcons()) {
                if (icon.getCaption().equals(iconCaption)) {
                    icon.setPosition(x, y);
                    break; // Stop iterating once found
                }
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void updateTextArea(String text) {
        Platform.runLater(() -> {
            lock.writeLock().lock();
            try {
                this.textArea.appendText(text + System.lineSeparator());
            } finally {
                lock.writeLock().unlock();
            }
        });
    }
}