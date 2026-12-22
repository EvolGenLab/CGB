package egps.module.ncov.gui.genome;

import java.awt.Color;

import javax.swing.JPanel;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;

public abstract class AbstractTrack extends JPanel {
    private static final long serialVersionUID = 6096030362823695365L;

    protected final Color backgroundColor = new Color(204, 255, 204);
    protected final Ncov2019GenomeDrawProperties drawProperties;
    protected final Ncov2019GenomeDataModel dataModel;
    protected final Ncov2019GenomeMain genomeMain;
    
    //在子类中会被初始化
    protected Ncov2019GenomeJShap shape;
    protected boolean toolTipOn = true;
    //鼠标挪到一个track，这个track可以显示高亮
    protected boolean isHighlight;

    public AbstractTrack(Ncov2019GenomeMain genomeMain) {
        this.genomeMain = genomeMain;

        this.dataModel = genomeMain.getDataModel();

        this.drawProperties = genomeMain.getDrawProperties();
    }

    public Ncov2019GenomeJShap getShape() {
        return shape;
    }

    public Ncov2019GenomeMain getGenomeMain() {
        return genomeMain;
    }

    public Ncov2019GenomeDataModel getDataModel() {
        return dataModel;
    }

    public Ncov2019GenomeDrawProperties getDrawProperties() {
        return drawProperties;
    }


    
    @Override
    public boolean contains(int x, int y) {
        if (toolTipOn) {
            if (shape == null) {
                setToolTipText(null);
            } else {
                synchronized (shape) {
                    if (shape.contains(x, y)) {
                        setToolTipText(shape.getToolTip());
                        //return true;
                    } else {
                        setToolTipText(null);
                    }
                }
            }
        } else {
            setToolTipText(null);
        }
        return super.contains(x, y);
    }

    public abstract void initialize();

    public void setHighlightShow(boolean isHighlight) {
        this.isHighlight = isHighlight;
    }
}
