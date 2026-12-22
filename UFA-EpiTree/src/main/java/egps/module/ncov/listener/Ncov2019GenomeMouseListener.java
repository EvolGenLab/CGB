package egps.module.ncov.listener;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.gui.genome.AbstractTrack;
import egps.module.ncov.gui.genome.HideTrackPopupMenu;
import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;

public class Ncov2019GenomeMouseListener extends MouseAdapter {
    protected int trackWidth = LocationCalculator.BLINKLEFTSPACELENGTH;

    protected Ncov2019GenomeMain genomeMain;

    
    protected AbstractTrack track;

    /**
     * 右键点击左边空白区域 , 显示/隐藏当前Track
     *
     * @Author: mhl
     */
    public void setTrack(AbstractTrack track) {
        this.track = track;
    }

    public Ncov2019GenomeMouseListener(Ncov2019GenomeMain genomeMain) {
        this.genomeMain = genomeMain;
   
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        int maxDrawLocation = genomeMain.getWidth() - LocationCalculator.BLINKRIGHTSPACELENGTH;
        Point point = e.getPoint();
        if (point.x < LocationCalculator.BLINKLEFTSPACELENGTH) {
            // genomeMain.setMoveLocation(LocationCalculator.BLINKLEFTSPACELENGTH);
            genomeMain.setInTheInterface(false);
        } else if (point.x > maxDrawLocation) {
            // genomeMain.setMoveLocation(maxDrawLocation);
            genomeMain.setInTheInterface(false);
        } else {
            genomeMain.setInTheInterface(true);
            genomeMain.setMoveLocation(point.x);
            
            //画了东西的宽度
            double drawLength=maxDrawLocation-LocationCalculator.BLINKLEFTSPACELENGTH;
            int posLength=genomeMain.getDrawProperties().getDrawEnd()-genomeMain.getDrawProperties().getDrawStart();
            double cellwidth=drawLength/(double)posLength;//一个核苷酸所占宽度
            genomeMain.getDrawProperties().setMousePos((int)(genomeMain.getDrawProperties().getDrawStart()+(point.x-LocationCalculator.BLINKLEFTSPACELENGTH)/cellwidth));

        }
        genomeMain.updateUI();
        
        
    }

    @Override
    public void mouseClicked(MouseEvent e) {//右键点击左边空白区域 , 显示/隐藏当前Track
        Point point = e.getPoint();
        if (moveBlankArea(point, track)) {
            if (SwingUtilities.isRightMouseButton(e)) {
                Component component = e.getComponent();
                HideTrackPopupMenu popupMenu = new HideTrackPopupMenu(genomeMain);
                JPopupMenu popup = popupMenu.setTracksHidePopupMenu();
                popup.show(component, e.getX(), e.getY());
            }
        }
    }
    
    protected JMenuItem getViewPosJMenuItem() {
    	JMenuItem viewPosMenuItem = new JMenuItem("View this position");
        viewPosMenuItem .addActionListener(e -> {
        	
            Ncov2019GenomeDrawProperties drawProperties = genomeMain.getDrawProperties();
          
            int start=1;
            int end=29903;
            if(drawProperties.getMousePos()<101) {
            	 start= 1;
            	 end =drawProperties.getMousePos()+100;
            }
            else if(drawProperties.getMousePos()>29803) {
             start = drawProperties.getMousePos()-100;
             end =29903;
            }
            else {
            	start = drawProperties.getMousePos()-100;
            	end =drawProperties.getMousePos()+100;
            }
            drawProperties.setDrawStart(start);
            drawProperties.setDrawEnd(end + 1);
            genomeMain.getController().getLeftGenomeBrowser().reSetValue();
            genomeMain.updateUI();
        });
        return viewPosMenuItem;
    }

    /**
     * 判断point是否在左边空白区域.
     *
     * @Author: mhl
     * @Date Created on: 2020-07-03 16:22
     */
    public boolean moveBlankArea(Point point, AbstractTrack track) {
    	Rectangle2D rectangle2d = new Rectangle2D.Double(0, 0, trackWidth, track.getHeight());
        if (rectangle2d.contains(point.x, point.y)) {
            return true;
        }
        return false;
    }
}
