package edu.curtin.saed.assignment1.tasks;

import java.util.concurrent.ExecutorService;

import edu.curtin.saed.assignment1.data.Airport;
import edu.curtin.saed.assignment1.data.GridAreaIcon;
import edu.curtin.saed.assignment1.data.GuiData;
import edu.curtin.saed.assignment1.data.Plane;
import javafx.application.Platform;
import javafx.geometry.Point2D;

public class FlightTask implements Runnable {
    private final Plane plane;
    private final GridAreaIcon departureAirportIcon;
    private final GridAreaIcon destinationAirportIcon;
    private final ExecutorService inServicePool;
    private final GuiData guiData;
    private static double speed = .2;
    private final Airport destinationAirport;

    public FlightTask(Plane plane, GridAreaIcon departureAirportIcon, GridAreaIcon destinationAirportIcon,
            ExecutorService inServicePool, GuiData guiData, Airport destinationAirport) {
        this.plane = plane;
        this.departureAirportIcon = departureAirportIcon;
        this.destinationAirportIcon = destinationAirportIcon;
        this.inServicePool = inServicePool;
        this.guiData = guiData;
        this.destinationAirport = destinationAirport;
    }

    @Override
    public void run() {

        // ... existing flight calculation and movement logic ...
        Point2D start = new Point2D(departureAirportIcon.getX(), departureAirportIcon.getY());
        Point2D end = new Point2D(destinationAirportIcon.getX(), destinationAirportIcon.getY());

        double totalDistance = start.distance(end);
        int numCycles = (int) Math.ceil(totalDistance / speed);
        double dx = (end.getX() - start.getX()) / numCycles;
        double dy = (end.getY() - start.getY()) / numCycles;

        Platform.runLater(() -> {
            plane.getIconPosition().setShown(true);
            guiData.getTextArea().appendText("P" + plane.getPlaneId() + " departed from A"
                    + departureAirportIcon.getCaption().substring(1) + " to A"
                    + destinationAirportIcon.getCaption().substring(1) + System.lineSeparator());
        });
        String planeCaption = plane.getIconPosition().getCaption();

        for (int i = 1; i <= numCycles; i++) {
            try {
                double newX = start.getX() + dx * i;
                double newY = start.getY() + dy * i;
                plane.getIconPosition().setPosition(newX, newY);
                Platform.runLater(() -> {
                    guiData.updateIconPosition(newX, newY, planeCaption);
                });
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Flight P" + plane.getPlaneId() + " task interrupted.");
                return;
            }
        }

        // Final position update to ensure the plane lands exactly on the airport.
        Platform.runLater(() -> {
            guiData.updateIconPosition(destinationAirportIcon.getX(), destinationAirportIcon.getY(), planeCaption);
            plane.getIconPosition().setShown(false);
            guiData.getTextArea().appendText("P" + plane.getPlaneId() + " landed at A"
                    + destinationAirportIcon.getCaption().substring(1) + System.lineSeparator());
        });
        guiData.getActiveFlights().decrementAndGet();

        // The plane has arrived. Now, submit the servicing task.
        InServiceTask serviceTask = new InServiceTask(plane, destinationAirport, guiData);
        guiData.getCurrentServices().incrementAndGet();
        inServicePool.submit(serviceTask);
    }
}