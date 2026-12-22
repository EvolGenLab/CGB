package egps.module.ncov.gui.genome;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.geom.Rectangle2D.Double;
import java.util.ArrayList;
import java.util.List;

import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.CalculatorAlignment;
import egps.module.ncov.calculator.LocationCalculator;
import egps.module.ncov.listener.AlignmentMouseListener;
import egps.module.ncov.model.genome.Ncov2019GenomePaintAlignment;
import egps.module.ncov.model.genome.Ncov2019GenomePaintAlignmentItem;
import egps.module.ncov.model.genome.Ncov2019GenomePaintAlignmentNucleotide;
import egps.module.ncov.model.genome.Triangle;

public class Ncov2019GenomerAlignment extends AbstractTrack {

	/**
	 *
	 */
	private static final long serialVersionUID = 294677916900905497L;
	private List<Integer> lastStoredGenomeIndex = new ArrayList<>();
	private LocationCalculator<Ncov2019GenomePaintAlignment> locationCalculator;
	private Ncov2019GenomePaintAlignment paintAlignment;
	private boolean drawAlignmentNucleotide;
	private double xRange;
	private Rectangle2D.Double seqLocation = new Rectangle2D.Double();

	public Ncov2019GenomerAlignment(Ncov2019GenomeMain genomeMain) {
		super(genomeMain);
		this.locationCalculator = new CalculatorAlignment(genomeMain.getController());
		this.shape = new Ncov2019GenomerAlignmentJShap(this);
		AlignmentMouseListener mouseListener = new AlignmentMouseListener(genomeMain);
		addMouseMotionListener(mouseListener);
		addMouseListener(mouseListener);
	}

	@Override
	public void initialize() {
		Ncov2019GenomeDrawProperties drawProperties = genomeMain.getDrawProperties();
		drawProperties.setFont(getFont());
		paintAlignment = locationCalculator.calculatePaintingLocations(this.drawProperties, dataModel, getWidth(),
				getHeight());

	}

	@Override
	protected void paintComponent(Graphics g) {

		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D) g;

		int charHeight = drawProperties.getCharHeight();
		double charWidth = drawProperties.getCharWidth();

		FontMetrics fontMetrics = g2.getFontMetrics();
		int width = getWidth();
		int height = getHeight();
		if (isHighlight) {
			g2.setBackground(backgroundColor);
			g2.clearRect(0, 0, width, height);
		}

//        if (genomeMain.isReCalculator()) {
//            paintAlignment = locationCalculator.calculatePaintingLocations(this.drawProperties, dataModel, width, height);
//        }
		if (paintAlignment == null) {
			return;
		}

		List<Ncov2019GenomePaintAlignmentItem> paintAlignmentItems = paintAlignment.getPaintAlignmentItems();

		if (paintAlignmentItems == null || paintAlignmentItems.size() == 0) {
			return;
		}
		Color oldColor = g2.getColor();
		double sequenceCenterlocation = 0;
		if (xRange > charWidth) {
			sequenceCenterlocation = xRange / 2 - charWidth / 2;
		}
		Color tempBackgroundColor = isHighlight ? backgroundColor : Color.white;

		int blinkLeftSpaceLength = LocationCalculator.BLINKLEFTSPACELENGTH;
		// 绘制像素的总宽度
		double drawPixels = width - blinkLeftSpaceLength - LocationCalculator.BLINKRIGHTSPACELENGTH;
		// 每个像素可以绘制核苷酸的个数。drawPixels已经是double value，所以这里不需要再转换。
		List<Ncov2019GenomePaintAlignmentNucleotide> firstSequence = paintAlignmentItems.get(0).getSequence();
		double singlePixel = firstSequence.size() / drawPixels;

		int startPosOfWindow = drawProperties.getDrawStart() - 1; // 1-based to 0-based
		if (this.lastStoredGenomeIndex.isEmpty()) {
			for (int pixelIndex = 0; pixelIndex < drawPixels - 1; pixelIndex++) {
				int nucleotideIndex = (int) (singlePixel * (pixelIndex + 0.5)); // 绘制核苷酸的索引
				this.lastStoredGenomeIndex.add(nucleotideIndex + startPosOfWindow);
			}
		}

