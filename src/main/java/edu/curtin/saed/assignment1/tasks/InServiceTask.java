package edu.curtin.saed.assignment1.tasks;

import edu.curtin.saed.assignment1.data.Airport;
import edu.curtin.saed.assignment1.data.GuiData;
import edu.curtin.saed.assignment1.data.Plane;
import edu.curtin.saed.assignment1.dontchange.StandardPlaneServicing;

public class InServiceTask implements Runnable {
    private final Plane plane;
    private final Airport airport;
    private volatile GuiData guiData;

    public InServiceTask(Plane plane, Airport airport, GuiData guiData) {
        this.plane = plane;
        this.airport = airport;
        this.guiData = guiData;
    }

    @Override
    public void run() {
        try {
            guiData.getTotalCompletedTrips().incrementAndGet();

            StandardPlaneServicing.service(this.airport.getAirportId(), this.plane.getPlaneId());

            this.airport.getPlanesAtAirport().put(plane);

            guiData.getCurrentServices().decrementAndGet();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Servicing for P" + plane.getPlaneId() + " was interrupted.");
        }
    }
}