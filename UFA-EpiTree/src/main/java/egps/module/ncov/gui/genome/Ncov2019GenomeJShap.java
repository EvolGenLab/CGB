package egps.module.ncov.gui.genome;

public abstract class Ncov2019GenomeJShap {
    String templateHeader = "<html><body font size='5'>";
    String templateFooter = "</body></html>";
    /**
     * The tool tip
     */
    protected String toolTip;

    /**
     * The tooltip text is changable when you move the cursor.
     */
    public synchronized String getToolTip() {
        return templateHeader + toolTip + templateFooter;
    }

    /**
     * Tests if the specified coordinates are inside the boundary of the JShape.
     *
     * @param x, y - the specified coordinates
     * @returns true if the specified coordinates are inside the Shape boundary;
     * false otherwise.
     */
    public abstract boolean contains(double x, double y);
}
