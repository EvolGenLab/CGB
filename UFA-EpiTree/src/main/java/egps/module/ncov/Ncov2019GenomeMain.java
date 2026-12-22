package egps.module.ncov;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.JScrollPane;

import com.jidesoft.swing.JideSplitPane;

import egps.module.ncov.calculator.CalculatorNcov2019GenomeDataForViewer;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.gui.genome.AbstractTrack;
import egps.module.ncov.gui.genome.ElementStructure;
import egps.module.ncov.gui.genome.Ncov2019GenomeBarPlot;
import egps.module.ncov.gui.genome.Ncov2019GenomeDrawProperties;
import egps.module.ncov.gui.genome.Ncov2019GenomePolylinePlot;
import egps.module.ncov.gui.genome.Ncov2019GenomePrimers;
import egps.module.ncov.gui.genome.Ncov2019GenomerAlignment;
import egps.module.ncov.gui.genome.VirusGenomeStructure;
import egps.module.ncov.listener.Ncov2019GenomeMainMouseListerner;
import egps.module.ncov.model.genome.Ncov2019GenomeDataModel;
import egps.readonlydata.SpecificClassLoaderForCGB2dot0;

/**
 * Copyright (c) 2019 Chinese Academy of Sciences. All rights reserved.
 *
 * @author mhl
 * @Date Created on:2020-04-23 14:26
 */
public class Ncov2019GenomeMain extends JPanel {
	/**
	 *
	 */
	private static final long serialVersionUID = 8799757965462902856L;
	private SarsCov2ViewerController controller;
	private int moveLocation;//鼠标的位置x值
	private Ncov2019GenomeDataModel dataModel;
	private Ncov2019GenomeDrawProperties drawProperties;
	private CalculatorNcov2019GenomeDataForViewer calculatorDataForViewer;
	private Ncov2019GenomeBarPlot genomeBarPlot;
	private VirusGenomeStructure virusGeomeStructure;
	// private double[] mutationFrequency = null;
	private boolean isInTheInterface;
	private ElementStructure elementStructure;
	private Ncov2019GenomerAlignment genomerAlignment;
	private Ncov2019GenomePolylinePlot genomePolylinePlot;
	private Ncov2019GenomePrimers genomePrimers;
	private List<AbstractTrack> tracks = new ArrayList<>();// 存储所有track

	public Ncov2019GenomeMain(SarsCov2ViewerController controller) {
		this.controller = controller;
		this.drawProperties = controller.getDrawProperties();
		this.dataModel = controller.getDataModel();
		setLayout(new BorderLayout());
		this.calculatorDataForViewer = new CalculatorNcov2019GenomeDataForViewer(drawProperties);
		add(new JScrollPane(getContextPanel()), BorderLayout.CENTER);
		setBackground(Color.white);
		//setPreferredSize(new Dimension(0, 100));
		intitialTracks();
	}

	private JideSplitPane contextPanel = null;

	public JideSplitPane getContextPanel() {
		if (contextPanel == null) {
//            contextPanel = new JPanel();
			// contextPanel.setLayout(new BoxLayout(contextPanel, BoxLayout.PAGE_AXIS));
			contextPanel = new JideSplitPane(JideSplitPane.VERTICAL_SPLIT);

			Ncov2019GenomeMainMouseListerner ncov2019GenomeMainMouseListerner = new Ncov2019GenomeMainMouseListerner(
					this);
			contextPanel.addMouseMotionListener(ncov2019GenomeMainMouseListerner);
			contextPanel.addMouseListener(ncov2019GenomeMainMouseListerner);

		}
		return contextPanel;
	}


	/**
	 * 初始化默认track
	 *
	 * @Author: mhl
	 * @Date Created on: 2020-07-15 14:36
	 */
	private void intitialTracks() {
		this.virusGeomeStructure = new VirusGenomeStructure(this);
		tracks.add(virusGeomeStructure);
		this.elementStructure = new ElementStructure(this);
		tracks.add(elementStructure);
//		this.genomeBarPlot = new Ncov2019GenomeBarPlot(this);
		this.genomeBarPlot =new SpecificClassLoaderForCGB2dot0().getBarPlot(this);
		tracks.add(genomeBarPlot);
		this.genomePolylinePlot = new Ncov2019GenomePolylinePlot(this);
		tracks.add(genomePolylinePlot);
		this.genomerAlignment = new Ncov2019GenomerAlignment(this);
		tracks.add(genomerAlignment);
		this.genomePrimers = new Ncov2019GenomePrimers(this);
		tracks.add(genomePrimers);
		refresh();
	}

