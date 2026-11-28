package edu.curtin.saed.assignment1.data;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

// data file for Airport information
public class Airport {
    private int airportId;
    private GridAreaIcon iconPosition;
    private BlockingQueue<Plane> planesAtAirport;

    public Airport(int airportId, GridAreaIcon iconPosition) {
        this.airportId = airportId;
        this.iconPosition = iconPosition;
        this.planesAtAirport = new LinkedBlockingQueue<>();
    }

    public int getAirportId() {
        return airportId;
    }

    public void setAirportId(int airportId) {
        this.airportId = airportId;
    }

    public GridAreaIcon getIconPosition() {
        return iconPosition;
    }

    public void setIconPosition(GridAreaIcon iconPosition) {
        this.iconPosition = iconPosition;
    }

    public BlockingQueue<Plane> getPlanesAtAirport() {
        return planesAtAirport;
    }

    public void setPlanesAtAirport(BlockingQueue<Plane> planesAtAirport) {
        this.planesAtAirport = planesAtAirport;
    }

}
