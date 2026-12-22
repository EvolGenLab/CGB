package egps.module.ncov.gui.genome;

public class Ncov2019GenomePolylinePlotJShap extends Ncov2019GenomeJShap {

    private Ncov2019GenomePolylinePlot ncov2019GenomePolylinePlot;

    public Ncov2019GenomePolylinePlotJShap(Ncov2019GenomePolylinePlot ncov2019GenomePolylinePlot) {

        this.ncov2019GenomePolylinePlot = ncov2019GenomePolylinePlot;
    }

    @Override
    public boolean contains(double x, double y) {

        return false;
    }

}