	/**
	 * 刷新Tracks Panel界面
	 *
	 * @Author: mhl
	 * @Date Created on: 2020-07-15 14:36
	 */
	public void refresh() {

		contextPanel.removeAll();
		int size = tracks.size();
		int height = 0;
		for (int indexTrack = 0; indexTrack < size; indexTrack++) {
			AbstractTrack abstractTrack = tracks.get(indexTrack);
			Color trackBackground = indexTrack % 2 == 0 ? Color.white : new Color(245, 245, 245);
			abstractTrack.setBackground(trackBackground);
			contextPanel.add(abstractTrack);
			height += abstractTrack.getMaximumSize().getHeight();
		}
		contextPanel.setBackground(Color.white);
		
		// contextPanel.setPreferredSize(new Dimension(getPreferredSize().width,
		// height));
		contextPanel.setPreferredSize(new Dimension(getPreferredSize().width, height));
	}

	/**
	 * 添加用户自定义track panel
	 *
	 * @Author: mhl
	 * @Date Created on: 2020-07-15 14:36
	 */
	public void addTrack(AbstractTrack abstractTrack) {
		tracks.add(abstractTrack);
		refresh();
	}

	@Override
	public void paint(Graphics g) {
		boolean reCalculator = calculatorDataForViewer.isReCalculator(getWidth(), getHeight());
		if (reCalculator) {
			initialGenomeBrowser(false);
		}
		super.paint(g);
		Graphics2D g2 = (Graphics2D) g;
		if (isInTheInterface) {
			// 绘制鼠标跟踪虚线
			Stroke oldStroke = g2.getStroke();
			Stroke dashed = new BasicStroke(0.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[] { 4 },
					0);
			g2.setStroke(dashed);
			g2.setColor(Color.DARK_GRAY);
			/// g2.draw(new Rectangle2D.Double(moveLocation, 0, 1, getHeight()));
			g2.drawLine(moveLocation, virusGeomeStructure.getHeight(), moveLocation,
					getHeight() - LocationCalculator.BLINKTOPSPACELENGTH);
			g2.setStroke(oldStroke);
		}

	}

	public void setInTheInterface(boolean isInTheInterface) {
		this.isInTheInterface = isInTheInterface;
	}

	public void setMoveLocation(int moveLocation) {

		this.moveLocation = moveLocation;
	}

	public Ncov2019GenomeDrawProperties getDrawProperties() {
		return drawProperties;
	}

	public CalculatorNcov2019GenomeDataForViewer getCalculatorDataForViewer() {
		return calculatorDataForViewer;
	}

	public Ncov2019GenomeDataModel getDataModel() {
		return dataModel;
	}

	public SarsCov2ViewerController getController() {
		return controller;
	}

	public Ncov2019GenomeBarPlot getGenomeBarPlot() {
		return genomeBarPlot;
	}

	public Ncov2019GenomePolylinePlot getGenomePolylinePlot() {
		return genomePolylinePlot;
	}

	public VirusGenomeStructure getVirusGeomeStructure() {
		return virusGeomeStructure;
	}

	public ElementStructure getElementStructure() {
		return elementStructure;
	}

	public Ncov2019GenomerAlignment getGenomerAlignment() {
		return genomerAlignment;
	}

	public Ncov2019GenomePrimers getGenomePrimers() {
		return genomePrimers;
	}

	public List<AbstractTrack> getTracks() {
		return tracks;
	}

	public void initialGenomeBrowser(boolean firstTime) {
		
		if (firstTime) {
			//这个setDividerLocations一定要这样调用才行！不能在初始化的时候调用！
			int[] locations = new int[] { 120, 40, 60, 110, 110, 150 };
			for (int i = 1; i < locations.length; i++) {
				locations[i] = locations[i] + locations[i - 1];
			}
			contextPanel.setDividerLocations(locations);
		}
		
		for (AbstractTrack track : tracks) {
			track.initialize();
		}
	}
	
	protected void calculateMousePos() {
		drawProperties.setMousePos((int)(drawProperties.getDrawStart()+(moveLocation-LocationCalculator.BLINKLEFTSPACELENGTH)/(drawProperties.getDrawEnd()-drawProperties.getDrawStart())));
	}
}
