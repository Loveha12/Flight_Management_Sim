package edu.curtin.saed.assignment1.tasks;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;

import edu.curtin.saed.assignment1.data.Airport;
import edu.curtin.saed.assignment1.data.GridAreaIcon;
import edu.curtin.saed.assignment1.data.GuiData;
import edu.curtin.saed.assignment1.data.Plane;
import edu.curtin.saed.assignment1.dontchange.StandardFlightRequests;
import javafx.application.Platform;
import javafx.scene.image.Image;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.List;
import java.util.Random;

public class AirportController implements Runnable {
    private final Airport airport;
    private final int nPlanesAtAirport;
    private final StandardFlightRequests flightRequester;
    private final ExecutorService inFlightPool;
    private final ExecutorService inServicePool;
    private volatile List<Airport> airportList;
    private volatile GuiData guiData;
    private final BlockingQueue<String> incomingRequestsQueue = new LinkedBlockingQueue<>();
    private static String poisonPill = "END_OF_REQUESTS";

    public AirportController(int airportId, int nPlanesAtAirport, int nAirports,
            ExecutorService inFlightPool, ExecutorService inServicePool,
            List<Airport> airportList, GuiData guiData) {
        this.guiData = guiData;
        this.nPlanesAtAirport = nPlanesAtAirport;
        this.inFlightPool = inFlightPool;
        this.inServicePool = inServicePool;
        this.airportList = airportList;
        this.airport = createAirport(airportId);
        this.flightRequester = new StandardFlightRequests(nAirports, airportId);
    }

    @Override
    public void run() {
        boolean running = true;
        System.out.println("Airport Id: " + airport.getAirportId() + " - operational");

        Platform.runLater(() -> {
            guiData.getTextArea()
                    .appendText("Airport Id: " + airport.getAirportId() + " - operational" + System.lineSeparator());
            guiData.getGridArea().getIcons().add(airport.getIconPosition());
            for (Plane plane : airport.getPlanesAtAirport()) {
                plane.getIconPosition().setShown(false);
                guiData.getGridArea().getIcons().add(plane.getIconPosition());
            }
        });

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            System.err.println(e);
        }

        // Starts the dedicated thread to generate flight requests
        Thread requesterGeneratorThread = new Thread(() -> {
            try {
                flightRequester.go();
            } catch (InterruptedException e) {
                System.err.println(
                        "Flight request generator for Airport " + airport.getAirportId() + " shut down gracefully.");
                Thread.currentThread().interrupt();
            }
        });
        requesterGeneratorThread.start();

        // Starts a dedicated thread to read from the pipe and add to our internal
        // queue.
        Thread flightRequestReaderThread = new Thread(() -> {
            try (BufferedReader reader = flightRequester.getBufferedReader()) {
                String destinationLine;
                while ((destinationLine = reader.readLine()) != null) {
                    incomingRequestsQueue.put(destinationLine);
                }
            } catch (IOException e) {
                System.err.println("Flight request reader for Airport " + airport.getAirportId()
                        + " encountered an error while reading: " + e.getMessage());
            } catch (InterruptedException e) {
                System.err.println(
                        "Flight request reader for Airport " + airport.getAirportId() + " shut down gracefully.");
                Thread.currentThread().interrupt();
            } finally {
                try {
                    incomingRequestsQueue.put(poisonPill);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        flightRequestReaderThread.start();

        // The main airport thread now consumes from the internal queue.
        try {
            while (running) {
                String destinationLine = incomingRequestsQueue.take();

                // Check for the poison pill to initiate graceful shutdown.
                if (destinationLine.equals(poisonPill)) {
                    System.out.println("Airport " + airport.getAirportId()
                            + " reader thread received poison pill. Shutting down.");
                    break;
                }

                try {
                    int destinationAirportId = Integer.parseInt(destinationLine);
                    int departureAirportId = airport.getAirportId();
                    FlightTask flightTask = new FlightTask(airport.getPlanesAtAirport().take(),
                            airportList.get(departureAirportId).getIconPosition(),
                            airportList.get(destinationAirportId).getIconPosition(), inServicePool, guiData, airport);
                    guiData.getActiveFlights().incrementAndGet();
                    inFlightPool.submit(flightTask);
                } catch (NumberFormatException e) {
                    System.err.println("Invalid destination ID received: " + destinationLine);
                }
            }
        } catch (InterruptedException e) {
            System.out.println(
                    "Airport " + airport.getAirportId() + " main thread interrupted. Attempting graceful shutdown.");
            Thread.currentThread().interrupt();
        } finally {
            // Ensure all threads are terminated.
            requesterGeneratorThread.interrupt();
            flightRequestReaderThread.interrupt();
        }
    }

    private Airport createAirport(int airportId) {
        Image airportImage = new Image("airport.png");
        Random random = new Random();
        double x = random.nextDouble(guiData.getGridArea().getGridWidth());
        double y = random.nextDouble(guiData.getGridArea().getGridHeight());
        GridAreaIcon iconPosition = new GridAreaIcon(x, y, 0, 0.2, airportImage, "A" + String.valueOf(airportId));
        Airport newAirport = new Airport(airportId, iconPosition);
        createPlanesAtAirport(newAirport);
        airportList.add(newAirport);
        return newAirport;
    }

    private void createPlanesAtAirport(Airport airport) {
        Image planeImage = new Image("plane.png");
        for (int i = 0; i < nPlanesAtAirport; i++) {
            int planeId = airport.getAirportId() * 100 + i; // unique plane id based on airport id and index
            double x = airport.getIconPosition().getX();
            double y = airport.getIconPosition().getY();
            GridAreaIcon iconPosition = new GridAreaIcon(x, y, 0, .5, planeImage, "P" + String.valueOf(planeId));
            Plane newPlane = new Plane(planeId, iconPosition);
            airport.getPlanesAtAirport().add(newPlane);
        }
    }

    public void signalShutdown() {
        Thread.currentThread().interrupt();
    }
}