		for (Ncov2019GenomePaintAlignmentItem paintAlignmentItem : paintAlignmentItems) {
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			String alignmentName = paintAlignmentItem.getAlignmentName();
			Double alignmentNameLocation = paintAlignmentItem.getAlignmentNameLocation();
			int stringWidth = fontMetrics.stringWidth(alignmentName);
			float x;
			float y;
			List<Ncov2019GenomePaintAlignmentNucleotide> sequence = paintAlignmentItem.getSequence();
			if (singlePixel > 1.0d) { // 一个像素可以绘制多个核苷酸
				for (int pixelIndex = 0; pixelIndex < drawPixels - 1; pixelIndex++) {
					int leftBoundNucleotideIndex = (int) (singlePixel * (pixelIndex));
					int rightBoundNextNucleotideIndex = (int) (singlePixel * (pixelIndex + 1));
					int nucleotideIndex = (int) (singlePixel * (pixelIndex + 0.5)); // 绘制核苷酸的索引
					if (pixelIndex < this.lastStoredGenomeIndex.size()) {
						int storedGenomeIndex = this.lastStoredGenomeIndex.get(pixelIndex);

						if (leftBoundNucleotideIndex + startPosOfWindow <= storedGenomeIndex
								&& storedGenomeIndex < rightBoundNextNucleotideIndex + startPosOfWindow) {
							// 继续使用原来的索引
							nucleotideIndex = storedGenomeIndex - startPosOfWindow;
						} else {
							// 使用新的索引，并且更新原来存储的索引
							this.lastStoredGenomeIndex.set(pixelIndex, new Integer(nucleotideIndex + startPosOfWindow));
						}
					} else {
						this.lastStoredGenomeIndex.add(nucleotideIndex + startPosOfWindow);
					}
					Ncov2019GenomePaintAlignmentNucleotide nucleotide = sequence.get(nucleotideIndex);
					// g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, 0.8f));
					// // 1.0f为透明度 ，值从0-1.0，依次变得不透明
					// Rectangle2D.Double seqLocation = nucleotide.getSeqLocation();
					seqLocation.setRect(nucleotide.getX(), nucleotide.getY(), 1, nucleotide.getH());
					// double v = singlePixel > 1 ? 1 : seqLocation.getWidth();
					g2.setColor(nucleotide.getBaseColor());
					g2.fill(seqLocation);
				}
			} else {
				for (Ncov2019GenomePaintAlignmentNucleotide nucleotide : sequence) {
					// g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, 0.8f));//
					// 1.0f为透明度 ，值从0-1.0，依次变得不透明
					String charSeq = nucleotide.getCharSeq();
					// Rectangle2D.Double seqLocation = nucleotide.getSeqLocation();
					seqLocation.setRect(nucleotide.getX(), nucleotide.getY(), nucleotide.getW(), nucleotide.getH());
					g2.setColor(nucleotide.getBaseColor());
					g2.fill(seqLocation);
					if (drawAlignmentNucleotide) {
						g2.setColor(oldColor);
						float x1 = (float) (seqLocation.getX() + sequenceCenterlocation);
						float y1 = (float) (seqLocation.getY() + charHeight - 3);
						g2.drawString(charSeq, x1, y1);
						// System.out.println("charSeq : " + charSeq + " proLocation : " +
						// sequence.getProLocation());
						if (nucleotide.isContainGapBase()) {
							Triangle triangle = nucleotide.getTriangle();
							triangle.draw(g2);
							triangle.fill(g2);
						}
					}
				}
			}
			// g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, 1f));
			g2.setColor(tempBackgroundColor);
			// 当blinkleftspacelength >= stringWidth +
			// 2时("2"表示ALingmentName与sequence之间留两个单位的空隙),表示留白区可以绘制全ALingmentName
			// 绘制SequenceName
			if (blinkLeftSpaceLength >= stringWidth + 4) {
				int tempStringWidth = blinkLeftSpaceLength - stringWidth;
				x = (float) (alignmentNameLocation.getX() + tempStringWidth - 4);
				y = (float) (alignmentNameLocation.getY() + charHeight - 3);
				g2.fill(alignmentNameLocation);
				g2.setColor(oldColor);
				g2.drawString(alignmentName, x, y);
			} else {
				// TODO截取AlignmentName字符串
				String tempAlignmentName = alignmentName.substring(0, 12) + "...";
				stringWidth = fontMetrics.stringWidth(tempAlignmentName);
				int tempStringWidth = blinkLeftSpaceLength - stringWidth;
				x = (float) (alignmentNameLocation.getX() + tempStringWidth - 4);
				y = (float) (alignmentNameLocation.getY() + charHeight - 3);
				g2.fill(alignmentNameLocation);
				g2.setColor(oldColor);
				g2.drawString(tempAlignmentName, x, y);
			}
			// g2.drawString(alignmentName, (float) alignmentNameLocation.getX(), (float)
			// (alignmentNameLocation.getY() + charHeight - 3));
		}
		// g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, 1f));
		g2.setColor(tempBackgroundColor);
		g2.fill(new Rectangle2D.Double(width - locationCalculator.BLINKRIGHTSPACELENGTH, 0,
				locationCalculator.BLINKRIGHTSPACELENGTH, height));

		g2.dispose();

	}

	@Override
	public Dimension getMaximumSize() {
		return new Dimension(32767, 110);
	}

	public void isDrawAlignmentNucleotide(boolean drawAlignmentNucleotide) {
		this.drawAlignmentNucleotide = drawAlignmentNucleotide;
	}

	public void setSingleSequenceWidth(double xRange) {
		this.xRange = xRange;
	}

	public Ncov2019GenomePaintAlignment getPaintingLocations() {
		return paintAlignment;
	}
}
