package edu.curtin.saed.assignment1;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import edu.curtin.saed.assignment1.data.Airport;
import edu.curtin.saed.assignment1.data.GridArea;
import edu.curtin.saed.assignment1.data.GuiData;
import edu.curtin.saed.assignment1.tasks.AirportController;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class App extends Application {
    private static int nAirports = 10;
    private static int nPlanesAtAirport = 10;
    private volatile boolean running = false;
    private volatile GuiData guiData;
    private volatile List<AirportController> airportControllersList = new ArrayList<>();
    private volatile List<Airport> airportList = new ArrayList<>();
    private static int nTotalPlanes = nAirports * nPlanesAtAirport;
    private final ExecutorService inFlightPool = Executors.newFixedThreadPool(nTotalPlanes);
    private final ExecutorService inServicePool = Executors.newFixedThreadPool(nTotalPlanes);
    private final ExecutorService airportsPool = Executors.newFixedThreadPool(nAirports);
    private static int updatesEveryMs = 100; // eg. 100 ms is 10 updates per second

    public static void main(String[] args) {
        launch();
    }

    @Override
    public void start(Stage stage) {
        GridArea area = new GridArea(10, 10);
        area.setStyle("-fx-background-color: #006000;");

        // text area for logging
        var textArea = new TextArea();

        // start and stop buttons
        var startBtn = new Button("Start");
        var endBtn = new Button("End");

        // simulation status text
        var flightStatusLabel = new Label("Active Flights: 0");
        var serviceStatusLabel = new Label("In Service: 0");
        var completedTripsLabel = new Label("Completed Trips: 0");

        // Your toolbar initialization
        var toolbar = new ToolBar();
        toolbar.getItems().addAll(startBtn, endBtn, new Separator(), flightStatusLabel, new Separator(),
                serviceStatusLabel, new Separator(), completedTripsLabel);

        // Pass these labels to your GuiData class
        this.guiData = new GuiData(textArea, area, flightStatusLabel, serviceStatusLabel, completedTripsLabel);

        // split pane for area and text area
        var splitPane = new SplitPane();
        splitPane.getItems().addAll(area, textArea);
        splitPane.setDividerPositions(0.75);

        // set up stage
        stage.setTitle("Air Traffic Simulator");
        var contentPane = new BorderPane();
        contentPane.setTop(toolbar);
        contentPane.setCenter(splitPane);

        // button actions
        startBtn.setOnAction((event) -> {
            System.out.println("Start button pressed");
            if (!running) {
                running = true;
                runSimulation();
            }
        });
        endBtn.setOnAction((event) -> {
            System.out.println("End button pressed");
            if (running) {
                running = false;
                stopSimulation("End");
            }
        });
        stage.setOnCloseRequest((event) -> {
            running = false;
            System.out.println("Close button pressed");
            stopSimulation("Exiting...");
        });

        // show the stage
        var scene = new Scene(contentPane, 1200, 1000);
        stage.setScene(scene);
        stage.show();
    }

    private void runSimulation() {
        // create airports
        for (int i = 0; i < nAirports; i++) {
            int airportId = i;
            // Pass the shared pools and airport map during creation, airportId will create
            // an airport internally and assign required planes, icon, etc.
            AirportController newController = new AirportController(airportId, nPlanesAtAirport, nAirports,
                    inFlightPool, inServicePool, airportList, guiData);
            airportControllersList.add(newController);
            airportsPool.submit(newController);
        }

        new Thread(() -> {
            // All airports are created, now start the periodic GUI updates
            try {
                Platform.runLater(() -> guiData.updateTextArea("Simulation started" + System.lineSeparator()));
                while (running) {
                    Platform.runLater(() -> {
                        // locked when reading so is guarenteed to get most recent version of the
                        // guiData
                        guiData.getGridArea().requestLayout();

                        // update status labels in toolbar
                        guiData.updateStatusLabels();
                    });
                    Thread.sleep(updatesEveryMs);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Simulation update thread interrupted: " + e.getMessage());
            }
        }).start();
        System.out.println("Simulation started");
    }

    private void stopSimulation(String message) {
        Platform.runLater(() -> guiData.updateTextArea(message + System.lineSeparator()));

        for (AirportController ac : airportControllersList) {
            ac.signalShutdown();
        }

        // Shut down the pools
        inFlightPool.shutdown();
        inServicePool.shutdown();

        // Wait for all pools to terminate gracefully
        try {
            boolean allTerminated = airportsPool.awaitTermination(3, TimeUnit.SECONDS) &&
                    inFlightPool.awaitTermination(3, TimeUnit.SECONDS) &&
                    inServicePool.awaitTermination(3, TimeUnit.SECONDS);

            if (!allTerminated) {
                // Forcefully shut down if they don't terminate within the timeout
                System.err.println("Some pools did not terminate gracefully. Forcing shutdown.");
                airportsPool.shutdownNow();
                inFlightPool.shutdownNow();
                inServicePool.shutdownNow();
            }
        } catch (InterruptedException e) {
            System.err.println("Shutdown interrupted.");
            // Re-Cancel the pools if the current thread was interrupted.
            airportsPool.shutdownNow();
            inFlightPool.shutdownNow();
            inServicePool.shutdownNow();
        }
    }
}
