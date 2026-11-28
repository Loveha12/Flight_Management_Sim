package edu.curtin.saed.assignment1.data;

// data file for Plane
public class Plane {
    private int planeId;
    private GridAreaIcon iconPosition;
    private boolean inService;

    public Plane(int planeId, GridAreaIcon iconPosition) {
        this.planeId = planeId;
        this.iconPosition = iconPosition;
    }

    public int getPlaneId() {
        return planeId;
    }

    public void setPlaneId(int planeId) {
        this.planeId = planeId;
    }

    public GridAreaIcon getIconPosition() {
        return iconPosition;
    }

    public void setIconPosition(GridAreaIcon iconPosition) {
        this.iconPosition = iconPosition;
    }

    public boolean isInService() {
        return inService;
    }

    public void setInService(boolean inService) {
        this.inService = inService;
    }
}
