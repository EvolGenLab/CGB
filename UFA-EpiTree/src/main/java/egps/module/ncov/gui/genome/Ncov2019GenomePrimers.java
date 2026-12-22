package egps.module.ncov.gui.genome;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.util.List;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.CalculatorPrimers;
import egps.module.ncov.listener.GenomePrimersMouseListener;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimerSet;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimers;
import egps.module.ncov.model.genome.Ncov2019GenomePaintPrimersNucleotide;

/**
 * 绘制ElementStructure信息,可能会有多行
 */
public class Ncov2019GenomePrimers extends AbstractTrack {

	/**
	 *
	 */
	private static final long serialVersionUID = 7484610325476411157L;
	private CalculatorPrimers calculatorPrimers;
	private Ncov2019GenomePaintPrimerSet primerSet;
	private double xRange;

	public Ncov2019GenomePrimers(Ncov2019GenomeMain genomeMain) {
		super(genomeMain);
		this.calculatorPrimers = new CalculatorPrimers(genomeMain.getController());
		this.shape = new Ncov2019GenomePrimersJShap(this);
		GenomePrimersMouseListener structureMouseListener = new GenomePrimersMouseListener(genomeMain);
		addMouseMotionListener(structureMouseListener);
		addMouseListener(structureMouseListener);
		addNotify();
	}

	public CalculatorPrimers getCalculatorPrimers() {
		return calculatorPrimers;
	}

	@Override
	public void initialize() {
		Ncov2019GenomeDrawProperties drawProperties = genomeMain.getDrawProperties();
		drawProperties.setFont(getFont());
		primerSet = calculatorPrimers.calculatePaintingLocations(drawProperties, dataModel, getWidth(), getHeight());
	}

	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g;

		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int width = getWidth();
		int height = getHeight();
		double charWidth = drawProperties.getCharWidth();
		int charHeight = drawProperties.getCharHeight();
		if (isHighlight) {
			g2.setBackground(backgroundColor);
			g2.clearRect(0, 0, width, height);
		}
		if (primerSet == null) {
			return;
		}
		g2.drawString(primerSet.getTrackName(), primerSet.getTrackNameXLocation(), primerSet.getTrackNameYLocation());

		double sequenceCenterlocation = 0;
		if (xRange > charWidth) {
			sequenceCenterlocation = xRange / 2 - charWidth / 2;
		}
		Rectangle2D.Double location = new Rectangle2D.Double();

		List<Ncov2019GenomePaintPrimers> primers = primerSet.getPrimers();

		for (Ncov2019GenomePaintPrimers primer : primers) {
			Color primersColor = primer.getPrimersColor();
			List<Ncov2019GenomePaintPrimersNucleotide> primersNucleotides = primer.getForwardPrimersNucleotides();
			for (Ncov2019GenomePaintPrimersNucleotide primersNucleotide : primersNucleotides) {
				String base = primersNucleotide.getBase();
				g2.setColor(primersColor);
				location.setRect(primersNucleotide.getX(), primersNucleotide.getY(), primersNucleotide.getW(),
						primersNucleotide.getH());
				g2.fill(location);
				if (drawBase) {
					float x1 = (float) (primersNucleotide.getX() + sequenceCenterlocation);
					float y1 = (float) (primersNucleotide.getY() + charHeight - 3);
					g2.setColor(Color.WHITE);
					g2.drawString(base, x1, y1);
				}
			}
		}
		g2.dispose();
	}

	@Override
	public Dimension getMaximumSize() {
		return new Dimension(32767, 150);
	}

	private boolean drawBase;

	public Ncov2019GenomePaintPrimerSet getPrimerSet() {
		return primerSet;
	}

	public void setXRange(double xRange) {
		this.xRange = xRange;
	}

	public void setDrawBase(boolean drawBase) {
		this.drawBase = drawBase;
	}
}
